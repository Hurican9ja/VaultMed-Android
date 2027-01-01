package app.vaultmed.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import app.vaultmed.android.R

class QuickCaptureWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun updateAll(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val palette = WidgetTheme.resolve(context)
            val markBmp = WidgetArt.carePocketHeartBadge(context, 30f, palette)

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_quick_capture)
                WidgetTheme.applyCardBg(views, R.id.wc_root, palette, pill = true)

                views.setImageViewBitmap(R.id.wc_brand_mark, markBmp)
                views.setTextColor(R.id.wc_hint, palette.inkMuted)

                WidgetTheme.applyPillBg(views, R.id.wc_btn_upload, palette.subtle)
                views.setImageViewResource(R.id.wc_btn_upload_icon, R.drawable.ic_widget_upload)
                views.setInt(R.id.wc_btn_upload_icon, "setColorFilter", palette.inkSecondary)

                WidgetTheme.applyPillBg(views, R.id.wc_btn_scan, palette.primary)
                views.setImageViewResource(R.id.wc_btn_scan_icon, R.drawable.ic_widget_scan)
                views.setInt(R.id.wc_btn_scan_icon, "setColorFilter", palette.onPrimary)

                views.setOnClickPendingIntent(
                    R.id.wc_root,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_SEARCH, 5300),
                )
                views.setOnClickPendingIntent(
                    R.id.wc_search_area,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_SEARCH, 5301),
                )
                views.setOnClickPendingIntent(
                    R.id.wc_btn_upload,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_UPLOAD, 5302),
                )
                views.setOnClickPendingIntent(
                    R.id.wc_btn_scan,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_SCAN, 5303),
                )
                mgr.updateAppWidget(widgetId, views)
            }
        }
    }
}
