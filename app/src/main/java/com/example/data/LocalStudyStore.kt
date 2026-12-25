package com.example.data

import android.content.Context
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class LocalStudySnapshot(
    val prefs: UserPrefs = UserPrefs(
        id = "prefs",
        userId = "local",
        language = "fa",
        studentName = "",
        university = "دانشگاه آزاد اسلامی",
        seeded = false,
    ),
    val courses: List<Course> = emptyList(),
    val sessions: List<ClassSession> = emptyList(),
    val notes: List<StudyNote> = emptyList(),
    val appliedFormulaVersion: Int = 0,
)

/**
 * Lightweight, zero-dependency, atomic local JSON store for offline-first mode.
 * Keeps APK tiny and launches instantly on budget Android phones without login.
 */
class LocalStudyStore(context: Context) {
    private val file = File(context.applicationContext.filesDir, FILE_NAME)
    private val mutex = Mutex()

    private val _state = MutableStateFlow(LocalStudySnapshot())
    val state: StateFlow<LocalStudySnapshot> = _state.asStateFlow()

    suspend fun loadOrSeedDefault() = mutex.withLock {
        withContext(Dispatchers.IO) {
            val loaded = readFromDisk()
            if (loaded != null && (loaded.courses.isNotEmpty() || loaded.prefs.seeded)) {
                _state.value = loaded
            } else {
                val seeded = buildStarterSnapshot(loaded?.prefs?.language ?: "fa")
                writeToDisk(seeded)
                _state.value = seeded
            }
        }
    }

    suspend fun replaceAll(snapshot: LocalStudySnapshot) = mutex.withLock {
        withContext(Dispatchers.IO) {
            writeToDisk(snapshot)
            _state.value = snapshot
        }
    }

    suspend fun updateLanguage(language: String) = update { current ->
        val safeLang = if (language == "en") "en" else "fa"
        current.copy(
            prefs = current.prefs.copy(
                language = safeLang,
                updatedAt = Timestamp.now(),
            )
        )
    }

    suspend fun saveCourse(
        existingId: String?,
        titleFa: String,
        titleEn: String,
        professor: String,
        category: CourseCategory,
        credits: Long,
        colorHex: String,
        room: String,
        progressPercent: Long,
    ): Course {
        val id = existingId?.takeIf { it.isNotBlank() } ?: "c_${UUID.randomUUID().toString().take(12)}"
        val now = Timestamp.now()
        val cleanTitleFa = titleFa.ifBlank { titleEn }.trim().take(120)
        val cleanTitleEn = titleEn.trim().take(120)
        var savedCourse = Course()
        update { current ->
            val existing = current.courses.firstOrNull { it.id == id }
            savedCourse = Course(
                id = id,
                userId = "local",
                titleFa = cleanTitleFa,
                titleEn = cleanTitleEn,
                professor = professor.trim().take(120),
                category = category.code,
                credits = credits.coerceIn(1L, 6L),
                colorHex = colorHex.take(7),
                room = room.trim().take(80),
                progressPercent = progressPercent.coerceIn(0L, 100L),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            )
            val nextCourses = (current.courses.filterNot { it.id == id } + savedCourse)
                .sortedBy { it.titleFa }
            current.copy(courses = nextCourses)
        }
        return savedCourse
    }

    suspend fun updateCourseProgress(courseId: String, progressPercent: Long) = update { current ->
        val now = Timestamp.now()
        current.copy(
            courses = current.courses.map { c ->
                if (c.id == courseId) c.copy(progressPercent = progressPercent.coerceIn(0L, 100L), updatedAt = now) else c
            }
        )
    }

    suspend fun deleteCourse(courseId: String) = update { current ->
        current.copy(courses = current.courses.filterNot { it.id == courseId })
    }

