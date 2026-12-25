package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClassSession
import com.example.data.Course
import com.example.data.CourseCategory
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
    data class ShowError(val message: String) : UiEvent
}

class StudyViewModel(
    private val repository: StudyRepository,
    private val currentUserId: String,
    initialLanguage: String = "fa",
) : ViewModel() {

    private val _language = MutableStateFlow(initialLanguage)
    val language: StateFlow<String> = _language.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    val isSeeding: StateFlow<Boolean> = _isSeeding.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>()
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    val prefsState: StateFlow<UserPrefs?> = repository.observePrefs(currentUserId)
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing prefs", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    val coursesState: StateFlow<UiState<List<Course>>> = repository.observeCourses(currentUserId)
        .map<List<Course>, UiState<List<Course>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing courses", root)
            emit(UiState.Error(root.message ?: "Failed to load courses"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val sessionsState: StateFlow<UiState<List<ClassSession>>> = repository.observeSessions(currentUserId)
        .map<List<ClassSession>, UiState<List<ClassSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing sessions", root)
            emit(UiState.Error(root.message ?: "Failed to load schedule"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val notesState: StateFlow<UiState<List<StudyNote>>> = repository.observeNotes(currentUserId)
        .map<List<StudyNote>, UiState<List<StudyNote>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing notes", root)
            emit(UiState.Error(root.message ?: "Failed to load notes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    init {
        viewModelScope.launch {
            repository.ensurePrefsExist(currentUserId, initialLanguage)
        }
        viewModelScope.launch {
            prefsState.collect { prefs ->
                if (prefs != null && (prefs.language == "fa" || prefs.language == "en")) {
                    _language.value = prefs.language
                }
            }
        }
    }

    fun toggleLanguage() {
        val next = if (_language.value == "fa") "en" else "fa"
        _language.value = next
        viewModelScope.launch {
            repository.saveLanguage(currentUserId, next, prefsState.value)
        }
    }

    fun setLanguage(lang: String) {
        val safe = if (lang == "en") "en" else "fa"
        _language.value = safe
        viewModelScope.launch {
            repository.saveLanguage(currentUserId, safe, prefsState.value)
        }
    }

    fun seedStarterCurriculum() {
        if (_isSeeding.value) return
        viewModelScope.launch {
            _isSeeding.value = true
            val result = repository.seedStarterCurriculum(currentUserId, prefsState.value)
            _isSeeding.value = false
            result.fold(
                onSuccess = { _events.emit(UiEvent.StarterLoaded) },
                onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to load starter pack")) },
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
            val result = repository.saveCourse(
                userId = currentUserId,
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
        }
    }

    fun updateCourseProgress(courseId: String, progress: Long) {
        viewModelScope.launch {
            val result = repository.updateCourseProgress(currentUserId, courseId, progress)
            result.onFailure {
                _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to update progress"))
            }
        }
    }

    fun deleteCourse(courseId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteCourse(currentUserId, courseId)
            result.fold(
                onSuccess = {
                    _events.emit(UiEvent.Deleted)
                    onDone()
                },
                onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to delete course")) },
            )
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
            val result = repository.saveSession(
                userId = currentUserId,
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
        }
    }

    fun deleteSession(sessionId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteSession(currentUserId, sessionId)
            result.fold(
                onSuccess = {
                    _events.emit(UiEvent.Deleted)
                    onDone()
                },
                onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to delete class")) },
            )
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
            val result = repository.saveNote(
                userId = currentUserId,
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
        }
    }

    fun toggleNotePinned(note: StudyNote) {
        viewModelScope.launch {
            val result = repository.toggleNotePinned(currentUserId, note.id, !note.pinned)
            result.onFailure {
                _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to update note"))
            }
        }
    }

    fun toggleNoteCompleted(note: StudyNote) {
        viewModelScope.launch {
            val result = repository.toggleNoteCompleted(currentUserId, note.id, !note.completed)
            result.onFailure {
                _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to update note"))
            }
        }
    }

    fun deleteNote(noteId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteNote(currentUserId, noteId)
            result.fold(
                onSuccess = {
                    _events.emit(UiEvent.Deleted)
                    onDone()
                },
                onFailure = { _events.emit(UiEvent.ShowError(it.localizedMessage ?: "Failed to delete note")) },
            )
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
