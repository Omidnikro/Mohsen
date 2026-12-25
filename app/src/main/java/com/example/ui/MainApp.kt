package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ClassSession
import com.example.data.Course
import com.example.data.FormulaUpdatesPack
import com.example.data.NoteType
import com.example.data.StudyNote
import com.example.data.currentPersianDayIndex
import com.example.data.formatNumber
import com.example.i18n.LocalAppStrings
import com.example.ui.components.AccountingCheatSheetDialog
import com.example.ui.components.CourseFormDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.NoteFormDialog
import com.example.ui.components.ProfileSettingsDialog
import com.example.ui.components.SessionFormDialog
import com.example.ui.components.UpdateCenterDialog
import com.example.ui.components.openTelegram
import com.example.ui.screens.CourseDetailScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.ScheduleScreen
import com.example.ui.theme.TelegramBlue

enum class MainTab { HOME, COURSES, SCHEDULE, NOTES }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    viewModel: StudyViewModel,
    isSignedIn: Boolean,
    userDisplayName: String,
    userEmail: String,
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val language by viewModel.language.collectAsStateWithLifecycle()
    val prefs by viewModel.prefsState.collectAsStateWithLifecycle()
    val coursesState by viewModel.coursesState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val notesState by viewModel.notesState.collectAsStateWithLifecycle()
    val isSeeding by viewModel.isSeeding.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val offlinePackApplied by viewModel.offlinePackApplied.collectAsStateWithLifecycle()
    val isUpdatingFormulas by viewModel.isUpdatingFormulas.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var selectedCourseId by remember { mutableStateOf<String?>(null) }
    var selectedDay by remember { mutableIntStateOf(currentPersianDayIndex()) }

    // Dialog states
    var showCourseDialog by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<Course?>(null) }

    var showSessionDialog by remember { mutableStateOf(false) }
    var editingSession by remember { mutableStateOf<ClassSession?>(null) }
    var sessionDefaultCourseId by remember { mutableStateOf<String?>(null) }

    var showNoteDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var noteDefaultCourseId by remember { mutableStateOf<String?>(null) }
    var noteDefaultType by remember { mutableStateOf(NoteType.TIP) }

    var showCheatSheet by remember { mutableStateOf(false) }
    var showUpdatesDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val msg = when (event) {
                UiEvent.Saved -> strings.savedSuccess
                UiEvent.Deleted -> strings.deletedSuccess
                UiEvent.StarterLoaded -> strings.starterLoadedMsg
                is UiEvent.FormulasAdded -> "${formatNumber(event.count, strings.isPersian)} ${strings.formulasAddedFmt}"
                UiEvent.NoNewFormulas -> strings.noNewFormulasMsg
                UiEvent.SyncedToCloud -> strings.syncSuccessMsg
                is UiEvent.ShowError -> "${strings.errorPrefix}: ${event.message}"
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Back from secondary tab returns to Home
    if (selectedCourseId == null && currentTab != MainTab.HOME) {
        BackHandler { currentTab = MainTab.HOME }
    }

    val courses = (coursesState as? UiState.Success)?.data ?: emptyList()
    val sessions = (sessionsState as? UiState.Success)?.data ?: emptyList()
    val notes = (notesState as? UiState.Success)?.data ?: emptyList()
    val selectedCourse = remember(courses, selectedCourseId) {
        courses.firstOrNull { it.id == selectedCourseId }
    }

    val isLoadingInitial = viewModel.isCloudMode && (coursesState is UiState.Loading || sessionsState is UiState.Loading || notesState is UiState.Loading)
    val streamError = (coursesState as? UiState.Error)?.message
        ?: (sessionsState as? UiState.Error)?.message
        ?: (notesState as? UiState.Error)?.message

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded && selectedCourse == null) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    Spacer(Modifier.weight(1f))
                    MainTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tabLabel(tab, strings),
                                )
                            },
                            label = { Text(tabLabel(tab, strings)) },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (selectedCourse == null) {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground,
                            ),
                            title = {
                                Column {
                                    Text(
                                        text = when (currentTab) {
                                            MainTab.HOME -> strings.appTitle
                                            MainTab.COURSES -> strings.coursesTitle
                                            MainTab.SCHEDULE -> strings.scheduleTitle
                                            MainTab.NOTES -> strings.notesTitle
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (currentTab == MainTab.HOME) {
                                        Text(
                                            text = strings.appSubtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            },
                            actions = {
                                // Prominent Telegram Icon Button for @omidnikro
                                IconButton(
                                    onClick = { openTelegram(context, strings.telegramError) },
                                    modifier = Modifier.testTag("topbar_telegram_button"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(TelegramBlue),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_telegram),
                                            contentDescription = strings.telegramTooltip,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                LanguageTogglePill(
                                    onClick = { viewModel.toggleLanguage() },
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                                IconButton(
                                    onClick = { showProfileDialog = true },
                                    modifier = Modifier.testTag("profile_button"),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Person,
                                                contentDescription = strings.profileTitle,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(19.dp),
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }
                },
                bottomBar = {
                    if (!isExpanded && selectedCourse == null) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 4.dp,
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tabLabel(tab, strings),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tabLabel(tab, strings),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (selectedCourse != null) {
                        FloatingActionButton(
                            onClick = {
                                editingNote = null
                                noteDefaultCourseId = selectedCourse.id
                                noteDefaultType = NoteType.TIP
                                showNoteDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_course_add_note"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = strings.courseAddNote)
                        }
                    } else {
                        when (currentTab) {
                            MainTab.COURSES -> ExtendedFloatingActionButton(
                                onClick = {
                                    editingCourse = null
                                    showCourseDialog = true
                                },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text(strings.addCourse) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_course"),
                            )
                            MainTab.SCHEDULE -> ExtendedFloatingActionButton(
                                onClick = {
                                    editingSession = null
                                    sessionDefaultCourseId = courses.firstOrNull()?.id
                                    showSessionDialog = true
                                },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text(strings.addSession) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_session"),
                            )
                            MainTab.NOTES -> ExtendedFloatingActionButton(
                                onClick = {
                                    editingNote = null
                                    noteDefaultCourseId = courses.firstOrNull()?.id
                                    noteDefaultType = NoteType.TIP
                                    showNoteDialog = true
                                },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text(strings.addNote) },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_note"),
                            )
                            MainTab.HOME -> {}
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when {
                        isLoadingInitial -> {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(strings.loading, style = MaterialTheme.typography.bodyMedium)
                            }
                        }

                        streamError != null -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                EmptyStateCard(
                                    icon = Icons.Rounded.MenuBook,
                                    title = strings.errorPrefix,
                                    hint = streamError,
                                )
                            }
                        }

                        selectedCourse != null -> {
                            CourseDetailScreen(
                                course = selectedCourse,
                                sessions = sessions.filter { it.courseId == selectedCourse.id },
                                notes = notes.filter { it.courseId == selectedCourse.id },
                                onBack = { selectedCourseId = null },
                                onEditCourse = {
                                    editingCourse = selectedCourse
                                    showCourseDialog = true
                                },
                                onDeleteCourse = {
                                    val idToDelete = selectedCourse.id
                                    viewModel.deleteCourse(idToDelete) { selectedCourseId = null }
                                },
                                onProgressChange = { pct ->
                                    viewModel.updateCourseProgress(selectedCourse.id, pct)
                                },
                                onAddSession = {
                                    editingSession = null
                                    sessionDefaultCourseId = selectedCourse.id
                                    showSessionDialog = true
                                },
                                onEditSession = { s ->
                                    editingSession = s
                                    sessionDefaultCourseId = s.courseId
                                    showSessionDialog = true
                                },
                                onAddNote = { type ->
                                    editingNote = null
                                    noteDefaultCourseId = selectedCourse.id
                                    noteDefaultType = type
                                    showNoteDialog = true
                                },
                                onEditNote = { n ->
                                    editingNote = n
                                    noteDefaultCourseId = n.courseId
                                    showNoteDialog = true
                                },
                                onTogglePin = { viewModel.toggleNotePinned(it) },
                                onToggleComplete = { viewModel.toggleNoteCompleted(it) },
                            )
                        }

                        else -> {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "main_tab_transition",
                            ) { tab ->
                                when (tab) {
                                    MainTab.HOME -> HomeScreen(
                                        studentName = userDisplayName.ifBlank { prefs?.studentName ?: "" },
                                        isSignedIn = isSignedIn,
                                        offlinePackApplied = offlinePackApplied,
                                        courses = courses,
                                        sessions = sessions,
                                        notes = notes,
                                        isSeeding = isSeeding,
                                        showStarterBanner = prefs?.seeded == false,
                                        onLoadStarter = { viewModel.seedStarterCurriculum() },
                                        onAddCourse = {
                                            editingCourse = null
                                            showCourseDialog = true
                                        },
                                        onAddNote = {
                                            editingNote = null
                                            noteDefaultCourseId = courses.firstOrNull()?.id
                                            noteDefaultType = NoteType.TIP
                                            showNoteDialog = true
                                        },
                                        onOpenCheatSheet = { showCheatSheet = true },
                                        onOpenUpdates = { showUpdatesDialog = true },
                                        onNavigateToSchedule = { currentTab = MainTab.SCHEDULE },
                                        onNavigateToNotes = { currentTab = MainTab.NOTES },
                                        onOpenCourse = { id -> selectedCourseId = id },
                                        onEditNote = { n ->
                                            editingNote = n
                                            noteDefaultCourseId = n.courseId
                                            showNoteDialog = true
                                        },
                                    )

                                    MainTab.COURSES -> CoursesScreen(
                                        courses = courses,
                                        sessions = sessions,
                                        notes = notes,
                                        onOpenCourse = { id -> selectedCourseId = id },
                                        onAddCourse = {
                                            editingCourse = null
                                            showCourseDialog = true
                                        },
                                        onLoadStarter = { viewModel.seedStarterCurriculum() },
                                    )

                                    MainTab.SCHEDULE -> ScheduleScreen(
                                        sessions = sessions,
                                        selectedDay = selectedDay,
                                        onSelectDay = { selectedDay = it },
                                        onAddSession = { day ->
                                            selectedDay = day
                                            editingSession = null
                                            sessionDefaultCourseId = courses.firstOrNull()?.id
                                            showSessionDialog = true
                                        },
                                        onEditSession = { s ->
                                            editingSession = s
                                            sessionDefaultCourseId = s.courseId
                                            showSessionDialog = true
                                        },
                                        onOpenCourse = { id -> selectedCourseId = id },
                                    )

                                    MainTab.NOTES -> NotesScreen(
                                        courses = courses,
                                        notes = notes,
                                        onAddNote = {
                                            editingNote = null
                                            noteDefaultCourseId = courses.firstOrNull()?.id
                                            noteDefaultType = NoteType.TIP
                                            showNoteDialog = true
                                        },
                                        onEditNote = { n ->
                                            editingNote = n
                                            noteDefaultCourseId = n.courseId
                                            showNoteDialog = true
                                        },
                                        onTogglePin = { viewModel.toggleNotePinned(it) },
                                        onToggleComplete = { viewModel.toggleNoteCompleted(it) },
                                        onOpenCheatSheet = { showCheatSheet = true },
                                        onOpenUpdates = { showUpdatesDialog = true },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- Modals ---

    if (showCourseDialog) {
        CourseFormDialog(
            initialCourse = editingCourse,
            isSaving = isSaving,
            onDismiss = { showCourseDialog = false },
            onSave = { titleFa, titleEn, prof, cat, credits, hex, room, progress ->
                viewModel.saveCourse(
                    existingId = editingCourse?.id,
                    titleFa = titleFa,
                    titleEn = titleEn,
                    professor = prof,
                    category = cat,
                    credits = credits,
                    colorHex = hex,
                    room = room,
                    progressPercent = progress,
                    onDone = { showCourseDialog = false },
                )
            },
            onDelete = editingCourse?.let { c ->
                {
                    viewModel.deleteCourse(c.id) {
                        showCourseDialog = false
                        if (selectedCourseId == c.id) selectedCourseId = null
                    }
                }
            },
        )
    }

    if (showSessionDialog) {
        SessionFormDialog(
            courses = courses,
            defaultCourseId = sessionDefaultCourseId,
            defaultDay = selectedDay,
            initialSession = editingSession,
            isSaving = isSaving,
            onDismiss = { showSessionDialog = false },
            onSave = { course, prof, day, start, end, room, type ->
                viewModel.saveSession(
                    existingId = editingSession?.id,
                    course = course,
                    professor = prof,
                    dayOfWeek = day,
                    startMinutes = start,
                    endMinutes = end,
                    room = room,
                    sessionType = type,
                    onDone = { showSessionDialog = false },
                )
            },
            onDelete = editingSession?.let { s ->
                {
                    viewModel.deleteSession(s.id) { showSessionDialog = false }
                }
            },
        )
    }

    if (showNoteDialog) {
        NoteFormDialog(
            courses = courses,
            defaultCourseId = noteDefaultCourseId,
            defaultNoteType = noteDefaultType,
            initialNote = editingNote,
            isSaving = isSaving,
            onDismiss = { showNoteDialog = false },
            onSave = { course, titleFa, titleEn, bodyFa, bodyEn, type, pinned, completed ->
                viewModel.saveNote(
                    existingId = editingNote?.id,
                    course = course,
                    titleFa = titleFa,
                    titleEn = titleEn,
                    bodyFa = bodyFa,
                    bodyEn = bodyEn,
                    noteType = type,
                    pinned = pinned,
                    completed = completed,
                    onDone = { showNoteDialog = false },
                )
            },
            onDelete = editingNote?.let { n ->
                {
                    viewModel.deleteNote(n.id) { showNoteDialog = false }
                }
            },
        )
    }

    if (showCheatSheet) {
        AccountingCheatSheetDialog(onDismiss = { showCheatSheet = false })
    }

    if (showUpdatesDialog) {
        val isOnline = remember(showUpdatesDialog) { FormulaUpdatesPack.isOnline(context) }
        UpdateCenterDialog(
            isSignedIn = isSignedIn,
            userEmail = userEmail,
            isOnline = isOnline,
            offlinePackApplied = offlinePackApplied,
            isUpdating = isUpdatingFormulas,
            isSyncing = isSyncing,
            onApplyOfflinePack = { viewModel.applyOfflineFormulaUpdate() },
            onFetchRemotePack = { url -> viewModel.fetchOnlineFormulaUpdate(url) },
            onSyncLocalToCloud = { viewModel.syncLocalToCloud() },
            onGoogleSignedIn = { showUpdatesDialog = false },
            onDismiss = { showUpdatesDialog = false },
        )
    }

    if (showProfileDialog) {
        ProfileSettingsDialog(
            isSignedIn = isSignedIn,
            displayName = userDisplayName,
            email = userEmail,
            language = language,
            isSeeding = isSeeding,
            isSyncing = isSyncing,
            onSetLanguage = { viewModel.setLanguage(it) },
            onOpenUpdates = { showUpdatesDialog = true },
            onLoadStarter = { viewModel.seedStarterCurriculum() },
            onSyncToCloud = { viewModel.syncLocalToCloud() },
            onSignOut = { performSignOut(context, scope) },
            onDismiss = { showProfileDialog = false },
        )
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
    MainTab.COURSES -> if (selected) Icons.Rounded.MenuBook else Icons.Outlined.MenuBook
    MainTab.SCHEDULE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    MainTab.NOTES -> if (selected) Icons.Rounded.EditNote else Icons.Outlined.EditNote
}

private fun tabLabel(tab: MainTab, strings: com.example.i18n.AppStrings) = when (tab) {
    MainTab.HOME -> strings.tabHome
    MainTab.COURSES -> strings.tabCourses
    MainTab.SCHEDULE -> strings.tabSchedule
    MainTab.NOTES -> strings.tabNotes
}
