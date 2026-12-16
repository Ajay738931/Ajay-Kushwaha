package com.example.data.repository

import com.example.data.model.ActivityLog
import com.example.data.model.AdmissionSummary
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceSummary
import com.example.data.model.FeeSummary
import com.example.data.model.Gender
import com.example.data.model.RecordStatus
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolNotice
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID

/**
 * Purely in-memory Demo Mode repository (makes ZERO Firestore calls).
 * Explicitly labeled in the UI as sample data for previewing all 4 roles.
 */
class DemoSchoolRepository : SchoolRepository {
    override val isDemoMode: Boolean = true

    private val _demoRole = MutableStateFlow(UserRole.SUPER_ADMIN)
    val demoRole: Flow<UserRole> = _demoRole

    private val demoUsers = MutableStateFlow(
        listOf(
            UserProfile(
                id = "demo_admin_uid",
                userId = "demo_admin_uid",
                email = "director@sunriseacademy.edu.in",
                displayName = "Dr. Rajeshwar Sharma",
                role = UserRole.SUPER_ADMIN.name,
                status = RecordStatus.ACTIVE.name,
                phone = "9826100101",
                linkedStudentIds = emptyList(),
                preferredLanguage = AppLanguage.EN.name
            ),
            UserProfile(
                id = "demo_teacher_uid",
                userId = "demo_teacher_uid",
                email = "anita.verma@sunriseacademy.edu.in",
                displayName = "Anita Verma",
                role = UserRole.TEACHER.name,
                status = RecordStatus.ACTIVE.name,
                phone = "9826100202",
                linkedStudentIds = emptyList(),
                preferredLanguage = AppLanguage.EN.name
            ),
            UserProfile(
                id = "demo_parent_uid",
                userId = "demo_parent_uid",
                email = "suresh.lodhi@example.com",
                displayName = "Suresh Lodhi (Parent)",
                role = UserRole.PARENT.name,
                status = RecordStatus.ACTIVE.name,
                phone = "9893123456",
                linkedStudentIds = listOf("demo_stu_1", "demo_stu_3"),
                preferredLanguage = AppLanguage.EN.name
            ),
            UserProfile(
                id = "demo_reception_uid",
                userId = "demo_reception_uid",
                email = "office@sunriseacademy.edu.in",
                displayName = "Pooja Tiwari (Reception)",
                role = UserRole.RECEPTION_STAFF.name,
                status = RecordStatus.ACTIVE.name,
                phone = "9826100404",
                linkedStudentIds = emptyList(),
                preferredLanguage = AppLanguage.EN.name
            ),
        )
    )

