package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClassSession
import com.example.data.SessionType
import com.example.data.currentPersianDayIndex
import com.example.data.formatNumber
import com.example.data.formatTimeMinutes
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.sessionTypeLabel
import com.example.ui.theme.parseHexColor

@Composable
fun ScheduleScreen(
    sessions: List<ClassSession>,
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onAddSession: (Int) -> Unit,
    onEditSession: (ClassSession) -> Unit,
    onOpenCourse: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    var showFullWeek by remember { mutableStateOf(false) }
    val todayIdx = currentPersianDayIndex()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // View Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilterChip(
                    selected = !showFullWeek,
                    onClick = { showFullWeek = false },
                    label = { Text(strings.viewDay) },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = showFullWeek,
                    onClick = { showFullWeek = true },
                    label = { Text("${strings.viewWeek} (${formatNumber(sessions.size, strings.isPersian)})") },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Day Selector Pills (visible in Daily view)
        if (!showFullWeek) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    strings.dayNamesShort.forEachIndexed { idx, shortName ->
                        val isSelected = selectedDay == idx
                        val isToday = idx == todayIdx
                        val count = sessions.count { it.dayOfWeek.toInt() == idx }
                        Surface(
                            onClick = { onSelectDay(idx) },
                            shape = RoundedCornerShape(18.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    isToday -> MaterialTheme.colorScheme.secondary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.width(62.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = formatNumber(count, strings.isPersian),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showFullWeek) {
            val grouped = (0..6).mapNotNull { day ->
                val daySessions = sessions.filter { it.dayOfWeek.toInt() == day }.sortedBy { it.startMinutes }
                if (daySessions.isEmpty()) null else day to daySessions
            }
            if (grouped.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = strings.emptyScheduleTitle,
                        hint = strings.emptyScheduleHint,
                        actionLabel = strings.addSession,
                        onAction = { onAddSession(selectedDay) },
                    )
                }
            } else {
                grouped.forEach { (day, daySessions) ->
                    item(key = "header_$day") {
                        Text(
                            text = strings.dayNamesFull[day],
                            style = MaterialTheme.typography.titleMedium,
                            color = if (day == todayIdx) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 6.dp, start = 4.dp),
                        )
                    }
                    items(daySessions, key = { it.id }) { session ->
                        SessionCard(
                            session = session,
                            onClick = { onOpenCourse(session.courseId) },
                            onEdit = { onEditSession(session) },
                        )
                    }
                }
            }
        } else {
            val daySessions = sessions.filter { it.dayOfWeek.toInt() == selectedDay }.sortedBy { it.startMinutes }
            item {
                Text(
                    text = strings.dayNamesFull[selectedDay],
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
            if (daySessions.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.CalendarMonth,
                        title = strings.emptyScheduleTitle,
                        hint = strings.emptyScheduleHint,
                        actionLabel = strings.addSession,
                        onAction = { onAddSession(selectedDay) },
                    )
                }
            } else {
                items(daySessions, key = { it.id }) { session ->
                    SessionCard(
                        session = session,
                        onClick = { onOpenCourse(session.courseId) },
                        onEdit = { onEditSession(session) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: ClassSession,
    onClick: () -> Unit,
    onEdit: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val accent = parseHexColor(session.colorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(104.dp)
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "${formatTimeMinutes(session.startMinutes, strings.isPersian)} - ${formatTimeMinutes(session.endMinutes, strings.isPersian)}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = sessionTypeLabel(SessionType.fromCode(session.sessionType), strings),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = session.displayCourseTitle(strings.isPersian),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (session.professor.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                session.professor,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (session.room.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Rounded.Room, contentDescription = null, modifier = Modifier.size(14.dp), tint = accent)
                            Text(
                                session.room,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = strings.editSession, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
