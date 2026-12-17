package com.example

import com.example.data.BackupJsonSerializer
import com.example.data.BackupPayload
import com.example.data.HolidayEntity
import com.example.data.SemesterEntity
import com.example.data.SubjectEntity
import com.example.domain.AttendanceMath
import com.example.domain.SummaryCardRenderer
import com.example.ui.AttendanceUiState
import com.example.ui.SubjectUiModel
import com.example.ui.theme.AccentTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupAndRenderRobolectricTest {

    @Test
    fun backupJsonSerializer_v5RoundTripAndLegacyDefaults() {
        val payload = BackupPayload(
            targetPercentage = 80,
            condonationPercentage = 70,
            isDarkMode = true,
            countOdMlAsPresent = false,
            languageCode = "ta",
            accentTheme = AccentTheme.SUNSET_ORANGE.name,
            semesters = listOf(SemesterEntity(id = 1L, name = "Semester 4")),
            subjects = listOf(
                SubjectEntity(
                    semesterId = 1L,
                    name = "Machine Learning",
                    code = "CS402",
                    attendedClasses = 25,
                    totalClasses = 30,
                    odMlClasses = 2,
                    periodWeight = 2,
                    facultyName = "Prof. Meera",
                    roomNumber = "AI-101",
                    resourceLink = "https://ml.example.edu",
                ),
            ),
            logs = emptyList(),
            holidays = listOf(
                HolidayEntity(dateKey = "2026-01-14", dateMillis = 1768348800000L, label = "Pongal Leave"),
            ),
        )

        val json = BackupJsonSerializer.toJson(payload)
        val decoded = BackupJsonSerializer.fromJson(json).getOrThrow()

        assertEquals(80, decoded.targetPercentage)
        assertEquals(70, decoded.condonationPercentage)
        assertEquals("ta", decoded.languageCode)
        assertEquals(AccentTheme.SUNSET_ORANGE.name, decoded.accentTheme)
        assertEquals(1, decoded.holidays.size)
        assertEquals("Pongal Leave", decoded.holidays.first().label)
        assertEquals("Prof. Meera", decoded.subjects.first().facultyName)
        assertEquals("AI-101", decoded.subjects.first().roomNumber)
        assertEquals("https://ml.example.edu", decoded.subjects.first().resourceLink)

        // Legacy v4/v3 JSON without accentTheme/languageCode/holidays/faculty fields
        val legacyJson = """
            {
              "version": 3,
              "targetPercentage": 75,
              "isDarkMode": false,
              "subjects": [
                { "name": "DBMS", "attendedClasses": 18, "totalClasses": 20 }
              ]
            }
        """.trimIndent()
        val legacyDecoded = BackupJsonSerializer.fromJson(legacyJson).getOrThrow()
        assertEquals(AccentTheme.ELECTRIC_BLUE.name, legacyDecoded.accentTheme)
        assertEquals("en", legacyDecoded.languageCode)
        assertTrue(legacyDecoded.holidays.isEmpty())
        assertEquals("DBMS", legacyDecoded.subjects.first().name)
    }

    @Test
    fun summaryAndBunkPassRenderers_produceValidPngHeaders() {
        val subj = SubjectEntity(id = 1L, name = "Operating Systems", attendedClasses = 28, totalClasses = 32)
        val snap = AttendanceMath.calculateSnapshot(28, 32, 75, 65)
        val state = AttendanceUiState(
            isLoading = false,
            activeSemester = SemesterEntity(id = 1L, name = "Semester 4"),
            overallSnapshot = snap,
            subjects = listOf(SubjectUiModel(subj, snap, canUndo = false)),
        )

        val summaryPng = SummaryCardRenderer.renderPngBytes(state)
        val bunkPassPng = SummaryCardRenderer.renderBunkPassPngBytes(state)

        // PNG magic bytes: 89 50 4E 47
        assertTrue(summaryPng.size > 1000)
        assertTrue(bunkPassPng.size > 1000)
        assertEquals(0x89.toByte(), bunkPassPng[0])
        assertEquals(0x50.toByte(), bunkPassPng[1])
        assertEquals(0x4E.toByte(), bunkPassPng[2])
        assertEquals(0x47.toByte(), bunkPassPng[3])
    }
}