    private val demoStudents = MutableStateFlow(
        listOf(
            Student(
                id = "demo_stu_1",
                admissionNumber = "SEA-2026-001",
                name = "Aarav Lodhi",
                fatherName = "Suresh Lodhi",
                motherName = "Kavita Lodhi",
                dob = "2015-08-14",
                gender = Gender.MALE.name,
                className = SchoolClass.CLASS_5.label,
                section = "A",
                rollNumber = "12",
                parentMobile = "9893123456",
                parentEmail = "suresh.lodhi@example.com",
                address = "Ward 7, Station Road, Pichhore, Shivpuri",
                admissionDate = "2022-04-05",
                status = RecordStatus.ACTIVE.name,
                parentUids = listOf("demo_parent_uid"),
                createdByUid = "demo_admin_uid"
            ),
            Student(
                id = "demo_stu_2",
                admissionNumber = "SEA-2026-002",
                name = "Ananya Gupta",
                fatherName = "Manoj Gupta",
                motherName = "Sunita Gupta",
                dob = "2013-03-21",
                gender = Gender.FEMALE.name,
                className = SchoolClass.CLASS_7.label,
                section = "A",
                rollNumber = "04",
                parentMobile = "9425112233",
                address = "Subhash Chowk, Pichhore, Shivpuri",
                admissionDate = "2020-04-10",
                status = RecordStatus.ACTIVE.name,
                parentUids = emptyList(),
                createdByUid = "demo_admin_uid"
            ),
            Student(
                id = "demo_stu_3",
                admissionNumber = "SEA-2026-003",
                name = "Ishita Lodhi",
                fatherName = "Suresh Lodhi",
                motherName = "Kavita Lodhi",
                dob = "2019-11-02",
                gender = Gender.FEMALE.name,
                className = SchoolClass.CLASS_1.label,
                section = "B",
                rollNumber = "08",
                parentMobile = "9893123456",
                parentEmail = "suresh.lodhi@example.com",
                address = "Ward 7, Station Road, Pichhore, Shivpuri",
                admissionDate = "2024-04-01",
                status = RecordStatus.ACTIVE.name,
                parentUids = listOf("demo_parent_uid"),
                createdByUid = "demo_reception_uid"
            ),
            Student(
                id = "demo_stu_4",
                admissionNumber = "SEA-2026-004",
                name = "Vihaan Yadav",
                fatherName = "Rakesh Yadav",
                motherName = "Meena Yadav",
                dob = "2021-01-19",
                gender = Gender.MALE.name,
                className = SchoolClass.NURSERY.label,
                section = "A",
                rollNumber = "03",
                parentMobile = "9981445566",
                address = "Chanderi Road, Pichhore, Shivpuri",
                admissionDate = "2026-04-02",
                status = RecordStatus.ACTIVE.name,
                parentUids = emptyList(),
                createdByUid = "demo_reception_uid"
            ),
            Student(
                id = "demo_stu_5",
                admissionNumber = "SEA-2026-005",
                name = "Riya Bundela",
                fatherName = "Devendra Bundela",
                motherName = "Rekha Bundela",
                dob = "2012-07-08",
                gender = Gender.FEMALE.name,
                className = SchoolClass.CLASS_8.label,
                section = "A",
                rollNumber = "01",
                parentMobile = "9755334411",
                address = "Near Tehsil Campus, Pichhore, Shivpuri",
                admissionDate = "2019-04-12",
                status = RecordStatus.ACTIVE.name,
                parentUids = emptyList(),
                createdByUid = "demo_admin_uid"
            ),
            Student(
                id = "demo_stu_6",
                admissionNumber = "SEA-2026-006",
                name = "Kabir Chauhan",
                fatherName = "Pradeep Chauhan",
                motherName = "Neetu Chauhan",
                dob = "2017-09-25",
                gender = Gender.MALE.name,
                className = SchoolClass.CLASS_3.label,
                section = "A",
                rollNumber = "15",
                parentMobile = "9826998877",
                address = "Khaniyadhana Road, Pichhore, Shivpuri",
                admissionDate = "2023-04-08",
                status = RecordStatus.INACTIVE.name,
                parentUids = emptyList(),
                createdByUid = "demo_admin_uid"
            ),
        )
    )

    private val demoTeachers = MutableStateFlow(
        listOf(
            Teacher(
                id = "demo_tch_1",
                employeeId = "EMP-101",
                name = "Anita Verma",
                phone = "9826100202",
                email = "anita.verma@sunriseacademy.edu.in",
                qualification = "M.Sc. Mathematics, B.Ed.",
                assignedClasses = listOf("Class 5", "Class 6", "Class 7", "Class 8"),
                assignedSubjects = listOf("Mathematics", "Mental Ability"),
                attendanceStatus = TeacherAttendanceStatus.PRESENT.name,
                status = RecordStatus.ACTIVE.name,
                joiningDate = "2019-07-01",
                linkedUserUid = "demo_teacher_uid",
                createdByUid = "demo_admin_uid"
            ),
            Teacher(
                id = "demo_tch_2",
                employeeId = "EMP-102",
                name = "Vikram Dubey",
                phone = "9826100303",
                email = "vikram.dubey@sunriseacademy.edu.in",
                qualification = "M.A. English, D.El.Ed.",
                assignedClasses = listOf("Class 3", "Class 4", "Class 5"),
                assignedSubjects = listOf("English", "Social Studies"),
                attendanceStatus = TeacherAttendanceStatus.PRESENT.name,
                status = RecordStatus.ACTIVE.name,
                joiningDate = "2021-06-15",
                createdByUid = "demo_admin_uid"
            ),
            Teacher(
                id = "demo_tch_3",
                employeeId = "EMP-103",
                name = "Neha Shrivastava",
                phone = "9425009911",
                email = "neha.shrivastava@sunriseacademy.edu.in",
                qualification = "B.Sc., Montessori Diploma",
                assignedClasses = listOf("Nursery", "LKG", "UKG", "Class 1"),
                assignedSubjects = listOf("English Phonics", "EVS", "Activity"),
                attendanceStatus = TeacherAttendanceStatus.ON_LEAVE.name,
                status = RecordStatus.ACTIVE.name,
                joiningDate = "2022-04-01",
                createdByUid = "demo_admin_uid"
            ),
        )
    )

