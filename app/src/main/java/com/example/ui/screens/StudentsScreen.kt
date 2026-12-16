package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.Gender
import com.example.data.model.RecordStatus
import com.example.data.model.SchoolClass
import com.example.data.model.Student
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
import com.example.ui.viewmodel.FormValidators
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StudentsScreen(
    studentsState: UiState<List<Student>>,
    userRole: UserRole,
    isMutating: Boolean,
    openAddImmediately: Boolean,
    onConsumeOpenAdd: () -> Unit,
    onSaveStudent: (Student, Boolean, () -> Unit) -> Unit,
    onDeleteStudent: (Student, () -> Unit) -> Unit,
    onRetry: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf<String?>(null) }
    var selectedStatus by remember { mutableStateOf<RecordStatus?>(null) }

    var detailStudent by remember { mutableStateOf<Student?>(null) }
    var editingStudent by remember { mutableStateOf<Student?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<Student?>(null) }

    LaunchedEffect(openAddImmediately) {
        if (openAddImmediately && userRole.canCreateOrEditStudents) {
            isCreatingNew = true
            editingStudent = Student(
                admissionDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            )
            onConsumeOpenAdd()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (userRole.canCreateOrEditStudents) {
                FloatingActionButton(
                    onClick = {
                        isCreatingNew = true
                        editingStudent = Student(
                            admissionDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.testTag("add_student_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = strings.addStudent)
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
                placeholder = { Text(strings.searchStudentsPlaceholder) },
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
                    .testTag("student_search_input")
            )
            Spacer(Modifier.height(10.dp))

            // Class & Status Filters
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text(strings.allStatuses) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedStatus == RecordStatus.ACTIVE,
                        onClick = { selectedStatus = RecordStatus.ACTIVE },
                        label = { Text(strings.active) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedStatus == RecordStatus.INACTIVE,
                        onClick = { selectedStatus = RecordStatus.INACTIVE },
                        label = { Text(strings.inactive) }
                    )
                }
                item {
                    FilterChip(
                        selected = selectedClass == null,
                        onClick = { selectedClass = null },
                        label = { Text(strings.allClasses) }
                    )
                }
                items(SchoolClass.allLabels) { cls ->
                    FilterChip(
                        selected = selectedClass == cls,
                        onClick = { selectedClass = if (selectedClass == cls) null else cls },
                        label = { Text(cls) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            when (studentsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is UiState.Error -> {
                    ErrorBannerCard(message = studentsState.message, onRetry = onRetry)
                }
                is UiState.Success -> {
                    val filtered = remember(studentsState.data, searchQuery, selectedClass, selectedStatus) {
                        val q = searchQuery.trim().lowercase(Locale.ROOT)
                        studentsState.data.filter { student ->
                            val matchesSearch = q.isEmpty() ||
                                student.name.lowercase(Locale.ROOT).contains(q) ||
                                student.admissionNumber.lowercase(Locale.ROOT).contains(q) ||
                                student.fatherName.lowercase(Locale.ROOT).contains(q) ||
                                student.parentMobile.contains(q)
                            val matchesClass = selectedClass == null || student.className == selectedClass
                            val matchesStatus = selectedStatus == null || student.statusEnum == selectedStatus
                            matchesSearch && matchesClass && matchesStatus
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyStateCard(
                            icon = Icons.Rounded.Groups,
                            title = strings.noStudentsFound,
                            subtitle = if (userRole == UserRole.PARENT) {
                                "Only students linked to your parent account appear here."
                            } else {
                                "Tap + to admit a new student or adjust your filters."
                            }
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val twoColumns = maxWidth >= 760.dp
                            val rows = if (twoColumns) filtered.chunked(2) else filtered.map { listOf(it) }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 88.dp),
                                modifier = Modifier.testTag("students_list")
                            ) {
                                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        rowItems.forEach { student ->
                                            StudentCard(
                                                student = student,
                                                onClick = { detailStudent = student },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                        if (twoColumns && rowItems.size == 1) {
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

    detailStudent?.let { student ->
        StudentProfileDialog(
            student = student,
            canEdit = userRole.canCreateOrEditStudents,
            canDelete = userRole.canDeleteStudents,
            onDismiss = { detailStudent = null },
            onEdit = {
                detailStudent = null
                isCreatingNew = false
                editingStudent = student
            },
            onDelete = {
                detailStudent = null
                deleteCandidate = student
            }
        )
    }

    editingStudent?.let { student ->
        StudentFormDialog(
            initial = student,
            isNew = isCreatingNew,
            isSaving = isMutating,
            onDismiss = { editingStudent = null },
            onSave = { updated ->
                onSaveStudent(updated, isCreatingNew) {
                    editingStudent = null
                }
            }
        )
    }

    deleteCandidate?.let { student ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text(strings.confirmDelete) },
            text = { Text("Remove ${student.name} (Adm# ${student.admissionNumber}) from student records?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteStudent(student) { deleteCandidate = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusDanger)
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun StudentCard(
    student: Student,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = student.statusEnum == RecordStatus.ACTIVE
    Card(
        onClick = onClick,
        modifier = modifier.testTag("student_card_${student.admissionNumber}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StudentAvatar(name = student.name, photoUri = student.photoUri, sizeDp = 48)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = student.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    StatusBadge(
                        label = student.status,
                        containerColor = if (active) EmeraldContainer else StatusDangerContainer,
                        contentColor = if (active) OnEmeraldContainer else StatusDanger
                    )
                }
                Text(
                    text = "${student.className} - ${student.section} • Roll #${student.rollNumber} • ${student.admissionNumber}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "F: ${student.fatherName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = student.parentMobile,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentAvatar(name: String, photoUri: String?, sizeDp: Int) {
    if (!photoUri.isNullOrBlank()) {
        AsyncImage(
            model = Uri.parse(photoUri),
            contentDescription = "$name photograph",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
        )
    } else {
        val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "S" }
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape)
                .background(NavyContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NavyPrimary
            )
        }
    }
}

@Composable
private fun StudentProfileDialog(
    student: Student,
    canEdit: Boolean,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalAppStrings.current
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        StudentAvatar(name = student.name, photoUri = student.photoUri, sizeDp = 56)
                        Column {
                            Text(student.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                "${student.className} - ${student.section} • ${student.admissionNumber}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()

                ProfileRow(strings.fatherName, student.fatherName)
                ProfileRow(strings.motherName, student.motherName)
                ProfileRow(strings.dob, student.dob)
                ProfileRow(strings.gender, student.gender)
                ProfileRow(strings.rollNumber, student.rollNumber)
                ProfileRow(strings.parentMobile, student.parentMobile)
                if (!student.parentEmail.isNullOrBlank()) {
                    ProfileRow(strings.parentEmailOptional, student.parentEmail)
                }
                ProfileRow(strings.address, student.address)
                ProfileRow(strings.admissionDate, student.admissionDate)
                ProfileRow(strings.status, student.status)

                if (canEdit || canDelete) {
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canDelete) {
                            TextButton(
                                onClick = onDelete,
                                colors = ButtonDefaults.textButtonColors(contentColor = StatusDanger),
                                modifier = Modifier.testTag("delete_student_button")
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.delete)
                            }
                        }
                        if (canEdit) {
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = onEdit,
                                modifier = Modifier.testTag("edit_student_button")
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.editStudent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StudentFormDialog(
    initial: Student,
    isNew: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (Student) -> Unit
) {
    val strings = LocalAppStrings.current
    var admissionNumber by remember { mutableStateOf(initial.admissionNumber) }
    var name by remember { mutableStateOf(initial.name) }
    var fatherName by remember { mutableStateOf(initial.fatherName) }
    var motherName by remember { mutableStateOf(initial.motherName) }
    var dob by remember { mutableStateOf(initial.dob) }
    var gender by remember { mutableStateOf(initial.genderEnum) }
    var className by remember { mutableStateOf(initial.className) }
    var section by remember { mutableStateOf(initial.section) }
    var rollNumber by remember { mutableStateOf(initial.rollNumber) }
    var parentMobile by remember { mutableStateOf(initial.parentMobile) }
    var parentEmail by remember { mutableStateOf(initial.parentEmail.orEmpty()) }
    var address by remember { mutableStateOf(initial.address) }
    var admissionDate by remember { mutableStateOf(initial.admissionDate) }
    var status by remember { mutableStateOf(initial.statusEnum) }
    var photoUri by remember { mutableStateOf(initial.photoUri) }
    var classMenuExpanded by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            photoUri = uri.toString()
        }
    }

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
                        text = if (isNew) strings.addStudent else strings.editStudent,
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                if (!localError.isNullOrBlank()) {
                    ErrorBannerCard(message = localError!!)
                }

                // Zero-permission Photo Picker Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (!photoUri.isNullOrBlank()) {
                        StudentAvatar(name = name, photoUri = photoUri, sizeDp = 56)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.pickPhoto)
                    }
                    if (!photoUri.isNullOrBlank()) {
                        TextButton(onClick = { photoUri = null }) {
                            Text(strings.clearPhoto)
                        }
                    }
                }

                OutlinedTextField(
                    value = admissionNumber,
                    onValueChange = { admissionNumber = it },
                    label = { Text(strings.admissionNo) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_adm_no_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.studentName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_name_input")
                )
                OutlinedTextField(
                    value = fatherName,
                    onValueChange = { fatherName = it },
                    label = { Text(strings.fatherName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_father_input")
                )
                OutlinedTextField(
                    value = motherName,
                    onValueChange = { motherName = it },
                    label = { Text(strings.motherName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_mother_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text(strings.dob) },
                        placeholder = { Text("2016-05-14") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("student_dob_input")
                    )
                    OutlinedTextField(
                        value = admissionDate,
                        onValueChange = { admissionDate = it },
                        label = { Text(strings.admissionDate) },
                        placeholder = { Text("2026-04-01") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("student_adm_date_input")
                    )
                }

                Text(strings.gender, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g.name) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.weight(1.2f)) {
                        OutlinedButton(
                            onClick = { classMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth().height(56.dp)
                        ) {
                            Text("${strings.classLabel}: $className")
                        }
                        DropdownMenu(
                            expanded = classMenuExpanded,
                            onDismissRequest = { classMenuExpanded = false }
                        ) {
                            SchoolClass.allLabels.forEach { cls ->
                                DropdownMenuItem(
                                    text = { Text(cls) },
                                    onClick = {
                                        className = cls
                                        classMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = section,
                        onValueChange = { section = it },
                        label = { Text(strings.sectionLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(0.7f).testTag("student_section_input")
                    )
                    OutlinedTextField(
                        value = rollNumber,
                        onValueChange = { rollNumber = it },
                        label = { Text(strings.rollNumber) },
                        singleLine = true,
                        modifier = Modifier.weight(0.8f).testTag("student_roll_input")
                    )
                }

                OutlinedTextField(
                    value = parentMobile,
                    onValueChange = { parentMobile = it },
                    label = { Text(strings.parentMobile) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("student_mobile_input")
                )
                OutlinedTextField(
                    value = parentEmail,
                    onValueChange = { parentEmail = it },
                    label = { Text(strings.parentEmailOptional) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(strings.address) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("student_address_input")
                )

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
                        modifier = Modifier.testTag("save_student_button"),
                        onClick = {
                            val candidate = initial.copy(
                                admissionNumber = admissionNumber,
                                name = name,
                                fatherName = fatherName,
                                motherName = motherName,
                                dob = dob,
                                gender = gender.name,
                                className = className,
                                section = section,
                                rollNumber = rollNumber,
                                parentMobile = parentMobile,
                                parentEmail = parentEmail.trim().takeIf { it.isNotEmpty() },
                                address = address,
                                photoUri = photoUri,
                                admissionDate = admissionDate,
                                status = status.name
                            )
                            val err = FormValidators.validateStudent(candidate)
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
