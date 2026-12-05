package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.core.AsrMadhhab
import com.example.core.AstronomicalCalculator
import com.example.core.GlobalLocationHelper
import com.example.core.GpsFixResult
import com.example.core.PrayerCalculationMethod
import com.example.core.PrayerTimesResult
import com.example.data.local.LocalOfflineStore
import com.example.data.local.room.PrayerTimeSettingsEntity
import com.example.data.local.room.RattelRoomDatabase
import com.example.data.local.room.RattelRoomRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.TimeZone

/**
 * Simple Home Screen AppWidget showing the next prayer name, time,
 * live remaining countdown, and auto-detected GPS location.
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        refreshWidgetsAndAutoLocation(context.applicationContext, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val appContext = context.applicationContext
        val action = intent.action
        if (
            action == ACTION_REFRESH_PRAYER_WIDGET ||
            action == ACTION_ALARM_NEXT_PRAYER ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED
        ) {
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(appContext, PrayerTimesWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                refreshWidgetsAndAutoLocation(appContext, manager, ids)
            }
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelNextPrayerAlarm(context.applicationContext)
    }

    private fun refreshWidgetsAndAutoLocation(
        appContext: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // 1. Render immediately from cached Room / SharedPreferences location so widget never stalls
        val offlineStore = LocalOfflineStore(appContext)
        val initialSaved = offlineStore.loadSavedLocationSettings()
        val initialTz = initialSaved.timeZoneId?.let { TimeZone.getTimeZone(it) }
        val initialTimes = AstronomicalCalculator.calculatePrayerTimes(
            latitude = initialSaved.latitude,
            longitude = initialSaved.longitude,
            timeZone = initialTz,
            calculationMethod = PrayerCalculationMethod.fromId(initialSaved.calculationMethodId),
            asrMadhhab = AsrMadhhab.fromId(initialSaved.asrMadhhabId)
        )
        val hasPermission = GlobalLocationHelper.hasLocationPermission(appContext)
        val initialViews = buildRemoteViews(
            context = appContext,
            prayerTimes = initialTimes,
            locationLabel = initialSaved.label,
            hasLocationPermission = hasPermission,
            isAutoGps = initialSaved.label.contains("GPS")
        )
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(widgetId, initialViews)
        }
        scheduleNextPrayerBoundaryRefresh(appContext, initialTimes.millisUntilNextPrayer)

        // 2. If GPS permission is granted, resolve live/fresh auto-location asynchronously via goAsync()
        val pendingResult = runCatching { goAsync() }.getOrNull() ?: return
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val roomRepo = RattelRoomRepository(RattelRoomDatabase.getInstance(appContext))
                var activeSettings = roomRepo.getOrSeedPrayerSettings(offlineStore)

                if (hasPermission && activeSettings.autoGpsEnabled) {
                    when (val fix = GlobalLocationHelper.resolveWidgetAutoLocation(appContext)) {
                        is GpsFixResult.Success -> {
                            offlineStore.saveLocation(fix.latitude, fix.longitude, fix.label, null)
                            activeSettings = activeSettings.copy(
                                latitude = fix.latitude,
                                longitude = fix.longitude,
                                locationLabel = fix.label,
                                timeZoneId = null,
                                hasExplicitSelection = true,
                                gpsAccuracyMeters = fix.accuracyMeters,
                                updatedAtMillis = System.currentTimeMillis()
                            )
                            roomRepo.savePrayerSettings(activeSettings)
                        }
                        is GpsFixResult.Unavailable -> Unit
                    }
                }

                val effectiveTz = activeSettings.timeZoneId?.let { TimeZone.getTimeZone(it) }
                val updatedTimes = AstronomicalCalculator.calculatePrayerTimes(
                    latitude = activeSettings.latitude,
                    longitude = activeSettings.longitude,
                    timeZone = effectiveTz,
                    calculationMethod = PrayerCalculationMethod.fromId(activeSettings.calculationMethodId),
                    asrMadhhab = AsrMadhhab.fromId(activeSettings.asrMadhhabId)
                )
                val updatedViews = buildRemoteViews(
                    context = appContext,
                    prayerTimes = updatedTimes,
                    locationLabel = activeSettings.locationLabel,
                    hasLocationPermission = hasPermission,
                    isAutoGps = activeSettings.locationLabel.contains("GPS")
                )
                for (widgetId in appWidgetIds) {
                    appWidgetManager.updateAppWidget(widgetId, updatedViews)
                }
                scheduleNextPrayerBoundaryRefresh(appContext, updatedTimes.millisUntilNextPrayer)
            } catch (t: Throwable) {
                android.util.Log.w("PrayerTimesWidget", "Async widget refresh failed", t)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_PRAYER_WIDGET = "com.example.widget.ACTION_REFRESH_PRAYER_WIDGET"
        const val ACTION_ALARM_NEXT_PRAYER = "com.example.widget.ACTION_ALARM_NEXT_PRAYER"
        const val EXTRA_OPEN_PRAYER_TOOLS = "extra_open_prayer_tools"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = runCatching { AppWidgetManager.getInstance(appContext) }.getOrNull() ?: return
            val ids = runCatching {
                manager.getAppWidgetIds(ComponentName(appContext, PrayerTimesWidgetProvider::class.java))
            }.getOrNull() ?: return
            if (ids.isEmpty()) return

            val store = LocalOfflineStore(appContext)
            val saved = store.loadSavedLocationSettings()
            val tz = saved.timeZoneId?.let { TimeZone.getTimeZone(it) }
            val times = AstronomicalCalculator.calculatePrayerTimes(
                latitude = saved.latitude,
                longitude = saved.longitude,
                timeZone = tz,
                calculationMethod = PrayerCalculationMethod.fromId(saved.calculationMethodId),
                asrMadhhab = AsrMadhhab.fromId(saved.asrMadhhabId)
            )
            val views = buildRemoteViews(
                context = appContext,
                prayerTimes = times,
                locationLabel = saved.label,
                hasLocationPermission = GlobalLocationHelper.hasLocationPermission(appContext),
                isAutoGps = saved.label.contains("GPS")
            )
            for (widgetId in ids) {
                manager.updateAppWidget(widgetId, views)
            }
            scheduleNextPrayerBoundaryRefresh(appContext, times.millisUntilNextPrayer)
        }

        fun buildRemoteViews(
            context: Context,
            prayerTimes: PrayerTimesResult,
            locationLabel: String,
            hasLocationPermission: Boolean,
            isAutoGps: Boolean,
            elapsedRealtimeMs: Long = SystemClock.elapsedRealtime()
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_times)
            val cleanLocation = locationLabel.ifBlank { "القاهرة" }
            views.setTextViewText(R.id.widget_location_text, "📍 $cleanLocation")
            views.setTextViewText(
                R.id.widget_next_prayer_title,
                "${prayerTimes.nextPrayerName} • ${prayerTimes.nextPrayerTime}"
            )
            views.setTextViewText(R.id.widget_countdown_text, prayerTimes.countdownText)

            val countdownMs = prayerTimes.millisUntilNextPrayer.coerceAtLeast(1_000L)
            views.setChronometerCountDown(R.id.widget_countdown_chronometer, true)
            views.setChronometer(
                R.id.widget_countdown_chronometer,
                elapsedRealtimeMs + countdownMs,
                "%s",
                true
            )

            val footerText = when {
                isAutoGps && hasLocationPermission -> "تحديث تلقائي عبر GPS • اضغط لفتح المواقيت"
                hasLocationPermission -> "${prayerTimes.activeMethodLabel.ifBlank { "رتّل" }} • اضغط للتفاصيل"
                else -> "اضغط لتفعيل GPS وضبط المواقيت بدقة"
            }
            views.setTextViewText(R.id.widget_footer_text, footerText)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_OPEN_PRAYER_TOOLS, true)
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val openAppPendingIntent = PendingIntent.getActivity(context, 1001, openAppIntent, pendingFlags)
            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent)

            val refreshIntent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_PRAYER_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(context, 1002, refreshIntent, pendingFlags)
            views.setOnClickPendingIntent(R.id.widget_refresh_button, refreshPendingIntent)

            return views
        }

        private fun scheduleNextPrayerBoundaryRefresh(context: Context, millisUntilNextPrayer: Long) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val delayMs = millisUntilNextPrayer.coerceAtLeast(60_000L) + 2_000L
            val triggerAt = System.currentTimeMillis() + delayMs
            val pending = createAlarmPendingIntent(context)
            runCatching {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }

        private fun cancelNextPrayerAlarm(context: Context) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(createAlarmPendingIntent(context))
        }

        private fun createAlarmPendingIntent(context: Context): PendingIntent {
            val intent = Intent(context, PrayerTimesWidgetProvider::class.java).apply {
                action = ACTION_ALARM_NEXT_PRAYER
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getBroadcast(context, 1003, intent, flags)
        }
    }
}
