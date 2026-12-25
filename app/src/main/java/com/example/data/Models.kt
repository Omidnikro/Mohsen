package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

enum class CourseCategory(val code: String) {
    MAJOR("MAJOR"),
    BASIC("BASIC"),
    GENERAL("GENERAL");

    companion object {
        fun fromCode(raw: String): CourseCategory =
            entries.firstOrNull { it.code == raw } ?: MAJOR
    }
}

enum class SessionType(val code: String) {
    THEORY("THEORY"),
    PRACTICAL("PRACTICAL"),
    ONLINE("ONLINE");

    companion object {
        fun fromCode(raw: String): SessionType =
            entries.firstOrNull { it.code == raw } ?: THEORY
    }
}

enum class NoteType(val code: String) {
    LECTURE("LECTURE"),
    TIP("TIP"),
    FORMULA("FORMULA"),
    TASK("TASK");

    companion object {
        fun fromCode(raw: String): NoteType =
            entries.firstOrNull { it.code == raw } ?: LECTURE
    }
}

@Keep
@IgnoreExtraProperties
data class UserPrefs(
    @DocumentId val id: String = "",
    val userId: String = "",
    val language: String = "fa",
    val studentName: String = "",
    val university: String = "",
    val seeded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titleFa: String = "",
    val titleEn: String = "",
    val professor: String = "",
    val category: String = CourseCategory.MAJOR.code,
    val credits: Long = 3L,
    val colorHex: String = "#0E6B6B",
    val room: String = "",
    val progressPercent: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun displayTitle(isPersian: Boolean): String =
        if (isPersian) titleFa.ifBlank { titleEn } else titleEn.ifBlank { titleFa }
}

@Keep
@IgnoreExtraProperties
data class ClassSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitleFa: String = "",
    val courseTitleEn: String = "",
    val professor: String = "",
    val colorHex: String = "#0E6B6B",
    val dayOfWeek: Long = 0L, // 0 = Saturday ... 6 = Friday
    val startMinutes: Long = 480L,
    val endMinutes: Long = 600L,
    val room: String = "",
    val sessionType: String = SessionType.THEORY.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun displayCourseTitle(isPersian: Boolean): String =
        if (isPersian) courseTitleFa.ifBlank { courseTitleEn } else courseTitleEn.ifBlank { courseTitleFa }
}

@Keep
@IgnoreExtraProperties
data class StudyNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitleFa: String = "",
    val courseTitleEn: String = "",
    val colorHex: String = "#0E6B6B",
    val titleFa: String = "",
    val titleEn: String = "",
    val bodyFa: String = "",
    val bodyEn: String = "",
    val noteType: String = NoteType.LECTURE.code,
    val pinned: Boolean = false,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun displayTitle(isPersian: Boolean): String =
        if (isPersian) titleFa.ifBlank { titleEn } else titleEn.ifBlank { titleFa }

    fun displayBody(isPersian: Boolean): String =
        if (isPersian) bodyFa.ifBlank { bodyEn } else bodyEn.ifBlank { bodyFa }

    fun displayCourseTitle(isPersian: Boolean): String =
        if (isPersian) courseTitleFa.ifBlank { courseTitleEn } else courseTitleEn.ifBlank { courseTitleFa }
}

fun formatTimeMinutes(minutes: Long, isPersian: Boolean): String {
    val safe = minutes.coerceIn(0L, 1440L).toInt()
    val h = safe / 60
    val m = safe % 60
    val raw = String.format(java.util.Locale.US, "%02d:%02d", h, m)
    return if (isPersian) raw.toPersianDigits() else raw
}

fun String.toPersianDigits(): String {
    val map = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(length)
    for (ch in this) {
        if (ch in '0'..'9') sb.append(map[ch - '0']) else sb.append(ch)
    }
    return sb.toString()
}

fun formatNumber(value: Number, isPersian: Boolean): String =
    if (isPersian) value.toString().toPersianDigits() else value.toString()

/**
 * Returns today's day index aligned with Iranian university week:
 * 0 = Saturday, 1 = Sunday, 2 = Monday, 3 = Tuesday, 4 = Wednesday, 5 = Thursday, 6 = Friday
 */
fun currentPersianDayIndex(): Int {
    val cal = Calendar.getInstance()
    return when (cal.get(Calendar.DAY_OF_WEEK)) {
        Calendar.SATURDAY -> 0
        Calendar.SUNDAY -> 1
        Calendar.MONDAY -> 2
        Calendar.TUESDAY -> 3
        Calendar.WEDNESDAY -> 4
        Calendar.THURSDAY -> 5
        Calendar.FRIDAY -> 6
        else -> 0
    }
}
