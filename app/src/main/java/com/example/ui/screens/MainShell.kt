package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.localization.LocalAppStrings
import com.example.ui.components.DemoModeBanner
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.RoleBadge
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NavyPrimary
import com.example.ui.viewmodel.SchoolViewModel
import kotlinx.coroutines.launch

enum class SchoolDestination {
    DASHBOARD,
    STUDENTS,
    TEACHERS,
    ROLES,
    AI_ASSISTANT,
    SETTINGS
}

private data class NavEntry(
    val destination: SchoolDestination,
    val label: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    viewModel: SchoolViewModel,
    isDemoMode: Boolean,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onSignOutOrExitDemo: () -> Unit
) {
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.currentUserProfile.collectAsStateWithLifecycle()
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle()
    val studentsState by viewModel.studentsState.collectAsStateWithLifecycle()
    val teachersState by viewModel.teachersState.collectAsStateWithLifecycle()
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val activitiesState by viewModel.activitiesState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val aiMessages by viewModel.aiMessages.collectAsStateWithLifecycle()
    val aiLoading by viewModel.aiLoading.collectAsStateWithLifecycle()

    var currentDestination by rememberSaveable { mutableStateOf(SchoolDestination.DASHBOARD) }
    var openAddStudentOnNav by remember { mutableStateOf(false) }
    var openAddTeacherOnNav by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        feedback?.let { item ->
            snackbarHostState.showSnackbar(item.message)
            viewModel.clearFeedback()
        }
    }

    // Back button returns to Dashboard from any secondary screen
    BackHandler(enabled = currentDestination != SchoolDestination.DASHBOARD) {
        currentDestination = SchoolDestination.DASHBOARD
    }

    when (val prof = profileState) {
        is UiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator()
                    Text("Loading school workspace...", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    ErrorBannerCard(message = prof.message)
                    Surface(
                        onClick = onSignOutOrExitDemo,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = strings.navSignOut,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
        is UiState.Success -> {
            val userProfile = prof.data
            val role = userProfile.roleEnum

            // Ensure destination stays permitted if demo role switches
            LaunchedEffect(role) {
                if (currentDestination == SchoolDestination.TEACHERS && !role.canViewTeachers) {
                    currentDestination = SchoolDestination.DASHBOARD
                }
                if (currentDestination == SchoolDestination.ROLES && !role.canManageRoles) {
                    currentDestination = SchoolDestination.DASHBOARD
                }
            }

            val navEntries = remember(role, strings) {
                buildList {
                    add(NavEntry(SchoolDestination.DASHBOARD, strings.navDashboard, Icons.Rounded.Dashboard))
                    add(NavEntry(SchoolDestination.STUDENTS, strings.navStudents, Icons.Rounded.Groups))
                    if (role.canViewTeachers) {
                        add(NavEntry(SchoolDestination.TEACHERS, strings.navTeachers, Icons.Rounded.School))
                    }
                    if (role.canManageRoles) {
                        add(NavEntry(SchoolDestination.ROLES, strings.navRoles, Icons.Rounded.AdminPanelSettings))
                    }
                    add(NavEntry(SchoolDestination.AI_ASSISTANT, strings.navAiAssistant, Icons.Rounded.AutoAwesome))
                    add(NavEntry(SchoolDestination.SETTINGS, strings.navSettings, Icons.Rounded.Settings))
                }
            }

            val currentTitle = navEntries.firstOrNull { it.destination == currentDestination }?.label
                ?: strings.navDashboard

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isPermanentDrawer = maxWidth >= 840.dp

                val mainScaffold: @Composable () -> Unit = {
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing,
                        containerColor = MaterialTheme.colorScheme.background,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = NavyPrimary,
                                    contentColor = Color.White
                                )
                            }
                        },
                        topBar = {
                            Column {
                                TopAppBar(
                                    title = {
                                        Text(
                                            text = currentTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    navigationIcon = {
                                        if (!isPermanentDrawer) {
                                            IconButton(
                                                onClick = { scope.launch { drawerState.open() } },
                                                modifier = Modifier.testTag("open_sidebar_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Menu,
                                                    contentDescription = stringResource(id = R.string.cd_open_drawer)
                                                )
                                            }
                                        }
                                    },
                                    actions = {
                                        LanguageTogglePill(
                                            currentLanguage = currentLanguage,
                                            onLanguageChange = onLanguageChange,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        titleContentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                if (isDemoMode) {
                                    DemoModeBanner(
                                        currentRole = role,
                                        onRoleSelected = { newRole -> viewModel.switchDemoRole(newRole) },
                                        onExitDemo = onSignOutOrExitDemo
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            Crossfade(targetState = currentDestination, label = "screen_crossfade") { dest ->
                                when (dest) {
                                    SchoolDestination.DASHBOARD -> DashboardScreen(
                                        userProfile = userProfile,
                                        metrics = metrics,
                                        studentsState = studentsState,
                                        noticesState = noticesState,
                                        activitiesState = activitiesState,
                                        onNavigateStudents = { currentDestination = SchoolDestination.STUDENTS },
                                        onQuickAddStudent = {
                                            openAddStudentOnNav = true
                                            currentDestination = SchoolDestination.STUDENTS
                                        },
                                        onNavigateTeachers = {
                                            if (role.canViewTeachers) currentDestination = SchoolDestination.TEACHERS
                                        },
                                        onQuickAddTeacher = {
                                            if (role.canManageTeachers) {
                                                openAddTeacherOnNav = true
                                                currentDestination = SchoolDestination.TEACHERS
                                            }
                                        },
                                        onNavigateRoles = {
                                            if (role.canManageRoles) currentDestination = SchoolDestination.ROLES
                                        },
                                        onNavigateAi = { currentDestination = SchoolDestination.AI_ASSISTANT },
                                        onPublishNotice = { notice -> viewModel.addNotice(notice) }
                                    )
                                    SchoolDestination.STUDENTS -> StudentsScreen(
                                        studentsState = studentsState,
                                        userRole = role,
                                        isMutating = isMutating,
                                        openAddImmediately = openAddStudentOnNav,
                                        onConsumeOpenAdd = { openAddStudentOnNav = false },
                                        onSaveStudent = { st, isNew, cb -> viewModel.saveStudent(st, isNew, cb) },
                                        onDeleteStudent = { st, cb -> viewModel.deleteStudent(st, cb) }
                                    )
                                    SchoolDestination.TEACHERS -> TeachersScreen(
                                        teachersState = teachersState,
                                        userRole = role,
                                        currentUid = userProfile.userId,
                                        isMutating = isMutating,
                                        openAddImmediately = openAddTeacherOnNav,
                                        onConsumeOpenAdd = { openAddTeacherOnNav = false },
                                        onSaveTeacher = { tch, isNew, cb -> viewModel.saveTeacher(tch, isNew, cb) },
                                        onUpdateSelfProfile = { id, phone, att ->
                                            viewModel.updateTeacherSelf(id, phone, att)
                                        },
                                        onDeleteTeacher = { tch, cb -> viewModel.deleteTeacher(tch, cb) }
                                    )
                                    SchoolDestination.ROLES -> RolesAccessScreen(
                                        usersState = usersState,
                                        studentsState = studentsState,
                                        currentRole = role,
                                        isMutating = isMutating,
                                        onUpdateUserRole = { uid, newRole, newStatus, links, cb ->
                                            viewModel.updateUserRoleAndLinks(uid, newRole, newStatus, links, cb)
                                        }
                                    )
                                    SchoolDestination.AI_ASSISTANT -> AiAssistantScreen(
                                        messages = aiMessages,
                                        isLoading = aiLoading,
                                        language = currentLanguage,
                                        onSendMessage = { prompt -> viewModel.sendAiMessage(prompt, currentLanguage) }
                                    )
                                    SchoolDestination.SETTINGS -> SchoolSettingsScreen(
                                        settingsState = settingsState,
                                        userRole = role,
                                        isMutating = isMutating,
                                        onSaveSettings = { s -> viewModel.saveSettings(s) }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isPermanentDrawer) {
                    PermanentNavigationDrawer(
                        drawerContent = {
                            PermanentDrawerSheet(
                                drawerContainerColor = NavyPrimary,
                                drawerContentColor = Color.White,
                                modifier = Modifier.width(272.dp)
                            ) {
                                SidebarContent(
                                    userProfile = userProfile,
                                    role = role,
                                    navEntries = navEntries,
                                    currentDestination = currentDestination,
                                    onSelectDestination = { currentDestination = it },
                                    onSignOut = onSignOutOrExitDemo
                                )
                            }
                        },
                        content = mainScaffold
                    )
                } else {
                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerContainerColor = NavyPrimary,
                                drawerContentColor = Color.White,
                                modifier = Modifier.width(288.dp)
                            ) {
                                SidebarContent(
                                    userProfile = userProfile,
                                    role = role,
                                    navEntries = navEntries,
                                    currentDestination = currentDestination,
                                    onSelectDestination = { dest ->
                                        currentDestination = dest
                                        scope.launch { drawerState.close() }
                                    },
                                    onSignOut = {
                                        scope.launch { drawerState.close() }
                                        onSignOutOrExitDemo()
                                    }
                                )
                            }
                        },
                        content = mainScaffold
                    )
                }
            }
        }
    }
}

@Composable
private fun SidebarContent(
    userProfile: UserProfile,
    role: UserRole,
    navEntries: List<NavEntry>,
    currentDestination: SchoolDestination,
    onSelectDestination: (SchoolDestination) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AsyncImage(
                model = R.drawable.img_sunrise_icon_1797431080927,
                contentDescription = stringResource(id = R.string.cd_school_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column {
                Text(
                    text = strings.appTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = strings.schoolName,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(12.dp))

        // Navigation Items
        navEntries.forEach { entry ->
            val selected = entry.destination == currentDestination
            NavigationDrawerItem(
                icon = {
                    Icon(
                        imageVector = entry.icon,
                        contentDescription = entry.label
                    )
                },
                label = { Text(entry.label, style = MaterialTheme.typography.labelLarge) },
                selected = selected,
                onClick = { onSelectDestination(entry.destination) },
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .testTag("nav_${entry.destination.name}"),
                colors = NavigationDrawerItemDefaults.colors(
                    selectedContainerColor = EmeraldAccent,
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    unselectedContainerColor = Color.Transparent,
                    unselectedIconColor = Color.White.copy(alpha = 0.78f),
                    unselectedTextColor = Color.White.copy(alpha = 0.88f)
                )
            )
        }

        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(16.dp))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(12.dp))

        // User Card & Sign Out
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = userProfile.displayName,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = userProfile.email,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            RoleBadge(role = role)
        }

        Spacer(Modifier.height(10.dp))
        NavigationDrawerItem(
            icon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = strings.navSignOut) },
            label = { Text(strings.navSignOut) },
            selected = false,
            onClick = onSignOut,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag("sidebar_sign_out"),
            colors = NavigationDrawerItemDefaults.colors(
                unselectedContainerColor = Color.White.copy(alpha = 0.08f),
                unselectedIconColor = Color.White,
                unselectedTextColor = Color.White
            )
        )
    }
}
