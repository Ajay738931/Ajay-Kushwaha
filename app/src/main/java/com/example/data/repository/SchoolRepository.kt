package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ActivityLog
import com.example.data.model.AdmissionSummary
import com.example.data.model.AppLanguage
import com.example.data.model.AttendanceSummary
import com.example.data.model.FeeSummary
import com.example.data.model.RecordStatus
import com.example.data.model.SchoolNotice
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

interface SchoolRepository {
    val isDemoMode: Boolean

    suspend fun ensureUserProfile(firebaseUser: FirebaseUser, preferredLanguage: AppLanguage): Result<UserProfile>
    fun observeCurrentUserProfile(uid: String): Flow<UserProfile?>
    fun observeAllUsers(role: UserRole): Flow<List<UserProfile>>
    suspend fun updateUserRoleAndLinks(
        targetUid: String,
        newRole: UserRole,
        newStatus: RecordStatus,
        linkedStudentIds: List<String>
    ): Result<Unit>

    fun observeStudents(role: UserRole, uid: String): Flow<List<Student>>
    suspend fun saveStudent(student: Student, isNew: Boolean, actorName: String): Result<String>
    suspend fun deleteStudent(studentId: String, studentName: String, actorName: String): Result<Unit>

    fun observeTeachers(role: UserRole): Flow<List<Teacher>>
    suspend fun saveTeacher(teacher: Teacher, isNew: Boolean, actorName: String): Result<String>
    suspend fun updateTeacherSelfProfile(
        teacherId: String,
        phone: String,
        attendanceStatus: TeacherAttendanceStatus
    ): Result<Unit>
    suspend fun deleteTeacher(teacherId: String, teacherName: String, actorName: String): Result<Unit>

    fun observeSettings(): Flow<SchoolSettings>
    suspend fun saveSettings(settings: SchoolSettings, actorName: String): Result<Unit>

    fun observeNotices(role: UserRole): Flow<List<SchoolNotice>>
    suspend fun addNotice(notice: SchoolNotice): Result<Unit>
    suspend fun deleteNotice(noticeId: String): Result<Unit>

    fun observeActivities(role: UserRole): Flow<List<ActivityLog>>
    fun observeAdmissions(role: UserRole): Flow<List<AdmissionSummary>>
    fun observeTodayAttendance(role: UserRole, uid: String): Flow<List<AttendanceSummary>>
    fun observeFees(role: UserRole, uid: String): Flow<List<FeeSummary>>
}

class FirestoreSchoolRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : SchoolRepository {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    override val isDemoMode: Boolean = false

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun todayIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    override suspend fun ensureUserProfile(
        firebaseUser: FirebaseUser,
        preferredLanguage: AppLanguage
    ): Result<UserProfile> {
        val uid = firebaseUser.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) {
                    return Result.success(existing)
                }
            }

            val email = firebaseUser.email?.trim().orEmpty().ifBlank { "user-$uid@sunriseschool.local" }
            val displayName = firebaseUser.displayName?.trim().orEmpty()
                .ifBlank { email.substringBefore("@").ifBlank { "School User" } }
                .take(80)
            val isBootstrap = firebaseUser.isEmailVerified &&
                email.equals("ajaykushwaha8354@gmail.com", ignoreCase = true)
            val initialRole = if (isBootstrap) UserRole.SUPER_ADMIN else UserRole.PARENT

            val payload = mapOf(
                "userId" to uid,
                "email" to email,
                "displayName" to displayName,
                "role" to initialRole.name,
                "status" to RecordStatus.ACTIVE.name,
                "linkedStudentIds" to emptyList<String>(),
                "preferredLanguage" to preferredLanguage.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            val created = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                id = uid,
                userId = uid,
                email = email,
                displayName = displayName,
                role = initialRole.name,
                status = RecordStatus.ACTIVE.name,
                preferredLanguage = preferredLanguage.name
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeCurrentUserProfile(uid: String): Flow<UserProfile?> = flow {
        if (uid.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, uid)
                }
        )
    }

    override fun observeAllUsers(role: UserRole): Flow<List<UserProfile>> {
        if (!role.canManageRoles) return flowOf(emptyList())
        return flow {
            val uid = requireUserId()
            emitAll(
                db.collection("users")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.displayName.lowercase(Locale.ROOT) }
                    }
                    .catch { error ->
                        rethrowOrLog(error, OperationType.LIST, "users", uid)
                    }
            )
        }
    }

    override suspend fun updateUserRoleAndLinks(
        targetUid: String,
        newRole: UserRole,
        newStatus: RecordStatus,
        linkedStudentIds: List<String>
    ): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            val actorUid = requireUserId()
            require(targetUid.isNotBlank()) { "Target user ID cannot be blank" }
            val boundedLinks = linkedStudentIds.distinct().take(10)

            val userDocRef = db.collection("users").document(targetUid)
            val oldUser = userDocRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            val oldLinks = oldUser?.linkedStudentIds.orEmpty().toSet()
            val newLinks = boundedLinks.toSet()

            val batch = db.batch()
            batch.update(
                userDocRef,
                mapOf(
                    "role" to newRole.name,
                    "status" to newStatus.name,
                    "linkedStudentIds" to boundedLinks,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            // Keep parentUids synchronized on affected student documents
            for (addedStudentId in (newLinks - oldLinks)) {
                val studentRef = db.collection("students").document(addedStudentId)
                batch.update(
                    studentRef,
                    mapOf(
                        "parentUids" to FieldValue.arrayUnion(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            for (removedStudentId in (oldLinks - newLinks)) {
                val studentRef = db.collection("students").document(removedStudentId)
                batch.update(
                    studentRef,
                    mapOf(
                        "parentUids" to FieldValue.arrayRemove(targetUid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            logActivitySafe(
                title = "Role Updated",
                description = "Updated role for ${oldUser?.displayName ?: targetUid} to ${newRole.name}",
                actorName = auth.currentUser?.displayName ?: "Administrator",
                actorUid = actorUid,
                category = "ROLE"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override fun observeStudents(role: UserRole, uid: String): Flow<List<Student>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = if (role.canViewAllStudents) {
            db.collection("students")
        } else {
            // Parents MUST filter by parentUids to match security rules
            db.collection("students").whereArrayContains("parentUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Student::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase(Locale.ROOT) }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, "students", uid)
                }
        )
    }

    override suspend fun saveStudent(student: Student, isNew: Boolean, actorName: String): Result<String> {
        val basePath = "students"
        return try {
            val uid = requireUserId()
            val normalizedAdmNo = student.admissionNumber.trim().uppercase(Locale.ROOT)
            require(normalizedAdmNo.length in 2..30) { "Admission number must be 2–30 characters." }

            // Prevent duplicate admission numbers
            val existingWithAdm = db.collection("students")
                .whereEqualTo("admissionNumber", normalizedAdmNo)
                .get()
                .await()
            val conflict = existingWithAdm.documents.firstOrNull { doc ->
                isNew || doc.id != student.id
            }
            if (conflict != null) {
                return Result.failure(
                    IllegalStateException("Admission number '$normalizedAdmNo' already exists for another student.")
                )
            }

            val docRef = if (isNew || student.id.isBlank()) {
                db.collection("students").document()
            } else {
                db.collection("students").document(student.id)
            }

            val commonFields = mutableMapOf<String, Any?>(
                "admissionNumber" to normalizedAdmNo,
                "name" to student.name.trim(),
                "fatherName" to student.fatherName.trim(),
                "motherName" to student.motherName.trim(),
                "dob" to student.dob.trim(),
                "gender" to student.gender,
                "className" to student.className,
                "section" to student.section.trim().uppercase(Locale.ROOT),
                "rollNumber" to student.rollNumber.trim(),
                "parentMobile" to student.parentMobile.trim(),
                "parentEmail" to student.parentEmail?.trim()?.takeIf { it.isNotBlank() },
                "address" to student.address.trim(),
                "photoUri" to student.photoUri?.trim()?.takeIf { it.isNotBlank() },
                "admissionDate" to student.admissionDate.trim(),
                "status" to student.status,
                "parentUids" to student.parentUids.distinct().take(5),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (isNew || student.id.isBlank()) {
                commonFields["createdByUid"] = uid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                val cleanPayload = commonFields.filterValues { it != null } as Map<String, Any>
                docRef.set(cleanPayload).await()
                logActivitySafe(
                    title = "Student Admitted",
                    description = "${student.name.trim()} (${student.className}-${student.section.trim()}) • Adm# $normalizedAdmNo",
                    actorName = actorName,
                    actorUid = uid,
                    category = "STUDENT"
                )
            } else {
                // On update, delete omitted optional keys or update non-null fields cleanly
                val updatePayload = commonFields.mapValues { (key, value) ->
                    if (value == null && (key == "parentEmail" || key == "photoUri")) {
                        FieldValue.delete()
                    } else {
                        value
                    }
                }.filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updatePayload as Map<String, Any>).await()
                logActivitySafe(
                    title = "Student Updated",
                    description = "Updated profile for ${student.name.trim()} ($normalizedAdmNo)",
                    actorName = actorName,
                    actorUid = uid,
                    category = "STUDENT"
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isNew) OperationType.CREATE else OperationType.UPDATE,
                if (student.id.isBlank()) basePath else "$basePath/${student.id}"
            )
            Result.failure(e)
        }
    }

    override suspend fun deleteStudent(
        studentId: String,
        studentName: String,
        actorName: String
    ): Result<Unit> {
        val path = "students/$studentId"
        return try {
            val uid = requireUserId()
            require(studentId.isNotBlank()) { "Student ID must not be blank" }
            db.collection("students").document(studentId).delete().await()
            logActivitySafe(
                title = "Student Removed",
                description = "Removed student record: $studentName",
                actorName = actorName,
                actorUid = uid,
                category = "STUDENT"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeTeachers(role: UserRole): Flow<List<Teacher>> {
        if (!role.canViewTeachers) return flowOf(emptyList())
        return flow {
            val uid = requireUserId()
            emitAll(
                db.collection("teachers")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            Teacher::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedBy { it.name.lowercase(Locale.ROOT) }
                    }
                    .catch { error ->
                        rethrowOrLog(error, OperationType.LIST, "teachers", uid)
                    }
            )
        }
    }

    override suspend fun saveTeacher(teacher: Teacher, isNew: Boolean, actorName: String): Result<String> {
        val basePath = "teachers"
        return try {
            val uid = requireUserId()
            val normalizedEmpId = teacher.employeeId.trim().uppercase(Locale.ROOT)
            require(normalizedEmpId.length in 2..30) { "Employee ID must be 2–30 characters." }

            val existingWithEmp = db.collection("teachers")
                .whereEqualTo("employeeId", normalizedEmpId)
                .get()
                .await()
            val conflict = existingWithEmp.documents.firstOrNull { doc ->
                isNew || doc.id != teacher.id
            }
            if (conflict != null) {
                return Result.failure(
                    IllegalStateException("Employee ID '$normalizedEmpId' already exists for another teacher.")
                )
            }

            val docRef = if (isNew || teacher.id.isBlank()) {
                db.collection("teachers").document()
            } else {
                db.collection("teachers").document(teacher.id)
            }

            val commonFields = mutableMapOf<String, Any?>(
                "employeeId" to normalizedEmpId,
                "name" to teacher.name.trim(),
                "phone" to teacher.phone.trim(),
                "email" to teacher.email.trim(),
                "qualification" to teacher.qualification.trim(),
                "assignedClasses" to teacher.assignedClasses.distinct().take(15),
                "assignedSubjects" to teacher.assignedSubjects.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(20),
                "attendanceStatus" to teacher.attendanceStatus,
                "status" to teacher.status,
                "joiningDate" to teacher.joiningDate.trim(),
                "linkedUserUid" to teacher.linkedUserUid?.trim()?.takeIf { it.isNotBlank() },
                "photoUri" to teacher.photoUri?.trim()?.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (isNew || teacher.id.isBlank()) {
                commonFields["createdByUid"] = uid
                commonFields["createdAt"] = FieldValue.serverTimestamp()
                @Suppress("UNCHECKED_CAST")
                val cleanPayload = commonFields.filterValues { it != null } as Map<String, Any>
                docRef.set(cleanPayload).await()
                logActivitySafe(
                    title = "Teacher Added",
                    description = "${teacher.name.trim()} ($normalizedEmpId) joined faculty",
                    actorName = actorName,
                    actorUid = uid,
                    category = "TEACHER"
                )
            } else {
                val updatePayload = commonFields.mapValues { (key, value) ->
                    if (value == null && (key == "linkedUserUid" || key == "photoUri")) {
                        FieldValue.delete()
                    } else {
                        value
                    }
                }.filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updatePayload as Map<String, Any>).await()
                logActivitySafe(
                    title = "Teacher Updated",
                    description = "Updated profile for ${teacher.name.trim()} ($normalizedEmpId)",
                    actorName = actorName,
                    actorUid = uid,
                    category = "TEACHER"
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isNew) OperationType.CREATE else OperationType.UPDATE,
                if (teacher.id.isBlank()) basePath else "$basePath/${teacher.id}"
            )
            Result.failure(e)
        }
    }

    override suspend fun updateTeacherSelfProfile(
        teacherId: String,
        phone: String,
        attendanceStatus: TeacherAttendanceStatus
    ): Result<Unit> {
        val path = "teachers/$teacherId"
        return try {
            requireUserId()
            require(teacherId.isNotBlank()) { "Teacher ID must not be blank" }
            db.collection("teachers").document(teacherId).update(
                mapOf(
                    "phone" to phone.trim(),
                    "attendanceStatus" to attendanceStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteTeacher(
        teacherId: String,
        teacherName: String,
        actorName: String
    ): Result<Unit> {
        val path = "teachers/$teacherId"
        return try {
            val uid = requireUserId()
            require(teacherId.isNotBlank()) { "Teacher ID must not be blank" }
            db.collection("teachers").document(teacherId).delete().await()
            logActivitySafe(
                title = "Teacher Removed",
                description = "Removed faculty record: $teacherName",
                actorName = actorName,
                actorUid = uid,
                category = "TEACHER"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeSettings(): Flow<SchoolSettings> = flow {
        val uid = requireUserId()
        val path = "settings/school_profile"
        emitAll(
            db.collection("settings").document("school_profile")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        SchoolSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: SchoolSettings(id = "school_profile")
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.GET, path, uid)
                }
        )
    }

    override suspend fun saveSettings(settings: SchoolSettings, actorName: String): Result<Unit> {
        val path = "settings/school_profile"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "schoolName" to settings.schoolName.trim(),
                "location" to settings.location.trim(),
                "medium" to settings.medium.trim(),
                "classesRange" to settings.classesRange.trim(),
                "schoolType" to settings.schoolType.trim(),
                "academicSession" to settings.academicSession.trim(),
                "whatsappConfigured" to settings.whatsappConfigured,
                "principalName" to settings.principalName?.trim()?.takeIf { it.isNotBlank() },
                "contactPhone" to settings.contactPhone?.trim()?.takeIf { it.isNotBlank() },
                "contactEmail" to settings.contactEmail?.trim()?.takeIf { it.isNotBlank() },
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            @Suppress("UNCHECKED_CAST")
            db.collection("settings").document("school_profile").set(payload as Map<String, Any>).await()
            logActivitySafe(
                title = "Settings Updated",
                description = "Updated school profile for session ${settings.academicSession}",
                actorName = actorName,
                actorUid = uid,
                category = "SYSTEM"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override fun observeNotices(role: UserRole): Flow<List<SchoolNotice>> = flow {
        val uid = requireUserId()
        val query = if (role.isStaff) {
            db.collection("notices")
        } else {
            db.collection("notices").whereIn("audience", listOf("ALL", "PARENTS"))
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SchoolNotice::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.eventDate }
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, "notices", uid)
                }
        )
    }

    override suspend fun addNotice(notice: SchoolNotice): Result<Unit> {
        val path = "notices"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "title" to notice.title.trim(),
                "description" to notice.description.trim(),
                "eventDate" to notice.eventDate.trim(),
                "category" to notice.category,
                "audience" to notice.audience,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("notices").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun deleteNotice(noticeId: String): Result<Unit> {
        val path = "notices/$noticeId"
        return try {
            requireUserId()
            db.collection("notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override fun observeActivities(role: UserRole): Flow<List<ActivityLog>> {
        if (!role.isStaff) return flowOf(emptyList())
        return flow {
            val uid = requireUserId()
            emitAll(
                db.collection("activities")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            ActivityLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                            .take(12)
                    }
                    .catch { error ->
                        rethrowOrLog(error, OperationType.LIST, "activities", uid)
                    }
            )
        }
    }

    override fun observeAdmissions(role: UserRole): Flow<List<AdmissionSummary>> {
        if (!role.isStaff) return flowOf(emptyList())
        return flow {
            val uid = requireUserId()
            emitAll(
                db.collection("admissions")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            AdmissionSummary::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        rethrowOrLog(error, OperationType.LIST, "admissions", uid)
                    }
            )
        }
    }

    override fun observeTodayAttendance(role: UserRole, uid: String): Flow<List<AttendanceSummary>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val today = todayIsoDate()
        val query = if (role.isStaff) {
            db.collection("attendance").whereEqualTo("date", today)
        } else {
            db.collection("attendance")
                .whereEqualTo("date", today)
                .whereArrayContains("parentUids", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AttendanceSummary::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, "attendance", uid)
                }
        )
    }

    override fun observeFees(role: UserRole, uid: String): Flow<List<FeeSummary>> = flow {
        if (uid.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val query = when {
            role == UserRole.SUPER_ADMIN || role == UserRole.RECEPTION_STAFF -> db.collection("fees")
            role == UserRole.PARENT -> db.collection("fees").whereArrayContains("parentUids", uid)
            else -> {
                emit(emptyList())
                return@flow
            }
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FeeSummary::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    rethrowOrLog(error, OperationType.LIST, "fees", uid)
                }
        )
    }

    private suspend fun logActivitySafe(
        title: String,
        description: String,
        actorName: String,
        actorUid: String,
        category: String
    ) {
        try {
            val payload = mapOf(
                "title" to title.take(120),
                "description" to description.take(300),
                "actorName" to actorName.ifBlank { "Staff" }.take(80),
                "actorUid" to actorUid,
                "category" to category,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("activities").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activities")
        }
    }

    private fun rethrowOrLog(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
