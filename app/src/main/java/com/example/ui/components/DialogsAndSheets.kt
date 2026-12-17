package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SubjectEntity
import com.example.domain.AttendanceMath
import com.example.ui.SubjectUiModel
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalBunkColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubjectEditorDialog(
    initialSubject: SubjectEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        code: String,
        attended: Int,
        total: Int,
        odMl: Int,
        periodWeight: Int,
        scheduledDaysMask: Int,
        facultyName: String,
        roomNumber: String,
        resourceLink: String,
    ) -> Unit,
) {
    var name by remember { mutableStateOf(initialSubject?.name ?: "") }
    var code by remember { mutableStateOf(initialSubject?.code ?: "") }
    var attendedText by remember { mutableStateOf(initialSubject?.attendedClasses?.toString() ?: "0") }
    var totalText by remember { mutableStateOf(initialSubject?.totalClasses?.toString() ?: "0") }
    var odMlText by remember { mutableStateOf(initialSubject?.odMlClasses?.toString() ?: "0") }
    var periodWeight by remember { mutableIntStateOf(initialSubject?.periodWeight ?: 1) }
    var daysMask by remember {
        mutableIntStateOf(initialSubject?.scheduledDaysMask ?: SubjectEntity.DEFAULT_WEEKDAYS_MASK)
    }
    var facultyName by remember { mutableStateOf(initialSubject?.facultyName ?: "") }
    var roomNumber by remember { mutableStateOf(initialSubject?.roomNumber ?: "") }
    var resourceLink by remember { mutableStateOf(initialSubject?.resourceLink ?: "") }

    val parsedAttended = attendedText.toIntOrNull()
    val parsedTotal = totalText.toIntOrNull()
    val parsedOdMl = odMlText.toIntOrNull()
    val validationError = when {
        name.isBlank() -> "Enter a subject name"
        parsedAttended == null || parsedAttended < 0 -> "Attended periods must be 0 or more"
        parsedTotal == null || parsedTotal < 0 -> "Total periods must be 0 or more"
        parsedOdMl == null || parsedOdMl < 0 -> "OD/ML periods must be 0 or more"
        parsedAttended > parsedTotal -> "Attended cannot exceed total periods"
        else -> null
    }

    val dayOptions = listOf(
        "Mon" to SubjectEntity.MON,
        "Tue" to SubjectEntity.TUE,
        "Wed" to SubjectEntity.WED,
        "Thu" to SubjectEntity.THU,
        "Fri" to SubjectEntity.FRI,
        "Sat" to SubjectEntity.SAT,
        "Sun" to SubjectEntity.SUN,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialSubject == null) "Add Subject" else "Edit Subject",
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Subject Name") },
                    placeholder = { Text("e.g., Operating Systems Lab") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_name_input"),
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it },
                    label = { Text("Course Code (Optional)") },
                    placeholder = { Text("e.g., CS304L") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_code_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = attendedText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) attendedText = input
                        },
                        label = { Text("Attended") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_attended_input"),
                    )
                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) totalText = input
                        },
                        label = { Text("Total") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_total_input"),
                    )
                    OutlinedTextField(
                        value = odMlText,
                        onValueChange = { input ->
                            if (input.all { it.isDigit() }) odMlText = input
                        },
                        label = { Text("OD/ML") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("subject_odml_input"),
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Period Weight (Theory = 1, Lab = 2 or 3)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 4).forEach { weight ->
                            FilterChip(
                                selected = periodWeight == weight,
                                onClick = { periodWeight = weight },
                                label = { Text(if (weight == 1) "1 (Theory)" else "${weight}h (Lab)") },
                                modifier = Modifier.testTag("period_weight_$weight"),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Timetable Days",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        dayOptions.forEach { (label, bit) ->
                            val selected = (daysMask and bit) != 0
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    daysMask = if (selected) daysMask and bit.inv() else daysMask or bit
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = facultyName,
                    onValueChange = { facultyName = it },
                    label = { Text("Faculty Name (Optional)") },
                    placeholder = { Text("e.g., Dr. A. Raghavan") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_faculty_input"),
                )
                OutlinedTextField(
                    value = roomNumber,
                    onValueChange = { roomNumber = it },
                    label = { Text("Room / Lab Number (Optional)") },
                    placeholder = { Text("e.g., LH-204 or CS Lab 3") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_room_input"),
                )
                OutlinedTextField(
                    value = resourceLink,
                    onValueChange = { resourceLink = it },
                    label = { Text("Classroom / Resource Link (Optional)") },
                    placeholder = { Text("https://classroom.google.com/...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_link_input"),
                )

                if (validationError != null && (name.isNotEmpty() || attendedText.isNotEmpty() || totalText.isNotEmpty())) {
                    Text(
                        text = validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (validationError == null && parsedAttended != null && parsedTotal != null && parsedOdMl != null) {
                        onSave(
                            name.trim(),
                            code.trim(),
                            parsedAttended,
                            parsedTotal,
                            parsedOdMl,
                            periodWeight,
                            daysMask,
                            facultyName.trim(),
                            roomNumber.trim(),
                            resourceLink.trim(),
                        )
                    }
                },
                enabled = validationError == null,
                modifier = Modifier.testTag("save_subject_button"),
            ) {
                Text(if (initialSubject == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ArchiveSemesterDialog(
    currentSemesterName: String,
    suggestedNextName: String,
    onDismiss: () -> Unit,
    onConfirmArchive: (String) -> Unit,
) {
    var nextName by remember { mutableStateOf(suggestedNextName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Archive $currentSemesterName?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "$currentSemesterName will be locked as read-only in your archive, and a fresh active semester will start.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = nextName,
                    onValueChange = { nextName = it },
                    label = { Text("New Semester Name") },
                    placeholder = { Text("e.g., Semester 4") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_semester_name_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmArchive(nextName.trim()) },
                enabled = nextName.isNotBlank(),
                modifier = Modifier.testTag("confirm_archive_semester_button"),
            ) {
                Text("Archive & Start")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatIfPredictorSheet(
    subjects: List<SubjectUiModel>,
    initialSubjectId: Long?,
    targetPercentage: Int,
    condonationPercentage: Int,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "What-If Attendance Predictor",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            WhatIfPredictorContent(
                subjects = subjects,
                initialSubjectId = initialSubjectId,
                targetPercentage = targetPercentage,
                condonationPercentage = condonationPercentage,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun WhatIfPredictorContent(
    subjects: List<SubjectUiModel>,
    initialSubjectId: Long?,
    targetPercentage: Int,
    condonationPercentage: Int,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    var selectedSubjectId by remember(initialSubjectId, subjects) {
        mutableStateOf(
            if (initialSubjectId != null && subjects.any { it.entity.id == initialSubjectId }) {
                initialSubjectId
            } else {
                null
            },
        )
    }
    var attendMode by remember { mutableStateOf(false) }
    var classCount by remember { mutableIntStateOf(3) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedSubject = subjects.firstOrNull { it.entity.id == selectedSubjectId }
    val baseAttended = selectedSubject?.snapshot?.attended ?: subjects.sumOf { it.snapshot.attended }
    val baseTotal = selectedSubject?.snapshot?.total ?: subjects.sumOf { it.snapshot.total }

    val currentSnapshot = AttendanceMath.calculateSnapshot(
        attended = baseAttended,
        total = baseTotal,
        targetPercent = targetPercentage,
        condonationPercent = condonationPercentage,
    )
    val projectedSnapshot = AttendanceMath.simulateWhatIf(
        attended = baseAttended,
        total = baseTotal,
        targetPercent = targetPercentage,
        classCount = classCount,
        attendClasses = attendMode,
        condonationPercent = condonationPercentage,
    )
    val delta = projectedSnapshot.percentage - currentSnapshot.percentage
    val (projAccent, _, _) = statusColorsFor(projectedSnapshot.status)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box {
            OutlinedButton(
                onClick = { dropdownExpanded = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("whatif_subject_picker"),
                shape = MaterialTheme.shapes.small,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selectedSubject?.entity?.name ?: "Overall (All Subjects)",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Choose subject to simulate",
                    )
                }
            }

            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Overall (All Subjects)") },
                    onClick = {
                        selectedSubjectId = null
                        dropdownExpanded = false
                    },
                )
                subjects.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item.entity.name) },
                        onClick = {
                            selectedSubjectId = item.entity.id
                            dropdownExpanded = false
                        },
                    )
                }
            }
        }

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = !attendMode,
                onClick = { attendMode = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                modifier = Modifier.testTag("whatif_miss_toggle"),
            ) {
                Text("Miss Next")
            }
            SegmentedButton(
                selected = attendMode,
                onClick = { attendMode = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                modifier = Modifier.testTag("whatif_attend_toggle"),
            ) {
                Text("Attend Next")
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (attendMode) "If I attend next" else "If I miss next",
                style = MaterialTheme.typography.titleSmall,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { classCount = (classCount - 1).coerceAtLeast(0) },
                    enabled = classCount > 0,
                    modifier = Modifier.testTag("whatif_decrease"),
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease simulated periods", modifier = Modifier.size(20.dp))
                }
                Text(
                    text = "$classCount ${if (classCount == 1) "period" else "periods"}",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                IconButton(
                    onClick = { classCount = (classCount + 1).coerceAtMost(50) },
                    enabled = classCount < 50,
                    modifier = Modifier.testTag("whatif_increase"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase simulated periods", modifier = Modifier.size(20.dp))
                }
            }
        }

        Slider(
            value = classCount.toFloat(),
            onValueChange = { classCount = it.toInt().coerceIn(0, 30) },
            valueRange = 0f..30f,
            steps = 29,
        )

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1, 2, 3, 5, 10).forEach { quickN ->
                FilterChip(
                    selected = classCount == quickN,
                    onClick = { classCount = quickN },
                    label = { Text("$quickN") },
                )
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            border = BorderStroke(1.dp, bunk.cardBorder),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Projected Attendance",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (projectedSnapshot.total > 0) formatPercent(projectedSnapshot.percentage) else "--%",
                                style = MaterialTheme.typography.displaySmall.copy(fontFamily = JetBrainsMono),
                                color = projAccent,
                            )
                            if (currentSnapshot.total > 0 && projectedSnapshot.total > 0) {
                                val sign = if (delta >= 0) "+" else ""
                                Text(
                                    text = "$sign${String.format(Locale.US, "%.1f%%", delta)}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                                    color = if (delta >= 0) bunk.safe else bunk.critical,
                                    modifier = Modifier.padding(bottom = 6.dp),
                                )
                            }
                        }
                    }
                    StatusBadge(status = projectedSnapshot.status)
                }

                Text(
                    text = "${projectedSnapshot.attended} / ${projectedSnapshot.total} periods (currently ${currentSnapshot.attended}/${currentSnapshot.total})",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                BunkAdviceBanner(
                    advice = projectedSnapshot.advice,
                    status = projectedSnapshot.status,
                )
            }
        }
    }
}

@Composable
fun ConfirmResetDialog(
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reset All Data?") },
        text = {
            Text(
                "This will permanently erase all semesters, archived data, subjects, OD/ML records, and logs, and reset your target to 75%. Consider exporting a JSON backup first.",
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmReset,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("confirm_reset_button"),
            ) {
                Text("Reset Everything")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun JsonImportPasteDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
) {
    var jsonText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste Backup JSON") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Paste previously exported BunkSmart JSON data below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    placeholder = { Text("{ \"subjects\": [ ... ] }") },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(jsonText) },
                enabled = jsonText.isNotBlank(),
            ) {
                Text("Import")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
