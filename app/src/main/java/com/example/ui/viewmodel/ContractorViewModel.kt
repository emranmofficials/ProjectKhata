package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.local.AuthSessionStore
import com.example.data.model.*
import com.example.data.remote.supabase.SupabaseClient
import com.example.data.remote.supabase.SupabaseConfigStore
import com.example.data.remote.supabase.SupabaseConnectionResult
import com.example.data.remote.supabase.SupabaseSyncManager
import com.example.data.remote.supabase.SupabaseSyncResult
import com.example.data.repository.AuthResult
import com.example.data.repository.ProjectKhataRepository
import com.example.util.effectiveUniqueCode
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class UiState(
    val organization: OrganizationEntity? = null,
    val projects: List<ProjectEntity> = emptyList(),
    val clients: List<ClientEntity> = emptyList(),
    val designations: List<DesignationEntity> = emptyList(),
    val workers: List<WorkerEntity> = emptyList(),
    val activeSupervisors: List<WorkerEntity> = emptyList(),
    val dailyEntries: List<DailyEntryEntity> = emptyList(),
    val attendances: List<AttendanceEntity> = emptyList(),
    val payments: List<PaymentEntity> = emptyList(),
    val paymentAllocations: List<PaymentAllocationEntity> = emptyList(),
    val materials: List<MaterialEntity> = emptyList(),
    val siteExpenses: List<SiteExpenseEntity> = emptyList(),
    val clientPayments: List<ClientPaymentEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList(),
    val billLedgers: List<BillLedgerEntity> = emptyList(),
    val isEnglishLanguage: Boolean = false,
    val isEnglishNumerals: Boolean = false,
    val isDarkMode: Boolean = false,
    val activeRole: AppRole = AppRole.CONTRACTOR,
    val activeSupervisorId: String? = null,
    val activeWorkerId: String? = null,
    val activeClientId: String? = null,
    val currentTab: Int = 0, // 0: Home, 1: Projects, 2: Workers, 3: Accounts, 4: More
    val messageSnackbar: String? = null,
    val dashboardSummary: DashboardSummary = DashboardSummary(),
    val isLoading: Boolean = false,
    val isProjectsLoading: Boolean = false,
    val isEntriesLoading: Boolean = false,
    val isAuthenticated: Boolean = false,
    val isAuthChecking: Boolean = true,
    val isAuthLoading: Boolean = false,
    val currentAccount: AuthAccountEntity? = null,
    val hasRegisteredAccounts: Boolean = false,
    val authError: String? = null,
    val supabaseConfigured: Boolean = false,
    val supabaseUrl: String = "",
    val supabaseAnonKeyMasked: String = "",
    val supabaseHasSession: Boolean = false,
    val supabaseConnected: Boolean? = null,
    val supabaseStatusMessage: String? = null,
    val isSupabaseTesting: Boolean = false,
    val isSupabaseSyncing: Boolean = false,
    val lastSyncedAt: Long? = null,
    val hasPendingCloudSync: Boolean = false
)

class ContractorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProjectKhataRepository
    private val sessionStore: AuthSessionStore
    private val supabaseConfigStore: SupabaseConfigStore
    private val supabaseClient: SupabaseClient
    private val supabaseSyncManager: SupabaseSyncManager
    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    val dashboardSummary: StateFlow<DashboardSummary> by lazy {
        repository.dashboardSummary.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = DashboardSummary()
        )
    }

    init {
        val db = AppDatabase.getDatabase(application, viewModelScope)
        supabaseConfigStore = SupabaseConfigStore(application)
        supabaseClient = SupabaseClient(supabaseConfigStore)
        supabaseSyncManager = SupabaseSyncManager(
            dao = db.projectKhataDao(),
            client = supabaseClient,
            configStore = supabaseConfigStore,
            backgroundScope = viewModelScope
        )
        repository = ProjectKhataRepository(
            dao = db.projectKhataDao(),
            supabaseAuth = supabaseClient,
            cloudSync = supabaseSyncManager
        )
        sessionStore = AuthSessionStore(application)

        // Restore persisted display preferences (PRD CT-M10) & Supabase config snapshot
        _uiState.update {
            it.copy(
                isEnglishLanguage = sessionStore.isEnglishLanguage(),
                isEnglishNumerals = sessionStore.isEnglishNumerals(),
                isDarkMode = sessionStore.isDarkMode()
            )
        }
        refreshSupabaseStatus()

        viewModelScope.launch {
            supabaseSyncManager.syncStatus.collect { sync ->
                _uiState.update { state ->
                    state.copy(
                        isSupabaseSyncing = sync.isSyncing,
                        lastSyncedAt = sync.lastSyncedAt,
                        hasPendingCloudSync = sync.hasPendingChanges,
                        supabaseStatusMessage = sync.lastError ?: state.supabaseStatusMessage
                    )
                }
            }
        }

        // Ensure standard job designations exist, check registered accounts, then restore session
        viewModelScope.launch {
            repository.ensureDefaultDesignations()
            val hasAccounts = repository.hasRegisteredAccounts()
            val savedId = sessionStore.getSavedAccountId()
            if (!savedId.isNullOrBlank()) {
                val account = repository.getAuthAccountById(savedId)
                if (account != null && account.isActive) {
                    applyAuthenticatedAccount(account)
                    if (supabaseClient.hasActiveSession()) {
                        syncWithSupabase(silent = true)
                    }
                } else {
                    sessionStore.clearSession()
                    _uiState.update {
                        it.copy(
                            isAuthenticated = false,
                            isAuthChecking = false,
                            hasRegisteredAccounts = hasAccounts
                        )
                    }
                }
            } else {
                _uiState.update {
                    it.copy(
                        isAuthenticated = false,
                        isAuthChecking = false,
                        hasRegisteredAccounts = hasAccounts
                    )
                }
            }
        }

        // Initial fetch with brief shimmer settle
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isProjectsLoading = true, isEntriesLoading = true) }
            kotlinx.coroutines.delay(350)
            _uiState.update { it.copy(isLoading = false, isProjectsLoading = false, isEntriesLoading = false) }
        }

        // Observe flows from repository
        viewModelScope.launch {
            repository.organization.collect { org ->
                _uiState.update { it.copy(organization = org) }
            }
        }
        viewModelScope.launch {
            repository.allProjects.collect { projs ->
                _uiState.update { it.copy(projects = projs) }
            }
        }
        viewModelScope.launch {
            repository.allClients.collect { cls ->
                _uiState.update { it.copy(clients = cls) }
            }
        }
        viewModelScope.launch {
            repository.allDesignations.collect { desigs ->
                _uiState.update { it.copy(designations = desigs) }
            }
        }
        viewModelScope.launch {
            repository.allWorkers.collect { wrks ->
                _uiState.update { it.copy(workers = wrks) }
            }
        }
        viewModelScope.launch {
            repository.activeSupervisors.collect { sups ->
                _uiState.update { it.copy(activeSupervisors = sups) }
            }
        }
        viewModelScope.launch {
            repository.allDailyEntries.collect { entries ->
                _uiState.update { it.copy(dailyEntries = entries) }
            }
        }
        viewModelScope.launch {
            repository.allAttendances.collect { atts ->
                _uiState.update { it.copy(attendances = atts) }
            }
        }
        viewModelScope.launch {
            repository.allPayments.collect { pays ->
                _uiState.update { it.copy(payments = pays) }
            }
        }
        viewModelScope.launch {
            repository.allPaymentAllocations.collect { allocs ->
                _uiState.update { it.copy(paymentAllocations = allocs) }
            }
        }
        viewModelScope.launch {
            repository.allMaterials.collect { mats ->
                _uiState.update { it.copy(materials = mats) }
            }
        }
        viewModelScope.launch {
            repository.allSiteExpenses.collect { exps ->
                _uiState.update { it.copy(siteExpenses = exps) }
            }
        }
        viewModelScope.launch {
            repository.allClientPayments.collect { clPays ->
                _uiState.update { it.copy(clientPayments = clPays) }
            }
        }
        viewModelScope.launch {
            repository.allAuditLogs.collect { audits ->
                _uiState.update { it.copy(auditLogs = audits) }
            }
        }
        viewModelScope.launch {
            repository.allBillLedgers.collect { ledgers ->
                _uiState.update { it.copy(billLedgers = ledgers) }
            }
        }
        viewModelScope.launch {
            repository.dashboardSummary.collect { summary ->
                _uiState.update { it.copy(dashboardSummary = summary) }
            }
        }
    }

    fun setTab(tabIndex: Int) {
        _uiState.update { it.copy(currentTab = tabIndex) }
    }

    fun toggleLanguage() {
        val next = !_uiState.value.isEnglishLanguage
        sessionStore.saveEnglishLanguage(next)
        _uiState.update { it.copy(isEnglishLanguage = next) }
    }

    fun toggleNumerals() {
        val next = !_uiState.value.isEnglishNumerals
        sessionStore.saveEnglishNumerals(next)
        _uiState.update { it.copy(isEnglishNumerals = next) }
    }

    fun toggleDarkMode() {
        val next = !_uiState.value.isDarkMode
        sessionStore.saveDarkMode(next)
        _uiState.update { it.copy(isDarkMode = next) }
    }

    fun setActiveRole(role: AppRole) {
        val accountRole = _uiState.value.currentAccount?.role
        // RBAC safeguard: only an authenticated Contractor may preview other role portals.
        if (accountRole != null && accountRole != AppRole.CONTRACTOR && role != accountRole) {
            showSnackbar(
                if (_uiState.value.isEnglishLanguage) {
                    "Only contractor accounts can switch portals."
                } else {
                    "শুধুমাত্র ঠিকাদার অ্যাকাউন্ট থেকে অন্য পোর্টাল দেখা যাবে।"
                }
            )
            return
        }
        _uiState.update { state ->
            val defaultSup = state.activeSupervisorId
                ?: state.workers.firstOrNull { it.isSupervisor && it.isActive }?.id
                ?: state.workers.firstOrNull { it.isSupervisor }?.id
            val defaultWorker = state.activeWorkerId
                ?: state.workers.firstOrNull { !it.isSupervisor && it.isActive }?.id
                ?: state.workers.firstOrNull { !it.isSupervisor }?.id
            val defaultClient = state.activeClientId
                ?: state.clients.firstOrNull()?.id
            state.copy(
                activeRole = role,
                activeSupervisorId = defaultSup,
                activeWorkerId = defaultWorker,
                activeClientId = defaultClient
            )
        }
    }

    fun setActiveSupervisor(supervisorId: String) {
        if (_uiState.value.currentAccount?.role != AppRole.CONTRACTOR) return
        _uiState.update { it.copy(activeSupervisorId = supervisorId) }
    }

    fun setActiveWorker(workerId: String) {
        if (_uiState.value.currentAccount?.role != AppRole.CONTRACTOR) return
        _uiState.update { it.copy(activeWorkerId = workerId) }
    }

    fun setActiveClient(clientId: String) {
        if (_uiState.value.currentAccount?.role != AppRole.CONTRACTOR) return
        _uiState.update { it.copy(activeClientId = clientId) }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(messageSnackbar = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(messageSnackbar = null) }
    }

    // --- Authentication Actions ---

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    private fun applyAuthenticatedAccount(account: AuthAccountEntity) {
        sessionStore.saveAccountId(account.id)
        _uiState.update { state ->
            state.copy(
                isAuthenticated = true,
                isAuthChecking = false,
                isAuthLoading = false,
                currentAccount = account,
                hasRegisteredAccounts = true,
                authError = null,
                activeRole = account.role,
                activeSupervisorId = if (account.role == AppRole.SUPERVISOR && account.linkedEntityId.isNotBlank()) {
                    account.linkedEntityId
                } else state.activeSupervisorId,
                activeWorkerId = if (account.role == AppRole.WORKER && account.linkedEntityId.isNotBlank()) {
                    account.linkedEntityId
                } else state.activeWorkerId,
                activeClientId = if (account.role == AppRole.CLIENT && account.linkedEntityId.isNotBlank()) {
                    account.linkedEntityId
                } else state.activeClientId
            )
        }
    }

    fun login(identifier: String, password: String, isContractorEmailLogin: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            val useEnglish = _uiState.value.isEnglishLanguage
            when (val result = repository.login(identifier, password, isContractorEmailLogin)) {
                is AuthResult.Success -> {
                    applyAuthenticatedAccount(result.account)
                    refreshSupabaseStatus()
                    if (supabaseClient.hasActiveSession()) {
                        syncWithSupabase(silent = true)
                    }
                    showSnackbar(
                        if (useEnglish) "Welcome, ${result.account.fullName}!"
                        else "স্বাগতম, ${result.account.fullName}!"
                    )
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            authError = if (useEnglish) result.messageEn else result.messageBn
                        )
                    }
                }
            }
        }
    }

    fun registerContractor(
        fullName: String,
        mobile: String,
        password: String,
        organizationName: String,
        organizationAddress: String,
        organizationPhone: String = "",
        email: String = "",
        organizationLogoUrl: String? = null,
        contractorPhotoUrl: String? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            val useEnglish = _uiState.value.isEnglishLanguage
            when (
                val result = repository.registerContractorAccount(
                    fullName = fullName,
                    rawMobile = mobile,
                    password = password,
                    organizationName = organizationName,
                    organizationAddress = organizationAddress,
                    organizationPhone = organizationPhone,
                    email = email,
                    organizationLogoUrl = organizationLogoUrl,
                    contractorPhotoUrl = contractorPhotoUrl
                )
            ) {
                is AuthResult.Success -> {
                    applyAuthenticatedAccount(result.account)
                    refreshSupabaseStatus()
                    if (supabaseClient.hasActiveSession()) {
                        syncWithSupabase(silent = true)
                    }
                    showSnackbar(
                        if (useEnglish) "Contractor account & organization created! Welcome, ${result.account.fullName}."
                        else "ঠিকাদার অ্যাকাউন্ট ও প্রতিষ্ঠান সেটআপ সম্পন্ন হয়েছে! স্বাগতম, ${result.account.fullName}।"
                    )
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            authError = if (useEnglish) result.messageEn else result.messageBn
                        )
                    }
                }
            }
        }
    }

    fun completeMandatoryPasswordChange(newPassword: String) {
        val current = _uiState.value.currentAccount ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAuthLoading = true, authError = null) }
            val useEnglish = _uiState.value.isEnglishLanguage
            when (val result = repository.changePassword(current.id, newPassword)) {
                is AuthResult.Success -> {
                    applyAuthenticatedAccount(result.account)
                    showSnackbar(
                        if (useEnglish) "Password updated successfully."
                        else "নতুন পাসওয়ার্ড সফলভাবে সংরক্ষিত হয়েছে।"
                    )
                }
                is AuthResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isAuthLoading = false,
                            authError = if (useEnglish) result.messageEn else result.messageBn
                        )
                    }
                }
            }
        }
    }

    fun logout() {
        val useEnglish = _uiState.value.isEnglishLanguage
        sessionStore.clearSession()
        viewModelScope.launch {
            supabaseClient.signOut()
            refreshSupabaseStatus()
        }
        _uiState.update {
            it.copy(
                isAuthenticated = false,
                currentAccount = null,
                authError = null,
                isAuthLoading = false,
                currentTab = 0,
                messageSnackbar = if (useEnglish) "Signed out successfully." else "সফলভাবে লগআউট হয়েছে।"
            )
        }
    }

    // --- Supabase Cloud Configuration, Diagnostics & Sync ---

    fun refreshSupabaseStatus() {
        val config = supabaseConfigStore.getConfig()
        _uiState.update {
            it.copy(
                supabaseConfigured = config.isConfigured(),
                supabaseUrl = config.normalizedUrl,
                supabaseAnonKeyMasked = config.maskedAnonKey(),
                supabaseHasSession = supabaseClient.hasActiveSession(),
                lastSyncedAt = supabaseConfigStore.getLastSyncedAt(),
                hasPendingCloudSync = supabaseConfigStore.hasPendingChanges()
            )
        }
    }

    fun saveSupabaseCredentials(url: String, anonKey: String) {
        val cleanUrl = url.trim().trimEnd('/')
        val cleanKey = anonKey.trim()
        val useEnglish = _uiState.value.isEnglishLanguage
        if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) {
            showSnackbar(
                if (useEnglish) "Enter a valid Supabase URL starting with https://"
                else "https:// দিয়ে শুরু হওয়া সঠিক Supabase URL দিন।"
            )
            return
        }
        if (cleanKey.isEmpty()) {
            showSnackbar(
                if (useEnglish) "Supabase Anon Key cannot be empty."
                else "Supabase Anon Key খালি রাখা যাবে না।"
            )
            return
        }
        supabaseConfigStore.saveRuntimeConfig(cleanUrl, cleanKey)
        _uiState.update { it.copy(supabaseConnected = null, supabaseStatusMessage = null) }
        refreshSupabaseStatus()
        testSupabaseConnection()
    }

    fun resetSupabaseCredentialsToDefaults() {
        supabaseConfigStore.clearRuntimeConfig()
        _uiState.update { it.copy(supabaseConnected = null, supabaseStatusMessage = null) }
        refreshSupabaseStatus()
        val useEnglish = _uiState.value.isEnglishLanguage
        showSnackbar(
            if (useEnglish) "Reset to .env / BuildConfig Supabase credentials."
            else ".env / BuildConfig ডিফল্ট সেটিংসে ফিরে এসেছে।"
        )
    }

    fun testSupabaseConnection() {
        viewModelScope.launch {
            val useEnglish = _uiState.value.isEnglishLanguage
            _uiState.update { it.copy(isSupabaseTesting = true) }
            when (val result = supabaseClient.testConnection()) {
                is SupabaseConnectionResult.Connected -> {
                    val msg = if (useEnglish) result.messageEn else result.messageBn
                    _uiState.update {
                        it.copy(
                            isSupabaseTesting = false,
                            supabaseConnected = result.schemaReady,
                            supabaseStatusMessage = msg
                        )
                    }
                    showSnackbar(msg)
                }
                is SupabaseConnectionResult.NotConfigured -> {
                    val msg = if (useEnglish) result.messageEn else result.messageBn
                    _uiState.update {
                        it.copy(
                            isSupabaseTesting = false,
                            supabaseConnected = false,
                            supabaseStatusMessage = msg
                        )
                    }
                    showSnackbar(msg)
                }
                is SupabaseConnectionResult.Error -> {
                    val msg = if (useEnglish) result.messageEn else result.messageBn
                    _uiState.update {
                        it.copy(
                            isSupabaseTesting = false,
                            supabaseConnected = false,
                            supabaseStatusMessage = msg
                        )
                    }
                    showSnackbar(msg)
                }
            }
            refreshSupabaseStatus()
        }
    }

    fun syncWithSupabase(silent: Boolean = false) {
        viewModelScope.launch {
            val useEnglish = _uiState.value.isEnglishLanguage
            when (val result = supabaseSyncManager.syncBidirectional()) {
                is SupabaseSyncResult.Success -> {
                    val activeAccount = _uiState.value.currentAccount
                    if (activeAccount != null && activeAccount.role == AppRole.CONTRACTOR && activeAccount.email.isNotBlank()) {
                        repository.getAuthAccountByEmail(activeAccount.email)?.let { syncedAccount ->
                            applyAuthenticatedAccount(syncedAccount)
                        }
                    }
                    val msg = if (useEnglish) {
                        "Cloud sync complete (${result.pushedRecords} pushed, ${result.pulledRecords} pulled)."
                    } else {
                        "ক্লাউড সিঙ্ক সম্পন্ন (${result.pushedRecords}টি আপলোড, ${result.pulledRecords}টি ডাউনলোড)।"
                    }
                    _uiState.update {
                        it.copy(
                            supabaseConnected = true,
                            supabaseStatusMessage = msg
                        )
                    }
                    if (!silent) showSnackbar(msg)
                }
                is SupabaseSyncResult.Skipped -> {
                    val msg = if (useEnglish) result.messageEn else result.messageBn
                    _uiState.update { it.copy(supabaseStatusMessage = msg) }
                    if (!silent) showSnackbar(msg)
                }
                is SupabaseSyncResult.Failure -> {
                    val msg = if (useEnglish) result.messageEn else result.messageBn
                    _uiState.update {
                        it.copy(
                            supabaseConnected = false,
                            supabaseStatusMessage = msg
                        )
                    }
                    if (!silent) showSnackbar(msg)
                }
            }
            refreshSupabaseStatus()
        }
    }

    // --- Business Actions ---

    fun createProject(
        name: String,
        type: ProjectType,
        siteAddress: String,
        latitude: Double,
        longitude: Double,
        geofenceRadius: Int,
        clientName: String,
        clientMobile: String,
        totalAreaOrValue: Double,
        rateOrMilestones: Double,
        startDate: String = com.example.util.BanglaFormatter.todayIsoDate(),
        projectCategory: String = "আবাসিক ভবন",
        materialScope: MaterialScope = MaterialScope.WITHOUT_MATERIALS,
        laborBillingMode: LaborBillingMode = LaborBillingMode.NOT_APPLICABLE,
        laborPerHeadRate: Double = 0.0,
        laborSettlementStages: Int = 0,
        initialStatus: ProjectStatus = ProjectStatus.ACTIVE,
        buildingSpec: String = "",
        projectNotes: String = "",
        assignedSupervisorIds: List<String> = emptyList(),
        expectedEndDate: String = "",
        estimatedBudget: Double = 0.0,
        advancePaymentAmount: Double = 0.0,
        milestoneTerms: String = "",
        dailyWorkerCountEstimate: Int = 0,
        overtimeHourlyRate: Double = 0.0,
        clientEmail: String = "",
        clientAddress: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.createProject(
                    name = name,
                    type = type,
                    siteAddress = siteAddress,
                    latitude = latitude,
                    longitude = longitude,
                    geofenceRadius = geofenceRadius,
                    clientName = clientName,
                    clientMobile = clientMobile,
                    totalAreaOrValue = totalAreaOrValue,
                    rateOrMilestones = rateOrMilestones,
                    startDate = startDate,
                    projectCategory = projectCategory,
                    materialScope = materialScope,
                    laborBillingMode = laborBillingMode,
                    laborPerHeadRate = laborPerHeadRate,
                    laborSettlementStages = laborSettlementStages,
                    initialStatus = initialStatus,
                    buildingSpec = buildingSpec,
                    projectNotes = projectNotes,
                    assignedSupervisorIds = assignedSupervisorIds,
                    expectedEndDate = expectedEndDate,
                    estimatedBudget = estimatedBudget,
                    advancePaymentAmount = advancePaymentAmount,
                    milestoneTerms = milestoneTerms,
                    dailyWorkerCountEstimate = dailyWorkerCountEstimate,
                    overtimeHourlyRate = overtimeHourlyRate,
                    clientEmail = clientEmail,
                    clientAddress = clientAddress
                )
                val useEnglish = _uiState.value.isEnglishLanguage
                showSnackbar(
                    if (useEnglish) "Project created successfully!"
                    else "নতুন প্রজেক্ট সফলভাবে তৈরি হয়েছে!"
                )
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    fun updateProjectStatus(project: ProjectEntity, newStatus: ProjectStatus) {
        viewModelScope.launch {
            val updated = project.copy(status = newStatus)
            repository.updateProject(updated)
            showSnackbar("প্রজেক্টের স্ট্যাটাস '${newStatus.banglaLabel}' এ পরিবর্তিত হয়েছে।")
        }
    }

    /**
     * PRD CT-P6 & CT-07: Update editable project details while preserving immutable clientId.
     */
    fun updateProjectDetails(updated: ProjectEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val existing = _uiState.value.projects.find { it.id == updated.id }
                val safeProject = if (existing != null) {
                    updated.copy(clientId = existing.clientId, createdAt = existing.createdAt)
                } else {
                    updated
                }
                repository.updateProject(safeProject)
                val useEnglish = _uiState.value.isEnglishLanguage
                showSnackbar(
                    if (useEnglish) "Project settings updated successfully."
                    else "প্রজেক্টের সেটিংস সফলভাবে আপডেট হয়েছে।"
                )
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    /**
     * PRD CT-M3: Update contractor organization profile and default site preferences.
     */
    fun updateOrganizationProfile(
        name: String,
        address: String,
        phone: String,
        contractorName: String,
        defaultGeofenceMeters: Int,
        showWorkerCountToClient: Boolean,
        logoPhotoUrl: String? = null,
        contractorPhotoUrl: String? = null,
        updatePhotos: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val current = _uiState.value.organization ?: OrganizationEntity(id = "org_1")
                val updated = current.copy(
                    uniqueCode = com.example.util.UniqueCodeGenerator.resolveCode(current.uniqueCode, "ORG", current.id),
                    contractorUniqueCode = com.example.util.UniqueCodeGenerator.resolveCode(
                        current.contractorUniqueCode,
                        "CTR",
                        current.contractorEmail.ifBlank { current.contractorMobile.ifBlank { current.id } }
                    ),
                    name = name.trim(),
                    address = address.trim(),
                    phone = phone.trim(),
                    contractorName = contractorName.trim().ifBlank { current.contractorName },
                    logoPhotoUrl = if (updatePhotos) logoPhotoUrl?.takeIf { it.isNotBlank() } else current.logoPhotoUrl,
                    contractorPhotoUrl = if (updatePhotos) contractorPhotoUrl?.takeIf { it.isNotBlank() } else current.contractorPhotoUrl,
                    defaultGeofenceMeters = defaultGeofenceMeters.coerceIn(50, 500),
                    showWorkerCountToClient = showWorkerCountToClient,
                    isSetupComplete = true
                )
                repository.updateOrganization(updated)
                _uiState.update { state ->
                    val acct = state.currentAccount
                    if (acct != null && acct.role == AppRole.CONTRACTOR) {
                        state.copy(
                            currentAccount = acct.copy(
                                fullName = updated.contractorName.ifBlank { acct.fullName },
                                organizationName = updated.name.ifBlank { acct.organizationName },
                                uniqueCode = updated.contractorUniqueCode
                            )
                        )
                    } else state
                }
                val useEnglish = _uiState.value.isEnglishLanguage
                showSnackbar(
                    if (useEnglish) "Organization profile updated successfully."
                    else "প্রতিষ্ঠানের প্রোফাইল সফলভাবে সংরক্ষিত হয়েছে।"
                )
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    fun updateClientProfile(
        clientId: String,
        name: String,
        email: String,
        address: String,
        profilePhotoUrl: String? = null,
        updatePhoto: Boolean = false,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val ok = repository.updateClientProfile(
                    clientId = clientId,
                    name = name,
                    email = email,
                    address = address,
                    profilePhotoUrl = profilePhotoUrl,
                    updatePhoto = updatePhoto
                )
                if (ok) {
                    val useEnglish = _uiState.value.isEnglishLanguage
                    showSnackbar(
                        if (useEnglish) "Client profile updated successfully."
                        else "ক্লায়েন্ট প্রোফাইল সফলভাবে আপডেট হয়েছে।"
                    )
                    onSuccess()
                }
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    fun changeAccountPassword(newPassword: String, onSuccess: () -> Unit = {}) {
        val current = _uiState.value.currentAccount ?: return
        viewModelScope.launch {
            val useEnglish = _uiState.value.isEnglishLanguage
            when (val result = repository.changePassword(current.id, newPassword)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(currentAccount = result.account) }
                    showSnackbar(
                        if (useEnglish) "Password updated successfully."
                        else "পাসওয়ার্ড সফলভাবে পরিবর্তন হয়েছে।"
                    )
                    onSuccess()
                }
                is AuthResult.Error -> {
                    showSnackbar(if (useEnglish) result.messageEn else result.messageBn)
                }
            }
        }
    }

    fun assignSupervisorToProject(supervisorId: String, project: ProjectEntity, assign: Boolean) {
        viewModelScope.launch {
            val currentWorker = _uiState.value.workers.find { it.id == supervisorId } ?: return@launch
            val assignedList = currentWorker.assignedProjectIds.split(",").filter { it.isNotBlank() }.toMutableList()
            if (assign) {
                if (!assignedList.contains(project.id)) assignedList.add(project.id)
            } else {
                assignedList.remove(project.id)
            }
            val updatedWorker = currentWorker.copy(assignedProjectIds = assignedList.joinToString(","))
            AppDatabase.getDatabase(getApplication(), viewModelScope).projectKhataDao().updateWorker(updatedWorker)
            showSnackbar(if (assign) "সুপারভাইজার অ্যাসাইন করা হয়েছে।" else "সুপারভাইজার সরানো হয়েছে (খোলা এন্ট্রি হস্তান্তর প্রয়োজন)।")
        }
    }

    fun createWorker(
        name: String,
        mobile: String,
        designationId: String,
        isSupervisor: Boolean,
        assignedProjects: List<String>,
        profilePhotoUrl: String? = null,
        customDailyWage: Double? = null,
        customHourlyOvertimeRate: Double? = null,
        fatherName: String = "",
        nidNumber: String = "",
        bloodGroup: String = "",
        emergencyContactName: String = "",
        emergencyContactPhone: String = "",
        presentAddress: String = "",
        permanentAddress: String = "",
        skillLevel: String = "দক্ষ (Skilled)",
        experienceYears: Int = 0,
        joiningDate: String = com.example.util.BanglaFormatter.todayIsoDate(),
        paymentMethodPreference: String = "ক্যাশ (Cash)",
        paymentAccountNumber: String = "",
        specialNotes: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                repository.createWorker(
                    name = name,
                    mobile = mobile,
                    designationId = designationId,
                    isSupervisor = isSupervisor,
                    assignedProjectIds = assignedProjects,
                    profilePhotoUrl = profilePhotoUrl,
                    customDailyWage = customDailyWage,
                    customHourlyOvertimeRate = customHourlyOvertimeRate,
                    fatherName = fatherName,
                    nidNumber = nidNumber,
                    bloodGroup = bloodGroup,
                    emergencyContactName = emergencyContactName,
                    emergencyContactPhone = emergencyContactPhone,
                    presentAddress = presentAddress,
                    permanentAddress = permanentAddress,
                    skillLevel = skillLevel,
                    experienceYears = experienceYears,
                    joiningDate = joiningDate,
                    paymentMethodPreference = paymentMethodPreference,
                    paymentAccountNumber = paymentAccountNumber,
                    specialNotes = specialNotes
                )
                showSnackbar("${if (isSupervisor) "সুপারভাইজার" else "শ্রমিক"} সফলভাবে নিবন্ধিত হয়েছে। প্রাথমিক পাসওয়ার্ড: মোবাইলের শেষ ৬ সংখ্যা।")
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    fun toggleWorkerActive(worker: WorkerEntity) {
        viewModelScope.launch {
            val newStatus = !worker.isActive
            repository.updateWorkerStatus(worker.id, newStatus)
            showSnackbar(
                if (newStatus) "${worker.name} সক্রিয় করা হয়েছে।"
                else "${worker.name} নিষ্ক্রিয় করা হয়েছে (লগইন বন্ধ)।"
            )
        }
    }

    fun updateWorkerDetails(
        workerId: String,
        name: String,
        designationId: String,
        mobile: String? = null,
        profilePhotoUrl: String? = null,
        updatePhoto: Boolean = false,
        customDailyWage: Double? = null,
        customHourlyOvertimeRate: Double? = null,
        updateCustomWages: Boolean = false,
        fatherName: String? = null,
        nidNumber: String? = null,
        bloodGroup: String? = null,
        emergencyContactName: String? = null,
        emergencyContactPhone: String? = null,
        presentAddress: String? = null,
        permanentAddress: String? = null,
        skillLevel: String? = null,
        experienceYears: Int? = null,
        paymentMethodPreference: String? = null,
        paymentAccountNumber: String? = null,
        specialNotes: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val ok = repository.updateWorkerDetails(
                workerId = workerId,
                newName = name,
                newDesignationId = designationId,
                newMobile = mobile,
                profilePhotoUrl = profilePhotoUrl,
                updatePhoto = updatePhoto,
                customDailyWage = customDailyWage,
                customHourlyOvertimeRate = customHourlyOvertimeRate,
                updateCustomWages = updateCustomWages,
                fatherName = fatherName,
                nidNumber = nidNumber,
                bloodGroup = bloodGroup,
                emergencyContactName = emergencyContactName,
                emergencyContactPhone = emergencyContactPhone,
                presentAddress = presentAddress,
                permanentAddress = permanentAddress,
                skillLevel = skillLevel,
                experienceYears = experienceYears,
                paymentMethodPreference = paymentMethodPreference,
                paymentAccountNumber = paymentAccountNumber,
                specialNotes = specialNotes
            )
            if (ok) {
                showSnackbar("শ্রমিকের তথ্য আপডেট হয়েছে।")
                onSuccess()
            }
        }
    }

    fun resetWorkerPassword(workerId: String) {
        viewModelScope.launch {
            repository.resetWorkerPassword(workerId)
            showSnackbar(com.example.util.ContractorStrings.PASSWORD_RESET_SUCCESS)
        }
    }

    fun promoteWorkerToSupervisor(
        workerId: String,
        newDesignationId: String? = null,
        assignedProjectIds: List<String> = emptyList(),
        onSuccess: (WorkerEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val promoted = repository.promoteWorkerToSupervisor(
                workerId = workerId,
                newDesignationId = newDesignationId,
                assignedProjectIds = assignedProjectIds
            )
            if (promoted != null) {
                val useEnglish = _uiState.value.isEnglishLanguage
                val code = promoted.effectiveUniqueCode()
                showSnackbar(
                    if (useEnglish) "${promoted.name} promoted to Supervisor ($code)."
                    else "${promoted.name} সুপারভাইজার পদে পদোন্নতি পেয়েছেন ($code)।"
                )
                onSuccess(promoted)
            }
        }
    }

    fun memberDetailsFlow(workerId: String): Flow<MemberDetails?> =
        repository.memberDetails(workerId)

    fun getMemberDetailsFromState(workerId: String, state: UiState = _uiState.value): MemberDetails? {
        val worker = state.workers.find { it.id == workerId } ?: return null
        return ProjectKhataRepository.buildMemberDetails(
            worker = worker,
            designations = state.designations,
            projects = state.projects,
            attendances = state.attendances,
            payments = state.payments,
            allocations = state.paymentAllocations
        )
    }

    fun approveAttendance(attendance: AttendanceEntity, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            repository.approveAttendance(attendance, approve, reason)
            showSnackbar(if (approve) "হাজিরা অনুমোদিত হয়েছে।" else "হাজিরা প্রত্যাখ্যাত হয়েছে।")
        }
    }

    fun approveDailyEntry(entry: DailyEntryEntity, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            repository.approveDailyEntry(entry, approve, reason)
            showSnackbar(if (approve) "দৈনিক এন্ট্রি অনুমোদিত ও লক করা হয়েছে।" else "দৈনিক এন্ট্রি পুনরায় খোলা হয়েছে।")
        }
    }

    fun approveSiteExpense(expense: SiteExpenseEntity, approve: Boolean, reason: String = "") {
        viewModelScope.launch {
            repository.approveSiteExpense(expense, approve, reason)
            showSnackbar(if (approve) "সাইট খরচ অনুমোদিত হয়েছে।" else "সাইট খরচ প্রত্যাখ্যাত হয়েছে।")
        }
    }

    fun recordCashPayment(workerId: String, amount: Double, date: String, note: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            // Compute FIFO project-wise allocations across projects where worker has earned wages
            val currentState = _uiState.value
            val workerAtts = currentState.attendances
                .filter { it.workerId == workerId && it.earnedWage > 0 }
                .sortedBy { it.attendanceDate }

            val projectEarnedMap = linkedMapOf<String, Double>()
            workerAtts.forEach { att ->
                projectEarnedMap[att.projectId] = (projectEarnedMap[att.projectId] ?: 0.0) + att.earnedWage
            }

            var remainingToAllocate = amount
            val allocations = mutableListOf<Pair<String, Double>>()
            for ((projId, projEarned) in projectEarnedMap) {
                if (remainingToAllocate <= 0.0) break
                val alloc = minOf(remainingToAllocate, projEarned)
                if (alloc > 0.0) {
                    allocations.add(projId to alloc)
                    remainingToAllocate -= alloc
                }
            }
            if (remainingToAllocate > 0.0) {
                val fallbackProjId = projectEarnedMap.keys.firstOrNull()
                    ?: currentState.projects.firstOrNull()?.id
                    ?: "proj_1"
                val existingIdx = allocations.indexOfFirst { it.first == fallbackProjId }
                if (existingIdx >= 0) {
                    val prev = allocations[existingIdx]
                    allocations[existingIdx] = prev.first to (prev.second + remainingToAllocate)
                } else {
                    allocations.add(fallbackProjId to remainingToAllocate)
                }
            }

            repository.recordCashPayment(
                workerId = workerId,
                amount = amount,
                date = date,
                note = note,
                projectAllocations = allocations
            )
            showSnackbar("মজুরি পেমেন্ট সফলভাবে রেকর্ড হয়েছে (FIFO বরাদ্দ)।")
            onSuccess()
        }
    }

    fun addMaterial(
        projectId: String,
        itemName: String,
        unit: String,
        qty: Double,
        unitPrice: Double,
        date: String,
        invoice: String,
        voucherPhotoUrl: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val total = qty * unitPrice
            val mat = MaterialEntity(
                id = "mat_" + java.util.UUID.randomUUID().toString().take(8),
                projectId = projectId,
                itemName = itemName,
                unit = unit,
                quantity = qty,
                unitPrice = unitPrice,
                totalAmount = total,
                deliveryDate = date,
                addedByRole = AddedByRole.CONTRACTOR,
                invoiceOrSlipNumber = invoice,
                voucherPhotoUrl = voucherPhotoUrl
            )
            repository.addMaterial(mat)
            showSnackbar("মালামাল অন্তর্ভুক্তি সম্পন্ন হয়েছে।")
            onSuccess()
        }
    }

    fun addClientPayment(projectId: String, clientId: String, amount: Double, date: String, method: String, mr: String, note: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val cp = ClientPaymentEntity(
                id = "cp_" + java.util.UUID.randomUUID().toString().take(8),
                projectId = projectId,
                clientId = clientId,
                amount = amount,
                paymentDate = date,
                paymentMethod = method,
                receiptNumber = mr,
                note = note
            )
            repository.addClientPayment(cp)
            showSnackbar("ক্লায়েন্ট পেমেন্ট রেকর্ড হয়েছে।")
            onSuccess()
        }
    }

    fun addDesignation(nameBengali: String, nameEnglish: String, dailyWage: Double, otRate: Double, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val d = DesignationEntity(
                id = "desig_" + java.util.UUID.randomUUID().toString().take(8),
                nameBengali = nameBengali.trim(),
                nameEnglish = nameEnglish.trim(),
                dailyWage = dailyWage,
                hourlyOvertimeRate = otRate,
                halfDayRatio = 0.5
            )
            repository.addDesignation(d)
            showSnackbar("নতুন পদ ও মজুরি হার যুক্ত হয়েছে।")
            onSuccess()
        }
    }

    /**
     * PRD CT-14: Edit designation wage/OT rate.
     */
    fun updateDesignation(designation: DesignationEntity, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.updateDesignation(designation)
                val useEnglish = _uiState.value.isEnglishLanguage
                showSnackbar(
                    if (useEnglish) "Designation updated successfully."
                    else "পদ ও মজুরির হার আপডেট হয়েছে।"
                )
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    /**
     * PRD CT-21: Delete designation only when no worker is assigned to it.
     */
    fun deleteDesignation(designation: DesignationEntity) {
        viewModelScope.launch {
            val useEnglish = _uiState.value.isEnglishLanguage
            val deleted = repository.deleteDesignationIfUnused(designation)
            if (deleted) {
                showSnackbar(
                    if (useEnglish) "Designation deleted."
                    else "পদটি সফলভাবে মুছে ফেলা হয়েছে।"
                )
            } else {
                showSnackbar(
                    if (useEnglish) "Cannot delete: this designation is currently assigned to one or more workers."
                    else "মুছে ফেলা যাবে না: এই পদটিতে বর্তমানে শ্রমিক নিযুক্ত রয়েছে (PRD CT-21)।"
                )
            }
        }
    }

    /**
     * PRD CT-C9: Persist a locked Bill Ledger snapshot so the Client can review and verify it.
     */
    fun saveBillLedgerSnapshot(
        project: ProjectEntity,
        summary: com.example.util.ProjectClientBillSummary,
        periodTitle: String = "",
        startDate: String = project.startDate,
        endDate: String = com.example.util.BanglaFormatter.todayIsoDate(),
        onSaved: (BillLedgerEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val useEnglish = _uiState.value.isEnglishLanguage
                val useEnglishNums = _uiState.value.isEnglishNumerals
                val resolvedTitle = periodTitle.trim().ifBlank {
                    val todayLabel = com.example.util.BanglaFormatter.formatBanglaDate(endDate, useEnglishNums)
                    if (useEnglish) "Bill Statement ($todayLabel)" else "বিল খতিয়ান ($todayLabel)"
                }
                val totalPaidWithAdvance = summary.recordedClientPayments + project.advancePaymentAmount
                val netDue = (summary.totalClientBillable - totalPaidWithAdvance).coerceAtLeast(0.0)
                val ledger = BillLedgerEntity(
                    id = "bill_" + java.util.UUID.randomUUID().toString().take(8),
                    projectId = project.id,
                    clientId = project.clientId,
                    periodTitle = resolvedTitle,
                    startDate = startDate,
                    endDate = endDate,
                    totalWages = summary.clientLaborBill,
                    totalMaterials = summary.materialsAmount,
                    totalSiteExpenses = summary.approvedSiteExpenses,
                    totalClientPaid = totalPaidWithAdvance,
                    balanceDue = netDue,
                    isLocked = true
                )
                repository.saveBillLedgerSnapshot(ledger)
                showSnackbar(
                    if (useEnglish) "Bill Ledger saved and shared with client portal."
                    else "বিল খতিয়ান সংরক্ষিত হয়েছে এবং ক্লায়েন্ট পোর্টালে পাঠানো হয়েছে।"
                )
                onSaved(ledger)
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    /**
     * PRD CT-10: Allow Contractor to directly record daily attendance for a project (auto-approved).
     */
    fun submitContractorDailyAttendance(
        project: ProjectEntity,
        entryDate: String,
        attendanceRows: List<Triple<WorkerEntity, AttendanceStatus, Double>>,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val designationsById = state.designations.associateBy { it.id }
                val actorName = state.organization?.contractorName?.ifBlank { null }
                    ?: state.currentAccount?.fullName
                    ?: "ঠিকাদার"

                val entryId = "de_" + java.util.UUID.randomUUID().toString().take(8)
                val entry = DailyEntryEntity(
                    id = entryId,
                    projectId = project.id,
                    supervisorId = "contractor_direct",
                    entryDate = entryDate,
                    status = DailyEntryStatus.APPROVED,
                    note = note.trim(),
                    approvedAt = System.currentTimeMillis()
                )

                val attendances = attendanceRows.map { (worker, status, overtimeHours) ->
                    val desig = designationsById[worker.designationId]
                    val dailyWage = worker.effectiveDailyWage(desig)
                    val otRate = worker.effectiveOvertimeRate(desig)
                    val halfDayRatio = desig?.halfDayRatio ?: 0.5

                    val baseWage = when (status) {
                        AttendanceStatus.PRESENT -> dailyWage
                        AttendanceStatus.HALF_DAY -> dailyWage * halfDayRatio
                        AttendanceStatus.ABSENT -> 0.0
                    }
                    val validOt = if (status == AttendanceStatus.ABSENT) 0.0 else overtimeHours.coerceAtLeast(0.0)
                    val earnedWage = baseWage + (validOt * otRate)

                    val existingAtt = state.attendances.find {
                        it.projectId == project.id &&
                            it.workerId == worker.id &&
                            it.attendanceDate == entryDate
                    }
                    AttendanceEntity(
                        id = existingAtt?.id ?: ("att_" + java.util.UUID.randomUUID().toString().take(8)),
                        dailyEntryId = entryId,
                        projectId = project.id,
                        workerId = worker.id,
                        attendanceDate = entryDate,
                        status = status,
                        overtimeHours = validOt,
                        latitude = project.latitude,
                        longitude = project.longitude,
                        distanceFromSiteMeters = 0.0,
                        isWithinGeofence = true,
                        isBackdated = false,
                        approvalStatus = ApprovalStatus.APPROVED,
                        approvalNote = "ঠিকাদার কর্তৃক সরাসরি এন্ট্রি",
                        earnedWage = earnedWage,
                        allocatedPaidAmount = existingAtt?.allocatedPaidAmount ?: 0.0
                    )
                }

                repository.submitDailyEntryWithAttendances(
                    entry = entry,
                    attendances = attendances,
                    actorName = actorName,
                    actorRoleLabel = "ঠিকাদার (Contractor)"
                )
                val useEnglish = state.isEnglishLanguage
                showSnackbar(
                    if (useEnglish) "Daily attendance recorded and approved."
                    else "দৈনিক হাজিরা সফলভাবে সংরক্ষণ ও অনুমোদন হয়েছে!"
                )
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    // --- Supervisor & Client Role Actions ---

    fun submitSupervisorDailyAttendance(
        projectId: String,
        supervisorId: String,
        entryDate: String,
        note: String,
        isWithinGeofence: Boolean,
        workerMarks: List<Triple<String, AttendanceStatus, Double>>,
        backdatedReason: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val state = _uiState.value
                val supervisor = state.workers.find { it.id == supervisorId }
                val project = state.projects.find { it.id == projectId }
                val designationsById = state.designations.associateBy { it.id }
                val workersById = state.workers.associateBy { it.id }

                val backdatedDays = com.example.util.BanglaFormatter.computeBackdatedDays(entryDate)
                val isBackdated = backdatedDays > 0
                val trimmedReason = backdatedReason.trim()

                val entryId = "de_" + java.util.UUID.randomUUID().toString().take(8)
                val entry = DailyEntryEntity(
                    id = entryId,
                    projectId = projectId,
                    supervisorId = supervisorId,
                    entryDate = entryDate,
                    status = DailyEntryStatus.SUBMITTED,
                    note = note.trim(),
                    isBackdated = isBackdated,
                    backdatedDays = backdatedDays,
                    backdatedReason = if (isBackdated) trimmedReason else ""
                )

                val distanceMeters = if (isWithinGeofence) 35.0 else (project?.geofenceRadiusMeters ?: 150) + 120.0
                val approvalStatus = if (isWithinGeofence && !isBackdated) ApprovalStatus.APPROVED else ApprovalStatus.PENDING

                val attendanceEntities = workerMarks.map { (workerId, status, overtimeHours) ->
                    val worker = workersById[workerId]
                    val desig = designationsById[worker?.designationId]
                    val dailyWage = worker?.effectiveDailyWage(desig) ?: desig?.dailyWage ?: 800.0
                    val otRate = worker?.effectiveOvertimeRate(desig) ?: desig?.hourlyOvertimeRate ?: 120.0
                    val halfDayRatio = desig?.halfDayRatio ?: 0.5

                    val baseWage = when (status) {
                        AttendanceStatus.PRESENT -> dailyWage
                        AttendanceStatus.HALF_DAY -> dailyWage * halfDayRatio
                        AttendanceStatus.ABSENT -> 0.0
                    }
                    val validOt = if (status == AttendanceStatus.ABSENT) 0.0 else overtimeHours.coerceAtLeast(0.0)
                    val earnedWage = baseWage + (validOt * otRate)

                    val existingAtt = state.attendances.find {
                        it.projectId == projectId &&
                            it.workerId == workerId &&
                            it.attendanceDate == entryDate
                    }
                    AttendanceEntity(
                        id = existingAtt?.id ?: ("att_" + java.util.UUID.randomUUID().toString().take(8)),
                        dailyEntryId = entryId,
                        projectId = projectId,
                        workerId = workerId,
                        attendanceDate = entryDate,
                        status = status,
                        overtimeHours = validOt,
                        latitude = project?.latitude ?: 23.8103,
                        longitude = project?.longitude ?: 90.4125,
                        distanceFromSiteMeters = distanceMeters,
                        isWithinGeofence = isWithinGeofence,
                        isBackdated = isBackdated,
                        approvalStatus = approvalStatus,
                        approvalNote = when {
                            isBackdated && trimmedReason.isNotBlank() -> trimmedReason
                            !isWithinGeofence -> "সাইটের সীমার বাইরে জমা"
                            else -> ""
                        },
                        earnedWage = earnedWage,
                        allocatedPaidAmount = existingAtt?.allocatedPaidAmount ?: 0.0
                    )
                }

                repository.submitDailyEntryWithAttendances(
                    entry = entry,
                    attendances = attendanceEntities,
                    actorName = supervisor?.name ?: "সুপারভাইজার"
                )
                val useEnglish = state.isEnglishLanguage
                val useEnglishNums = state.isEnglishNumerals
                showSnackbar(
                    when {
                        isBackdated -> if (useEnglish) {
                            "Backdated attendance ($backdatedDays days earlier) sent for contractor approval."
                        } else {
                            "ব্যাকডেটেড হাজিরা (${com.example.util.BanglaFormatter.toBanglaDigits(backdatedDays, useEnglishNums)} দিন পূর্বের) ঠিকাদারের অনুমোদনের জন্য পাঠানো হয়েছে।"
                        }
                        isWithinGeofence -> if (useEnglish) {
                            "Today's attendance recorded and submitted."
                        } else {
                            "আজকের হাজিরা সফলভাবে সংরক্ষণ ও জমা হয়েছে!"
                        }
                        else -> if (useEnglish) {
                            "Attendance submitted (outside site geofence; pending contractor approval)."
                        } else {
                            "হাজিরা জমা হয়েছে (সাইটের বাইরে হওয়ায় ঠিকাদারের অনুমোদনের অপেক্ষায়)।"
                        }
                    }
                )
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    fun submitSupervisorSiteExpense(
        projectId: String,
        supervisorId: String,
        category: String,
        amount: Double,
        date: String,
        note: String,
        voucherPhotoUrl: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val supervisor = _uiState.value.workers.find { it.id == supervisorId }
                val expense = SiteExpenseEntity(
                    id = "exp_" + java.util.UUID.randomUUID().toString().take(8),
                    projectId = projectId,
                    supervisorId = supervisorId,
                    expenseCategory = category.trim(),
                    amount = amount,
                    date = date,
                    status = ApprovalStatus.PENDING,
                    note = note.trim(),
                    voucherPhotoUrl = voucherPhotoUrl
                )
                repository.submitSiteExpense(expense, supervisor?.name ?: "সুপারভাইজার")
                showSnackbar("সাইট খরচ অনুমোদনের জন্য ঠিকাদারের কাছে পাঠানো হয়েছে।")
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    fun addClientMaterial(
        projectId: String,
        clientName: String,
        itemName: String,
        unit: String,
        qty: Double,
        unitPrice: Double,
        date: String,
        invoice: String,
        note: String = "",
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val material = MaterialEntity(
                    id = "mat_" + java.util.UUID.randomUUID().toString().take(8),
                    projectId = projectId,
                    itemName = itemName.trim(),
                    unit = unit.trim().ifBlank { "বস্তা" },
                    quantity = qty,
                    unitPrice = unitPrice,
                    totalAmount = qty * unitPrice,
                    deliveryDate = date,
                    addedByRole = AddedByRole.CLIENT,
                    invoiceOrSlipNumber = invoice.trim(),
                    note = note.trim()
                )
                repository.addMaterialByRole(
                    material = material,
                    actorName = clientName.ifBlank { "ক্লায়েন্ট" },
                    actorRoleLabel = "ক্লায়েন্ট (Client)"
                )
                showSnackbar("ক্লায়েন্টের পক্ষ থেকে মালামাল সফলভাবে যুক্ত হয়েছে।")
                onSuccess()
            } catch (e: Exception) {
                showSnackbar("ত্রুটি: ${e.localizedMessage}")
            }
        }
    }

    /**
     * Refreshes data and displays the shimmer skeleton animation while reloading
     */
    fun refreshData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isProjectsLoading = true, isEntriesLoading = true) }
            kotlinx.coroutines.delay(650)
            _uiState.update { it.copy(isLoading = false, isProjectsLoading = false, isEntriesLoading = false) }
        }
    }
}
