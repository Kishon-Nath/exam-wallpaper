package com.example

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Deadline cutoff mode persisted in SharedPreferences ("exam_wallpaper_prefs").
 */
enum class DeadlineMode(val prefValue: String) {
    /** 2027-01-01 00:00:00 local device timezone (counts through Dec 31 11:59:59 PM). */
    END_OF_DEC_31("END_OF_DEC_31"),

    /** 2026-12-31 00:00:00 local device timezone. */
    START_OF_DEC_31("START_OF_DEC_31");

    companion object {
        fun fromPrefValue(value: String?): DeadlineMode =
            entries.firstOrNull { it.prefValue == value } ?: END_OF_DEC_31
    }
}

enum class CalendarDayState {
    PAST,
    TODAY,
    FUTURE
}

data class CalendarDayCell(
    val dayOfMonth: Int,
    val state: CalendarDayState,
    val elapsedFraction: Float = 0f,
    val remainingNetStudyHoursFormatted: String = "9h"
)

data class ExamPaper(
    val dateLabel: String,
    val subjectLabel: String,
    val dayOfJanuary2027: Int,
    val rowIndex: Int,
    val isNextUpcoming: Boolean = false,
    val daysRemaining: Int? = null
)

data class CountdownSnapshot(
    val nowMillis: Long,
    val deadlineMode: DeadlineMode,
    val lockscreenPadding: Boolean,
    val topMarginFraction: Float,
    val rawRemainingMs: Long,
    val netStudyMs: Long,
    val netHoursMinutesPrefix: String,
    val netSecondsPart: String,
    val formattedNetStudyTime: String,
    val rawClockHours: Double,
    val formattedRawClockHours: String,
    val routineLostHours: Double,
    val formattedRoutineLostHours: String,
    val avgHoursPerPaper: Double,
    val formattedAvgHoursPerPaper: String,
    val calendarDays: List<CalendarDayCell>,
    val isPastDec2026: Boolean,
    val examPapers: List<ExamPaper>,
    val nextExamSummary: String?
)

/**
 * Shared pure calculation engine powering both CountdownWallpaperService (Canvas)
 * and MainActivity (Jetpack Compose preview) so every number matches identically.
 */
object ExamCountdownCalculator {

    const val NET_STUDY_MULTIPLIER: Double = 9.0 / 24.0 // 0.375 (9h usable per 24h)
    const val ROUTINE_LOSS_MULTIPLIER: Double = 15.0 / 24.0 // 0.625 (8h sleep + 4h tuition + 3h meals)
    const val TOTAL_EXAM_PAPERS: Double = 7.0
    const val MILLIS_PER_HOUR: Double = 3_600_000.0
    const val MILLIS_PER_DAY: Double = 86_400_000.0

    /** December 1, 2026 is Tuesday -> index 1 in a MON..SUN (0..6) grid. */
    const val DEC_2026_START_COLUMN_INDEX: Int = 1
    const val DEC_2026_DAYS_COUNT: Int = 31

    const val LOCKSCREEN_TOP_MARGIN_FRACTION: Float = 0.14f
    const val COMPACT_TOP_MARGIN_FRACTION: Float = 0.05f

    val WEEKDAY_LABELS: List<String> = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

    private data class PaperSpec(
        val dateLabel: String,
        val subjectLabel: String,
        val dayOfJanuary2027: Int,
        val rowIndex: Int
    )

    private val PAPER_SPECS = listOf(
        PaperSpec("02 JAN", "ENGLISH", 2, 0),
        PaperSpec("05 JAN", "GEN. MATHS", 5, 0),
        PaperSpec("06 JAN", "M.I.L", 6, 0),
        PaperSpec("07 JAN", "ELECTIVE", 7, 1),
        PaperSpec("08 JAN", "PRACTICAL", 8, 1),
        PaperSpec("09 JAN", "SOC. SCI", 9, 1),
        PaperSpec("11 JAN", "GEN. SCI", 11, 1)
    )

