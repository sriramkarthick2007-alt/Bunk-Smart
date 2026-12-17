package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SemesterEntity
import com.example.domain.AttendanceInsights
import com.example.notifications.DailyReminderScheduler
import com.example.ui.AppStrings
import com.example.ui.AttendanceUiState
import com.example.ui.EnglishStrings
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalBunkColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SemesterSwitcherCard(
    semesters: List<SemesterEntity>,
    activeSemester: SemesterEntity?,
    onSwitchSemester: (Long) -> Unit,
    onArchiveClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    var menuExpanded by remember { mutableStateOf(false) }
    val activeNonArchived = semesters.firstOrNull { !it.isArchived }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, bunk.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("semester_switcher_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = if (activeSemester?.isArchived == true) Icons.Default.Lock else Icons.Default.School,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = buildString {
                                append(activeSemester?.name ?: "Semester 3")
                                if (activeSemester?.isArchived == true) append(" (Archived)")
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Switch semester")
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        semesters.forEach { sem ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (sem.isArchived) "${sem.name} (Archived)" else "${sem.name} (Active)",
                                        fontWeight = if (sem.id == activeSemester?.id) FontWeight.Bold else FontWeight.Normal,
                                    )
                                },
                                onClick = {
                                    onSwitchSemester(sem.id)
                                    menuExpanded = false
                                },
                            )
                        }
                    }
                }

                if (activeSemester?.isArchived == true && activeNonArchived != null) {
                    FilledTonalButton(
                        onClick = { onSwitchSemester(activeNonArchived.id) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("switch_to_active_semester"),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text("Active")
                    }
                } else {
                    FilledTonalButton(
                        onClick = onArchiveClick,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("archive_semester_button"),
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Archive")
                    }
                }
            }

            if (activeSemester?.isArchived == true) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("archived_readonly_banner"),
                    shape = MaterialTheme.shapes.small,
                    color = bunk.warningContainer.copy(alpha = 0.7f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = bunk.warning,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Viewing archived semester (read-only). Switch to your active semester to log new classes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = bunk.onWarningContainer,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartBunkPlannerCard(
    uiState: AttendanceUiState,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val dayMillis = 86_400_000L
    var fromDateMillis by remember { mutableLongStateOf(System.currentTimeMillis() + dayMillis) }
    var toDateMillis by remember { mutableLongStateOf(System.currentTimeMillis() + dayMillis * 3) }
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }

    val fmt = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val rawSubjects = remember(uiState.subjects) { uiState.subjects.map { it.entity } }
    val plan = remember(
        rawSubjects,
        fromDateMillis,
        toDateMillis,
        uiState.targetPercentage,
        uiState.condonationPercentage,
        uiState.countOdMlAsPresent,
        uiState.holidayDateKeys,
    ) {
        AttendanceInsights.simulateDateRangeLeave(
            subjects = rawSubjects,
            fromDateMillis = fromDateMillis,
            toDateMillis = toDateMillis,
            targetPercent = uiState.targetPercentage,
            condonationPercent = uiState.condonationPercentage,
            countOdMlAsPresent = uiState.countOdMlAsPresent,
            holidayDateKeys = uiState.holidayDateKeys,
        )
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("smart_bunk_planner_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, bunk.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        imageVector = Icons.Default.EventNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = strings.smartBunkPlannerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Date-wise leave simulator using your Mon–Fri timetable",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { pickingFrom = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("planner_from_date"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "From: ${fmt.format(Date(minOf(fromDateMillis, toDateMillis)))}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = { pickingTo = true },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("planner_to_date"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "To: ${fmt.format(Date(maxOf(fromDateMillis, toDateMillis)))}",
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val holidayNote = if (plan.skippedHolidaysCount > 0) {
                        " • ${plan.skippedHolidaysCount} holiday(s) skipped"
                    } else {
                        ""
                    }
                    Text(
                        text = "${plan.weekdayCount} weekdays • ${plan.totalMissedPeriods} scheduled periods missed$holidayNote",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PlannerCountPill(
                            label = "${plan.staySafeCount} ${strings.statusSafe}",
                            container = bunk.safeContainer,
                            content = bunk.onSafeContainer,
                        )
                        PlannerCountPill(
                            label = "${plan.condonationCount} ${strings.statusCondonation}",
                            container = bunk.warningContainer,
                            content = bunk.onWarningContainer,
                        )
                        PlannerCountPill(
                            label = "${plan.criticalCount} ${strings.statusCritical}",
                            container = bunk.criticalContainer,
                            content = bunk.onCriticalContainer,
                        )
                    }
                }
            }

            if (plan.projections.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    plan.projections.forEach { proj ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = proj.subject.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val curPct = if (proj.currentSnapshot.total > 0) formatPercent(proj.currentSnapshot.percentage) else "--%"
                                val nxtPct = if (proj.projectedSnapshot.total > 0) formatPercent(proj.projectedSnapshot.percentage) else "--%"
                                Text(
                                    text = "-${proj.missedPeriods} periods (${proj.scheduledOccurrences}d) • $curPct → $nxtPct",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusBadge(status = proj.projectedSnapshot.status, strings = strings)
                        }
                        HorizontalDivider(color = bunk.cardBorder.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }

    if (pickingFrom) {
        val state = rememberDatePickerState(initialSelectedDateMillis = fromDateMillis)
        DatePickerDialog(
            onDismissRequest = { pickingFrom = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { picked ->
                            fromDateMillis = picked
                            if (toDateMillis < picked) toDateMillis = picked
                        }
                        pickingFrom = false
                    },
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { pickingFrom = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = state)
        }
    }

    if (pickingTo) {
        val state = rememberDatePickerState(initialSelectedDateMillis = toDateMillis)
        DatePickerDialog(
            onDismissRequest = { pickingTo = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { picked ->
                            toDateMillis = picked
                            if (fromDateMillis > picked) fromDateMillis = picked
                        }
                        pickingTo = false
                    },
                ) { Text("Select") }
            },
            dismissButton = {
                TextButton(onClick = { pickingTo = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun PlannerCountPill(
    label: String,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = container,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
fun DailyReminderCard(
    reminderEnabled: Boolean,
    reminderHour: Int,
    reminderMinute: Int,
    onToggleReminder: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val context = LocalContext.current
    var permissionDeniedFallback by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            permissionDeniedFallback = false
            onToggleReminder(true)
        } else {
            permissionDeniedFallback = true
            onToggleReminder(false)
        }
    }

    val timeStr = remember(reminderHour, reminderMinute) {
        val amPm = if (reminderHour >= 12) "PM" else "AM"
        val displayH = when {
            reminderHour == 0 -> 12
            reminderHour > 12 -> reminderHour - 12
            else -> reminderHour
        }
        String.format(Locale.US, "%d:%02d %s", displayH, reminderMinute, amPm)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = if (reminderEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "${strings.dailyReminderTitle} ($timeStr)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "\"Have you logged today's attendance?\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Switch(
                    checked = reminderEnabled,
                    onCheckedChange = { wantEnable ->
                        if (!wantEnable) {
                            permissionDeniedFallback = false
                            onToggleReminder(false)
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !DailyReminderScheduler.hasNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            permissionDeniedFallback = false
                            onToggleReminder(true)
                        }
                    },
                    modifier = Modifier.testTag("daily_reminder_switch"),
                )
            }

            if (permissionDeniedFallback) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = bunk.warningContainer.copy(alpha = 0.7f),
                ) {
                    Text(
                        text = "Notification permission was denied. Enable notifications in Android Settings to receive daily 6:00 PM reminders — your attendance data still saves normally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = bunk.onWarningContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else if (reminderEnabled) {
                OutlinedButton(
                    onClick = onSendTestNotification,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("send_test_notification_button"),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text("Send Test Reminder Now")
                }
            }
        }
    }
}
