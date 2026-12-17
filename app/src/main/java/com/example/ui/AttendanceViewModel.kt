package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActionHistoryEntity
import com.example.data.AppDatabase
import com.example.data.AppSettingsEntity
import com.example.data.AttendanceLogEntity
import com.example.data.AttendanceRepository
import com.example.data.HolidayEntity
import com.example.data.LogStatus
import com.example.data.SemesterEntity
import com.example.data.SubjectEntity
import com.example.domain.AttendanceInsights
import com.example.domain.AttendanceMath
import com.example.domain.AttendanceSnapshot
import com.example.domain.HeatmapDay
import com.example.domain.SemesterCutoffResult
import com.example.domain.StreakAndBadgeSummary
import com.example.domain.TrendPoint
import com.example.notifications.DailyReminderScheduler
import com.example.ui.theme.AccentTheme
import java.util.Calendar
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SubjectUiModel(
    val entity: SubjectEntity,
    val snapshot: AttendanceSnapshot,
    val canUndo: Boolean,
)

data class UndoSnapshot(
    val previousEntity: SubjectEntity,
    val logId: Long?,
)

data class AttendanceUiState(
    val isLoading: Boolean = true,
    val targetPercentage: Int = 75,
    val condonationPercentage: Int = 65,
    val isDarkMode: Boolean = false,
    val accentTheme: AccentTheme = AccentTheme.ELECTRIC_BLUE,
    val languageCode: String = "en",
    val countOdMlAsPresent: Boolean = true,
    val semesterEndDateMillis: Long? = null,
    val remainingWorkingDaysInput: Int? = null,
    val computedWorkingDays: Int = 0,
    val semesterCutoffResult: SemesterCutoffResult? = null,
    val totalOdMlClasses: Int = 0,
    val semesters: List<SemesterEntity> = emptyList(),
    val activeSemester: SemesterEntity? = null,
    val isArchivedReadOnly: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 18,
    val reminderMinute: Int = 0,
    val overallSnapshot: AttendanceSnapshot = AttendanceMath.calculateSnapshot(0, 0, 75, 65),
    val subjects: List<SubjectUiModel> = emptyList(),
    val todaySubjects: List<SubjectUiModel> = emptyList(),
    val holidays: List<HolidayEntity> = emptyList(),
    val holidayDateKeys: Set<String> = emptySet(),
    val todayHoliday: HolidayEntity? = null,
    val recentLogs: List<AttendanceLogEntity> = emptyList(),
    val actionHistory: List<ActionHistoryEntity> = emptyList(),
    val heatmapDays: List<HeatmapDay> = emptyList(),
    val weeklyTrend: List<TrendPoint> = emptyList(),
    val monthlyTrend: List<TrendPoint> = emptyList(),
    val streakSummary: StreakAndBadgeSummary = StreakAndBadgeSummary(0, 0, emptyList()),
)

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: AttendanceRepository by lazy {
        val dao = AppDatabase.getInstance(application).attendanceDao()
        AttendanceRepository(dao)
    }

    private val undoStacks = MutableStateFlow<Map<Long, List<UndoSnapshot>>>(emptyMap())
    private val isInitialized = MutableStateFlow(false)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<AttendanceUiState> = combine(
        repository.semesters,
        repository.subjectsForActiveSemester,
        repository.logsForActiveSemester,
        repository.actionHistoryForActiveSemester,
        repository.holidays,
        repository.settings,
        undoStacks,
        isInitialized,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val semesters = values[0] as List<SemesterEntity>
        @Suppress("UNCHECKED_CAST")
        val subjects = values[1] as List<SubjectEntity>
        @Suppress("UNCHECKED_CAST")
        val logs = values[2] as List<AttendanceLogEntity>
        @Suppress("UNCHECKED_CAST")
        val actionHistory = values[3] as List<ActionHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val holidays = values[4] as List<HolidayEntity>
        val settings = values[5] as AppSettingsEntity
        @Suppress("UNCHECKED_CAST")
        val stacks = values[6] as Map<Long, List<UndoSnapshot>>
        val ready = values[7] as Boolean

        val target = settings.targetPercentage.coerceIn(50, 95)
        val condonation = settings.condonationPercentage.coerceIn(40, (target - 1).coerceAtLeast(40))
        val countOdMlAsPresent = settings.countOdMlAsPresent
        val activeSemester = semesters.firstOrNull { it.id == settings.activeSemesterId } ?: semesters.firstOrNull()
        val isArchived = activeSemester?.isArchived == true

        val subjectModels = subjects.map { entity ->
            val (effAttended, effTotal) = AttendanceMath.effectiveCounts(
                baseAttended = entity.attendedClasses,
                baseTotal = entity.totalClasses,
                odMlClasses = entity.odMlClasses,
                countOdMlAsPresent = countOdMlAsPresent,
            )
            SubjectUiModel(
                entity = entity,
                snapshot = AttendanceMath.calculateSnapshot(
                    attended = effAttended,
                    total = effTotal,
                    targetPercent = target,
                    condonationPercent = condonation,
                ),
                canUndo = !isArchived && !stacks[entity.id].isNullOrEmpty(),
            )
        }

        val totalAttended = subjectModels.sumOf { it.snapshot.attended }
        val totalConducted = subjectModels.sumOf { it.snapshot.total }
        val totalOdMl = subjects.sumOf { it.odMlClasses }

        val overall = AttendanceMath.calculateSnapshot(
            attended = totalAttended,
            total = totalConducted,
            targetPercent = target,
            condonationPercent = condonation,
        )

        val todayKey = AttendanceInsights.todayDateKey()
        val holidayDateKeys = holidays.map { it.dateKey }.toSet()
        val todayHoliday = holidays.firstOrNull { it.dateKey == todayKey }

        val todayDow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val scheduledToday = subjectModels.filter { it.entity.isScheduledOn(todayDow) }

        val heatmap = AttendanceInsights.build28DayHeatmap(
            logs = logs,
            countOdMlAsPresent = countOdMlAsPresent,
            holidays = holidays,
        )

        val weeklyTrend = AttendanceInsights.buildAttendanceTrend(
            currentAttended = totalAttended,
            currentTotal = totalConducted,
            logs = logs,
            countOdMlAsPresent = countOdMlAsPresent,
            days = 7,
        )
        val monthlyTrend = AttendanceInsights.buildAttendanceTrend(
            currentAttended = totalAttended,
            currentTotal = totalConducted,
            logs = logs,
            countOdMlAsPresent = countOdMlAsPresent,
            days = 30,
        )
        val streakSummary = AttendanceInsights.calculateStreaksAndBadges(
            logs = logs,
            countOdMlAsPresent = countOdMlAsPresent,
            holidayDateKeys = holidayDateKeys,
            subjectStatuses = subjectModels.map { it.snapshot.status },
            overallPercentage = overall.percentage,
            overallTotal = overall.total,
        )

        val (workingDays, remainingClasses) = when {
            settings.semesterEndDateMillis != null -> {
                AttendanceInsights.countWeekdaysAndScheduledClasses(
                    subjects = subjects,
                    endDateMillis = settings.semesterEndDateMillis,
                    holidayDateKeys = holidayDateKeys,
                )
            }
            settings.remainingWorkingDays != null -> {
                val days = settings.remainingWorkingDays
                days to AttendanceInsights.estimateClassesFromWorkingDays(subjects, days)
            }
            else -> 0 to 0
        }

        val cutoffResult = if (settings.semesterEndDateMillis != null || settings.remainingWorkingDays != null) {
            AttendanceMath.calculateSemesterCutoff(
                attended = totalAttended,
                total = totalConducted,
                targetPercent = target,
                remainingClasses = remainingClasses,
            )
        } else {
            null
        }

        AttendanceUiState(
            isLoading = !ready,
            targetPercentage = target,
            condonationPercentage = condonation,
            isDarkMode = settings.isDarkMode,
            accentTheme = AccentTheme.fromStored(settings.accentTheme),
            languageCode = if (settings.languageCode == "ta") "ta" else "en",
            countOdMlAsPresent = countOdMlAsPresent,
            semesterEndDateMillis = settings.semesterEndDateMillis,
            remainingWorkingDaysInput = settings.remainingWorkingDays,
            computedWorkingDays = workingDays,
            semesterCutoffResult = cutoffResult,
            totalOdMlClasses = totalOdMl,
            semesters = semesters,
            activeSemester = activeSemester,
            isArchivedReadOnly = isArchived,
            reminderEnabled = settings.reminderEnabled,
            reminderHour = settings.reminderHour,
            reminderMinute = settings.reminderMinute,
            overallSnapshot = overall,
            subjects = subjectModels,
            todaySubjects = scheduledToday,
            holidays = holidays,
            holidayDateKeys = holidayDateKeys,
            todayHoliday = todayHoliday,
            recentLogs = logs,
            actionHistory = actionHistory,
            heatmapDays = heatmap,
            weeklyTrend = weeklyTrend,
            monthlyTrend = monthlyTrend,
            streakSummary = streakSummary,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AttendanceUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededOnFirstLaunch()
            isInitialized.value = true
        }
    }

    fun toggleDarkMode() {
        val next = !uiState.value.isDarkMode
        viewModelScope.launch {
            repository.updateDarkMode(next)
        }
    }

    fun toggleLanguage() {
        val next = if (uiState.value.languageCode == "ta") "en" else "ta"
        viewModelScope.launch {
            repository.updateLanguageCode(next)
        }
    }

    fun updateLanguage(languageCode: String) {
        viewModelScope.launch {
            repository.updateLanguageCode(languageCode)
        }
    }

    fun updateAccentTheme(theme: AccentTheme) {
        viewModelScope.launch {
            repository.updateAccentTheme(theme.name)
        }
    }

    fun updateTargetPercentage(target: Int) {
        val clampedTarget = target.coerceIn(50, 95)
        val clampedCond = uiState.value.condonationPercentage.coerceIn(40, (clampedTarget - 1).coerceAtLeast(40))
        viewModelScope.launch {
            repository.updateTargetAndCondonation(clampedTarget, clampedCond)
        }
    }

    fun updateCondonationPercentage(condonation: Int) {
        val target = uiState.value.targetPercentage
        val clampedCond = condonation.coerceIn(40, (target - 1).coerceAtLeast(40))
        viewModelScope.launch {
            repository.updateTargetAndCondonation(target, clampedCond)
        }
    }

    fun updateCountOdMlAsPresent(countAsPresent: Boolean) {
        viewModelScope.launch {
            repository.updateCountOdMlAsPresent(countAsPresent)
        }
    }

    fun updateSemesterEndDate(endDateMillis: Long?) {
        if (uiState.value.isArchivedReadOnly) return
        viewModelScope.launch {
            repository.updateSemesterCutoff(endDateMillis = endDateMillis, workingDays = null)
        }
    }

    fun updateRemainingWorkingDays(workingDays: Int?) {
        if (uiState.value.isArchivedReadOnly) return
        viewModelScope.launch {
            repository.updateSemesterCutoff(endDateMillis = null, workingDays = workingDays)
        }
    }

    fun clearSemesterCutoff() {
        viewModelScope.launch {
            repository.updateSemesterCutoff(endDateMillis = null, workingDays = null)
        }
    }

    fun addHoliday(dateMillis: Long, label: String) {
        viewModelScope.launch {
            repository.addHoliday(dateMillis, label)
            val clean = label.trim().ifEmpty { "College Holiday" }
            _events.tryEmit("Added holiday: $clean")
        }
    }

    fun deleteHoliday(id: Long) {
        viewModelScope.launch {
            repository.deleteHoliday(id)
            _events.tryEmit("Removed holiday")
        }
    }

    fun switchSemester(semesterId: Long) {
        undoStacks.value = emptyMap()
        viewModelScope.launch {
            repository.switchActiveSemester(semesterId)
        }
    }

    fun archiveAndStartNewSemester(newSemesterName: String) {
        undoStacks.value = emptyMap()
        viewModelScope.launch {
            repository.archiveCurrentAndStartNewSemester(newSemesterName)
            _events.tryEmit("Archived semester and started ${newSemesterName.trim().ifEmpty { "new semester" }}")
        }
    }

    fun updateReminder(enabled: Boolean, hour: Int = 18, minute: Int = 0) {
        val appContext = getApplication<Application>()
        viewModelScope.launch {
            repository.updateReminderSettings(enabled, hour, minute)
            if (enabled) {
                DailyReminderScheduler.scheduleDailyReminder(appContext, hour, minute)
                _events.tryEmit("Daily 6:00 PM reminder enabled")
            } else {
                DailyReminderScheduler.cancelDailyReminder(appContext)
                _events.tryEmit("Daily reminder turned off")
            }
        }
    }

    fun sendTestNotification() {
        DailyReminderScheduler.postReminderNotification(getApplication())
        _events.tryEmit("Test reminder sent")
    }

    fun markPresent(subject: SubjectEntity, deltaOverride: Int? = null) {
        val delta = (deltaOverride ?: subject.periodWeight).coerceIn(1, 6)
        markStatus(subject, LogStatus.PRESENT, delta, "Marked +$delta Present for ${subject.name}")
    }

    fun markAbsent(subject: SubjectEntity, deltaOverride: Int? = null) {
        val delta = (deltaOverride ?: subject.periodWeight).coerceIn(1, 6)
        markStatus(subject, LogStatus.ABSENT, delta, "Marked +$delta Absent for ${subject.name}")
    }

    fun markOdMl(subject: SubjectEntity, deltaOverride: Int? = null) {
        val delta = (deltaOverride ?: subject.periodWeight).coerceIn(1, 6)
        markStatus(subject, LogStatus.OD_ML, delta, "Marked +$delta OD/ML for ${subject.name}")
    }

    fun markCancelled(subject: SubjectEntity) {
        if (uiState.value.isArchivedReadOnly) return
        markStatus(subject, LogStatus.CANCELLED, 1, "Marked Cancelled for ${subject.name}")
    }

    fun markAllTodayPresent() {
        if (uiState.value.isArchivedReadOnly) return
        val todayList = uiState.value.todaySubjects.map { it.entity }
        if (todayList.isEmpty()) {
            _events.tryEmit("No classes scheduled for today")
            return
        }
        viewModelScope.launch {
            val pairs = repository.markAllPresent(todayList)
            undoStacks.update { current ->
                var updated = current
                pairs.forEach { (original, logId) ->
                    val existing = updated[original.id].orEmpty()
                    updated = updated + (original.id to (existing + UndoSnapshot(original, logId)))
                }
                updated
            }
            _events.tryEmit("Marked all ${todayList.size} scheduled classes Present")
        }
    }

    private fun markStatus(
        subject: SubjectEntity,
        status: LogStatus,
        deltaOverride: Int,
        toastMessage: String,
    ) {
        if (uiState.value.isArchivedReadOnly) return
        viewModelScope.launch {
            val logId = repository.markAttendance(
                subject = subject,
                status = status,
                deltaOverride = deltaOverride,
                recordLog = true,
            )
            if (status != LogStatus.CANCELLED) {
                undoStacks.update { current ->
                    val existing = current[subject.id].orEmpty()
                    current + (subject.id to (existing + UndoSnapshot(subject, logId)))
                }
            }
            _events.tryEmit(toastMessage)
        }
    }

    fun undoSubject(subjectId: Long) {
        if (uiState.value.isArchivedReadOnly) return
        val stack = undoStacks.value[subjectId].orEmpty()
        if (stack.isEmpty()) return
        val last = stack.last()
        undoStacks.update { current ->
            val updated = stack.dropLast(1)
            if (updated.isEmpty()) current - subjectId else current + (subjectId to updated)
        }
        viewModelScope.launch {
            repository.restoreSubjectState(last.previousEntity, last.logId)
            _events.tryEmit("Undid last update for ${last.previousEntity.name}")
        }
    }

    fun revertAction(action: ActionHistoryEntity) {
        if (uiState.value.isArchivedReadOnly || action.isReverted) return
        viewModelScope.launch {
            val ok = repository.revertActionHistory(action)
            if (ok) {
                undoStacks.update { it - action.subjectId }
                _events.tryEmit("Reverted +${action.delta} ${action.status} for ${action.subjectName}")
            }
        }
    }

    fun undoMostRecentAction() {
        if (uiState.value.isArchivedReadOnly) return
        val latest = uiState.value.actionHistory.firstOrNull { !it.isReverted }
        if (latest != null) {
            revertAction(latest)
        } else {
            val fallbackEntry = undoStacks.value.entries.firstOrNull { it.value.isNotEmpty() }
            if (fallbackEntry != null) {
                undoSubject(fallbackEntry.key)
            } else {
                _events.tryEmit("Nothing to undo")
            }
        }
    }

    fun toggleScheduledDay(subject: SubjectEntity, dayBit: Int) {
        if (uiState.value.isArchivedReadOnly) return
        viewModelScope.launch {
            repository.toggleSubjectScheduledDay(subject, dayBit)
        }
    }

    fun addSubject(
        name: String,
        code: String,
        attended: Int,
        total: Int,
        odMl: Int,
        periodWeight: Int,
        scheduledDaysMask: Int,
        facultyName: String = "",
        roomNumber: String = "",
        resourceLink: String = "",
    ) {
        if (uiState.value.isArchivedReadOnly || name.isBlank()) return
        val semesterId = uiState.value.activeSemester?.id ?: 1L
        viewModelScope.launch {
            repository.addSubject(
                semesterId = semesterId,
                name = name,
                code = code,
                attended = attended,
                total = total,
                odMl = odMl,
                periodWeight = periodWeight,
                scheduledDaysMask = scheduledDaysMask,
                facultyName = facultyName,
                roomNumber = roomNumber,
                resourceLink = resourceLink,
            )
            _events.tryEmit("Added ${name.trim()}")
        }
    }

    fun updateSubject(subject: SubjectEntity) {
        if (uiState.value.isArchivedReadOnly || subject.name.isBlank()) return
        undoStacks.update { it - subject.id }
        viewModelScope.launch {
            repository.updateSubject(subject)
            _events.tryEmit("Updated ${subject.name.trim()}")
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        if (uiState.value.isArchivedReadOnly) return
        undoStacks.update { it - subject.id }
        viewModelScope.launch {
            repository.deleteSubject(subject.id)
            _events.tryEmit("Deleted ${subject.name}")
        }
    }

    fun deleteLog(logId: Long) {
        if (uiState.value.isArchivedReadOnly) return
        viewModelScope.launch {
            repository.deleteLogEntry(logId)
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun exportCsv(): String {
        val semesterId = uiState.value.activeSemester?.id ?: 1L
        return repository.exportCsvForSemester(semesterId)
    }

    fun importCsv(csvText: String) {
        if (uiState.value.isArchivedReadOnly) {
            _events.tryEmit("Switch to an active semester before importing CSV")
            return
        }
        val semesterId = uiState.value.activeSemester?.id ?: 1L
        viewModelScope.launch {
            repository.importCsvSubjects(semesterId, csvText)
                .onSuccess { count ->
                    _events.tryEmit("Imported $count subjects from CSV")
                }
                .onFailure {
                    _events.tryEmit("Could not parse CSV file — check columns")
                }
        }
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            repository.importBackupJson(json)
                .onSuccess { count ->
                    undoStacks.value = emptyMap()
                    _events.tryEmit("Imported $count subjects from backup")
                }
                .onFailure {
                    _events.tryEmit("Invalid backup JSON format")
                }
        }
    }

    fun resetAllData() {
        undoStacks.value = emptyMap()
        viewModelScope.launch {
            repository.resetAllData()
            _events.tryEmit("All data cleared")
        }
    }

    fun loadSampleSubjects() {
        if (uiState.value.isArchivedReadOnly) return
        val semesterId = uiState.value.activeSemester?.id ?: 1L
        viewModelScope.launch {
            repository.loadSampleSubjects(semesterId)
            _events.tryEmit("Loaded sample engineering subjects")
        }
    }
}