    private val demoSettings = MutableStateFlow(
        SchoolSettings(
            id = "school_profile",
            schoolName = "Sunrise Education Academy",
            location = "Pichhore, Shivpuri, Madhya Pradesh, India",
            medium = "English",
            classesRange = "Nursery to Class 8",
            schoolType = "Private School",
            academicSession = "2026-27",
            whatsappConfigured = false,
            principalName = "Dr. Rajeshwar Sharma",
            contactPhone = "07493-250100",
            contactEmail = "info@sunriseacademy.edu.in",
            updatedByUid = "demo_admin_uid"
        )
    )

    private val demoNotices = MutableStateFlow(
        listOf(
            SchoolNotice(
                id = "notice_1",
                title = "Annual Science & Math Exhibition",
                description = "Students from Class 3 to Class 8 will showcase working models in the main auditorium.",
                eventDate = "2026-12-22",
                category = "EVENT",
                audience = "ALL"
            ),
            SchoolNotice(
                id = "notice_2",
                title = "Winter Parent-Teacher Meeting",
                description = "PTM for Nursery to Class 8 from 9:30 AM to 1:30 PM.",
                eventDate = "2026-12-26",
                category = "NOTICE",
                audience = "ALL"
            ),
            SchoolNotice(
                id = "notice_3",
                title = "Staff Curriculum Review Workshop",
                description = "NEP foundational literacy review for Nursery–Class 5 teachers.",
                eventDate = "2026-12-28",
                category = "EVENT",
                audience = "STAFF"
            ),
        )
    )

    private val demoActivities = MutableStateFlow(
        listOf(
            ActivityLog(
                id = "act_1",
                title = "New Admission Enrolled",
                description = "Vihaan Yadav admitted to Nursery (Section A)",
                actorName = "Pooja Tiwari",
                actorUid = "demo_reception_uid",
                category = "STUDENT",
                createdAt = Timestamp.now()
            ),
            ActivityLog(
                id = "act_2",
                title = "Faculty Schedule Updated",
                description = "Assigned Mathematics (Class 5–8) to Anita Verma",
                actorName = "Dr. Rajeshwar Sharma",
                actorUid = "demo_admin_uid",
                category = "TEACHER",
                createdAt = Timestamp.now()
            ),
        )
    )

    fun setDemoRole(role: UserRole) {
        _demoRole.value = role
    }

    fun currentDemoUid(): String = when (_demoRole.value) {
        UserRole.SUPER_ADMIN -> "demo_admin_uid"
        UserRole.TEACHER -> "demo_teacher_uid"
        UserRole.PARENT -> "demo_parent_uid"
        UserRole.RECEPTION_STAFF -> "demo_reception_uid"
    }

    override suspend fun ensureUserProfile(
        firebaseUser: FirebaseUser,
        preferredLanguage: AppLanguage
    ): Result<UserProfile> = Result.success(demoUsers.value.first())

    override fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> =
        _demoRole.map { role ->
            demoUsers.value.firstOrNull { it.roleEnum == role }
        }

