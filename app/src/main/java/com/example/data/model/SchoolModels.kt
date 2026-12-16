package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage {
    EN,
    HI;

    companion object {
        fun safeValueOf(raw: String?): AppLanguage =
            entries.firstOrNull { it.name == raw } ?: EN
    }
}

enum class UserRole {
    SUPER_ADMIN,
    TEACHER,
    PARENT,
    RECEPTION_STAFF;

    val canManageRoles: Boolean
        get() = this == SUPER_ADMIN

    val canViewAllStudents: Boolean
        get() = this == SUPER_ADMIN || this == TEACHER || this == RECEPTION_STAFF

    val canCreateOrEditStudents: Boolean
        get() = this == SUPER_ADMIN || this == RECEPTION_STAFF

    val canDeleteStudents: Boolean
        get() = this == SUPER_ADMIN

    val canViewTeachers: Boolean
        get() = this == SUPER_ADMIN || this == TEACHER || this == RECEPTION_STAFF

    val canManageTeachers: Boolean
        get() = this == SUPER_ADMIN

    val canEditSettings: Boolean
        get() = this == SUPER_ADMIN

    val isStaff: Boolean
        get() = this != PARENT

    companion object {
        fun safeValueOf(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: PARENT
    }
}

enum class RecordStatus {
    ACTIVE,
    INACTIVE;

    companion object {
        fun safeValueOf(raw: String?): RecordStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class Gender {
    MALE,
    FEMALE,
    OTHER;

    companion object {
        fun safeValueOf(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class TeacherAttendanceStatus {
    PRESENT,
    ABSENT,
    ON_LEAVE;

    companion object {
        fun safeValueOf(raw: String?): TeacherAttendanceStatus =
            entries.firstOrNull { it.name == raw } ?: PRESENT
    }
}

enum class SchoolClass(val label: String) {
    NURSERY("Nursery"),
    LKG("LKG"),
    UKG("UKG"),
    CLASS_1("Class 1"),
    CLASS_2("Class 2"),
    CLASS_3("Class 3"),
    CLASS_4("Class 4"),
    CLASS_5("Class 5"),
    CLASS_6("Class 6"),
    CLASS_7("Class 7"),
    CLASS_8("Class 8");

    companion object {
        val allLabels: List<String> = entries.map { it.label }
        fun isValid(label: String): Boolean = entries.any { it.label == label }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = UserRole.PARENT.name,
    val status: String = RecordStatus.ACTIVE.name,
    val phone: String? = null,
    val linkedStudentIds: List<String> = emptyList(),
    val preferredLanguage: String = AppLanguage.EN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roleEnum: UserRole get() = UserRole.safeValueOf(role)
    val statusEnum: RecordStatus get() = RecordStatus.safeValueOf(status)
    val languageEnum: AppLanguage get() = AppLanguage.safeValueOf(preferredLanguage)
}

@Keep
@IgnoreExtraProperties
data class Student(
    @DocumentId val id: String = "",
    val admissionNumber: String = "",
    val name: String = "",
    val fatherName: String = "",
    val motherName: String = "",
    val dob: String = "",
    val gender: String = Gender.MALE.name,
    val className: String = SchoolClass.NURSERY.label,
    val section: String = "A",
    val rollNumber: String = "",
    val parentMobile: String = "",
    val parentEmail: String? = null,
    val address: String = "",
    val photoUri: String? = null,
    val admissionDate: String = "",
    val status: String = RecordStatus.ACTIVE.name,
    val parentUids: List<String> = emptyList(),
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val genderEnum: Gender get() = Gender.safeValueOf(gender)
    val statusEnum: RecordStatus get() = RecordStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val qualification: String = "",
    val assignedClasses: List<String> = emptyList(),
    val assignedSubjects: List<String> = emptyList(),
    val attendanceStatus: String = TeacherAttendanceStatus.PRESENT.name,
    val status: String = RecordStatus.ACTIVE.name,
    val joiningDate: String = "",
    val linkedUserUid: String? = null,
    val photoUri: String? = null,
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val attendanceEnum: TeacherAttendanceStatus get() = TeacherAttendanceStatus.safeValueOf(attendanceStatus)
    val statusEnum: RecordStatus get() = RecordStatus.safeValueOf(status)
}

@Keep
@IgnoreExtraProperties
data class SchoolSettings(
    @DocumentId val id: String = "",
    val schoolName: String = "Sunrise Education Academy",
    val location: String = "Pichhore, Shivpuri, Madhya Pradesh, India",
    val medium: String = "English",
    val classesRange: String = "Nursery to Class 8",
    val schoolType: String = "Private School",
    val academicSession: String = "2026-27",
    val whatsappConfigured: Boolean = false,
    val principalName: String? = null,
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SchoolNotice(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val eventDate: String = "",
    val category: String = "EVENT",
    val audience: String = "ALL",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ActivityLog(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val actorName: String = "",
    val actorUid: String = "",
    val category: String = "SYSTEM",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AdmissionSummary(
    @DocumentId val id: String = "",
    val studentName: String = "",
    val parentMobile: String = "",
    val interestedClass: String = SchoolClass.NURSERY.label,
    val status: String = "NEW",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AttendanceSummary(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val date: String = "",
    val className: String = SchoolClass.NURSERY.label,
    val status: String = "PRESENT",
    val parentUids: List<String> = emptyList(),
    val recordedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FeeSummary(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val monthKey: String = "",
    val amountDue: Double = 0.0,
    val amountPaid: Double = 0.0,
    val status: String = "PENDING",
    val parentUids: List<String> = emptyList(),
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class DashboardMetrics(
    val totalStudents: Int = 0,
    val activeStudents: Int = 0,
    val totalTeachers: Int = 0,
    val presentTeachers: Int = 0,
    val todayAttendancePercent: Int = 0,
    val presentStudentsToday: Int = 0,
    val absentStudentsToday: Int = 0,
    val totalAdmissionEnquiries: Int = 0,
    val monthlyFeeCollection: Double = 0.0,
    val pendingFees: Double = 0.0,
    val classCounts: Map<String, Int> = emptyMap(),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
