package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.RecordStatus
import com.example.data.model.SchoolClass
import com.example.data.model.Teacher
import com.example.data.model.TeacherAttendanceStatus
import com.example.data.model.UiState
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.viewmodel.FormValidators
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TeachersScreen(
    teachersState: UiState<List<Teacher>>,
    userRole: UserRole,
    currentUid: String,
    isMutating: Boolean,
    openAddImmediately: Boolean,
    onConsumeOpenAdd: () -> Unit,
    onSaveTeacher: (Teacher, Boolean, () -> Unit) -> Unit,
    onUpdateSelfProfile: (String, String, TeacherAttendanceStatus) -> Unit,
    onDeleteTeacher: (Teacher, () -> Unit) -> Unit,
    onRetry: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var attendanceFilter by remember { mutableStateOf<TeacherAttendanceStatus?>(null) }

    var detailTeacher by remember { mutableStateOf<Teacher?>(null) }
    var editingTeacher by remember { mutableStateOf<Teacher?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Teacher?>(null) }

    LaunchedEffect(openAddImmediately) {
        if (openAddImmediately && userRole.canManageTeachers) {
            isCreatingNew = true
            editingTeacher = Teacher(
                joiningDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            )
            onConsumeOpenAdd()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (userRole.canManageTeachers) {
                FloatingActionButton(
                    onClick = {
                        isCreatingNew = true
                        editingTeacher = Teacher(
                            joiningDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.testTag("add_teacher_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = strings.addTeacher)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchTeachersPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teacher_search_input")
            )
            Spacer(Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = attendanceFilter == null,
                        onClick = { attendanceFilter = null },
                        label = { Text(strings.allStatuses) }
                    )
                }
                item {
                    FilterChip(
                        selected = attendanceFilter == TeacherAttendanceStatus.PRESENT,
                        onClick = { attendanceFilter = TeacherAttendanceStatus.PRESENT },
                        label = { Text(strings.present) }
                    )
                }
                item {
                    FilterChip(
                        selected = attendanceFilter == TeacherAttendanceStatus.ON_LEAVE,
                        onClick = { attendanceFilter = TeacherAttendanceStatus.ON_LEAVE },
                        label = { Text(strings.onLeave) }
                    )
                }
                item {
                    FilterChip(
                        selected = attendanceFilter == TeacherAttendanceStatus.ABSENT,
                        onClick = { attendanceFilter = TeacherAttendanceStatus.ABSENT },
                        label = { Text(strings.absent) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            when (teachersState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    ErrorBannerCard(message = teachersState.message, onRetry = onRetry)
                }
                is UiState.Success -> {
                    val filtered = remember(teachersState.data, searchQuery, attendanceFilter) {
                        val q = searchQuery.trim().lowercase(Locale.ROOT)
                        teachersState.data.filter { teacher ->
                            val matchesSearch = q.isEmpty() ||
                                teacher.name.lowercase(Locale.ROOT).contains(q) ||
                                teacher.employeeId.lowercase(Locale.ROOT).contains(q) ||
                                teacher.assignedSubjects.any { it.lowercase(Locale.ROOT).contains(q) }
                            val matchesAtt = attendanceFilter == null || teacher.attendanceEnum == attendanceFilter
                            matchesSearch && matchesAtt
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.School,
                            title = strings.noTeachersFound,
                            subtitle = "Add faculty profiles and assign classes and subjects."
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val twoCols = maxWidth >= 760.dp
                            val rows = if (twoCols) filtered.chunked(2) else filtered.map { listOf(it) }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 88.dp),
                                modifier = Modifier.testTag("teachers_list")
                            ) {
                                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { teacher ->
                                            TeacherCard(
                                                teacher = teacher,
                                                onClick = { detailTeacher = teacher },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (twoCols && rowItems.size == 1) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    detailTeacher?.let { teacher ->
        val isLinkedSelf = userRole == UserRole.TEACHER && teacher.linkedUserUid == currentUid
        TeacherDetailDialog(
            teacher = teacher,
            canManageAll = userRole.canManageTeachers,
            canUpdateSelf = isLinkedSelf,
            onDismiss = { detailTeacher = null },
            onEdit = {
                detailTeacher = null
                isCreatingNew = false
                editingTeacher = teacher
            },
            onDelete = {
                detailTeacher = null
                deleteCandidate = teacher
            },
            onUpdateSelf = { phone, attStatus ->
                onUpdateSelfProfile(teacher.id, phone, attStatus)
                detailTeacher = null
            }
        )
    }

    editingTeacher?.let { teacher ->
        TeacherFormDialog(
            initial = teacher,
            isNew = isCreatingNew,
            isSaving = isMutating,
            onDismiss = { editingTeacher = null },
            onSave = { updated ->
                onSaveTeacher(updated, isCreatingNew) {
                    editingTeacher = null
                }
            }
        )
    }

    deleteCandidate?.let { teacher ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.confirmDelete) },
            text = { Text("Remove ${teacher.name} (${teacher.employeeId}) from faculty records?") },
            confirmButton = {
                Button(
                    onClick = { onDeleteTeacher(teacher) { deleteCandidate = null } },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text(strings.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherCard(
    teacher: Teacher,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (attBg, attFg) = when (teacher.attendanceEnum) {
        TeacherAttendanceStatus.PRESENT -> EmeraldContainer to OnEmeraldContainer
        TeacherAttendanceStatus.ON_LEAVE -> StatusWarningContainer to StatusWarning
        TeacherAttendanceStatus.ABSENT -> StatusDangerContainer to StatusDanger
    }

    Card(
        onClick = onClick,
        modifier = modifier.testTag("teacher_card_${teacher.employeeId}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val initials = teacher.name.trim().split(" ").filter { it.isNotBlank() }.take(2)
                    .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "T" }
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(NavyContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = teacher.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${teacher.employeeId} • ${teacher.qualification}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusBadge(
                    label = teacher.attendanceStatus.replace("_", " "),
                    containerColor = attBg,
                    contentColor = attFg
                )
            }

            if (teacher.assignedSubjects.isNotEmpty() || teacher.assignedClasses.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    teacher.assignedSubjects.take(3).forEach { subj ->
                        StatusBadge(
                            label = subj,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (teacher.assignedClasses.isNotEmpty()) {
                        StatusBadge(
                            label = teacher.assignedClasses.joinToString(", "),
                            containerColor = NavyContainer,
                            contentColor = NavyPrimary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(teacher.phone, style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = teacher.status,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (teacher.statusEnum == RecordStatus.ACTIVE) OnEmeraldContainer else StatusDanger
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherDetailDialog(
    teacher: Teacher,
    canManageAll: Boolean,
    canUpdateSelf: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUpdateSelf: (String, TeacherAttendanceStatus) -> Unit
) {
    val strings = LocalAppStrings.current
    var selfPhone by remember { mutableStateOf(teacher.phone) }
    var selfAtt by remember { mutableStateOf(teacher.attendanceEnum) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 24.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(teacher.name, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${teacher.employeeId} • ${teacher.qualification}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(teacher.phone, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(teacher.email, style = MaterialTheme.typography.bodyMedium)
                }
                Text("Joining Date: ${teacher.joiningDate}", style = MaterialTheme.typography.bodyMedium)
                Text("Status: ${teacher.status} • Attendance: ${teacher.attendanceStatus}", style = MaterialTheme.typography.bodyMedium)

                Text(strings.assignedClasses, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    teacher.assignedClasses.forEach { cls ->
                        StatusBadge(label = cls, containerColor = NavyContainer, contentColor = NavyPrimary)
                    }
                }

                Text(strings.assignedSubjects, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    teacher.assignedSubjects.forEach { sub ->
                        StatusBadge(label = sub, containerColor = EmeraldContainer, contentColor = OnEmeraldContainer)
                    }
                }

                if (canUpdateSelf && !canManageAll) {
                    HorizontalDivider()
                    Text("Update Your Attendance & Contact", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = selfPhone,
                        onValueChange = { selfPhone = it },
                        label = { Text(strings.phone) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TeacherAttendanceStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selfAtt == st,
                                onClick = { selfAtt = st },
                                label = { Text(st.name.replace("_", " ")) }
                            )
                        }
                    }
                    Button(
                        onClick = { onUpdateSelf(selfPhone, selfAtt) },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text(strings.save)
                    }
                }

                if (canManageAll) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = StatusDanger),
                            modifier = Modifier.testTag("delete_teacher_button")
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.delete)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_teacher_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.editTeacher)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherFormDialog(
    initial: Teacher,
    isNew: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Teacher) -> Unit
) {
    val strings = LocalAppStrings.current
    var employeeId by remember { mutableStateOf(initial.employeeId) }
    var name by remember { mutableStateOf(initial.name) }
    var phone by remember { mutableStateOf(initial.phone) }
    var email by remember { mutableStateOf(initial.email) }
    var qualification by remember { mutableStateOf(initial.qualification) }
    var joiningDate by remember { mutableStateOf(initial.joiningDate) }
    var assignedClasses by remember { mutableStateOf(initial.assignedClasses.toSet()) }
    var subjectsText by remember { mutableStateOf(initial.assignedSubjects.joinToString(", ")) }
    var attendanceStatus by remember { mutableStateOf(initial.attendanceEnum) }
    var status by remember { mutableStateOf(initial.statusEnum) }
    var localError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 20.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isNew) strings.addTeacher else strings.editTeacher,
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                if (!localError.isNullOrBlank()) {
                    ErrorBannerCard(message = localError!!)
                }

                OutlinedTextField(
                    value = employeeId,
                    onValueChange = { employeeId = it },
                    label = { Text(strings.employeeId) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_emp_id_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.teacherName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(strings.phone) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_phone_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(strings.email) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("teacher_email_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qualification,
                        onValueChange = { qualification = it },
                        label = { Text(strings.qualification) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("teacher_qual_input")
                    )
                    OutlinedTextField(
                        value = joiningDate,
                        onValueChange = { joiningDate = it },
                        label = { Text(strings.joiningDate) },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("teacher_join_date_input")
                    )
                }

                OutlinedTextField(
                    value = subjectsText,
                    onValueChange = { subjectsText = it },
                    label = { Text(strings.assignedSubjects) },
                    placeholder = { Text("Mathematics, Science, English") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(strings.assignedClasses, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SchoolClass.allLabels.forEach { cls ->
                        val selected = cls in assignedClasses
                        FilterChip(
                            selected = selected,
                            onClick = {
                                assignedClasses = if (selected) assignedClasses - cls else assignedClasses + cls
                            },
                            label = { Text(cls) }
                        )
                    }
                }

                Text(strings.attendanceStatus, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TeacherAttendanceStatus.entries.forEach { att ->
                        FilterChip(
                            selected = attendanceStatus == att,
                            onClick = { attendanceStatus = att },
                            label = { Text(att.name.replace("_", " ")) }
                        )
                    }
                }

                Text(strings.status, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RecordStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.name) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        modifier = Modifier.testTag("save_teacher_button"),
                        onClick = {
                            val subjects = subjectsText.split(",").map { it.trim() }.filter { it.isNotBlank() }
                            val candidate = initial.copy(
                                employeeId = employeeId,
                                name = name,
                                phone = phone,
                                email = email,
                                qualification = qualification,
                                joiningDate = joiningDate,
                                assignedClasses = assignedClasses.toList(),
                                assignedSubjects = subjects,
                                attendanceStatus = attendanceStatus.name,
                                status = status.name
                            )
                            val err = FormValidators.validateTeacher(candidate)
                            if (err != null) {
                                localError = err
                            } else {
                                localError = null
                                onSave(candidate)
                            }
                        }
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(strings.save)
                    }
                }
            }
        }
    }
}
