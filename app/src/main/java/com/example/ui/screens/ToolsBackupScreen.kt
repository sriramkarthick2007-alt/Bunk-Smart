package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActionHistoryEntity
import com.example.ui.AttendanceUiState
import com.example.ui.components.AccentThemePickerCard
import com.example.ui.components.ActionHistoryTimelineCard
import com.example.ui.components.DailyReminderCard
import com.example.ui.components.HolidaysManagerCard
import com.example.ui.components.OdMlPolicyCard
import com.example.ui.components.SemesterSwitcherCard
import com.example.ui.components.SmartBunkPlannerCard
import com.example.ui.components.WhatIfPredictorContent
import com.example.ui.stringsFor
import com.example.ui.theme.AccentTheme
import com.example.ui.theme.LocalBunkColors

@Composable
fun ToolsBackupScreen(
    uiState: AttendanceUiState,
    onSwitchSemester: (Long) -> Unit,
    onArchiveSemesterClick: () -> Unit,
    onToggleDarkMode: () -> Unit,
    onSelectAccentTheme: (AccentTheme) -> Unit,
    onOdMlPolicyChange: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onAddHoliday: (Long, String) -> Unit,
    onDeleteHoliday: (Long) -> Unit,
    onRevertAction: (ActionHistoryEntity) -> Unit,
    onPrintReportClick: () -> Unit,
    onDownloadPngCardClick: () -> Unit,
    onDownloadBunkPassClick: () -> Unit,
    onExportCsvClick: () -> Unit,
    onImportCsvClick: () -> Unit,
    onExportJsonClick: () -> Unit,
    onCopyJsonClick: () -> Unit,
    onImportJsonClick: () -> Unit,
    onPasteJsonClick: () -> Unit,
    onResetAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val strings = stringsFor(uiState.languageCode)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Semester Archive & Switcher
            item {
                SemesterSwitcherCard(
                    semesters = uiState.semesters,
                    activeSemester = uiState.activeSemester,
                    onSwitchSemester = onSwitchSemester,
                    onArchiveClick = onArchiveSemesterClick,
                )
            }

            // Smart Bunk Planner (Date-wise Leave Simulator)
            item {
                SmartBunkPlannerCard(
                    uiState = uiState,
                    strings = strings,
                )
            }

            // Custom Holidays Manager
            item {
                HolidaysManagerCard(
                    holidays = uiState.holidays,
                    onAddHoliday = onAddHoliday,
                    onDeleteHoliday = onDeleteHoliday,
                    strings = strings,
                )
            }

            // Action History Timeline (last 10 actions with one-click Revert)
            item {
                ActionHistoryTimelineCard(
                    actions = uiState.actionHistory,
                    isReadOnly = uiState.isArchivedReadOnly,
                    onRevertAction = onRevertAction,
                    strings = strings,
                )
            }

            // What-If Predictor Section
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, bunk.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "What-If Attendance Predictor",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Simulate skipping or attending upcoming periods before making a call.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        WhatIfPredictorContent(
                            subjects = uiState.subjects,
                            initialSubjectId = null,
                            targetPercentage = uiState.targetPercentage,
                            condonationPercentage = uiState.condonationPercentage,
                        )
                    }
                }
            }

            // OD/ML Policy Toggle
            item {
                OdMlPolicyCard(
                    countOdMlAsPresent = uiState.countOdMlAsPresent,
                    totalOdMlClasses = uiState.totalOdMlClasses,
                    onPolicyChange = onOdMlPolicyChange,
                    strings = strings,
                )
            }

            // Daily Reminder Card
            item {
                DailyReminderCard(
                    reminderEnabled = uiState.reminderEnabled,
                    reminderHour = uiState.reminderHour,
                    reminderMinute = uiState.reminderMinute,
                    onToggleReminder = onToggleReminder,
                    onSendTestNotification = onSendTestNotification,
                    strings = strings,
                )
            }

            // Appearance Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, bunk.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = if (uiState.isDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = strings.darkMode,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (uiState.isDarkMode) "Midnight Slate theme active" else "Clean Paper theme active",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Switch(
                            checked = uiState.isDarkMode,
                            onCheckedChange = { onToggleDarkMode() },
                            modifier = Modifier.testTag("theme_switch"),
                        )
                    }
                }
            }

            // Accent Color Theme Picker
            item {
                AccentThemePickerCard(
                    selectedTheme = uiState.accentTheme,
                    isDarkMode = uiState.isDarkMode,
                    onSelectTheme = onSelectAccentTheme,
                )
            }

            // Reports, PNG Card & JSON Backup Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, bunk.cardBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = strings.reportsAndBackupTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Save a Bunk Pass or Summary PNG, print a PDF report, export CSV for Excel/Sheets, or back up all semesters as JSON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        FilledTonalButton(
                            onClick = onDownloadBunkPassClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("download_bunk_pass_button"),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Download Bunk Pass (PNG)")
                        }

                        FilledTonalButton(
                            onClick = onDownloadPngCardClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("download_summary_png_button"),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.downloadSummaryPng)
                        }

                        FilledTonalButton(
                            onClick = onPrintReportClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("print_export_report_button"),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.printPdf)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onExportCsvClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_csv_button"),
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export CSV", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onImportCsvClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("import_csv_button"),
                                shape = MaterialTheme.shapes.small,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Import CSV", maxLines = 1)
                            }
                        }

                        Button(
                            onClick = onExportJsonClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("export_json_button"),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.exportJson)
                        }

                        OutlinedButton(
                            onClick = onImportJsonClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("import_json_button"),
                            shape = MaterialTheme.shapes.small,
                        ) {
                            Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.importJson)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TextButton(
                                onClick = onCopyJsonClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy JSON")
                            }
                            TextButton(
                                onClick = onPasteJsonClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text("Paste JSON")
                            }
                        }

                        OutlinedButton(
                            onClick = onResetAllClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reset_all_button"),
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.resetAllData)
                        }
                    }
                }
            }
        }
    }
}
