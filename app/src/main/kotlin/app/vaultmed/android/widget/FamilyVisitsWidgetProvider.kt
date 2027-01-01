package app.vaultmed.android.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import app.vaultmed.android.R

class FamilyVisitsWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private val AVATAR_SLOTS = listOf(
            R.id.wf_avatar_0,
            R.id.wf_avatar_1,
            R.id.wf_avatar_2,
            R.id.wf_avatar_3,
        )

        fun updateAll(context: Context, mgr: AppWidgetManager, ids: IntArray) {
            val palette = WidgetTheme.resolve(context)
            val snapshot = WidgetData.loadSnapshot(context)
            val hideDetails = WidgetPrefs.isHideDetails(context)
            val members = snapshot?.members.orEmpty()
            val nextVisit = WidgetData.nextFollowUp(snapshot)
            val alertLabCount = WidgetData.outOfRangeLabCount(snapshot)

            val avatarBgPalette = listOf(
                palette.primarySoft to palette.primary,
                palette.normalBg to palette.normalFg,
                palette.watchBg to palette.watchFg,
                palette.alertBg to palette.alertFg,
            )

            ids.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_family_visits)
                WidgetTheme.applyCardBg(views, R.id.wf_root, palette, pill = false)

                views.setTextColor(R.id.wf_title, palette.ink)
                WidgetTheme.applyPillBg(views, R.id.wf_doctor_btn, palette.primarySoft)
                views.setImageViewResource(R.id.wf_doctor_icon, R.drawable.ic_widget_doctor)
                views.setInt(R.id.wf_doctor_icon, "setColorFilter", palette.primary)
                views.setTextColor(R.id.wf_doctor_label, palette.primary)

                // Populate up to 4 circular member avatar buttons
                AVATAR_SLOTS.forEachIndexed { idx, viewId ->
                    val member = members.getOrNull(idx)
                    if (member != null) {
                        val (bg, fg) = avatarBgPalette[idx % avatarBgPalette.size]
                        val bmp = WidgetArt.avatarCircle(context, member.initials, 36f, bg, fg, palette.border)
                        views.setViewVisibility(viewId, View.VISIBLE)
                        views.setImageViewBitmap(viewId, bmp)
                        views.setContentDescription(viewId, member.fullName)
                        views.setOnClickPendingIntent(
                            viewId,
                            WidgetActions.launchIntent(
                                context = context,
                                action = WidgetActions.ACTION_OPEN_MEMBER,
                                requestCode = 5410 + idx,
                                memberId = member.id,
                            ),
                        )
                    } else {
                        views.setViewVisibility(viewId, View.GONE)
                    }
                }

                // Bottom visit / recent summary bento strip
                WidgetTheme.applyChipBg(views, R.id.wf_visit_card, palette.subtle)
                views.setTextColor(R.id.wf_visit_title, palette.ink)
                views.setTextColor(R.id.wf_visit_sub, palette.inkMuted)
                views.setImageViewResource(R.id.wf_visit_icon, R.drawable.ic_widget_calendar)

                if (snapshot == null) {
                    views.setInt(R.id.wf_visit_icon, "setColorFilter", palette.primary)
                    views.setTextViewText(R.id.wf_visit_title, "Sign in to sync family")
                    views.setTextViewText(R.id.wf_visit_sub, "Quick access & upcoming visits appear here")
                    views.setTextViewText(R.id.wf_visit_badge, "Open")
                    WidgetTheme.applyPillBg(views, R.id.wf_visit_badge, palette.primarySoft)
                    views.setTextColor(R.id.wf_visit_badge, palette.primary)
                    views.setOnClickPendingIntent(
                        R.id.wf_visit_card,
                        WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_HOME, 5401),
                    )
                } else if (nextVisit != null) {
                    views.setInt(R.id.wf_visit_icon, "setColorFilter", palette.primary)
                    if (hideDetails) {
                        views.setTextViewText(R.id.wf_visit_title, "Upcoming follow-up")
                        views.setTextViewText(R.id.wf_visit_sub, "Tap to view details securely")
                    } else {
                        views.setTextViewText(R.id.wf_visit_title, nextVisit.titleText)
                        views.setTextViewText(R.id.wf_visit_sub, "${nextVisit.memberName} · Follow-up")
                    }
                    views.setTextViewText(R.id.wf_visit_badge, nextVisit.badgeText)
                    val soon = nextVisit.daysUntil <= 3
                    WidgetTheme.applyPillBg(views, R.id.wf_visit_badge, if (soon) palette.watchBg else palette.primarySoft)
                    views.setTextColor(R.id.wf_visit_badge, if (soon) palette.watchFg else palette.primary)
                    views.setOnClickPendingIntent(
                        R.id.wf_visit_card,
                        WidgetActions.launchIntent(
                            context = context,
                            action = WidgetActions.ACTION_OPEN_DOC,
                            requestCode = 5402,
                            docId = nextVisit.doc.id,
                        ),
                    )
                } else {
                    val newest = snapshot.documents
                        .filter { it.deletedAt.isNullOrBlank() }
                        .maxByOrNull { it.effectiveDate }
                    if (alertLabCount > 0 && !hideDetails) {
                        views.setInt(R.id.wf_visit_icon, "setColorFilter", palette.alertFg)
                        views.setTextViewText(R.id.wf_visit_title, "$alertLabCount lab value${if (alertLabCount == 1) "" else "s"} to watch")
                        views.setTextViewText(R.id.wf_visit_sub, "No upcoming visit scheduled")
                        views.setTextViewText(R.id.wf_visit_badge, "Stats")
                        WidgetTheme.applyPillBg(views, R.id.wf_visit_badge, palette.alertBg)
                        views.setTextColor(R.id.wf_visit_badge, palette.alertFg)
                        views.setOnClickPendingIntent(
                            R.id.wf_visit_card,
                            WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_STATS, 5403),
                        )
                    } else if (newest != null) {
                        views.setInt(R.id.wf_visit_icon, "setColorFilter", palette.primary)
                        if (hideDetails) {
                            views.setTextViewText(R.id.wf_visit_title, "Latest health record")
                            views.setTextViewText(R.id.wf_visit_sub, "Tap to unlock & inspect")
                        } else {
                            views.setTextViewText(R.id.wf_visit_title, newest.displayTitle)
                            views.setTextViewText(R.id.wf_visit_sub, "Updated ${newest.effectiveDate}")
                        }
                        views.setTextViewText(R.id.wf_visit_badge, "View")
                        WidgetTheme.applyPillBg(views, R.id.wf_visit_badge, palette.primarySoft)
                        views.setTextColor(R.id.wf_visit_badge, palette.primary)
                        views.setOnClickPendingIntent(
                            R.id.wf_visit_card,
                            WidgetActions.launchIntent(
                                context = context,
                                action = WidgetActions.ACTION_OPEN_DOC,
                                requestCode = 5404,
                                docId = newest.id,
                            ),
                        )
                    } else {
                        views.setInt(R.id.wf_visit_icon, "setColorFilter", palette.inkMuted)
                        views.setTextViewText(R.id.wf_visit_title, "All clear")
                        views.setTextViewText(R.id.wf_visit_sub, "No upcoming follow-up visits yet")
                        views.setTextViewText(R.id.wf_visit_badge, "Open")
                        WidgetTheme.applyPillBg(views, R.id.wf_visit_badge, palette.primarySoft)
                        views.setTextColor(R.id.wf_visit_badge, palette.primary)
                        views.setOnClickPendingIntent(
                            R.id.wf_visit_card,
                            WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_HOME, 5405),
                        )
                    }
                }

                views.setOnClickPendingIntent(
                    R.id.wf_doctor_btn,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_DOCTOR, 5406),
                )
                views.setOnClickPendingIntent(
                    R.id.wf_root,
                    WidgetActions.launchIntent(context, WidgetActions.ACTION_OPEN_HOME, 5400),
                )
                mgr.updateAppWidget(widgetId, views)
            }
        }
    }
}
