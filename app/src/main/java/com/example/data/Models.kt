package com.example.data

import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AdminAccent
import com.example.ui.theme.AdminDeep
import com.example.ui.theme.AdminPrimary
import com.example.ui.theme.AdminSoft
import com.example.ui.theme.ParentAccent
import com.example.ui.theme.ParentDeep
import com.example.ui.theme.ParentPrimary
import com.example.ui.theme.ParentSoft
import com.example.ui.theme.StudentAccent
import com.example.ui.theme.StudentDeep
import com.example.ui.theme.StudentPrimary
import com.example.ui.theme.StudentSoft
import com.example.ui.theme.SubAdminAccent
import com.example.ui.theme.SubAdminDeep
import com.example.ui.theme.SubAdminPrimary
import com.example.ui.theme.SubAdminSoft
import com.example.ui.theme.TeacherAccent
import com.example.ui.theme.TeacherDeep
import com.example.ui.theme.TeacherPrimary
import com.example.ui.theme.TeacherSoft
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(
    val displayName: String,
    val shortLabel: String,
    val tagline: String,
    val primaryColor: Color,
    val deepColor: Color,
    val accentColor: Color,
    val softColor: Color,
    val selfSignupAllowed: Boolean
) {
    ADMIN(
        displayName = "Admin Panel",
        shortLabel = "Admin",
        tagline = "Full Campus Governance & Analytics",
        primaryColor = AdminPrimary,
        deepColor = AdminDeep,
        accentColor = AdminAccent,
        softColor = AdminSoft,
        selfSignupAllowed = false
    ),
    SUBADMIN(
        displayName = "Sub-Admin Panel",
        shortLabel = "Sub-Admin",
        tagline = "Operations, Rosters & Schedules",
        primaryColor = SubAdminPrimary,
        deepColor = SubAdminDeep,
        accentColor = SubAdminAccent,
        softColor = SubAdminSoft,
        selfSignupAllowed = false
    ),
    TEACHER(
        displayName = "Teacher Panel",
        shortLabel = "Teacher",
        tagline = "Classes, Attendance & Grading",
        primaryColor = TeacherPrimary,
        deepColor = TeacherDeep,
        accentColor = TeacherAccent,
        softColor = TeacherSoft,
        selfSignupAllowed = true
    ),
    STUDENT(
        displayName = "Student Panel",
        shortLabel = "Student",
        tagline = "Courses, Tasks & AI Tutor",
        primaryColor = StudentPrimary,
        deepColor = StudentDeep,
        accentColor = StudentAccent,
        softColor = StudentSoft,
        selfSignupAllowed = true
    ),
    PARENT(
        displayName = "Parent Panel",
        shortLabel = "Parent",
        tagline = "Progress, Attendance & Updates",
        primaryColor = ParentPrimary,
        deepColor = ParentDeep,
        accentColor = ParentAccent,
        softColor = ParentSoft,
        selfSignupAllowed = true
    );

    companion object {
        val publicRoles: List<UserRole> = listOf(TEACHER, STUDENT, PARENT)
        fun safeParse(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDENT
    }
}

enum class RecordCategory(val label: String) {
    NOTICE("Notice"),
    ASSIGNMENT("Assignment"),
    ATTENDANCE("Attendance"),
    GRADE("Grade"),
    SCHEDULE("Schedule"),
    MESSAGE("Message"),
    STUDENT_NOTE("Study Note"),
    POLICY("Policy");

    companion object {
        fun safeParse(raw: String?): RecordCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NOTICE
    }
}

enum class RecordStatus(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    PENDING("Pending"),
    URGENT("Urgent");

    companion object {
        fun safeParse(raw: String?): RecordStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

enum class AiMode(val label: String) {
    SEARCH("Web Search"),
    THINK("Deep Think");

    companion object {
        fun safeParse(raw: String?): AiMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SEARCH
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val username: String = "",
    val role: String = UserRole.STUDENT.name,
    val detail: String = "",
    val email: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.safeParse(role)
}

@Keep
@IgnoreExtraProperties
data class CampusRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = UserRole.STUDENT.name,
    val category: String = RecordCategory.NOTICE.name,
    val title: String = "",
    val subtitle: String = "",
    val status: String = RecordStatus.ACTIVE.name,
    val score: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRole(): UserRole = UserRole.safeParse(role)
    fun resolvedCategory(): RecordCategory = RecordCategory.safeParse(category)
    fun resolvedStatus(): RecordStatus = RecordStatus.safeParse(status)
}

@Keep
@IgnoreExtraProperties
data class AiHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = AiMode.SEARCH.name,
    val prompt: String = "",
    val response: String = "",
    val role: String = UserRole.STUDENT.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMode(): AiMode = AiMode.safeParse(mode)
}

data class GroundingSource(
    val title: String,
    val url: String
)

data class AuthSession(
    val fullName: String,
    val username: String,
    val role: UserRole,
    val detail: String = "",
    val firebaseUid: String? = null,
    val isGoogleSynced: Boolean = false
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
