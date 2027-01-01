package app.vaultmed.android.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import androidx.core.graphics.PathParser
import app.vaultmed.android.MainActivity
import app.vaultmed.android.R
import app.vaultmed.android.data.DocumentDto
import app.vaultmed.android.data.MedicineDto
import app.vaultmed.android.data.SupabaseProvider
import app.vaultmed.android.data.VaultSnapshot
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Synchronous lightweight bridge between DataStore preferences,
 * daily medication check-offs, and all VaultMed home-screen widgets.
 */
object WidgetPrefs {
    private const val PREFS_NAME = "vaultmed_widget_prefs"
    private const val KEY_DARK_MODE = "dark_mode_override" // -1 = system, 0 = light, 1 = dark
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_HIDE_DETAILS = "hide_widget_details"
    private const val KEY_TAKEN_DATE = "taken_date"
    private const val KEY_TAKEN_SLOTS = "taken_slots"

    private fun sp(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun syncFromApp(
        context: Context,
        darkTheme: Boolean?,
        dynamicColor: Boolean,
        hideDetails: Boolean,
    ) {
        val darkInt = when (darkTheme) {
            null -> -1
            false -> 0
            true -> 1
        }
        sp(context).edit()
            .putInt(KEY_DARK_MODE, darkInt)
            .putBoolean(KEY_DYNAMIC_COLOR, dynamicColor)
            .putBoolean(KEY_HIDE_DETAILS, hideDetails)
            .apply()
        WidgetUpdater.refreshAll(context)
    }

    fun setDarkTheme(context: Context, darkTheme: Boolean) {
        sp(context).edit().putInt(KEY_DARK_MODE, if (darkTheme) 1 else 0).apply()
        WidgetUpdater.refreshAll(context)
    }

    fun setDynamicColor(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_DYNAMIC_COLOR, enabled).apply()
        WidgetUpdater.refreshAll(context)
    }

    fun setHideDetails(context: Context, enabled: Boolean) {
        sp(context).edit().putBoolean(KEY_HIDE_DETAILS, enabled).apply()
        WidgetUpdater.refreshAll(context)
    }

    fun isHideDetails(context: Context): Boolean =
        sp(context).getBoolean(KEY_HIDE_DETAILS, false)

    fun isDynamicColor(context: Context): Boolean =
        sp(context).getBoolean(KEY_DYNAMIC_COLOR, false)

