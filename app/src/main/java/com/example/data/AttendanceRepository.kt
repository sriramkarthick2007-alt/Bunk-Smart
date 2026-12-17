package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

class AttendanceRepository(private val dao: AttendanceDao) {

    val semesters: Flow<List<SemesterEntity>> = dao.observeSemesters()
    val holidays: Flow<List<HolidayEntity>> = dao.observeHolidays()
    val settings: Flow<AppSettingsEntity> = dao.observeSettings().map { it ?: AppSettingsEntity() }

    @OptIn(ExperimentalCoroutinesApi::class)
    val subjectsForActiveSemester: Flow<List<SubjectEntity>> = settings.flatMapLatest { s ->
        dao.observeSubjectsForSemester(s.activeSemesterId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val logsForActiveSemester: Flow<List<AttendanceLogEntity>> = settings.flatMapLatest { s ->
        dao.observeLogsForSemester(s.activeSemesterId)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val actionHistoryForActiveSemester: Flow<List<ActionHistoryEntity>> = settings.flatMapLatest { s ->
        dao.observeActionHistoryForSemester(s.activeSemesterId)
    }

    suspend fun ensureSeededOnFirstLaunch() {
        val currentSemesters = dao.getAllSemestersOnce()
        val defaultSemesterId = if (currentSemesters.isEmpty()) {
            dao.insertSemester(SemesterEntity(name = "Semester 3", isArchived = false))
        } else {
            currentSemesters.first().id
        }

        val current = dao.getSettingsOnce()
        if (current == null || !current.hasSeededDefaults) {
            val existingSubjects = dao.getAllSubjectsOnce()
            if (existingSubjects.isEmpty()) {
                val now = System.currentTimeMillis()
                val sampleSubjects = defaultEngineeringSubjects(semesterId = defaultSemesterId, now = now)
                val insertedIds = dao.insertSubjects(sampleSubjects)
                val firstId = insertedIds.getOrNull(0) ?: 1L
                val secondId = insertedIds.getOrNull(1) ?: 2L
                val thirdId = insertedIds.getOrNull(2) ?: 3L
                val logIds = dao.insertLogs(
                    listOf(
                        AttendanceLogEntity(
                            semesterId = defaultSemesterId,
                            subjectId = firstId,
                            subjectName = sampleSubjects[0].name,
                            status = LogStatus.PRESENT.name,
                            delta = 1,
                            timestamp = now - 3_600_000L * 2,
                        ),
                        AttendanceLogEntity(
                            semesterId = defaultSemesterId,
                            subjectId = secondId,
                            subjectName = sampleSubjects[1].name,
                            status = LogStatus.ABSENT.name,
                            delta = 2,
                            timestamp = now - 3_600_000L * 5,
                        ),
                        AttendanceLogEntity(
                            semesterId = defaultSemesterId,
                            subjectId = thirdId,
                            subjectName = sampleSubjects[2].name,
                            status = LogStatus.PRESENT.name,
                            delta = 1,
                            timestamp = now - 86_400_000L,
                        ),
                        AttendanceLogEntity(
                            semesterId = defaultSemesterId,
                            subjectId = firstId,
                            subjectName = sampleSubjects[0].name,
                            status = LogStatus.PRESENT.name,
                            delta = 1,
                            timestamp = now - 86_400_000L * 2,
                        ),
                        AttendanceLogEntity(
                            semesterId = defaultSemesterId,
                            subjectId = secondId,
                            subjectName = sampleSubjects[1].name,
                            status = LogStatus.OD_ML.name,
                            delta = 2,
                            timestamp = now - 86_400_000L * 3,
                        ),
                    ),
                )
                dao.insertActionHistories(
                    listOf(
                        ActionHistoryEntity(
                            semesterId = defaultSemesterId,
                            subjectId = firstId,
                            subjectName = sampleSubjects[0].name,
                            status = LogStatus.PRESENT.name,
                            delta = 1,
                            createdLogId = logIds.getOrNull(0),
                            timestamp = now - 3_600_000L * 2,
                        ),
                        ActionHistoryEntity(
                            semesterId = defaultSemesterId,
                            subjectId = secondId,
                            subjectName = sampleSubjects[1].name,
                            status = LogStatus.ABSENT.name,
                            delta = 2,
                            createdLogId = logIds.getOrNull(1),
                            timestamp = now - 3_600_000L * 5,
                        ),
                    ),
                )
            }
            dao.upsertSettings(
                (current ?: AppSettingsEntity()).copy(
                    id = 1,
                    activeSemesterId = defaultSemesterId,
                    hasSeededDefaults = true,
                ),
            )
        }
    }

    suspend fun switchActiveSemester(semesterId: Long) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        dao.upsertSettings(current.copy(activeSemesterId = semesterId, hasSeededDefaults = true))
    }

    suspend fun archiveCurrentAndStartNewSemester(newSemesterName: String): Long {
        val currentSettings = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        val currentSem = dao.getSemesterById(currentSettings.activeSemesterId)
        val now = System.currentTimeMillis()
        if (currentSem != null && !currentSem.isArchived) {
            dao.updateSemester(currentSem.copy(isArchived = true, archivedAt = now))
        }
        val cleanName = newSemesterName.trim().ifEmpty {
            val count = dao.getAllSemestersOnce().size + 1
            "Semester $count"
        }
        val newSemId = dao.insertSemester(
            SemesterEntity(
                name = cleanName,
                isArchived = false,
                createdAt = now,
            ),
        )
        dao.upsertSettings(
            currentSettings.copy(
                activeSemesterId = newSemId,
                semesterEndDateMillis = null,
                remainingWorkingDays = null,
                hasSeededDefaults = true,
            ),
        )
        return newSemId
    }

    suspend fun addSubject(
        semesterId: Long,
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
        val safeTotal = total.coerceAtLeast(0)
        val safeAttended = attended.coerceIn(0, safeTotal)
        val safeOdMl = odMl.coerceAtLeast(0)
        val safeWeight = periodWeight.coerceIn(1, 6)
        dao.insertSubject(
            SubjectEntity(
                semesterId = semesterId,
                name = name.trim(),
                code = code.trim(),
                attendedClasses = safeAttended,
                totalClasses = safeTotal,
                odMlClasses = safeOdMl,
                periodWeight = safeWeight,
                scheduledDaysMask = scheduledDaysMask,
                facultyName = facultyName.trim(),
                roomNumber = roomNumber.trim(),
                resourceLink = resourceLink.trim(),
            ),
        )
    }

    suspend fun updateSubject(subject: SubjectEntity) {
        val safeTotal = subject.totalClasses.coerceAtLeast(0)
        val safeAttended = subject.attendedClasses.coerceIn(0, safeTotal)
        val safeOdMl = subject.odMlClasses.coerceAtLeast(0)
        val safeWeight = subject.periodWeight.coerceIn(1, 6)
        dao.updateSubject(
            subject.copy(
                name = subject.name.trim(),
                code = subject.code.trim(),
                attendedClasses = safeAttended,
                totalClasses = safeTotal,
                odMlClasses = safeOdMl,
                periodWeight = safeWeight,
                facultyName = subject.facultyName.trim(),
                roomNumber = subject.roomNumber.trim(),
                resourceLink = subject.resourceLink.trim(),
            ),
        )
    }

    suspend fun toggleSubjectScheduledDay(subject: SubjectEntity, dayBit: Int) {
        val hasDay = (subject.scheduledDaysMask and dayBit) != 0
        val nextMask = if (hasDay) {
            subject.scheduledDaysMask and dayBit.inv()
        } else {
            subject.scheduledDaysMask or dayBit
        }
        dao.updateSubject(subject.copy(scheduledDaysMask = nextMask))
    }

    suspend fun deleteSubject(id: Long) {
        dao.deleteHistoryForSubject(id)
        dao.deleteLogsForSubject(id)
        dao.deleteSubjectById(id)
    }

    suspend fun markAttendance(
        subject: SubjectEntity,
        status: LogStatus,
        deltaOverride: Int? = null,
        recordLog: Boolean = true,
    ): Long? {
        val delta = (deltaOverride ?: subject.periodWeight).coerceIn(1, 6)
        when (status) {
            LogStatus.PRESENT -> {
                dao.updateSubject(
                    subject.copy(
                        attendedClasses = subject.attendedClasses + delta,
                        totalClasses = subject.totalClasses + delta,
                    ),
                )
            }
            LogStatus.ABSENT -> {
                dao.updateSubject(
                    subject.copy(
                        totalClasses = subject.totalClasses + delta,
                    ),
                )
            }
            LogStatus.OD_ML -> {
                dao.updateSubject(
                    subject.copy(
                        odMlClasses = subject.odMlClasses + delta,
                    ),
                )
            }
            LogStatus.CANCELLED -> {
                // Cancelled classes do not affect attendance totals
            }
        }
        val now = System.currentTimeMillis()
        val logId = if (recordLog) {
            dao.insertLog(
                AttendanceLogEntity(
                    semesterId = subject.semesterId,
                    subjectId = subject.id,
                    subjectName = subject.name,
                    status = status.name,
                    delta = if (status == LogStatus.CANCELLED) 1 else delta,
                    timestamp = now,
                ),
            )
        } else {
            null
        }
        if (status != LogStatus.CANCELLED) {
            dao.insertActionHistory(
                ActionHistoryEntity(
                    semesterId = subject.semesterId,
                    subjectId = subject.id,
                    subjectName = subject.name,
                    status = status.name,
                    delta = delta,
                    createdLogId = logId,
                    timestamp = now,
                ),
            )
        }
        return logId
    }

    suspend fun markAllPresent(subjects: List<SubjectEntity>): List<Pair<SubjectEntity, Long>> {
        return dao.markAllPresentBatch(subjects, System.currentTimeMillis())
    }

    suspend fun revertActionHistory(action: ActionHistoryEntity): Boolean {
        if (action.isReverted) return false
        val subject = dao.getSubjectById(action.subjectId)
        if (subject != null) {
            val updated = when (action.status) {
                LogStatus.PRESENT.name -> {
                    val newTotal = (subject.totalClasses - action.delta).coerceAtLeast(0)
                    val newAttended = (subject.attendedClasses - action.delta).coerceIn(0, newTotal)
                    subject.copy(attendedClasses = newAttended, totalClasses = newTotal)
                }
                LogStatus.ABSENT.name -> {
                    val newTotal = (subject.totalClasses - action.delta).coerceAtLeast(0)
                    val newAttended = subject.attendedClasses.coerceIn(0, newTotal)
                    subject.copy(attendedClasses = newAttended, totalClasses = newTotal)
                }
                LogStatus.OD_ML.name -> {
                    subject.copy(odMlClasses = (subject.odMlClasses - action.delta).coerceAtLeast(0))
                }
                else -> subject
            }
            dao.updateSubject(updated)
        }
        action.createdLogId?.let { logId ->
            if (logId > 0L) dao.deleteLogById(logId)
        }
        dao.markActionReverted(action.id)
        return true
    }

    suspend fun restoreSubjectState(subject: SubjectEntity, logIdToDelete: Long?) {
        dao.updateSubject(subject)
        if (logIdToDelete != null && logIdToDelete > 0L) {
            dao.deleteLogById(logIdToDelete)
        }
    }

    suspend fun deleteLogEntry(logId: Long) {
        dao.deleteLogById(logId)
    }

    suspend fun addHoliday(dateMillis: Long, label: String) {
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(dateMillis))
        val cleanLabel = label.trim().ifEmpty { "College Holiday" }
        dao.insertHoliday(HolidayEntity(dateKey = dateKey, dateMillis = dateMillis, label = cleanLabel))
    }

    suspend fun deleteHoliday(id: Long) {
        dao.deleteHolidayById(id)
    }

    suspend fun updateTargetAndCondonation(target: Int, condonation: Int) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        val clampedTarget = target.coerceIn(50, 95)
        val clampedCondonation = condonation.coerceIn(40, (clampedTarget - 1).coerceAtLeast(40))
        dao.upsertSettings(
            current.copy(
                targetPercentage = clampedTarget,
                condonationPercentage = clampedCondonation,
                hasSeededDefaults = true,
            ),
        )
    }

