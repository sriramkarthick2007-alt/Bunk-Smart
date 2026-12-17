package com.example.data

import com.example.domain.AttendanceMath
import java.util.Locale

object CsvAttendanceSerializer {

    private const val HEADER =
        "Subject Name,Course Code,Attended,Total,OD/ML,Effective Attended,Effective Total,Attendance %,Status,Period Weight,Faculty,Room,Resource Link"

    fun toCsv(
        subjects: List<SubjectEntity>,
        countOdMlAsPresent: Boolean,
        targetPercent: Int,
        condonationPercent: Int,
    ): String = buildString {
        appendLine(HEADER)
        subjects.forEach { subject ->
            val (effAtt, effTot) = AttendanceMath.effectiveCounts(
                baseAttended = subject.attendedClasses,
                baseTotal = subject.totalClasses,
                odMlClasses = subject.odMlClasses,
                countOdMlAsPresent = countOdMlAsPresent,
            )
            val snap = AttendanceMath.calculateSnapshot(
                attended = effAtt,
                total = effTot,
                targetPercent = targetPercent,
                condonationPercent = condonationPercent,
            )
            val pct = if (snap.total > 0) String.format(Locale.US, "%.1f%%", snap.percentage) else "0.0%"
            appendLine(
                listOf(
                    escapeCsv(subject.name),
                    escapeCsv(subject.code),
                    subject.attendedClasses.toString(),
                    subject.totalClasses.toString(),
                    subject.odMlClasses.toString(),
                    effAtt.toString(),
                    effTot.toString(),
                    escapeCsv(pct),
                    escapeCsv(snap.status.name),
                    subject.periodWeight.toString(),
                    escapeCsv(subject.facultyName),
                    escapeCsv(subject.roomNumber),
                    escapeCsv(subject.resourceLink),
                ).joinToString(","),
            )
        }
    }

    fun fromCsv(csvText: String, targetSemesterId: Long): Result<List<SubjectEntity>> = runCatching {
        val lines = csvText
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        require(lines.isNotEmpty()) { "CSV file is empty" }

        val firstCols = parseCsvLine(lines.first()).map { it.lowercase(Locale.US).trim() }
        val hasHeader = firstCols.firstOrNull()?.contains("subject") == true ||
            firstCols.any { it == "attended" || it == "total" }
        val dataLines = if (hasHeader) lines.drop(1) else lines

        val now = System.currentTimeMillis()
        val parsedSubjects = dataLines.mapIndexedNotNull { idx, line ->
            val cols = parseCsvLine(line)
            val name = cols.getOrNull(0)?.trim().orEmpty()
            if (name.isEmpty()) return@mapIndexedNotNull null
            val code = cols.getOrNull(1)?.trim().orEmpty()
            val total = cols.getOrNull(3)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val attended = (cols.getOrNull(2)?.trim()?.toIntOrNull() ?: 0).coerceIn(0, total)
            val odMl = cols.getOrNull(4)?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            // Support both 13-col full export CSV and compact 6-9 col CSV
            val weight = when {
                cols.size >= 10 -> cols.getOrNull(9)?.trim()?.toIntOrNull()
                else -> cols.getOrNull(5)?.trim()?.toIntOrNull()
            }?.coerceIn(1, 6) ?: 1
            val faculty = when {
                cols.size >= 11 -> cols.getOrNull(10)?.trim().orEmpty()
                else -> cols.getOrNull(6)?.trim().orEmpty()
            }
            val room = when {
                cols.size >= 12 -> cols.getOrNull(11)?.trim().orEmpty()
                else -> cols.getOrNull(7)?.trim().orEmpty()
            }
            val link = when {
                cols.size >= 13 -> cols.getOrNull(12)?.trim().orEmpty()
                else -> cols.getOrNull(8)?.trim().orEmpty()
            }
            SubjectEntity(
                semesterId = targetSemesterId,
                name = name,
                code = code,
                attendedClasses = attended,
                totalClasses = total,
                odMlClasses = odMl,
                periodWeight = weight,
                facultyName = faculty,
                roomNumber = room,
                resourceLink = link,
                createdAt = now + idx,
            )
        }
        require(parsedSubjects.isNotEmpty()) { "No valid subjects found in CSV" }
        parsedSubjects
    }

    private fun escapeCsv(value: String): String {
        val needsQuote = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuote) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
