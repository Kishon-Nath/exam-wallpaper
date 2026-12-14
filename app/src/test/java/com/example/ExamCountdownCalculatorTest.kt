package com.example

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ExamCountdownCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun epochUtc(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0, second: Int = 0): Long {
        return Calendar.getInstance(utc).apply {
            clear()
            set(year, month, day, hour, minute, second)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun exactDeductionMathOnDec14Noon() {
        // Dec 14, 2026 12:00:00 UTC -> Jan 1, 2027 00:00:00 UTC = 17.5 days = 420.0 raw hours
        val now = epochUtc(2026, Calendar.DECEMBER, 14, 12, 0, 0)
        val snap = ExamCountdownCalculator.calculate(
            nowMillis = now,
            deadlineMode = DeadlineMode.END_OF_DEC_31,
            lockscreenPadding = true,
            timeZone = utc
        )

        assertEquals(0.14f, snap.topMarginFraction, 0.0001f)
        // Raw: 420.0h, Net (0.375): 157.5h = 157:30:00, Loss (0.625): -262.5h, Per paper (157.5 / 7): 22.5h
        assertEquals("157:30:00", snap.formattedNetStudyTime)
        assertEquals("157:30:", snap.netHoursMinutesPrefix)
        assertEquals("00", snap.netSecondsPart)
        assertEquals("420.0h", snap.formattedRawClockHours)
        assertEquals("-262.5h", snap.formattedRoutineLostHours)
        assertEquals("22.5h", snap.formattedAvgHoursPerPaper)

        // Calendar checks on Dec 14 at noon
        assertFalse(snap.isPastDec2026)
        assertEquals(31, snap.calendarDays.size)
        assertEquals(CalendarDayState.PAST, snap.calendarDays[12].state) // Dec 13
        val todayCell = snap.calendarDays[13] // Dec 14
        assertEquals(CalendarDayState.TODAY, todayCell.state)
        assertEquals(0.5f, todayCell.elapsedFraction, 0.001f)
        assertEquals("4.5h", todayCell.remainingNetStudyHoursFormatted)
        assertEquals(CalendarDayState.FUTURE, snap.calendarDays[14].state) // Dec 15
        assertEquals("9h", snap.calendarDays[14].remainingNetStudyHoursFormatted)

        // Next exam check: 02 JAN ENGLISH is 19 calendar days after Dec 14
        val firstExam = snap.examPapers.first()
        assertTrue(firstExam.isNextUpcoming)
        assertEquals(19, firstExam.daysRemaining)
    }

    @Test
    fun startOfDec31CutoffSubtracts24RawHours() {
        val now = epochUtc(2026, Calendar.DECEMBER, 14, 12, 0, 0)
        val snap = ExamCountdownCalculator.calculate(
            nowMillis = now,
            deadlineMode = DeadlineMode.START_OF_DEC_31,
            lockscreenPadding = false,
            timeZone = utc
        )

        assertEquals(0.05f, snap.topMarginFraction, 0.0001f)
        // Raw: 396.0h, Net (0.375): 148.5h = 148:30:00
        assertEquals("396.0h", snap.formattedRawClockHours)
        assertEquals("148:30:00", snap.formattedNetStudyTime)
    }

    @Test
    fun pastDec31CrossesOutAll31DaysAndHighlightsNextExam() {
        val now = epochUtc(2027, Calendar.JANUARY, 3, 10, 0, 0)
        val snap = ExamCountdownCalculator.calculate(
            nowMillis = now,
            deadlineMode = DeadlineMode.END_OF_DEC_31,
            lockscreenPadding = true,
            timeZone = utc
        )

        assertTrue(snap.isPastDec2026)
        assertEquals("000:00:00", snap.formattedNetStudyTime)
        assertEquals("0.0h", snap.formattedRawClockHours)
        assertTrue(snap.calendarDays.all { it.state == CalendarDayState.PAST })

        // Jan 2 English is over -> next upcoming is 05 JAN GEN. MATHS (2 days away)
        val nextExam = snap.examPapers.first { it.isNextUpcoming }
        assertEquals("05 JAN", nextExam.dateLabel)
        assertEquals("GEN. MATHS", nextExam.subjectLabel)
        assertEquals(2, nextExam.daysRemaining)
    }
}
