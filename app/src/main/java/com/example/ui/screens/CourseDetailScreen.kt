package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Room
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.ClassSession
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.NoteType
import com.example.data.SessionType
import com.example.data.StudyNote
import com.example.data.formatNumber
import com.example.data.formatTimeMinutes
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.categoryLabel
import com.example.ui.components.noteTypeIcon
import com.example.ui.components.noteTypeLabel
import com.example.ui.components.sessionTypeLabel
import com.example.ui.theme.parseHexColor

@Composable
fun CourseDetailScreen(
    course: Course,
    sessions: List<ClassSession>,
    notes: List<StudyNote>,
    onBack: () -> Unit,
    onEditCourse: () -> Unit,
    onDeleteCourse: () -> Unit,
    onProgressChange: (Long) -> Unit,
    onAddSession: () -> Unit,
    onEditSession: (ClassSession) -> Unit,
    onAddNote: (NoteType) -> Unit,
    onEditNote: (StudyNote) -> Unit,
    onTogglePin: (StudyNote) -> Unit,
    onToggleComplete: (StudyNote) -> Unit,
) {
    BackHandler { onBack() }

    val strings = LocalAppStrings.current
    val accent = parseHexColor(course.colorHex)
    val cat = CourseCategory.fromCode(course.category)
    var selectedNoteType by remember { mutableStateOf<NoteType?>(null) }
    var sliderProgress by remember(course.id, course.progressPercent) {
        mutableFloatStateOf(course.progressPercent.toFloat())
    }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val filteredNotes = remember(notes, selectedNoteType) {
        if (selectedNoteType == null) notes
        else notes.filter { it.noteType == selectedNoteType?.code }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Colored Course Header
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = accent,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = strings.back,
                                tint = Color.White,
                            )
                        }
                        Row {
                            IconButton(onClick = onEditCourse) {
                                Icon(Icons.Rounded.Edit, contentDescription = strings.editCourse, tint = Color.White)
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.deleteCourse, tint = Color.White)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.2f),
                    ) {
                        Text(
                            text = "${categoryLabel(cat, strings)} • ${formatNumber(course.credits, strings.isPersian)} ${strings.unitLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = course.displayTitle(strings.isPersian),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    val altTitle = if (strings.isPersian) course.titleEn else course.titleFa
                    if (altTitle.isNotBlank() && altTitle != course.displayTitle(strings.isPersian)) {
                        Text(
                            text = altTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text(
                                text = course.professor.ifBlank { strings.professorEmpty },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                            )
                        }
                        if (course.room.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Rounded.Room, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(course.room, style = MaterialTheme.typography.bodySmall, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Progress Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(strings.progressLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${formatNumber(sliderProgress.toInt(), strings.isPersian)}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        strings.updateProgressHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Slider(
                        value = sliderProgress,
                        onValueChange = { sliderProgress = it },
                        onValueChangeFinished = { onProgressChange(sliderProgress.toLong()) },
                        valueRange = 0f..100f,
                    )
                }
            }
        }

        // Class Sessions section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.courseDetailSessions, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onAddSession) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.courseAddSession)
                }
            }
        }

        if (sessions.isEmpty()) {
            item {
                OutlinedButton(
                    onClick = onAddSession,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.courseAddSession)
                }
            }
        } else {
            items(sessions, key = { it.id }) { session ->
                val dayName = strings.dayNamesFull[session.dayOfWeek.toInt().coerceIn(0, 6)]
                Surface(
                    onClick = { onEditSession(session) },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(dayName, style = MaterialTheme.typography.titleSmall, color = accent)
                            Text(
                                text = "${formatTimeMinutes(session.startMinutes, strings.isPersian)} - ${formatTimeMinutes(session.endMinutes, strings.isPersian)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (session.room.isNotBlank()) {
                                Text(
                                    session.room,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accent.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = sessionTypeLabel(SessionType.fromCode(session.sessionType), strings),
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        // Notes section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(strings.courseDetailNotes, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { onAddNote(selectedNoteType ?: NoteType.TIP) }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.courseAddNote)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedNoteType == null,
                    onClick = { selectedNoteType = null },
                    label = { Text("${strings.noteAll} (${formatNumber(notes.size, strings.isPersian)})") },
                )
                NoteType.entries.forEach { t ->
                    val cnt = notes.count { it.noteType == t.code }
                    FilterChip(
                        selected = selectedNoteType == t,
                        onClick = { selectedNoteType = if (selectedNoteType == t) null else t },
                        label = { Text("${noteTypeLabel(t, strings)} (${formatNumber(cnt, strings.isPersian)})") },
                    )
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.Add,
                    title = strings.emptyNotesTitle,
                    hint = strings.emptyNotesHint,
                    actionLabel = strings.courseAddNote,
                    onAction = { onAddNote(selectedNoteType ?: NoteType.TIP) },
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                val nType = NoteType.fromCode(note.noteType)
                Surface(
                    onClick = { onEditNote(note) },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(noteTypeIcon(nType), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Text(
                                    noteTypeLabel(nType, strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = accent,
                                )
                            }
                            Row {
                                if (nType == NoteType.TASK) {
                                    IconButton(onClick = { onToggleComplete(note) }) {
                                        Icon(
                                            if (note.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = if (note.completed) strings.markUndone else strings.markDone,
                                            tint = if (note.completed) Color(0xFF2D8A5E) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                IconButton(onClick = { onTogglePin(note) }) {
                                    Icon(
                                        Icons.Rounded.PushPin,
                                        contentDescription = if (note.pinned) strings.unpinNote else strings.pinNote,
                                        tint = if (note.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    )
                                }
                            }
                        }
                        Text(
                            text = note.displayTitle(strings.isPersian),
                            style = MaterialTheme.typography.titleSmall,
                            textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None,
                        )
                        Text(
                            text = note.displayBody(strings.isPersian),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.deleteCourse) },
            text = { Text(strings.deleteCourseConfirm) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCourse()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(strings.cancel) }
            },
        )
    }
}