    override fun observeAllUsers(role: UserRole): Flow<List<UserProfile>> =
        if (role.canManageRoles) demoUsers else MutableStateFlow(emptyList())

    override suspend fun updateUserRoleAndLinks(
        targetUid: String,
        newRole: UserRole,
        newStatus: RecordStatus,
        linkedStudentIds: List<String>
    ): Result<Unit> {
        demoUsers.value = demoUsers.value.map { user ->
            if (user.userId == targetUid) {
                user.copy(
                    role = newRole.name,
                    status = newStatus.name,
                    linkedStudentIds = linkedStudentIds.distinct().take(10)
                )
            } else user
        }
        demoStudents.value = demoStudents.value.map { student ->
            val currentParents = student.parentUids.toMutableSet()
            if (student.id in linkedStudentIds) currentParents.add(targetUid)
            else currentParents.remove(targetUid)
            student.copy(parentUids = currentParents.toList())
        }
        return Result.success(Unit)
    }

    override fun observeStudents(role: UserRole, uid: String): Flow<List<Student>> =
        demoStudents.map { list ->
            if (role.canViewAllStudents) list
            else list.filter { uid in it.parentUids }
        }

    override suspend fun saveStudent(student: Student, isNew: Boolean, actorName: String): Result<String> {
        val normalizedAdm = student.admissionNumber.trim().uppercase(Locale.ROOT)
        val duplicate = demoStudents.value.any {
            it.admissionNumber.equals(normalizedAdm, ignoreCase = true) && (isNew || it.id != student.id)
        }
        if (duplicate) {
            return Result.failure(IllegalStateException("Admission number '$normalizedAdm' already exists."))
        }
        val id = if (isNew || student.id.isBlank()) "demo_stu_${UUID.randomUUID().toString().take(6)}" else student.id
        val saved = student.copy(id = id, admissionNumber = normalizedAdm)
        demoStudents.value = if (isNew || student.id.isBlank()) {
            demoStudents.value + saved
        } else {
            demoStudents.value.map { if (it.id == id) saved else it }
        }
        demoActivities.value = listOf(
            ActivityLog(
                id = "act_${System.currentTimeMillis()}",
                title = if (isNew) "Student Admitted" else "Student Updated",
                description = "${saved.name} ($normalizedAdm)",
                actorName = actorName,
                actorUid = currentDemoUid(),
                category = "STUDENT",
                createdAt = Timestamp.now()
            )
        ) + demoActivities.value
        return Result.success(id)
    }

    override suspend fun deleteStudent(studentId: String, studentName: String, actorName: String): Result<Unit> {
        demoStudents.value = demoStudents.value.filterNot { it.id == studentId }
        return Result.success(Unit)
    }

    override fun observeTeachers(role: UserRole): Flow<List<Teacher>> =
        if (role.canViewTeachers) demoTeachers else MutableStateFlow(emptyList())

    override suspend fun saveTeacher(teacher: Teacher, isNew: Boolean, actorName: String): Result<String> {
        val normalizedEmp = teacher.employeeId.trim().uppercase(Locale.ROOT)
        val duplicate = demoTeachers.value.any {
            it.employeeId.equals(normalizedEmp, ignoreCase = true) && (isNew || it.id != teacher.id)
        }
        if (duplicate) {
            return Result.failure(IllegalStateException("Employee ID '$normalizedEmp' already exists."))
        }
        val id = if (isNew || teacher.id.isBlank()) "demo_tch_${UUID.randomUUID().toString().take(6)}" else teacher.id
        val saved = teacher.copy(id = id, employeeId = normalizedEmp)
        demoTeachers.value = if (isNew || teacher.id.isBlank()) {
            demoTeachers.value + saved
        } else {
            demoTeachers.value.map { if (it.id == id) saved else it }
        }
        return Result.success(id)
    }

