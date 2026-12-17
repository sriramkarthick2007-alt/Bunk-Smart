package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AttendanceLogEntity
import com.example.data.LogStatus
import com.example.data.SubjectEntity
import com.example.ui.AppStrings
import com.example.ui.AttendanceUiState
import com.example.ui.EnglishStrings
import com.example.ui.SubjectUiModel
import com.example.ui.components.AttendanceHeatmapCard
import com.example.ui.components.WeeklyTimetableSetupCard
import com.example.ui.components.formatPercent
import com.example.ui.stringsFor
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalBunkColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DailyLogScreen(
    uiState: AttendanceUiState,
    onMarkPresent: (SubjectEntity, Int) -> Unit,
    onMarkAbsent: (SubjectEntity, Int) -> Unit,
    onMarkOdMl: (SubjectEntity, Int) -> Unit,
    onMarkCancelled: (SubjectEntity) -> Unit,
    onMarkAllTodayPresent: () -> Unit,
    onToggleSubjectDay: (SubjectEntity, Int) -> Unit,
    onDeleteLog: (Long) -> Unit,
    onShortcutTargetChange: (Pair<SubjectEntity, Int>?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val strings = stringsFor(uiState.languageCode)
    var showAllSubjects by remember { mutableStateOf(false) }
    var showHolidayClassesAnyway by remember { mutableStateOf(false) }
    val todayLabel = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }
    val todayHoliday = uiState.todayHoliday
    val isHolidaySkippedToday = todayHoliday != null && !showAllSubjects && !showHolidayClassesAnyway
    val timetableItems = when {
        showAllSubjects -> uiState.subjects
        isHolidaySkippedToday -> emptyList()
        else -> uiState.todaySubjects
    }
    val isReadOnly = uiState.isArchivedReadOnly

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, bunk.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier
                                        .padding(8.dp)
                                        .size(20.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = strings.todaysClasses,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "$todayLabel • ${uiState.activeSemester?.name ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !showAllSubjects,
                                onClick = { showAllSubjects = false },
                                label = { Text("${strings.todaysClasses} (${if (todayHoliday != null && !showHolidayClassesAnyway) 0 else uiState.todaySubjects.size})") },
                            )
                            FilterChip(
                                selected = showAllSubjects,
                                onClick = { showAllSubjects = true },
                                label = { Text("All (${uiState.subjects.size})") },
                            )
                        }

                        if (!isReadOnly && !isHolidaySkippedToday && uiState.todaySubjects.isNotEmpty()) {
                            Button(
                                onClick = onMarkAllTodayPresent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("mark_all_present_button"),
                                shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = bunk.safeContainer,
                                    contentColor = bunk.onSafeContainer,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DoneAll,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${strings.markAllPresent} (${uiState.todaySubjects.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }

                        Text(
                            text = if (isReadOnly) {
                                "Archived semester is read-only."
                            } else {
                                "Actions increment by each subject's period weight. Cancelled classes don't affect totals."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (todayHoliday != null && !showAllSubjects) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("today_holiday_banner"),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BeachAccess,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier
                                            .padding(8.dp)
                                            .size(20.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = "${strings.holidayTodayTitle}: ${todayHoliday.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = strings.holidayTodaySubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = { showHolidayClassesAnyway = !showHolidayClassesAnyway },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("toggle_holiday_classes_button"),
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text(
                                    text = if (showHolidayClassesAnyway) strings.hideHolidayClasses else strings.showClassesAnyway,
                                )
                            }
                        }
                    }
                }
            }

            if (timetableItems.isEmpty() && !isHolidaySkippedToday) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, bunk.cardBorder),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (uiState.subjects.isEmpty()) {
                                    "No subjects in this semester"
                                } else {
                                    "No classes scheduled for today"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Assign subjects in Weekly Timetable below or switch to 'All' above.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (timetableItems.isNotEmpty()) {
                items(
                    items = timetableItems,
                    key = { "tt_${it.entity.id}" },
                ) { item ->
                    TimetableClassCard(
                        item = item,
                        isReadOnly = isReadOnly,
                        strings = strings,
                        onMarkPresent = { onMarkPresent(item.entity, item.entity.periodWeight) },
                        onMarkAbsent = { onMarkAbsent(item.entity, item.entity.periodWeight) },
                        onMarkOdMl = { onMarkOdMl(item.entity, item.entity.periodWeight) },
                        onMarkCancelled = { onMarkCancelled(item.entity) },
                        onActiveShortcutChange = { active ->
                            onShortcutTargetChange(
                                if (active) item.entity to item.entity.periodWeight else null,
                            )
                        },
                    )
                }
            }

            if (!isReadOnly) {
                item {
                    WeeklyTimetableSetupCard(
                        subjects = uiState.subjects,
                        onToggleSubjectDay = onToggleSubjectDay,
                        strings = strings,
                    )
                }
            }

            item {
                AttendanceHeatmapCard(
                    heatmapDays = uiState.heatmapDays,
                    strings = strings,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "${strings.recentLogTitle} (${uiState.recentLogs.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (uiState.recentLogs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, bunk.cardBorder),
                    ) {
                        Text(
                            text = "No activity logged yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(
                    items = uiState.recentLogs,
                    key = { "log_${it.id}" },
                ) { log ->
                    LogHistoryRow(
                        log = log,
                        isReadOnly = isReadOnly,
                        onDelete = { onDeleteLog(log.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimetableClassCard(
    item: SubjectUiModel,
    isReadOnly: Boolean,
    strings: AppStrings = EnglishStrings,
    onMarkPresent: () -> Unit,
    onMarkAbsent: () -> Unit,
    onMarkOdMl: () -> Unit,
    onMarkCancelled: () -> Unit,
    onActiveShortcutChange: (Boolean) -> Unit = {},
) {
    val bunk = LocalBunkColors.current
    val weight = item.entity.periodWeight.coerceAtLeast(1)
    val stepSuffix = if (weight > 1) " (+$weight)" else ""
    var isHovered by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(item.entity.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> {
                                isHovered = true
                                onActiveShortcutChange(true)
                            }
                            PointerEventType.Exit -> {
                                isHovered = false
                                onActiveShortcutChange(isFocused)
                            }
                        }
                    }
                }
            }
            .onFocusChanged { focusState ->
                isFocused = focusState.hasFocus
                onActiveShortcutChange(isHovered || isFocused)
            }
            .onPreviewKeyEvent { keyEvent ->
                if (!isReadOnly && keyEvent.type == KeyEventType.KeyDown &&
                    !keyEvent.isCtrlPressed && !keyEvent.isMetaPressed && !keyEvent.isAltPressed
                ) {
                    when (keyEvent.key) {
                        Key.P -> {
                            onMarkPresent()
                            true
                        }
                        Key.A -> {
                            onMarkAbsent()
                            true
                        }
                        Key.O -> {
                            onMarkOdMl()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isHovered || isFocused) 1.5.dp else 1.dp,
            color = if (isHovered || isFocused) MaterialTheme.colorScheme.primary else bunk.cardBorder,
        ),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${item.snapshot.attended}/${item.snapshot.total} • ${
                            if (item.snapshot.total > 0) formatPercent(item.snapshot.percentage) else "--%"
                        } • ${weight}h",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!isReadOnly) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onMarkPresent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("daily_present_${item.entity.id}"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = bunk.safeContainer,
                                contentColor = bunk.onSafeContainer,
                            ),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${strings.present}$stepSuffix", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onMarkAbsent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("daily_absent_${item.entity.id}"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, bunk.critical.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = bunk.critical),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${strings.absent}$stepSuffix", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onMarkOdMl,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("daily_odml_${item.entity.id}"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Icon(Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${strings.odMl}$stepSuffix", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = onMarkCancelled,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("daily_cancelled_${item.entity.id}"),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = MaterialTheme.shapes.small,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.cancelled, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogHistoryRow(
    log: AttendanceLogEntity,
    isReadOnly: Boolean,
    onDelete: () -> Unit,
) {
    val bunk = LocalBunkColors.current
    val formattedTime = remember(log.timestamp) {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(log.timestamp))
    }
    val deltaTag = if (log.delta > 1 && log.status != LogStatus.CANCELLED.name) " +${log.delta}" else ""
    val (badgeBg, badgeFg, label) = when (log.status) {
        LogStatus.PRESENT.name -> Triple(bunk.safeContainer, bunk.onSafeContainer, "Present$deltaTag")
        LogStatus.ABSENT.name -> Triple(bunk.criticalContainer, bunk.onCriticalContainer, "Absent$deltaTag")
        LogStatus.OD_ML.name -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            "OD/ML$deltaTag",
        )
        else -> Triple(bunk.neutralBadgeContainer, bunk.neutralBadge, "Cancelled")
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, bunk.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = if (isReadOnly) 14.dp else 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.subjectName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                if (!isReadOnly) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove log entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
