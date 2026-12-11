package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.calendar.MultiCalendarEngine

class ToolsUtilitiesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        const val ACTION_OPEN_UTILITY_TOOL = "com.example.action.OPEN_UTILITY_TOOL"
        const val EXTRA_UTILITY_TOOL = "extra_utility_tool"

        const val TOOL_CALENDAR = "CALENDAR"
        const val TOOL_NORMAL_CALCULATOR = "NORMAL_CALCULATOR"
        const val TOOL_EMI_CALCULATOR = "EMI_CALCULATOR"
        const val TOOL_GST_CALCULATOR = "GST_CALCULATOR"
        const val TOOL_AGE_CALCULATOR = "AGE_CALCULATOR"

        private const val REQ_HEADER = 5100
        private const val REQ_CALENDAR = 5101
        private const val REQ_CALCULATOR = 5102
        private const val REQ_EMI = 5103
        private const val REQ_GST = 5104
        private const val REQ_AGE = 5105

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, ToolsUtilitiesWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, ToolsUtilitiesWidgetProvider::class.java)
            return runCatching {
                manager.requestPinAppWidget(provider, null, null)
            }.getOrDefault(false)
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_tools_utilities)

            val dateSummary = runCatching {
                val bundle = MultiCalendarEngine.resolveDay(MultiCalendarEngine.todayGregorian())
                val monthShort = MultiCalendarEngine.englishMonths
                    .getOrElse((bundle.gregorian.month - 1).coerceIn(0, 11)) { "" }
                    .take(3)
                "${bundle.gregorian.day} $monthShort ${bundle.gregorian.year} • ${bundle.bangla.dayBanglaDigits} ${bundle.bangla.monthBangla}"
            }.getOrElse {
                context.getString(R.string.widget_tools_default_date)
            }

            views.setTextViewText(R.id.widget_tools_date, dateSummary)

            views.setOnClickPendingIntent(
                R.id.widget_tools_header,
                createToolPendingIntent(context, TOOL_CALENDAR, REQ_HEADER)
            )
            views.setOnClickPendingIntent(
                R.id.widget_tile_calendar,
                createToolPendingIntent(context, TOOL_CALENDAR, REQ_CALENDAR)
            )
            views.setOnClickPendingIntent(
                R.id.widget_tile_calculator,
                createToolPendingIntent(context, TOOL_NORMAL_CALCULATOR, REQ_CALCULATOR)
            )
            views.setOnClickPendingIntent(
                R.id.widget_tile_emi,
                createToolPendingIntent(context, TOOL_EMI_CALCULATOR, REQ_EMI)
            )
            views.setOnClickPendingIntent(
                R.id.widget_tile_gst,
                createToolPendingIntent(context, TOOL_GST_CALCULATOR, REQ_GST)
            )
            views.setOnClickPendingIntent(
                R.id.widget_tile_age,
                createToolPendingIntent(context, TOOL_AGE_CALCULATOR, REQ_AGE)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun createToolPendingIntent(
            context: Context,
            toolKey: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = ACTION_OPEN_UTILITY_TOOL
                putExtra(EXTRA_UTILITY_TOOL, toolKey)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
    }
}