    override suspend fun updateTeacherSelfProfile(
        teacherId: String,
        phone: String,
        attendanceStatus: TeacherAttendanceStatus
    ): Result<Unit> {
        demoTeachers.value = demoTeachers.value.map {
            if (it.id == teacherId) it.copy(phone = phone, attendanceStatus = attendanceStatus.name) else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteTeacher(teacherId: String, teacherName: String, actorName: String): Result<Unit> {
        demoTeachers.value = demoTeachers.value.filterNot { it.id == teacherId }
        return Result.success(Unit)
    }

    override fun observeSettings(): Flow<SchoolSettings> = demoSettings

    override suspend fun saveSettings(settings: SchoolSettings, actorName: String): Result<Unit> {
        demoSettings.value = settings
        return Result.success(Unit)
    }

    override fun observeNotices(role: UserRole): Flow<List<SchoolNotice>> =
        demoNotices.map { list ->
            if (role.isStaff) list else list.filter { it.audience in listOf("ALL", "PARENTS") }
        }

    override suspend fun addNotice(notice: SchoolNotice): Result<Unit> {
        demoNotices.value = listOf(notice.copy(id = "notice_${System.currentTimeMillis()}")) + demoNotices.value
        return Result.success(Unit)
    }

    override suspend fun deleteNotice(noticeId: String): Result<Unit> {
        demoNotices.value = demoNotices.value.filterNot { it.id == noticeId }
        return Result.success(Unit)
    }

    override fun observeActivities(role: UserRole): Flow<List<ActivityLog>> =
        if (role.isStaff) demoActivities else MutableStateFlow(emptyList())

    override fun observeAdmissions(role: UserRole): Flow<List<AdmissionSummary>> =
        if (role.isStaff) {
            MutableStateFlow(
                listOf(
                    AdmissionSummary(id = "adm_1", studentName = "Tanvi Mishra", interestedClass = "Class 2", status = "NEW"),
                    AdmissionSummary(id = "adm_2", studentName = "Reyansh Patel", interestedClass = "LKG", status = "FOLLOW_UP"),
                    AdmissionSummary(id = "adm_3", studentName = "Devansh Joshi", interestedClass = "Class 6", status = "NEW"),
                )
            )
        } else MutableStateFlow(emptyList())

    override fun observeTodayAttendance(role: UserRole, uid: String): Flow<List<AttendanceSummary>> =
        MutableStateFlow(
            listOf(
                AttendanceSummary(id = "att_1", studentId = "demo_stu_1", status = "PRESENT", parentUids = listOf("demo_parent_uid")),
                AttendanceSummary(id = "att_2", studentId = "demo_stu_2", status = "PRESENT"),
                AttendanceSummary(id = "att_3", studentId = "demo_stu_3", status = "PRESENT", parentUids = listOf("demo_parent_uid")),
                AttendanceSummary(id = "att_4", studentId = "demo_stu_4", status = "PRESENT"),
                AttendanceSummary(id = "att_5", studentId = "demo_stu_5", status = "ABSENT"),
            ).let { list ->
                if (role.isStaff) list else list.filter { uid in it.parentUids }
            }
        )

    override fun observeFees(role: UserRole, uid: String): Flow<List<FeeSummary>> =
        MutableStateFlow(
            listOf(
                FeeSummary(id = "fee_1", studentId = "demo_stu_1", amountDue = 2400.0, amountPaid = 2400.0, status = "PAID", parentUids = listOf("demo_parent_uid")),
                FeeSummary(id = "fee_2", studentId = "demo_stu_2", amountDue = 2800.0, amountPaid = 2800.0, status = "PAID"),
                FeeSummary(id = "fee_3", studentId = "demo_stu_3", amountDue = 2000.0, amountPaid = 1000.0, status = "PARTIAL", parentUids = listOf("demo_parent_uid")),
                FeeSummary(id = "fee_4", studentId = "demo_stu_4", amountDue = 1800.0, amountPaid = 0.0, status = "PENDING"),
            ).let { list ->
                when {
                    role == UserRole.SUPER_ADMIN || role == UserRole.RECEPTION_STAFF -> list
                    role == UserRole.PARENT -> list.filter { uid in it.parentUids }
                    else -> emptyList()
                }
            }
        )
}
