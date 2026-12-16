package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivityLog
import com.example.data.model.AppLanguage
import com.example.data.model.DashboardMetrics
import com.example.data.model.RecordStatus
import com.example.data.model.SchoolClass
import com.example.data.model.SchoolNotice
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceStatus
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.AiChatMessage
import com.example.data.repository.DemoSchoolRepository
import com.example.data.repository.SchoolRepository
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val VM_TAG = "SchoolViewModel"
private const val STOP_TIMEOUT_MS = 5000L

data class ActionFeedback(
    val message: String,
    val isError: Boolean = false
)

object FormValidators {
    private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val PHONE_REGEX = Regex("^[0-9+\\-\\s]{10,15}$")
    private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

    fun validateStudent(student: Student): String? {
        if (student.admissionNumber.trim().length !in 2..30) {
            return "Admission number must be between 2 and 30 characters."
        }
        if (student.name.trim().length !in 2..80) {
            return "Student name must be between 2 and 80 characters."
        }
        if (student.fatherName.trim().length !in 2..80) {
            return "Father's name must be between 2 and 80 characters."
        }
        if (student.motherName.trim().length !in 2..80) {
            return "Mother's name must be between 2 and 80 characters."
        }
        if (!DATE_REGEX.matches(student.dob.trim())) {
            return "Date of Birth must use YYYY-MM-DD format."
        }
        if (!SchoolClass.isValid(student.className)) {
            return "Please select a valid class (Nursery to Class 8)."
        }
        if (student.section.trim().length !in 1..10) {
            return "Section must be 1 to 10 characters."
        }
        if (student.rollNumber.trim().length !in 1..20) {
            return "Roll number is required."
        }
        if (!PHONE_REGEX.matches(student.parentMobile.trim())) {
            return "Parent mobile must be 10 to 15 digits."
        }
        val email = student.parentEmail?.trim().orEmpty()
        if (email.isNotEmpty() && !EMAIL_REGEX.matches(email)) {
            return "Parent email format is invalid."
        }
        if (student.address.trim().length !in 3..250) {
            return "Residential address must be at least 3 characters."
        }
        if (!DATE_REGEX.matches(student.admissionDate.trim())) {
            return "Admission Date must use YYYY-MM-DD format."
        }
        return null
    }

