package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    // Semesters
    @Query("SELECT * FROM semesters ORDER BY isArchived ASC, createdAt DESC, id DESC")
    fun observeSemesters(): Flow<List<SemesterEntity>>

    @Query("SELECT * FROM semesters ORDER BY createdAt ASC, id ASC")
    suspend fun getAllSemestersOnce(): List<SemesterEntity>

    @Query("SELECT * FROM semesters WHERE id = :id")
    suspend fun getSemesterById(id: Long): SemesterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemester(semester: SemesterEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSemesters(semesters: List<SemesterEntity>): List<Long>

    @Update
    suspend fun updateSemester(semester: SemesterEntity)

    @Query("DELETE FROM semesters")
    suspend fun clearAllSemesters()

    // Subjects
    @Query("SELECT * FROM subjects WHERE semesterId = :semesterId ORDER BY createdAt ASC, id ASC")
    fun observeSubjectsForSemester(semesterId: Long): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects WHERE id = :id")
    suspend fun getSubjectById(id: Long): SubjectEntity?

    @Query("SELECT * FROM subjects ORDER BY semesterId ASC, createdAt ASC, id ASC")
    suspend fun getAllSubjectsOnce(): List<SubjectEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubject(subject: SubjectEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubjects(subjects: List<SubjectEntity>): List<Long>

    @Update
    suspend fun updateSubject(subject: SubjectEntity)

    @Update
    suspend fun updateSubjects(subjects: List<SubjectEntity>)

    @Query("DELETE FROM subjects WHERE id = :id")
    suspend fun deleteSubjectById(id: Long)

    @Query("DELETE FROM subjects")
    suspend fun clearAllSubjects()

    // Logs
    @Query("SELECT * FROM attendance_logs WHERE semesterId = :semesterId ORDER BY timestamp DESC, id DESC LIMIT 250")
    fun observeLogsForSemester(semesterId: Long): Flow<List<AttendanceLogEntity>>

    @Query("SELECT * FROM attendance_logs ORDER BY timestamp DESC, id DESC")
    suspend fun getAllLogsOnce(): List<AttendanceLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AttendanceLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<AttendanceLogEntity>): List<Long>

    @Query("DELETE FROM attendance_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM attendance_logs WHERE subjectId = :subjectId")
    suspend fun deleteLogsForSubject(subjectId: Long)

    @Query("DELETE FROM attendance_logs")
    suspend fun clearAllLogs()

    // Rolling 10-action undo timeline
    @Query("SELECT * FROM action_history WHERE semesterId = :semesterId AND isReverted = 0 ORDER BY timestamp DESC, id DESC LIMIT 10")
    fun observeActionHistoryForSemester(semesterId: Long): Flow<List<ActionHistoryEntity>>

    @Query("SELECT * FROM action_history ORDER BY timestamp DESC, id DESC")
    suspend fun getAllActionHistoryOnce(): List<ActionHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionHistory(action: ActionHistoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActionHistories(actions: List<ActionHistoryEntity>)

    @Query("UPDATE action_history SET isReverted = 1 WHERE id = :id")
    suspend fun markActionReverted(id: Long)

    @Query("DELETE FROM action_history WHERE subjectId = :subjectId")
    suspend fun deleteHistoryForSubject(subjectId: Long)

    @Query("DELETE FROM action_history")
    suspend fun clearAllActionHistory()

    // Holidays
    @Query("SELECT * FROM holidays ORDER BY dateKey ASC")
    fun observeHolidays(): Flow<List<HolidayEntity>>

    @Query("SELECT * FROM holidays ORDER BY dateKey ASC")
    suspend fun getAllHolidaysOnce(): List<HolidayEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHoliday(holiday: HolidayEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHolidays(holidays: List<HolidayEntity>)

    @Query("DELETE FROM holidays WHERE id = :id")
    suspend fun deleteHolidayById(id: Long)

    @Query("DELETE FROM holidays")
    suspend fun clearAllHolidays()

    // Settings
    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Transaction
    suspend fun replaceAllDataWithSemesters(
        semesters: List<SemesterEntity>,
        subjects: List<SubjectEntity>,
        logs: List<AttendanceLogEntity>,
        holidays: List<HolidayEntity>,
        settings: AppSettingsEntity,
    ) {
        clearAllActionHistory()
        clearAllLogs()
        clearAllSubjects()
        clearAllSemesters()
        clearAllHolidays()

        val targetSemesters = if (semesters.isEmpty()) {
            listOf(SemesterEntity(id = 1L, name = "Semester 3", isArchived = false))
        } else {
            semesters
        }
        val insertedSemIds = insertSemesters(targetSemesters)
        val oldSemIdToNewId = targetSemesters.mapIndexed { idx, s ->
            s.id to (insertedSemIds.getOrNull(idx) ?: 1L)
        }.toMap()

        val mappedSubjects = subjects.map { subject ->
            val mappedSem = oldSemIdToNewId[subject.semesterId] ?: insertedSemIds.firstOrNull() ?: 1L
            subject.copy(id = 0L, semesterId = mappedSem)
        }
        val insertedSubIds = insertSubjects(mappedSubjects)
        val subKeyToNewId = mappedSubjects.mapIndexed { idx, s ->
            (s.semesterId to s.name) to (insertedSubIds.getOrNull(idx) ?: 0L)
        }.toMap()

        val mappedLogs = logs.map { log ->
            val mappedSem = oldSemIdToNewId[log.semesterId] ?: insertedSemIds.firstOrNull() ?: 1L
            val mappedSubId = subKeyToNewId[mappedSem to log.subjectName] ?: log.subjectId
            log.copy(id = 0L, semesterId = mappedSem, subjectId = mappedSubId)
        }
        insertLogs(mappedLogs)
        insertHolidays(holidays.map { it.copy(id = 0L) })

        val newActiveSem = oldSemIdToNewId[settings.activeSemesterId]
            ?: targetSemesters.firstOrNull { !it.isArchived }?.let { oldSemIdToNewId[it.id] }
            ?: insertedSemIds.firstOrNull()
            ?: 1L
        upsertSettings(settings.copy(id = 1, activeSemesterId = newActiveSem))
    }

    @Transaction
    suspend fun markAllPresentBatch(subjects: List<SubjectEntity>, timestamp: Long): List<Pair<SubjectEntity, Long>> {
        if (subjects.isEmpty()) return emptyList()
        val updatedSubjects = subjects.map {
            val weight = it.periodWeight.coerceAtLeast(1)
            it.copy(
                attendedClasses = it.attendedClasses + weight,
                totalClasses = it.totalClasses + weight,
            )
        }
        updateSubjects(updatedSubjects)
        val logs = subjects.map {
            val weight = it.periodWeight.coerceAtLeast(1)
            AttendanceLogEntity(
                semesterId = it.semesterId,
                subjectId = it.id,
                subjectName = it.name,
                status = LogStatus.PRESENT.name,
                delta = weight,
                timestamp = timestamp,
            )
        }
        val logIds = insertLogs(logs)
        val historyEntries = subjects.mapIndexed { idx, subject ->
            val weight = subject.periodWeight.coerceAtLeast(1)
            ActionHistoryEntity(
                semesterId = subject.semesterId,
                subjectId = subject.id,
                subjectName = subject.name,
                status = LogStatus.PRESENT.name,
                delta = weight,
                createdLogId = logIds.getOrNull(idx),
                timestamp = timestamp,
            )
        }
        insertActionHistories(historyEntries)
        return subjects.mapIndexed { idx, original ->
            original to (logIds.getOrNull(idx) ?: 0L)
        }
    }
}
