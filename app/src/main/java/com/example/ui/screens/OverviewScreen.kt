package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActionHistoryEntity
import com.example.data.SubjectEntity
import com.example.ui.AttendanceUiState
import com.example.ui.components.ActionHistoryTimelineCard
import com.example.ui.components.AttendanceTrendChartCard
import com.example.ui.components.BunkAdviceBanner
import com.example.ui.components.CircularAttendanceRing
import com.example.ui.components.OdMlPolicyCard
import com.example.ui.components.SemesterCutoffCard
import com.example.ui.components.SemesterSwitcherCard
import com.example.ui.components.SmartBunkPlannerCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.StreakAndBadgesCard
import com.example.ui.components.SubjectCard
import com.example.ui.components.TargetControlCard
import com.example.ui.stringsFor
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalBunkColors

@Composable
fun OverviewScreen(
    uiState: AttendanceUiState,
    onSwitchSemester: (Long) -> Unit,
    onArchiveSemesterClick: () -> Unit,
    onTargetChange: (Int) -> Unit,
    onCondonationChange: (Int) -> Unit,
    onOdMlPolicyChange: (Boolean) -> Unit,
    onSelectSemesterEndDate: (Long?) -> Unit,
    onSetWorkingDays: (Int?) -> Unit,
    onClearCutoff: () -> Unit,
    onMarkPresent: (SubjectEntity, Int) -> Unit,
    onMarkAbsent: (SubjectEntity, Int) -> Unit,
    onMarkOdMl: (SubjectEntity, Int) -> Unit,
    onUndo: (Long) -> Unit,
    onRevertAction: (ActionHistoryEntity) -> Unit,
    onAddSubjectClick: () -> Unit,
    onEditSubjectClick: (SubjectEntity) -> Unit,
    onDeleteSubjectClick: (SubjectEntity) -> Unit,
    onOpenWhatIf: (Long?) -> Unit,
    onPrintReport: () -> Unit,
    onDownloadPngCard: () -> Unit,
    onDownloadBunkPass: () -> Unit,
    onLoadSampleSubjects: () -> Unit,
    onShortcutTargetChange: (Pair<SubjectEntity, Int>?) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val strings = stringsFor(uiState.languageCode)
    val overall = uiState.overallSnapshot

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Semester Switcher & Archive Status
            item {
                SemesterSwitcherCard(
                    semesters = uiState.semesters,
                    activeSemester = uiState.activeSemester,
                    onSwitchSemester = onSwitchSemester,
                    onArchiveClick = onArchiveSemesterClick,
                )
            }

            // Hero Overall Attendance Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, bunk.cardBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f),
                                        MaterialTheme.colorScheme.surface,
                                    ),
                                ),
                            )
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = strings.overallAttendance,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${uiState.subjects.size} ${if (uiState.subjects.size == 1) "subject" else "subjects"} • ${uiState.totalOdMlClasses} OD/ML",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            StatusBadge(status = overall.status, strings = strings)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            CircularAttendanceRing(
                                percentage = overall.percentage,
                                targetPercentage = uiState.targetPercentage,
                                status = overall.status,
                                hasData = overall.total > 0,
                                targetLabel = strings.targetLabel,
                                size = 136.dp,
                                strokeWidth = 13.dp,
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                MetricTile(
                                    label = strings.attended,
                                    value = overall.attended.toString(),
                                )
                                MetricTile(
                                    label = strings.conducted,
                                    value = overall.total.toString(),
                                )
                            }
                        }

                        BunkAdviceBanner(
                            advice = overall.advice,
                            status = overall.status,
                            strings = strings,
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                FilledTonalButton(
                                    onClick = { onOpenWhatIf(null) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("open_whatif_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoGraph,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.whatIf,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }

                                OutlinedButton(
                                    onClick = onPrintReport,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("overview_print_report_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Print,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.printPdf,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onDownloadPngCard,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("overview_download_png_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Summary PNG",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }

                                FilledTonalButton(
                                    onClick = onDownloadBunkPass,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("overview_bunk_pass_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Verified,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Bunk Pass",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Attendance Streaks & Gamification Badges
            item {
                StreakAndBadgesCard(summary = uiState.streakSummary)
            }

            // Attendance Analytics Trend Graph (Weekly / Monthly)
            item {
                AttendanceTrendChartCard(
                    weeklyTrend = uiState.weeklyTrend,
                    monthlyTrend = uiState.monthlyTrend,
                    targetPercentage = uiState.targetPercentage,
                    condonationPercentage = uiState.condonationPercentage,
                    strings = strings,
                )
            }

            // Target & Condonation Threshold Card
            item {
                TargetControlCard(
                    targetPercentage = uiState.targetPercentage,
                    condonationPercentage = uiState.condonationPercentage,
                    onTargetChange = onTargetChange,
                    onCondonationChange = onCondonationChange,
                    strings = strings,
                )
            }

            // OD / Medical Leave Policy Toggle
            item {
                OdMlPolicyCard(
                    countOdMlAsPresent = uiState.countOdMlAsPresent,
                    totalOdMlClasses = uiState.totalOdMlClasses,
                    onPolicyChange = onOdMlPolicyChange,
                    strings = strings,
                )
            }

            // Smart Bunk Planner (Date-wise Leave Simulator)
            item {
                SmartBunkPlannerCard(
                    uiState = uiState,
                    strings = strings,
                )
            }

            // Semester Cutoff Alert Card
            item {
                SemesterCutoffCard(
                    semesterEndDateMillis = uiState.semesterEndDateMillis,
                    remainingWorkingDaysInput = uiState.remainingWorkingDaysInput,
                    computedWorkingDays = uiState.computedWorkingDays,
                    targetPercentage = uiState.targetPercentage,
                    cutoffResult = uiState.semesterCutoffResult,
                    isReadOnly = uiState.isArchivedReadOnly,
                    onSelectEndDate = onSelectSemesterEndDate,
                    onSetWorkingDays = onSetWorkingDays,
                    onClearCutoff = onClearCutoff,
                    strings = strings,
                )
            }

            // Subjects Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.subjectsHeader} (${uiState.subjects.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (!uiState.isArchivedReadOnly) {
                        OutlinedButton(
                            onClick = onAddSubjectClick,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("add_subject_inline_button"),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addSubject)
                        }
                    }
                }
            }

            if (uiState.subjects.isEmpty() && !uiState.isLoading) {
                item {
                    EmptySubjectsCard(
                        isReadOnly = uiState.isArchivedReadOnly,
                        onAddSubjectClick = onAddSubjectClick,
                        onLoadSampleSubjects = onLoadSampleSubjects,
                    )
                }
            } else {
                items(
                    items = uiState.subjects,
                    key = { it.entity.id },
                ) { subjectItem ->
                    SubjectCard(
                        item = subjectItem,
                        countOdMlAsPresent = uiState.countOdMlAsPresent,
                        isReadOnly = uiState.isArchivedReadOnly,
                        onMarkPresent = { delta -> onMarkPresent(subjectItem.entity, delta) },
                        onMarkAbsent = { delta -> onMarkAbsent(subjectItem.entity, delta) },
                        onMarkOdMl = { delta -> onMarkOdMl(subjectItem.entity, delta) },
                        onUndo = { onUndo(subjectItem.entity.id) },
                        onEdit = { onEditSubjectClick(subjectItem.entity) },
                        onDelete = { onDeleteSubjectClick(subjectItem.entity) },
                        onSimulate = { onOpenWhatIf(subjectItem.entity.id) },
                        globalTargetPercentage = uiState.targetPercentage,
                        condonationPercentage = uiState.condonationPercentage,
                        strings = strings,
                        onActiveShortcutChange = { active, step ->
                            onShortcutTargetChange(if (active) subjectItem.entity to step else null)
                        },
                    )
                }
            }

            // Recent Activity Timeline (last 10 actions with one-tap Revert)
            item {
                ActionHistoryTimelineCard(
                    actions = uiState.actionHistory,
                    isReadOnly = uiState.isArchivedReadOnly,
                    onRevertAction = onRevertAction,
                    strings = strings,
                )
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun EmptySubjectsCard(
    isReadOnly: Boolean,
    onAddSubjectClick: () -> Unit,
    onLoadSampleSubjects: () -> Unit,
) {
    val bunk = LocalBunkColors.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, bunk.cardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier
                        .padding(14.dp)
                        .size(32.dp),
                )
            }
            Text(
                text = "No Subjects in This Semester",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (isReadOnly) {
                    "This archived semester has no subjects recorded."
                } else {
                    "Add your semester courses to track attendance, calculate safe bunks, and simulate future leaves."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (!isReadOnly) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onAddSubjectClick,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Add Subject")
                    }
                    OutlinedButton(
                        onClick = onLoadSampleSubjects,
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text("Load Samples")
                    }
                }
            }
        }
    }
}
