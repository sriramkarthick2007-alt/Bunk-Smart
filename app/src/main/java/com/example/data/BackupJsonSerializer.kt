package com.example.data

import org.json.JSONArray
import org.json.JSONObject

data class BackupPayload(
    val targetPercentage: Int,
    val condonationPercentage: Int = 65,
    val isDarkMode: Boolean,
    val countOdMlAsPresent: Boolean = true,
    val semesterEndDateMillis: Long? = null,
    val remainingWorkingDays: Int? = null,
    val activeSemesterId: Long = 1L,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 18,
    val reminderMinute: Int = 0,
    val languageCode: String = "en",
    val accentTheme: String = "ELECTRIC_BLUE",
    val semesters: List<SemesterEntity> = listOf(SemesterEntity(id = 1L, name = "Semester 3")),
    val subjects: List<SubjectEntity>,
    val logs: List<AttendanceLogEntity>,
    val holidays: List<HolidayEntity> = emptyList(),
)

object BackupJsonSerializer {

    fun toJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("version", 5)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("targetPercentage", payload.targetPercentage.coerceIn(50, 95))
        root.put("condonationPercentage", payload.condonationPercentage.coerceIn(40, payload.targetPercentage))
        root.put("isDarkMode", payload.isDarkMode)
        root.put("countOdMlAsPresent", payload.countOdMlAsPresent)
        root.put("activeSemesterId", payload.activeSemesterId)
        root.put("reminderEnabled", payload.reminderEnabled)
        root.put("reminderHour", payload.reminderHour)
        root.put("reminderMinute", payload.reminderMinute)
        root.put("languageCode", payload.languageCode)
        root.put("accentTheme", payload.accentTheme)
        if (payload.semesterEndDateMillis != null) {
            root.put("semesterEndDateMillis", payload.semesterEndDateMillis)
        }
        if (payload.remainingWorkingDays != null) {
            root.put("remainingWorkingDays", payload.remainingWorkingDays)
        }

        val semestersArray = JSONArray()
        payload.semesters.forEach { sem ->
            semestersArray.put(
                JSONObject().apply {
                    put("id", sem.id)
                    put("name", sem.name)
                    put("isArchived", sem.isArchived)
                    put("createdAt", sem.createdAt)
                    if (sem.archivedAt != null) put("archivedAt", sem.archivedAt)
                },
            )
        }
        root.put("semesters", semestersArray)

        val subjectsArray = JSONArray()
        payload.subjects.forEach { subject ->
            subjectsArray.put(
                JSONObject().apply {
                    put("semesterId", subject.semesterId)
                    put("name", subject.name)
                    put("code", subject.code)
                    put("attendedClasses", subject.attendedClasses)
                    put("totalClasses", subject.totalClasses)
                    put("odMlClasses", subject.odMlClasses)
                    put("periodWeight", subject.periodWeight)
                    put("scheduledDaysMask", subject.scheduledDaysMask)
                    put("facultyName", subject.facultyName)
                    put("roomNumber", subject.roomNumber)
                    put("resourceLink", subject.resourceLink)
                    put("createdAt", subject.createdAt)
                },
            )
        }
        root.put("subjects", subjectsArray)

        val logsArray = JSONArray()
        payload.logs.forEach { log ->
            logsArray.put(
                JSONObject().apply {
                    put("semesterId", log.semesterId)
                    put("subjectName", log.subjectName)
                    put("status", log.status)
                    put("delta", log.delta)
                    put("timestamp", log.timestamp)
                },
            )
        }
        root.put("logs", logsArray)

        val holidaysArray = JSONArray()
        payload.holidays.forEach { holiday ->
            holidaysArray.put(
                JSONObject().apply {
                    put("dateKey", holiday.dateKey)
                    put("dateMillis", holiday.dateMillis)
                    put("label", holiday.label)
                },
            )
        }
        root.put("holidays", holidaysArray)

