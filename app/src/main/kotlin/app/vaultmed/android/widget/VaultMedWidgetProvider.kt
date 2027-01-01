package app.vaultmed.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import app.vaultmed.android.R

class VaultMedWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun refreshAll(context: Context) = WidgetUpdater.refreshAll(context)

        fun updateAll(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val palette = WidgetTheme.resolve(context)
            val snapshot = WidgetData.loadSnapshot(context)
            val hideDetails = WidgetPrefs.isHideDetails(context)
            val markBmp = WidgetArt.carePocketHeartBadge(context, 24f, palette)

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_vaultmed)
                WidgetTheme.applyCardBg(views, R.id.wg_root, palette, pill = false)

                views.setImageViewBitmap(R.id.wg_brand_mark, markBmp)
                views.setTextColor(R.id.wg_title, palette.ink)
                views.setTextColor(R.id.wg_badge, palette.primary)
                WidgetTheme.applyPillBg(views, R.id.wg_badge, palette.primarySoft)

                // KPI tiles (concentric 12dp subtle surface)
                WidgetTheme.applyChipBg(views, R.id.wg_tile_reports, palette.subtle)
                WidgetTheme.applyChipBg(views, R.id.wg_tile_meds, palette.subtle)
                views.setTextColor(R.id.wg_reports_value, palette.ink)
                views.setTextColor(R.id.wg_reports_label, palette.inkMuted)
                views.setTextColor(R.id.wg_meds_value, palette.ink)
                views.setTextColor(R.id.wg_meds_label, palette.inkMuted)

                // Quick action pills
                WidgetTheme.applyPillBg(views, R.id.wg_btn_scan, palette.primary)
                views.setImageViewResource(R.id.wg_btn_scan_icon, R.drawable.ic_widget_scan)
                views.setInt(R.id.wg_btn_scan_icon, "setColorFilter", palette.onPrimary)
                views.setTextColor(R.id.wg_btn_scan_label, palette.onPrimary)

                WidgetTheme.applyPillBg(views, R.id.wg_btn_search, palette.subtle)
                views.setImageViewResource(R.id.wg_btn_search_icon, R.drawable.ic_widget_search)
                views.setInt(R.id.wg_btn_search_icon, "setColorFilter", palette.inkSecondary)
                views.setTextColor(R.id.wg_btn_search_label, palette.inkSecondary)

                WidgetTheme.applyPillBg(views, R.id.wg_btn_stats, palette.subtle)
                views.setImageViewResource(R.id.wg_btn_stats_icon, R.drawable.ic_widget_stats)
                views.setInt(R.id.wg_btn_stats_icon, "setColorFilter", palette.inkSecondary)
                views.setTextColor(R.id.wg_btn_stats_label, palette.inkSecondary)

                if (snapshot != null) {
                    val docCount = snapshot.documents.count { it.deletedAt.isNullOrBlank() }
                    val medCount = snapshot.medicines.count { it.active && it.deletedAt.isNullOrBlank() }
                    val nextVisit = WidgetData.nextFollowUp(snapshot)

                    views.setTextViewText(R.id.wg_title, "VaultMed")
                    views.setViewVisibility(R.id.wg_badge, View.VISIBLE)
                    if (hideDetails) {
                        views.setTextViewText(R.id.wg_badge, "Private")
                        views.setTextViewText(R.id.wg_reports_value, docCount.toString())
                        views.setTextViewText(R.id.wg_reports_label, "Records")
                        views.setTextViewText(R.id.wg_meds_value, "••")
                        views.setTextViewText(R.id.wg_meds_label, "Protected")
                    } else {
                        views.setTextViewText(
                            R.id.wg_badge,
                            nextVisit?.let { "Visit ${it.badgeText}" } ?: "${snapshot.members.size} profiles",
                        )
                        views.setTextViewText(R.id.wg_reports_value, docCount.toString())
                        views.setTextViewText(R.id.wg_reports_label, "Health Reports")
                        views.setTextViewText(R.id.wg_meds_value, medCount.toString())
                        views.setTextViewText(R.id.wg_meds_label, "Active Meds")
                    }
                } else {
                    views.setTextViewText(R.id.wg_title, "VaultMed")
                    views.setTextViewText(R.id.wg_badge, "Sign in")
                    views.setTextViewText(R.id.wg_reports_value, "—")
                    views.setTextViewText(R.id.wg_reports_label, "Health Reports")
                    views.setTextViewText(R.id.wg_meds_value, "—")
                    views.setTextViewText(R.id.wg_meds_label, "Active Meds")
                }

                views.setOnClickPendingIntent(
                    R.id.wg_root,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_HOME, 5100),
                )
                views.setOnClickPendingIntent(
                    R.id.wg_tile_reports,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_HOME, 5101),
                )
                views.setOnClickPendingIntent(
                    R.id.wg_tile_meds,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_MEDS, 5102),
                )
                views.setOnClickPendingIntent(
                    R.id.wg_btn_scan,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_SCAN, 5103),
                )
                views.setOnClickPendingIntent(
                    R.id.wg_btn_search,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_SEARCH, 5104),
                )
                views.setOnClickPendingIntent(
                    R.id.wg_btn_stats,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_STATS, 5105),
                )
                mgr.updateAppWidget(widgetId, views)
            }
        }
    }
}
