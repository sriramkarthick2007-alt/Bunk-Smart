package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.SettingsBackupRestore
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SubjectEntity
import com.example.domain.ReportPrintHelper
import com.example.domain.SummaryCardRenderer
import com.example.ui.AppStrings
import com.example.ui.AttendanceViewModel
import com.example.ui.components.ArchiveSemesterDialog
import com.example.ui.components.ConfirmResetDialog
import com.example.ui.components.JsonImportPasteDialog
import com.example.ui.components.KeyboardShortcutsDialog
import com.example.ui.components.SubjectEditorDialog
import com.example.ui.components.WhatIfPredictorSheet
import com.example.ui.screens.DailyLogScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.ToolsBackupScreen
import com.example.ui.stringsFor
import com.example.ui.theme.BunkSmartTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    OVERVIEW("Overview", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    DAILY_LOG("Daily Log", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TOOLS("Tools", Icons.Filled.SettingsBackupRestore, Icons.Outlined.SettingsBackupRestore),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BunkSmartApp()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BunkSmartApp(
    viewModel: AttendanceViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var currentTab by remember { mutableStateOf(AppTab.OVERVIEW) }
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showWhatIfSheet by remember { mutableStateOf(false) }
    var whatIfInitialSubjectId by remember { mutableStateOf<Long?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showPasteJsonDialog by remember { mutableStateOf(false) }
    var showArchiveDialog by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }
    var activeShortcutTarget by remember { mutableStateOf<Pair<SubjectEntity, Int>?>(null) }
    val strings = stringsFor(uiState.languageCode)
    val anyTextDialogOpen = showAddEditDialog || showArchiveDialog || showPasteJsonDialog

    fun AppTab.localizedLabel(s: AppStrings): String = when (this) {
        AppTab.OVERVIEW -> s.tabOverview
        AppTab.DAILY_LOG -> s.tabDailyLog
        AppTab.TOOLS -> s.tabTools
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Backup JSON exported")
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to export JSON")
                }
            }
        }
    }

    val exportPngLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val pngBytes = withContext(Dispatchers.Default) {
                        SummaryCardRenderer.renderPngBytes(uiState)
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(pngBytes)
                        } ?: error("Cannot open output stream")
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Summary card PNG saved")
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to save PNG summary card")
                }
            }
        }
    }

    val exportBunkPassLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val pngBytes = withContext(Dispatchers.Default) {
                        SummaryCardRenderer.renderBunkPassPngBytes(uiState)
                    }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(pngBytes)
                        } ?: error("Cannot open output stream")
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Bunk Pass PNG saved")
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to save Bunk Pass PNG")
                }
            }
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val csv = viewModel.exportCsv()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(csv.toByteArray(Charsets.UTF_8))
                        } ?: error("Cannot open output stream")
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Attendance CSV exported")
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to export CSV")
                }
            }
        }
    }

    val importCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Cannot read selected file")
                    }
                }.onSuccess { csvText ->
                    viewModel.importCsv(csvText)
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to read CSV file")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Cannot read selected file")
                    }
                }.onSuccess { json ->
                    viewModel.importBackupJson(json)
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to read JSON file")
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (currentTab != AppTab.OVERVIEW) {
        BackHandler {
            currentTab = AppTab.OVERVIEW
        }
    }

    val launchPngExport = {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        exportPngLauncher.launch("bunksmart_summary_$stamp.png")
    }

    val launchBunkPassExport = {
        val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        exportBunkPassLauncher.launch("bunksmart_pass_$stamp.png")
    }

    BunkSmartTheme(
        darkTheme = uiState.isDarkMode,
        accentTheme = uiState.accentTheme,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { keyEvent ->
                    if (anyTextDialogOpen || keyEvent.type != KeyEventType.KeyDown) {
                        false
                    } else if ((keyEvent.isCtrlPressed || keyEvent.isMetaPressed) && keyEvent.key == Key.Z) {
                        viewModel.undoMostRecentAction()
                        true
                    } else if (!uiState.isArchivedReadOnly &&
                        !keyEvent.isCtrlPressed && !keyEvent.isMetaPressed && !keyEvent.isAltPressed
                    ) {
                        val target = activeShortcutTarget
                        if (target != null) {
                            when (keyEvent.key) {
                                Key.P -> {
                                    viewModel.markPresent(target.first, target.second)
                                    true
                                }
                                Key.A -> {
                                    viewModel.markAbsent(target.first, target.second)
                                    true
                                }
                                Key.O -> {
                                    viewModel.markOdMl(target.first, target.second)
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    } else {
                        false
                    }
                },
        ) {
            val isWideScreen = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = tab.localizedLabel(strings)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel,
                                    )
                                },
                                label = { Text(tabLabel) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = "BunkSmart",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                            actions = {
                                OutlinedButton(
                                    onClick = { viewModel.toggleLanguage() },
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(vertical = 6.dp)
                                        .testTag("topbar_language_toggle"),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Text(
                                        text = if (uiState.languageCode == "ta") "தமிழ் / EN" else "EN / தமிழ்",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                IconButton(
                                    onClick = { showShortcutsDialog = true },
                                    modifier = Modifier.testTag("topbar_shortcuts_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                        contentDescription = strings.shortcutsTitle,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        whatIfInitialSubjectId = null
                                        showWhatIfSheet = true
                                    },
                                    modifier = Modifier.testTag("topbar_whatif_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoGraph,
                                        contentDescription = "Open What-If Predictor",
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.toggleDarkMode() },
                                    modifier = Modifier.testTag("topbar_theme_toggle"),
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = if (uiState.isDarkMode) "Switch to Light Mode" else "Switch to Dark Mode",
                                    )
                                }
                            },
                        )
                    },
                    floatingActionButton = {
                        if (currentTab == AppTab.OVERVIEW && !uiState.isArchivedReadOnly) {
                            FloatingActionButton(
                                onClick = {
                                    editingSubject = null
                                    showAddEditDialog = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_subject"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Subject",
                                )
                            }
                        }
                    },
                    bottomBar = {
                        if (!isWideScreen) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surface,
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val tabLabel = tab.localizedLabel(strings)
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tabLabel,
                                            )
                                        },
                                        label = { Text(tabLabel) },
                                        modifier = Modifier.testTag("nav_bar_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    when (currentTab) {
                        AppTab.OVERVIEW -> OverviewScreen(
                            uiState = uiState,
                            onSwitchSemester = { viewModel.switchSemester(it) },
                            onArchiveSemesterClick = { showArchiveDialog = true },
                            onTargetChange = { viewModel.updateTargetPercentage(it) },
                            onCondonationChange = { viewModel.updateCondonationPercentage(it) },
                            onOdMlPolicyChange = { viewModel.updateCountOdMlAsPresent(it) },
                            onSelectSemesterEndDate = { viewModel.updateSemesterEndDate(it) },
                            onSetWorkingDays = { viewModel.updateRemainingWorkingDays(it) },
                            onClearCutoff = { viewModel.clearSemesterCutoff() },
                            onMarkPresent = { subject, delta -> viewModel.markPresent(subject, delta) },
                            onMarkAbsent = { subject, delta -> viewModel.markAbsent(subject, delta) },
                            onMarkOdMl = { subject, delta -> viewModel.markOdMl(subject, delta) },
                            onUndo = { viewModel.undoSubject(it) },
                            onRevertAction = { viewModel.revertAction(it) },
                            onAddSubjectClick = {
                                editingSubject = null
                                showAddEditDialog = true
                            },
                            onEditSubjectClick = { subject ->
                                editingSubject = subject
                                showAddEditDialog = true
                            },
                            onDeleteSubjectClick = { viewModel.deleteSubject(it) },
                            onOpenWhatIf = { subjectId ->
                                whatIfInitialSubjectId = subjectId
                                showWhatIfSheet = true
                            },
                            onPrintReport = { ReportPrintHelper.printAttendanceReport(context, uiState) },
                            onDownloadPngCard = launchPngExport,
                            onDownloadBunkPass = launchBunkPassExport,
                            onLoadSampleSubjects = { viewModel.loadSampleSubjects() },
                            onShortcutTargetChange = { activeShortcutTarget = it },
                            modifier = Modifier.padding(innerPadding),
                        )

                        AppTab.DAILY_LOG -> DailyLogScreen(
                            uiState = uiState,
                            onMarkPresent = { subject, delta -> viewModel.markPresent(subject, delta) },
                            onMarkAbsent = { subject, delta -> viewModel.markAbsent(subject, delta) },
                            onMarkOdMl = { subject, delta -> viewModel.markOdMl(subject, delta) },
                            onMarkCancelled = { viewModel.markCancelled(it) },
                            onMarkAllTodayPresent = { viewModel.markAllTodayPresent() },
                            onToggleSubjectDay = { subject, dayBit ->
                                viewModel.toggleScheduledDay(subject, dayBit)
                            },
                            onDeleteLog = { viewModel.deleteLog(it) },
                            onShortcutTargetChange = { activeShortcutTarget = it },
                            modifier = Modifier.padding(innerPadding),
                        )

                        AppTab.TOOLS -> ToolsBackupScreen(
                            uiState = uiState,
                            onSwitchSemester = { viewModel.switchSemester(it) },
                            onArchiveSemesterClick = { showArchiveDialog = true },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            onSelectAccentTheme = { viewModel.updateAccentTheme(it) },
                            onOdMlPolicyChange = { viewModel.updateCountOdMlAsPresent(it) },
                            onToggleReminder = { enabled -> viewModel.updateReminder(enabled) },
                            onSendTestNotification = { viewModel.sendTestNotification() },
                            onAddHoliday = { dateMillis, label -> viewModel.addHoliday(dateMillis, label) },
                            onDeleteHoliday = { viewModel.deleteHoliday(it) },
                            onRevertAction = { viewModel.revertAction(it) },
                            onPrintReportClick = { ReportPrintHelper.printAttendanceReport(context, uiState) },
                            onDownloadPngCardClick = launchPngExport,
                            onDownloadBunkPassClick = launchBunkPassExport,
                            onExportCsvClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                exportCsvLauncher.launch("bunksmart_attendance_$stamp.csv")
                            },
                            onImportCsvClick = {
                                importCsvLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            },
                            onExportJsonClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                                exportJsonLauncher.launch("bunksmart_backup_$stamp.json")
                            },
                            onCopyJsonClick = {
                                scope.launch {
                                    val json = viewModel.exportBackupJson()
                                    clipboardManager.setText(AnnotatedString(json))
                                    snackbarHostState.showSnackbar("Backup JSON copied to clipboard")
                                }
                            },
                            onImportJsonClick = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onPasteJsonClick = { showPasteJsonDialog = true },
                            onResetAllClick = { showResetConfirm = true },
                            modifier = Modifier.padding(innerPadding),
                        )
                    }
                }
            }
        }

        if (showAddEditDialog) {
            SubjectEditorDialog(
                initialSubject = editingSubject,
                onDismiss = { showAddEditDialog = false },
                onSave = { name, code, attended, total, odMl, weight, mask, faculty, room, link ->
                    val current = editingSubject
                    if (current == null) {
                        viewModel.addSubject(
                            name = name,
                            code = code,
                            attended = attended,
                            total = total,
                            odMl = odMl,
                            periodWeight = weight,
                            scheduledDaysMask = mask,
                            facultyName = faculty,
                            roomNumber = room,
                            resourceLink = link,
                        )
                    } else {
                        viewModel.updateSubject(
                            current.copy(
                                name = name,
                                code = code,
                                attendedClasses = attended,
                                totalClasses = total,
                                odMlClasses = odMl,
                                periodWeight = weight,
                                scheduledDaysMask = mask,
                                facultyName = faculty,
                                roomNumber = room,
                                resourceLink = link,
                            ),
                        )
                    }
                    showAddEditDialog = false
                },
            )
        }

        if (showArchiveDialog) {
            val currentName = uiState.activeSemester?.name ?: "Current Semester"
            val nextNum = uiState.semesters.size + 3
            ArchiveSemesterDialog(
                currentSemesterName = currentName,
                suggestedNextName = "Semester $nextNum",
                onDismiss = { showArchiveDialog = false },
                onConfirmArchive = { nextName ->
                    viewModel.archiveAndStartNewSemester(nextName)
                    showArchiveDialog = false
                },
            )
        }

        if (showWhatIfSheet) {
            WhatIfPredictorSheet(
                subjects = uiState.subjects,
                initialSubjectId = whatIfInitialSubjectId,
                targetPercentage = uiState.targetPercentage,
                condonationPercentage = uiState.condonationPercentage,
                onDismiss = { showWhatIfSheet = false },
            )
        }

        if (showResetConfirm) {
            ConfirmResetDialog(
                onDismiss = { showResetConfirm = false },
                onConfirmReset = {
                    viewModel.resetAllData()
                    showResetConfirm = false
                },
            )
        }

        if (showPasteJsonDialog) {
            JsonImportPasteDialog(
                onDismiss = { showPasteJsonDialog = false },
                onImport = { json ->
                    viewModel.importBackupJson(json)
                    showPasteJsonDialog = false
                },
            )
        }

        if (showShortcutsDialog) {
            KeyboardShortcutsDialog(
                strings = strings,
                onDismiss = { showShortcutsDialog = false },
            )
        }
    }
}
