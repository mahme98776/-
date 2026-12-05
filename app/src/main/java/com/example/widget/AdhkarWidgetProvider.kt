package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

/**
 * #36 Home-screen Adhkar & Tasbih quick-counter AppWidget.
 * Displays rotating authentic dhikr text with an instant +1 Tasbih button directly on the home screen.
 */
class AdhkarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { appWidgetId ->
            val views = buildRemoteViews(context)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_INCREMENT_TASBIH -> {
                val cur = prefs.getInt(KEY_TASBIH_COUNT, 0) + 1
                prefs.edit().putInt(KEY_TASBIH_COUNT, cur).apply()
                updateAllWidgets(context)
            }
            ACTION_NEXT_DHIKR -> {
                val curIdx = (prefs.getInt(KEY_DHIKR_INDEX, 0) + 1) % WIDGET_ADHKAR.size
                prefs.edit().putInt(KEY_DHIKR_INDEX, curIdx).apply()
                updateAllWidgets(context)
            }
        }
    }

    companion object {
        const val ACTION_INCREMENT_TASBIH = "com.example.widget.ACTION_ADHKAR_WIDGET_INCREMENT"
        const val ACTION_NEXT_DHIKR = "com.example.widget.ACTION_ADHKAR_WIDGET_NEXT"
        const val EXTRA_OPEN_ADHKAR = "extra_open_adhkar_from_widget"

        private const val PREFS_NAME = "rattel_adhkar_widget_prefs"
        private const val KEY_TASBIH_COUNT = "tasbih_count"
        private const val KEY_DHIKR_INDEX = "dhikr_index"

        private val WIDGET_ADHKAR = listOf(
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
            "لَا إِلَٰهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ",
            "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ وَأَتُوبُ إِلَيْهِ",
            "لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ",
            "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ"
        )

        fun buildRemoteViews(context: Context): RemoteViews {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val count = prefs.getInt(KEY_TASBIH_COUNT, 0)
            val idx = prefs.getInt(KEY_DHIKR_INDEX, 0).coerceIn(0, WIDGET_ADHKAR.lastIndex)
            val dhikrText = WIDGET_ADHKAR[idx]

            val views = RemoteViews(context.packageName, R.layout.widget_adhkar)
            views.setTextViewText(R.id.adhkar_widget_text, dhikrText)
            views.setTextViewText(R.id.adhkar_widget_count, "المجموع: $count")

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ADHKAR, true)
            }
            val openPending = PendingIntent.getActivity(
                context,
                301,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.adhkar_widget_root, openPending)

            val incIntent = Intent(context, AdhkarWidgetProvider::class.java).apply {
                action = ACTION_INCREMENT_TASBIH
            }
            val incPending = PendingIntent.getBroadcast(
                context,
                302,
                incIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.adhkar_widget_tap_button, incPending)

            val nextIntent = Intent(context, AdhkarWidgetProvider::class.java).apply {
                action = ACTION_NEXT_DHIKR
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                303,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.adhkar_widget_next_button, nextPending)

            return views
        }

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, AdhkarWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) {
                val views = buildRemoteViews(context)
                manager.updateAppWidget(ids, views)
            }
        }
    }
}
