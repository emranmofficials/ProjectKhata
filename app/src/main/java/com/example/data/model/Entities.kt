package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * CT-01, CT-02, CT-A2: A single contractor manages one organization.
 */
@Entity(tableName = "organizations")
data class OrganizationEntity(
    @PrimaryKey val id: String = "org_1",
    val uniqueCode: String = "",
    val contractorUniqueCode: String = "",
    val name: String = "",
    val address: String = "",
    val phone: String = "",
    val contractorMobile: String = "",
    val contractorEmail: String = "",
    val contractorName: String = "",
    val logoPhotoUrl: String? = null,
    val contractorPhotoUrl: String? = null,
    val defaultGeofenceMeters: Int = 150,
    val showWorkerCountToClient: Boolean = false,
    val isSetupComplete: Boolean = false
)

/**
 * CT-05, CT-08, CT-P2, CT-P6: Projects created by contractor
 */
enum class ProjectType(val banglaLabel: String, val englishLabel: String) {
    SQFT("স্কয়ার ফিট", "Square Feet"),
    CONTRACT("চুক্তি", "Fixed Contract"),
    ROJ("রোজ", "Daily Wage")
}

enum class ProjectStatus(val banglaLabel: String, val englishLabel: String) {
    PLANNING("পরিকল্পনা", "Planning"),
    ACTIVE("চলমান", "Active"),
    COMPLETED("সম্পন্ন", "Completed"),
    PAUSED("স্থগিত", "Paused")
}

enum class MaterialScope(val banglaLabel: String, val englishLabel: String) {
    WITH_MATERIALS("মালামাল সহ", "With Materials"),
    WITHOUT_MATERIALS("মালামাল ছাড়া", "Without Materials")
}

enum class LaborBillingMode(val banglaLabel: String, val englishLabel: String) {
    PER_HEAD("মাথা পিছু", "Per Head"),
    SETTLEMENT("সেটেলমেন্ট", "Settlement"),
    NOT_APPLICABLE("প্রযোজ্য নয়", "Not Applicable")
}

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: ProjectType,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val siteAddress: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Int = 150,
    val clientId: String,
    val totalEstimatedAreaOrValue: Double = 0.0,
    val unitRateOrMilestoneCount: Double = 0.0,
    val startDate: String = "2026-11-05", // YYYY-MM-DD
    val projectCategory: String = "আবাসিক ভবন",
    val materialScope: MaterialScope = MaterialScope.WITHOUT_MATERIALS,
    val laborBillingMode: LaborBillingMode = LaborBillingMode.NOT_APPLICABLE,
    val laborPerHeadRate: Double = 0.0,
    val laborSettlementStages: Int = 0,
    val buildingSpec: String = "",
    val projectNotes: String = "",
    val expectedEndDate: String = "",
    val estimatedBudget: Double = 0.0,
    val advancePaymentAmount: Double = 0.0,
    val milestoneTerms: String = "",
    val dailyWorkerCountEstimate: Int = 0,
    val overtimeHourlyRate: Double = 0.0,
    val uniqueCode: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * CT-06, CT-07: Client associated with contractor's projects.
 * Phone cannot be changed once created.
 */
@Entity(tableName = "clients")
data class ClientEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mobile: String, // Bangladeshi 11 digits
    val email: String = "",
    val address: String = "",
    val profilePhotoUrl: String? = null,
    val uniqueCode: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * CT-14, CT-21: Designation and Wage rates. Cannot delete if in use.
 */
@Entity(tableName = "designations")
data class DesignationEntity(
    @PrimaryKey val id: String,
    val nameBengali: String,
    val nameEnglish: String,
    val dailyWage: Double,
    val hourlyOvertimeRate: Double,
    val halfDayRatio: Double = 0.5
)

/**
 * CT-09, CT-20: Workers and Supervisors.
 */
@Entity(tableName = "workers")
data class WorkerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val mobile: String,
    val designationId: String,
    val isSupervisor: Boolean = false,
    val isActive: Boolean = true,
    val hasLoggedIn: Boolean = false,
    val profilePhotoUrl: String? = null,
    val fatherName: String = "",
    val nidNumber: String = "",
    val bloodGroup: String = "",
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val presentAddress: String = "",
    val permanentAddress: String = "",
    val skillLevel: String = "দক্ষ (Skilled)",
    val experienceYears: Int = 0,
    val joiningDate: String = "2026-11-05",
    val paymentMethodPreference: String = "ক্যাশ (Cash)",
    val paymentAccountNumber: String = "",
    val specialNotes: String = "",
    val customDailyWage: Double? = null,
    val customHourlyOvertimeRate: Double? = null,
    val defaultPasswordRule: String = "মোবাইলের শেষ ৬ সংখ্যা",
    val assignedProjectIds: String = "", // Comma-separated project IDs
    val uniqueCode: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    fun effectiveDailyWage(designation: DesignationEntity?): Double =
        customDailyWage?.takeIf { it > 0.0 } ?: designation?.dailyWage ?: 800.0

    fun effectiveOvertimeRate(designation: DesignationEntity?): Double =
        customHourlyOvertimeRate?.takeIf { it >= 0.0 } ?: designation?.hourlyOvertimeRate ?: 120.0
}

/**
 * CT-08, CT-10, CT-11: Daily Attendance and Activity Work Log
 */
enum class DailyEntryStatus(val banglaLabel: String) {
    OPEN("খোলা"),
    SUBMITTED("জমা"),
    APPROVED("অনুমোদিত"),
    HANDOVER_NEEDED("হস্তান্তর প্রয়োজন")
}

