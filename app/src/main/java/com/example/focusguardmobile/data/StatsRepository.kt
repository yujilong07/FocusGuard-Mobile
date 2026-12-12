package com.example.focusguardmobile.data

import android.content.Context
import com.example.focusguardmobile.data.usage.UsageRepository
import com.example.focusguardmobile.domain.EventCounts
import com.example.focusguardmobile.domain.StatsMath
import com.example.focusguardmobile.domain.UsageMath
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.time.LocalDate
import java.time.ZoneId

/** The three cards on the home screen. null screen time = no "Usage access" permission. */
data class TodayStats(
    val screenTimeMillis: Long? = null,
    val counts: EventCounts = EventCounts(),
    val streakDays: Int = 0
)

data class DayUsage(val date: LocalDate, val screenTimeMillis: Long)

data class AppWeekStats(
    val packageName: String,
    val label: String,
    val counts: EventCounts,
    val screenTimeMillis: Long?
)

/** Screen 8 of the spec. Usage parts are null without the "Usage access" permission. */
data class WeeklyReport(
    val days: List<DayUsage>? = null,       // 7 days, oldest first, the last one is today
    val thisWeekMillis: Long? = null,
    val lastWeekMillis: Long? = null,
    val counts: EventCounts = EventCounts(),
    val apps: List<AppWeekStats> = emptyList()
)

/**
 * Combines our journal (Room) with screen time from the system (UsageStats).
 * The journal updates on its own (Flow); screen time is re-read on every [refresh] tick
 * (the screen resumes, or once a minute while it is visible).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StatsRepository(context: Context) {

    private val repository = AppRepository(context)
    private val usage = UsageRepository(context)
    private val zone: ZoneId get() = ZoneId.systemDefault()

    /** Emits today's date now and again right after every midnight, so "today" never goes stale. */
    private fun todayFlow(): Flow<LocalDate> = flow {
        while (true) {
            val today = LocalDate.now()
            emit(today)
            val nextMidnight = UsageRepository.startOfDay(today.plusDays(1))
            delay(nextMidnight - System.currentTimeMillis() + 1_000)
        }
    }.distinctUntilChanged()

    fun todayStats(refresh: Flow<Long>): Flow<TodayStats> =
        todayFlow().flatMapLatest { today ->
            combine(
                repository.eventsSince(UsageRepository.startOfDay(today)),
                repository.lastStrictOpen(),
                refresh
            ) { events, lastOpen, _ ->
                TodayStats(
                    screenTimeMillis = usage.screenTimeToday(),
                    counts = StatsMath.count(events),
                    streakDays = StatsMath.streakDays(lastOpen, repository.installTime(), today, zone)
                )
            }
        }.flowOn(Dispatchers.IO)

    fun weeklyReport(refresh: Flow<Long>): Flow<WeeklyReport> =
        todayFlow().flatMapLatest { today ->
            val weekStartDate = today.minusDays(6)
            val weekStart = UsageRepository.startOfDay(weekStartDate)
            val lastWeekStart = UsageRepository.startOfDay(today.minusDays(13))
            combine(repository.eventsSince(weekStart), refresh) { events, _ ->
                val now = System.currentTimeMillis()
                // one system query for 14 days, then sliced per day in memory
                val intervals = usage.intervalsSince(lastWeekStart)
                val excluded = usage.excludedFromScreenTime

                val days = intervals?.let {
                    (0..6).map { offset ->
                        val date = weekStartDate.plusDays(offset.toLong())
                        val start = UsageRepository.startOfDay(date)
                        val end = minOf(UsageRepository.startOfDay(date.plusDays(1)), now)
                        DayUsage(date, UsageMath.total(it, start, end, excluded))
                    }
                }
                val perApp = intervals?.let { UsageMath.totalsByPackage(it, weekStart, now) }

                val apps = events.groupBy { it.packageName }.map { (pkg, appEvents) ->
                    AppWeekStats(
                        packageName = pkg,
                        label = repository.labelFor(pkg),
                        counts = StatsMath.count(appEvents),
                        screenTimeMillis = perApp?.get(pkg) ?: perApp?.let { 0L }
                    )
                }.sortedByDescending { it.counts.attempts }

                WeeklyReport(
                    days = days,
                    thisWeekMillis = intervals?.let { UsageMath.total(it, weekStart, now, excluded) },
                    lastWeekMillis = intervals?.let { UsageMath.total(it, lastWeekStart, weekStart, excluded) },
                    counts = StatsMath.count(events),
                    apps = apps
                )
            }
        }.flowOn(Dispatchers.IO)
}
