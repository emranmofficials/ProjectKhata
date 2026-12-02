package com.example

import com.example.data.dao.ProjectKhataDao
import com.example.data.model.*
import com.example.data.repository.ProjectKhataRepository
import com.example.util.effectiveUniqueCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkerPromotionUnitTest {

    private class FakeProjectKhataDao : ProjectKhataDao {
        private val workers = MutableStateFlow<List<WorkerEntity>>(emptyList())
        private val authAccounts = MutableStateFlow<List<AuthAccountEntity>>(emptyList())
        private val auditLogs = MutableStateFlow<List<AuditLogEntity>>(emptyList())
        private val designations = MutableStateFlow<List<DesignationEntity>>(emptyList())
        private val dailyEntries = MutableStateFlow<List<DailyEntryEntity>>(emptyList())
        private val attendances = MutableStateFlow<List<AttendanceEntity>>(emptyList())

        override fun getOrganization(): Flow<OrganizationEntity?> = flowOf(null)
        override suspend fun insertOrUpdateOrganization(org: OrganizationEntity) {}

        override fun getAllProjects(): Flow<List<ProjectEntity>> = flowOf(emptyList())
        override fun getProjectById(id: String): Flow<ProjectEntity?> = flowOf(null)
        override suspend fun insertProject(project: ProjectEntity) {}
        override suspend fun updateProject(project: ProjectEntity) {}

        override fun getAllClients(): Flow<List<ClientEntity>> = flowOf(emptyList())
        override suspend fun getClientByMobile(mobile: String): ClientEntity? = null
        override suspend fun getClientById(id: String): ClientEntity? = null
        override suspend fun insertClient(client: ClientEntity) {}
        override suspend fun updateClient(client: ClientEntity) {}

        override fun getAllDesignations(): Flow<List<DesignationEntity>> = designations
        override suspend fun getDesignationById(id: String): DesignationEntity? =
            designations.value.find { it.id == id }
        override suspend fun insertDesignation(designation: DesignationEntity) {
            designations.value = designations.value.filterNot { it.id == designation.id } + designation
        }
        override suspend fun updateDesignation(designation: DesignationEntity) {
            insertDesignation(designation)
        }
        override suspend fun deleteDesignation(designation: DesignationEntity) {
            designations.value = designations.value.filterNot { it.id == designation.id }
        }
        override suspend fun getWorkerCountByDesignationSync(designationId: String): Int =
            workers.value.count { it.designationId == designationId }

        override fun getAllWorkers(): Flow<List<WorkerEntity>> = workers
        override fun getActiveSupervisors(): Flow<List<WorkerEntity>> =
            workers.map { list -> list.filter { it.isSupervisor && it.isActive } }
        override fun getWorkerById(id: String): Flow<WorkerEntity?> =
            workers.map { list -> list.find { it.id == id } }
        override suspend fun getWorkerByIdSync(id: String): WorkerEntity? =
            workers.value.find { it.id == id }
        override suspend fun insertWorker(worker: WorkerEntity) {
            workers.value = workers.value.filterNot { it.id == worker.id } + worker
        }
        override suspend fun updateWorker(worker: WorkerEntity) {
            insertWorker(worker)
        }

        override fun getAllDailyEntries(): Flow<List<DailyEntryEntity>> = dailyEntries
        override fun getDailyEntriesForProject(projectId: String): Flow<List<DailyEntryEntity>> =
            dailyEntries.map { list -> list.filter { it.projectId == projectId } }
        override fun getDailyEntryById(id: String): Flow<DailyEntryEntity?> =
            dailyEntries.map { list -> list.find { it.id == id } }
        override suspend fun insertDailyEntry(entry: DailyEntryEntity) {
            dailyEntries.value = dailyEntries.value.filterNot { it.id == entry.id } + entry
        }
        override suspend fun updateDailyEntry(entry: DailyEntryEntity) {
            insertDailyEntry(entry)
        }

        override fun getAllAttendances(): Flow<List<AttendanceEntity>> = attendances
        override fun getAttendancesForDailyEntry(dailyEntryId: String): Flow<List<AttendanceEntity>> =
            attendances.map { list -> list.filter { it.dailyEntryId == dailyEntryId } }
        override suspend fun getAttendancesForDailyEntrySync(dailyEntryId: String): List<AttendanceEntity> =
            attendances.value.filter { it.dailyEntryId == dailyEntryId }
        override fun getAttendancesForWorker(workerId: String): Flow<List<AttendanceEntity>> =
            attendances.map { list -> list.filter { it.workerId == workerId } }
        override fun getAttendancesForProject(projectId: String): Flow<List<AttendanceEntity>> =
            attendances.map { list -> list.filter { it.projectId == projectId } }
        override suspend fun insertAttendances(attendances: List<AttendanceEntity>) {
            val ids = attendances.map { it.id }.toSet()
            this.attendances.value = this.attendances.value.filterNot { it.id in ids } + attendances
        }
        override suspend fun updateAttendance(attendance: AttendanceEntity) {
            insertAttendances(listOf(attendance))
        }

        override fun getAllPayments(): Flow<List<PaymentEntity>> = flowOf(emptyList())
        override fun getPaymentsForWorker(workerId: String): Flow<List<PaymentEntity>> = flowOf(emptyList())
        override suspend fun insertPayment(payment: PaymentEntity) {}
        override fun getAllPaymentAllocations(): Flow<List<PaymentAllocationEntity>> = flowOf(emptyList())
        override fun getAllocationsForWorker(workerId: String): Flow<List<PaymentAllocationEntity>> = flowOf(emptyList())
        override fun getAllocationsForPayment(paymentId: String): Flow<List<PaymentAllocationEntity>> = flowOf(emptyList())
        override fun getAllocationsForProject(projectId: String): Flow<List<PaymentAllocationEntity>> = flowOf(emptyList())
        override suspend fun insertPaymentAllocations(allocations: List<PaymentAllocationEntity>) {}
        override suspend fun deleteAllocationsForPayment(paymentId: String) {}

        override fun getAllMaterials(): Flow<List<MaterialEntity>> = flowOf(emptyList())
        override fun getMaterialsForProject(projectId: String): Flow<List<MaterialEntity>> = flowOf(emptyList())
        override suspend fun insertMaterial(material: MaterialEntity) {}

        override fun getAllSiteExpenses(): Flow<List<SiteExpenseEntity>> = flowOf(emptyList())
        override fun getSiteExpensesForProject(projectId: String): Flow<List<SiteExpenseEntity>> = flowOf(emptyList())
        override suspend fun insertSiteExpense(expense: SiteExpenseEntity) {}
        override suspend fun updateSiteExpense(expense: SiteExpenseEntity) {}

        override fun getAllClientPayments(): Flow<List<ClientPaymentEntity>> = flowOf(emptyList())
        override fun getClientPaymentsForProject(projectId: String): Flow<List<ClientPaymentEntity>> = flowOf(emptyList())
        override suspend fun insertClientPayment(payment: ClientPaymentEntity) {}

        override fun getAllAuditLogs(): Flow<List<AuditLogEntity>> = auditLogs
        override suspend fun insertAuditLog(log: AuditLogEntity) {
            auditLogs.value = listOf(log) + auditLogs.value
        }

        override fun getAllBillLedgers(): Flow<List<BillLedgerEntity>> = flowOf(emptyList())
        override fun getBillLedgersForProject(projectId: String): Flow<List<BillLedgerEntity>> = flowOf(emptyList())
        override suspend fun insertBillLedger(ledger: BillLedgerEntity) {}

        override fun getActiveProjectsCount(): Flow<Int> = flowOf(0)
        override fun getTotalProjectsCount(): Flow<Int> = flowOf(0)
        override fun getTotalWorkersCount(): Flow<Int> = flowOf(0)
        override fun getActiveWorkersCount(): Flow<Int> = flowOf(0)
        override fun getActiveSupervisorsCount(): Flow<Int> = flowOf(0)
        override fun getTotalMaterialsExpenditure(): Flow<Double> = flowOf(0.0)
        override fun getTotalWagePaymentsExpenditure(): Flow<Double> = flowOf(0.0)
        override fun getTotalSiteExpensesExpenditure(): Flow<Double> = flowOf(0.0)

        override fun getAllAuthAccounts(): Flow<List<AuthAccountEntity>> = authAccounts
        override suspend fun getAuthAccountByMobile(mobile: String): AuthAccountEntity? =
            authAccounts.value.find { it.mobile == mobile }
        override suspend fun getAuthAccountByEmail(email: String): AuthAccountEntity? =
            authAccounts.value.find { it.email.equals(email, ignoreCase = true) }
        override suspend fun getAuthAccountById(id: String): AuthAccountEntity? =
            authAccounts.value.find { it.id == id }
        override suspend fun getAuthAccountByLinkedEntityId(linkedEntityId: String): AuthAccountEntity? =
            authAccounts.value.find { it.linkedEntityId == linkedEntityId }
        override suspend fun getPrimaryAuthAccountByRole(role: AppRole): AuthAccountEntity? =
            authAccounts.value.firstOrNull { it.role == role && it.isActive }
        override suspend fun getAuthAccountCount(): Int = authAccounts.value.size
        override suspend fun getProjectCountSync(): Int = 0
        override suspend fun getDesignationCountSync(): Int = designations.value.size
        override suspend fun insertAuthAccount(account: AuthAccountEntity) {
            authAccounts.value = authAccounts.value.filterNot { it.id == account.id } + account
        }
        override suspend fun updateAuthAccount(account: AuthAccountEntity) {
            insertAuthAccount(account)
        }

        // Offline-First Sync Helpers
        override suspend fun getOrganizationSync(): OrganizationEntity? = null
        override suspend fun getAllProjectsSync(): List<ProjectEntity> = emptyList()
        override suspend fun getAllClientsSync(): List<ClientEntity> = emptyList()
        override suspend fun getAllDesignationsSync(): List<DesignationEntity> = designations.value
        override suspend fun getAllWorkersSync(): List<WorkerEntity> = workers.value
        override suspend fun getAllDailyEntriesSync(): List<DailyEntryEntity> = dailyEntries.value
        override suspend fun getAllAttendancesSync(): List<AttendanceEntity> = attendances.value
        override suspend fun getAllPaymentsSync(): List<PaymentEntity> = emptyList()
        override suspend fun getAllPaymentAllocationsSync(): List<PaymentAllocationEntity> = emptyList()
        override suspend fun getAllMaterialsSync(): List<MaterialEntity> = emptyList()
        override suspend fun getAllSiteExpensesSync(): List<SiteExpenseEntity> = emptyList()
        override suspend fun getAllClientPaymentsSync(): List<ClientPaymentEntity> = emptyList()
        override suspend fun getAllAuditLogsSync(): List<AuditLogEntity> = auditLogs.value
        override suspend fun getAllBillLedgersSync(): List<BillLedgerEntity> = emptyList()
        override suspend fun getAllAuthAccountsSync(): List<AuthAccountEntity> = authAccounts.value
        override suspend fun insertProjects(projects: List<ProjectEntity>) {}
        override suspend fun insertClients(clients: List<ClientEntity>) {}
        override suspend fun insertDesignations(designations: List<DesignationEntity>) {
            designations.forEach { insertDesignation(it) }
        }
        override suspend fun insertWorkers(workers: List<WorkerEntity>) {
            workers.forEach { insertWorker(it) }
        }
        override suspend fun insertDailyEntries(entries: List<DailyEntryEntity>) {
            entries.forEach { insertDailyEntry(it) }
        }
        override suspend fun insertPayments(payments: List<PaymentEntity>) {}
        override suspend fun insertMaterials(materials: List<MaterialEntity>) {}
        override suspend fun insertSiteExpenses(expenses: List<SiteExpenseEntity>) {}
        override suspend fun insertClientPayments(payments: List<ClientPaymentEntity>) {}
        override suspend fun insertAuditLogs(logs: List<AuditLogEntity>) {
            logs.forEach { insertAuditLog(it) }
        }
        override suspend fun insertBillLedgers(ledgers: List<BillLedgerEntity>) {}
        override suspend fun insertAuthAccounts(accounts: List<AuthAccountEntity>) {
            accounts.forEach { insertAuthAccount(it) }
        }
        override suspend fun deleteAuthAccountById(id: String) {
            authAccounts.value = authAccounts.value.filterNot { it.id == id }
        }
    }

    @Test
    fun promoteWorkerToSupervisor_preservesSuffixSyncsAuthAndLogsAudit() = runBlocking {
        val dao = FakeProjectKhataDao()
        val repository = ProjectKhataRepository(dao)

        dao.insertDesignation(
            DesignationEntity("desig_3", "রাজমিস্ত্রি", "Mason", 950.0, 140.0, 0.5)
        )
        dao.insertDesignation(
            DesignationEntity("desig_14", "সাইট সুপারভাইজার", "Site Supervisor", 1300.0, 180.0, 0.5)
        )

        val worker = repository.createWorker(
            name = "মোঃ কালাম মিয়া",
            mobile = "01730000011",
            designationId = "desig_3",
            isSupervisor = false,
            assignedProjectIds = listOf("proj_1")
        )
        val originalCode = worker.effectiveUniqueCode()
        assertTrue(originalCode.startsWith("WRK-"))
        val suffix = originalCode.substringAfter("-")

        val initialAuth = dao.getAuthAccountByLinkedEntityId(worker.id)
        assertNotNull(initialAuth)
        assertEquals(AppRole.WORKER, initialAuth?.role)
        assertEquals(originalCode, initialAuth?.uniqueCode)

        val promoted = repository.promoteWorkerToSupervisor(
            workerId = worker.id,
            newDesignationId = "desig_14",
            assignedProjectIds = listOf("proj_1", "proj_2")
        )

        assertNotNull(promoted)
        assertTrue(promoted!!.isSupervisor)
        assertEquals("SUP-$suffix", promoted.effectiveUniqueCode())
        assertEquals("desig_14", promoted.designationId)
        assertEquals("proj_1,proj_2", promoted.assignedProjectIds)

        val updatedAuth = dao.getAuthAccountByLinkedEntityId(worker.id)
        assertNotNull(updatedAuth)
        assertEquals(AppRole.SUPERVISOR, updatedAuth?.role)
        assertEquals("SUP-$suffix", updatedAuth?.uniqueCode)

        val logs = dao.getAllAuditLogs().first()
        assertTrue(
            logs.any {
                it.actionType == "শ্রমিককে সুপারভাইজারে পদোন্নতি" &&
                    it.oldValues.contains(originalCode) &&
                    it.newValues.contains("SUP-$suffix")
            }
        )

        // Missing worker safely returns null
        assertNull(repository.promoteWorkerToSupervisor("non_existent_id"))
    }

    @Test
    fun updateWorkerDetails_syncsSupervisorAuthMobilePreLogin() = runBlocking {
        val dao = FakeProjectKhataDao()
        val repository = ProjectKhataRepository(dao)
        dao.insertDesignation(
            DesignationEntity("desig_14", "সাইট সুপারভাইজার", "Site Supervisor", 1300.0, 180.0, 0.5)
        )

        val sup = repository.createWorker(
            name = "আনোয়ার হোসেন",
            mobile = "01711111111",
            designationId = "desig_14",
            isSupervisor = true,
            assignedProjectIds = listOf("proj_1")
        )

        val updatedOk = repository.updateWorkerDetails(
            workerId = sup.id,
            newName = "মোঃ আনোয়ার হোসেন",
            newDesignationId = "desig_14",
            newMobile = "01822222222"
        )
        assertTrue(updatedOk)

        val syncedAuth = dao.getAuthAccountByLinkedEntityId(sup.id)
        assertNotNull(syncedAuth)
        assertEquals("মোঃ আনোয়ার হোসেন", syncedAuth?.fullName)
        assertEquals("01822222222", syncedAuth?.mobile)
        assertTrue(
            com.example.util.PasswordHasher.verifyPassword(
                "222222",
                syncedAuth!!.passwordSalt,
                syncedAuth.passwordHash
            )
        )
    }

    @Test
    fun approveDailyEntry_updatesLinkedBackdatedAttendances() = runBlocking {
        val dao = FakeProjectKhataDao()
        val repository = ProjectKhataRepository(dao)

        val entry = DailyEntryEntity(
            id = "de_back_10",
            projectId = "proj_1",
            supervisorId = "sup_1",
            entryDate = "2026-11-28",
            status = DailyEntryStatus.SUBMITTED,
            isBackdated = true,
            backdatedDays = 3,
            backdatedReason = "সাইটে নেটওয়ার্ক সমস্যা ছিল"
        )
        val att = AttendanceEntity(
            id = "att_back_1",
            dailyEntryId = entry.id,
            projectId = "proj_1",
            workerId = "w_1",
            attendanceDate = entry.entryDate,
            status = AttendanceStatus.PRESENT,
            isBackdated = true,
            approvalStatus = ApprovalStatus.PENDING,
            earnedWage = 950.0
        )

        repository.submitDailyEntryWithAttendances(
            entry = entry,
            attendances = listOf(att),
            actorName = "সুপারভাইজার"
        )
        repository.approveDailyEntry(entry, approve = true)

        val updatedEntry = dao.getDailyEntryById(entry.id).first()
        assertEquals(DailyEntryStatus.APPROVED, updatedEntry?.status)
        val updatedAtts = dao.getAttendancesForDailyEntrySync(entry.id)
        assertEquals(1, updatedAtts.size)
        assertEquals(ApprovalStatus.APPROVED, updatedAtts.first().approvalStatus)
    }
}