    suspend fun updateDarkMode(isDarkMode: Boolean) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        dao.upsertSettings(current.copy(isDarkMode = isDarkMode, hasSeededDefaults = true))
    }

    suspend fun updateLanguageCode(languageCode: String) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        val normalized = if (languageCode == "ta") "ta" else "en"
        dao.upsertSettings(current.copy(languageCode = normalized, hasSeededDefaults = true))
    }

    suspend fun updateAccentTheme(accentTheme: String) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        dao.upsertSettings(current.copy(accentTheme = accentTheme, hasSeededDefaults = true))
    }

    suspend fun updateCountOdMlAsPresent(countAsPresent: Boolean) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        dao.upsertSettings(current.copy(countOdMlAsPresent = countAsPresent, hasSeededDefaults = true))
    }

    suspend fun updateSemesterCutoff(endDateMillis: Long?, workingDays: Int?) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        dao.upsertSettings(
            current.copy(
                semesterEndDateMillis = endDateMillis,
                remainingWorkingDays = workingDays?.coerceAtLeast(0),
                hasSeededDefaults = true,
            ),
        )
    }

    suspend fun updateReminderSettings(enabled: Boolean, hour: Int = 18, minute: Int = 0) {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity(hasSeededDefaults = true)
        dao.upsertSettings(
            current.copy(
                reminderEnabled = enabled,
                reminderHour = hour.coerceIn(0, 23),
                reminderMinute = minute.coerceIn(0, 59),
                hasSeededDefaults = true,
            ),
        )
    }

    suspend fun exportBackupJson(): String {
        val semesters = dao.getAllSemestersOnce()
        val subjects = dao.getAllSubjectsOnce()
        val logs = dao.getAllLogsOnce()
        val holidays = dao.getAllHolidaysOnce()
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        return BackupJsonSerializer.toJson(
            BackupPayload(
                targetPercentage = settings.targetPercentage,
                condonationPercentage = settings.condonationPercentage,
                isDarkMode = settings.isDarkMode,
                countOdMlAsPresent = settings.countOdMlAsPresent,
                semesterEndDateMillis = settings.semesterEndDateMillis,
                remainingWorkingDays = settings.remainingWorkingDays,
                activeSemesterId = settings.activeSemesterId,
                reminderEnabled = settings.reminderEnabled,
                reminderHour = settings.reminderHour,
                reminderMinute = settings.reminderMinute,
                languageCode = settings.languageCode,
                accentTheme = settings.accentTheme,
                semesters = semesters,
                subjects = subjects,
                logs = logs,
                holidays = holidays,
            ),
        )
    }

    suspend fun exportCsvForSemester(semesterId: Long): String {
        val settings = dao.getSettingsOnce() ?: AppSettingsEntity()
        val subjects = dao.getAllSubjectsOnce().filter { it.semesterId == semesterId }
        return CsvAttendanceSerializer.toCsv(
            subjects = subjects,
            countOdMlAsPresent = settings.countOdMlAsPresent,
            targetPercent = settings.targetPercentage,
            condonationPercent = settings.condonationPercentage,
        )
    }

    suspend fun importCsvSubjects(semesterId: Long, csvText: String): Result<Int> {
        return CsvAttendanceSerializer.fromCsv(csvText, semesterId).map { parsed ->
            dao.insertSubjects(parsed)
            parsed.size
        }
    }

    suspend fun importBackupJson(json: String): Result<Int> {
        val parsed = BackupJsonSerializer.fromJson(json)
        return parsed.map { payload ->
            dao.replaceAllDataWithSemesters(
                semesters = payload.semesters,
                subjects = payload.subjects,
                logs = payload.logs,
                holidays = payload.holidays,
                settings = AppSettingsEntity(
                    id = 1,
                    targetPercentage = payload.targetPercentage,
                    condonationPercentage = payload.condonationPercentage,
                    isDarkMode = payload.isDarkMode,
                    hasSeededDefaults = true,
                    countOdMlAsPresent = payload.countOdMlAsPresent,
                    semesterEndDateMillis = payload.semesterEndDateMillis,
                    remainingWorkingDays = payload.remainingWorkingDays,
                    activeSemesterId = payload.activeSemesterId,
                    reminderEnabled = payload.reminderEnabled,
                    reminderHour = payload.reminderHour,
                    reminderMinute = payload.reminderMinute,
                    languageCode = payload.languageCode,
                    accentTheme = payload.accentTheme,
                ),
            )
            payload.subjects.size
        }
    }

    suspend fun resetAllData() {
        val current = dao.getSettingsOnce() ?: AppSettingsEntity()
        val freshSemester = SemesterEntity(id = 1L, name = "Semester 3", isArchived = false)
        dao.replaceAllDataWithSemesters(
            semesters = listOf(freshSemester),
            subjects = emptyList(),
            logs = emptyList(),
            holidays = emptyList(),
            settings = current.copy(
                id = 1,
                targetPercentage = 75,
                condonationPercentage = 65,
                countOdMlAsPresent = true,
                semesterEndDateMillis = null,
                remainingWorkingDays = null,
                activeSemesterId = 1L,
                hasSeededDefaults = true,
            ),
        )
    }

    suspend fun loadSampleSubjects(semesterId: Long) {
        val now = System.currentTimeMillis()
        dao.insertSubjects(defaultEngineeringSubjects(semesterId = semesterId, now = now))
    }

    companion object {
        fun defaultEngineeringSubjects(
            semesterId: Long = 1L,
            now: Long = System.currentTimeMillis(),
        ): List<SubjectEntity> =
            listOf(
                SubjectEntity(
                    semesterId = semesterId,
                    name = "Data Structures & Algorithms",
                    code = "CS301",
                    attendedClasses = 28,
                    totalClasses = 32,
                    odMlClasses = 1,
                    periodWeight = 1,
                    scheduledDaysMask = SubjectEntity.MON or SubjectEntity.WED or SubjectEntity.FRI,
                    facultyName = "Dr. A. Raghavan",
                    roomNumber = "LH-204",
                    resourceLink = "https://classroom.google.com",
                    createdAt = now - 3000L,
                ),
                SubjectEntity(
                    semesterId = semesterId,
                    name = "Operating Systems Lab",
                    code = "CS304L",
                    attendedClasses = 18,
                    totalClasses = 25,
                    odMlClasses = 2,
                    periodWeight = 2,
                    scheduledDaysMask = SubjectEntity.MON or SubjectEntity.TUE or SubjectEntity.THU,
                    facultyName = "Prof. K. Meenakshi",
                    roomNumber = "CS Lab 3",
                    resourceLink = "https://classroom.google.com",
                    createdAt = now - 2000L,
                ),
                SubjectEntity(
                    semesterId = semesterId,
                    name = "Computer Networks",
                    code = "EC302",
                    attendedClasses = 12,
                    totalClasses = 20,
                    odMlClasses = 0,
                    periodWeight = 1,
                    scheduledDaysMask = SubjectEntity.TUE or SubjectEntity.WED or SubjectEntity.FRI,
                    facultyName = "Dr. S. Karthik",
                    roomNumber = "ECE-108",
                    resourceLink = "",
                    createdAt = now - 1000L,
                ),
            )
    }
}