    fun isDarkResolved(context: Context): Boolean = when (sp(context).getInt(KEY_DARK_MODE, -1)) {
        1 -> true
        0 -> false
        else -> {
            val mask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            mask == Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun todayKey(): String = LocalDate.now().toString()

    fun takenSlotsToday(context: Context): Set<String> {
        val prefs = sp(context)
        val storedDate = prefs.getString(KEY_TAKEN_DATE, null)
        if (storedDate != todayKey()) return emptySet()
        return prefs.getStringSet(KEY_TAKEN_SLOTS, emptySet())?.toSet() ?: emptySet()
    }

    fun markSlotTaken(context: Context, slot: String, taken: Boolean = true) {
        val today = todayKey()
        val current = takenSlotsToday(context).toMutableSet()
        val clean = slot.lowercase(Locale.ROOT)
        if (taken) current.add(clean) else current.remove(clean)
        sp(context).edit()
            .putString(KEY_TAKEN_DATE, today)
            .putStringSet(KEY_TAKEN_SLOTS, current)
            .apply()
        WidgetUpdater.refreshAll(context)
    }

    fun toggleSlotTaken(context: Context, slot: String) {
        val clean = slot.lowercase(Locale.ROOT)
        val isTaken = clean in takenSlotsToday(context)
        markSlotTaken(context, clean, taken = !isTaken)
    }
}

/**
 * Exact VaultMed DESIGN.md v4.0 colors for Morning Lagoon (Day),
 * Clear Night (OLED Slate), and optional Android 12+ Material You.
 */
data class WidgetPalette(
    val isDark: Boolean,
    val isDynamic: Boolean,
    val surface: Int,
    val subtle: Int,
    val border: Int,
    val ink: Int,
    val inkSecondary: Int,
    val inkMuted: Int,
    val primary: Int,
    val onPrimary: Int,
    val primarySoft: Int,
    val iconTile: Int,
    val coralHeart: Int,
    val normalFg: Int,
    val normalBg: Int,
    val watchFg: Int,
    val watchBg: Int,
    val alertFg: Int,
    val alertBg: Int,
)

object WidgetTheme {
    fun resolve(context: Context): WidgetPalette {
        val isDark = WidgetPrefs.isDarkResolved(context)
        val useDynamic = WidgetPrefs.isDynamicColor(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        val base = if (isDark) {
            WidgetPalette(
                isDark = true,
                isDynamic = false,
                surface = 0xFF171C1F.toInt(),
                subtle = 0xFF20272B.toInt(),
                border = 0xFF262F34.toInt(),
                ink = 0xFFF2F5F7.toInt(),
                inkSecondary = 0xFFCED6DA.toInt(),
                inkMuted = 0xFF95A3AA.toInt(),
                primary = 0xFF2EB0C2.toInt(),
                onPrimary = 0xFF081619.toInt(),
                primarySoft = 0xFF172D32.toInt(),
                iconTile = 0xFF1A9FB4.toInt(),
                coralHeart = 0xFFFF786B.toInt(),
                normalFg = 0xFF6EE7A8.toInt(),
                normalBg = 0xFF13291E.toInt(),
                watchFg = 0xFFFCD34D.toInt(),
                watchBg = 0xFF2D2312.toInt(),
                alertFg = 0xFFFCA5A5.toInt(),
                alertBg = 0xFF311B1D.toInt(),
            )
        } else {
            WidgetPalette(
                isDark = false,
                isDynamic = false,
                surface = 0xFFFFFFFF.toInt(),
                subtle = 0xFFF3F7F8.toInt(),
                border = 0xFFD5E2E5.toInt(),
                ink = 0xFF102B31.toInt(),
                inkSecondary = 0xFF335158.toInt(),
                inkMuted = 0xFF567379.toInt(),
                primary = 0xFF0F6D7C.toInt(),
                onPrimary = 0xFFFFFFFF.toInt(),
                primarySoft = 0xFFE3F2F5.toInt(),
                iconTile = 0xFF158A9C.toInt(),
                coralHeart = 0xFFF06B60.toInt(),
                normalFg = 0xFF15693A.toInt(),
                normalBg = 0xFFE3F7EC.toInt(),
                watchFg = 0xFF9A5B06.toInt(),
                watchBg = 0xFFFEF4DC.toInt(),
                alertFg = 0xFFC93B32.toInt(),
                alertBg = 0xFFFFF0EE.toInt(),
            )
        }

        if (!useDynamic) return base

        return runCatching {
            fun c(resId: Int) = ContextCompat.getColor(context, resId)
            if (isDark) {
                base.copy(
                    isDynamic = true,
                    surface = c(android.R.color.system_neutral1_900),
                    subtle = c(android.R.color.system_neutral1_800),
                    border = c(android.R.color.system_neutral2_700),
                    ink = c(android.R.color.system_neutral1_50),
                    inkSecondary = c(android.R.color.system_neutral1_200),
                    inkMuted = c(android.R.color.system_neutral2_300),
                    primary = c(android.R.color.system_accent1_200),
                    onPrimary = c(android.R.color.system_accent1_900),
                    primarySoft = c(android.R.color.system_accent1_800),
                    iconTile = c(android.R.color.system_accent1_400),
                )
            } else {
                base.copy(
                    isDynamic = true,
                    surface = c(android.R.color.system_neutral1_10),
                    subtle = c(android.R.color.system_neutral1_50),
                    border = c(android.R.color.system_neutral2_200),
                    ink = c(android.R.color.system_neutral1_900),
                    inkSecondary = c(android.R.color.system_neutral1_700),
                    inkMuted = c(android.R.color.system_neutral2_600),
                    primary = c(android.R.color.system_accent1_700),
                    onPrimary = c(android.R.color.system_neutral1_0),
                    primarySoft = c(android.R.color.system_accent1_100),
                    iconTile = c(android.R.color.system_accent1_600),
                )
            }
        }.getOrDefault(base)
    }

    /** Apply outer card background with crisp border (Light/Dark) or Material You tint. */
    fun applyCardBg(views: RemoteViews, viewId: Int, palette: WidgetPalette, pill: Boolean = false) {
        if (palette.isDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setInt(
                viewId,
                "setBackgroundResource",
                if (pill) R.drawable.widget_pill_solid else R.drawable.widget_card_solid,
            )
            views.setColorStateList(viewId, "setBackgroundTintList", ColorStateList.valueOf(palette.surface))
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                views.setColorStateList(viewId, "setBackgroundTintList", null)
            }
            val res = when {
                pill && palette.isDark -> R.drawable.widget_pill_dark
                pill -> R.drawable.widget_pill_light
                palette.isDark -> R.drawable.widget_card_dark
                else -> R.drawable.widget_card_light
            }
            views.setInt(viewId, "setBackgroundResource", res)
        }
    }

    private fun isDarkColor(color: Int): Boolean {
        val r = (color shr 16) and 0xFF
        val g = (color shr 8) and 0xFF
        val b = color and 0xFF
        val lum = 0.299 * r + 0.587 * g + 0.114 * b
        return lum < 128.0
    }

    /** Apply concentric 12dp inner chip / tile background (API 26–36 safe). */
    fun applyChipBg(views: RemoteViews, viewId: Int, fillColor: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setInt(viewId, "setBackgroundResource", R.drawable.widget_tile_solid)
            views.setColorStateList(viewId, "setBackgroundTintList", ColorStateList.valueOf(fillColor))
        } else {
            views.setInt(
                viewId,
                "setBackgroundResource",
                if (isDarkColor(fillColor)) R.drawable.widget_tile_dark else R.drawable.widget_tile_light,
            )
        }
    }

    /** Apply pill button / badge background (API 26–36 safe). */
    fun applyPillBg(views: RemoteViews, viewId: Int, fillColor: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setInt(viewId, "setBackgroundResource", R.drawable.widget_pill_solid)
            views.setColorStateList(viewId, "setBackgroundTintList", ColorStateList.valueOf(fillColor))
        } else {
            views.setInt(
                viewId,
                "setBackgroundResource",
                if (isDarkColor(fillColor)) R.drawable.widget_pill_soft_dark else R.drawable.widget_pill_soft_light,
            )
        }
    }
}

