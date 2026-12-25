package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    // --- Real-time Streams ---

    fun observePrefs(userId: String): Flow<UserPrefs?> = flow {
        val path = "users/$userId/profile/prefs"
        emitAll(
            userDoc(userId).collection("profile").document("prefs")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserPrefs::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeCourses(userId: String): Flow<List<Course>> = flow {
        val path = "users/$userId/courses"
        emitAll(
            userDoc(userId).collection("courses")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.titleFa }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<ClassSession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            userDoc(userId).collection("sessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClassSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<ClassSession> { it.dayOfWeek }.thenBy { it.startMinutes })
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeNotes(userId: String): Flow<List<StudyNote>> = flow {
        val path = "users/$userId/notes"
        emitAll(
            userDoc(userId).collection("notes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StudyNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<StudyNote> { it.pinned }
                                .thenBy { it.completed }
                                .thenByDescending { it.updatedAt?.seconds ?: 0L }
                        )
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- User Prefs ---

    suspend fun saveLanguage(userId: String, language: String, existingPrefs: UserPrefs?): Result<Unit> {
        val safeLang = if (language == "en") "en" else "fa"
        val docRef = userDoc(userId).collection("profile").document("prefs")
        return runSafeWrite(OperationType.WRITE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            if (existingPrefs == null) {
                val payload = mapOf(
                    "userId" to uid,
                    "language" to safeLang,
                    "studentName" to (auth.currentUser?.displayName?.take(100) ?: ""),
                    "university" to "دانشگاه آزاد اسلامی",
                    "seeded" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "language" to safeLang,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    suspend fun ensurePrefsExist(userId: String, defaultLang: String = "fa"): Result<Unit> {
        val docRef = userDoc(userId).collection("profile").document("prefs")
        return runSafeWrite(OperationType.CREATE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "language" to (if (defaultLang == "en") "en" else "fa"),
                    "studentName" to (auth.currentUser?.displayName?.take(100) ?: ""),
                    "university" to "دانشگاه آزاد اسلامی",
                    "seeded" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
        }
    }

    // --- Courses ---

    suspend fun saveCourse(
        userId: String,
        existingId: String?,
        titleFa: String,
        titleEn: String,
        professor: String,
        category: CourseCategory,
        credits: Long,
        colorHex: String,
        room: String,
        progressPercent: Long,
    ): Result<Unit> {
        val cleanTitleFa = titleFa.trim().take(120)
        val cleanTitleEn = titleEn.trim().take(120)
        val cleanProf = professor.trim().take(120)
        val cleanRoom = room.trim().take(80)
        val safeCredits = credits.coerceIn(1L, 6L)
        val safeProgress = progressPercent.coerceIn(0L, 100L)
        val safeColor = normalizeHex(colorHex)

        val col = userDoc(userId).collection("courses")
        val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
        val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE

        return runSafeWrite(op, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            require(cleanTitleFa.isNotEmpty()) { "Course title is required" }
            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "titleFa" to cleanTitleFa,
                        "titleEn" to cleanTitleEn,
                        "professor" to cleanProf,
                        "category" to category.code,
                        "credits" to safeCredits,
                        "colorHex" to safeColor,
                        "room" to cleanRoom,
                        "progressPercent" to safeProgress,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "titleFa" to cleanTitleFa,
                        "titleEn" to cleanTitleEn,
                        "professor" to cleanProf,
                        "category" to category.code,
                        "credits" to safeCredits,
                        "colorHex" to safeColor,
                        "room" to cleanRoom,
                        "progressPercent" to safeProgress,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    suspend fun updateCourseProgress(userId: String, courseId: String, progressPercent: Long): Result<Unit> {
        val docRef = userDoc(userId).collection("courses").document(courseId)
        return runSafeWrite(OperationType.UPDATE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            require(courseId.isNotBlank())
            docRef.update(
                mapOf(
                    "progressPercent" to progressPercent.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }
    }

    suspend fun deleteCourse(userId: String, courseId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("courses").document(courseId)
        return runSafeWrite(OperationType.DELETE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            require(courseId.isNotBlank())
            docRef.delete().await()
        }
    }

    // --- Class Sessions ---

    suspend fun saveSession(
        userId: String,
        existingId: String?,
        course: Course,
        professor: String,
        dayOfWeek: Long,
        startMinutes: Long,
        endMinutes: Long,
        room: String,
        sessionType: SessionType,
    ): Result<Unit> {
        val safeDay = dayOfWeek.coerceIn(0L, 6L)
        val safeStart = startMinutes.coerceIn(0L, 1439L)
        val safeEnd = endMinutes.coerceIn(safeStart + 1L, 1440L)
        val cleanProf = professor.trim().take(120)
        val cleanRoom = room.trim().take(80)
        val safeColor = normalizeHex(course.colorHex)

        val col = userDoc(userId).collection("sessions")
        val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
        val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE

        return runSafeWrite(op, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            require(course.id.isNotBlank() && course.titleFa.isNotBlank())
            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id.take(128),
                        "courseTitleFa" to course.titleFa.take(120),
                        "courseTitleEn" to course.titleEn.take(120),
                        "professor" to cleanProf,
                        "colorHex" to safeColor,
                        "dayOfWeek" to safeDay,
                        "startMinutes" to safeStart,
                        "endMinutes" to safeEnd,
                        "room" to cleanRoom,
                        "sessionType" to sessionType.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "courseId" to course.id.take(128),
                        "courseTitleFa" to course.titleFa.take(120),
                        "courseTitleEn" to course.titleEn.take(120),
                        "professor" to cleanProf,
                        "colorHex" to safeColor,
                        "dayOfWeek" to safeDay,
                        "startMinutes" to safeStart,
                        "endMinutes" to safeEnd,
                        "room" to cleanRoom,
                        "sessionType" to sessionType.code,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("sessions").document(sessionId)
        return runSafeWrite(OperationType.DELETE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            require(sessionId.isNotBlank())
            docRef.delete().await()
        }
    }

    // --- Study Notes ---

    suspend fun saveNote(
        userId: String,
        existingId: String?,
        course: Course,
        titleFa: String,
        titleEn: String,
        bodyFa: String,
        bodyEn: String,
        noteType: NoteType,
        pinned: Boolean,
        completed: Boolean,
    ): Result<Unit> {
        val cleanTitleFa = titleFa.trim().take(150)
        val cleanTitleEn = titleEn.trim().take(150)
        val cleanBodyFa = bodyFa.trim().take(4000)
        val cleanBodyEn = bodyEn.trim().take(4000)
        val safeColor = normalizeHex(course.colorHex)

        val col = userDoc(userId).collection("notes")
        val docRef = if (existingId.isNullOrBlank()) col.document() else col.document(existingId)
        val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE

        return runSafeWrite(op, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            require(cleanTitleFa.isNotEmpty() && cleanBodyFa.isNotEmpty())
            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "courseId" to course.id.take(128),
                        "courseTitleFa" to course.titleFa.take(120),
                        "courseTitleEn" to course.titleEn.take(120),
                        "colorHex" to safeColor,
                        "titleFa" to cleanTitleFa,
                        "titleEn" to cleanTitleEn,
                        "bodyFa" to cleanBodyFa,
                        "bodyEn" to cleanBodyEn,
                        "noteType" to noteType.code,
                        "pinned" to pinned,
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "courseId" to course.id.take(128),
                        "courseTitleFa" to course.titleFa.take(120),
                        "courseTitleEn" to course.titleEn.take(120),
                        "colorHex" to safeColor,
                        "titleFa" to cleanTitleFa,
                        "titleEn" to cleanTitleEn,
                        "bodyFa" to cleanBodyFa,
                        "bodyEn" to cleanBodyEn,
                        "noteType" to noteType.code,
                        "pinned" to pinned,
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    suspend fun toggleNotePinned(userId: String, noteId: String, pinned: Boolean): Result<Unit> {
        val docRef = userDoc(userId).collection("notes").document(noteId)
        return runSafeWrite(OperationType.UPDATE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            docRef.update(
                mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun toggleNoteCompleted(userId: String, noteId: String, completed: Boolean): Result<Unit> {
        val docRef = userDoc(userId).collection("notes").document(noteId)
        return runSafeWrite(OperationType.UPDATE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            docRef.update(
                mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }
    }

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("notes").document(noteId)
        return runSafeWrite(OperationType.DELETE, docRef.path) {
            val uid = requireUserId()
            check(uid == userId)
            docRef.delete().await()
        }
    }

    // --- Seed Term 1 Azad University Accounting Starter Curriculum ---

    suspend fun seedStarterCurriculum(userId: String, existingPrefs: UserPrefs?): Result<Unit> {
        val batchPath = "users/$userId/batch_seed"
        return runSafeWrite(OperationType.WRITE, batchPath) {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            val root = userDoc(uid)
            val courseIdByKey = mutableMapOf<String, String>()
            val courseByKey = mutableMapOf<String, SeedCourse>()

            StarterCurriculum.courses.forEach { seed ->
                val ref = root.collection("courses").document()
                courseIdByKey[seed.key] = ref.id
                courseByKey[seed.key] = seed
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "titleFa" to seed.titleFa,
                        "titleEn" to seed.titleEn,
                        "professor" to seed.professor,
                        "category" to seed.category.code,
                        "credits" to seed.credits,
                        "colorHex" to seed.colorHex,
                        "room" to seed.room,
                        "progressPercent" to seed.progressPercent,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            StarterCurriculum.sessions.forEach { s ->
                val courseId = courseIdByKey[s.courseKey] ?: return@forEach
                val course = courseByKey[s.courseKey] ?: return@forEach
                val ref = root.collection("sessions").document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "courseId" to courseId,
                        "courseTitleFa" to course.titleFa,
                        "courseTitleEn" to course.titleEn,
                        "professor" to course.professor,
                        "colorHex" to course.colorHex,
                        "dayOfWeek" to s.dayOfWeek,
                        "startMinutes" to s.startMinutes,
                        "endMinutes" to s.endMinutes,
                        "room" to s.room,
                        "sessionType" to s.sessionType.code,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            StarterCurriculum.notes.forEach { n ->
                val courseId = courseIdByKey[n.courseKey] ?: return@forEach
                val course = courseByKey[n.courseKey] ?: return@forEach
                val ref = root.collection("notes").document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "courseId" to courseId,
                        "courseTitleFa" to course.titleFa,
                        "courseTitleEn" to course.titleEn,
                        "colorHex" to course.colorHex,
                        "titleFa" to n.titleFa,
                        "titleEn" to n.titleEn,
                        "bodyFa" to n.bodyFa,
                        "bodyEn" to n.bodyEn,
                        "noteType" to n.noteType.code,
                        "pinned" to n.pinned,
                        "completed" to n.completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            val prefsRef = root.collection("profile").document("prefs")
            if (existingPrefs == null) {
                batch.set(
                    prefsRef,
                    mapOf(
                        "userId" to uid,
                        "language" to "fa",
                        "studentName" to (auth.currentUser?.displayName?.take(100) ?: ""),
                        "university" to "دانشگاه آزاد اسلامی",
                        "seeded" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.update(
                    prefsRef,
                    mapOf(
                        "seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            batch.commit().await()
        }
    }

    private suspend fun runSafeWrite(
        op: OperationType,
        path: String,
        block: suspend () -> Unit,
    ): Result<Unit> = try {
        block()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    private fun normalizeHex(hex: String): String {
        val trimmed = hex.trim()
        return if (Regex("^#[0-9A-Fa-f]{6}$").matches(trimmed)) trimmed else "#0E6B6B"
    }
}
