package com.example.data.dao

import androidx.room.*
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectKhataDao {

    // --- Organization ---
    @Query("SELECT * FROM organizations LIMIT 1")
    fun getOrganization(): Flow<OrganizationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateOrganization(org: OrganizationEntity)

    // --- Projects ---
    @Query("SELECT * FROM projects ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun getProjectById(id: String): Flow<ProjectEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: ProjectEntity)

    @Update
    suspend fun updateProject(project: ProjectEntity)

    // --- Clients ---
    @Query("SELECT * FROM clients ORDER BY createdAt DESC")
    fun getAllClients(): Flow<List<ClientEntity>>

    @Query("SELECT * FROM clients WHERE mobile = :mobile LIMIT 1")
    suspend fun getClientByMobile(mobile: String): ClientEntity?

    @Query("SELECT * FROM clients WHERE id = :id LIMIT 1")
    suspend fun getClientById(id: String): ClientEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: ClientEntity)

    @Update
    suspend fun updateClient(client: ClientEntity)

    // --- Designations ---
    @Query("SELECT * FROM designations ORDER BY dailyWage DESC")
    fun getAllDesignations(): Flow<List<DesignationEntity>>

    @Query("SELECT * FROM designations WHERE id = :id LIMIT 1")
    suspend fun getDesignationById(id: String): DesignationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesignation(designation: DesignationEntity)

    @Update
    suspend fun updateDesignation(designation: DesignationEntity)

    @Delete
    suspend fun deleteDesignation(designation: DesignationEntity)

    @Query("SELECT COUNT(*) FROM workers WHERE designationId = :designationId")
    suspend fun getWorkerCountByDesignationSync(designationId: String): Int

    // --- Workers & Supervisors ---
    @Query("SELECT * FROM workers ORDER BY createdAt DESC")
    fun getAllWorkers(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE isSupervisor = 1 AND isActive = 1")
    fun getActiveSupervisors(): Flow<List<WorkerEntity>>

    @Query("SELECT * FROM workers WHERE id = :id LIMIT 1")
    fun getWorkerById(id: String): Flow<WorkerEntity?>

    @Query("SELECT * FROM workers WHERE id = :id LIMIT 1")
    suspend fun getWorkerByIdSync(id: String): WorkerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorker(worker: WorkerEntity)

    @Update
    suspend fun updateWorker(worker: WorkerEntity)

    // --- Daily Entries ---
    @Query("SELECT * FROM daily_entries ORDER BY entryDate DESC, createdAt DESC")
    fun getAllDailyEntries(): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE projectId = :projectId ORDER BY entryDate DESC")
    fun getDailyEntriesForProject(projectId: String): Flow<List<DailyEntryEntity>>

    @Query("SELECT * FROM daily_entries WHERE id = :id LIMIT 1")
    fun getDailyEntryById(id: String): Flow<DailyEntryEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyEntry(entry: DailyEntryEntity)

    @Update
    suspend fun updateDailyEntry(entry: DailyEntryEntity)

    // --- Attendances ---
    @Query("SELECT * FROM attendances ORDER BY attendanceDate DESC")
    fun getAllAttendances(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendances WHERE dailyEntryId = :dailyEntryId")
    fun getAttendancesForDailyEntry(dailyEntryId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendances WHERE dailyEntryId = :dailyEntryId")
    suspend fun getAttendancesForDailyEntrySync(dailyEntryId: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendances WHERE workerId = :workerId ORDER BY attendanceDate DESC")
    fun getAttendancesForWorker(workerId: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendances WHERE projectId = :projectId ORDER BY attendanceDate DESC")
    fun getAttendancesForProject(projectId: String): Flow<List<AttendanceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendances(attendances: List<AttendanceEntity>)

    @Update
    suspend fun updateAttendance(attendance: AttendanceEntity)

    // --- Payments & Allocations ---
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
    fun getAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE workerId = :workerId ORDER BY paymentDate DESC")
    fun getPaymentsForWorker(workerId: String): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity)

    @Query("SELECT * FROM payment_allocations ORDER BY allocationDate DESC")
    fun getAllPaymentAllocations(): Flow<List<PaymentAllocationEntity>>

    @Query("SELECT * FROM payment_allocations WHERE workerId = :workerId ORDER BY allocationDate DESC")
    fun getAllocationsForWorker(workerId: String): Flow<List<PaymentAllocationEntity>>

    @Query("SELECT * FROM payment_allocations WHERE paymentId = :paymentId")
    fun getAllocationsForPayment(paymentId: String): Flow<List<PaymentAllocationEntity>>

    @Query("SELECT * FROM payment_allocations WHERE projectId = :projectId")
    fun getAllocationsForProject(projectId: String): Flow<List<PaymentAllocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPaymentAllocations(allocations: List<PaymentAllocationEntity>)

    @Query("DELETE FROM payment_allocations WHERE paymentId = :paymentId")
    suspend fun deleteAllocationsForPayment(paymentId: String)

    // --- Materials ---
    @Query("SELECT * FROM materials ORDER BY deliveryDate DESC")
    fun getAllMaterials(): Flow<List<MaterialEntity>>

    @Query("SELECT * FROM materials WHERE projectId = :projectId ORDER BY deliveryDate DESC")
    fun getMaterialsForProject(projectId: String): Flow<List<MaterialEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterial(material: MaterialEntity)

    // --- Site Expenses ---
    @Query("SELECT * FROM site_expenses ORDER BY date DESC")
    fun getAllSiteExpenses(): Flow<List<SiteExpenseEntity>>

    @Query("SELECT * FROM site_expenses WHERE projectId = :projectId ORDER BY date DESC")
    fun getSiteExpensesForProject(projectId: String): Flow<List<SiteExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSiteExpense(expense: SiteExpenseEntity)

    @Update
    suspend fun updateSiteExpense(expense: SiteExpenseEntity)

    // --- Client Payments ---
    @Query("SELECT * FROM client_payments ORDER BY paymentDate DESC")
    fun getAllClientPayments(): Flow<List<ClientPaymentEntity>>

    @Query("SELECT * FROM client_payments WHERE projectId = :projectId ORDER BY paymentDate DESC")
    fun getClientPaymentsForProject(projectId: String): Flow<List<ClientPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClientPayment(payment: ClientPaymentEntity)

    // --- Audit Logs ---
    @Query("SELECT * FROM audit_logs ORDER BY timestamp DESC")
    fun getAllAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(log: AuditLogEntity)

    // --- Bill Ledgers ---
    @Query("SELECT * FROM bill_ledgers ORDER BY sentAt DESC")
    fun getAllBillLedgers(): Flow<List<BillLedgerEntity>>

    @Query("SELECT * FROM bill_ledgers WHERE projectId = :projectId ORDER BY sentAt DESC")
    fun getBillLedgersForProject(projectId: String): Flow<List<BillLedgerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillLedger(ledger: BillLedgerEntity)

    // --- Summary Dashboard Aggregate Queries ---
    @Query("SELECT COUNT(*) FROM projects WHERE status = 'ACTIVE'")
    fun getActiveProjectsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM projects")
    fun getTotalProjectsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM workers WHERE isSupervisor = 0")
    fun getTotalWorkersCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM workers WHERE isSupervisor = 0 AND isActive = 1")
    fun getActiveWorkersCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM workers WHERE isSupervisor = 1 AND isActive = 1")
    fun getActiveSupervisorsCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(totalAmount), 0.0) FROM materials")
    fun getTotalMaterialsExpenditure(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM payments")
    fun getTotalWagePaymentsExpenditure(): Flow<Double>

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM site_expenses WHERE status != 'REJECTED'")
    fun getTotalSiteExpensesExpenditure(): Flow<Double>

    // --- Authentication Accounts ---
    @Query("SELECT * FROM auth_accounts ORDER BY createdAt DESC")
    fun getAllAuthAccounts(): Flow<List<AuthAccountEntity>>

    @Query("SELECT * FROM auth_accounts WHERE mobile = :mobile LIMIT 1")
    suspend fun getAuthAccountByMobile(mobile: String): AuthAccountEntity?

    @Query("SELECT * FROM auth_accounts WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getAuthAccountByEmail(email: String): AuthAccountEntity?

    @Query("SELECT * FROM auth_accounts WHERE id = :id LIMIT 1")
    suspend fun getAuthAccountById(id: String): AuthAccountEntity?

    @Query("SELECT * FROM auth_accounts WHERE linkedEntityId = :linkedEntityId LIMIT 1")
    suspend fun getAuthAccountByLinkedEntityId(linkedEntityId: String): AuthAccountEntity?

    @Query("SELECT * FROM auth_accounts WHERE role = :role AND isActive = 1 ORDER BY createdAt ASC LIMIT 1")
    suspend fun getPrimaryAuthAccountByRole(role: AppRole): AuthAccountEntity?

    @Query("SELECT COUNT(*) FROM auth_accounts")
    suspend fun getAuthAccountCount(): Int

    @Query("SELECT COUNT(*) FROM projects")
    suspend fun getProjectCountSync(): Int

    @Query("SELECT COUNT(*) FROM designations")
    suspend fun getDesignationCountSync(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthAccount(account: AuthAccountEntity)

    @Update
    suspend fun updateAuthAccount(account: AuthAccountEntity)

    // --- Offline-First Sync Helpers ---
    @Query("SELECT * FROM organizations LIMIT 1")
    suspend fun getOrganizationSync(): OrganizationEntity?

    @Query("SELECT * FROM projects")
    suspend fun getAllProjectsSync(): List<ProjectEntity>

    @Query("SELECT * FROM clients")
    suspend fun getAllClientsSync(): List<ClientEntity>

    @Query("SELECT * FROM designations")
    suspend fun getAllDesignationsSync(): List<DesignationEntity>

    @Query("SELECT * FROM workers")
    suspend fun getAllWorkersSync(): List<WorkerEntity>

    @Query("SELECT * FROM daily_entries")
    suspend fun getAllDailyEntriesSync(): List<DailyEntryEntity>

    @Query("SELECT * FROM attendances")
    suspend fun getAllAttendancesSync(): List<AttendanceEntity>

    @Query("SELECT * FROM payments")
    suspend fun getAllPaymentsSync(): List<PaymentEntity>

    @Query("SELECT * FROM payment_allocations")
    suspend fun getAllPaymentAllocationsSync(): List<PaymentAllocationEntity>

    @Query("SELECT * FROM materials")
    suspend fun getAllMaterialsSync(): List<MaterialEntity>

    @Query("SELECT * FROM site_expenses")
    suspend fun getAllSiteExpensesSync(): List<SiteExpenseEntity>

    @Query("SELECT * FROM client_payments")
    suspend fun getAllClientPaymentsSync(): List<ClientPaymentEntity>

    @Query("SELECT * FROM audit_logs")
    suspend fun getAllAuditLogsSync(): List<AuditLogEntity>

    @Query("SELECT * FROM bill_ledgers")
    suspend fun getAllBillLedgersSync(): List<BillLedgerEntity>

    @Query("SELECT * FROM auth_accounts")
    suspend fun getAllAuthAccountsSync(): List<AuthAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjects(projects: List<ProjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClients(clients: List<ClientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesignations(designations: List<DesignationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkers(workers: List<WorkerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDailyEntries(entries: List<DailyEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterials(materials: List<MaterialEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSiteExpenses(expenses: List<SiteExpenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClientPayments(payments: List<ClientPaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLogs(logs: List<AuditLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillLedgers(ledgers: List<BillLedgerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuthAccounts(accounts: List<AuthAccountEntity>)

    @Query("DELETE FROM auth_accounts WHERE id = :id")
    suspend fun deleteAuthAccountById(id: String)
}
