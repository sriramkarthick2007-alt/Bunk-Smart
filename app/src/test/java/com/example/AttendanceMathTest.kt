package com.example

import com.example.data.AttendanceLogEntity
import com.example.data.CsvAttendanceSerializer
import com.example.data.HolidayEntity
import com.example.data.LogStatus
import com.example.data.SubjectEntity
import com.example.domain.AttendanceInsights
import com.example.domain.AttendanceMath
import com.example.domain.AttendanceStatus
import com.example.domain.BunkAdvice
import com.example.domain.DayHeatStatus
import com.example.ui.stringsFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AttendanceMathTest {

    @Test
    fun zeroTotalClasses_returnsNoData() {
        val snap = AttendanceMath.calculateSnapshot(attended = 0, total = 0, targetPercent = 75)
        assertEquals(0.0, snap.percentage, 0.001)
        assertEquals(AttendanceStatus.NO_DATA, snap.status)
        assertTrue(snap.advice is BunkAdvice.NoClassesYet)
    }

    @Test
    fun safeAttendance_calculatesExactFloorSafeBunks() {
        val snap = AttendanceMath.calculateSnapshot(attended = 28, total = 32, targetPercent = 75)
        assertEquals(87.5, snap.percentage, 0.001)
        assertEquals(AttendanceStatus.SAFE, snap.status)
        assertEquals(BunkAdvice.SafeToBunk(5), snap.advice)
    }

    @Test
    fun warningAttendance_calculatesExactCeilRequiredClasses() {
        val snap = AttendanceMath.calculateSnapshot(attended = 18, total = 25, targetPercent = 75)
        assertEquals(72.0, snap.percentage, 0.001)
        assertEquals(AttendanceStatus.WARNING, snap.status)
        assertEquals(BunkAdvice.NeedToAttend(3, 75), snap.advice)
    }

    @Test
    fun criticalAttendance_calculatesExactCeilRequiredClasses() {
        val snap = AttendanceMath.calculateSnapshot(attended = 12, total = 20, targetPercent = 75)
        assertEquals(60.0, snap.percentage, 0.001)
        assertEquals(AttendanceStatus.CRITICAL, snap.status)
        assertEquals(BunkAdvice.NeedToAttend(12, 75), snap.advice)
    }

    @Test
    fun hundredPercentTargetEdgeCase_handlesCleanly() {
        val perfect = AttendanceMath.calculateSnapshot(attended = 10, total = 10, targetPercent = 100)
        assertEquals(AttendanceStatus.SAFE, perfect.status)
        assertEquals(BunkAdvice.SafeToBunk(0), perfect.advice)

        val missedOne = AttendanceMath.calculateSnapshot(attended = 9, total = 10, targetPercent = 100)
        assertTrue(missedOne.advice is BunkAdvice.ImpossibleTarget)
    }

    @Test
    fun odMlToggle_recalculatesEffectiveCounts() {
        val (attInc, totInc) = AttendanceMath.effectiveCounts(
            baseAttended = 18,
            baseTotal = 25,
            odMlClasses = 3,
            countOdMlAsPresent = true,
        )
        assertEquals(21, attInc)
        assertEquals(28, totInc)
        val snapInc = AttendanceMath.calculateSnapshot(attInc, totInc, 75)
        assertEquals(75.0, snapInc.percentage, 0.001)
        assertEquals(AttendanceStatus.SAFE, snapInc.status)

        val (attExc, totExc) = AttendanceMath.effectiveCounts(
            baseAttended = 18,
            baseTotal = 25,
            odMlClasses = 3,
            countOdMlAsPresent = false,
        )
        assertEquals(18, attExc)
        assertEquals(25, totExc)
        val snapExc = AttendanceMath.calculateSnapshot(attExc, totExc, 75)
        assertEquals(72.0, snapExc.percentage, 0.001)
        assertEquals(AttendanceStatus.WARNING, snapExc.status)
    }

    @Test
    fun semesterCutoff_calculatesMinNeededReachableAndLocked() {
        // 58/77 + 20 remaining = 97 total; 75% of 97 = 72.75 -> ceil 73; 73 - 58 = 15 needed
        val reachable = AttendanceMath.calculateSemesterCutoff(
            attended = 58,
            total = 77,
            targetPercent = 75,
            remainingClasses = 20,
        )
        assertTrue(reachable.isReachable)
        assertFalse(reachable.isAlreadyLockedSafe)
        assertEquals(15, reachable.minClassesNeeded)
        assertEquals(5, reachable.maxAllowedAbsences)

        // 40/77 + 10 remaining = 87; max possible 50/87 = 57.47% < 75%
        val unreachable = AttendanceMath.calculateSemesterCutoff(
            attended = 40,
            total = 77,
            targetPercent = 75,
            remainingClasses = 10,
        )
        assertFalse(unreachable.isReachable)

        // 80/90 + 10 remaining = 100; even 0 attended of 10 gives 80% >= 75%
        val locked = AttendanceMath.calculateSemesterCutoff(
            attended = 80,
            total = 90,
            targetPercent = 75,
            remainingClasses = 10,
        )
        assertTrue(locked.isReachable)
        assertTrue(locked.isAlreadyLockedSafe)
        assertEquals(0, locked.minClassesNeeded)
        assertEquals(10, locked.maxAllowedAbsences)
    }

    @Test
    fun heatmap28Day_classifiesFullPartialAbsentAndHoliday() {
        val now = 1_734_440_000_000L
        val oneDay = 86_400_000L
        val holidayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now - 4 * oneDay))
        val logs = listOf(
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now),
            AttendanceLogEntity(subjectId = 2, subjectName = "OS", status = LogStatus.PRESENT.name, timestamp = now - oneDay),
            AttendanceLogEntity(subjectId = 3, subjectName = "CN", status = LogStatus.ABSENT.name, timestamp = now - oneDay),
            AttendanceLogEntity(subjectId = 2, subjectName = "OS", status = LogStatus.ABSENT.name, timestamp = now - 2 * oneDay),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.CANCELLED.name, timestamp = now - 3 * oneDay),
        )
        val heatmap = AttendanceInsights.build28DayHeatmap(
            logs = logs,
            countOdMlAsPresent = true,
            holidays = listOf(HolidayEntity(dateKey = holidayKey, dateMillis = now - 4 * oneDay, label = "Pongal Leave")),
            nowMillis = now,
        )
        assertEquals(28, heatmap.size)
        assertEquals(DayHeatStatus.FULL, heatmap[27].status)
        assertEquals(DayHeatStatus.PARTIAL, heatmap[26].status)
        assertEquals(DayHeatStatus.ABSENT, heatmap[25].status)
        assertEquals(DayHeatStatus.NO_CLASS, heatmap[24].status)
        assertEquals(DayHeatStatus.NO_CLASS, heatmap[23].status)
        assertEquals("Pongal Leave", heatmap[23].holidayLabel)
    }

    @Test
    fun whatIfSimulation_projectsAttendAndMissAccurately() {
        val miss3 = AttendanceMath.simulateWhatIf(
            attended = 28,
            total = 32,
            targetPercent = 75,
            classCount = 3,
            attendClasses = false,
        )
        assertEquals(28, miss3.attended)
        assertEquals(35, miss3.total)
        assertEquals(80.0, miss3.percentage, 0.001)
        assertEquals(AttendanceStatus.SAFE, miss3.status)

        val attend3 = AttendanceMath.simulateWhatIf(
            attended = 18,
            total = 25,
            targetPercent = 75,
            classCount = 3,
            attendClasses = true,
        )
        assertEquals(21, attend3.attended)
        assertEquals(28, attend3.total)
        assertEquals(75.0, attend3.percentage, 0.001)
        assertEquals(AttendanceStatus.SAFE, attend3.status)
    }

    @Test
    fun attendanceTrend_reconstructsWeeklyAndMonthlyPercentages() {
        val now = 1_734_440_000_000L
        val oneDay = 86_400_000L
        val logs = listOf(
            AttendanceLogEntity(subjectId = 1, subjectName = "Signals", status = LogStatus.PRESENT.name, delta = 2, timestamp = now),
            AttendanceLogEntity(subjectId = 2, subjectName = "DSP", status = LogStatus.ABSENT.name, delta = 1, timestamp = now - oneDay),
        )
        val weekly = AttendanceInsights.buildAttendanceTrend(
            currentAttended = 20,
            currentTotal = 25,
            logs = logs,
            countOdMlAsPresent = true,
            days = 7,
            nowMillis = now,
        )
        assertEquals(7, weekly.size)
        // Today: 20/25 = 80.0%
        assertEquals(80.0, weekly.last().percentage, 0.01)
        assertTrue(weekly.last().hasActivity)
        // Yesterday before +2 Present today: 18/23
        assertEquals(18, weekly[5].attended)
        assertEquals(23, weekly[5].total)

        val monthly = AttendanceInsights.buildAttendanceTrend(
            currentAttended = 20,
            currentTotal = 25,
            logs = logs,
            countOdMlAsPresent = true,
            days = 30,
            nowMillis = now,
        )
        assertEquals(30, monthly.size)
    }

    @Test
    fun leavePlanner_skipsCustomHolidayDates() {
        // Pick a known Monday..Wednesday window
        val cal = Calendar.getInstance().apply {
            set(2026, Calendar.OCTOBER, 12, 12, 0, 0) // Monday Oct 12, 2026
            set(Calendar.MILLISECOND, 0)
        }
        val monMillis = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val tueKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        val wedMillis = cal.timeInMillis

        val subject = SubjectEntity(
            id = 1,
            name = "Signals & Systems",
            attendedClasses = 24,
            totalClasses = 30,
            periodWeight = 2,
            scheduledDaysMask = SubjectEntity.DEFAULT_WEEKDAYS_MASK,
        )
        val plan = AttendanceInsights.simulateDateRangeLeave(
            subjects = listOf(subject),
            fromDateMillis = monMillis,
            toDateMillis = wedMillis,
            targetPercent = 75,
            condonationPercent = 65,
            countOdMlAsPresent = true,
            holidayDateKeys = setOf(tueKey),
        )
        assertEquals(2, plan.weekdayCount)
        assertEquals(1, plan.skippedHolidaysCount)
        assertEquals(4, plan.totalMissedPeriods) // 2 days * 2 periodWeight
    }

    @Test
    fun streaksAndBadges_computesStreaksPastHolidaysAndUnlocksBadges() {
        val now = 1_734_440_000_000L
        val oneDay = 86_400_000L
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val holidayKey = keyFmt.format(Date(now - 2 * oneDay))

        // Full attendance on today, yesterday, day-3, day-4..day-8 with a holiday on day-2
        val logs = listOf(
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now - oneDay),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now - 3 * oneDay),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now - 4 * oneDay),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now - 5 * oneDay),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now - 6 * oneDay),
            AttendanceLogEntity(subjectId = 1, subjectName = "DSA", status = LogStatus.PRESENT.name, timestamp = now - 7 * oneDay),
        )
        val summary = AttendanceInsights.calculateStreaksAndBadges(
            logs = logs,
            countOdMlAsPresent = true,
            holidayDateKeys = setOf(holidayKey),
            subjectStatuses = listOf(AttendanceStatus.SAFE, AttendanceStatus.SAFE),
            overallPercentage = 88.0,
            overallTotal = 40,
            nowMillis = now,
        )
        assertEquals(7, summary.currentStreakDays)
        assertEquals(7, summary.longestStreakDays)
        assertTrue(summary.badges.all { it.isUnlocked })
    }

    @Test
    fun csvSerializer_exportsAndImportsWithQuotedCommasAndDetails() {
        val subjects = listOf(
            SubjectEntity(
                id = 1,
                semesterId = 1,
                name = "Signals, Systems & DSP",
                code = "EC301",
                attendedClasses = 28,
                totalClasses = 32,
                odMlClasses = 2,
                periodWeight = 2,
                facultyName = "Dr. A. Kumar",
                roomNumber = "LH-204",
                resourceLink = "https://classroom.example.edu/ec301",
            ),
        )
        val csv = CsvAttendanceSerializer.toCsv(
            subjects = subjects,
            countOdMlAsPresent = true,
            targetPercent = 75,
            condonationPercent = 65,
        )
        assertTrue(csv.contains("\"Signals, Systems & DSP\""))
        assertTrue(csv.contains("Dr. A. Kumar"))

        val imported = CsvAttendanceSerializer.fromCsv(csv, targetSemesterId = 4L).getOrThrow()
        assertEquals(1, imported.size)
        val restored = imported.first()
        assertEquals(4L, restored.semesterId)
        assertEquals("Signals, Systems & DSP", restored.name)
        assertEquals("EC301", restored.code)
        assertEquals(28, restored.attendedClasses)
        assertEquals(32, restored.totalClasses)
        assertEquals(2, restored.odMlClasses)
        assertEquals(2, restored.periodWeight)
        assertEquals("Dr. A. Kumar", restored.facultyName)
        assertEquals("LH-204", restored.roomNumber)
        assertEquals("https://classroom.example.edu/ec301", restored.resourceLink)
    }

    @Test
    fun tamilStrings_providesLocalizedLabelsAndAdvice() {
        val ta = stringsFor("ta")
        assertEquals("ta", ta.languageCode)
        assertEquals("பாதுகாப்பு", ta.statusLabel(AttendanceStatus.SAFE))
        assertEquals("சலுகை மண்டலம்", ta.statusLabel(AttendanceStatus.WARNING))
        assertEquals("அபாயம்", ta.statusLabel(AttendanceStatus.CRITICAL))
        assertTrue(ta.adviceMessage(BunkAdvice.SafeToBunk(3)).contains("3"))
        assertTrue(ta.adviceMessage(BunkAdvice.NeedToAttend(4, 75)).contains("75%"))
    }
}