object WidgetActions {
    const val ACTION_OPEN_SCAN = "app.vaultmed.android.WIDGET_SCAN"
    const val ACTION_OPEN_UPLOAD = "app.vaultmed.android.WIDGET_UPLOAD"
    const val ACTION_OPEN_SEARCH = "app.vaultmed.android.WIDGET_SEARCH"
    const val ACTION_OPEN_STATS = "app.vaultmed.android.WIDGET_STATS"
    const val ACTION_OPEN_MEDS = "app.vaultmed.android.WIDGET_MEDS"
    const val ACTION_OPEN_DOCTOR = "app.vaultmed.android.WIDGET_DOCTOR"
    const val ACTION_OPEN_MEMBER = "app.vaultmed.android.WIDGET_MEMBER"
    const val ACTION_OPEN_DOC = "app.vaultmed.android.WIDGET_DOC"
    const val ACTION_OPEN_HOME = "app.vaultmed.android.WIDGET_HOME"
    const val ACTION_TOGGLE_SLOT = "app.vaultmed.android.WIDGET_TOGGLE_MED_SLOT"

    const val EXTRA_MEMBER_ID = "widget_member_id"
    const val EXTRA_DOC_ID = "widget_doc_id"
    const val EXTRA_SLOT = "widget_med_slot"

