package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SubjectEntity
import com.example.domain.DayHeatStatus
import com.example.domain.HeatmapDay
import com.example.ui.AppStrings
import com.example.ui.EnglishStrings
import com.example.ui.SubjectUiModel
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalBunkColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyTimetableSetupCard(
    subjects: List<SubjectUiModel>,
    onToggleSubjectDay: (SubjectEntity, Int) -> Unit,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    var expanded by remember { mutableStateOf(false) }
    var selectedDayBit by remember { mutableIntStateOf(SubjectEntity.MON) }

    val selectedDayLabel = SubjectEntity.WEEKDAY_BITS.firstOrNull { it.first == selectedDayBit }?.second ?: "Mon"
    val scheduledForDay = subjects.filter { it.entity.isScheduledBit(selectedDayBit) }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditCalendar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = strings.weeklyTimetable,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "$selectedDayLabel: ${scheduledForDay.size} ${if (scheduledForDay.size == 1) "class" else "classes"} assigned",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("toggle_weekly_timetable_button"),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Collapse weekly timetable" else "Edit weekly timetable",
                    )
                }
            }

            if (expanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    SubjectEntity.WEEKDAY_BITS.forEach { (bit, label) ->
                        val count = subjects.count { it.entity.isScheduledBit(bit) }
                        FilterChip(
                            selected = selectedDayBit == bit,
                            onClick = { selectedDayBit = bit },
                            label = { Text("$label ($count)") },
                            modifier = Modifier.testTag("timetable_day_${label.lowercase()}"),
                        )
                    }
                }

                if (subjects.isEmpty()) {
                    Text(
                        text = "Add subjects on the Overview tab first to assign them to your weekly timetable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        subjects.forEach { item ->
                            val isAssigned = item.entity.isScheduledBit(selectedDayBit)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onToggleSubjectDay(item.entity, selectedDayBit) }
                                    .testTag("timetable_assign_${selectedDayLabel.lowercase()}_${item.entity.id}"),
                                shape = MaterialTheme.shapes.small,
                                color = if (isAssigned) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                },
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isAssigned) MaterialTheme.colorScheme.primary else bunk.cardBorder,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.entity.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (item.entity.code.isNotBlank()) {
                                            Text(
                                                text = item.entity.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    if (isAssigned) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Assigned to $selectedDayLabel",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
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
}

@Composable
fun AttendanceHeatmapCard(
    heatmapDays: List<HeatmapDay>,
    strings: AppStrings = EnglishStrings,
    modifier: Modifier = Modifier,
) {
    val bunk = LocalBunkColors.current
    var selectedDayIndex by remember(heatmapDays.size) {
        mutableIntStateOf((heatmapDays.size - 1).coerceAtLeast(0))
    }
    val selectedDay = heatmapDays.getOrNull(selectedDayIndex)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("attendance_heatmap_card"),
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
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp),
                    )
                }
                Column {
                    Text(
                        text = strings.heatmapTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = strings.heatmapSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 4 weeks x 7 days grid
            val weeks = heatmapDays.chunked(7)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                weeks.forEachIndexed { weekIdx, week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        week.forEachIndexed { dayOffset, day ->
                            val globalIdx = weekIdx * 7 + dayOffset
                            val isSelected = globalIdx == selectedDayIndex
                            val isToday = globalIdx == heatmapDays.lastIndex
                            val tileColor = when (day.status) {
                                DayHeatStatus.FULL -> bunk.safe
                                DayHeatStatus.PARTIAL -> bunk.warning
                                DayHeatStatus.ABSENT -> bunk.critical
                                DayHeatStatus.NO_CLASS -> bunk.ringTrack
                            }
                            val textColor = when (day.status) {
                                DayHeatStatus.NO_CLASS -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.surface
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(tileColor)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = RoundedCornerShape(8.dp),
                                            )
                                        } else if (isToday) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(8.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable { selectedDayIndex = globalIdx }
                                    .semantics {
                                        contentDescription = "${day.displayDate}: ${day.status.name}"
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = day.dayNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                                    fontWeight = FontWeight.Bold,
                                    color = textColor,
                                )
                            }
                        }
                    }
                }
            }

            if (selectedDay != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                ) {
                    val summary = buildString {
                        append("${selectedDay.weekdayShort}, ${selectedDay.displayDate}: ")
                        if (selectedDay.holidayLabel != null) {
                            append("Holiday (${selectedDay.holidayLabel})")
                        } else if (selectedDay.presentCount == 0 && selectedDay.absentCount == 0 &&
                            selectedDay.odMlCount == 0 && selectedDay.cancelledCount == 0
                        ) {
                            append(strings.noClassesHoliday)
                        } else {
                            val parts = buildList {
                                if (selectedDay.presentCount > 0) add("${selectedDay.presentCount} ${strings.present}")
                                if (selectedDay.absentCount > 0) add("${selectedDay.absentCount} ${strings.absent}")
                                if (selectedDay.odMlCount > 0) add("${selectedDay.odMlCount} ${strings.odMl}")
                                if (selectedDay.cancelledCount > 0) add("${selectedDay.cancelledCount} ${strings.cancelled}")
                            }
                            append(parts.joinToString(" • "))
                        }
                    }
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HeatmapLegendItem(color = bunk.safe, label = "Full")
                HeatmapLegendItem(color = bunk.warning, label = "Partial")
                HeatmapLegendItem(color = bunk.critical, label = "Absent")
                HeatmapLegendItem(color = bunk.ringTrack, label = "Holiday")
            }
        }
    }
}

@Composable
private fun HeatmapLegendItem(
    color: androidx.compose.ui.graphics.Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