        return root.toString(2)
    }

    fun fromJson(jsonString: String): Result<BackupPayload> = runCatching {
        val root = JSONObject(jsonString)
        val target = root.optInt("targetPercentage", 75).coerceIn(50, 95)
        val condonation = root.optInt("condonationPercentage", 65).coerceIn(40, (target - 1).coerceAtLeast(40))
        val isDark = root.optBoolean("isDarkMode", false)
        val countOdMlAsPresent = root.optBoolean("countOdMlAsPresent", true)
        val activeSemId = root.optLong("activeSemesterId", 1L)
        val reminderEnabled = root.optBoolean("reminderEnabled", false)
        val reminderHour = root.optInt("reminderHour", 18).coerceIn(0, 23)
        val reminderMinute = root.optInt("reminderMinute", 0).coerceIn(0, 59)
        val languageCode = root.optString("languageCode", "en").let { if (it == "ta") "ta" else "en" }
        val accentTheme = root.optString("accentTheme", "ELECTRIC_BLUE").ifBlank { "ELECTRIC_BLUE" }
        val semesterEndDateMillis = if (root.has("semesterEndDateMillis") && !root.isNull("semesterEndDateMillis")) {
            root.optLong("semesterEndDateMillis")
        } else {
            null
        }
        val remainingWorkingDays = if (root.has("remainingWorkingDays") && !root.isNull("remainingWorkingDays")) {
            root.optInt("remainingWorkingDays").coerceAtLeast(0)
        } else {
            null
        }

        val semestersJson = root.optJSONArray("semesters")
        val semesters = if (semestersJson != null && semestersJson.length() > 0) {
            buildList {
                for (i in 0 until semestersJson.length()) {
                    val obj = semestersJson.getJSONObject(i)
                    val id = obj.optLong("id", (i + 1).toLong())
                    val name = obj.optString("name", "Semester ${i + 1}").trim().ifEmpty { "Semester ${i + 1}" }
                    val isArchived = obj.optBoolean("isArchived", false)
                    val createdAt = obj.optLong("createdAt", System.currentTimeMillis() + i)
                    val archivedAt = if (obj.has("archivedAt") && !obj.isNull("archivedAt")) obj.optLong("archivedAt") else null
                    add(SemesterEntity(id = id, name = name, isArchived = isArchived, createdAt = createdAt, archivedAt = archivedAt))
                }
            }
        } else {
            listOf(SemesterEntity(id = 1L, name = "Semester 3", isArchived = false))
        }

        val subjectsJson = root.optJSONArray("subjects") ?: JSONArray()
        val subjects = buildList {
            for (i in 0 until subjectsJson.length()) {
                val obj = subjectsJson.getJSONObject(i)
                val name = obj.optString("name", "").trim()
                if (name.isEmpty()) continue
                val semesterId = obj.optLong("semesterId", semesters.first().id)
                val total = obj.optInt("totalClasses", 0).coerceAtLeast(0)
                val attended = obj.optInt("attendedClasses", 0).coerceIn(0, total)
                val odMl = obj.optInt("odMlClasses", 0).coerceAtLeast(0)
                val periodWeight = obj.optInt("periodWeight", 1).coerceIn(1, 6)
                val code = obj.optString("code", "").trim()
                val mask = obj.optInt("scheduledDaysMask", SubjectEntity.DEFAULT_WEEKDAYS_MASK)
                val facultyName = obj.optString("facultyName", "").trim()
                val roomNumber = obj.optString("roomNumber", "").trim()
                val resourceLink = obj.optString("resourceLink", "").trim()
                val createdAt = obj.optLong("createdAt", System.currentTimeMillis() + i)
                add(
                    SubjectEntity(
                        semesterId = semesterId,
                        name = name,
                        code = code,
                        attendedClasses = attended,
                        totalClasses = total,
                        odMlClasses = odMl,
                        periodWeight = periodWeight,
                        scheduledDaysMask = mask,
                        facultyName = facultyName,
                        roomNumber = roomNumber,
                        resourceLink = resourceLink,
                        createdAt = createdAt,
                    ),
                )
            }
        }

        val logsJson = root.optJSONArray("logs") ?: JSONArray()
        val validStatuses = setOf(
            LogStatus.PRESENT.name,
            LogStatus.ABSENT.name,
            LogStatus.OD_ML.name,
            LogStatus.CANCELLED.name,
        )
        val logs = buildList {
            for (i in 0 until logsJson.length()) {
                val obj = logsJson.getJSONObject(i)
                val subjectName = obj.optString("subjectName", "").trim()
                val status = obj.optString("status", "").uppercase()
                if (subjectName.isEmpty() || status !in validStatuses) continue
                val semesterId = obj.optLong("semesterId", semesters.first().id)
                val delta = obj.optInt("delta", 1).coerceIn(1, 6)
                val timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                add(
                    AttendanceLogEntity(
                        semesterId = semesterId,
                        subjectId = 0L,
                        subjectName = subjectName,
                        status = status,
                        delta = delta,
                        timestamp = timestamp,
                    ),
                )
            }
        }

        val holidaysJson = root.optJSONArray("holidays") ?: JSONArray()
        val holidays = buildList {
            for (i in 0 until holidaysJson.length()) {
                val obj = holidaysJson.getJSONObject(i)
                val dateKey = obj.optString("dateKey", "").trim()
                if (dateKey.isEmpty()) continue
                val dateMillis = obj.optLong("dateMillis", System.currentTimeMillis())
                val label = obj.optString("label", "Holiday").trim().ifEmpty { "Holiday" }
                add(HolidayEntity(dateKey = dateKey, dateMillis = dateMillis, label = label))
            }
        }

        BackupPayload(
            targetPercentage = target,
            condonationPercentage = condonation,
            isDarkMode = isDark,
            countOdMlAsPresent = countOdMlAsPresent,
            semesterEndDateMillis = semesterEndDateMillis,
            remainingWorkingDays = remainingWorkingDays,
            activeSemesterId = activeSemId,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour,
            reminderMinute = reminderMinute,
            languageCode = languageCode,
            accentTheme = accentTheme,
            semesters = semesters,
            subjects = subjects,
            logs = logs,
            holidays = holidays,
        )
    }
}