    fun launchIntent(
        context: Context,
        action: String,
        requestCode: Int,
        memberId: String? = null,
        docId: String? = null,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!memberId.isNullOrBlank()) putExtra(EXTRA_MEMBER_ID, memberId)
            if (!docId.isNullOrBlank()) putExtra(EXTRA_DOC_ID, docId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun toggleSlotBroadcast(context: Context, slot: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, MedsTimelineWidgetProvider::class.java).apply {
            action = ACTION_TOGGLE_SLOT
            putExtra(EXTRA_SLOT, slot)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

data class NextFollowUpInfo(
    val doc: DocumentDto,
    val memberName: String,
    val memberInitials: String,
    val daysUntil: Long,
    val badgeText: String,
    val titleText: String,
)

object WidgetData {
    val SLOTS = listOf("morning", "afternoon", "night")

    fun loadSnapshot(context: Context): VaultSnapshot? = runCatching {
        val f = File(context.filesDir, "vault_cache_v2.json")
        if (!f.exists()) null else SupabaseProvider.json.decodeFromString<VaultSnapshot>(f.readText())
    }.getOrNull()

    fun currentSlot(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "morning"
            in 12..16 -> "afternoon"
            else -> "night"
        }
    }

    fun slotLabel(slot: String): String = when (slot.lowercase(Locale.ROOT)) {
        "morning" -> "Morning"
        "afternoon" -> "Afternoon"
        "night" -> "Night"
        else -> slot.replaceFirstChar { it.uppercase() }
    }

    fun activeMedsForSlot(snapshot: VaultSnapshot?, slot: String): List<MedicineDto> =
        snapshot?.medicines
            ?.filter { it.active && it.deletedAt.isNullOrBlank() && it.timing.any { t -> t.equals(slot, ignoreCase = true) } }
            .orEmpty()

    fun foodCue(foodNote: String?): String = when (foodNote?.lowercase(Locale.ROOT)) {
        "before_food" -> "Before food"
        "after_food" -> "After food"
        else -> ""
    }

    fun nextFollowUp(snapshot: VaultSnapshot?): NextFollowUpInfo? {
        snapshot ?: return null
        val today = LocalDate.now()
        val memberMap = snapshot.members.associateBy { it.id }
        val candidates = snapshot.documents
            .filter { it.deletedAt.isNullOrBlank() && !it.followUpDate.isNullOrBlank() }
            .mapNotNull { doc ->
                val date = runCatching { LocalDate.parse(doc.followUpDate!!.take(10)) }.getOrNull()
                    ?: return@mapNotNull null
                val diff = ChronoUnit.DAYS.between(today, date)
                if (diff < 0) null else Triple(doc, date, diff)
            }
            .sortedBy { it.third }

        val (doc, date, diff) = candidates.firstOrNull() ?: return null
        val member = memberMap[doc.memberId]
        val badge = when (diff) {
            0L -> "Today"
            1L -> "Tomorrow"
            in 2L..30L -> "In ${diff}d"
            else -> date.format(DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH))
        }
        val title = doc.clinicName?.takeIf { it.isNotBlank() }
            ?: doc.doctorName?.takeIf { it.isNotBlank() }?.let { "Dr. ${it.removePrefix("Dr. ").removePrefix("Dr ")}" }
            ?: doc.displayTitle
        return NextFollowUpInfo(
            doc = doc,
            memberName = member?.fullName ?: "Family",
            memberInitials = member?.initials ?: "FM",
            daysUntil = diff,
            badgeText = badge,
            titleText = title,
        )
    }

    fun outOfRangeLabCount(snapshot: VaultSnapshot?): Int =
        snapshot?.documents
            ?.filter { it.deletedAt.isNullOrBlank() }
            ?.sumOf { doc ->
                doc.labValues.count { v ->
                    v.flag.equals("high", ignoreCase = true) || v.flag.equals("low", ignoreCase = true)
                }
            } ?: 0
}

/**
 * Tiny density-scaled Canvas helpers so widgets share the exact
 * Care Pocket Heart geometry, circular avatars, and segmented progress bar
 * with razor-sharp rendering and minimal memory.
 */
object WidgetArt {
    private const val SHIELD_PATH =
        "M54,25C54,25 40.5,29.8 33.5,31.2C31.4,31.6 30,33.4 30,35.5V51.8C30,65.4 39.2,76.4 52.2,81.4C53.4,81.9 54.6,81.9 55.8,81.4C68.8,76.4 78,65.4 78,51.8V35.5C78,33.4 76.6,31.6 74.5,31.2C67.5,29.8 54,25 54,25Z"
    private const val CROSS_PATH =
        "M50.5,41.5H57.5C58.6,41.5 59.5,42.4 59.5,43.5V48.5H64.5C65.6,48.5 66.5,49.4 66.5,50.5V57.5C66.5,58.6 65.6,59.5 64.5,59.5H59.5V64.5C59.5,65.6 58.6,66.5 57.5,66.5H50.5C49.4,66.5 48.5,65.6 48.5,64.5V59.5H43.5C42.4,59.5 41.5,58.6 41.5,57.5V50.5C41.5,49.4 42.4,48.5 43.5,48.5H48.5V43.5C48.5,42.4 49.4,41.5 50.5,41.5Z"

