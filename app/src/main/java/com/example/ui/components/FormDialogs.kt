package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ClassSession
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.NoteType
import com.example.data.SessionType
import com.example.data.StudyNote
import com.example.data.formatNumber
import com.example.data.formatTimeMinutes
import com.example.i18n.LocalAppStrings
import com.example.ui.theme.CoursePaletteHex
import com.example.ui.theme.parseHexColor

@Composable
fun CourseFormDialog(
    initialCourse: Course? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        titleFa: String,
        titleEn: String,
        professor: String,
        category: CourseCategory,
        credits: Long,
        colorHex: String,
        room: String,
        progress: Long,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    var titleFa by remember(initialCourse) { mutableStateOf(initialCourse?.titleFa ?: "") }
    var titleEn by remember(initialCourse) { mutableStateOf(initialCourse?.titleEn ?: "") }
    var professor by remember(initialCourse) { mutableStateOf(initialCourse?.professor ?: "") }
    var room by remember(initialCourse) { mutableStateOf(initialCourse?.room ?: "") }
    var credits by remember(initialCourse) { mutableLongStateOf(initialCourse?.credits ?: 3L) }
    var category by remember(initialCourse) {
        mutableStateOf(CourseCategory.fromCode(initialCourse?.category ?: CourseCategory.MAJOR.code))
    }
    var colorHex by remember(initialCourse) {
        mutableStateOf(initialCourse?.colorHex ?: CoursePaletteHex.first())
    }
    var progress by remember(initialCourse) { mutableLongStateOf(initialCourse?.progressPercent ?: 0L) }
    var showError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (initialCourse == null) strings.addCourse else strings.editCourse,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                OutlinedTextField(
                    value = titleFa,
                    onValueChange = { titleFa = it; showError = false },
                    label = { Text(strings.fieldTitleFa) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("course_title_fa_input"),
                )
                OutlinedTextField(
                    value = titleEn,
                    onValueChange = { titleEn = it; showError = false },
                    label = { Text(strings.fieldTitleEn) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("course_title_en_input"),
                )
                OutlinedTextField(
                    value = professor,
                    onValueChange = { professor = it },
                    label = { Text(strings.fieldProfessor) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("course_professor_input"),
                )
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text(strings.fieldRoom) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(strings.fieldCategory, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CourseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(categoryLabel(cat, strings)) },
                        )
                    }
                }

                Text(
                    "${strings.fieldCredits}: ${formatNumber(credits, strings.isPersian)}",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1L..4L).forEach { unit ->
                        FilterChip(
                            selected = credits == unit,
                            onClick = { credits = unit },
                            label = { Text(formatNumber(unit, strings.isPersian)) },
                        )
                    }
                }

                Text(strings.fieldColor, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CoursePaletteHex.forEach { hex ->
                        val color = parseHexColor(hex)
                        val selected = colorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { colorHex = hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    "${strings.progressLabel}: ${formatNumber(progress, strings.isPersian)}%",
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = progress.toFloat(),
                    onValueChange = { progress = it.toLong() },
                    valueRange = 0f..100f,
                )

                if (showError) {
                    Text(
                        text = strings.fieldRequired,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onDelete != null) {
                        OutlinedButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) {
                        Text(strings.cancel)
                    }
                    Button(
                        onClick = {
                            if (titleFa.isBlank() && titleEn.isBlank()) {
                                showError = true
                            } else {
                                onSave(titleFa, titleEn, professor, category, credits, colorHex, room, progress)
                            }
                        },
                        enabled = !isSaving,
                        modifier = Modifier.testTag("save_course_button"),
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionFormDialog(
    courses: List<Course>,
    defaultCourseId: String? = null,
    defaultDay: Int = 0,
    initialSession: ClassSession? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        course: Course,
        professor: String,
        dayOfWeek: Long,
        startMinutes: Long,
        endMinutes: Long,
        room: String,
        sessionType: SessionType,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    var selectedCourse by remember(courses, initialSession, defaultCourseId) {
        mutableStateOf(
            courses.firstOrNull { it.id == (initialSession?.courseId ?: defaultCourseId) }
                ?: courses.firstOrNull()
        )
    }
    var courseDropdownExpanded by remember { mutableStateOf(false) }
    var professor by remember(initialSession, selectedCourse) {
        mutableStateOf(initialSession?.professor ?: selectedCourse?.professor ?: "")
    }
    var room by remember(initialSession, selectedCourse) {
        mutableStateOf(initialSession?.room ?: selectedCourse?.room ?: "")
    }
    var dayOfWeek by remember(initialSession, defaultDay) {
        mutableIntStateOf((initialSession?.dayOfWeek?.toInt() ?: defaultDay).coerceIn(0, 6))
    }
    var startMinutes by remember(initialSession) {
        mutableLongStateOf(initialSession?.startMinutes ?: 480L)
    }
    var endMinutes by remember(initialSession) {
        mutableLongStateOf(initialSession?.endMinutes ?: 600L)
    }
    var sessionType by remember(initialSession) {
        mutableStateOf(SessionType.fromCode(initialSession?.sessionType ?: SessionType.THEORY.code))
    }
    var pickStartTime by remember { mutableStateOf(false) }
    var pickEndTime by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (initialSession == null) strings.addSession else strings.editSession,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                if (courses.isEmpty()) {
                    Text(strings.noCoursesForSession, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text(strings.close)
                    }
                } else {
                    ExposedDropdownMenuBox(
                        expanded = courseDropdownExpanded,
                        onExpandedChange = { courseDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedCourse?.displayTitle(strings.isPersian) ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectCourse) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = courseDropdownExpanded,
                            onDismissRequest = { courseDropdownExpanded = false },
                        ) {
                            courses.forEach { course ->
                                DropdownMenuItem(
                                    text = { Text(course.displayTitle(strings.isPersian)) },
                                    onClick = {
                                        selectedCourse = course
                                        if (professor.isBlank()) professor = course.professor
                                        if (room.isBlank()) room = course.room
                                        courseDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Text(strings.selectDay, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        strings.dayNamesFull.forEachIndexed { idx, name ->
                            FilterChip(
                                selected = dayOfWeek == idx,
                                onClick = { dayOfWeek = idx },
                                label = { Text(name) },
                            )
                        }
                    }

                    // Time selectors
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            onClick = { pickStartTime = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(strings.startTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatTimeMinutes(startMinutes, strings.isPersian), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                        Surface(
                            onClick = { pickEndTime = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(strings.endTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(formatTimeMinutes(endMinutes, strings.isPersian), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = professor,
                        onValueChange = { professor = it },
                        label = { Text(strings.fieldProfessor) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = room,
                        onValueChange = { room = it },
                        label = { Text(strings.fieldRoom) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(strings.fieldSessionType, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SessionType.entries.forEach { t ->
                            FilterChip(
                                selected = sessionType == t,
                                onClick = { sessionType = t },
                                label = { Text(sessionTypeLabel(t, strings)) },
                            )
                        }
                    }

                    if (errorMsg != null) {
                        Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onDelete != null) {
                            OutlinedButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val c = selectedCourse
                                if (c == null) {
                                    errorMsg = strings.noCoursesForSession
                                } else if (endMinutes <= startMinutes) {
                                    errorMsg = strings.fieldTimeInvalid
                                } else {
                                    onSave(c, professor, dayOfWeek.toLong(), startMinutes, endMinutes, room, sessionType)
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.testTag("save_session_button"),
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }

    if (pickStartTime) {
        TimePickerModal(
            initialMinutes = startMinutes.toInt(),
            onDismiss = { pickStartTime = false },
            onConfirm = { picked ->
                startMinutes = picked.toLong()
                if (endMinutes <= startMinutes) endMinutes = (startMinutes + 90L).coerceAtMost(1440L)
                errorMsg = null
                pickStartTime = false
            },
        )
    }
    if (pickEndTime) {
        TimePickerModal(
            initialMinutes = endMinutes.toInt(),
            onDismiss = { pickEndTime = false },
            onConfirm = { picked ->
                endMinutes = picked.toLong()
                errorMsg = null
                pickEndTime = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerModal(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    val state = rememberTimePickerState(
        initialHour = (initialMinutes / 60).coerceIn(0, 23),
        initialMinute = (initialMinutes % 60).coerceIn(0, 59),
        is24Hour = true,
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TimePicker(state = state)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Button(onClick = { onConfirm(state.hour * 60 + state.minute) }) { Text(strings.confirm) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteFormDialog(
    courses: List<Course>,
    defaultCourseId: String? = null,
    defaultNoteType: NoteType = NoteType.TIP,
    initialNote: StudyNote? = null,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        course: Course,
        titleFa: String,
        titleEn: String,
        bodyFa: String,
        bodyEn: String,
        noteType: NoteType,
        pinned: Boolean,
        completed: Boolean,
    ) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val strings = LocalAppStrings.current
    var selectedCourse by remember(courses, initialNote, defaultCourseId) {
        mutableStateOf(
            courses.firstOrNull { it.id == (initialNote?.courseId ?: defaultCourseId) }
                ?: courses.firstOrNull()
        )
    }
    var courseDropdownExpanded by remember { mutableStateOf(false) }
    var titleFa by remember(initialNote) { mutableStateOf(initialNote?.titleFa ?: "") }
    var titleEn by remember(initialNote) { mutableStateOf(initialNote?.titleEn ?: "") }
    var bodyFa by remember(initialNote) { mutableStateOf(initialNote?.bodyFa ?: "") }
    var bodyEn by remember(initialNote) { mutableStateOf(initialNote?.bodyEn ?: "") }
    var noteType by remember(initialNote, defaultNoteType) {
        mutableStateOf(NoteType.fromCode(initialNote?.noteType ?: defaultNoteType.code))
    }
    var pinned by remember(initialNote) { mutableStateOf(initialNote?.pinned ?: false) }
    var completed by remember(initialNote) { mutableStateOf(initialNote?.completed ?: false) }
    var showError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (initialNote == null) strings.addNote else strings.editNote,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                if (courses.isEmpty()) {
                    Text(strings.noCoursesForSession, style = MaterialTheme.typography.bodyMedium)
                    TextButton(onClick = onDismiss, modifier = Modifier.align(Alignment.End)) {
                        Text(strings.close)
                    }
                } else {
                    ExposedDropdownMenuBox(
                        expanded = courseDropdownExpanded,
                        onExpandedChange = { courseDropdownExpanded = it },
                    ) {
                        OutlinedTextField(
                            value = selectedCourse?.displayTitle(strings.isPersian) ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.selectCourse) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = courseDropdownExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(
                            expanded = courseDropdownExpanded,
                            onDismissRequest = { courseDropdownExpanded = false },
                        ) {
                            courses.forEach { course ->
                                DropdownMenuItem(
                                    text = { Text(course.displayTitle(strings.isPersian)) },
                                    onClick = {
                                        selectedCourse = course
                                        courseDropdownExpanded = false
                                    },
                                )
                            }
                        }
                    }

                    Text(strings.fieldNoteType, style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NoteType.entries.forEach { type ->
                            FilterChip(
                                selected = noteType == type,
                                onClick = { noteType = type },
                                label = { Text(noteTypeLabel(type, strings)) },
                                leadingIcon = {
                                    Icon(
                                        noteTypeIcon(type),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = titleFa,
                        onValueChange = { titleFa = it; showError = false },
                        label = { Text(strings.fieldTitleFa) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("note_title_fa_input"),
                    )
                    OutlinedTextField(
                        value = bodyFa,
                        onValueChange = { bodyFa = it; showError = false },
                        label = { Text(strings.fieldBodyFa) },
                        minLines = 3,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth().testTag("note_body_fa_input"),
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it; showError = false },
                        label = { Text(strings.fieldTitleEn) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bodyEn,
                        onValueChange = { bodyEn = it; showError = false },
                        label = { Text(strings.fieldBodyEn) },
                        minLines = 2,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(strings.pinNote, style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = pinned, onCheckedChange = { pinned = it })
                    }

                    if (showError) {
                        Text(strings.fieldRequired, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onDelete != null) {
                            OutlinedButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = strings.delete, modifier = Modifier.size(18.dp))
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onDismiss) { Text(strings.cancel) }
                        Button(
                            onClick = {
                                val c = selectedCourse
                                val hasTitle = titleFa.isNotBlank() || titleEn.isNotBlank()
                                val hasBody = bodyFa.isNotBlank() || bodyEn.isNotBlank()
                                if (c == null || !hasTitle || !hasBody) {
                                    showError = true
                                } else {
                                    onSave(c, titleFa, titleEn, bodyFa, bodyEn, noteType, pinned, completed)
                                }
                            },
                            enabled = !isSaving,
                            modifier = Modifier.testTag("save_note_button"),
                        ) {
                            Text(strings.save)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileSettingsDialog(
    isSignedIn: Boolean,
    displayName: String,
    email: String,
    language: String,
    isSeeding: Boolean,
    isSyncing: Boolean,
    onSetLanguage: (String) -> Unit,
    onOpenUpdates: () -> Unit,
    onLoadStarter: () -> Unit,
    onSyncToCloud: () -> Unit,
    onSignOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val credentialManager = remember(context) { androidx.credentials.CredentialManager.create(context) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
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
                        Text(strings.profileTitle, style = MaterialTheme.typography.titleLarge)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = strings.versionBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.close)
                    }
                }

                // Mode & Account summary
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isSignedIn) strings.modeCloudLabel else strings.modeOfflineLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (isSignedIn) {
                            Text(
                                text = displayName.ifBlank { strings.studentDefaultName },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (email.isNotBlank()) {
                                Text(email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            Text(
                                text = strings.optionalCloudDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (authError != null) {
                            Text(authError!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                        if (!isSignedIn) {
                            Button(
                                onClick = {
                                    authError = null
                                    authLoading = true
                                    com.example.ui.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            authLoading = false
                                            onDismiss()
                                        },
                                        onAuthError = { msg ->
                                            authLoading = false
                                            authError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { authLoading = false },
                                    )
                                },
                                enabled = !authLoading,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("profile_google_signin_button"),
                            ) {
                                Text(if (authLoading) strings.signingIn else strings.signInWithGoogle)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    onSyncToCloud()
                                    onDismiss()
                                },
                                enabled = !isSyncing,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(strings.syncLocalToCloudBtn)
                            }
                        }
                    }
                }

                // Language selector
                Text(strings.languageLabel, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = language == "fa",
                        onClick = { onSetLanguage("fa") },
                        label = { Text("فارسی (RTL)") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = language == "en",
                        onClick = { onSetLanguage("en") },
                        label = { Text("English (LTR)") },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Open Formula & Content Updates Center
                Surface(
                    onClick = {
                        onDismiss()
                        onOpenUpdates()
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.updatesTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(strings.updatesSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                // Telegram @omidnikro banner
                TelegramBannerCard()

                // Reload Starter Curriculum
                Surface(
                    onClick = {
                        if (!isSeeding) {
                            onLoadStarter()
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.reloadStarterTitle, style = MaterialTheme.typography.titleSmall)
                            Text(strings.reloadStarterDesc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (isSignedIn) {
                    Spacer(Modifier.height(2.dp))
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onSignOut()
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button"),
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.signOut)
                    }
                }
            }
        }
    }
}
