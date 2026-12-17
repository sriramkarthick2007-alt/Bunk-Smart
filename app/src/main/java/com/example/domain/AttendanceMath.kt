package com.example.domain

import kotlin.math.ceil
import kotlin.math.floor

enum class AttendanceStatus {
    SAFE,
    WARNING,
    CRITICAL,
    NO_DATA,
}

sealed interface BunkAdvice {
    data class SafeToBunk(val count: Int) : BunkAdvice
    data class NeedToAttend(val count: Int, val targetPercent: Int) : BunkAdvice
    data class ImpossibleTarget(val targetPercent: Int) : BunkAdvice
    data object NoClassesYet : BunkAdvice
}

data class AttendanceSnapshot(
    val attended: Int,
    val total: Int,
    val percentage: Double,
    val status: AttendanceStatus,
    val advice: BunkAdvice,
)

data class SemesterCutoffResult(
    val remainingClasses: Int,
    val minClassesNeeded: Int,
    val maxAllowedAbsences: Int,
    val maxAchievablePercent: Double,
    val minPossiblePercent: Double,
    val isReachable: Boolean,
    val isAlreadyLockedSafe: Boolean,
)

object AttendanceMath {

    fun effectiveCounts(
        baseAttended: Int,
        baseTotal: Int,
        odMlClasses: Int,
        countOdMlAsPresent: Boolean,
    ): Pair<Int, Int> {
        val safeTotal = baseTotal.coerceAtLeast(0)
        val safeAttended = baseAttended.coerceIn(0, safeTotal)
        val safeOdMl = odMlClasses.coerceAtLeast(0)
        return if (countOdMlAsPresent) {
            (safeAttended + safeOdMl) to (safeTotal + safeOdMl)
        } else {
            safeAttended to safeTotal
        }
    }

    fun calculateSnapshot(
        attended: Int,
        total: Int,
        targetPercent: Int,
        condonationPercent: Int = (targetPercent - 10).coerceAtLeast(0),
    ): AttendanceSnapshot {
        val safeTotal = total.coerceAtLeast(0)
        val safeAttended = attended.coerceIn(0, safeTotal)
        val clampedTarget = targetPercent.coerceIn(1, 100)
        val clampedCondonation = condonationPercent.coerceIn(0, clampedTarget)

        if (safeTotal == 0) {
            return AttendanceSnapshot(
                attended = 0,
                total = 0,
                percentage = 0.0,
                status = AttendanceStatus.NO_DATA,
                advice = BunkAdvice.NoClassesYet,
            )
        }

        val percentage = (safeAttended.toDouble() / safeTotal.toDouble()) * 100.0
        val isSafe = safeAttended.toLong() * 100L >= clampedTarget.toLong() * safeTotal.toLong()
        val isCondonation = !isSafe && safeAttended.toLong() * 100L >= clampedCondonation.toLong() * safeTotal.toLong()

        val status = when {
            isSafe -> AttendanceStatus.SAFE
            isCondonation -> AttendanceStatus.WARNING
            else -> AttendanceStatus.CRITICAL
        }

        val advice = if (isSafe) {
            if (clampedTarget >= 100) {
                BunkAdvice.SafeToBunk(0)
            } else {
                val exactDouble = (100.0 * safeAttended - clampedTarget.toDouble() * safeTotal) / clampedTarget.toDouble()
                val safeBunks = floor(exactDouble + 1e-9).toInt().coerceAtLeast(0)
                BunkAdvice.SafeToBunk(safeBunks)
            }
        } else {
            if (clampedTarget >= 100) {
                BunkAdvice.ImpossibleTarget(clampedTarget)
            } else {
                val numerator = (clampedTarget.toLong() * safeTotal.toLong() - 100L * safeAttended).toDouble()
                val denominator = (100 - clampedTarget).toDouble()
                val required = ceil((numerator / denominator) - 1e-9).toInt().coerceAtLeast(1)
                BunkAdvice.NeedToAttend(required, clampedTarget)
            }
        }

        return AttendanceSnapshot(
            attended = safeAttended,
            total = safeTotal,
            percentage = percentage,
            status = status,
            advice = advice,
        )
    }

    fun simulateWhatIf(
        attended: Int,
        total: Int,
        targetPercent: Int,
        classCount: Int,
        attendClasses: Boolean,
        condonationPercent: Int = (targetPercent - 10).coerceAtLeast(0),
    ): AttendanceSnapshot {
        val safeDelta = classCount.coerceAtLeast(0)
        val newTotal = total.coerceAtLeast(0) + safeDelta
        val newAttended = if (attendClasses) {
            attended.coerceAtLeast(0) + safeDelta
        } else {
            attended.coerceAtLeast(0)
        }
        return calculateSnapshot(
            attended = newAttended,
            total = newTotal,
            targetPercent = targetPercent,
            condonationPercent = condonationPercent,
        )
    }

    fun calculateSemesterCutoff(
        attended: Int,
        total: Int,
        targetPercent: Int,
        remainingClasses: Int,
    ): SemesterCutoffResult {
        val safeTotal = total.coerceAtLeast(0)
        val safeAttended = attended.coerceIn(0, safeTotal)
        val safeRemaining = remainingClasses.coerceAtLeast(0)
        val clampedTarget = targetPercent.coerceIn(1, 100)

        val finalTotal = safeTotal + safeRemaining
        if (finalTotal == 0) {
            return SemesterCutoffResult(
                remainingClasses = 0,
                minClassesNeeded = 0,
                maxAllowedAbsences = 0,
                maxAchievablePercent = 0.0,
                minPossiblePercent = 0.0,
                isReachable = true,
                isAlreadyLockedSafe = false,
            )
        }

        val minTotalAttendedNeeded = ceil((clampedTarget.toLong() * finalTotal.toLong()) / 100.0 - 1e-9).toInt()
        val rawNeeded = (minTotalAttendedNeeded - safeAttended).coerceAtLeast(0)

        val maxAchievablePercent = ((safeAttended + safeRemaining).toDouble() / finalTotal.toDouble()) * 100.0
        val minPossiblePercent = (safeAttended.toDouble() / finalTotal.toDouble()) * 100.0
        val isReachable = rawNeeded <= safeRemaining
        val isAlreadyLockedSafe = rawNeeded == 0 && safeRemaining > 0
        val minClassesNeeded = rawNeeded.coerceAtMost(safeRemaining)
        val maxAllowedAbsences = (safeRemaining - rawNeeded).coerceAtLeast(0)

        return SemesterCutoffResult(
            remainingClasses = safeRemaining,
            minClassesNeeded = minClassesNeeded,
            maxAllowedAbsences = maxAllowedAbsences,
            maxAchievablePercent = maxAchievablePercent,
            minPossiblePercent = minPossiblePercent,
            isReachable = isReachable,
            isAlreadyLockedSafe = isAlreadyLockedSafe,
        )
    }
}
