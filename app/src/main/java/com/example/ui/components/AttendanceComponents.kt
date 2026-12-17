package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Room
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.AttendanceMath
import com.example.domain.AttendanceStatus
import com.example.domain.BunkAdvice
import com.example.domain.SemesterCutoffResult
import com.example.ui.AppStrings
import com.example.ui.EnglishStrings
import com.example.ui.SubjectUiModel
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalBunkColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

fun formatPercent(value: Double): String = String.format(Locale.US, "%.1f%%", value)

@Composable
fun statusColorsFor(status: AttendanceStatus): Triple<Color, Color, Color> {
    val bunk = LocalBunkColors.current
    return when (status) {
        AttendanceStatus.SAFE -> Triple(bunk.safe, bunk.safeContainer, bunk.onSafeContainer)
        AttendanceStatus.WARNING -> Triple(bunk.warning, bunk.warningContainer, bunk.onWarningContainer)
        AttendanceStatus.CRITICAL -> Triple(bunk.critical, bunk.criticalContainer, bunk.onCriticalContainer)
        AttendanceStatus.NO_DATA -> Triple(bunk.neutralBadge, bunk.neutralBadgeContainer, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun StatusBadge(
    status: AttendanceStatus,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val (accent, container, onContainer) = statusColorsFor(status)
    val label = strings.statusLabel(status)

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(accent),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = onContainer,
            )
        }
    }
}

