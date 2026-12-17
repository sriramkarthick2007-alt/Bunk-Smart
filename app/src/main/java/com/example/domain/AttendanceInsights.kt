package com.example.domain

import com.example.data.AttendanceLogEntity
import com.example.data.HolidayEntity
import com.example.data.LogStatus
import com.example.data.SubjectEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class DayHeatStatus {
    FULL,
    PARTIAL,
    ABSENT,
    NO_CLASS,
}

data class HeatmapDay(
    val dateKey: String,
    val displayDate: String,
    val dayNumber: String,
    val weekdayShort: String,
    val presentCount: Int,
    val absentCount: Int,
    val odMlCount: Int,
    val cancelledCount: Int,
    val status: DayHeatStatus,
    val holidayLabel: String? = null,
)

data class TrendPoint(
    val dateKey: String,
    val label: String,
    val percentage: Double,
    val attended: Int,
    val total: Int,
    val hasActivity: Boolean,
)

data class SubjectLeaveProjection(
    val subject: SubjectEntity,
    val scheduledOccurrences: Int,
    val missedPeriods: Int,
    val currentSnapshot: AttendanceSnapshot,
    val projectedSnapshot: AttendanceSnapshot,
)

data class DateRangeLeavePlan(
    val weekdayCount: Int,
    val skippedHolidaysCount: Int = 0,
    val totalMissedPeriods: Int,
    val staySafeCount: Int,
    val condonationCount: Int,
    val criticalCount: Int,
    val projections: List<SubjectLeaveProjection>,
)

data class AchievementBadge(
    val id: String,
    val title: String,
    val subtitle: String,
    val isUnlocked: Boolean,
    val progressText: String,
)

data class StreakAndBadgeSummary(
    val currentStreakDays: Int,
    val longestStreakDays: Int,
    val badges: List<AchievementBadge>,
)

object AttendanceInsights {

