package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.MarkChatUnread
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.RecordStatus
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer

@Composable
fun RolesAccessScreen(
    usersState: UiState<List<UserProfile>>,
    studentsState: UiState<List<Student>>,
    currentRole: UserRole,
    isMutating: Boolean,
    onUpdateUserRole: (String, UserRole, RecordStatus, List<String>, () -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    var editingUser by remember { mutableStateOf<UserProfile?>(null) }
    val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("roles_screen_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(strings.rolePermissionsTitle, style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Firestore Security Rules enforce permissions server-side: Super Admins manage all records and roles; Reception Staff manage admissions and student records; Teachers view students/faculty and update their own profile; Parents only access their linked children.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (!currentRole.canManageRoles) {
            item {
                ErrorBannerCard(message = strings.permissionDeniedBanner)
            }
        } else {
            when (usersState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item { ErrorBannerCard(message = usersState.message) }
                }
                is UiState.Success -> {
                    if (usersState.data.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = "No users registered yet",
                                subtitle = "Signed-in users appear here for role assignment and parent-child linking."
                            )
                        }
                    } else {
                        items(usersState.data, key = { it.userId }) { user ->
                            Card(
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
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(user.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                user.email,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        RoleBadge(role = user.roleEnum)
                                    }
                                    if (user.linkedStudentIds.isNotEmpty()) {
                                        val linkedNames = user.linkedStudentIds.mapNotNull { id ->
                                            allStudents.firstOrNull { it.id == id }?.name
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.tertiary)
                                            Text(
                                                text = "${strings.linkChildren}: ${linkedNames.joinToString(", ").ifBlank { "${user.linkedStudentIds.size} linked" }}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = { editingUser = user },
                                            modifier = Modifier.testTag("edit_role_${user.userId}")
                                        ) {
                                            Icon(Icons.Rounded.ManageAccounts, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Assign Role & Children")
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

    editingUser?.let { targetUser ->
        RoleEditDialog(
            user = targetUser,
            allStudents = allStudents,
            isSaving = isMutating,
            onDismiss = { editingUser = null },
            onSave = { newRole, newStatus, linkedIds ->
                onUpdateUserRole(targetUser.userId, newRole, newStatus, linkedIds) {
                    editingUser = null
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoleEditDialog(
    user: UserProfile,
    allStudents: List<Student>,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (UserRole, RecordStatus, List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    var role by remember { mutableStateOf(user.roleEnum) }
    var status by remember { mutableStateOf(user.statusEnum) }
    var linkedIds by remember { mutableStateOf(user.linkedStudentIds.toSet()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.displayName, style = MaterialTheme.typography.titleLarge)
                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()

                Text("Assigned Role", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserRole.entries.forEach { candidateRole ->
                        FilterChip(
                            selected = role == candidateRole,
                            onClick = { role = candidateRole },
                            label = { Text(strings.roleLabel(candidateRole)) }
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

                if (role == UserRole.PARENT && allStudents.isNotEmpty()) {
                    HorizontalDivider()
                    Text("${strings.linkChildren} (Max 10)", style = MaterialTheme.typography.labelLarge)
                    allStudents.forEach { student ->
                        val checked = student.id in linkedIds
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    linkedIds = if (isChecked) {
                                        (linkedIds + student.id).take(10).toSet()
                                    } else {
                                        linkedIds - student.id
                                    }
                                }
                            )
                            Column {
                                Text(student.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    "${student.className}-${student.section} • ${student.admissionNumber}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text(strings.cancel) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = !isSaving,
                        onClick = { onSave(role, status, linkedIds.toList()) }
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@Composable
fun SchoolSettingsScreen(
    settingsState: UiState<SchoolSettings>,
    userRole: UserRole,
    isMutating: Boolean,
    onSaveSettings: (SchoolSettings) -> Unit
) {
    val strings = LocalAppStrings.current

    when (settingsState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(16.dp)) {
                ErrorBannerCard(message = settingsState.message)
            }
        }
        is UiState.Success -> {
            val s = settingsState.data
            var schoolName by remember(s) { mutableStateOf(s.schoolName) }
            var location by remember(s) { mutableStateOf(s.location) }
            var medium by remember(s) { mutableStateOf(s.medium) }
            var classesRange by remember(s) { mutableStateOf(s.classesRange) }
            var schoolType by remember(s) { mutableStateOf(s.schoolType) }
            var academicSession by remember(s) { mutableStateOf(s.academicSession) }
            var principalName by remember(s) { mutableStateOf(s.principalName.orEmpty()) }
            var contactPhone by remember(s) { mutableStateOf(s.contactPhone.orEmpty()) }
            var contactEmail by remember(s) { mutableStateOf(s.contactEmail.orEmpty()) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.School, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.schoolProfileTitle, style = MaterialTheme.typography.titleMedium)
                        }

                        val canEdit = userRole.canEditSettings
                        OutlinedTextField(
                            value = schoolName,
                            onValueChange = { schoolName = it },
                            label = { Text("School Name") },
                            readOnly = !canEdit,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text(strings.locationLabel) },
                            readOnly = !canEdit,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = medium,
                                onValueChange = { medium = it },
                                label = { Text(strings.medium) },
                                readOnly = !canEdit,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = academicSession,
                                onValueChange = { academicSession = it },
                                label = { Text(strings.academicSession) },
                                readOnly = !canEdit,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = classesRange,
                                onValueChange = { classesRange = it },
                                label = { Text(strings.classesOffered) },
                                readOnly = !canEdit,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = schoolType,
                                onValueChange = { schoolType = it },
                                label = { Text(strings.schoolType) },
                                readOnly = !canEdit,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = principalName,
                            onValueChange = { principalName = it },
                            label = { Text("Principal / Director Name") },
                            readOnly = !canEdit,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = { Text(strings.phone) },
                                readOnly = !canEdit,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = contactEmail,
                                onValueChange = { contactEmail = it },
                                label = { Text(strings.email) },
                                readOnly = !canEdit,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (canEdit) {
                            Button(
                                enabled = !isMutating,
                                onClick = {
                                    onSaveSettings(
                                        s.copy(
                                            schoolName = schoolName,
                                            location = location,
                                            medium = medium,
                                            classesRange = classesRange,
                                            schoolType = schoolType,
                                            academicSession = academicSession,
                                            principalName = principalName.takeIf { it.isNotBlank() },
                                            contactPhone = contactPhone.takeIf { it.isNotBlank() },
                                            contactEmail = contactEmail.takeIf { it.isNotBlank() }
                                        )
                                    )
                                },
                                modifier = Modifier.align(Alignment.End).testTag("save_settings_button")
                            ) {
                                Text(strings.save)
                            }
                        }
                    }
                }

                // Honest WhatsApp Integration Preparation Card
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.MarkChatUnread, contentDescription = null, tint = StatusWarning)
                                Text(strings.whatsappPrepTitle, style = MaterialTheme.typography.titleMedium)
                            }
                            StatusBadge(
                                label = "Not Configured",
                                containerColor = StatusWarningContainer,
                                contentColor = StatusWarning
                            )
                        }
                        Text(
                            text = strings.whatsappNotConfigured,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Planned Phase 2 Templates: Attendance Alert, Homework Dispatch, Fee Reminder, Admission Follow-Up. Access tokens are never stored in the Android client.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
