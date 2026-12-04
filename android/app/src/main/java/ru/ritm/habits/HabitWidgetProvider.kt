package ru.ritm.habits

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.ComponentName
import android.content.Intent
import android.app.PendingIntent
import android.widget.RemoteViews
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HabitWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }
    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, HabitWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }
        private fun updateOne(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_habit)
            val launch = Intent(context, MainActivity::class.java)
            val pending = PendingIntent.getActivity(context, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            val raw = context.getSharedPreferences("ritm_widget", Context.MODE_PRIVATE).getString("data", null)
            try {
                if (raw.isNullOrBlank()) throw IllegalStateException("No data")
                val data = JSONObject(raw)
                val habits = data.optJSONArray("h")
                val checks = data.optJSONObject("c")
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                val todayChecks = checks?.optJSONObject(today)
                val count = habits?.length() ?: 0
                var done = 0
                val rowIds = intArrayOf(R.id.widget_habit_1, R.id.widget_habit_2, R.id.widget_habit_3, R.id.widget_habit_4)
                for (i in 0 until count) {
                    val h = habits!!.optJSONObject(i) ?: continue
                    if (todayChecks?.optBoolean(h.optString("id"), false) == true) done++
                }
                val pct = if (count == 0) 0 else done * 100 / count
                views.setTextViewText(R.id.widget_percent, "$pct%")
                views.setTextViewText(R.id.widget_summary, "$done из $count привычек выполнено")
                views.setProgressBar(R.id.widget_progress, 100, pct, false)
                for (i in rowIds.indices) {
                    if (i < count) {
                        val h = habits!!.optJSONObject(i)
                        val name = h?.optString("n", "Привычка") ?: "Привычка"
                        val checked = todayChecks?.optBoolean(h?.optString("id"), false) == true
                        views.setTextViewText(rowIds[i], (if (checked) "✓ " else "○ ") + name)
                    } else views.setTextViewText(rowIds[i], "")
                }
            } catch (_: Exception) {
                views.setTextViewText(R.id.widget_percent, "—")
                views.setTextViewText(R.id.widget_summary, "Открой приложение, чтобы обновить данные")
                views.setProgressBar(R.id.widget_progress, 100, 0, false)
                rowIds.forEach { views.setTextViewText(it, "") }
            }
            manager.updateAppWidget(id, views)
        }
    }
}
