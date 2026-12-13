package com.lucher.launcher.data.repository

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.text.format.DateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SystemStatusState(
    val timeText: String = "",
    val dateText: String = "",
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val todayScreenTimeText: String = "0m"
)

class SystemStatusRepository(private val context: Context) {

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("EEEE · d MMM yyyy", Locale.getDefault())
    private val time24Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val time12Formatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun readClockAndDate(): Pair<String, String> {
        val zone = ZoneId.systemDefault()
        val nowTime = LocalTime.now(zone)
        val nowDate = LocalDate.now(zone)
        val formatter = if (DateFormat.is24HourFormat(context)) {
            time24Formatter
        } else {
            time12Formatter
        }
        return nowTime.format(formatter) to nowDate.format(dateFormatter)
    }

    fun readBatteryFromIntent(intent: Intent?): Pair<Int, Boolean> {
        val batteryIntent = intent ?: context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        if (batteryIntent == null) {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val level = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 0
            val charging = bm?.isCharging == true
            return level to charging
        }
        val level = batteryIntent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = batteryIntent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        val percent = if (level >= 0 && scale > 0) {
            ((level * 100f) / scale).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val status = batteryIntent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = batteryIntent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = plugged != 0 && (
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            )
        return percent to isCharging
    }

    fun hasUsageAccessPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
            ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            )
        }
        if (mode == AppOpsManager.MODE_ALLOWED) return true
        if (mode == AppOpsManager.MODE_DEFAULT) {
            return context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        }
        return false
    }

    suspend fun queryTodayScreenTime(): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        val granted = hasUsageAccessPermission()
        if (!granted) {
            return@withContext false to "0m"
        }

        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext true to "0m"

        val zone = ZoneId.systemDefault()
        val nowMs = System.currentTimeMillis()
        val midnightMs = LocalDate.now(zone)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()

        if (nowMs <= midnightMs) {
            return@withContext true to "0m"
        }

        val totalMs = calculateScreenTimeFromEvents(usageStatsManager, midnightMs, nowMs)
        true to formatDuration(totalMs)
    }

    private fun calculateScreenTimeFromEvents(
        usageStatsManager: UsageStatsManager,
        startMs: Long,
        endMs: Long
    ): Long {
        val events = try {
            usageStatsManager.queryEvents(startMs, endMs)
        } catch (_: Exception) {
            return 0L
        } ?: return 0L

        val event = UsageEvents.Event()
        val activeSessions = mutableMapOf<String, Long>()
        val intervals = mutableListOf<Pair<Long, Long>>()
        val selfPkg = context.packageName

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val ts = event.timeStamp.coerceIn(startMs, endMs)
            val pkg = event.packageName ?: continue
            val key = "$pkg#${event.className ?: ""}"

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    if (pkg == selfPkg) {
                        // Returning to the launcher closes any lingering app session whose pause was missed.
                        closeAllActiveSessions(activeSessions, ts, intervals)
                    } else if (!activeSessions.containsKey(key)) {
                        activeSessions[key] = ts
                    }
                }

                UsageEvents.Event.ACTIVITY_PAUSED,
                UsageEvents.Event.ACTIVITY_STOPPED -> {
                    if (pkg != selfPkg) {
                        val startedAt = activeSessions.remove(key)
                        if (startedAt != null && ts > startedAt) {
                            intervals.add(startedAt to ts)
                        }
                    }
                }

                UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                UsageEvents.Event.KEYGUARD_SHOWN,
                UsageEvents.Event.DEVICE_SHUTDOWN -> {
                    closeAllActiveSessions(activeSessions, ts, intervals)
                }
            }
        }

        if (intervals.isEmpty()) return 0L

        // Merge overlapping intervals so multi-window or rapid activity switches aren't double-counted.
        intervals.sortBy { it.first }
        var totalMs = 0L
        var currentStart = intervals[0].first
        var currentEnd = intervals[0].second

        for (i in 1 until intervals.size) {
            val (s, e) = intervals[i]
            if (s <= currentEnd) {
                if (e > currentEnd) currentEnd = e
            } else {
                totalMs += (currentEnd - currentStart)
                currentStart = s
                currentEnd = e
            }
        }
        totalMs += (currentEnd - currentStart)
        return totalMs.coerceAtLeast(0L)
    }

    private fun closeAllActiveSessions(
        activeSessions: MutableMap<String, Long>,
        endTs: Long,
        intervals: MutableList<Pair<Long, Long>>
    ) {
        if (activeSessions.isEmpty()) return
        for (startedAt in activeSessions.values) {
            if (endTs > startedAt) {
                intervals.add(startedAt to endTs)
            }
        }
        activeSessions.clear()
    }

    private fun formatDuration(durationMs: Long): String {
        val totalMinutes = (durationMs / 60_000L).toInt().coerceAtLeast(0)
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return if (hours > 0) {
            "${hours}h ${minutes}m"
        } else {
            "${minutes}m"
        }
    }
}