    suspend fun saveSession(
        existingId: String?,
        course: Course,
        professor: String,
        dayOfWeek: Long,
        startMinutes: Long,
        endMinutes: Long,
        room: String,
        sessionType: SessionType,
    ) = update { current ->
        val id = existingId?.takeIf { it.isNotBlank() } ?: "s_${UUID.randomUUID().toString().take(12)}"
        val now = Timestamp.now()
        val safeStart = startMinutes.coerceIn(0L, 1439L)
        val safeEnd = endMinutes.coerceIn(safeStart + 1L, 1440L)
        val existing = current.sessions.firstOrNull { it.id == id }
        val session = ClassSession(
            id = id,
            userId = "local",
            courseId = course.id,
            courseTitleFa = course.titleFa,
            courseTitleEn = course.titleEn,
            professor = professor.trim().take(120),
            colorHex = course.colorHex,
            dayOfWeek = dayOfWeek.coerceIn(0L, 6L),
            startMinutes = safeStart,
            endMinutes = safeEnd,
            room = room.trim().take(80),
            sessionType = sessionType.code,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val next = (current.sessions.filterNot { it.id == id } + session)
            .sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes })
        current.copy(sessions = next)
    }

    suspend fun deleteSession(sessionId: String) = update { current ->
        current.copy(sessions = current.sessions.filterNot { it.id == sessionId })
    }

    suspend fun saveNote(
        existingId: String?,
        course: Course,
        titleFa: String,
        titleEn: String,
        bodyFa: String,
        bodyEn: String,
        noteType: NoteType,
        pinned: Boolean,
        completed: Boolean,
    ) = update { current ->
        val id = existingId?.takeIf { it.isNotBlank() } ?: "n_${UUID.randomUUID().toString().take(12)}"
        val now = Timestamp.now()
        val existing = current.notes.firstOrNull { it.id == id }
        val note = StudyNote(
            id = id,
            userId = "local",
            courseId = course.id,
            courseTitleFa = course.titleFa,
            courseTitleEn = course.titleEn,
            colorHex = course.colorHex,
            titleFa = titleFa.ifBlank { titleEn }.trim().take(150),
            titleEn = titleEn.trim().take(150),
            bodyFa = bodyFa.ifBlank { bodyEn }.trim().take(4000),
            bodyEn = bodyEn.trim().take(4000),
            noteType = noteType.code,
            pinned = pinned,
            completed = completed,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        val next = sortNotes(current.notes.filterNot { it.id == id } + note)
        current.copy(notes = next)
    }

    suspend fun toggleNotePinned(noteId: String) = update { current ->
        val now = Timestamp.now()
        current.copy(
            notes = sortNotes(
                current.notes.map { n ->
                    if (n.id == noteId) n.copy(pinned = !n.pinned, updatedAt = now) else n
                }
            )
        )
    }

    suspend fun toggleNoteCompleted(noteId: String) = update { current ->
        val now = Timestamp.now()
        current.copy(
            notes = sortNotes(
                current.notes.map { n ->
                    if (n.id == noteId) n.copy(completed = !n.completed, updatedAt = now) else n
                }
            )
        )
    }

    suspend fun deleteNote(noteId: String) = update { current ->
        current.copy(notes = current.notes.filterNot { it.id == noteId })
    }

    suspend fun appendStarterCurriculum() = update { current ->
        val starter = buildStarterSnapshot(current.prefs.language)
        val existingTitles = current.courses.map { it.titleFa.trim() }.toSet()
        val newCourses = starter.courses.filter { it.titleFa.trim() !in existingTitles }
        val allCourses = (current.courses + newCourses).sortedBy { it.titleFa }
        val courseByTitle = allCourses.associateBy { it.titleFa.trim() }

        val remappedSessions = starter.sessions.mapNotNull { s ->
            val targetCourse = courseByTitle[s.courseTitleFa.trim()] ?: return@mapNotNull null
            val dup = current.sessions.any {
                it.courseId == targetCourse.id &&
                    it.dayOfWeek == s.dayOfWeek &&
                    it.startMinutes == s.startMinutes
            }
            if (dup) null else s.copy(id = "s_${UUID.randomUUID().toString().take(12)}", courseId = targetCourse.id)
        }

        val existingNoteTitles = current.notes.map { it.titleFa.trim() }.toSet()
        val remappedNotes = starter.notes.mapNotNull { n ->
            if (n.titleFa.trim() in existingNoteTitles) return@mapNotNull null
            val targetCourse = courseByTitle[n.courseTitleFa.trim()] ?: return@mapNotNull null
            n.copy(id = "n_${UUID.randomUUID().toString().take(12)}", courseId = targetCourse.id)
        }

        current.copy(
            prefs = current.prefs.copy(seeded = true, updatedAt = Timestamp.now()),
            courses = allCourses,
            sessions = (current.sessions + remappedSessions).sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes }),
            notes = sortNotes(current.notes + remappedNotes),
        )
    }

    /**
     * Merges new formula/tip items without duplicating existing titles.
     * Returns the count of newly added notes.
     */
    suspend fun mergeFormulaUpdates(
        items: List<FormulaUpdateItem>,
        newVersion: Int? = null,
    ): Int {
        var addedCount = 0
        update { current ->
            val now = Timestamp.now()
            val existingTitles = current.notes.map { it.titleFa.trim().lowercase() }.toMutableSet()
            val fallbackCourse = current.courses.firstOrNull()
            val toAdd = mutableListOf<StudyNote>()

            items.forEach { item ->
                val key = item.titleFa.trim().lowercase()
                if (key.isEmpty() || key in existingTitles) return@forEach
                val targetCourse = current.courses.firstOrNull {
                    it.titleFa.contains(item.courseKeywordFa) ||
                        it.titleEn.contains(item.courseKeywordEn, ignoreCase = true)
                } ?: fallbackCourse ?: return@forEach

                existingTitles.add(key)
                toAdd.add(
                    StudyNote(
                        id = "n_${UUID.randomUUID().toString().take(12)}",
                        userId = "local",
                        courseId = targetCourse.id,
                        courseTitleFa = targetCourse.titleFa,
                        courseTitleEn = targetCourse.titleEn,
                        colorHex = targetCourse.colorHex,
                        titleFa = item.titleFa.take(150),
                        titleEn = item.titleEn.take(150),
                        bodyFa = item.bodyFa.take(4000),
                        bodyEn = item.bodyEn.take(4000),
                        noteType = item.noteType.code,
                        pinned = item.pinned,
                        completed = false,
                        createdAt = now,
                        updatedAt = now,
                    )
                )
            }
            addedCount = toAdd.size
            current.copy(
                notes = sortNotes(current.notes + toAdd),
                appliedFormulaVersion = maxOf(current.appliedFormulaVersion, newVersion ?: current.appliedFormulaVersion),
            )
        }
        return addedCount
    }

    private suspend fun update(transform: (LocalStudySnapshot) -> LocalStudySnapshot) = mutex.withLock {
        withContext(Dispatchers.IO) {
            val next = transform(_state.value)
            writeToDisk(next)
            _state.value = next
        }
    }

    private fun sortNotes(list: List<StudyNote>): List<StudyNote> =
        list.sortedWith(
            compareByDescending<StudyNote> { it.pinned }
                .thenBy { it.completed }
                .thenByDescending { it.updatedAt?.seconds ?: 0L }
        )

    private fun buildStarterSnapshot(lang: String): LocalStudySnapshot {
        val now = Timestamp.now()
        val courseIdByKey = mutableMapOf<String, String>()
        val courseByKey = mutableMapOf<String, Course>()

        val courses = StarterCurriculum.courses.map { seed ->
            val id = "c_${seed.key}"
            val c = Course(
                id = id,
                userId = "local",
                titleFa = seed.titleFa,
                titleEn = seed.titleEn,
                professor = seed.professor,
                category = seed.category.code,
                credits = seed.credits,
                colorHex = seed.colorHex,
                room = seed.room,
                progressPercent = seed.progressPercent,
                createdAt = now,
                updatedAt = now,
            )
            courseIdByKey[seed.key] = id
            courseByKey[seed.key] = c
            c
        }.sortedBy { it.titleFa }

        val sessions = StarterCurriculum.sessions.mapIndexedNotNull { idx, s ->
            val c = courseByKey[s.courseKey] ?: return@mapIndexedNotNull null
            ClassSession(
                id = "s_$idx",
                userId = "local",
                courseId = c.id,
                courseTitleFa = c.titleFa,
                courseTitleEn = c.titleEn,
                professor = c.professor,
                colorHex = c.colorHex,
                dayOfWeek = s.dayOfWeek,
                startMinutes = s.startMinutes,
                endMinutes = s.endMinutes,
                room = s.room,
                sessionType = s.sessionType.code,
                createdAt = now,
                updatedAt = now,
            )
        }.sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes })

        val notes = StarterCurriculum.notes.mapIndexedNotNull { idx, n ->
            val c = courseByKey[n.courseKey] ?: return@mapIndexedNotNull null
            StudyNote(
                id = "n_$idx",
                userId = "local",
                courseId = c.id,
                courseTitleFa = c.titleFa,
                courseTitleEn = c.titleEn,
                colorHex = c.colorHex,
                titleFa = n.titleFa,
                titleEn = n.titleEn,
                bodyFa = n.bodyFa,
                bodyEn = n.bodyEn,
                noteType = n.noteType.code,
                pinned = n.pinned,
                completed = n.completed,
                createdAt = now,
                updatedAt = now,
            )
        }

        return LocalStudySnapshot(
            prefs = UserPrefs(
                id = "prefs",
                userId = "local",
                language = if (lang == "en") "en" else "fa",
                studentName = "",
                university = "دانشگاه آزاد اسلامی",
                seeded = true,
                createdAt = now,
                updatedAt = now,
            ),
            courses = courses,
            sessions = sessions,
            notes = sortNotes(notes),
            appliedFormulaVersion = 0,
        )
    }

    private fun writeToDisk(snapshot: LocalStudySnapshot) {
        val root = JSONObject().apply {
            put("appliedFormulaVersion", snapshot.appliedFormulaVersion)
            put(
                "prefs",
                JSONObject().apply {
                    put("language", snapshot.prefs.language)
                    put("studentName", snapshot.prefs.studentName)
                    put("university", snapshot.prefs.university)
                    put("seeded", snapshot.prefs.seeded)
                    put("updatedAtSec", snapshot.prefs.updatedAt?.seconds ?: 0L)
                }
            )
            put(
                "courses",
                JSONArray().apply {
                    snapshot.courses.forEach { c ->
                        put(
                            JSONObject().apply {
                                put("id", c.id)
                                put("titleFa", c.titleFa)
                                put("titleEn", c.titleEn)
                                put("professor", c.professor)
                                put("category", c.category)
                                put("credits", c.credits)
                                put("colorHex", c.colorHex)
                                put("room", c.room)
                                put("progressPercent", c.progressPercent)
                                put("createdAtSec", c.createdAt?.seconds ?: 0L)
                                put("updatedAtSec", c.updatedAt?.seconds ?: 0L)
                            }
                        )
                    }
                }
            )
            put(
                "sessions",
                JSONArray().apply {
                    snapshot.sessions.forEach { s ->
                        put(
                            JSONObject().apply {
                                put("id", s.id)
                                put("courseId", s.courseId)
                                put("courseTitleFa", s.courseTitleFa)
                                put("courseTitleEn", s.courseTitleEn)
                                put("professor", s.professor)
                                put("colorHex", s.colorHex)
                                put("dayOfWeek", s.dayOfWeek)
                                put("startMinutes", s.startMinutes)
                                put("endMinutes", s.endMinutes)
                                put("room", s.room)
                                put("sessionType", s.sessionType)
                                put("createdAtSec", s.createdAt?.seconds ?: 0L)
                                put("updatedAtSec", s.updatedAt?.seconds ?: 0L)
                            }
                        )
                    }
                }
            )
            put(
                "notes",
                JSONArray().apply {
                    snapshot.notes.forEach { n ->
                        put(
                            JSONObject().apply {
                                put("id", n.id)
                                put("courseId", n.courseId)
                                put("courseTitleFa", n.courseTitleFa)
                                put("courseTitleEn", n.courseTitleEn)
                                put("colorHex", n.colorHex)
                                put("titleFa", n.titleFa)
                                put("titleEn", n.titleEn)
                                put("bodyFa", n.bodyFa)
                                put("bodyEn", n.bodyEn)
                                put("noteType", n.noteType)
                                put("pinned", n.pinned)
                                put("completed", n.completed)
                                put("createdAtSec", n.createdAt?.seconds ?: 0L)
                                put("updatedAtSec", n.updatedAt?.seconds ?: 0L)
                            }
                        )
                    }
                }
            )
        }
        val tmp = File(file.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(root.toString(), Charsets.UTF_8)
        tmp.renameTo(file)
    }

    private fun readFromDisk(): LocalStudySnapshot? = try {
        if (!file.exists()) return null
        val root = JSONObject(file.readText(Charsets.UTF_8))
        val pObj = root.optJSONObject("prefs")
        val prefs = UserPrefs(
            id = "prefs",
            userId = "local",
            language = pObj?.optString("language", "fa") ?: "fa",
            studentName = pObj?.optString("studentName", "") ?: "",
            university = pObj?.optString("university", "دانشگاه آزاد اسلامی") ?: "دانشگاه آزاد اسلامی",
            seeded = pObj?.optBoolean("seeded", false) ?: false,
            updatedAt = Timestamp(pObj?.optLong("updatedAtSec", 0L) ?: 0L, 0),
        )
        val coursesArr = root.optJSONArray("courses") ?: JSONArray()
        val courses = (0 until coursesArr.length()).map { i ->
            val o = coursesArr.getJSONObject(i)
            Course(
                id = o.optString("id"),
                userId = "local",
                titleFa = o.optString("titleFa"),
                titleEn = o.optString("titleEn"),
                professor = o.optString("professor"),
                category = o.optString("category", CourseCategory.MAJOR.code),
                credits = o.optLong("credits", 3L),
                colorHex = o.optString("colorHex", "#0E6B6B"),
                room = o.optString("room"),
                progressPercent = o.optLong("progressPercent", 0L),
                createdAt = Timestamp(o.optLong("createdAtSec", 0L), 0),
                updatedAt = Timestamp(o.optLong("updatedAtSec", 0L), 0),
            )
        }
        val sessionsArr = root.optJSONArray("sessions") ?: JSONArray()
        val sessions = (0 until sessionsArr.length()).map { i ->
            val o = sessionsArr.getJSONObject(i)
            ClassSession(
                id = o.optString("id"),
                userId = "local",
                courseId = o.optString("courseId"),
                courseTitleFa = o.optString("courseTitleFa"),
                courseTitleEn = o.optString("courseTitleEn"),
                professor = o.optString("professor"),
                colorHex = o.optString("colorHex", "#0E6B6B"),
                dayOfWeek = o.optLong("dayOfWeek", 0L),
                startMinutes = o.optLong("startMinutes", 480L),
                endMinutes = o.optLong("endMinutes", 600L),
                room = o.optString("room"),
                sessionType = o.optString("sessionType", SessionType.THEORY.code),
                createdAt = Timestamp(o.optLong("createdAtSec", 0L), 0),
                updatedAt = Timestamp(o.optLong("updatedAtSec", 0L), 0),
            )
        }
        val notesArr = root.optJSONArray("notes") ?: JSONArray()
        val notes = (0 until notesArr.length()).map { i ->
            val o = notesArr.getJSONObject(i)
            StudyNote(
                id = o.optString("id"),
                userId = "local",
                courseId = o.optString("courseId"),
                courseTitleFa = o.optString("courseTitleFa"),
                courseTitleEn = o.optString("courseTitleEn"),
                colorHex = o.optString("colorHex", "#0E6B6B"),
                titleFa = o.optString("titleFa"),
                titleEn = o.optString("titleEn"),
                bodyFa = o.optString("bodyFa"),
                bodyEn = o.optString("bodyEn"),
                noteType = o.optString("noteType", NoteType.LECTURE.code),
                pinned = o.optBoolean("pinned", false),
                completed = o.optBoolean("completed", false),
                createdAt = Timestamp(o.optLong("createdAtSec", 0L), 0),
                updatedAt = Timestamp(o.optLong("updatedAtSec", 0L), 0),
            )
        }
        LocalStudySnapshot(
            prefs = prefs,
            courses = courses,
            sessions = sessions,
            notes = sortNotes(notes),
            appliedFormulaVersion = root.optInt("appliedFormulaVersion", 0),
        )
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val FILE_NAME = "mohsen_study_v2.json"
    }
}
