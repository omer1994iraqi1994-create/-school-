package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.entity.UserRole
import com.example.ui.components.PersonAvatar
import com.example.ui.screens.*
import com.example.ui.theme.SmartSchoolTheme
import com.example.ui.viewmodel.AppSection
import com.example.ui.viewmodel.SmartSchoolUiState
import com.example.ui.viewmodel.SmartSchoolViewModel
import com.example.utils.PdfReportGenerator
import com.example.utils.SchoolNotificationHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SchoolNotificationHelper.ensureChannel(this)
        setContent {
            val viewModel: SmartSchoolViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            SmartSchoolTheme(darkTheme = state.settings.isDarkTheme) {
                SmartSchoolRoot(state = state, viewModel = viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmartSchoolRoot(
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restoreBackupFromUri(uri)
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.exportedFile.collect { (file, mime) ->
            PdfReportGenerator.openFile(context, file, mime)
        }
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (state.currentUser == null) {
        Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                AuthScreen(
                    schoolName = state.settings.schoolName,
                    hasAnyUsers = state.hasAnyUsers,
                    onLogin = { u, p -> viewModel.login(u, p) },
                    onRegisterInitialAdmin = { fn, u, p, ph -> viewModel.registerInitialAdmin(fn, u, p, ph) },
                    onLoadOptionalDemoData = { autoUser -> viewModel.loadOptionalDemoData(autoUser) }
                )
            }
        }
        return
    }

    val allowedSections = state.allowedSections()
    val defaultSection = if (state.currentUser.role == UserRole.PARENT) AppSection.PARENT_PORTAL else AppSection.DASHBOARD
    var currentSection by remember(state.currentUser.id) { mutableStateOf(defaultSection) }

    // Enforce RBAC if role/section changes
    LaunchedEffect(allowedSections) {
        if (currentSection !in allowedSections) {
            currentSection = allowedSections.firstOrNull() ?: defaultSection
        }
    }

    // Handle system back from sub-sections back to default home screen
    BackHandler(enabled = currentSection != defaultSection) {
        currentSection = defaultSection
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val unreadNotifs = state.scopedNotifications().count { !it.isRead }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        if (isWideScreen) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().verticalScroll(rememberScrollState()),
                    header = {
                        IconButton(onClick = { viewModel.setDarkTheme(!state.settings.isDarkTheme) }) {
                            Icon(
                                if (state.settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "تبديل المظهر"
                            )
                        }
                    }
                ) {
                    allowedSections.forEach { section ->
                        NavigationRailItem(
                            selected = currentSection == section,
                            onClick = { currentSection = section },
                            icon = { Icon(sectionIcon(section), contentDescription = section.arabicTitle) },
                            label = { Text(section.arabicTitle, maxLines = 1) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    NavigationRailItem(
                        selected = false,
                        onClick = { viewModel.logout() },
                        icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "خروج") },
                        label = { Text("خروج") }
                    )
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { Text(currentSection.arabicTitle, fontWeight = FontWeight.Bold) },
                            actions = {
                                IconButton(onClick = { currentSection = AppSection.NOTIFICATIONS_MESSAGES }) {
                                    BadgedBox(badge = { if (unreadNotifs > 0) Badge { Text("$unreadNotifs") } }) {
                                        Icon(Icons.Default.Notifications, contentDescription = "الإشعارات")
                                    }
                                }
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        SectionRouter(
                            section = currentSection,
                            state = state,
                            viewModel = viewModel,
                            onNavigate = { target -> if (target in allowedSections) currentSection = target },
                            onExportBackup = { exportBackupLauncher.launch("smart_school_backup.json") },
                            onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json")) },
                            onRequestNotifPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                    }
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(modifier = Modifier.widthIn(max = 310.dp)) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(8.dp)
                            ) {
                                PersonAvatar(name = state.currentUser.fullName, photoPath = null, size = 48.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(state.currentUser.fullName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                                    Text("${state.currentUser.role.arabicTitle} • ${state.settings.schoolName}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            allowedSections.forEach { section ->
                                NavigationDrawerItem(
                                    label = { Text(section.arabicTitle) },
                                    selected = currentSection == section,
                                    onClick = {
                                        currentSection = section
                                        scope.launch { drawerState.close() }
                                    },
                                    icon = { Icon(sectionIcon(section), contentDescription = section.arabicTitle) },
                                    badge = if (section == AppSection.NOTIFICATIONS_MESSAGES && unreadNotifs > 0) {
                                        { Badge { Text("$unreadNotifs") } }
                                    } else null
                                )
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            NavigationDrawerItem(
                                label = { Text("تسجيل الخروج") },
                                selected = false,
                                onClick = {
                                    scope.launch { drawerState.close() }
                                    viewModel.logout()
                                },
                                icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "خروج") }
                            )
                        }
                    }
                }
            ) {
                val quickBottomTabs = allowedSections.take(4)
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = { Text(currentSection.arabicTitle, fontWeight = FontWeight.Bold) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("open_drawer_button")
                                ) {
                                    Icon(Icons.Default.Menu, contentDescription = "القائمة الجانبية")
                                }
                            },
                            actions = {
                                IconButton(onClick = { viewModel.setDarkTheme(!state.settings.isDarkTheme) }) {
                                    Icon(
                                        if (state.settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = "الوضع الليلي"
                                    )
                                }
                                IconButton(onClick = {
                                    if (AppSection.NOTIFICATIONS_MESSAGES in allowedSections) {
                                        currentSection = AppSection.NOTIFICATIONS_MESSAGES
                                    }
                                }) {
                                    BadgedBox(badge = { if (unreadNotifs > 0) Badge { Text("$unreadNotifs") } }) {
                                        Icon(Icons.Default.Notifications, contentDescription = "الإشعارات")
                                    }
                                }
                            }
                        )
                    },
                    bottomBar = {
                        NavigationBar {
                            quickBottomTabs.forEach { section ->
                                NavigationBarItem(
                                    selected = currentSection == section,
                                    onClick = { currentSection = section },
                                    icon = { Icon(sectionIcon(section), contentDescription = section.arabicTitle) },
                                    label = { Text(section.arabicTitle, maxLines = 1) }
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                        SectionRouter(
                            section = currentSection,
                            state = state,
                            viewModel = viewModel,
                            onNavigate = { target -> if (target in allowedSections) currentSection = target },
                            onExportBackup = { exportBackupLauncher.launch("smart_school_backup.json") },
                            onRestoreBackup = { restoreBackupLauncher.launch(arrayOf("application/json")) },
                            onRequestNotifPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionRouter(
    section: AppSection,
    state: SmartSchoolUiState,
    viewModel: SmartSchoolViewModel,
    onNavigate: (AppSection) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onRequestNotifPermission: () -> Unit
) {
    when (section) {
        AppSection.DASHBOARD -> DashboardScreen(state = state, onNavigate = onNavigate)
        AppSection.STUDENTS -> StudentsScreen(state = state, viewModel = viewModel)
        AppSection.GRADES -> GradesScreen(state = state, viewModel = viewModel)
        AppSection.ATTENDANCE -> AttendanceScreen(state = state, viewModel = viewModel)
        AppSection.EXAMS -> ExamsScreen(state = state, viewModel = viewModel)
        AppSection.TEACHERS -> TeachersScreen(state = state, viewModel = viewModel, onNavigate = onNavigate)
        AppSection.HOMEWORK -> HomeworkScreen(state = state, viewModel = viewModel)
        AppSection.CLASSES_SUBJECTS -> ClassesSubjectsScheduleScreen(state = state, viewModel = viewModel)
        AppSection.NOTIFICATIONS_MESSAGES -> NotificationsMessagesScreen(state = state, viewModel = viewModel)
        AppSection.REPORTS -> ReportsScreen(state = state, viewModel = viewModel)
        AppSection.PARENT_PORTAL -> ParentPortalScreen(state = state, viewModel = viewModel, onNavigate = onNavigate)
        AppSection.SETTINGS -> SettingsScreen(
            state = state,
            viewModel = viewModel,
            onExportBackup = onExportBackup,
            onRestoreBackup = onRestoreBackup,
            onRequestNotificationPermission = onRequestNotifPermission
        )
    }
}

private fun sectionIcon(section: AppSection): ImageVector = when (section) {
    AppSection.DASHBOARD -> Icons.Default.Dashboard
    AppSection.STUDENTS -> Icons.Default.School
    AppSection.GRADES -> Icons.Default.Grade
    AppSection.ATTENDANCE -> Icons.Default.FactCheck
    AppSection.EXAMS -> Icons.Default.Quiz
    AppSection.TEACHERS -> Icons.Default.CoPresent
    AppSection.HOMEWORK -> Icons.AutoMirrored.Filled.Assignment
    AppSection.CLASSES_SUBJECTS -> Icons.Default.Class
    AppSection.NOTIFICATIONS_MESSAGES -> Icons.Default.NotificationsActive
    AppSection.REPORTS -> Icons.Default.Assessment
    AppSection.PARENT_PORTAL -> Icons.Default.FamilyRestroom
    AppSection.SETTINGS -> Icons.Default.Settings
}
