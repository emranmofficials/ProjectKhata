package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AppRole
import com.example.data.model.ApprovalStatus
import com.example.data.model.DailyEntryStatus
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.auth.ForcePasswordChangeDialog
import com.example.ui.screens.client.*
import com.example.ui.screens.supervisor.*
import com.example.ui.screens.worker.*
import com.example.ui.theme.ProjectKhataTheme
import com.example.ui.viewmodel.ContractorViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ContractorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val authSnackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(uiState.messageSnackbar, uiState.isAuthenticated) {
                if (!uiState.isAuthenticated) {
                    uiState.messageSnackbar?.let { msg ->
                        authSnackbarHostState.showSnackbar(msg)
                        viewModel.clearSnackbar()
                    }
                }
            }

            ProjectKhataTheme(darkTheme = uiState.isDarkMode) {
                when {
                    uiState.isAuthChecking -> {
                        Surface(
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.background
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = androidx.compose.ui.Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    !uiState.isAuthenticated -> {
                        AuthScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            snackbarHostState = authSnackbarHostState
                        )
                    }

                    else -> {
                        MainContractorApp(viewModel = viewModel)
                        val account = uiState.currentAccount
                        if (account != null && account.mustChangePassword) {
                            ForcePasswordChangeDialog(
                                accountName = account.fullName,
                                useEnglish = uiState.isEnglishLanguage,
                                isLoading = uiState.isAuthLoading,
                                errorMessage = uiState.authError,
                                onSubmitNewPassword = { newPwd ->
                                    viewModel.completeMandatoryPasswordChange(newPwd)
                                },
                                onLogout = { viewModel.logout() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainContractorApp(viewModel: ContractorViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val useEnglish = uiState.isEnglishLanguage
    val coroutineScope = rememberCoroutineScope()

    val activeRole = uiState.activeRole
    var showRoleSwitcher by rememberSaveable { mutableStateOf(false) }
    var showOrganizationProfileOverlay by rememberSaveable { mutableStateOf(false) }
    var isEditingOrgInOverlay by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(activeRole) {
        isEditingOrgInOverlay = false
    }

    // 1. Contractor 5-tab state controller (maintains independent scroll & navigation stacks)
    val tabNavState = rememberTabNavigationState(
        initialTab = ContractorTab.fromIndex(uiState.currentTab)
    )
    // 2. Supervisor 4-tab state
    var supervisorTab by rememberSaveable { mutableStateOf(SupervisorTab.HOME) }
    var supervisorSelectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    val supListStates = remember { SupervisorTab.entries.associateWith { LazyListState() } }

    // 3. Worker 4-tab state
    var workerTab by rememberSaveable { mutableStateOf(WorkerTab.HOME) }
    val wrkListStates = remember { WorkerTab.entries.associateWith { LazyListState() } }

    // 4. Client 5-tab state
    var clientTab by rememberSaveable { mutableStateOf(ClientTab.OVERVIEW) }
    val cliListStates = remember { ClientTab.entries.associateWith { LazyListState() } }

    val saveableStateHolder = rememberSaveableStateHolder()

    // Resolve active persona records for Supervisor, Worker & Client
    val activeSupervisor = remember(uiState.workers, uiState.activeSupervisorId) {
        uiState.workers.find { it.id == uiState.activeSupervisorId && it.isSupervisor }
            ?: uiState.workers.firstOrNull { it.isSupervisor && it.isActive }
            ?: uiState.workers.firstOrNull { it.isSupervisor }
    }
    val activeWorker = remember(uiState.workers, uiState.activeWorkerId) {
        uiState.workers.find { it.id == uiState.activeWorkerId && !it.isSupervisor }
            ?: uiState.workers.firstOrNull { !it.isSupervisor && it.isActive }
            ?: uiState.workers.firstOrNull { !it.isSupervisor }
    }
    val activeClient = remember(uiState.clients, uiState.activeClientId) {
        uiState.clients.find { it.id == uiState.activeClientId }
            ?: uiState.clients.firstOrNull()
    }

    val roleUserLabels = remember(uiState.organization, activeSupervisor, activeWorker, activeClient, useEnglish) {
        mapOf(
            AppRole.CONTRACTOR to (uiState.organization?.name?.ifBlank { null } ?: if (useEnglish) "My Organization" else "আমার প্রতিষ্ঠান"),
            AppRole.SUPERVISOR to (activeSupervisor?.name ?: if (useEnglish) "Field Supervisor" else "ফিল্ড সুপারভাইজার"),
            AppRole.WORKER to (activeWorker?.name ?: if (useEnglish) "Site Worker" else "সাইট শ্রমিক"),
            AppRole.CLIENT to (activeClient?.name ?: if (useEnglish) "Project Client" else "প্রজেক্ট ক্লায়েন্ট")
        )
    }

    // Keep ViewModel currentTab in sync with Contractor TabNavigationState
    LaunchedEffect(tabNavState.currentTab) {
        if (uiState.currentTab != tabNavState.currentTab.index) {
            viewModel.setTab(tabNavState.currentTab.index)
        }
    }

    // Back handling per active role
    val canHandleRoleBack = when (activeRole) {
        AppRole.CONTRACTOR -> tabNavState.canHandleBack
        AppRole.SUPERVISOR -> supervisorTab != SupervisorTab.HOME
        AppRole.WORKER -> workerTab != WorkerTab.HOME
        AppRole.CLIENT -> clientTab != ClientTab.OVERVIEW
    }
    BackHandler(enabled = canHandleRoleBack && !showOrganizationProfileOverlay) {
        when (activeRole) {
            AppRole.CONTRACTOR -> {
                tabNavState.handleBack()
                viewModel.setTab(tabNavState.currentTab.index)
            }
            AppRole.SUPERVISOR -> supervisorTab = SupervisorTab.HOME
            AppRole.WORKER -> workerTab = WorkerTab.HOME
            AppRole.CLIENT -> clientTab = ClientTab.OVERVIEW
        }
    }

    LaunchedEffect(uiState.messageSnackbar) {
        uiState.messageSnackbar?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val pendingNotificationCount = remember(uiState.attendances, uiState.dailyEntries, uiState.siteExpenses) {
        uiState.attendances.count {
            !it.isWithinGeofence && it.approvalStatus == ApprovalStatus.PENDING
        } + uiState.dailyEntries.count {
            it.isBackdated && it.status == DailyEntryStatus.SUBMITTED
        } + uiState.dailyEntries.count {
            it.status == DailyEntryStatus.HANDOVER_NEEDED
        } + uiState.siteExpenses.count {
            it.status == ApprovalStatus.PENDING
        }
    }

    val moreBadgeCount = remember(uiState.attendances, uiState.dailyEntries, uiState.siteExpenses) {
        uiState.attendances.count {
            !it.isWithinGeofence && it.approvalStatus == ApprovalStatus.PENDING
        } + uiState.dailyEntries.count {
            it.isBackdated && it.status == DailyEntryStatus.SUBMITTED
        } + uiState.siteExpenses.count {
            it.status == ApprovalStatus.PENDING
        }
    }

    val supervisorPendingExpensesCount = remember(uiState.siteExpenses, activeSupervisor) {
        if (activeSupervisor == null) 0
        else uiState.siteExpenses.count {
            it.supervisorId == activeSupervisor.id && it.status == ApprovalStatus.PENDING
        }
    }

    val headerSubtitle = roleUserLabels[activeRole].orEmpty()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            GlobalAppHeader(
                appName = if (useEnglish) "Project Khata" else "প্রজেক্ট খাতা",
                orgName = headerSubtitle,
                notificationCount = if (activeRole == AppRole.CONTRACTOR) pendingNotificationCount else 0,
                activeRole = activeRole,
                useEnglish = useEnglish,
                showNotifications = activeRole == AppRole.CONTRACTOR,
                orgLogoUrl = uiState.organization?.logoPhotoUrl,
                userPhotoUrl = when (activeRole) {
                    AppRole.CONTRACTOR -> uiState.organization?.contractorPhotoUrl
                    AppRole.SUPERVISOR -> activeSupervisor?.profilePhotoUrl
                    AppRole.WORKER -> activeWorker?.profilePhotoUrl
                    AppRole.CLIENT -> activeClient?.profilePhotoUrl
                },
                onNotificationClick = {
                    if (activeRole == AppRole.CONTRACTOR) {
                        tabNavState.pushSubRoute(ContractorTab.MORE, "approvals")
                        viewModel.setTab(ContractorTab.MORE.index)
                    }
                },
                onProfileClick = {
                    // Clicking the user avatar / header profile opens the Organization Profile Page in all 4 roles
                    isEditingOrgInOverlay = false
                    showOrganizationProfileOverlay = true
                }
            )
        },
        bottomBar = {
            when (activeRole) {
                AppRole.CONTRACTOR -> BottomNavigation(
                    selectedTab = tabNavState.currentTab,
                    useEnglish = useEnglish,
                    pendingAlertsCount = moreBadgeCount,
                    onTabSelected = { targetTab ->
                        val isReselected = tabNavState.currentTab == targetTab
                        tabNavState.selectTab(targetTab, popToRootOnReselect = true)
                        viewModel.setTab(targetTab.index)
                        if (isReselected) {
                            coroutineScope.launch {
                                tabNavState.getListState(targetTab).animateScrollToItem(0)
                            }
                        }
                    }
                )

                AppRole.SUPERVISOR -> SupervisorBottomNavigation(
                    selectedTab = supervisorTab,
                    useEnglish = useEnglish,
                    pendingExpensesCount = supervisorPendingExpensesCount,
                    onTabSelected = { target ->
                        val isReselected = supervisorTab == target
                        supervisorTab = target
                        if (isReselected) {
                            coroutineScope.launch {
                                supListStates[target]?.animateScrollToItem(0)
                            }
                        }
                    }
                )

                AppRole.WORKER -> WorkerBottomNavigation(
                    selectedTab = workerTab,
                    useEnglish = useEnglish,
                    onTabSelected = { target ->
                        val isReselected = workerTab == target
                        workerTab = target
                        if (isReselected) {
                            coroutineScope.launch {
                                wrkListStates[target]?.animateScrollToItem(0)
                            }
                        }
                    }
                )

                AppRole.CLIENT -> ClientBottomNavigation(
                    selectedTab = clientTab,
                    useEnglish = useEnglish,
                    onTabSelected = { target ->
                        val isReselected = clientTab == target
                        clientTab = target
                        if (isReselected) {
                            coroutineScope.launch {
                                cliListStates[target]?.animateScrollToItem(0)
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            Crossfade(targetState = activeRole, label = "active_role_crossfade") { role ->
                when (role) {
                    AppRole.CONTRACTOR -> {
                        val activeTab = tabNavState.currentTab
                        saveableStateHolder.SaveableStateProvider(key = "contractor_${activeTab.route}") {
                            when (activeTab) {
                                ContractorTab.HOME -> HomeScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    listState = tabNavState.getListState(ContractorTab.HOME),
                                    onNavigateToNewProject = {
                                        tabNavState.pushSubRoute(ContractorTab.PROJECTS, "new_project")
                                        viewModel.setTab(ContractorTab.PROJECTS.index)
                                    },
                                    onNavigateToNewWorker = {
                                        tabNavState.pushSubRoute(ContractorTab.WORKERS, "new_worker")
                                        viewModel.setTab(ContractorTab.WORKERS.index)
                                    },
                                    onNavigateToApprovals = {
                                        tabNavState.pushSubRoute(ContractorTab.MORE, "approvals")
                                        viewModel.setTab(ContractorTab.MORE.index)
                                    },
                                    onNavigateToBills = {
                                        tabNavState.selectTab(ContractorTab.ACCOUNTS, popToRootOnReselect = false)
                                        viewModel.setTab(ContractorTab.ACCOUNTS.index)
                                    },
                                    onNavigateToProjects = {
                                        tabNavState.selectTab(ContractorTab.PROJECTS, popToRootOnReselect = false)
                                        viewModel.setTab(ContractorTab.PROJECTS.index)
                                    },
                                    onNavigateToWorkers = {
                                        tabNavState.selectTab(ContractorTab.WORKERS, popToRootOnReselect = false)
                                        viewModel.setTab(ContractorTab.WORKERS.index)
                                    }
                                )

                                ContractorTab.PROJECTS -> ProjectsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    listState = tabNavState.getListState(ContractorTab.PROJECTS),
                                    currentSubRoute = tabNavState.getCurrentSubRoute(ContractorTab.PROJECTS),
                                    onPushSubRoute = { route -> tabNavState.pushSubRoute(ContractorTab.PROJECTS, route) },
                                    onPopSubRoute = { tabNavState.popSubRoute(ContractorTab.PROJECTS) }
                                )

                                ContractorTab.WORKERS -> WorkersScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    listState = tabNavState.getListState(ContractorTab.WORKERS),
                                    currentSubRoute = tabNavState.getCurrentSubRoute(ContractorTab.WORKERS),
                                    onPushSubRoute = { route -> tabNavState.pushSubRoute(ContractorTab.WORKERS, route) },
                                    onPopSubRoute = { tabNavState.popSubRoute(ContractorTab.WORKERS) }
                                )

                                ContractorTab.ACCOUNTS -> AccountsScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    listState = tabNavState.getListState(ContractorTab.ACCOUNTS),
                                    currentSubRoute = tabNavState.getCurrentSubRoute(ContractorTab.ACCOUNTS),
                                    onSubRouteChange = { route -> tabNavState.setSubRoute(ContractorTab.ACCOUNTS, route) }
                                )

                                ContractorTab.MORE -> MoreScreen(
                                    uiState = uiState,
                                    viewModel = viewModel,
                                    initialSubPage = tabNavState.getCurrentSubRoute(ContractorTab.MORE).takeIf { it != "root" },
                                    listState = tabNavState.getListState(ContractorTab.MORE),
                                    currentSubRoute = tabNavState.getCurrentSubRoute(ContractorTab.MORE),
                                    onPushSubRoute = { route -> tabNavState.pushSubRoute(ContractorTab.MORE, route) },
                                    onPopSubRoute = { tabNavState.popSubRoute(ContractorTab.MORE) },
                                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                                    onLogout = { viewModel.logout() }
                                )
                            }
                        }
                    }

                    AppRole.SUPERVISOR -> {
                        saveableStateHolder.SaveableStateProvider(key = "supervisor_${supervisorTab.name}") {
                            when (supervisorTab) {
                                SupervisorTab.HOME -> SupervisorHomeScreen(
                                    uiState = uiState,
                                    supervisor = activeSupervisor,
                                    onGoToAttendance = { projId ->
                                        supervisorSelectedProjectId = projId
                                        supervisorTab = SupervisorTab.ATTENDANCE
                                    },
                                    onGoToExpenses = { supervisorTab = SupervisorTab.EXPENSES },
                                    listState = supListStates.getValue(SupervisorTab.HOME)
                                )
                                SupervisorTab.ATTENDANCE -> SupervisorAttendanceScreen(
                                    uiState = uiState,
                                    supervisor = activeSupervisor,
                                    viewModel = viewModel,
                                    preselectedProjectId = supervisorSelectedProjectId,
                                    listState = supListStates.getValue(SupervisorTab.ATTENDANCE)
                                )
                                SupervisorTab.EXPENSES -> SupervisorExpensesScreen(
                                    uiState = uiState,
                                    supervisor = activeSupervisor,
                                    viewModel = viewModel,
                                    listState = supListStates.getValue(SupervisorTab.EXPENSES)
                                )
                                SupervisorTab.PROFILE -> SupervisorProfileScreen(
                                    uiState = uiState,
                                    supervisor = activeSupervisor,
                                    viewModel = viewModel,
                                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                                    onOpenOrganizationProfile = {
                                        isEditingOrgInOverlay = false
                                        showOrganizationProfileOverlay = true
                                    },
                                    listState = supListStates.getValue(SupervisorTab.PROFILE)
                                )
                            }
                        }
                    }

                    AppRole.WORKER -> {
                        saveableStateHolder.SaveableStateProvider(key = "worker_${workerTab.name}") {
                            when (workerTab) {
                                WorkerTab.HOME -> WorkerHomeScreen(
                                    uiState = uiState,
                                    worker = activeWorker,
                                    onGoToAttendance = { workerTab = WorkerTab.ATTENDANCE },
                                    onGoToWages = { workerTab = WorkerTab.WAGES },
                                    listState = wrkListStates.getValue(WorkerTab.HOME)
                                )
                                WorkerTab.ATTENDANCE -> WorkerAttendanceScreen(
                                    uiState = uiState,
                                    worker = activeWorker,
                                    listState = wrkListStates.getValue(WorkerTab.ATTENDANCE)
                                )
                                WorkerTab.WAGES -> WorkerWagesScreen(
                                    uiState = uiState,
                                    worker = activeWorker,
                                    listState = wrkListStates.getValue(WorkerTab.WAGES)
                                )
                                WorkerTab.PROFILE -> WorkerProfileScreen(
                                    uiState = uiState,
                                    worker = activeWorker,
                                    viewModel = viewModel,
                                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                                    onOpenOrganizationProfile = {
                                        isEditingOrgInOverlay = false
                                        showOrganizationProfileOverlay = true
                                    },
                                    listState = wrkListStates.getValue(WorkerTab.PROFILE)
                                )
                            }
                        }
                    }

                    AppRole.CLIENT -> {
                        saveableStateHolder.SaveableStateProvider(key = "client_${clientTab.name}") {
                            when (clientTab) {
                                ClientTab.OVERVIEW -> ClientOverviewScreen(
                                    uiState = uiState,
                                    client = activeClient,
                                    onGoToProjects = { clientTab = ClientTab.PROJECTS },
                                    onGoToMaterials = { clientTab = ClientTab.MATERIALS },
                                    onGoToBilling = { clientTab = ClientTab.BILLING },
                                    onOpenOrganizationProfile = {
                                        isEditingOrgInOverlay = false
                                        showOrganizationProfileOverlay = true
                                    },
                                    listState = cliListStates.getValue(ClientTab.OVERVIEW)
                                )
                                ClientTab.PROJECTS -> ClientProjectsScreen(
                                    uiState = uiState,
                                    client = activeClient,
                                    listState = cliListStates.getValue(ClientTab.PROJECTS)
                                )
                                ClientTab.MATERIALS -> ClientMaterialsScreen(
                                    uiState = uiState,
                                    client = activeClient,
                                    viewModel = viewModel,
                                    listState = cliListStates.getValue(ClientTab.MATERIALS)
                                )
                                ClientTab.BILLING -> ClientBillingScreen(
                                    uiState = uiState,
                                    client = activeClient,
                                    viewModel = viewModel,
                                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                                    listState = cliListStates.getValue(ClientTab.BILLING)
                                )
                                ClientTab.PROFILE -> ClientProfileScreen(
                                    uiState = uiState,
                                    client = activeClient,
                                    viewModel = viewModel,
                                    onOpenRoleSwitcher = { showRoleSwitcher = true },
                                    onOpenOrganizationProfile = {
                                        isEditingOrgInOverlay = false
                                        showOrganizationProfileOverlay = true
                                    },
                                    listState = cliListStates.getValue(ClientTab.PROFILE)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOrganizationProfileOverlay) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = {
                if (isEditingOrgInOverlay) {
                    isEditingOrgInOverlay = false
                } else {
                    showOrganizationProfileOverlay = false
                }
            },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val isContractorOwner = uiState.currentAccount?.role == AppRole.CONTRACTOR
            if (isEditingOrgInOverlay && isContractorOwner) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
                        OrgProfileScreen(
                            uiState = uiState,
                            viewModel = viewModel,
                            onBack = { isEditingOrgInOverlay = false }
                        )
                    }
                }
            } else {
                com.example.ui.screens.profile.SharedOrganizationProfileScreen(
                    uiState = uiState,
                    isContractorOwner = isContractorOwner,
                    onBack = { showOrganizationProfileOverlay = false },
                    onEditOrganization = { isEditingOrgInOverlay = true }
                )
            }
        }
    }

    if (showRoleSwitcher) {
        RoleSwitcherSheet(
            activeRole = activeRole,
            useEnglish = useEnglish,
            roleUserLabels = roleUserLabels,
            canSwitchRoles = uiState.currentAccount?.role == AppRole.CONTRACTOR,
            onSelectRole = { newRole ->
                viewModel.setActiveRole(newRole)
            },
            onLogout = { viewModel.logout() },
            onDismiss = { showRoleSwitcher = false }
        )
    }
}
