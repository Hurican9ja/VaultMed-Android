package app.vaultmed.android.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.vaultmed.android.MainActivity
import app.vaultmed.android.R
import app.vaultmed.android.data.SupabaseProvider
import app.vaultmed.android.data.VaultSnapshot
import java.io.File
import java.util.Calendar

object MedicineReminderScheduler {
    const val CHANNEL_ID = "vaultmed_med_reminders"
    const val ACTION_SHOW = "app.vaultmed.android.ACTION_SHOW_MED_REMINDER"
    const val ACTION_MARK_TAKEN = "app.vaultmed.android.ACTION_MARK_MED_TAKEN"
    const val ACTION_SNOOZE = "app.vaultmed.android.ACTION_SNOOZE_MED"
    const val EXTRA_SLOT = "extra_slot"
    const val EXTRA_NOTIF_ID = "extra_notif_id"

    private data class SlotSchedule(val slot: String, val hour: Int, val minute: Int, val requestCode: Int)

    private val SLOTS = listOf(
        SlotSchedule("morning", 8, 0, 4101),
        SlotSchedule("afternoon", 13, 30, 4102),
        SlotSchedule("night", 21, 0, 4103),
    )

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Medicine Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Morning, afternoon, and night reminders for your active family medicines."
            }
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    fun scheduleDaily(context: Context) {
        ensureChannel(context)
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val now = Calendar.getInstance()

        SLOTS.forEach { cfg ->
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, cfg.hour)
                set(Calendar.MINUTE, cfg.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (!after(now)) add(Calendar.DAY_OF_YEAR, 1)
            }
            val intent = Intent(context, MedicineReminderReceiver::class.java).apply {
                action = ACTION_SHOW
                putExtra(EXTRA_SLOT, cfg.slot)
                putExtra(EXTRA_NOTIF_ID, cfg.requestCode)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                cfg.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarm.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                target.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi,
            )
        }
    }

    fun cancelAll(context: Context) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        SLOTS.forEach { cfg ->
            val intent = Intent(context, MedicineReminderReceiver::class.java).apply {
                action = ACTION_SHOW
            }
            val pi = PendingIntent.getBroadcast(
                context,
                cfg.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarm.cancel(pi)
        }
    }

    fun sendTestNow(context: Context) {
        ensureChannel(context)
        val slot = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "morning"
            in 12..17 -> "afternoon"
            else -> "night"
        }
        MedicineReminderReceiver.postSlotNotification(context, slot, 4199, isTest = true)
    }

    fun snooze15Minutes(context: Context, slot: String, notifId: Int) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val triggerAt = System.currentTimeMillis() + 15L * 60L * 1000L
        val intent = Intent(context, MedicineReminderReceiver::class.java).apply {
            action = ACTION_SHOW
            putExtra(EXTRA_SLOT, slot)
            putExtra(EXTRA_NOTIF_ID, notifId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            notifId + 100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
    }
}

class MedicineReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = intent.getStringExtra(MedicineReminderScheduler.EXTRA_SLOT) ?: "morning"
        val notifId = intent.getIntExtra(MedicineReminderScheduler.EXTRA_NOTIF_ID, 4101)

        when (intent.action) {
            MedicineReminderScheduler.ACTION_SHOW -> {
                postSlotNotification(context, slot, notifId, isTest = false)
            }

            MedicineReminderScheduler.ACTION_MARK_TAKEN -> {
                NotificationManagerCompat.from(context).cancel(notifId)
                app.vaultmed.android.widget.WidgetPrefs.markSlotTaken(context, slot, taken = true)
            }

            MedicineReminderScheduler.ACTION_SNOOZE -> {
                NotificationManagerCompat.from(context).cancel(notifId)
                MedicineReminderScheduler.snooze15Minutes(context, slot, notifId)
            }
        }
    }

    companion object {
        fun postSlotNotification(context: Context, slot: String, notifId: Int, isTest: Boolean) {
            MedicineReminderScheduler.ensureChannel(context)

            val snapshot = runCatching {
                val f = File(context.filesDir, "vault_cache_v2.json")
                if (!f.exists()) null else SupabaseProvider.json.decodeFromString<VaultSnapshot>(f.readText())
            }.getOrNull()

            val matchingMeds = snapshot?.medicines
                ?.filter { med -> med.active && med.timing.any { it.equals(slot, ignoreCase = true) } }
                .orEmpty()

            if (!isTest && matchingMeds.isEmpty()) return

            val slotLabel = slot.replaceFirstChar { it.uppercase() }
            val bodyText = if (matchingMeds.isNotEmpty()) {
                matchingMeds.take(4).joinToString(", ") {
                    val strength = it.strength?.takeIf { s -> s.isNotBlank() }?.let { s -> " $s" } ?: ""
                    "${it.brandName}$strength"
                }
            } else {
                "Your VaultMed reminders are working! Active medicines for $slotLabel will appear here."
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPi = PendingIntent.getActivity(
                context,
                notifId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val takenPi = PendingIntent.getBroadcast(
                context,
                notifId + 10,
                Intent(context, MedicineReminderReceiver::class.java).apply {
                    action = MedicineReminderScheduler.ACTION_MARK_TAKEN
                    putExtra(MedicineReminderScheduler.EXTRA_SLOT, slot)
                    putExtra(MedicineReminderScheduler.EXTRA_NOTIF_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val snoozePi = PendingIntent.getBroadcast(
                context,
                notifId + 20,
                Intent(context, MedicineReminderReceiver::class.java).apply {
                    action = MedicineReminderScheduler.ACTION_SNOOZE
                    putExtra(MedicineReminderScheduler.EXTRA_SLOT, slot)
                    putExtra(MedicineReminderScheduler.EXTRA_NOTIF_ID, notifId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val notification = NotificationCompat.Builder(context, MedicineReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle("$slotLabel medicines")
                .setContentText(bodyText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .addAction(0, "Taken", takenPi)
                .addAction(0, "Snooze 15m", snoozePi)
                .build()

            runCatching {
                NotificationManagerCompat.from(context).notify(notifId, notification)
            }
        }
    }
}