@Composable
fun CircularAttendanceRing(
    percentage: Double,
    targetPercentage: Int,
    status: AttendanceStatus,
    hasData: Boolean,
    targetLabel: String = "Target",
    size: Dp = 148.dp,
    strokeWidth: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val (targetColor, _, _) = statusColorsFor(status)
    val animatedColor by animateColorAsState(targetValue = targetColor, label = "ringColor")
    val animatedSweep by animateFloatAsState(
        targetValue = if (hasData) (percentage.toFloat().coerceIn(0f, 100f) / 100f) * 360f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "ringSweep",
    )
    val trackColor = bunk.ringTrack
    val targetMarkerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (animatedSweep > 0f) {
                drawArc(
                    color = animatedColor,
                    startAngle = -90f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }

            val targetAngleRad = Math.toRadians((-90.0 + (targetPercentage / 100.0) * 360.0))
            val radius = (this.size.width - strokePx) / 2f
            val centerX = this.size.width / 2f
            val centerY = this.size.height / 2f
            val innerR = radius - strokePx * 0.65f
            val outerR = radius + strokePx * 0.65f
            drawLine(
                color = targetMarkerColor,
                start = Offset(
                    centerX + (innerR * cos(targetAngleRad)).toFloat(),
                    centerY + (innerR * sin(targetAngleRad)).toFloat(),
                ),
                end = Offset(
                    centerX + (outerR * cos(targetAngleRad)).toFloat(),
                    centerY + (outerR * sin(targetAngleRad)).toFloat(),
                ),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (hasData) formatPercent(percentage) else "--%",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMono),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$targetLabel $targetPercentage%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun BunkAdviceBanner(
    advice: BunkAdvice,
    status: AttendanceStatus,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val (accent, container, onContainer) = statusColorsFor(status)
    val icon = when (advice) {
        is BunkAdvice.SafeToBunk -> Icons.Default.AutoAwesome
        is BunkAdvice.NeedToAttend -> Icons.Default.TrendingUp
        is BunkAdvice.ImpossibleTarget -> Icons.Default.WarningAmber
        BunkAdvice.NoClassesYet -> Icons.Default.AutoAwesome
    }
    val text = strings.adviceMessage(advice)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = container.copy(alpha = 0.65f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = onContainer,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetControlCard(
    targetPercentage: Int,
    condonationPercentage: Int,
    onTargetChange: (Int) -> Unit,
    onCondonationChange: (Int) -> Unit,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val maxCondonation = (targetPercentage - 1).coerceAtLeast(40)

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.collegeRulesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Target % (50–95%) & Condonation Zone",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onTargetChange((targetPercentage - 1).coerceIn(50, 95)) },
                        enabled = targetPercentage > 50,
                        modifier = Modifier.testTag("target_decrease_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Remove,
                            contentDescription = "Decrease target percentage",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = "$targetPercentage%",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    IconButton(
                        onClick = { onTargetChange((targetPercentage + 1).coerceIn(50, 95)) },
                        enabled = targetPercentage < 95,
                        modifier = Modifier.testTag("target_increase_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Increase target percentage",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Slider(
                value = targetPercentage.toFloat(),
                onValueChange = { onTargetChange(it.toInt().coerceIn(50, 95)) },
                valueRange = 50f..95f,
                steps = 44,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("target_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                ),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(65, 75, 80, 85, 90).forEach { preset ->
                    FilterChip(
                        selected = targetPercentage == preset,
                        onClick = { onTargetChange(preset) },
                        label = {
                            Text(
                                text = "$preset%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            HorizontalDivider(color = bunk.cardBorder)

            // Condonation Threshold Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.condonationThreshold,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Below $condonationPercentage% = Detained Risk",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onCondonationChange((condonationPercentage - 1).coerceIn(40, maxCondonation)) },
                        enabled = condonationPercentage > 40,
                        modifier = Modifier.testTag("condonation_decrease_button"),
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease condonation threshold", modifier = Modifier.size(18.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = bunk.warningContainer,
                    ) {
                        Text(
                            text = "$condonationPercentage%",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = bunk.onWarningContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    IconButton(
                        onClick = { onCondonationChange((condonationPercentage + 1).coerceIn(40, maxCondonation)) },
                        enabled = condonationPercentage < maxCondonation,
                        modifier = Modifier.testTag("condonation_increase_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase condonation threshold", modifier = Modifier.size(18.dp))
                    }
                }
            }

            Slider(
                value = condonationPercentage.coerceIn(40, maxCondonation).toFloat(),
                onValueChange = { onCondonationChange(it.toInt().coerceIn(40, maxCondonation)) },
                valueRange = 40f..maxCondonation.toFloat().coerceAtLeast(41f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("condonation_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = bunk.warning,
                    activeTrackColor = bunk.warning,
                ),
            )

            // 3-zone visual legend
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ZoneLegendPill(color = bunk.safe, text = "${strings.statusSafe} ≥ $targetPercentage%")
                ZoneLegendPill(color = bunk.warning, text = "${strings.statusCondonation} $condonationPercentage–${targetPercentage - 1}%")
                ZoneLegendPill(color = bunk.critical, text = "${strings.statusCritical} < $condonationPercentage%")
            }
        }
    }
}

@Composable
private fun ZoneLegendPill(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OdMlPolicyCard(
    countOdMlAsPresent: Boolean,
    totalOdMlClasses: Int,
    onPolicyChange: (Boolean) -> Unit,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = strings.odMlPolicyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "$totalOdMlClasses OD/ML periods logged in semester",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = countOdMlAsPresent,
                    onClick = { onPolicyChange(true) },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("odml_count_present_toggle"),
                ) {
                    Text(
                        text = strings.countAsPresent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SegmentedButton(
                    selected = !countOdMlAsPresent,
                    onClick = { onPolicyChange(false) },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("odml_exclude_toggle"),
                ) {
                    Text(
                        text = strings.excludeFromTotal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SemesterCutoffCard(
    semesterEndDateMillis: Long?,
    remainingWorkingDaysInput: Int?,
    computedWorkingDays: Int,
    targetPercentage: Int,
    cutoffResult: SemesterCutoffResult?,
    isReadOnly: Boolean,
    onSelectEndDate: (Long?) -> Unit,
    onSetWorkingDays: (Int?) -> Unit,
    onClearCutoff: () -> Unit,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    var showDatePicker by remember { mutableStateOf(false) }
    var workingDaysText by remember(remainingWorkingDaysInput) {
        mutableStateOf(remainingWorkingDaysInput?.toString() ?: "")
    }
    val dateLabel = remember(semesterEndDateMillis) {
        semesterEndDateMillis?.let {
            SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(it))
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, bunk.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.semesterCutoffTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Check minimum periods needed before exams",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!isReadOnly && (semesterEndDateMillis != null || remainingWorkingDaysInput != null)) {
                    IconButton(
                        onClick = {
                            workingDaysText = ""
                            onClearCutoff()
                        },
                        modifier = Modifier.testTag("clear_cutoff_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear semester cutoff",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    enabled = !isReadOnly,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .testTag("pick_semester_end_date"),
                    shape = MaterialTheme.shapes.small,
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = dateLabel ?: "End Date",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedTextField(
                    value = workingDaysText,
                    enabled = !isReadOnly,
                    onValueChange = { input ->
                        if (input.all { it.isDigit() } && input.length <= 3) {
                            workingDaysText = input
                            val parsed = input.toIntOrNull()
                            if (parsed != null) {
                                onSetWorkingDays(parsed)
                            } else if (input.isEmpty() && semesterEndDateMillis == null) {
                                onClearCutoff()
                            }
                        }
                    },
                    label = { Text("Working Days") },
                    placeholder = { Text("e.g. 18") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("working_days_input"),
                )
            }

            if (cutoffResult != null) {
                val (accent, container, onContainer) = when {
                    !cutoffResult.isReachable -> Triple(bunk.critical, bunk.criticalContainer, bunk.onCriticalContainer)
                    cutoffResult.isAlreadyLockedSafe -> Triple(bunk.safe, bunk.safeContainer, bunk.onSafeContainer)
                    cutoffResult.maxAllowedAbsences <= 2 -> Triple(bunk.warning, bunk.warningContainer, bunk.onWarningContainer)
                    else -> Triple(bunk.safe, bunk.safeContainer, bunk.onSafeContainer)
                }

                val headline = when {
                    cutoffResult.remainingClasses == 0 -> "Semester cutoff date reached (0 remaining periods)."
                    !cutoffResult.isReachable ->
                        "Cutoff Alert: Even attending all ${cutoffResult.remainingClasses} remaining periods reaches only ${formatPercent(cutoffResult.maxAchievablePercent)} (below $targetPercentage%)."
                    cutoffResult.isAlreadyLockedSafe ->
                        "Target Locked: Even if you miss all ${cutoffResult.remainingClasses} remaining periods, you'll finish at ${formatPercent(cutoffResult.minPossiblePercent)}."
                    else ->
                        "Attend at least ${cutoffResult.minClassesNeeded} of ${cutoffResult.remainingClasses} remaining periods before exams to stay ≥ $targetPercentage% (${cutoffResult.maxAllowedAbsences} absences left)."
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("semester_cutoff_banner"),
                    shape = MaterialTheme.shapes.small,
                    color = container.copy(alpha = 0.72f),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = when {
                                !cutoffResult.isReachable -> Icons.Default.EventBusy
                                cutoffResult.isAlreadyLockedSafe -> Icons.Default.VerifiedUser
                                else -> Icons.Default.WarningAmber
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "$computedWorkingDays working days • ${cutoffResult.remainingClasses} scheduled periods left",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold,
                                color = onContainer,
                            )
                            Text(
                                text = headline,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = onContainer,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = semesterEndDateMillis ?: (System.currentTimeMillis() + 86_400_000L * 21),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelectEndDate(pickerState.selectedDateMillis)
                        showDatePicker = false
                    },
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun SubjectCard(
    item: SubjectUiModel,
    countOdMlAsPresent: Boolean,
    isReadOnly: Boolean,
    onMarkPresent: (Int) -> Unit,
    onMarkAbsent: (Int) -> Unit,
    onMarkOdMl: (Int) -> Unit,
    onUndo: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSimulate: () -> Unit,
    globalTargetPercentage: Int = 75,
    condonationPercentage: Int = 65,
    strings: AppStrings = EnglishStrings,
    onActiveShortcutChange: (Boolean, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    val uriHandler = LocalUriHandler.current
    val snapshot = item.snapshot
    val weight = item.entity.periodWeight.coerceAtLeast(1)
    var useSingleStep by remember(weight) { mutableStateOf(false) }
    val activeStep = if (useSingleStep) 1 else weight
    var isHovered by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
    var customGoalPercent by remember(item.entity.id, globalTargetPercentage) {
        mutableIntStateOf(globalTargetPercentage.coerceIn(65, 95))
    }

    val (accent, _, _) = statusColorsFor(snapshot.status)
    val animatedBarColor by animateColorAsState(targetValue = accent, label = "barColor")
    val animatedProgress by animateFloatAsState(
        targetValue = if (snapshot.total > 0) (snapshot.percentage / 100.0).toFloat().coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "barProgress",
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(item.entity.id, activeStep) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> {
                                isHovered = true
                                onActiveShortcutChange(true, activeStep)
                            }
                            PointerEventType.Exit -> {
                                isHovered = false
                                onActiveShortcutChange(isFocused, activeStep)
                            }
                        }
                    }
                }
            }
            .onFocusChanged { focusState ->
                isFocused = focusState.hasFocus
                onActiveShortcutChange(isHovered || isFocused, activeStep)
            }
            .onPreviewKeyEvent { keyEvent ->
                if (!isReadOnly && keyEvent.type == KeyEventType.KeyDown &&
                    !keyEvent.isCtrlPressed && !keyEvent.isMetaPressed && !keyEvent.isAltPressed
                ) {
                    when (keyEvent.key) {
                        Key.P -> {
                            onMarkPresent(activeStep)
                            true
                        }
                        Key.A -> {
                            onMarkAbsent(activeStep)
                            true
                        }
                        Key.O -> {
                            onMarkOdMl(activeStep)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable()
            .testTag("subject_card_${item.entity.id}"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (isHovered || isFocused) 1.5.dp else 1.dp,
            color = if (isHovered || isFocused) MaterialTheme.colorScheme.primary else bunk.cardBorder,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = item.entity.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (item.entity.code.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = item.entity.code,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        if (weight > 1) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${weight}h",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    val odLabel = if (item.entity.odMlClasses > 0) {
                        val modeHint = if (countOdMlAsPresent) "incl." else "excl."
                        " • ${item.entity.odMlClasses} OD/ML ($modeHint)"
                    } else {
                        ""
                    }
                    Text(
                        text = "${snapshot.attended}/${snapshot.total} effective$odLabel",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onSimulate,
                        modifier = Modifier.testTag("simulate_subject_${item.entity.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = "Simulate what-if for ${item.entity.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (!isReadOnly) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_subject_${item.entity.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit ${item.entity.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_subject_${item.entity.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete ${item.entity.name}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (snapshot.total > 0) formatPercent(snapshot.percentage) else "--%",
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMono),
                        fontWeight = FontWeight.Bold,
                        color = animatedBarColor,
                    )
                    StatusBadge(status = snapshot.status, strings = strings)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(bunk.ringTrack),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(animatedBarColor),
                    )
                }
            }

            BunkAdviceBanner(
                advice = snapshot.advice,
                status = snapshot.status,
                strings = strings,
            )

            if (!isReadOnly) {
                if (weight > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Period Step: +$activeStep ${if (activeStep == 1) "period" else "periods"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilterChip(
                            selected = useSingleStep,
                            onClick = { useSingleStep = !useSingleStep },
                            label = { Text(if (useSingleStep) "Using +1 (Tap for +$weight)" else "Adjust by +1") },
                            modifier = Modifier.testTag("single_step_toggle_${item.entity.id}"),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onMarkPresent(activeStep) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("present_button_${item.entity.id}"),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = bunk.safeContainer,
                                contentColor = bunk.onSafeContainer,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "+$activeStep ${strings.present}",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }

                        OutlinedButton(
                            onClick = { onMarkAbsent(activeStep) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("absent_button_${item.entity.id}"),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            border = BorderStroke(1.dp, bunk.critical.copy(alpha = 0.45f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = bunk.critical,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "+$activeStep ${strings.absent}",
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
                            onClick = { onMarkOdMl(activeStep) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("odml_button_${item.entity.id}"),
                            shape = MaterialTheme.shapes.small,
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "+$activeStep ${strings.odMl} (${item.entity.odMlClasses})",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }

                        TextButton(
                            onClick = onUndo,
                            enabled = item.canUndo,
                            modifier = Modifier
                                .weight(0.75f)
                                .height(48.dp)
                                .testTag("undo_button_${item.entity.id}"),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo last mark for ${item.entity.name}",
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = strings.undo,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            // Quick Bunk-to-Goal Slider (65% to 95%)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                val goalSnap = remember(snapshot.attended, snapshot.total, customGoalPercent, condonationPercentage) {
                    AttendanceMath.calculateSnapshot(
                        attended = snapshot.attended,
                        total = snapshot.total,
                        targetPercent = customGoalPercent,
                        condonationPercent = condonationPercentage,
                    )
                }
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Goal Preview: $customGoalPercent%",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMono),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (customGoalPercent != globalTargetPercentage.coerceIn(65, 95)) {
                            TextButton(
                                onClick = { customGoalPercent = globalTargetPercentage.coerceIn(65, 95) },
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text("Reset", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Slider(
                        value = customGoalPercent.toFloat(),
                        onValueChange = { customGoalPercent = it.toInt().coerceIn(65, 95) },
                        valueRange = 65f..95f,
                        steps = 29,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("goal_slider_${item.entity.id}"),
                    )
                    Text(
                        text = strings.adviceMessage(goalSnap.advice),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Expandable Subject Details (Faculty / Room / Links)
            val hasAnyDetails = item.entity.facultyName.isNotBlank() ||
                item.entity.roomNumber.isNotBlank() ||
                item.entity.resourceLink.isNotBlank()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = { detailsExpanded = !detailsExpanded },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("details_toggle_${item.entity.id}"),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text(
                        text = if (hasAnyDetails) "Details (Faculty / Room / Link)" else "Details",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = if (detailsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (detailsExpanded) "Hide subject details" else "Show subject details",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (detailsExpanded) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("subject_details_panel_${item.entity.id}"),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!hasAnyDetails) {
                            Text(
                                text = "No faculty, room, or classroom link saved yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!isReadOnly) {
                                TextButton(
                                    onClick = onEdit,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Add Details")
                                }
                            }
                        } else {
                            if (item.entity.facultyName.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Faculty: ${item.entity.facultyName}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            if (item.entity.roomNumber.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Room,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = "Room / Lab: ${item.entity.roomNumber}",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                            if (item.entity.resourceLink.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        val raw = item.entity.resourceLink.trim()
                                        val targetUri = if (raw.startsWith("http://") || raw.startsWith("https://")) {
                                            raw
                                        } else {
                                            "https://$raw"
                                        }
                                        runCatching { uriHandler.openUri(targetUri) }
                                    },
                                    modifier = Modifier.height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                        contentDescription = "Open resource link",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = item.entity.resourceLink,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            textDecoration = TextDecoration.Underline,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
