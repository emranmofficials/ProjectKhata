package com.example.data.repository

import com.example.data.dao.ProjectKhataDao
import com.example.data.model.*
import com.example.data.remote.supabase.CloudSyncTrigger
import com.example.data.remote.supabase.SupabaseAuthGateway
import com.example.data.remote.supabase.SupabaseAuthOutcome
import com.example.data.remote.supabase.SupabaseMemberLoginOutcome
import com.example.data.remote.supabase.toEntity
import com.example.util.PasswordHasher
import com.example.util.UniqueCodeGenerator
import com.example.util.effectiveContractorCode
import com.example.util.effectiveUniqueCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class AuthResult {
    data class Success(val account: AuthAccountEntity) : AuthResult()
    data class Error(val messageBn: String, val messageEn: String) : AuthResult()
}

class ProjectKhataRepository(
    private val dao: ProjectKhataDao,
    private val supabaseAuth: SupabaseAuthGateway? = null,
    private val cloudSync: CloudSyncTrigger? = null
) {

    val organization: Flow<OrganizationEntity?> = dao.getOrganization()
    val allProjects: Flow<List<ProjectEntity>> = dao.getAllProjects()
    val allClients: Flow<List<ClientEntity>> = dao.getAllClients()
    val allDesignations: Flow<List<DesignationEntity>> = dao.getAllDesignations()
    val allWorkers: Flow<List<WorkerEntity>> = dao.getAllWorkers()
    val activeSupervisors: Flow<List<WorkerEntity>> = dao.getActiveSupervisors()
    val allDailyEntries: Flow<List<DailyEntryEntity>> = dao.getAllDailyEntries()
    val allAttendances: Flow<List<AttendanceEntity>> = dao.getAllAttendances()
    val allPayments: Flow<List<PaymentEntity>> = dao.getAllPayments()
    val allPaymentAllocations: Flow<List<PaymentAllocationEntity>> = dao.getAllPaymentAllocations()
    val allMaterials: Flow<List<MaterialEntity>> = dao.getAllMaterials()
    val allSiteExpenses: Flow<List<SiteExpenseEntity>> = dao.getAllSiteExpenses()
    val allClientPayments: Flow<List<ClientPaymentEntity>> = dao.getAllClientPayments()
    val allAuditLogs: Flow<List<AuditLogEntity>> = dao.getAllAuditLogs()
    val allBillLedgers: Flow<List<BillLedgerEntity>> = dao.getAllBillLedgers()

    /**
     * Reactive Summary Dashboard stream powered directly by Room SQLite aggregate queries
     * (`COUNT` and `SUM`) across projects, workers, materials, wage payments, and site expenses.
     */
    val dashboardSummary: Flow<DashboardSummary> = combine(
        combine(
            dao.getActiveProjectsCount(),
            dao.getTotalProjectsCount(),
            dao.getTotalWorkersCount(),
            dao.getActiveWorkersCount(),
            dao.getActiveSupervisorsCount()
        ) { activeProj, totalProj, totalWorkers, activeWorkers, activeSups ->
            DashboardCounts(activeProj, totalProj, totalWorkers, activeWorkers, activeSups)
        },
        combine(
            dao.getTotalMaterialsExpenditure(),
            dao.getTotalWagePaymentsExpenditure(),
            dao.getTotalSiteExpensesExpenditure()
        ) { materialsExp, wageExp, siteExp ->
            Triple(materialsExp, wageExp, siteExp)
        }
    ) { counts, (materialsExp, wageExp, siteExp) ->
        DashboardSummary(
            activeProjectsCount = counts.activeProjects,
            totalProjectsCount = counts.totalProjects,
            totalWorkersCount = counts.totalWorkers,
            activeWorkersCount = counts.activeWorkers,
            activeSupervisorsCount = counts.activeSupervisors,
            materialsExpenditure = materialsExp,
            wagePaymentsExpenditure = wageExp,
            siteExpensesExpenditure = siteExp
        )
    }

    private data class DashboardCounts(
        val activeProjects: Int,
        val totalProjects: Int,
        val totalWorkers: Int,
        val activeWorkers: Int,
        val activeSupervisors: Int
    )

    /**
     * Reactive `memberDetails(id)` stream returning a `MemberDetails` model (`role = "worker"`).
     * Combines worker profile, designation rates, attendance history (newest first, with project name & GPS status),
     * and payment history (with project-wise FIFO allocations).
     */
    fun memberDetails(id: String): Flow<MemberDetails?> {
        val workerAndDesigFlow = combine(
            dao.getWorkerById(id),
            dao.getAllDesignations(),
            dao.getAllProjects()
        ) { worker, designations, projects ->
            Triple(worker, designations, projects)
        }
        val recordsFlow = combine(
            dao.getAttendancesForWorker(id),
            dao.getPaymentsForWorker(id),
            dao.getAllocationsForWorker(id)
        ) { attendances, payments, allocations ->
            Triple(attendances, payments, allocations)
        }
        return combine(workerAndDesigFlow, recordsFlow) { (worker, designations, projects), (attendances, payments, allocations) ->
            if (worker == null) null
            else buildMemberDetails(
                worker = worker,
                designations = designations,
                projects = projects,
                attendances = attendances,
                payments = payments,
                allocations = allocations
            )
        }
    }

    suspend fun updateOrganization(org: OrganizationEntity) {
        val normalizedOrg = org.copy(
            uniqueCode = org.effectiveUniqueCode(),
            contractorUniqueCode = org.effectiveContractorCode()
        )
        dao.insertOrUpdateOrganization(normalizedOrg)
        dao.getPrimaryAuthAccountByRole(AppRole.CONTRACTOR)?.let { account ->
            if (account.fullName != normalizedOrg.contractorName ||
                account.organizationName != normalizedOrg.name ||
                account.uniqueCode != normalizedOrg.contractorUniqueCode
            ) {
                dao.updateAuthAccount(
                    account.copy(
                        fullName = normalizedOrg.contractorName.ifBlank { account.fullName },
                        organizationName = normalizedOrg.name.ifBlank { account.organizationName },
                        uniqueCode = normalizedOrg.contractorUniqueCode
                    )
                )
            }
        }
        logAudit(
            actorName = normalizedOrg.contractorName,
            action = "প্রতিষ্ঠান তথ্য আপডেট",
            target = "${normalizedOrg.name} (${normalizedOrg.uniqueCode})",
            oldVal = "পূর্বের তথ্য",
            newVal = "${normalizedOrg.name}, মোবাইল: ${normalizedOrg.contractorMobile}"
        )
    }

    suspend fun updateClientProfile(
        clientId: String,
        name: String,
        email: String,
        address: String,
        profilePhotoUrl: String? = null,
        updatePhoto: Boolean = false
    ): Boolean {
        val current = dao.getClientById(clientId) ?: return false
        val cleanName = name.trim().ifBlank { current.name }
        val cleanEmail = PasswordHasher.normalizeEmail(email)
        val cleanAddress = address.trim()
        val resolvedPhoto = if (updatePhoto) {
            profilePhotoUrl?.trim()?.takeIf { it.isNotBlank() }
        } else {
            current.profilePhotoUrl
        }
        val updated = current.copy(
            name = cleanName,
            email = cleanEmail,
            address = cleanAddress,
            profilePhotoUrl = resolvedPhoto,
            uniqueCode = current.effectiveUniqueCode()
        )
        dao.updateClient(updated)
        dao.getAuthAccountByLinkedEntityId(clientId)?.let { account ->
            dao.updateAuthAccount(
                account.copy(
                    fullName = cleanName,
                    email = cleanEmail,
                    uniqueCode = updated.effectiveUniqueCode()
                )
            )
        }
        logAudit(
            actorName = cleanName,
            actorRole = "ক্লায়েন্ট (Client)",
            action = "ক্লায়েন্ট প্রোফাইল আপডেট",
            target = "${updated.name} (${updated.uniqueCode})",
            oldVal = current.name,
            newVal = "ইমেইল: $cleanEmail, ঠিকানা: $cleanAddress"
        )
        return true
    }

    suspend fun createProject(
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
        clientAddress: String = ""
    ): ProjectEntity {
        // CT-06: Check if client with this mobile exists, if not create + auto-provision Client login account
        val normalizedClientMobile = PasswordHasher.normalizeBangladeshiMobile(clientMobile)
        val cleanClientEmail = PasswordHasher.normalizeEmail(clientEmail)
        val cleanClientAddress = clientAddress.trim()
        var client = dao.getClientByMobile(normalizedClientMobile) ?: dao.getClientByMobile(clientMobile)
        if (client == null) {
            client = ClientEntity(
                id = "client_" + UUID.randomUUID().toString().take(8),
                name = clientName.trim(),
                mobile = normalizedClientMobile.ifBlank { clientMobile.trim() },
                email = cleanClientEmail,
                address = cleanClientAddress,
                uniqueCode = UniqueCodeGenerator.generateCode("CLT")
            )
            dao.insertClient(client)
        } else if (
            client.uniqueCode.isBlank() ||
            (client.email.isBlank() && cleanClientEmail.isNotBlank()) ||
            (client.address.isBlank() && cleanClientAddress.isNotBlank())
        ) {
            client = client.copy(
                email = client.email.ifBlank { cleanClientEmail },
                address = client.address.ifBlank { cleanClientAddress },
                uniqueCode = client.effectiveUniqueCode()
            )
            dao.insertClient(client)
        }

        if (normalizedClientMobile.length >= 6 && dao.getAuthAccountByMobile(normalizedClientMobile) == null) {
            val hashed = withContext(Dispatchers.Default) {
                PasswordHasher.hashPassword(normalizedClientMobile.takeLast(6))
            }
            dao.insertAuthAccount(
                AuthAccountEntity(
                    id = "auth_client_" + UUID.randomUUID().toString().take(8),
                    mobile = normalizedClientMobile,
                    fullName = client.name,
                    email = client.email,
                    role = AppRole.CLIENT,
                    linkedEntityId = client.id,
                    passwordSalt = hashed.saltHex,
                    passwordHash = hashed.hashHex,
                    mustChangePassword = true,
                    isActive = true,
                    uniqueCode = client.effectiveUniqueCode()
                )
            )
        }

        val resolvedLaborBillingMode = if (type == ProjectType.SQFT || type == ProjectType.CONTRACT) {
            laborBillingMode
        } else {
            LaborBillingMode.NOT_APPLICABLE
        }
        val resolvedLaborPerHeadRate = if (
            resolvedLaborBillingMode == LaborBillingMode.PER_HEAD || type == ProjectType.ROJ
        ) {
            laborPerHeadRate.coerceAtLeast(0.0)
        } else 0.0
        val resolvedLaborSettlementStages = if (resolvedLaborBillingMode == LaborBillingMode.SETTLEMENT) {
            laborSettlementStages.coerceAtLeast(0)
        } else 0
        val resolvedAdvancePayment = if (type == ProjectType.SQFT || type == ProjectType.CONTRACT) {
            advancePaymentAmount.coerceAtLeast(0.0)
        } else 0.0

        val project = ProjectEntity(
            id = "proj_" + UUID.randomUUID().toString().take(8),
            name = name.trim(),
            type = type,
            status = initialStatus,
            siteAddress = siteAddress.trim(),
            latitude = latitude,
            longitude = longitude,
            geofenceRadiusMeters = geofenceRadius,
            clientId = client.id,
            totalEstimatedAreaOrValue = totalAreaOrValue,
            unitRateOrMilestoneCount = rateOrMilestones,
            startDate = startDate.trim(),
            projectCategory = projectCategory.trim().ifBlank { "আবাসিক ভবন" },
            materialScope = materialScope,
            laborBillingMode = resolvedLaborBillingMode,
            laborPerHeadRate = resolvedLaborPerHeadRate,
            laborSettlementStages = resolvedLaborSettlementStages,
            buildingSpec = buildingSpec.trim(),
            projectNotes = projectNotes.trim(),
            expectedEndDate = expectedEndDate.trim(),
            estimatedBudget = estimatedBudget,
            advancePaymentAmount = resolvedAdvancePayment,
            milestoneTerms = milestoneTerms.trim(),
            dailyWorkerCountEstimate = dailyWorkerCountEstimate,
            overtimeHourlyRate = overtimeHourlyRate,
            uniqueCode = UniqueCodeGenerator.generateCode("PRJ")
        )
        dao.insertProject(project)

        // Assign selected supervisors immediately on project creation
        assignedSupervisorIds.distinct().forEach { supId ->
            val supervisor = dao.getWorkerByIdSync(supId)
            if (supervisor != null && supervisor.isSupervisor) {
                val existingIds = supervisor.assignedProjectIds
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toMutableList()
                if (!existingIds.contains(project.id)) {
                    existingIds.add(project.id)
                    dao.updateWorker(supervisor.copy(assignedProjectIds = existingIds.joinToString(",")))
                }
            }
        }

        val laborSummary = when {
            type == ProjectType.ROJ && resolvedLaborPerHeadRate > 0.0 ->
                ", মাথা পিছু লেবার বিল: ৳${resolvedLaborPerHeadRate.toLong()}/জন"
            resolvedLaborBillingMode == LaborBillingMode.PER_HEAD ->
                ", লেবার বিল: মাথা পিছু (৳${resolvedLaborPerHeadRate.toLong()}/জন)"
            resolvedLaborBillingMode == LaborBillingMode.SETTLEMENT ->
                ", লেবার বিল: সেটেলমেন্ট ($resolvedLaborSettlementStages ধাপ)"
            else -> ""
        }
        val advanceSummary = if (resolvedAdvancePayment > 0.0) {
            ", অ্যাডভান্স: ৳${resolvedAdvancePayment.toLong()}"
        } else ""

        logAudit(
            actorName = "ঠিকাদার",
            action = "নতুন প্রজেক্ট তৈরি",
            target = project.name,
            oldVal = "",
            newVal = "ধরন: ${type.banglaLabel} (${project.projectCategory}), ${materialScope.banglaLabel}$laborSummary$advanceSummary, সাইট: ${project.siteAddress}, ক্লায়েন্ট: ${client.name} (${client.mobile})"
        )
        return project
    }

    suspend fun updateProject(project: ProjectEntity) {
        dao.updateProject(project)
        logAudit(
            actorName = "ঠিকাদার",
            action = "প্রজেক্ট সম্পাদনা",
            target = project.name,
            oldVal = "পূর্বে সংরক্ষিত",
            newVal = "স্ট্যাটাস: ${project.status.banglaLabel}, জিওফেন্স: ${project.geofenceRadiusMeters}মি, ${project.materialScope.banglaLabel}"
        )
    }

    suspend fun addDesignation(designation: DesignationEntity) {
        dao.insertDesignation(designation)
        logAudit(
            actorName = "ঠিকাদার",
            action = "নতুন পদ যুক্ত",
            target = designation.nameBengali,
            oldVal = "",
            newVal = "দৈনিক: ৳${designation.dailyWage.toLong()}, ওভারটাইম: ৳${designation.hourlyOvertimeRate.toLong()}/ঘণ্টা"
        )
    }

    suspend fun updateDesignation(designation: DesignationEntity) {
        dao.updateDesignation(designation)
        logAudit(
            actorName = "ঠিকাদার",
            action = "পদ ও মজুরি সম্পাদনা",
            target = designation.nameBengali,
            oldVal = "পূর্বের হার",
            newVal = "দৈনিক: ৳${designation.dailyWage.toLong()}, ওভারটাইম: ৳${designation.hourlyOvertimeRate.toLong()}/ঘণ্টা"
        )
    }

    /**
     * PRD CT-21: A designation currently assigned to any worker cannot be deleted.
     */
    suspend fun deleteDesignationIfUnused(designation: DesignationEntity): Boolean {
        val inUseCount = dao.getWorkerCountByDesignationSync(designation.id)
        if (inUseCount > 0) return false
        dao.deleteDesignation(designation)
        logAudit(
            actorName = "ঠিকাদার",
            action = "পদ মুছে ফেলা",
            target = designation.nameBengali,
            oldVal = "দৈনিক: ৳${designation.dailyWage.toLong()}",
            newVal = "মুছে ফেলা হয়েছে"
        )
        return true
    }

    suspend fun createWorker(
        name: String,
        mobile: String,
        designationId: String,
        isSupervisor: Boolean,
        assignedProjectIds: List<String>,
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
        specialNotes: String = ""
    ): WorkerEntity {
        val worker = WorkerEntity(
            id = if (isSupervisor) "sup_" + UUID.randomUUID().toString().take(8) else "w_" + UUID.randomUUID().toString().take(8),
            name = name.trim(),
            mobile = mobile.trim(),
            designationId = designationId,
            isSupervisor = isSupervisor,
            isActive = true,
            profilePhotoUrl = profilePhotoUrl?.trim()?.takeIf { it.isNotBlank() },
            customDailyWage = customDailyWage?.takeIf { it > 0.0 },
            customHourlyOvertimeRate = customHourlyOvertimeRate?.takeIf { it >= 0.0 },
            fatherName = fatherName.trim(),
            nidNumber = nidNumber.trim(),
            bloodGroup = bloodGroup.trim(),
            emergencyContactName = emergencyContactName.trim(),
            emergencyContactPhone = emergencyContactPhone.trim(),
            presentAddress = presentAddress.trim(),
            permanentAddress = permanentAddress.trim(),
            skillLevel = skillLevel.trim().ifBlank { "দক্ষ (Skilled)" },
            experienceYears = experienceYears.coerceAtLeast(0),
            joiningDate = joiningDate.trim().ifBlank { com.example.util.BanglaFormatter.todayIsoDate() },
            paymentMethodPreference = paymentMethodPreference.trim().ifBlank { "ক্যাশ (Cash)" },
            paymentAccountNumber = paymentAccountNumber.trim(),
            specialNotes = specialNotes.trim(),
            assignedProjectIds = assignedProjectIds.joinToString(","),
            uniqueCode = UniqueCodeGenerator.generateCode(if (isSupervisor) "SUP" else "WRK")
        )
        dao.insertWorker(worker)
        // Provision matching local auth account using initial last-6-digit rule (hashed)
        val normalizedMobile = PasswordHasher.normalizeBangladeshiMobile(worker.mobile)
        if (normalizedMobile.length >= 6 && dao.getAuthAccountByMobile(normalizedMobile) == null) {
            val hashed = withContext(Dispatchers.Default) {
                PasswordHasher.hashPassword(normalizedMobile.takeLast(6))
            }
            dao.insertAuthAccount(
                AuthAccountEntity(
                    id = "auth_" + UUID.randomUUID().toString().take(8),
                    mobile = normalizedMobile,
                    fullName = worker.name,
                    role = if (isSupervisor) AppRole.SUPERVISOR else AppRole.WORKER,
                    linkedEntityId = worker.id,
                    passwordSalt = hashed.saltHex,
                    passwordHash = hashed.hashHex,
                    mustChangePassword = true,
                    isActive = true,
                    uniqueCode = worker.effectiveUniqueCode()
                )
            )
        }
        val wageInfo = worker.customDailyWage?.let { ", দৈনিক মজুরি: ৳${it.toLong()}" }.orEmpty()
        logAudit(
            actorName = "ঠিকাদার",
            action = if (isSupervisor) "নতুন সুপারভাইজার নিবন্ধন" else "নতুন শ্রমিক নিবন্ধন",
            target = "${worker.name} ($mobile)",
            oldVal = "",
            newVal = "পদ আইডি: $designationId$wageInfo, দক্ষতা: ${worker.skillLevel}"
        )
        return worker
    }

    suspend fun updateWorkerStatus(workerId: String, isActive: Boolean) {
        val current = dao.getWorkerByIdSync(workerId) ?: return
        val updated = current.copy(isActive = isActive)
        dao.updateWorker(updated)
        dao.getAuthAccountByLinkedEntityId(workerId)?.let { account ->
            dao.updateAuthAccount(account.copy(isActive = isActive))
        }
        logAudit(
            actorName = "ঠিকাদার",
            action = if (isActive) "শ্রমিক সক্রিয়করণ" else "শ্রমিক নিষ্ক্রিয়করণ",
            target = "${current.name} (${current.mobile})",
            oldVal = if (current.isActive) "সক্রিয়" else "নিষ্ক্রিয়",
            newVal = if (isActive) "সক্রিয়" else "নিষ্ক্রিয়"
        )
    }

    /**
     * Edit worker details:
     * - Name, Designation, and professional profile fields can be updated anytime.
     * - Mobile can ONLY be updated before the worker's first login (`!worker.hasLoggedIn`).
     */
    suspend fun updateWorkerDetails(
        workerId: String,
        newName: String,
        newDesignationId: String,
        newMobile: String? = null,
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
        specialNotes: String? = null
    ): Boolean {
        val current = dao.getWorkerByIdSync(workerId) ?: return false
        val resolvedMobile = if (!current.hasLoggedIn && !newMobile.isNullOrBlank()) {
            newMobile.trim()
        } else {
            current.mobile
        }
        val resolvedPhoto = if (updatePhoto) {
            profilePhotoUrl?.trim()?.takeIf { it.isNotBlank() }
        } else {
            current.profilePhotoUrl
        }
        val resolvedDailyWage = if (updateCustomWages) {
            customDailyWage?.takeIf { it > 0.0 }
        } else {
            current.customDailyWage
        }
        val resolvedOtRate = if (updateCustomWages) {
            customHourlyOvertimeRate?.takeIf { it >= 0.0 }
        } else {
            current.customHourlyOvertimeRate
        }
        val updated = current.copy(
            name = newName.trim(),
            designationId = newDesignationId,
            mobile = resolvedMobile,
            profilePhotoUrl = resolvedPhoto,
            customDailyWage = resolvedDailyWage,
            customHourlyOvertimeRate = resolvedOtRate,
            fatherName = fatherName?.trim() ?: current.fatherName,
            nidNumber = nidNumber?.trim() ?: current.nidNumber,
            bloodGroup = bloodGroup?.trim() ?: current.bloodGroup,
            emergencyContactName = emergencyContactName?.trim() ?: current.emergencyContactName,
            emergencyContactPhone = emergencyContactPhone?.trim() ?: current.emergencyContactPhone,
            presentAddress = presentAddress?.trim() ?: current.presentAddress,
            permanentAddress = permanentAddress?.trim() ?: current.permanentAddress,
            skillLevel = skillLevel?.trim()?.ifBlank { current.skillLevel } ?: current.skillLevel,
            experienceYears = experienceYears ?: current.experienceYears,
            paymentMethodPreference = paymentMethodPreference?.trim()?.ifBlank { current.paymentMethodPreference } ?: current.paymentMethodPreference,
            paymentAccountNumber = paymentAccountNumber?.trim() ?: current.paymentAccountNumber,
            specialNotes = specialNotes?.trim() ?: current.specialNotes
        )
        dao.updateWorker(updated)

        // Keep linked AuthAccountEntity synchronized (and re-hash last 6 digits if mobile changed pre-login)
        val oldNormalizedMobile = PasswordHasher.normalizeBangladeshiMobile(current.mobile)
        val newNormalizedMobile = PasswordHasher.normalizeBangladeshiMobile(resolvedMobile)
        val linkedAuth = dao.getAuthAccountByLinkedEntityId(workerId)
            ?: if (oldNormalizedMobile.length >= 6) dao.getAuthAccountByMobile(oldNormalizedMobile) else null
        if (linkedAuth != null) {
            val mobileChanged = !current.hasLoggedIn && newNormalizedMobile.length >= 6 && newNormalizedMobile != linkedAuth.mobile
            if (mobileChanged) {
                val hashed = withContext(Dispatchers.Default) {
                    PasswordHasher.hashPassword(newNormalizedMobile.takeLast(6))
                }
                dao.updateAuthAccount(
                    linkedAuth.copy(
                        mobile = newNormalizedMobile,
                        fullName = updated.name,
                        passwordSalt = hashed.saltHex,
                        passwordHash = hashed.hashHex,
                        mustChangePassword = true
                    )
                )
            } else if (linkedAuth.fullName != updated.name) {
                dao.updateAuthAccount(linkedAuth.copy(fullName = updated.name))
            }
        }

        logAudit(
            actorName = "ঠিকাদার",
            action = if (current.isSupervisor) "সুপারভাইজারের তথ্য সম্পাদনা" else "শ্রমিকের তথ্য সম্পাদনা",
            target = updated.name,
            oldVal = "${current.name}, পদ: ${current.designationId}",
            newVal = "${updated.name}, পদ: ${updated.designationId}, দক্ষতা: ${updated.skillLevel}"
        )
        return true
    }

    /**
     * Promotes an existing non-supervisor worker to Supervisor:
     * - Sets `isSupervisor = true`
     * - Preserves the 6-character unique code suffix while switching prefix WRK- -> SUP-
     * - Updates linked AuthAccountEntity role to AppRole.SUPERVISOR and uniqueCode
     * - Optionally updates designation and merges assigned project IDs
     * - Logs an immutable audit entry
     */
    suspend fun promoteWorkerToSupervisor(
        workerId: String,
        newDesignationId: String? = null,
        assignedProjectIds: List<String> = emptyList()
    ): WorkerEntity? {
        val current = dao.getWorkerByIdSync(workerId) ?: return null
        if (current.isSupervisor) return current

        val oldCode = current.effectiveUniqueCode()
        val newCode = UniqueCodeGenerator.swapPrefixPreservingSuffix(
            existingCode = oldCode,
            newPrefix = "SUP",
            seedId = current.id
        )
        val resolvedDesignationId = newDesignationId?.trim()?.takeIf { it.isNotBlank() }
            ?: current.designationId
        val existingProjectIds = current.assignedProjectIds
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        val mergedProjectIds = (existingProjectIds + assignedProjectIds.map { it.trim() }.filter { it.isNotBlank() })
            .distinct()
            .joinToString(",")

        val updated = current.copy(
            isSupervisor = true,
            designationId = resolvedDesignationId,
            assignedProjectIds = mergedProjectIds,
            uniqueCode = newCode
        )
        dao.updateWorker(updated)

        val normalizedMobile = PasswordHasher.normalizeBangladeshiMobile(current.mobile)
        val existingAuth = dao.getAuthAccountByLinkedEntityId(workerId)
            ?: if (normalizedMobile.length >= 6) dao.getAuthAccountByMobile(normalizedMobile) else null
        if (existingAuth != null) {
            dao.updateAuthAccount(
                existingAuth.copy(
                    role = AppRole.SUPERVISOR,
                    uniqueCode = newCode,
                    fullName = updated.name,
                    linkedEntityId = updated.id
                )
            )
        } else if (normalizedMobile.length >= 6) {
            val hashed = withContext(Dispatchers.Default) {
                PasswordHasher.hashPassword(normalizedMobile.takeLast(6))
            }
            dao.insertAuthAccount(
                AuthAccountEntity(
                    id = "auth_" + UUID.randomUUID().toString().take(8),
                    mobile = normalizedMobile,
                    fullName = updated.name,
                    role = AppRole.SUPERVISOR,
                    linkedEntityId = updated.id,
                    passwordSalt = hashed.saltHex,
                    passwordHash = hashed.hashHex,
                    mustChangePassword = true,
                    isActive = updated.isActive,
                    uniqueCode = newCode
                )
            )
        }

        logAudit(
            actorName = "ঠিকাদার",
            action = "শ্রমিককে সুপারভাইজারে পদোন্নতি",
            target = "${updated.name} (${updated.mobile})",
            oldVal = "শ্রমিক ($oldCode), পদ আইডি: ${current.designationId}",
            newVal = "সুপারভাইজার ($newCode), পদ আইডি: $resolvedDesignationId"
        )
        return updated
    }

    /**
     * Resets the worker's password to the last 6 digits of their mobile number
     * and forces a password change on next login.
     * Strict rule: Never logs or exposes the password itself.
     */
    suspend fun resetWorkerPassword(workerId: String) {
        val current = dao.getWorkerByIdSync(workerId) ?: return
        val updated = current.copy(
            defaultPasswordRule = "মোবাইলের শেষ ৬ সংখ্যা (পরবর্তী লগইনে পরিবর্তন বাধ্যতামূলক)"
        )
        dao.updateWorker(updated)
        // Re-hash last 6 digits of mobile into auth_accounts and require password change on next login
        val normalizedMobile = PasswordHasher.normalizeBangladeshiMobile(current.mobile)
        if (normalizedMobile.length >= 6) {
            val hashed = withContext(Dispatchers.Default) {
                PasswordHasher.hashPassword(normalizedMobile.takeLast(6))
            }
            val existingAuth = dao.getAuthAccountByLinkedEntityId(workerId)
                ?: dao.getAuthAccountByMobile(normalizedMobile)
            if (existingAuth != null) {
                dao.updateAuthAccount(
                    existingAuth.copy(
                        passwordSalt = hashed.saltHex,
                        passwordHash = hashed.hashHex,
                        mustChangePassword = true
                    )
                )
            }
        }
        logAudit(
            actorName = "ঠিকাদার",
            action = "পাসওয়ার্ড রিসেট",
            target = current.name,
            oldVal = "পূর্বের ক্রেডেনশিয়াল",
            newVal = "পাসওয়ার্ড রিসেট সম্পন্ন (পরবর্তী লগইনে পরিবর্তন বাধ্যতামূলক)"
        )
    }

    suspend fun approveAttendance(attendance: AttendanceEntity, approve: Boolean, reason: String = "") {
        val updated = attendance.copy(
            approvalStatus = if (approve) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED,
            approvalNote = reason
        )
        dao.updateAttendance(updated)
        logAudit(
            actorName = "ঠিকাদার",
            action = if (approve) "হাজিরা অনুমোদন" else "হাজিরা প্রত্যাখ্যান",
            target = "হাজিরা ID: ${attendance.id}",
            oldVal = attendance.approvalStatus.banglaLabel,
            newVal = "${updated.approvalStatus.banglaLabel} ($reason)"
        )
    }

    suspend fun approveDailyEntry(entry: DailyEntryEntity, approve: Boolean, reason: String = "") {
        val updated = entry.copy(
            status = if (approve) DailyEntryStatus.APPROVED else DailyEntryStatus.OPEN,
            approvedAt = if (approve) System.currentTimeMillis() else null,
            note = if (reason.isNotEmpty()) "${entry.note} | মন্তব্য: $reason" else entry.note
        )
        dao.updateDailyEntry(updated)
        val linkedAttendances = dao.getAttendancesForDailyEntrySync(entry.id)
        if (linkedAttendances.isNotEmpty()) {
            val targetStatus = if (approve) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED
            val updatedAttendances = linkedAttendances.map { att ->
                att.copy(
                    approvalStatus = targetStatus,
                    approvalNote = when {
                        reason.isNotBlank() -> reason
                        approve && att.isBackdated -> "ব্যাকডেটেড এন্ট্রি অনুমোদিত"
                        !approve -> "ব্যাকডেটেড এন্ট্রি বাতিল"
                        else -> att.approvalNote
                    }
                )
            }
            dao.insertAttendances(updatedAttendances)
        }
        logAudit(
            actorName = "ঠিকাদার",
            action = if (approve) "দৈনিক এন্ট্রি অনুমোদন" else "দৈনিক এন্ট্রি পুনরায় খোলা",
            target = "এন্ট্রি তারিখ: ${entry.entryDate}",
            oldVal = entry.status.banglaLabel,
            newVal = updated.status.banglaLabel
        )
    }

    suspend fun approveSiteExpense(expense: SiteExpenseEntity, approve: Boolean, reason: String = "") {
        val updated = expense.copy(
            status = if (approve) ApprovalStatus.APPROVED else ApprovalStatus.REJECTED,
            rejectionReason = if (!approve) reason else ""
        )
        dao.updateSiteExpense(updated)
        logAudit(
            actorName = "ঠিকাদার",
            action = if (approve) "সাইট খরচ অনুমোদন" else "সাইট খরচ প্রত্যাখ্যান",
            target = "${expense.expenseCategory} - ৳ ${expense.amount}",
            oldVal = expense.status.banglaLabel,
            newVal = "${updated.status.banglaLabel} (কারণ: $reason)"
        )
    }

    suspend fun recordCashPayment(
        workerId: String,
        amount: Double,
        date: String,
        note: String,
        projectAllocations: List<Pair<String, Double>> = emptyList()
    ): PaymentEntity {
        val payment = PaymentEntity(
            id = "pay_" + UUID.randomUUID().toString().take(8),
            workerId = workerId,
            amount = amount,
            paymentDate = date,
            note = note
        )
        dao.insertPayment(payment)

        if (projectAllocations.isNotEmpty()) {
            val allocEntities = projectAllocations.mapIndexed { idx, (projId, allocAmt) ->
                PaymentAllocationEntity(
                    id = "${payment.id}_alloc_$idx",
                    paymentId = payment.id,
                    projectId = projId,
                    workerId = workerId,
                    allocatedAmount = allocAmt,
                    allocationDate = date,
                    note = note
                )
            }
            dao.insertPaymentAllocations(allocEntities)
        }

        logAudit(
            actorName = "ঠিকাদার",
            action = "ক্যাশ মজুরি পেমেন্ট",
            target = "শ্রমিক ID: $workerId",
            oldVal = "",
            newVal = "পরিমাণ: ৳ $amount, তারিখ: $date"
        )
        return payment
    }

    suspend fun addMaterial(material: MaterialEntity) {
        dao.insertMaterial(material)
        logAudit(
            actorName = "ঠিকাদার",
            action = "সাইট মালামাল অন্তর্ভুক্তি",
            target = "${material.itemName} (${material.quantity} ${material.unit})",
            oldVal = "",
            newVal = "মোট: ৳ ${material.totalAmount}"
        )
    }

    suspend fun addClientPayment(clientPayment: ClientPaymentEntity) {
        dao.insertClientPayment(clientPayment)
        logAudit(
            actorName = "ঠিকাদার",
            action = "ক্লায়েন্ট পেমেন্ট জমা",
            target = "প্রজেক্ট ID: ${clientPayment.projectId}",
            oldVal = "",
            newVal = "পরিমাণ: ৳ ${clientPayment.amount}"
        )
    }

    suspend fun saveBillLedgerSnapshot(ledger: BillLedgerEntity) {
        dao.insertBillLedger(ledger)
        logAudit(
            actorName = "ঠিকাদার",
            action = "বিল খতিয়ান স্ন্যাপশট প্রেরণ",
            target = "সময়কাল: ${ledger.periodTitle}",
            oldVal = "",
            newVal = "মোট মজুরি: ৳ ${ledger.totalWages}, বাকি: ৳ ${ledger.balanceDue}"
        )
    }

    suspend fun submitDailyEntryWithAttendances(
        entry: DailyEntryEntity,
        attendances: List<AttendanceEntity>,
        actorName: String,
        actorRoleLabel: String = "সুপারভাইজার (Supervisor)"
    ) {
        dao.insertDailyEntry(entry)
        if (attendances.isNotEmpty()) {
            dao.insertAttendances(attendances)
        }
        logAudit(
            actorName = actorName,
            actorRole = actorRoleLabel,
            action = "দৈনিক হাজিরা জমা",
            target = "প্রজেক্ট ID: ${entry.projectId} (${entry.entryDate})",
            oldVal = "",
            newVal = "মোট শ্রমিক: ${attendances.size}, উপস্থিত: ${attendances.count { it.status == AttendanceStatus.PRESENT }}"
        )
    }

    suspend fun submitSiteExpense(expense: SiteExpenseEntity, actorName: String) {
        dao.insertSiteExpense(expense)
        logAudit(
            actorName = actorName,
            actorRole = "সুপারভাইজার (Supervisor)",
            action = "সাইট খরচ জমা",
            target = expense.expenseCategory,
            oldVal = "",
            newVal = "পরিমাণ: ৳ ${expense.amount}, তারিখ: ${expense.date}"
        )
    }

    suspend fun addMaterialByRole(material: MaterialEntity, actorName: String, actorRoleLabel: String) {
        dao.insertMaterial(material)
        logAudit(
            actorName = actorName,
            actorRole = actorRoleLabel,
            action = "মালামাল সরবরাহ যুক্ত",
            target = material.itemName,
            oldVal = "",
            newVal = "${material.quantity} ${material.unit}, মোট: ৳ ${material.totalAmount}"
        )
    }

    // --- Authentication & Registration ---

    suspend fun ensureDefaultDesignations() {
        com.example.data.database.AppDatabase.ensureDefaultDesignations(dao)
    }

    suspend fun hasRegisteredAccounts(): Boolean {
        return dao.getAuthAccountCount() > 0
    }

    suspend fun getAuthAccountById(accountId: String): AuthAccountEntity? {
        return dao.getAuthAccountById(accountId)
    }

    suspend fun getAuthAccountByEmail(email: String): AuthAccountEntity? {
        return dao.getAuthAccountByEmail(email)
    }

    suspend fun getPrimaryAuthAccountByRole(role: AppRole): AuthAccountEntity? {
        return dao.getPrimaryAuthAccountByRole(role)
    }

    suspend fun login(
        rawIdentifier: String,
        password: String,
        isContractorEmailLogin: Boolean
    ): AuthResult {
        ensureDefaultDesignations()
        if (password.length < 6) {
            return AuthResult.Error(
                messageBn = "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।",
                messageEn = "Password must be at least 6 characters."
            )
        }

        val account = if (isContractorEmailLogin) {
            val email = PasswordHasher.normalizeEmail(rawIdentifier)
            if (!PasswordHasher.isValidRequiredEmail(email)) {
                return AuthResult.Error(
                    messageBn = "ঠিকাদার লগইনের জন্য সঠিক ইমেইল ঠিকানা দিন।",
                    messageEn = "Please enter a valid email address for Contractor sign in."
                )
            }

            // Try online Supabase Auth first for Contractor accounts; fall back to Room if offline.
            if (supabaseAuth != null && supabaseAuth.isConfigured()) {
                when (val remoteOutcome = supabaseAuth.signInContractor(email, password)) {
                    is SupabaseAuthOutcome.Authenticated -> {
                        val hashed = withContext(Dispatchers.Default) {
                            PasswordHasher.hashPassword(password)
                        }
                        val existingLocal = dao.getAuthAccountByEmail(email)
                        val syncedAccount = if (existingLocal != null) {
                            val updated = existingLocal.copy(
                                passwordSalt = hashed.saltHex,
                                passwordHash = hashed.hashHex
                            )
                            dao.updateAuthAccount(updated)
                            updated
                        } else {
                            // Fresh device sign-in: provision local contractor shell before cloud pull
                            val org = dao.getOrganizationSync()
                            val created = AuthAccountEntity(
                                id = "auth_contractor_" + remoteOutcome.userId.take(8),
                                mobile = org?.contractorMobile.orEmpty(),
                                fullName = org?.contractorName?.ifBlank { email.substringBefore("@") }
                                    ?: email.substringBefore("@"),
                                organizationName = org?.name.orEmpty(),
                                email = email,
                                role = AppRole.CONTRACTOR,
                                linkedEntityId = org?.id ?: "org_1",
                                passwordSalt = hashed.saltHex,
                                passwordHash = hashed.hashHex,
                                mustChangePassword = false,
                                isActive = true
                            )
                            dao.insertAuthAccount(created)
                            created
                        }
                        return AuthResult.Success(syncedAccount)
                    }
                    is SupabaseAuthOutcome.Failure -> {
                        if (!remoteOutcome.isNetworkError) {
                            return AuthResult.Error(
                                messageBn = remoteOutcome.messageBn,
                                messageEn = remoteOutcome.messageEn
                            )
                        }
                    }
                    is SupabaseAuthOutcome.EmailConfirmationRequired -> {
                        return AuthResult.Error(
                            messageBn = "অনুগ্রহ করে প্রথমে আপনার ইমেইল ভেরিফিকেশন সম্পন্ন করুন।",
                            messageEn = "Please confirm your email address before signing in."
                        )
                    }
                }
            }

            val found = dao.getAuthAccountByEmail(email)
                ?: return AuthResult.Error(
                    messageBn = "এই ইমেইলে কোনো ঠিকাদার অ্যাকাউন্ট পাওয়া যায়নি। নতুন হলে রেজিস্ট্রেশন ট্যাব থেকে অ্যাকাউন্ট তৈরি করুন।",
                    messageEn = "No contractor account found with this email. Use the Sign Up tab to register."
                )
            if (found.role != AppRole.CONTRACTOR) {
                return AuthResult.Error(
                    messageBn = "শুধুমাত্র ঠিকাদার ইমেইল দিয়ে লগইন করতে পারবেন। অন্যান্য ইউজার মোবাইল নম্বর ব্যবহার করুন।",
                    messageEn = "Only Contractors sign in with email. Supervisors, Workers, and Clients must use their mobile number."
                )
            }
            found
        } else {
            val mobile = PasswordHasher.normalizeBangladeshiMobile(rawIdentifier)
            if (!PasswordHasher.isValidBangladeshiMobile(mobile)) {
                return AuthResult.Error(
                    messageBn = "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন (যেমন: 019XXXXXXXX)।",
                    messageEn = "Please enter a valid 11-digit mobile number (e.g., 019XXXXXXXX)."
                )
            }

            // Try online Supabase member RPC first so Supervisors, Workers & Clients can sign in across devices
            if (supabaseAuth != null && supabaseAuth.isConfigured()) {
                when (val remoteMember = supabaseAuth.authenticateMemberByMobile(mobile, password)) {
                    is SupabaseMemberLoginOutcome.Success -> {
                        val syncedMember = cloudSync?.applyMemberWorkspace(remoteMember.payload)
                            ?: remoteMember.payload.account?.toEntity()?.also { dao.insertAuthAccount(it) }
                        if (syncedMember != null) {
                            if (!syncedMember.mustChangePassword &&
                                (syncedMember.role == AppRole.WORKER || syncedMember.role == AppRole.SUPERVISOR) &&
                                syncedMember.linkedEntityId.isNotBlank()
                            ) {
                                dao.getWorkerByIdSync(syncedMember.linkedEntityId)?.let { worker ->
                                    if (!worker.hasLoggedIn) {
                                        dao.updateWorker(worker.copy(hasLoggedIn = true))
                                    }
                                }
                            }
                            return AuthResult.Success(syncedMember)
                        }
                    }
                    is SupabaseMemberLoginOutcome.Failure -> {
                        if (!remoteMember.isNetworkOrNotFoundFallback) {
                            return AuthResult.Error(
                                messageBn = remoteMember.messageBn,
                                messageEn = remoteMember.messageEn
                            )
                        }
                    }
                }
            }

            val found = dao.getAuthAccountByMobile(mobile)
                ?: return AuthResult.Error(
                    messageBn = "এই মোবাইল নম্বরে কোনো অ্যাকাউন্ট পাওয়া যায়নি। অনুগ্রহ করে ঠিকাদারের সাথে যোগাযোগ করুন।",
                    messageEn = "No account found with this mobile number. Please contact your Contractor."
                )
            if (found.role == AppRole.CONTRACTOR) {
                return AuthResult.Error(
                    messageBn = "ঠিকাদার অ্যাকাউন্টে ইমেইল ও পাসওয়ার্ড দিয়ে লগইন করুন।",
                    messageEn = "Contractors must sign in with Email and Password."
                )
            }
            found
        }

        if (!account.isActive) {
            return AuthResult.Error(
                messageBn = "আপনার অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে। অনুগ্রহ করে ঠিকাদারের সাথে যোগাযোগ করুন।",
                messageEn = "Your account has been deactivated. Please contact the contractor."
            )
        }

        // Also cross-check linked worker active status
        if ((account.role == AppRole.WORKER || account.role == AppRole.SUPERVISOR) && account.linkedEntityId.isNotBlank()) {
            val worker = dao.getWorkerByIdSync(account.linkedEntityId)
            if (worker != null && !worker.isActive) {
                return AuthResult.Error(
                    messageBn = "আপনার অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে। লগইন করা সম্ভব নয়।",
                    messageEn = "Your account is inactive and cannot sign in."
                )
            }
        }

        val verified = withContext(Dispatchers.Default) {
            PasswordHasher.verifyPassword(password, account.passwordSalt, account.passwordHash)
        }
        if (!verified) {
            return AuthResult.Error(
                messageBn = if (isContractorEmailLogin)
                    "ইমেইল বা পাসওয়ার্ড সঠিক নয়। আবার চেষ্টা করুন।"
                else
                    "মোবাইল নম্বর বা পাসওয়ার্ড সঠিক নয়। আবার চেষ্টা করুন।",
                messageEn = if (isContractorEmailLogin)
                    "Incorrect email or password. Please try again."
                else
                    "Incorrect mobile number or password. Please try again."
            )
        }

        // Mark worker first-login flag if not forced to change password yet
        if (!account.mustChangePassword &&
            (account.role == AppRole.WORKER || account.role == AppRole.SUPERVISOR) &&
            account.linkedEntityId.isNotBlank()
        ) {
            dao.getWorkerByIdSync(account.linkedEntityId)?.let { worker ->
                if (!worker.hasLoggedIn) {
                    dao.updateWorker(worker.copy(hasLoggedIn = true))
                    cloudSync?.markDirtyAndSyncAsync()
                }
            }
        }

        return AuthResult.Success(account)
    }

    /**
     * PRD CT-01, CT-02, CT-A2: Only Contractors self-register and configure their 1 Organization.
     * Contractors sign in with Email + Password; Supervisors, Workers (CT-09, CT-W2), and Clients (CT-06)
     * are provisioned by the Contractor and sign in with Mobile Number + Password.
     */
    suspend fun registerContractorAccount(
        fullName: String,
        rawMobile: String,
        password: String,
        organizationName: String,
        organizationAddress: String,
        organizationPhone: String = "",
        email: String,
        organizationLogoUrl: String? = null,
        contractorPhotoUrl: String? = null
    ): AuthResult {
        ensureDefaultDesignations()
        val cleanName = fullName.trim()
        val mobile = PasswordHasher.normalizeBangladeshiMobile(rawMobile)
        val cleanOrg = organizationName.trim()
        val cleanAddress = organizationAddress.trim()
        val cleanOrgPhone = organizationPhone.trim()
        val normalizedEmail = PasswordHasher.normalizeEmail(email)

        if (cleanName.length < 2) {
            return AuthResult.Error(
                messageBn = "অনুগ্রহ করে ঠিকাদারের পূর্ণ নাম লিখুন।",
                messageEn = "Please enter the contractor's full name."
            )
        }
        if (!PasswordHasher.isValidRequiredEmail(normalizedEmail)) {
            return AuthResult.Error(
                messageBn = "ঠিকাদার লগইনের জন্য সঠিক ইমেইল ঠিকানা আবশ্যক।",
                messageEn = "A valid email address is required for Contractor sign in."
            )
        }
        if (!PasswordHasher.isValidBangladeshiMobile(mobile)) {
            return AuthResult.Error(
                messageBn = "সঠিক ১১ সংখ্যার বাংলাদেশী মোবাইল নম্বর দিন (01XXXXXXXXX)।",
                messageEn = "Please enter a valid 11-digit Bangladeshi mobile number."
            )
        }
        if (cleanOrg.length < 2) {
            return AuthResult.Error(
                messageBn = "প্রতিষ্ঠানের নাম আবশ্যক (PRD CT-01)।",
                messageEn = "Organization name is required (PRD CT-01)."
            )
        }
        if (cleanAddress.length < 3) {
            return AuthResult.Error(
                messageBn = "প্রতিষ্ঠানের ঠিকানা লিখুন।",
                messageEn = "Please enter your organization address."
            )
        }
        if (password.length < 6) {
            return AuthResult.Error(
                messageBn = "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।",
                messageEn = "Password must be at least 6 characters."
            )
        }

        if (dao.getAuthAccountByEmail(normalizedEmail) != null) {
            return AuthResult.Error(
                messageBn = "এই ইমেইল ঠিকানাটি ইতিমধ্যে নিবন্ধিত আছে। অনুগ্রহ করে লগইন করুন।",
                messageEn = "This email address is already registered. Please sign in."
            )
        }
        if (dao.getAuthAccountByMobile(mobile) != null) {
            return AuthResult.Error(
                messageBn = "এই মোবাইল নম্বরটি ইতিমধ্যে নিবন্ধিত আছে। অনুগ্রহ করে লগইন করুন।",
                messageEn = "This mobile number is already registered. Please sign in."
            )
        }

        if (supabaseAuth != null && supabaseAuth.isConfigured()) {
            when (val signUpOutcome = supabaseAuth.signUpContractor(normalizedEmail, password, cleanName, cleanOrg)) {
                is SupabaseAuthOutcome.Failure -> {
                    if (!signUpOutcome.isNetworkError) {
                        return AuthResult.Error(
                            messageBn = signUpOutcome.messageBn,
                            messageEn = signUpOutcome.messageEn
                        )
                    }
                }
                is SupabaseAuthOutcome.Authenticated,
                is SupabaseAuthOutcome.EmailConfirmationRequired -> Unit
            }
        }

        val hashed = withContext(Dispatchers.Default) {
            PasswordHasher.hashPassword(password)
        }

        // CT-01, CT-A2: Configure the contractor's single organization profile
        val orgUniqueCode = UniqueCodeGenerator.generateCode("ORG")
        val contractorUniqueCode = UniqueCodeGenerator.generateCode("CTR")
        val orgEntity = OrganizationEntity(
            id = "org_1",
            uniqueCode = orgUniqueCode,
            contractorUniqueCode = contractorUniqueCode,
            name = cleanOrg,
            address = cleanAddress,
            phone = cleanOrgPhone.ifBlank { mobile },
            contractorName = cleanName,
            contractorMobile = mobile,
            contractorEmail = normalizedEmail,
            logoPhotoUrl = organizationLogoUrl?.takeIf { it.isNotBlank() },
            contractorPhotoUrl = contractorPhotoUrl?.takeIf { it.isNotBlank() },
            isSetupComplete = true
        )
        dao.insertOrUpdateOrganization(orgEntity)

        val newAccount = AuthAccountEntity(
            id = "auth_contractor_" + UUID.randomUUID().toString().take(8),
            mobile = mobile,
            fullName = cleanName,
            organizationName = cleanOrg,
            email = normalizedEmail,
            role = AppRole.CONTRACTOR,
            linkedEntityId = orgEntity.id,
            passwordSalt = hashed.saltHex,
            passwordHash = hashed.hashHex,
            mustChangePassword = false,
            isActive = true,
            uniqueCode = contractorUniqueCode
        )
        dao.insertAuthAccount(newAccount)

        logAudit(
            actorName = cleanName,
            actorRole = "${AppRole.CONTRACTOR.labelBn} (${AppRole.CONTRACTOR.labelEn})",
            action = "ঠিকাদার রেজিস্ট্রেশন ও প্রতিষ্ঠান সেটআপ",
            target = "$cleanOrg ($normalizedEmail)",
            oldVal = "",
            newVal = "ঠিকাদার: $cleanName, ঠিকানা: $cleanAddress"
        )

        return AuthResult.Success(newAccount)
    }

    suspend fun changePassword(accountId: String, newPassword: String): AuthResult {
        if (newPassword.length < 6) {
            return AuthResult.Error(
                messageBn = "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।",
                messageEn = "New password must be at least 6 characters."
            )
        }
        val current = dao.getAuthAccountById(accountId)
            ?: return AuthResult.Error(
                messageBn = "অ্যাকাউন্ট পাওয়া যায়নি।",
                messageEn = "Account not found."
            )

        val hashed = withContext(Dispatchers.Default) {
            PasswordHasher.hashPassword(newPassword)
        }
        val updated = current.copy(
            passwordSalt = hashed.saltHex,
            passwordHash = hashed.hashHex,
            mustChangePassword = false
        )
        dao.updateAuthAccount(updated)

        if (updated.role == AppRole.CONTRACTOR && supabaseAuth != null && supabaseAuth.hasActiveSession()) {
            supabaseAuth.updatePassword(newPassword)
        } else if (updated.role != AppRole.CONTRACTOR && supabaseAuth != null && supabaseAuth.isConfigured()) {
            supabaseAuth.updateMemberPassword(
                mobile = updated.mobile,
                currentPasswordHash = current.passwordHash,
                newSalt = updated.passwordSalt,
                newHash = updated.passwordHash
            )
        }

        if ((updated.role == AppRole.WORKER || updated.role == AppRole.SUPERVISOR) &&
            updated.linkedEntityId.isNotBlank()
        ) {
            dao.getWorkerByIdSync(updated.linkedEntityId)?.let { worker ->
                if (!worker.hasLoggedIn) {
                    dao.updateWorker(worker.copy(hasLoggedIn = true))
                }
            }
        }

        logAudit(
            actorName = updated.fullName,
            actorRole = "${updated.role.labelBn} (${updated.role.labelEn})",
            action = "পাসওয়ার্ড পরিবর্তন",
            target = updated.fullName,
            oldVal = "পূর্বের পাসওয়ার্ড",
            newVal = "নতুন পাসওয়ার্ড সেট সম্পন্ন"
        )
        return AuthResult.Success(updated)
    }

    private suspend fun logAudit(
        actorName: String,
        action: String,
        target: String,
        oldVal: String,
        newVal: String,
        actorRole: String = "ঠিকাদার (Contractor)"
    ) {
        val log = AuditLogEntity(
            id = "audit_" + UUID.randomUUID().toString().take(8),
            actorName = actorName,
            actorRole = actorRole,
            actionType = action,
            targetRecord = target,
            oldValues = oldVal,
            newValues = newVal
        )
        dao.insertAuditLog(log)
        cloudSync?.markDirtyAndSyncAsync()
    }

    companion object {
        /**
         * Pure builder assembling [MemberDetails] (`role = "worker"`) from raw entities.
         * Also provides deterministic FIFO project allocation fallback if explicit allocations are empty.
         */
        fun buildMemberDetails(
            worker: WorkerEntity,
            designations: List<DesignationEntity>,
            projects: List<ProjectEntity>,
            attendances: List<AttendanceEntity>,
            payments: List<PaymentEntity>,
            allocations: List<PaymentAllocationEntity>
        ): MemberDetails {
            val desig = designations.find { it.id == worker.designationId }
            val dailyWage = worker.effectiveDailyWage(desig)
            val overtimeRate = worker.effectiveOvertimeRate(desig)
            val halfDayWage = dailyWage * (desig?.halfDayRatio ?: 0.5)

            val projectMap = projects.associateBy { it.id }

            // Sort attendances newest first (তারিখ অনুযায়ী তালিকা — নতুন আগে)
            val sortedAttendances = attendances
                .filter { it.workerId == worker.id }
                .sortedByDescending { it.attendanceDate }

            val attendanceRecords = sortedAttendances.map { att ->
                val projName = projectMap[att.projectId]?.name ?: "প্রজেক্ট (${att.projectId})"
                val gpsStatus = when {
                    att.distanceFromSiteMeters < 0.0 -> GpsStatus.NOT_FOUND
                    att.isWithinGeofence -> GpsStatus.ACCURATE
                    else -> GpsStatus.OUTSIDE_SITE
                }
                WorkerAttendanceRecord(
                    id = att.id,
                    date = att.attendanceDate,
                    projectId = att.projectId,
                    projectName = projName,
                    status = att.status,
                    overtimeHours = att.overtimeHours,
                    gpsStatus = gpsStatus,
                    approvalStatus = att.approvalStatus,
                    earnedWage = att.earnedWage
                )
            }

            // Distinct projects that appear in this worker's attendance history (for filter dropdown/chips)
            val distinctProjectsInHistory = attendanceRecords
                .map { it.projectId to it.projectName }
                .distinctBy { it.first }

            val totalEarned = sortedAttendances.sumOf { it.earnedWage }
            val workerPayments = payments
                .filter { it.workerId == worker.id }
                .sortedByDescending { it.paymentDate }
            val totalPaid = workerPayments.sumOf { it.amount }

            // Build payment records with project-wise allocation breakdown
            val paymentRecords = workerPayments.map { pay ->
                val explicitAllocs = allocations.filter { it.paymentId == pay.id }
                val allocationItems = if (explicitAllocs.isNotEmpty()) {
                    explicitAllocs.map { alloc ->
                        WorkerPaymentAllocationItem(
                            projectId = alloc.projectId,
                            projectName = projectMap[alloc.projectId]?.name ?: alloc.note.ifBlank { "প্রজেক্ট" },
                            allocatedAmount = alloc.allocatedAmount
                        )
                    }
                } else {
                    // Derive proportional/FIFO allocation across projects worked by this worker
                    val fallbackProjId = sortedAttendances.firstOrNull()?.projectId ?: projects.firstOrNull()?.id ?: "proj_1"
                    val fallbackProjName = projectMap[fallbackProjId]?.name ?: "প্রধান সাইট"
                    listOf(
                        WorkerPaymentAllocationItem(
                            projectId = fallbackProjId,
                            projectName = fallbackProjName,
                            allocatedAmount = pay.amount
                        )
                    )
                }

                WorkerPaymentRecord(
                    id = pay.id,
                    date = pay.paymentDate,
                    amount = pay.amount,
                    method = pay.method,
                    note = pay.note,
                    allocations = allocationItems
                )
            }

            return MemberDetails(
                id = worker.id,
                name = worker.name,
                role = if (worker.isSupervisor) "supervisor" else "worker",
                designationId = worker.designationId,
                designationName = desig?.nameBengali ?: "সাধারণ শ্রমিক",
                mobile = worker.mobile,
                profilePhotoUrl = worker.profilePhotoUrl,
                isActive = worker.isActive,
                hasLoggedIn = worker.hasLoggedIn,
                fatherName = worker.fatherName,
                nidNumber = worker.nidNumber,
                bloodGroup = worker.bloodGroup,
                emergencyContactName = worker.emergencyContactName,
                emergencyContactPhone = worker.emergencyContactPhone,
                presentAddress = worker.presentAddress,
                permanentAddress = worker.permanentAddress,
                skillLevel = worker.skillLevel,
                experienceYears = worker.experienceYears,
                joiningDate = worker.joiningDate,
                paymentMethodPreference = worker.paymentMethodPreference,
                paymentAccountNumber = worker.paymentAccountNumber,
                specialNotes = worker.specialNotes,
                dailyWage = dailyWage,
                overtimeRate = overtimeRate,
                halfDayWage = halfDayWage,
                totalEarnedWage = totalEarned,
                totalPaidWage = totalPaid,
                remainingDueWage = (totalEarned - totalPaid).coerceAtLeast(0.0),
                attendanceHistory = attendanceRecords,
                paymentHistory = paymentRecords,
                availableProjects = distinctProjectsInHistory,
                uniqueCode = worker.effectiveUniqueCode()
            )
        }
    }
}
