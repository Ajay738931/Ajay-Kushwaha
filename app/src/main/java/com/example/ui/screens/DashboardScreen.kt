package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.DashboardMetrics
import com.example.data.model.SchoolNotice
import com.example.data.model.Student
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.AttendanceDonutCard
import com.example.ui.components.ClassEnrollmentBarChart
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.RoleBadge
import com.example.ui.components.StatusBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusDanger
import com.example.ui.theme.StatusDangerContainer
import com.example.ui.theme.StatusInfo
import com.example.ui.theme.StatusInfoContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    userProfile: UserProfile,
    metrics: DashboardMetrics,
    studentsState: UiState<List<Student>>,
    noticesState: UiState<List<SchoolNotice>>,
    activitiesState: UiState<List<ActivityLog>>,
    onNavigateStudents: () -> Unit,
    onQuickAddStudent: () -> Unit,
    onNavigateTeachers: () -> Unit,
    onQuickAddTeacher: () -> Unit,
    onNavigateRoles: () -> Unit,
    onNavigateAi: () -> Unit,
    onPublishNotice: (SchoolNotice) -> Unit
) {
    val strings = LocalAppStrings.current
    val role = userProfile.roleEnum
    val inrFormat = remember {
        NumberFormat.getCurrencyInstance(
            Locale.Builder().setLanguage("en").setRegion("IN").build()
        ).apply { maximumFractionDigits = 0 }
    }
    var showAddNoticeDialog by remember { mutableStateOf(false) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 1000.dp -> 4
            maxWidth >= 600.dp -> 2
            else -> 2
        }
        val isWideCharts = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dashboard_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome & Role Banner
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.dashboardTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${userProfile.displayName} • ${strings.schoolName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        RoleBadge(role = role)
                    }
                }
            }

            // Quick Actions (Role-Gated, Zero Dead-End Buttons)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.quickActions,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (role.canCreateOrEditStudents) {
                            Button(
                                onClick = onQuickAddStudent,
                                modifier = Modifier.testTag("quick_add_student"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.addStudent)
                            }
                        }
                        if (role.canManageTeachers) {
                            FilledTonalButton(
                                onClick = onQuickAddTeacher,
                                modifier = Modifier.testTag("quick_add_teacher")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.addTeacher)
                            }
                        }
                        if (role.canManageRoles) {
                            FilledTonalButton(
                                onClick = onNavigateRoles,
                                modifier = Modifier.testTag("quick_manage_roles")
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.manageRoles)
                            }
                        }
                        FilledTonalButton(
                            onClick = onNavigateAi,
                            modifier = Modifier.testTag("quick_ask_ai")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.askAiAssistant)
                        }
                    }
                }
            }

            // KPI Grid (8 core dashboard metrics for Staff; child-scoped metrics for Parents)
            item {
                val kpiItems = buildList {
                    add(
                        Triple(
                            strings.totalStudents,
                            metrics.totalStudents.toString(),
                            "${metrics.activeStudents} ${strings.active}"
                        ) to Triple(Icons.Rounded.Groups, NavyPrimary, NavyContainer)
                    )
                    if (role.canViewTeachers) {
                        add(
                            Triple(
                                strings.totalTeachers,
                                metrics.totalTeachers.toString(),
                                "${metrics.presentTeachers} ${strings.present}"
                            ) to Triple(Icons.Rounded.School, EmeraldAccent, EmeraldContainer)
                        )
                    }
                    add(
                        Triple(
                            strings.todayAttendance,
                            "${metrics.todayAttendancePercent}%",
                            "${metrics.presentStudentsToday} / ${metrics.presentStudentsToday + metrics.absentStudentsToday}"
                        ) to Triple(Icons.Rounded.HowToReg, StatusInfo, StatusInfoContainer)
                    )
                    add(
                        Triple(
                            strings.presentStudents,
                            metrics.presentStudentsToday.toString(),
                            strings.present
                        ) to Triple(Icons.Rounded.CheckCircle, EmeraldAccent, EmeraldContainer)
                    )
                    add(
                        Triple(
                            strings.absentStudents,
                            metrics.absentStudentsToday.toString(),
                            strings.absent
                        ) to Triple(Icons.Rounded.Cancel, StatusDanger, StatusDangerContainer)
                    )
                    if (role.isStaff) {
                        add(
                            Triple(
                                strings.admissionEnquiries,
                                metrics.totalAdmissionEnquiries.toString(),
                                "Nursery – Class 8"
                            ) to Triple(Icons.AutoMirrored.Rounded.EventNote, StatusWarning, StatusWarningContainer)
                        )
                    }
                    if (role == UserRole.SUPER_ADMIN || role == UserRole.RECEPTION_STAFF || role == UserRole.PARENT) {
                        add(
                            Triple(
                                strings.monthlyFeeCollection,
                                inrFormat.format(metrics.monthlyFeeCollection),
                                "Session 2026-27"
                            ) to Triple(Icons.Rounded.AccountBalanceWallet, EmeraldAccent, EmeraldContainer)
                        )
                        add(
                            Triple(
                                strings.pendingFees,
                                inrFormat.format(metrics.pendingFees),
                                "Due balance"
                            ) to Triple(Icons.Rounded.PendingActions, StatusWarning, StatusWarningContainer)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    kpiItems.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { (textTriple, styleTriple) ->
                                KpiMetricCard(
                                    title = textTriple.first,
                                    value = textTriple.second,
                                    subtitle = textTriple.third,
                                    icon = styleTriple.first,
                                    accentColor = styleTriple.second,
                                    accentContainer = styleTriple.third,
                                    modifier = Modifier.weight(1f),
                                    onClick = when (textTriple.first) {
                                        strings.totalStudents -> onNavigateStudents
                                        strings.totalTeachers -> onNavigateTeachers
                                        else -> null
                                    }
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Parent Linked Children Section (if Parent)
            if (role == UserRole.PARENT) {
                item {
                    val linked = (studentsState as? UiState.Success)?.data.orEmpty()
                    Card(
                        shape = MaterialTheme.shapes.medium,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = strings.linkChildren,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (linked.isEmpty()) {
                                Text(
                                    text = "No students are linked to your account yet. Contact Sunrise Education Academy reception to link your child's admission profile.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                linked.forEach { child ->
                                    Surface(
                                        onClick = onNavigateStudents,
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(child.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "${child.className} - ${child.section} • Adm# ${child.admissionNumber}",
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            StatusBadge(
                                                label = child.status,
                                                containerColor = EmeraldContainer,
                                                contentColor = Color(0xFF064E3B)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Charts (Staff)
            if (role.isStaff) {
                item {
                    if (isWideCharts) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ClassEnrollmentBarChart(
                                title = strings.classEnrollmentChart,
                                classCounts = metrics.classCounts,
                                modifier = Modifier.weight(1.4f)
                            )
                            AttendanceDonutCard(
                                title = strings.todayAttendance,
                                presentCount = metrics.presentStudentsToday,
                                absentCount = metrics.absentStudentsToday,
                                presentLabel = strings.present,
                                absentLabel = strings.absent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            ClassEnrollmentBarChart(
                                title = strings.classEnrollmentChart,
                                classCounts = metrics.classCounts,
                                modifier = Modifier.fillMaxWidth()
                            )
                            AttendanceDonutCard(
                                title = strings.todayAttendance,
                                presentCount = metrics.presentStudentsToday,
                                absentCount = metrics.absentStudentsToday,
                                presentLabel = strings.present,
                                absentLabel = strings.absent,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            // Upcoming Events & Notices + Recent Activities
            item {
                val notices = (noticesState as? UiState.Success)?.data.orEmpty()
                val activities = (activitiesState as? UiState.Success)?.data.orEmpty()

                if (isWideCharts && role.isStaff) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        UpcomingEventsCard(
                            notices = notices,
                            canCreateNotice = role == UserRole.SUPER_ADMIN || role == UserRole.RECEPTION_STAFF,
                            onAddClick = { showAddNoticeDialog = true },
                            modifier = Modifier.weight(1f)
                        )
                        RecentActivitiesCard(
                            activities = activities,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        UpcomingEventsCard(
                            notices = notices,
                            canCreateNotice = role == UserRole.SUPER_ADMIN || role == UserRole.RECEPTION_STAFF,
                            onAddClick = { showAddNoticeDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (role.isStaff) {
                            RecentActivitiesCard(
                                activities = activities,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddNoticeDialog) {
        AddNoticeDialog(
            onDismiss = { showAddNoticeDialog = false },
            onSave = { notice ->
                onPublishNotice(notice)
                showAddNoticeDialog = false
            }
        )
    }
}

@Composable
private fun UpcomingEventsCard(
    notices: List<SchoolNotice>,
    canCreateNotice: Boolean,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(strings.upcomingEvents, style = MaterialTheme.typography.titleMedium)
                }
                if (canCreateNotice) {
                    TextButton(onClick = onAddClick, modifier = Modifier.testTag("add_notice_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Publish")
                    }
                }
            }

            if (notices.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.CalendarMonth,
                    title = strings.noEventsYet,
                    subtitle = "Published school notices and events will appear here."
                )
            } else {
                notices.take(5).forEach { notice ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusBadge(
                                    label = notice.eventDate,
                                    containerColor = NavyContainer,
                                    contentColor = NavyPrimary
                                )
                            }
                            Text(
                                text = notice.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActivitiesCard(
    activities: List<ActivityLog>,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.US) }

    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.History, contentDescription = null, tint = EmeraldAccent)
                Text(strings.recentActivities, style = MaterialTheme.typography.titleMedium)
            }

            if (activities.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = strings.noActivitiesYet,
                    subtitle = "Admissions, teacher updates, and role changes appear here."
                )
            } else {
                activities.take(6).forEach { log ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = log.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        val ts = log.createdAt?.toDate() ?: Date()
                        Text(
                            text = timeFmt.format(ts),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddNoticeDialog(
    onDismiss: () -> Unit,
    onSave: (SchoolNotice) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var eventDate by remember {
        mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
    }
    var audience by remember { mutableStateOf("ALL") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish School Event / Notice") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it },
                    label = { Text("Event Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "PARENTS", "STAFF").forEach { aud ->
                        FilledTonalButton(
                            onClick = { audience = aud },
                            colors = if (audience == aud) {
                                ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            } else ButtonDefaults.filledTonalButtonColors()
                        ) {
                            Text(aud)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        SchoolNotice(
                            title = title,
                            description = description,
                            eventDate = eventDate,
                            category = "EVENT",
                            audience = audience
                        )
                    )
                },
                enabled = title.trim().length >= 2 && description.trim().length >= 2
            ) {
                Text("Publish")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