    fun deadlineMillis(
        mode: DeadlineMode,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            when (mode) {
                DeadlineMode.END_OF_DEC_31 -> set(2027, Calendar.JANUARY, 1, 0, 0, 0)
                DeadlineMode.START_OF_DEC_31 -> set(2026, Calendar.DECEMBER, 31, 0, 0, 0)
            }
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun calculate(
        nowMillis: Long = System.currentTimeMillis(),
        deadlineMode: DeadlineMode = DeadlineMode.END_OF_DEC_31,
        lockscreenPadding: Boolean = true,
        timeZone: TimeZone = TimeZone.getDefault()
    ): CountdownSnapshot {
        val targetMillis = deadlineMillis(deadlineMode, timeZone)
        val rawRemainingMs = max(0L, targetMillis - nowMillis)
        val netStudyMs = (rawRemainingMs * NET_STUDY_MULTIPLIER).toLong()

        val totalNetSeconds = netStudyMs / 1_000L
        val netHours = totalNetSeconds / 3_600L
        val netMinutes = (totalNetSeconds % 3_600L) / 60L
        val netSeconds = totalNetSeconds % 60L

        val hoursMinutesPrefix = String.format(Locale.US, "%03d:%02d:", netHours, netMinutes)
        val secondsPart = String.format(Locale.US, "%02d", netSeconds)
        val formattedNetStudyTime = hoursMinutesPrefix + secondsPart

        val rawClockHours = rawRemainingMs / MILLIS_PER_HOUR
        val routineLostHours = (rawRemainingMs * ROUTINE_LOSS_MULTIPLIER) / MILLIS_PER_HOUR
        val avgHoursPerPaper = (netStudyMs / MILLIS_PER_HOUR) / TOTAL_EXAM_PAPERS

        val formattedRawClockHours = String.format(Locale.US, "%.1fh", rawClockHours)
        val formattedRoutineLostHours = String.format(Locale.US, "-%.1fh", routineLostHours)
        val formattedAvgHoursPerPaper = String.format(Locale.US, "%.1fh", avgHoursPerPaper)

        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val currentYear = nowCal.get(Calendar.YEAR)
        val currentMonth = nowCal.get(Calendar.MONTH)
        val currentDay = nowCal.get(Calendar.DAY_OF_MONTH)

        val isPastDec2026 = currentYear > 2026
        val isBeforeDec2026 = currentYear < 2026 || (currentYear == 2026 && currentMonth < Calendar.DECEMBER)

        // Calculate today's elapsed % and remaining net study hours when inside Dec 2026
        val todayStartCal = Calendar.getInstance(timeZone).apply {
            clear()
            set(currentYear, currentMonth, currentDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStartMs = todayStartCal.timeInMillis
        val tomorrowStartCal = (todayStartCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 1)
        }
        val tomorrowStartMs = tomorrowStartCal.timeInMillis
        val dayDurationMs = max(1L, tomorrowStartMs - todayStartMs)
        val elapsedTodayMs = (nowMillis - todayStartMs).coerceIn(0L, dayDurationMs)
        val remainingTodayMs = (tomorrowStartMs - nowMillis).coerceIn(0L, dayDurationMs)
        val todayElapsedFraction = (elapsedTodayMs.toFloat() / dayDurationMs.toFloat()).coerceIn(0f, 1f)
        val todayRemainingNetHours = (remainingTodayMs * NET_STUDY_MULTIPLIER) / MILLIS_PER_HOUR
        val todayRemainingFormatted = String.format(Locale.US, "%.1fh", todayRemainingNetHours)

        val calendarDays = (1..DEC_2026_DAYS_COUNT).map { day ->
            when {
                isPastDec2026 -> CalendarDayCell(
                    dayOfMonth = day,
                    state = CalendarDayState.PAST,
                    elapsedFraction = 1f,
                    remainingNetStudyHoursFormatted = ""
                )
                isBeforeDec2026 -> CalendarDayCell(
                    dayOfMonth = day,
                    state = CalendarDayState.FUTURE,
                    elapsedFraction = 0f,
                    remainingNetStudyHoursFormatted = "9h"
                )
                day < currentDay -> CalendarDayCell(
                    dayOfMonth = day,
                    state = CalendarDayState.PAST,
                    elapsedFraction = 1f,
                    remainingNetStudyHoursFormatted = ""
                )
                day == currentDay -> CalendarDayCell(
                    dayOfMonth = day,
                    state = CalendarDayState.TODAY,
                    elapsedFraction = todayElapsedFraction,
                    remainingNetStudyHoursFormatted = todayRemainingFormatted
                )
                else -> CalendarDayCell(
                    dayOfMonth = day,
                    state = CalendarDayState.FUTURE,
                    elapsedFraction = 0f,
                    remainingNetStudyHoursFormatted = "9h"
                )
            }
        }

        // Determine next upcoming exam paper (Class X Revisionary Exams, 12:00 PM - 3:00 PM)
        var nextUpcomingIndex = -1
        var nextUpcomingDays: Int? = null
        var nextSummary: String? = null

        for (i in PAPER_SPECS.indices) {
            val spec = PAPER_SPECS[i]
            val examEndCal = Calendar.getInstance(timeZone).apply {
                clear()
                set(2027, Calendar.JANUARY, spec.dayOfJanuary2027, 15, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (nowMillis < examEndCal.timeInMillis) {
                val examMidnightCal = Calendar.getInstance(timeZone).apply {
                    clear()
                    set(2027, Calendar.JANUARY, spec.dayOfJanuary2027, 0, 0, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val daysDiff = ((examMidnightCal.timeInMillis - todayStartMs) / MILLIS_PER_DAY)
                    .roundToInt()
                    .coerceAtLeast(0)
                nextUpcomingIndex = i
                nextUpcomingDays = daysDiff
                val dayTag = if (daysDiff == 0) "TODAY" else "${daysDiff}D LEFT"
                nextSummary = "NEXT: ${spec.dateLabel} ${spec.subjectLabel} • $dayTag"
                break
            }
        }

        val examPapers = PAPER_SPECS.mapIndexed { index, spec ->
            val isNext = index == nextUpcomingIndex
            ExamPaper(
                dateLabel = spec.dateLabel,
                subjectLabel = spec.subjectLabel,
                dayOfJanuary2027 = spec.dayOfJanuary2027,
                rowIndex = spec.rowIndex,
                isNextUpcoming = isNext,
                daysRemaining = if (isNext) nextUpcomingDays else null
            )
        }

        return CountdownSnapshot(
            nowMillis = nowMillis,
            deadlineMode = deadlineMode,
            lockscreenPadding = lockscreenPadding,
            topMarginFraction = if (lockscreenPadding) {
                LOCKSCREEN_TOP_MARGIN_FRACTION
            } else {
                COMPACT_TOP_MARGIN_FRACTION
            },
            rawRemainingMs = rawRemainingMs,
            netStudyMs = netStudyMs,
            netHoursMinutesPrefix = hoursMinutesPrefix,
            netSecondsPart = secondsPart,
            formattedNetStudyTime = formattedNetStudyTime,
            rawClockHours = rawClockHours,
            formattedRawClockHours = formattedRawClockHours,
            routineLostHours = routineLostHours,
            formattedRoutineLostHours = formattedRoutineLostHours,
            avgHoursPerPaper = avgHoursPerPaper,
            formattedAvgHoursPerPaper = formattedAvgHoursPerPaper,
            calendarDays = calendarDays,
            isPastDec2026 = isPastDec2026,
            examPapers = examPapers,
            nextExamSummary = nextSummary
        )
    }
}