@Entity(tableName = "daily_entries")
data class DailyEntryEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val supervisorId: String,
    val entryDate: String, // Format: YYYY-MM-DD
    val status: DailyEntryStatus = DailyEntryStatus.SUBMITTED,
    val note: String = "",
    val isBackdated: Boolean = false,
    val backdatedDays: Int = 0,
    val backdatedReason: String = "",
    val handoverFromSupervisorId: String? = null,
    val approvedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * CT-12: Attendance records for each worker on a daily entry
 */
enum class AttendanceStatus(val banglaLabel: String) {
    PRESENT("উপস্থিত"),
    HALF_DAY("অর্ধদিবস"),
    ABSENT("অনুপস্থিত")
}

enum class ApprovalStatus(val banglaLabel: String) {
    APPROVED("অনুমোদিত"),
    PENDING("অপেক্ষমাণ"),
    REJECTED("প্রত্যাখ্যাত")
}

@Entity(tableName = "attendances")
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val dailyEntryId: String,
    val projectId: String,
    val workerId: String,
    val attendanceDate: String, // YYYY-MM-DD
    val status: AttendanceStatus,
    val overtimeHours: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val distanceFromSiteMeters: Double = 0.0,
    val isWithinGeofence: Boolean = true,
    val isBackdated: Boolean = false,
    val approvalStatus: ApprovalStatus = ApprovalStatus.APPROVED,
    val approvalNote: String = "",
    val earnedWage: Double = 0.0,
    val allocatedPaidAmount: Double = 0.0
)

/**
 * CT-16: Cash payment entries at organization level with FIFO allocations
 */
@Entity(tableName = "payments")
data class PaymentEntity(
    @PrimaryKey val id: String,
    val workerId: String,
    val amount: Double,
    val paymentDate: String,
    val note: String = "",
    val method: String = "ক্যাশ (Cash)",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Detailed allocation of payment to specific projects
 */
@Entity(tableName = "payment_allocations")
data class PaymentAllocationEntity(
    @PrimaryKey val id: String,
    val paymentId: String,
    val projectId: String,
    val workerId: String,
    val allocatedAmount: Double,
    val allocationDate: String,
    val note: String = ""
)

/**
 * CT-18: Raw construction materials delivered to a site
 */
enum class AddedByRole(val banglaLabel: String) {
    CONTRACTOR("ঠিকাদার"),
    CLIENT("ক্লায়েন্ট")
}

@Entity(tableName = "materials")
data class MaterialEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val itemName: String,
    val unit: String, // বস্তা, টন, সিএফটি, ইত্যাদি
    val quantity: Double,
    val unitPrice: Double,
    val totalAmount: Double,
    val deliveryDate: String,
    val addedByRole: AddedByRole = AddedByRole.CONTRACTOR,
    val invoiceOrSlipNumber: String = "",
    val note: String = "",
    val voucherPhotoUrl: String = ""
)

/**
 * CT-19: Incidental site expenses submitted by supervisors
 */
@Entity(tableName = "site_expenses")
data class SiteExpenseEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val supervisorId: String,
    val expenseCategory: String, // পরিবহন, টুলস ক্রয়, চা-নাস্তা, ইত্যাদি
    val amount: Double,
    val date: String,
    val status: ApprovalStatus = ApprovalStatus.PENDING,
    val rejectionReason: String = "",
    val note: String = "",
    val voucherPhotoUrl: String = ""
)

/**
 * CT-C6: Payments received from clients
 */
@Entity(tableName = "client_payments")
data class ClientPaymentEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val clientId: String,
    val amount: Double,
    val paymentDate: String,
    val paymentMethod: String = "ব্যাংক ট্রান্সফার / চেক",
    val receiptNumber: String = "",
    val note: String = ""
)

/**
 * CT-22: Tamper-proof audit logs. Read-only for contractor.
 */
@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actorName: String,
    val actorRole: String = "ঠিকাদার (Contractor)",
    val actionType: String, // স্ট্যাটাস পরিবর্তন, পেমেন্ট বরাদ্দ, পদ সম্পাদনা, ইত্যাদি
    val targetRecord: String,
    val oldValues: String = "",
    val newValues: String = ""
)

/**
 * CT-C9: Saved Bill Ledgers (বিল খতিয়ান) snapshots sent to client
 */
@Entity(tableName = "bill_ledgers")
data class BillLedgerEntity(
    @PrimaryKey val id: String,
    val projectId: String,
    val clientId: String,
    val periodTitle: String, // অক্টোবর ২০২৬
    val startDate: String,
    val endDate: String,
    val totalWages: Double,
    val totalMaterials: Double,
    val totalSiteExpenses: Double,
    val totalClientPaid: Double,
    val balanceDue: Double,
    val sentAt: Long = System.currentTimeMillis(),
    val isLocked: Boolean = true
)

/**
 * Local authentication account record for all 4 roles (Contractor, Supervisor, Worker, Client).
 * Stores only salted PBKDF2-HMAC-SHA256 password hashes; plaintext passwords are never persisted.
 */
@Entity(tableName = "auth_accounts")
data class AuthAccountEntity(
    @PrimaryKey val id: String,
    val mobile: String, // Normalized 11-digit Bangladeshi mobile (01XXXXXXXXX)
    val fullName: String,
    val organizationName: String = "",
    val email: String = "",
    val role: AppRole,
    val linkedEntityId: String = "",
    val passwordSalt: String,
    val passwordHash: String,
    val mustChangePassword: Boolean = false,
    val isActive: Boolean = true,
    val uniqueCode: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

