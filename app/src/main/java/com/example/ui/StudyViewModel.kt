package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClassSession
import com.example.data.Course
import com.example.data.CourseCategory
import com.example.data.FormulaUpdatesPack
import com.example.data.LocalStudyStore
import com.example.data.NoteType
import com.example.data.SessionType
import com.example.data.StudyNote
import com.example.data.StudyRepository
import com.example.data.UserPrefs
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface UiEvent {
    data object Saved : UiEvent
    data object Deleted : UiEvent
    data object StarterLoaded : UiEvent
    data class FormulasAdded(val count: Int) : UiEvent
    data object NoNewFormulas : UiEvent
    data object SyncedToCloud : UiEvent
    data class ShowError(val message: String) : UiEvent
}

/**
 * Offline-first ViewModel supporting both Guest/Offline local persistence
 * and optional Google-authenticated Firestore cloud sync.
 */
class StudyViewModel(
    private val localStore: LocalStudyStore,
    private val cloudRepository: StudyRepository?,
    private val currentUserId: String?,
) : ViewModel() {

    val isCloudMode: Boolean get() = !currentUserId.isNullOrBlank() && cloudRepository != null

    private val _language = MutableStateFlow(localStore.state.value.prefs.language)
    val language: StateFlow<String> = _language.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _isUpdatingFormulas = MutableStateFlow(false)
    val isUpdatingFormulas: StateFlow<Boolean> = _isUpdatingFormulas.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val offlinePackApplied: StateFlow<Boolean> = localStore.state
        .map { it.appliedFormulaVersion >= FormulaUpdatesPack.CURRENT_PACK_VERSION }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), false)

    val prefsState: StateFlow<UserPrefs?> = if (isCloudMode) {
        cloudRepository!!.observePrefs(currentUserId!!)
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing prefs", firestoreError ?: error)
                emit(localStore.state.value.prefs)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), localStore.state.value.prefs)
    } else {
        localStore.state
            .map<_, UserPrefs?> { it.prefs }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), localStore.state.value.prefs)
    }

    val coursesState: StateFlow<UiState<List<Course>>> = if (isCloudMode) {
        cloudRepository!!.observeCourses(currentUserId!!)
            .map<List<Course>, UiState<List<Course>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing courses", root)
                emit(UiState.Error(root.message ?: "Failed to load courses"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    } else {
        localStore.state
            .map<_, UiState<List<Course>>> { UiState.Success(it.courses) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(localStore.state.value.courses))
    }

    val sessionsState: StateFlow<UiState<List<ClassSession>>> = if (isCloudMode) {
        cloudRepository!!.observeSessions(currentUserId!!)
            .map<List<ClassSession>, UiState<List<ClassSession>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing sessions", root)
                emit(UiState.Error(root.message ?: "Failed to load schedule"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    } else {
        localStore.state
            .map<_, UiState<List<ClassSession>>> { UiState.Success(it.sessions) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(localStore.state.value.sessions))
    }

    val notesState: StateFlow<UiState<List<StudyNote>>> = if (isCloudMode) {
        cloudRepository!!.observeNotes(currentUserId!!)
            .map<List<StudyNote>, UiState<List<StudyNote>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing notes", root)
                emit(UiState.Error(root.message ?: "Failed to load notes"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)
    } else {
        localStore.state
            .map<_, UiState<List<StudyNote>>> { UiState.Success(it.notes) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(localStore.state.value.notes))
    }

    init {
        viewModelScope.launch {
            localStore.loadOrSeedDefault()
            _language.value = localStore.state.value.prefs.language
            if (isCloudMode) {
                cloudRepository!!.ensurePrefsExist(currentUserId!!, _language.value)
            }
        }
        viewModelScope.launch {
            prefsState.collect { prefs ->
                if (prefs != null && (prefs.language == "fa" || prefs.language == "en")) {
                    _language.value = prefs.language
                }
            }
        }
    }

    fun toggleLanguage() = setLanguage(if (_language.value == "fa") "en" else "fa")

    fun setLanguage(lang: String) {
        val safe = if (lang == "en") "en" else "fa"
        _language.value = safe
        viewModelScope.launch {
            localStore.updateLanguage(safe)
            if (isCloudMode) {
                cloudRepository!!.saveLanguage(currentUserId!!, safe, prefsState.value)
            }
        }
    }

    fun seedStarterCurriculum() {
        if (_isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            if (isCloudMode) {
                val result = cloudRepository!!.seedStarterCurriculum(currentUserId!!, prefsState.value)
                _isSeeding.value = false
                result.fold(
                    onSuccess = { _events.emit(UiEvent.StarterLoaded) },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to load starter pack")) },
                )
            } else {
                localStore.appendStarterCurriculum()
                _isSeeding.value = false
                _events.emit(UiEvent.StarterLoaded)
            }
        }
    }

    fun applyOfflineFormulaUpdate() {
        if (_isUpdatingFormulas.value) return
        viewModelScope.launch {
            _isUpdatingFormulas.value = true
            val items = FormulaUpdatesPack.builtInV2Updates
            val localAdded = localStore.mergeFormulaUpdates(items, FormulaUpdatesPack.CURRENT_PACK_VERSION)
            if (isCloudMode) {
                val courses = (coursesState.value as? UiState.Success)?.data ?: emptyList()
                val notes = (notesState.value as? UiState.Success)?.data ?: emptyList()
                val result = cloudRepository!!.mergeFormulaItems(currentUserId!!, courses, notes, items)
                _isUpdatingFormulas.value = false
                result.fold(
                    onSuccess = { added ->
                        if (added > 0) _events.emit(UiEvent.FormulasAdded(added))
                        else _events.emit(UiEvent.NoNewFormulas)
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Update failed")) },
                )
            } else {
                _isUpdatingFormulas.value = false
                if (localAdded > 0) _events.emit(UiEvent.FormulasAdded(localAdded))
                else _events.emit(UiEvent.NoNewFormulas)
            }
        }
    }

    fun fetchOnlineFormulaUpdate(rawUrl: String) {
        if (_isUpdatingFormulas.value) return
        viewModelScope.launch {
            _isUpdatingFormulas.value = true
            val fetchResult = FormulaUpdatesPack.fetchRemotePack(rawUrl)
            fetchResult.fold(
                onSuccess = { items ->
                    val localAdded = localStore.mergeFormulaUpdates(items)
                    if (isCloudMode) {
                        val courses = (coursesState.value as? UiState.Success)?.data ?: emptyList()
                        val notes = (notesState.value as? UiState.Success)?.data ?: emptyList()
                        val cloudResult = cloudRepository!!.mergeFormulaItems(currentUserId!!, courses, notes, items)
                        _isUpdatingFormulas.value = false
                        cloudResult.fold(
                            onSuccess = { added ->
                                if (added > 0) _events.emit(UiEvent.FormulasAdded(added))
                                else _events.emit(UiEvent.NoNewFormulas)
                            },
                            onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Sync failed")) },
                        )
                    } else {
                        _isUpdatingFormulas.value = false
                        if (localAdded > 0) _events.emit(UiEvent.FormulasAdded(localAdded))
                        else _events.emit(UiEvent.NoNewFormulas)
                    }
                },
                onFailure = {
                    _isUpdatingFormulas.value = false
                    _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Download failed"))
                },
            )
        }
    }

    fun syncLocalToCloud() {
        if (!isCloudMode || _isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val existingCourses = (coursesState.value as? UiState.Success)?.data ?: emptyList()
            val existingNotes = (notesState.value as? UiState.Success)?.data ?: emptyList()
            val result = cloudRepository!!.syncSnapshotToCloud(
                userId = currentUserId!!,
                snapshot = localStore.state.value,
                existingCourses = existingCourses,
                existingNotes = existingNotes,
            )
            _isSyncing.value = false
            result.fold(
                onSuccess = { _events.emit(UiEvent.SyncedToCloud) },
                onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Cloud sync failed")) },
            )
        }
    }

    fun saveCourse(
        existingId: String?,
        titleFa: String,
        titleEn: String,
        professor: String,
        category: CourseCategory,
        credits: Long,
        colorHex: String,
        room: String,
        progressPercent: Long,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            if (isCloudMode) {
                val result = cloudRepository!!.saveCourse(
                    userId = currentUserId!!,
                    existingId = existingId,
                    titleFa = titleFa.ifBlank { titleEn },
                    titleEn = titleEn,
                    professor = professor,
                    category = category,
                    credits = credits,
                    colorHex = colorHex,
                    room = room,
                    progressPercent = progressPercent,
                )
                _isSaving.value = false
                result.fold(
                    onSuccess = {
                        _events.emit(UiEvent.Saved)
                        onDone()
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to save course")) },
                )
            } else {
                localStore.saveCourse(existingId, titleFa, titleEn, professor, category, credits, colorHex, room, progressPercent)
                _isSaving.value = false
                _events.emit(UiEvent.Saved)
                onDone()
            }
        }
    }

    fun updateCourseProgress(courseId: String, progress: Long) {
        viewModelScope.launch {
            if (isCloudMode) {
                val result = cloudRepository!!.updateCourseProgress(currentUserId!!, courseId, progress)
                result.onFailure {
                    _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to update progress"))
                }
            } else {
                localStore.updateCourseProgress(courseId, progress)
            }
        }
    }

    fun deleteCourse(courseId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (isCloudMode) {
                val result = cloudRepository!!.deleteCourse(currentUserId!!, courseId)
                result.fold(
                    onSuccess = {
                        _events.emit(UiEvent.Deleted)
                        onDone()
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to delete course")) },
                )
            } else {
                localStore.deleteCourse(courseId)
                _events.emit(UiEvent.Deleted)
                onDone()
            }
        }
    }

    fun saveSession(
        existingId: String?,
        course: Course,
        professor: String,
        dayOfWeek: Long,
        startMinutes: Long,
        endMinutes: Long,
        room: String,
        sessionType: SessionType,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            if (isCloudMode) {
                val result = cloudRepository!!.saveSession(
                    userId = currentUserId!!,
                    existingId = existingId,
                    course = course,
                    professor = professor,
                    dayOfWeek = dayOfWeek,
                    startMinutes = startMinutes,
                    endMinutes = endMinutes,
                    room = room,
                    sessionType = sessionType,
                )
                _isSaving.value = false
                result.fold(
                    onSuccess = {
                        _events.emit(UiEvent.Saved)
                        onDone()
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to save class")) },
                )
            } else {
                localStore.saveSession(existingId, course, professor, dayOfWeek, startMinutes, endMinutes, room, sessionType)
                _isSaving.value = false
                _events.emit(UiEvent.Saved)
                onDone()
            }
        }
    }

    fun deleteSession(sessionId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (isCloudMode) {
                val result = cloudRepository!!.deleteSession(currentUserId!!, sessionId)
                result.fold(
                    onSuccess = {
                        _events.emit(UiEvent.Deleted)
                        onDone()
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to delete class")) },
                )
            } else {
                localStore.deleteSession(sessionId)
                _events.emit(UiEvent.Deleted)
                onDone()
            }
        }
    }

    fun saveNote(
        existingId: String?,
        course: Course,
        titleFa: String,
        titleEn: String,
        bodyFa: String,
        bodyEn: String,
        noteType: NoteType,
        pinned: Boolean,
        completed: Boolean,
        onDone: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            if (isCloudMode) {
                val result = cloudRepository!!.saveNote(
                    userId = currentUserId!!,
                    existingId = existingId,
                    course = course,
                    titleFa = titleFa.ifBlank { titleEn },
                    titleEn = titleEn,
                    bodyFa = bodyFa.ifBlank { bodyEn },
                    bodyEn = bodyEn,
                    noteType = noteType,
                    pinned = pinned,
                    completed = completed,
                )
                _isSaving.value = false
                result.fold(
                    onSuccess = {
                        _events.emit(UiEvent.Saved)
                        onDone()
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to save note")) },
                )
            } else {
                localStore.saveNote(existingId, course, titleFa, titleEn, bodyFa, bodyEn, noteType, pinned, completed)
                _isSaving.value = false
                _events.emit(UiEvent.Saved)
                onDone()
            }
        }
    }

    fun toggleNotePinned(note: StudyNote) {
        viewModelScope.launch {
            if (isCloudMode) {
                val result = cloudRepository!!.toggleNotePinned(currentUserId!!, note.id, !note.pinned)
                result.onFailure {
                    _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to update note"))
                }
            } else {
                localStore.toggleNotePinned(note.id)
            }
        }
    }

    fun toggleNoteCompleted(note: StudyNote) {
        viewModelScope.launch {
            if (isCloudMode) {
                val result = cloudRepository!!.toggleNoteCompleted(currentUserId!!, note.id, !note.completed)
                result.onFailure {
                    _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to update note"))
                }
            } else {
                localStore.toggleNoteCompleted(note.id)
            }
        }
    }

    fun deleteNote(noteId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            if (isCloudMode) {
                val result = cloudRepository!!.deleteNote(currentUserId!!, noteId)
                result.fold(
                    onSuccess = {
                        _events.emit(UiEvent.Deleted)
                        onDone()
                    },
                    onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to delete note")) },
                )
            } else {
                localStore.deleteNote(noteId)
                _events.emit(UiEvent.Deleted)
                onDone()
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "StudyVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
