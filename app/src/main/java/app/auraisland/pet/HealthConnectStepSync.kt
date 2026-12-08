package app.auraisland.pet

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.health.connect.AggregateRecordsGroupedByPeriodResponse
import android.health.connect.AggregateRecordsRequest
import android.health.connect.AggregateRecordsResponse
import android.health.connect.HealthConnectException
import android.health.connect.HealthConnectManager
import android.health.connect.HealthPermissions
import android.health.connect.LocalTimeRangeFilter
import android.health.connect.TimeInstantRangeFilter
import android.health.connect.datatypes.StepsRecord
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.util.concurrent.Executors

/**
 * Native Android 14+ (API 34+) Health Connect step reader.
 * Backfills previous steps walked earlier today AND the past 6 days of history
 * (including steps recorded by Pixel/Google Fit/Fitbit/watch) without extra dependencies.
 */
class HealthConnectStepSync(
    private val context: Context,
    private val petEngine: PetEngine
) {
    private val executor = Executors.newSingleThreadExecutor()

    fun isSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE

    fun isPermissionGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        return ContextCompat.checkSelfPermission(
            context,
            HealthPermissions.READ_STEPS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun openPermissionsScreen() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val intent = Intent(HealthConnectManager.ACTION_MANAGE_HEALTH_PERMISSIONS).apply {
            putExtra(Intent.EXTRA_PACKAGE_NAME, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun syncIfPermitted(onComplete: ((syncedTodaySteps: Int?) -> Unit)? = null) {
        val granted = isPermissionGranted()
        petEngine.updateHealthConnectStatus(supported = isSupported(), granted = granted)
        if (!granted || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            onComplete?.invoke(null)
            return
        }
        syncApi34(onComplete)
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun syncApi34(onComplete: ((Int?) -> Unit)?) {
        val manager = context.getSystemService(HealthConnectManager::class.java)
        if (manager == null) {
            onComplete?.invoke(null)
            return
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfToday = today.atStartOfDay(zone).toInstant()
        val now = Instant.now()

        // 1. Read today's exact total steps so far
        val todayRequest = AggregateRecordsRequest.Builder<Long>(
            TimeInstantRangeFilter.Builder()
                .setStartTime(startOfToday)
                .setEndTime(now)
                .build()
        )
            .addAggregationType(StepsRecord.STEPS_COUNT_TOTAL)
            .build()

        runCatching {
            manager.aggregate(
                todayRequest,
                executor,
                object : OutcomeReceiver<AggregateRecordsResponse<Long>, HealthConnectException> {
                    override fun onResult(result: AggregateRecordsResponse<Long>) {
                        val todayTotal = (result.get(StepsRecord.STEPS_COUNT_TOTAL) ?: 0L)
                            .toInt()
                            .coerceAtLeast(0)
                        // 2. Also read the previous 6 days to populate real 7-day history & streak
                        queryPastSixDays(manager, today, todayTotal, onComplete)
                    }

                    override fun onError(error: HealthConnectException) {
                        onComplete?.invoke(null)
                    }
                }
            )
        }.onFailure {
            onComplete?.invoke(null)
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun queryPastSixDays(
        manager: HealthConnectManager,
        today: LocalDate,
        todayTotal: Int,
        onComplete: ((Int?) -> Unit)?
    ) {
        val startLocal = today.minusDays(6).atStartOfDay()
        val endLocal = today.atStartOfDay()
        val historyRequest = AggregateRecordsRequest.Builder<Long>(
            LocalTimeRangeFilter.Builder()
                .setStartTime(startLocal)
                .setEndTime(endLocal)
                .build()
        )
            .addAggregationType(StepsRecord.STEPS_COUNT_TOTAL)
            .build()

        runCatching {
            manager.aggregateGroupByPeriod(
                historyRequest,
                Period.ofDays(1),
                executor,
                object : OutcomeReceiver<List<AggregateRecordsGroupedByPeriodResponse<Long>>, HealthConnectException> {
                    override fun onResult(result: List<AggregateRecordsGroupedByPeriodResponse<Long>>) {
                        val pastDays = result.associate { bucket ->
                            val epochDay = bucket.startTime.toLocalDate().toEpochDay()
                            val count = (bucket.get(StepsRecord.STEPS_COUNT_TOTAL) ?: 0L)
                                .toInt()
                                .coerceAtLeast(0)
                            epochDay to count
                        }
                        petEngine.syncFromHealthConnect(
                            healthConnectTodaySteps = todayTotal,
                            pastDaySteps = pastDays
                        )
                        onComplete?.invoke(todayTotal)
                    }

                    override fun onError(error: HealthConnectException) {
                        petEngine.syncFromHealthConnect(
                            healthConnectTodaySteps = todayTotal,
                            pastDaySteps = emptyMap()
                        )
                        onComplete?.invoke(todayTotal)
                    }
                }
            )
        }.onFailure {
            petEngine.syncFromHealthConnect(
                healthConnectTodaySteps = todayTotal,
                pastDaySteps = emptyMap()
            )
            onComplete?.invoke(todayTotal)
        }
    }
}
