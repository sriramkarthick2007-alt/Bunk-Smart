package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

@Entity(tableName = "semesters")
data class SemesterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val archivedAt: Long? = null,
)

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long = 1L,
    val name: String,
    val code: String = "",
    val attendedClasses: Int,
    val totalClasses: Int,
    val odMlClasses: Int = 0,
    val periodWeight: Int = 1,
    val scheduledDaysMask: Int = DEFAULT_WEEKDAYS_MASK,
    val facultyName: String = "",
    val roomNumber: String = "",
    val resourceLink: String = "",
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun isScheduledOn(calendarDayOfWeek: Int): Boolean {
        val bit = dayBit(calendarDayOfWeek)
        return (scheduledDaysMask and bit) != 0
    }

    fun isScheduledBit(dayBit: Int): Boolean = (scheduledDaysMask and dayBit) != 0

    fun scheduledDaysPerWeek(weekdaysOnly: Boolean = true): Int {
        val maskToCount = if (weekdaysOnly) {
            scheduledDaysMask and DEFAULT_WEEKDAYS_MASK
        } else {
            scheduledDaysMask
        }
        return Integer.bitCount(maskToCount)
    }

    companion object {
        const val MON = 1 shl 0
        const val TUE = 1 shl 1
        const val WED = 1 shl 2
        const val THU = 1 shl 3
        const val FRI = 1 shl 4
        const val SAT = 1 shl 5
        const val SUN = 1 shl 6
        const val DEFAULT_WEEKDAYS_MASK = MON or TUE or WED or THU or FRI

        val WEEKDAY_BITS = listOf(
            MON to "Mon",
            TUE to "Tue",
            WED to "Wed",
            THU to "Thu",
            FRI to "Fri",
        )

        fun dayBit(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
            Calendar.MONDAY -> MON
            Calendar.TUESDAY -> TUE
            Calendar.WEDNESDAY -> WED
            Calendar.THURSDAY -> THU
            Calendar.FRIDAY -> FRI
            Calendar.SATURDAY -> SAT
            Calendar.SUNDAY -> SUN
            else -> MON
        }
    }
}

enum class LogStatus {
    PRESENT,
    ABSENT,
    OD_ML,
    CANCELLED,
}

@Entity(tableName = "attendance_logs")
data class AttendanceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long = 1L,
    val subjectId: Long,
    val subjectName: String,
    val status: String,
    val delta: Int = 1,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "action_history")
data class ActionHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semesterId: Long = 1L,
    val subjectId: Long,
    val subjectName: String,
    val status: String,
    val delta: Int,
    val createdLogId: Long? = null,
    val isReverted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "holidays")
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val dateMillis: Long,
    val label: String,
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val targetPercentage: Int = 75,
    val condonationPercentage: Int = 65,
    val isDarkMode: Boolean = false,
    val hasSeededDefaults: Boolean = false,
    val countOdMlAsPresent: Boolean = true,
    val semesterEndDateMillis: Long? = null,
    val remainingWorkingDays: Int? = null,
    val activeSemesterId: Long = 1L,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 18,
    val reminderMinute: Int = 0,
    val languageCode: String = "en",
    val accentTheme: String = "ELECTRIC_BLUE",
)
