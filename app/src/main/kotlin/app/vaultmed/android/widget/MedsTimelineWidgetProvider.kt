package app.vaultmed.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.vaultmed.android.R

class MedsTimelineWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == WidgetActions.ACTION_TOGGLE_SLOT) {
            val slot = intent.getStringExtra(WidgetActions.EXTRA_SLOT) ?: WidgetData.currentSlot()
            WidgetPrefs.toggleSlotTaken(context, slot)
        }
    }

    companion object {
        fun updateAll(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val palette = WidgetTheme.resolve(context)
            val snapshot = WidgetData.loadSnapshot(context)
            val hideDetails = WidgetPrefs.isHideDetails(context)
            val takenSlots = WidgetPrefs.takenSlotsToday(context)
            val currentSlot = WidgetData.currentSlot()

            // Choose focus slot: prefer current slot if it has meds and isn't taken; else first untaken with meds; else currentSlot
            val activeSlots = WidgetData.SLOTS.filter { WidgetData.activeMedsForSlot(snapshot, it).isNotEmpty() }
            val focusSlot = when {
                currentSlot in activeSlots && currentSlot !in takenSlots -> currentSlot
                activeSlots.any { it !in takenSlots } -> activeSlots.first { it !in takenSlots }
                activeSlots.isNotEmpty() -> activeSlots.last()
                else -> currentSlot
            }

            val focusMeds = WidgetData.activeMedsForSlot(snapshot, focusSlot)
            val focusTaken = focusSlot in takenSlots
            val totalScheduled = activeSlots.size
            val totalTaken = activeSlots.count { it in takenSlots }
            val allDone = totalScheduled > 0 && totalTaken == totalScheduled

            val slotStates = WidgetData.SLOTS.map { slot ->
                when {
                    slot in takenSlots -> 2
                    slot == focusSlot && focusMeds.isNotEmpty() -> 1
                    else -> 0
                }
            }
            val barBmp = WidgetArt.segmentedProgressBar(context, 280f, 8f, slotStates, palette)

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_meds_timeline)
                WidgetTheme.applyCardBg(views, R.id.wm_root, palette, pill = false)

                views.setTextColor(R.id.wm_title, palette.ink)
                views.setTextColor(R.id.wm_progress_pill, if (allDone) palette.normalFg else palette.primary)
                WidgetTheme.applyPillBg(
                    views,
                    R.id.wm_progress_pill,
                    if (allDone) palette.normalBg else palette.primarySoft,
                )

                views.setImageViewBitmap(R.id.wm_progress_bar, barBmp)
                views.setTextColor(R.id.wm_slot_am, if ("morning" in takenSlots) palette.normalFg else if (focusSlot == "morning") palette.primary else palette.inkMuted)
                views.setTextColor(R.id.wm_slot_pm, if ("afternoon" in takenSlots) palette.normalFg else if (focusSlot == "afternoon") palette.primary else palette.inkMuted)
                views.setTextColor(R.id.wm_slot_nt, if ("night" in takenSlots) palette.normalFg else if (focusSlot == "night") palette.primary else palette.inkMuted)

                WidgetTheme.applyChipBg(views, R.id.wm_dose_box, palette.subtle)
                views.setTextColor(R.id.wm_dose_title, palette.ink)
                views.setTextColor(R.id.wm_dose_sub, palette.inkMuted)

                if (snapshot == null) {
                    views.setTextViewText(R.id.wm_progress_pill, "Sign in")
                    views.setTextViewText(R.id.wm_dose_title, "Open VaultMed to sync medicines")
                    views.setTextViewText(R.id.wm_dose_sub, "Morning · Afternoon · Night timeline")
                    views.setTextViewText(R.id.wm_action_label, "Open")
                    WidgetTheme.applyPillBg(views, R.id.wm_action_btn, palette.primary)
                    views.setTextColor(R.id.wm_action_label, palette.onPrimary)
                    views.setImageViewResource(R.id.wm_action_icon, R.drawable.ic_widget_check)
                    views.setInt(R.id.wm_action_icon, "setColorFilter", palette.onPrimary)
                    views.setOnClickPendingIntent(
                        R.id.wm_action_btn,
                        WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_MEDS, 5201),
                    )
                } else if (totalScheduled == 0) {
                    views.setTextViewText(R.id.wm_progress_pill, "No doses")
                    views.setTextViewText(R.id.wm_dose_title, "No scheduled medicines yet")
                    views.setTextViewText(R.id.wm_dose_sub, "Tap to add your daily prescriptions")
                    views.setTextViewText(R.id.wm_action_label, "Add")
                    WidgetTheme.applyPillBg(views, R.id.wm_action_btn, palette.primarySoft)
                    views.setTextColor(R.id.wm_action_label, palette.primary)
                    views.setImageViewResource(R.id.wm_action_icon, R.drawable.ic_widget_doctor)
                    views.setInt(R.id.wm_action_icon, "setColorFilter", palette.primary)
                    views.setOnClickPendingIntent(
                        R.id.wm_action_btn,
                        WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_MEDS, 5202),
                    )
                } else {
                    views.setTextViewText(
                        R.id.wm_progress_pill,
                        if (allDone) "All done ✓" else "$totalTaken/$totalScheduled done",
                    )
                    val slotName = WidgetData.slotLabel(focusSlot)
                    if (hideDetails) {
                        views.setTextViewText(
                            R.id.wm_dose_title,
                            if (allDone) "All doses logged today" else "${focusMeds.size} $slotName dose${if (focusMeds.size == 1) "" else "s"} ready",
                        )
                        views.setTextViewText(R.id.wm_dose_sub, "Names hidden by privacy setting")
                    } else {
                        val names = focusMeds.take(2).joinToString(" · ") {
                            val str = it.strength?.takeIf { s -> s.isNotBlank() }?.let { s -> " $s" } ?: ""
                            "${it.brandName}$str"
                        } + if (focusMeds.size > 2) " +${focusMeds.size - 2}" else ""
                        val cue = focusMeds.mapNotNull { WidgetData.foodCue(it.foodNote).takeIf { c -> c.isNotBlank() } }.firstOrNull()
                        views.setTextViewText(
                            R.id.wm_dose_title,
                            if (allDone) "$slotName · Complete" else names,
                        )
                        views.setTextViewText(
                            R.id.wm_dose_sub,
                            if (allDone) "Every scheduled medicine logged today"
                            else listOfNotNull(slotName, cue).joinToString(" · "),
                        )
                    }

                    if (focusTaken) {
                        WidgetTheme.applyPillBg(views, R.id.wm_action_btn, palette.normalBg)
                        views.setTextColor(R.id.wm_action_label, palette.normalFg)
                        views.setTextViewText(R.id.wm_action_label, "Taken")
                        views.setImageViewResource(R.id.wm_action_icon, R.drawable.ic_widget_check)
                        views.setInt(R.id.wm_action_icon, "setColorFilter", palette.normalFg)
                    } else {
                        WidgetTheme.applyPillBg(views, R.id.wm_action_btn, palette.primary)
                        views.setTextColor(R.id.wm_action_label, palette.onPrimary)
                        views.setTextViewText(R.id.wm_action_label, "Mark Taken")
                        views.setImageViewResource(R.id.wm_action_icon, R.drawable.ic_widget_check)
                        views.setInt(R.id.wm_action_icon, "setColorFilter", palette.onPrimary)
                    }
                    views.setOnClickPendingIntent(
                        R.id.wm_action_btn,
                        WidgetActions.toggleSlotBroadcast(context, focusSlot, 5210),
                    )
                }

                views.setOnClickPendingIntent(
                    R.id.wm_root,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_MEDS, 5200),
                )
                views.setOnClickPendingIntent(
                    R.id.wm_dose_box,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_MEDS, 5203),
                )
                mgr.updateAppWidget(widgetId, views)
            }
        }
    }
}
