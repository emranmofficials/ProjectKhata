package com.example.data.remote.supabase

import com.example.data.dao.ProjectKhataDao
import com.example.data.model.AppRole
import com.example.data.model.AuthAccountEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface CloudSyncTrigger {
    fun markDirtyAndSyncAsync()
    suspend fun applyMemberWorkspace(payload: MemberAuthPullResponse): AuthAccountEntity?
}

data class SyncStatusSnapshot(
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long? = null,
    val hasPendingChanges: Boolean = false,
    val lastError: String? = null
)

/**
 * Offline-first bidirectional synchronization engine between Room (local SQLite)
 * and Supabase Postgres (PostgREST).
 *
 * Room remains the single source of truth for the UI. Local writes succeed immediately
 * even when offline, mark pending state, and push to Supabase in foreign-key order
 * whenever connectivity and an authenticated Supabase session are available.
 */
class SupabaseSyncManager(
    private val dao: ProjectKhataDao,
    private val client: SupabaseClient,
    private val configStore: SupabaseConfigProvider,
    private val backgroundScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) : CloudSyncTrigger {

    private val syncMutex = Mutex()

    private val _syncStatus = MutableStateFlow(
        SyncStatusSnapshot(
            isSyncing = false,
            lastSyncedAt = configStore.getLastSyncedAt(),
            hasPendingChanges = configStore.hasPendingChanges(),
            lastError = configStore.getLastSyncError()
        )
    )
    val syncStatus: StateFlow<SyncStatusSnapshot> = _syncStatus.asStateFlow()

    override fun markDirtyAndSyncAsync() {
        configStore.markPendingChanges()
        _syncStatus.value = _syncStatus.value.copy(hasPendingChanges = true)
        if (!client.hasActiveSession()) return

        backgroundScope.launch {
            syncBidirectional()
        }
    }

    suspend fun syncBidirectional(): SupabaseSyncResult = syncMutex.withLock {
        if (!client.isConfigured()) {
            return SupabaseSyncResult.Skipped(
                messageBn = "Supabase কনফিগার করা হয়নি।",
                messageEn = "Supabase is not configured."
            )
        }
        if (!client.hasActiveSession()) {
            return SupabaseSyncResult.Skipped(
                messageBn = "ক্লাউড সিঙ্কের জন্য ঠিকাদার অ্যাকাউন্ট দিয়ে অনলাইন লগইন প্রয়োজন।",
                messageEn = "Sign in online with a Contractor account to sync with Supabase."
            )
        }

        val ownerUserId = configStore.getSupabaseUserId().orEmpty()
        val remoteOrgId = configStore.getRemoteOrganizationId() ?: "org_$ownerUserId"

        _syncStatus.value = _syncStatus.value.copy(isSyncing = true, lastError = null)

        return try {
            val localOrg = dao.getOrganizationSync()
            val isFreshDevicePullFirst = (localOrg == null || !localOrg.isSetupComplete) &&
                !configStore.hasPendingChanges() &&
                configStore.getLastSyncedAt() == null

            var pushedCount = 0
            var pulledCount = 0

            if (isFreshDevicePullFirst) {
                pulledCount += pullRemoteInternal(ownerUserId, remoteOrgId)
                pushedCount += pushLocalInternal(ownerUserId, configStore.getRemoteOrganizationId() ?: remoteOrgId)
            } else {
                pushedCount += pushLocalInternal(ownerUserId, remoteOrgId)
                pulledCount += pullRemoteInternal(ownerUserId, configStore.getRemoteOrganizationId() ?: remoteOrgId)
            }

            val syncedAt = System.currentTimeMillis()
            configStore.markSyncSuccess(syncedAt)
            _syncStatus.value = SyncStatusSnapshot(
                isSyncing = false,
                lastSyncedAt = syncedAt,
                hasPendingChanges = false,
                lastError = null
            )
            SupabaseSyncResult.Success(
                pushedRecords = pushedCount,
                pulledRecords = pulledCount,
                syncedAt = syncedAt
            )
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Sync error"
            configStore.saveLastSyncError(msg)
            _syncStatus.value = _syncStatus.value.copy(
                isSyncing = false,
                hasPendingChanges = configStore.hasPendingChanges(),
                lastError = msg
            )
            SupabaseSyncResult.Failure(
                messageBn = "সিঙ্ক ব্যর্থ হয়েছে: $msg",
                messageEn = "Sync failed: $msg"
            )
        }
    }

    private suspend fun pushLocalInternal(ownerUserId: String, remoteOrgId: String): Int {
        val localOrg = dao.getOrganizationSync()
        if (localOrg == null || !localOrg.isSetupComplete) {
            // Cannot satisfy foreign-key / RLS owner check without an initialized organization
            return 0
        }

        var pushed = 0

        // 1. Organization (root parent table)
        client.upsertRows(
            table = "organizations",
            rows = listOf(localOrg.toRemoteDto(remoteOrgId, ownerUserId)),
            rowClass = RemoteOrganizationDto::class.java,
            onConflict = "id"
        ).getOrThrow().also { pushed += it }

        // 2. Independent master data
        val clients = dao.getAllClientsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("clients", clients, RemoteClientDto::class.java).getOrThrow().also { pushed += it }

        val designations = dao.getAllDesignationsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("designations", designations, RemoteDesignationDto::class.java).getOrThrow().also { pushed += it }

        // 3. Projects & Workers
        val projects = dao.getAllProjectsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("projects", projects, RemoteProjectDto::class.java).getOrThrow().also { pushed += it }

        val workers = dao.getAllWorkersSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("workers", workers, RemoteWorkerDto::class.java).getOrThrow().also { pushed += it }

        // 4. Operational records
        val dailyEntries = dao.getAllDailyEntriesSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("daily_entries", dailyEntries, RemoteDailyEntryDto::class.java).getOrThrow().also { pushed += it }

        val attendances = dao.getAllAttendancesSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("attendances", attendances, RemoteAttendanceDto::class.java).getOrThrow().also { pushed += it }

        val payments = dao.getAllPaymentsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("payments", payments, RemotePaymentDto::class.java).getOrThrow().also { pushed += it }

        val allocations = dao.getAllPaymentAllocationsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("payment_allocations", allocations, RemotePaymentAllocationDto::class.java).getOrThrow().also { pushed += it }

        val materials = dao.getAllMaterialsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("materials", materials, RemoteMaterialDto::class.java).getOrThrow().also { pushed += it }

        val expenses = dao.getAllSiteExpensesSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("site_expenses", expenses, RemoteSiteExpenseDto::class.java).getOrThrow().also { pushed += it }

        val clientPayments = dao.getAllClientPaymentsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("client_payments", clientPayments, RemoteClientPaymentDto::class.java).getOrThrow().also { pushed += it }

        val billLedgers = dao.getAllBillLedgersSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("bill_ledgers", billLedgers, RemoteBillLedgerDto::class.java).getOrThrow().also { pushed += it }

        val auditLogs = dao.getAllAuditLogsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("audit_logs", auditLogs, RemoteAuditLogDto::class.java).getOrThrow().also { pushed += it }

        val authAccounts = dao.getAllAuthAccountsSync().map { it.toRemoteDto(remoteOrgId) }
        client.upsertRows("auth_accounts", authAccounts, RemoteAuthAccountDto::class.java).getOrThrow().also { pushed += it }

        return pushed
    }

    private suspend fun pullRemoteInternal(ownerUserId: String, fallbackOrgId: String): Int {
        val orgs = client.fetchRows(
            table = "organizations",
            rowClass = RemoteOrganizationDto::class.java,
            filters = mapOf("owner_user_id" to "eq.$ownerUserId", "limit" to "1")
        ).getOrThrow()

        val remoteOrg = orgs.firstOrNull() ?: return 0
        val resolvedOrgId = remoteOrg.id.ifBlank { fallbackOrgId }
        configStore.saveRemoteOrganizationId(resolvedOrgId)

        val orgFilter = mapOf("organization_id" to "eq.$resolvedOrgId")

        val remoteDesignations = client.fetchRows("designations", RemoteDesignationDto::class.java, orgFilter).getOrThrow()
        val remoteClients = client.fetchRows("clients", RemoteClientDto::class.java, orgFilter).getOrThrow()
        val remoteProjects = client.fetchRows("projects", RemoteProjectDto::class.java, orgFilter).getOrThrow()
        val remoteWorkers = client.fetchRows("workers", RemoteWorkerDto::class.java, orgFilter).getOrThrow()
        val remoteEntries = client.fetchRows("daily_entries", RemoteDailyEntryDto::class.java, orgFilter).getOrThrow()
        val remoteAttendances = client.fetchRows("attendances", RemoteAttendanceDto::class.java, orgFilter).getOrThrow()
        val remotePayments = client.fetchRows("payments", RemotePaymentDto::class.java, orgFilter).getOrThrow()
        val remoteAllocations = client.fetchRows("payment_allocations", RemotePaymentAllocationDto::class.java, orgFilter).getOrThrow()
        val remoteMaterials = client.fetchRows("materials", RemoteMaterialDto::class.java, orgFilter).getOrThrow()
        val remoteExpenses = client.fetchRows("site_expenses", RemoteSiteExpenseDto::class.java, orgFilter).getOrThrow()
        val remoteClientPayments = client.fetchRows("client_payments", RemoteClientPaymentDto::class.java, orgFilter).getOrThrow()
        val remoteBillLedgers = client.fetchRows("bill_ledgers", RemoteBillLedgerDto::class.java, orgFilter).getOrThrow()
        val remoteAuditLogs = client.fetchRows("audit_logs", RemoteAuditLogDto::class.java, orgFilter).getOrThrow()
        val remoteAuthAccounts = client.fetchRows("auth_accounts", RemoteAuthAccountDto::class.java, orgFilter).getOrThrow()

        var pulled = persistWorkspaceEntities(
            organization = remoteOrg,
            designations = remoteDesignations,
            clients = remoteClients,
            projects = remoteProjects,
            workers = remoteWorkers,
            dailyEntries = remoteEntries,
            attendances = remoteAttendances,
            payments = remotePayments,
            paymentAllocations = remoteAllocations,
            materials = remoteMaterials,
            siteExpenses = remoteExpenses,
            clientPayments = remoteClientPayments,
            billLedgers = remoteBillLedgers,
            auditLogs = remoteAuditLogs
        )

        if (remoteAuthAccounts.isNotEmpty()) {
            val mappedAccounts = remoteAuthAccounts.map { it.toEntity() }
            // Remove any temporary placeholder contractor row created during fresh-device login
            mappedAccounts.filter { it.role == AppRole.CONTRACTOR && it.email.isNotBlank() }.forEach { remoteContractor ->
                val existingByEmail = dao.getAuthAccountByEmail(remoteContractor.email)
                if (existingByEmail != null && existingByEmail.id != remoteContractor.id) {
                    dao.deleteAuthAccountById(existingByEmail.id)
                }
            }
            dao.insertAuthAccounts(mappedAccounts)
            pulled += mappedAccounts.size
        }

        return pulled
    }

    override suspend fun applyMemberWorkspace(payload: MemberAuthPullResponse): AuthAccountEntity? {
        val remoteAccount = payload.account ?: return null
        val localAccount = remoteAccount.toEntity()
        persistWorkspaceEntities(
            organization = payload.organization,
            designations = payload.designations,
            clients = payload.clients,
            projects = payload.projects,
            workers = payload.workers,
            dailyEntries = payload.dailyEntries,
            attendances = payload.attendances,
            payments = payload.payments,
            paymentAllocations = payload.paymentAllocations,
            materials = payload.materials,
            siteExpenses = payload.siteExpenses,
            clientPayments = payload.clientPayments,
            billLedgers = payload.billLedgers,
            auditLogs = emptyList()
        )
        dao.insertAuthAccount(localAccount)
        configStore.markSyncSuccess(System.currentTimeMillis())
        _syncStatus.value = _syncStatus.value.copy(
            lastSyncedAt = configStore.getLastSyncedAt(),
            hasPendingChanges = false,
            lastError = null
        )
        return localAccount
    }

    private suspend fun persistWorkspaceEntities(
        organization: RemoteOrganizationDto?,
        designations: List<RemoteDesignationDto>,
        clients: List<RemoteClientDto>,
        projects: List<RemoteProjectDto>,
        workers: List<RemoteWorkerDto>,
        dailyEntries: List<RemoteDailyEntryDto>,
        attendances: List<RemoteAttendanceDto>,
        payments: List<RemotePaymentDto>,
        paymentAllocations: List<RemotePaymentAllocationDto>,
        materials: List<RemoteMaterialDto>,
        siteExpenses: List<RemoteSiteExpenseDto>,
        clientPayments: List<RemoteClientPaymentDto>,
        billLedgers: List<RemoteBillLedgerDto>,
        auditLogs: List<RemoteAuditLogDto>
    ): Int {
        var count = 0
        if (organization != null) {
            val localOrgId = dao.getOrganizationSync()?.id ?: "org_1"
            dao.insertOrUpdateOrganization(organization.toEntity(localOrgId))
            count++
        }
        if (designations.isNotEmpty()) {
            dao.insertDesignations(designations.map { it.toEntity() })
            count += designations.size
        }
        if (clients.isNotEmpty()) {
            dao.insertClients(clients.map { it.toEntity() })
            count += clients.size
        }
        if (projects.isNotEmpty()) {
            dao.insertProjects(projects.map { it.toEntity() })
            count += projects.size
        }
        if (workers.isNotEmpty()) {
            dao.insertWorkers(workers.map { it.toEntity() })
            count += workers.size
        }
        if (dailyEntries.isNotEmpty()) {
            dao.insertDailyEntries(dailyEntries.map { it.toEntity() })
            count += dailyEntries.size
        }
        if (attendances.isNotEmpty()) {
            dao.insertAttendances(attendances.map { it.toEntity() })
            count += attendances.size
        }
        if (payments.isNotEmpty()) {
            dao.insertPayments(payments.map { it.toEntity() })
            count += payments.size
        }
        if (paymentAllocations.isNotEmpty()) {
            dao.insertPaymentAllocations(paymentAllocations.map { it.toEntity() })
            count += paymentAllocations.size
        }
        if (materials.isNotEmpty()) {
            dao.insertMaterials(materials.map { it.toEntity() })
            count += materials.size
        }
        if (siteExpenses.isNotEmpty()) {
            dao.insertSiteExpenses(siteExpenses.map { it.toEntity() })
            count += siteExpenses.size
        }
        if (clientPayments.isNotEmpty()) {
            dao.insertClientPayments(clientPayments.map { it.toEntity() })
            count += clientPayments.size
        }
        if (billLedgers.isNotEmpty()) {
            dao.insertBillLedgers(billLedgers.map { it.toEntity() })
            count += billLedgers.size
        }
        if (auditLogs.isNotEmpty()) {
            dao.insertAuditLogs(auditLogs.map { it.toEntity() })
            count += auditLogs.size
        }
        return count
    }
}
