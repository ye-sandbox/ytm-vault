package dev.yesandbox.ytmvault.analytics

import dev.yesandbox.ytmvault.automation.AutomationRuleStore
import dev.yesandbox.ytmvault.catalog.ListenBrainzScrobbleClient
import dev.yesandbox.ytmvault.domain.AnalyticsPeriod
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportSummaryPayload
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.scrobbler.LastFmScrobbleClient
import dev.yesandbox.ytmvault.util.VaultIds
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Generates, persists, and checks rollover due dates for weekly and monthly listening reports.
 */
@Suppress("LongParameterList")
class PeriodicReportGenerator(
    private val repository: VaultRepository,
    private val analyticsEngine: LocalAnalyticsEngine,
    private val ruleStore: AutomationRuleStore,
    private val lastFmScrobbleClient: LastFmScrobbleClient? = null,
    private val listenBrainzClient: ListenBrainzScrobbleClient? = null,
    private val listenBrainzUsernameProvider: suspend () -> String? = { null },
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    /**
     * Checks enabled weekly/monthly report rules and generates any missing report for the
     * latest completed calendar week or month.
     */
    suspend fun checkAndGenerateDueReports(timeZone: TimeZone = TimeZone.UTC): List<PeriodicReport> {
        val rules = ruleStore.load()
        val nowInstant = Instant.fromEpochMilliseconds(nowProvider())
        val today = nowInstant.toLocalDateTime(timeZone).date
        val generated = mutableListOf<PeriodicReport>()

        if (rules.weeklyReportEnabled) {
            val (start, end) = lastCompletedWeekWindow(today)
            if (!repository.hasPeriodicReportForWindow(
                    reportType = PeriodicReportType.WEEKLY,
                    sourceFilter = rules.reportSourceFilter,
                    periodStart = start.toString(),
                    periodEnd = end.toString(),
                )
            ) {
                generated +=
                    generateAndPersist(
                        reportType = PeriodicReportType.WEEKLY,
                        sourceFilter = rules.reportSourceFilter,
                        periodStart = start.toString(),
                        periodEnd = end.toString(),
                        timeZone = timeZone,
                    )
            }
        }

        if (rules.monthlyReportEnabled) {
            val (start, end) = lastCompletedMonthWindow(today)
            if (!repository.hasPeriodicReportForWindow(
                    reportType = PeriodicReportType.MONTHLY,
                    sourceFilter = rules.reportSourceFilter,
                    periodStart = start.toString(),
                    periodEnd = end.toString(),
                )
            ) {
                generated +=
                    generateAndPersist(
                        reportType = PeriodicReportType.MONTHLY,
                        sourceFilter = rules.reportSourceFilter,
                        periodStart = start.toString(),
                        periodEnd = end.toString(),
                        timeZone = timeZone,
                    )
            }
        }

        return generated
    }

    /**
     * Generates a report immediately for the current rolling window (`7d` or `1m`).
     */
    suspend fun generateReportNow(
        reportType: PeriodicReportType,
        sourceFilter: InsightsSourceFilter = ruleStore.load().reportSourceFilter,
        timeZone: TimeZone = TimeZone.UTC,
    ): PeriodicReport {
        val today = Instant.fromEpochMilliseconds(nowProvider()).toLocalDateTime(timeZone).date
        val days = if (reportType == PeriodicReportType.WEEKLY) DAYS_IN_WEEK - 1 else DAYS_IN_MONTH - 1
        val start = today.minus(days, DateTimeUnit.DAY)
        return generateAndPersist(
            reportType = reportType,
            sourceFilter = sourceFilter,
            periodStart = start.toString(),
            periodEnd = today.toString(),
            timeZone = timeZone,
        )
    }

    private suspend fun generateAndPersist(
        reportType: PeriodicReportType,
        sourceFilter: InsightsSourceFilter,
        periodStart: String,
        periodEnd: String,
        timeZone: TimeZone,
    ): PeriodicReport {
        if (sourceFilter == InsightsSourceFilter.ALL_SOURCES) {
            syncExternalSourcesBestEffort()
        }
        val period =
            when (reportType) {
                PeriodicReportType.WEEKLY -> AnalyticsPeriod.DAYS_7
                PeriodicReportType.MONTHLY -> AnalyticsPeriod.MONTH_1
            }
        val snapshot =
            analyticsEngine.loadSnapshot(
                period = period,
                timeZone = timeZone,
                sourceFilter = sourceFilter,
            )
        val payload =
            PeriodicReportSummaryPayload(
                totalPlays = snapshot.summary.totalPlays,
                uniqueArtists = snapshot.summary.uniqueArtists,
                uniqueTracks = snapshot.summary.uniqueTracks,
                totalDurationSec = snapshot.summary.totalDurationSec,
                topArtistName = snapshot.topArtists.firstOrNull()?.artistName,
                topTrackTitle = snapshot.topTracks.firstOrNull()?.trackTitle,
                playsDeltaPercent = snapshot.deltaMetrics.playsDeltaPercent,
                newArtistsCount = snapshot.discoveryMetrics.newArtistsCount,
            )
        val nowMs = nowProvider()
        val nowIso = Instant.fromEpochMilliseconds(nowMs).toString()
        val report =
            PeriodicReport(
                id = VaultIds.newUuidV7(nowMs),
                reportType = reportType,
                sourceFilter = sourceFilter,
                periodStart = periodStart,
                periodEnd = periodEnd,
                summary = payload,
                generatedAt = nowIso,
                notifiedAt = null,
            )
        repository.savePeriodicReport(report)
        return report
    }

    private suspend fun syncExternalSourcesBestEffort() {
        runCatching {
            lastFmScrobbleClient?.importRecentTracks(maxPages = 1)
        }
        runCatching {
            val username = listenBrainzUsernameProvider()?.trim()?.takeIf { it.isNotEmpty() }
            if (username != null) {
                listenBrainzClient?.importRecentListens(
                    username = username,
                    repository = repository,
                    nowProvider = nowProvider,
                )
            }
        }
    }

    internal fun lastCompletedWeekWindow(today: LocalDate): Pair<LocalDate, LocalDate> {
        val currentWeekMonday = today.minus(today.dayOfWeek.ordinal, DateTimeUnit.DAY)
        val prevWeekMonday = currentWeekMonday.minus(DAYS_IN_WEEK, DateTimeUnit.DAY)
        val prevWeekSunday = prevWeekMonday.plus(DAYS_IN_WEEK - 1, DateTimeUnit.DAY)
        return prevWeekMonday to prevWeekSunday
    }

    internal fun lastCompletedMonthWindow(today: LocalDate): Pair<LocalDate, LocalDate> {
        val firstOfCurrentMonth = LocalDate(today.year, today.month, 1)
        val lastOfPrevMonth = firstOfCurrentMonth.minus(1, DateTimeUnit.DAY)
        val firstOfPrevMonth = LocalDate(lastOfPrevMonth.year, lastOfPrevMonth.month, 1)
        return firstOfPrevMonth to lastOfPrevMonth
    }

    companion object {
        private const val DAYS_IN_WEEK = 7
        private const val DAYS_IN_MONTH = 30
    }
}
