package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Course
import com.example.data.NoteType
import com.example.data.StudyNote
import com.example.data.formatNumber
import com.example.i18n.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RichStudyText
import com.example.ui.components.noteTypeIcon
import com.example.ui.components.noteTypeLabel
import com.example.ui.theme.parseHexColor

@Composable
fun NotesScreen(
    courses: List<Course>,
    notes: List<StudyNote>,
    onAddNote: () -> Unit,
    onEditNote: (StudyNote) -> Unit,
    onTogglePin: (StudyNote) -> Unit,
    onToggleComplete: (StudyNote) -> Unit,
    onOpenCheatSheet: () -> Unit,
    onOpenUpdates: () -> Unit,
) {
    val strings = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf<NoteType?>(null) }
    var pinnedOnly by remember { mutableStateOf(false) }
    var selectedCourseId by remember { mutableStateOf<String?>(null) }

    val filteredNotes by remember(notes, query, selectedType, pinnedOnly, selectedCourseId) {
        derivedStateOf {
            notes.filter { n ->
                val matchesCourse = selectedCourseId == null || n.courseId == selectedCourseId
                val matchesPinned = !pinnedOnly || n.pinned
                val matchesType = selectedType == null || n.noteType == selectedType?.code
                val q = query.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    n.titleFa.lowercase().contains(q) ||
                    n.titleEn.lowercase().contains(q) ||
                    n.bodyFa.lowercase().contains(q) ||
                    n.bodyEn.lowercase().contains(q) ||
                    n.courseTitleFa.lowercase().contains(q)
                matchesCourse && matchesPinned && matchesType && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Cheat sheet + Formula Updates quick row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    onClick = onOpenCheatSheet,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                    modifier = Modifier.weight(1f).testTag("notes_cheat_sheet_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            strings.actionCheatSheet,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = onOpenUpdates,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.weight(1f).testTag("notes_updates_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            strings.updatesMenuLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Search
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchNotesHint) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = strings.close)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("notes_search_input"),
            )
        }

        // Note Type Filters
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedType == null && !pinnedOnly,
                    onClick = { selectedType = null; pinnedOnly = false },
                    label = { Text("${strings.noteAll} (${formatNumber(notes.size, strings.isPersian)})") },
                )
                FilterChip(
                    selected = pinnedOnly,
                    onClick = { pinnedOnly = !pinnedOnly },
                    leadingIcon = { Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.notePinnedFilter) },
                )
                NoteType.entries.forEach { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = if (selectedType == t) null else t },
                        leadingIcon = { Icon(noteTypeIcon(t), contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text(noteTypeLabel(t, strings)) },
                    )
                }
            }
        }

        // Course Filter Chips
        if (courses.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedCourseId == null,
                        onClick = { selectedCourseId = null },
                        label = { Text(strings.allCoursesFilter) },
                    )
                    courses.forEach { course ->
                        FilterChip(
                            selected = selectedCourseId == course.id,
                            onClick = {
                                selectedCourseId = if (selectedCourseId == course.id) null else course.id
                            },
                            label = {
                                Text(
                                    course.displayTitle(strings.isPersian),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }

        if (filteredNotes.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.EditNote,
                    title = strings.emptyNotesTitle,
                    hint = strings.emptyNotesHint,
                    actionLabel = strings.addNote,
                    onAction = onAddNote,
                )
            }
        } else {
            items(filteredNotes, key = { it.id }) { note ->
                val accent = parseHexColor(note.colorHex)
                val nType = NoteType.fromCode(note.noteType)
                Surface(
                    onClick = { onEditNote(note) },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, if (note.pinned) MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight()
                                .background(accent)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accent.copy(alpha = 0.14f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(noteTypeIcon(nType), contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "${noteTypeLabel(nType, strings)} • ${note.displayCourseTitle(strings.isPersian)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = accent,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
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
                                            tint = if (note.pinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = note.displayTitle(strings.isPersian),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None,
                            )
                            RichStudyText(
                                text = note.displayBody(strings.isPersian),
                                accentColor = accent,
                            )
                        }
                    }
                }
            }
        }
    }
}