    fun todayDateKey(nowMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis))

    fun build28DayHeatmap(
        logs: List<AttendanceLogEntity>,
        countOdMlAsPresent: Boolean,
        holidays: List<HolidayEntity> = emptyList(),
        nowMillis: Long = System.currentTimeMillis(),
    ): List<HeatmapDay> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val displayFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val dayNumFmt = SimpleDateFormat("d", Locale.US)
        val weekdayFmt = SimpleDateFormat("EEE", Locale.getDefault())

        val grouped = logs.groupBy { keyFmt.format(Date(it.timestamp)) }
        val holidayByKey = holidays.associateBy { it.dateKey }

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -27)
        }

        return buildList {
            repeat(28) {
                val date = cal.time
                val key = keyFmt.format(date)
                val holiday = holidayByKey[key]
                val dayLogs = grouped[key].orEmpty()

                val present = dayLogs.filter { it.status == LogStatus.PRESENT.name }.sumOf { it.delta.coerceAtLeast(1) }
                val absent = dayLogs.filter { it.status == LogStatus.ABSENT.name }.sumOf { it.delta.coerceAtLeast(1) }
                val odMl = dayLogs.filter { it.status == LogStatus.OD_ML.name }.sumOf { it.delta.coerceAtLeast(1) }
                val cancelled = dayLogs.count { it.status == LogStatus.CANCELLED.name }

                val effectivePresent = present + if (countOdMlAsPresent) odMl else 0
                val effectiveTotal = present + absent + if (countOdMlAsPresent) odMl else 0

                val status = when {
                    holiday != null -> DayHeatStatus.NO_CLASS
                    effectiveTotal == 0 -> DayHeatStatus.NO_CLASS
                    effectivePresent == effectiveTotal -> DayHeatStatus.FULL
                    effectivePresent > 0 -> DayHeatStatus.PARTIAL
                    else -> DayHeatStatus.ABSENT
                }

                add(
                    HeatmapDay(
                        dateKey = key,
                        displayDate = displayFmt.format(date),
                        dayNumber = dayNumFmt.format(date),
                        weekdayShort = weekdayFmt.format(date),
                        presentCount = present,
                        absentCount = absent,
                        odMlCount = odMl,
                        cancelledCount = cancelled,
                        status = status,
                        holidayLabel = holiday?.label,
                    ),
                )
                cal.add(Calendar.DAY_OF_YEAR, 1)
            }
        }
    }

    fun buildAttendanceTrend(
        currentAttended: Int,
        currentTotal: Int,
        logs: List<AttendanceLogEntity>,
        countOdMlAsPresent: Boolean,
        days: Int = 7,
        nowMillis: Long = System.currentTimeMillis(),
    ): List<TrendPoint> {
        val safeDays = days.coerceIn(2, 60)
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = if (safeDays <= 7) {
            SimpleDateFormat("EEE", Locale.getDefault())
        } else {
            SimpleDateFormat("M/d", Locale.US)
        }

        val grouped = logs.groupBy { keyFmt.format(Date(it.timestamp)) }

        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        var runningAttended = currentAttended.coerceAtLeast(0)
        var runningTotal = currentTotal.coerceAtLeast(0)

        val reversed = ArrayList<TrendPoint>(safeDays)
        repeat(safeDays) {
            val date = cal.time
            val key = keyFmt.format(date)
            val dayLogs = grouped[key].orEmpty()

            val present = dayLogs.filter { it.status == LogStatus.PRESENT.name }.sumOf { it.delta.coerceAtLeast(1) }
            val absent = dayLogs.filter { it.status == LogStatus.ABSENT.name }.sumOf { it.delta.coerceAtLeast(1) }
            val odMl = dayLogs.filter { it.status == LogStatus.OD_ML.name }.sumOf { it.delta.coerceAtLeast(1) }

            val dayAttendedDelta = present + if (countOdMlAsPresent) odMl else 0
            val dayTotalDelta = present + absent + if (countOdMlAsPresent) odMl else 0

            val pct = if (runningTotal > 0) {
                (runningAttended.toDouble() / runningTotal.toDouble()) * 100.0
            } else {
                0.0
            }

            reversed.add(
                TrendPoint(
                    dateKey = key,
                    label = labelFmt.format(date),
                    percentage = pct.coerceIn(0.0, 100.0),
                    attended = runningAttended,
                    total = runningTotal,
                    hasActivity = dayTotalDelta > 0,
                ),
            )

            runningTotal = (runningTotal - dayTotalDelta).coerceAtLeast(0)
            runningAttended = (runningAttended - dayAttendedDelta).coerceIn(0, runningTotal)
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        return reversed.asReversed()
    }

    fun countWeekdaysAndScheduledClasses(
        subjects: List<SubjectEntity>,
        endDateMillis: Long,
        holidayDateKeys: Set<String> = emptySet(),
        nowMillis: Long = System.currentTimeMillis(),
    ): Pair<Int, Int> {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = endDateMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        if (startCal.after(endCal)) return 0 to 0

        var workingDays = 0
        var scheduledPeriods = 0
        val cursor = startCal.clone() as Calendar
        var guard = 0
        while (!cursor.after(endCal) && guard < 366) {
            val dow = cursor.get(Calendar.DAY_OF_WEEK)
            val dateKey = keyFmt.format(cursor.time)
            val isWeekday = dow != Calendar.SATURDAY && dow != Calendar.SUNDAY
            if (isWeekday && !holidayDateKeys.contains(dateKey)) {
                workingDays++
                scheduledPeriods += subjects.filter { it.isScheduledOn(dow) }.sumOf { it.periodWeight.coerceAtLeast(1) }
            }
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            guard++
        }

        val fallbackClasses = if (scheduledPeriods > 0) scheduledPeriods else workingDays * subjects.size.coerceAtLeast(1)
        return workingDays to fallbackClasses
    }

    fun estimateClassesFromWorkingDays(
        subjects: List<SubjectEntity>,
        workingDays: Int,
    ): Int {
        val safeDays = workingDays.coerceAtLeast(0)
        if (safeDays == 0) return 0
        val weeklyPeriods = subjects.sumOf {
            it.scheduledDaysPerWeek(weekdaysOnly = true) * it.periodWeight.coerceAtLeast(1)
        }
        return if (weeklyPeriods > 0) {
            ((safeDays * weeklyPeriods) / 5.0).roundToInt().coerceAtLeast(safeDays)
        } else {
            safeDays * subjects.size.coerceAtLeast(1)
        }
    }

    fun simulateDateRangeLeave(
        subjects: List<SubjectEntity>,
        fromDateMillis: Long,
        toDateMillis: Long,
        targetPercent: Int,
        condonationPercent: Int,
        countOdMlAsPresent: Boolean,
        holidayDateKeys: Set<String> = emptySet(),
    ): DateRangeLeavePlan {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val startCal = Calendar.getInstance().apply {
            timeInMillis = minOf(fromDateMillis, toDateMillis)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            timeInMillis = maxOf(fromDateMillis, toDateMillis)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }

        var weekdayCount = 0
        var skippedHolidays = 0
        val occurrenceCounts = mutableMapOf<Long, Int>()
        val cursor = startCal.clone() as Calendar
        var guard = 0
        while (!cursor.after(endCal) && guard < 180) {
            val dow = cursor.get(Calendar.DAY_OF_WEEK)
            val dateKey = keyFmt.format(cursor.time)
            val isMonToFri = dow in listOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY,
            )
            if (isMonToFri) {
                if (holidayDateKeys.contains(dateKey)) {
                    skippedHolidays++
                } else {
                    weekdayCount++
                    subjects.forEach { subject ->
                        if (subject.isScheduledOn(dow)) {
                            occurrenceCounts[subject.id] = (occurrenceCounts[subject.id] ?: 0) + 1
                        }
                    }
                }
            }
            cursor.add(Calendar.DAY_OF_YEAR, 1)
            guard++
        }

        val projections = subjects.map { subject ->
            val occurrences = occurrenceCounts[subject.id] ?: 0
            val missedPeriods = occurrences * subject.periodWeight.coerceAtLeast(1)
            val (effAtt, effTot) = AttendanceMath.effectiveCounts(
                baseAttended = subject.attendedClasses,
                baseTotal = subject.totalClasses,
                odMlClasses = subject.odMlClasses,
                countOdMlAsPresent = countOdMlAsPresent,
            )
            val currentSnap = AttendanceMath.calculateSnapshot(effAtt, effTot, targetPercent, condonationPercent)
            val projectedSnap = AttendanceMath.simulateWhatIf(
                attended = effAtt,
                total = effTot,
                targetPercent = targetPercent,
                classCount = missedPeriods,
                attendClasses = false,
                condonationPercent = condonationPercent,
            )
            SubjectLeaveProjection(
                subject = subject,
                scheduledOccurrences = occurrences,
                missedPeriods = missedPeriods,
                currentSnapshot = currentSnap,
                projectedSnapshot = projectedSnap,
            )
        }

        return DateRangeLeavePlan(
            weekdayCount = weekdayCount,
            skippedHolidaysCount = skippedHolidays,
            totalMissedPeriods = projections.sumOf { it.missedPeriods },
            staySafeCount = projections.count { it.projectedSnapshot.status == AttendanceStatus.SAFE },
            condonationCount = projections.count { it.projectedSnapshot.status == AttendanceStatus.WARNING },
            criticalCount = projections.count { it.projectedSnapshot.status == AttendanceStatus.CRITICAL },
            projections = projections,
        )
    }

    fun calculateStreaksAndBadges(
        logs: List<AttendanceLogEntity>,
        countOdMlAsPresent: Boolean,
        holidayDateKeys: Set<String> = emptySet(),
        subjectStatuses: List<AttendanceStatus>,
        overallPercentage: Double,
        overallTotal: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): StreakAndBadgeSummary {
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val grouped = logs.groupBy { keyFmt.format(Date(it.timestamp)) }

        fun dayStatusFor(dateKey: String): DayHeatStatus {
            if (holidayDateKeys.contains(dateKey)) return DayHeatStatus.NO_CLASS
            val dayLogs = grouped[dateKey].orEmpty()
            val present = dayLogs.filter { it.status == LogStatus.PRESENT.name }.sumOf { it.delta.coerceAtLeast(1) }
            val absent = dayLogs.filter { it.status == LogStatus.ABSENT.name }.sumOf { it.delta.coerceAtLeast(1) }
            val odMl = dayLogs.filter { it.status == LogStatus.OD_ML.name }.sumOf { it.delta.coerceAtLeast(1) }
            val effectivePresent = present + if (countOdMlAsPresent) odMl else 0
            val effectiveTotal = present + absent + if (countOdMlAsPresent) odMl else 0
            return when {
                effectiveTotal == 0 -> DayHeatStatus.NO_CLASS
                effectivePresent == effectiveTotal -> DayHeatStatus.FULL
                effectivePresent > 0 -> DayHeatStatus.PARTIAL
                else -> DayHeatStatus.ABSENT
            }
        }

        // Longest streak across all logged days in chronological order
        val sortedDateKeys = grouped.keys.sorted()
        var longest = 0
        var running = 0
        sortedDateKeys.forEach { key ->
            when (dayStatusFor(key)) {
                DayHeatStatus.FULL -> {
                    running++
                    if (running > longest) longest = running
                }
                DayHeatStatus.PARTIAL, DayHeatStatus.ABSENT -> {
                    running = 0
                }
                DayHeatStatus.NO_CLASS -> Unit
            }
        }

        // Current consecutive full-attendance streak walking backwards from today (look back up to 90 days)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var currentStreak = 0
        var isToday = true
        run {
            repeat(90) {
                val key = keyFmt.format(cal.time)
                when (dayStatusFor(key)) {
                    DayHeatStatus.FULL -> currentStreak++
                    DayHeatStatus.PARTIAL, DayHeatStatus.ABSENT -> return@run
                    DayHeatStatus.NO_CLASS -> {
                        // Today before logging or weekend/holiday doesn't break streak
                        if (!isToday) {
                            // keep scanning past weekend/holiday if we haven't hit a break
                        }
                    }
                }
                isToday = false
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        if (currentStreak > longest) longest = currentStreak

        val safeCount = subjectStatuses.count { it == AttendanceStatus.SAFE }
        val totalSubjects = subjectStatuses.size
        val allSafeUnlocked = totalSubjects > 0 && safeCount == totalSubjects
        val championUnlocked = overallTotal > 0 && overallPercentage >= 85.0
        val pctRounded = overallPercentage.roundToInt()

        val badges = listOf(
            AchievementBadge(
                id = "streak_3",
                title = "3-Day Momentum",
                subtitle = "3 full-attendance days in a row",
                isUnlocked = longest >= 3,
                progressText = "${longest.coerceAtMost(3)}/3d",
            ),
            AchievementBadge(
                id = "streak_7",
                title = "7-Day Streak",
                subtitle = "7 consecutive full-attendance days",
                isUnlocked = longest >= 7,
                progressText = "${longest.coerceAtMost(7)}/7d",
            ),
            AchievementBadge(
                id = "all_safe",
                title = "All Safe",
                subtitle = "All subjects above target %",
                isUnlocked = allSafeUnlocked,
                progressText = if (totalSubjects > 0) "$safeCount/$totalSubjects" else "0/0",
            ),
            AchievementBadge(
                id = "champion_85",
                title = "Attendance Champion 85%+",
                subtitle = "Reach 85%+ overall attendance",
                isUnlocked = championUnlocked,
                progressText = if (overallTotal > 0) "$pctRounded%/85%" else "0%/85%",
            ),
        )

        return StreakAndBadgeSummary(
            currentStreakDays = currentStreak,
            longestStreakDays = longest,
            badges = badges,
        )
    }
}