    private fun px(context: Context, dp: Float): Int =
        (dp * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(1)

    fun carePocketHeartBadge(context: Context, sizeDp: Float, palette: WidgetPalette): Bitmap {
        val size = px(context, sizeDp)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Smooth Morning Lagoon gradient container matching launcher icon
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            0xFF1791A4.toInt(), 0xFF0C6170.toInt(),
            android.graphics.Shader.TileMode.CLAMP,
        )
        val r = size * 0.28f
        canvas.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), r, r, paint)
        paint.shader = null

        val s = size / 108f
        canvas.save()
        canvas.scale(s, s)
        canvas.translate(54f, 53.5f)
        canvas.scale(1.18f, 1.18f)
        canvas.translate(-54f, -53.5f)

        runCatching {
            val shield = PathParser.createPathFromPathData(SHIELD_PATH)
            paint.color = 0xFFFFFFFF.toInt()
            canvas.drawPath(shield, paint)
            canvas.translate(0f, -1f)
            val cross = PathParser.createPathFromPathData(CROSS_PATH)
            paint.color = 0xFFF06B60.toInt()
            canvas.drawPath(cross, paint)
        }
        canvas.restore()
        return bmp
    }

    fun avatarCircle(
        context: Context,
        initials: String,
        sizeDp: Float,
        bgColor: Int,
        fgColor: Int,
        borderColor: Int? = null,
    ): Bitmap {
        val size = px(context, sizeDp)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = size / 2f
        val cy = size / 2f
        val radius = size / 2f - 1f

        paint.color = bgColor
        canvas.drawCircle(cx, cy, radius, paint)

        if (borderColor != null) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = px(context, 1.2f).toFloat()
            paint.color = borderColor
            canvas.drawCircle(cx, cy, radius - paint.strokeWidth / 2f, paint)
            paint.style = Paint.Style.FILL
        }

        paint.color = fgColor
        paint.textAlign = Paint.Align.CENTER
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = size * 0.36f
        val fm = paint.fontMetrics
        val baseline = cy - (fm.ascent + fm.descent) / 2f
        canvas.drawText(initials.take(2).uppercase(Locale.ROOT), cx, baseline, paint)
        return bmp
    }

    /**
     * 3-segment Morning / Afternoon / Night pill progress bar.
     * States: 2 = taken, 1 = active/due now, 0 = upcoming/empty.
     */
    fun segmentedProgressBar(
        context: Context,
        widthDp: Float,
        heightDp: Float,
        slotStates: List<Int>,
        palette: WidgetPalette,
    ): Bitmap {
        val w = px(context, widthDp)
        val h = px(context, heightDp)
        val gap = px(context, 6f).toFloat()
        val count = slotStates.size.coerceAtLeast(1)
        val segW = (w - gap * (count - 1)) / count
        val r = h / 2f

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        slotStates.forEachIndexed { idx, state ->
            paint.color = when (state) {
                2 -> palette.normalFg
                1 -> palette.primary
                else -> palette.subtle
            }
            val left = idx * (segW + gap)
            canvas.drawRoundRect(RectF(left, 0f, left + segW, h.toFloat()), r, r, paint)
        }
        return bmp
    }
}

object WidgetUpdater {
    fun refreshAll(context: Context) {
        runCatching {
            val appCtx = context.applicationContext
            val mgr = AppWidgetManager.getInstance(appCtx)

            val glanceIds = mgr.getAppWidgetIds(ComponentName(appCtx, VaultMedWidgetProvider::class.java))
            if (glanceIds.isNotEmpty()) {
                VaultMedWidgetProvider.updateAll(appCtx, mgr, glanceIds)
            }

            val medsIds = mgr.getAppWidgetIds(ComponentName(appCtx, MedsTimelineWidgetProvider::class.java))
            if (medsIds.isNotEmpty()) {
                MedsTimelineWidgetProvider.updateAll(appCtx, mgr, medsIds)
            }

            val captureIds = mgr.getAppWidgetIds(ComponentName(appCtx, QuickCaptureWidgetProvider::class.java))
            if (captureIds.isNotEmpty()) {
                QuickCaptureWidgetProvider.updateAll(appCtx, mgr, captureIds)
            }

            val familyIds = mgr.getAppWidgetIds(ComponentName(appCtx, FamilyVisitsWidgetProvider::class.java))
            if (familyIds.isNotEmpty()) {
                FamilyVisitsWidgetProvider.updateAll(appCtx, mgr, familyIds)
            }
        }
    }
}