    fun validateTeacher(teacher: Teacher): String? {
        if (teacher.employeeId.trim().length !in 2..30) {
            return "Employee ID must be between 2 and 30 characters."
        }
        if (teacher.name.trim().length !in 2..80) {
            return "Teacher name must be between 2 and 80 characters."
        }
        if (!PHONE_REGEX.matches(teacher.phone.trim())) {
            return "Mobile number must be 10 to 15 digits."
        }
        if (!EMAIL_REGEX.matches(teacher.email.trim())) {
            return "Please enter a valid email address."
        }
        if (teacher.qualification.trim().length !in 2..80) {
            return "Qualification is required (2–80 characters)."
        }
        if (!DATE_REGEX.matches(teacher.joiningDate.trim())) {
            return "Joining Date must use YYYY-MM-DD format."
        }
        return null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(
    private val repository: SchoolRepository,
    private val aiRepository: AiAssistantRepository,
    private val currentUserId: String,
    initialFirebaseUser: FirebaseUser? = null,
    initialLanguage: AppLanguage = AppLanguage.EN,
) : ViewModel() {

    private val _feedback = MutableStateFlow<ActionFeedback?>(null)
    val feedback: StateFlow<ActionFeedback?> = _feedback.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _profileBootstrapped = MutableStateFlow(repository.isDemoMode)
    val profileBootstrapped: StateFlow<Boolean> = _profileBootstrapped.asStateFlow()

    init {
        if (!repository.isDemoMode && initialFirebaseUser != null) {
            viewModelScope.launch {
                val res = repository.ensureUserProfile(initialFirebaseUser, initialLanguage)
                res.onFailure { err ->
                    _feedback.value = ActionFeedback(
                        err.localizedMessage ?: "Failed to initialize user profile.",
                        isError = true
                    )
                }
                _profileBootstrapped.value = true
            }
        }
    }

    val currentUserProfile: StateFlow<UiState<UserProfile>> = repository
        .observeCurrentUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile>> { profile ->
            if (profile != null) UiState.Success(profile) else UiState.Loading
        }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load user profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val activeRoleFlow: Flow<Pair<UserRole, String>> = currentUserProfile.map { state ->
        when (state) {
            is UiState.Success -> state.data.roleEnum to state.data.userId
            else -> UserRole.PARENT to currentUserId
        }
    }

    val studentsState: StateFlow<UiState<List<Student>>> = activeRoleFlow
        .flatMapLatest { (role, uid) ->
            repository.observeStudents(role, uid)
                .map<List<Student>, UiState<List<Student>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError(error, "Failed to load students")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val teachersState: StateFlow<UiState<List<Teacher>>> = activeRoleFlow
        .flatMapLatest { (role, _) ->
            repository.observeTeachers(role)
                .map<List<Teacher>, UiState<List<Teacher>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError(error, "Failed to load teachers")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val usersState: StateFlow<UiState<List<UserProfile>>> = activeRoleFlow
        .flatMapLatest { (role, _) ->
            repository.observeAllUsers(role)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError(error, "Failed to load users")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val noticesState: StateFlow<UiState<List<SchoolNotice>>> = activeRoleFlow
        .flatMapLatest { (role, _) ->
            repository.observeNotices(role)
                .map<List<SchoolNotice>, UiState<List<SchoolNotice>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError(error, "Failed to load notices")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val activitiesState: StateFlow<UiState<List<ActivityLog>>> = activeRoleFlow
        .flatMapLatest { (role, _) ->
            repository.observeActivities(role)
                .map<List<ActivityLog>, UiState<List<ActivityLog>>> { UiState.Success(it) }
                .catch { error -> emit(unwrapFirestoreError(error, "Failed to load activities")) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val settingsState: StateFlow<UiState<SchoolSettings>> = repository.observeSettings()
        .map<SchoolSettings, UiState<SchoolSettings>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load school settings")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dashboardMetrics: StateFlow<DashboardMetrics> = combine(
        studentsState,
        teachersState,
        activeRoleFlow.flatMapLatest { (role, _) -> repository.observeAdmissions(role).catch { emit(emptyList()) } },
        activeRoleFlow.flatMapLatest { (role, uid) -> repository.observeTodayAttendance(role, uid).catch { emit(emptyList()) } },
        activeRoleFlow.flatMapLatest { (role, uid) -> repository.observeFees(role, uid).catch { emit(emptyList()) } },
    ) { studentsUi, teachersUi, admissions, attendance, fees ->
        val students = (studentsUi as? UiState.Success)?.data.orEmpty()
        val teachers = (teachersUi as? UiState.Success)?.data.orEmpty()
        val activeStudents = students.filter { it.statusEnum == RecordStatus.ACTIVE }
        val presentToday = attendance.count { it.status == "PRESENT" }
        val absentToday = attendance.count { it.status == "ABSENT" }
        val totalAtt = attendance.size
        val attPercent = if (totalAtt > 0) (presentToday * 100) / totalAtt else 0
        val collected = fees.sumOf { it.amountPaid }
        val pending = fees.sumOf { (it.amountDue - it.amountPaid).coerceAtLeast(0.0) }
        val classCounts = SchoolClass.allLabels.associateWith { label ->
            activeStudents.count { it.className == label }
        }
        DashboardMetrics(
            totalStudents = students.size,
            activeStudents = activeStudents.size,
            totalTeachers = teachers.size,
            presentTeachers = teachers.count { it.attendanceEnum == TeacherAttendanceStatus.PRESENT },
            todayAttendancePercent = attPercent,
            presentStudentsToday = presentToday,
            absentStudentsToday = absentToday,
            totalAdmissionEnquiries = admissions.size,
            monthlyFeeCollection = collected,
            pendingFees = pending,
            classCounts = classCounts
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), DashboardMetrics())

    // AI Assistant State
    private val _aiMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val aiMessages: StateFlow<List<AiChatMessage>> = _aiMessages.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    fun clearFeedback() {
        _feedback.value = null
    }

    fun switchDemoRole(role: UserRole) {
        (repository as? DemoSchoolRepository)?.setDemoRole(role)
    }

    fun saveStudent(student: Student, isNew: Boolean, onSuccess: () -> Unit = {}) {
        val validationError = FormValidators.validateStudent(student)
        if (validationError != null) {
            _feedback.value = ActionFeedback(validationError, isError = true)
            return
        }
        val actorName = (currentUserProfile.value as? UiState.Success)?.data?.displayName ?: "Staff"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveStudent(student, isNew, actorName)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback(
                    if (isNew) "Student admitted successfully." else "Student profile updated."
                )
                onSuccess()
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to save student record.",
                    isError = true
                )
            }
        }
    }

    fun deleteStudent(student: Student, onSuccess: () -> Unit = {}) {
        val actorName = (currentUserProfile.value as? UiState.Success)?.data?.displayName ?: "Admin"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteStudent(student.id, student.name, actorName)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Removed ${student.name}.")
                onSuccess()
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to remove student.",
                    isError = true
                )
            }
        }
    }

    fun saveTeacher(teacher: Teacher, isNew: Boolean, onSuccess: () -> Unit = {}) {
        val validationError = FormValidators.validateTeacher(teacher)
        if (validationError != null) {
            _feedback.value = ActionFeedback(validationError, isError = true)
            return
        }
        val actorName = (currentUserProfile.value as? UiState.Success)?.data?.displayName ?: "Admin"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveTeacher(teacher, isNew, actorName)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback(
                    if (isNew) "Teacher profile added." else "Teacher profile updated."
                )
                onSuccess()
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to save teacher record.",
                    isError = true
                )
            }
        }
    }

    fun updateTeacherSelf(teacherId: String, phone: String, attendanceStatus: TeacherAttendanceStatus) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateTeacherSelfProfile(teacherId, phone, attendanceStatus)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Updated your teacher status.")
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to update status.",
                    isError = true
                )
            }
        }
    }

    fun deleteTeacher(teacher: Teacher, onSuccess: () -> Unit = {}) {
        val actorName = (currentUserProfile.value as? UiState.Success)?.data?.displayName ?: "Admin"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteTeacher(teacher.id, teacher.name, actorName)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Removed ${teacher.name}.")
                onSuccess()
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to remove teacher.",
                    isError = true
                )
            }
        }
    }

    fun updateUserRoleAndLinks(
        targetUid: String,
        newRole: UserRole,
        newStatus: RecordStatus,
        linkedStudentIds: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateUserRoleAndLinks(targetUid, newRole, newStatus, linkedStudentIds)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Permissions updated.")
                onSuccess()
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to update role.",
                    isError = true
                )
            }
        }
    }

    fun saveSettings(settings: SchoolSettings) {
        if (settings.schoolName.trim().length < 2 || settings.location.trim().length < 2) {
            _feedback.value = ActionFeedback("School name and location are required.", isError = true)
            return
        }
        val actorName = (currentUserProfile.value as? UiState.Success)?.data?.displayName ?: "Admin"
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveSettings(settings, actorName)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("School settings saved.")
            }.onFailure { err ->
                _feedback.value = ActionFeedback(
                    err.localizedMessage ?: "Failed to save settings.",
                    isError = true
                )
            }
        }
    }

    fun addNotice(notice: SchoolNotice, onSuccess: () -> Unit = {}) {
        if (notice.title.trim().length < 2 || notice.description.trim().length < 2) {
            _feedback.value = ActionFeedback("Notice title and description are required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.addNotice(notice)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = ActionFeedback("Event / Notice published.")
                onSuccess()
            }.onFailure { err ->
                _feedback.value = ActionFeedback(err.localizedMessage ?: "Failed to publish notice.", isError = true)
            }
        }
    }

    fun sendAiMessage(prompt: String, language: AppLanguage) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty() || _aiLoading.value) return

        val profile = (currentUserProfile.value as? UiState.Success)?.data ?: UserProfile(
            userId = currentUserId,
            displayName = "User",
            role = UserRole.PARENT.name
        )
        val settings = (settingsState.value as? UiState.Success)?.data ?: SchoolSettings()
        val authorizedStudents = (studentsState.value as? UiState.Success)?.data.orEmpty()

        val userMsg = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = cleanPrompt
        )
        val assistantMsgId = "a_${System.currentTimeMillis() + 1}"
        val priorHistory = _aiMessages.value
        _aiMessages.value = priorHistory + userMsg
        _aiLoading.value = true

        viewModelScope.launch {
            try {
                aiRepository.streamReply(
                    prompt = cleanPrompt,
                    history = priorHistory,
                    settings = settings,
                    currentUser = profile,
                    authorizedStudents = authorizedStudents,
                    language = language
                ).collect { partialText ->
                    val updated = _aiMessages.value.toMutableList()
                    val idx = updated.indexOfFirst { it.id == assistantMsgId }
                    val msg = AiChatMessage(id = assistantMsgId, isUser = false, text = partialText)
                    if (idx >= 0) updated[idx] = msg else updated.add(msg)
                    _aiMessages.value = updated
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "AI assistant timed out", e)
                appendAiError(assistantMsgId, "AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "AI assistant failed", e)
                appendAiError(assistantMsgId, e.localizedMessage ?: "Failed to get AI response.")
            } finally {
                _aiLoading.value = false
            }
        }
    }

    private fun appendAiError(msgId: String, message: String) {
        val updated = _aiMessages.value.toMutableList()
        val errMsg = AiChatMessage(id = msgId, isUser = false, text = message, isError = true)
        val idx = updated.indexOfFirst { it.id == msgId }
        if (idx >= 0) updated[idx] = errMsg else updated.add(errMsg)
        _aiMessages.value = updated
    }

    private fun <T> unwrapFirestoreError(error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(VM_TAG, fallback, rootError)
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }
}
