package com.example.data.remote.supabase

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Connection & Sync Result Models ---

sealed class SupabaseConnectionResult {
    data class Connected(
        val schemaReady: Boolean,
        val messageBn: String,
        val messageEn: String
    ) : SupabaseConnectionResult()

    data class NotConfigured(
        val messageBn: String,
        val messageEn: String
    ) : SupabaseConnectionResult()

    data class Error(
        val messageBn: String,
        val messageEn: String
    ) : SupabaseConnectionResult()
}

sealed class SupabaseAuthOutcome {
    data class Authenticated(
        val userId: String,
        val email: String,
        val accessToken: String,
        val refreshToken: String
    ) : SupabaseAuthOutcome()

    data class EmailConfirmationRequired(
        val userId: String,
        val email: String
    ) : SupabaseAuthOutcome()

    data class Failure(
        val isNetworkError: Boolean,
        val messageBn: String,
        val messageEn: String
    ) : SupabaseAuthOutcome()
}

sealed class SupabaseSyncResult {
    data class Success(
        val pushedRecords: Int,
        val pulledRecords: Int,
        val syncedAt: Long
    ) : SupabaseSyncResult()

    data class Skipped(
        val messageBn: String,
        val messageEn: String
    ) : SupabaseSyncResult()

    data class Failure(
        val messageBn: String,
        val messageEn: String
    ) : SupabaseSyncResult()
}

// --- Supabase Auth (GoTrue) DTOs ---

@JsonClass(generateAdapter = true)
data class SupabaseSignUpRequest(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String,
    @Json(name = "data") val data: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class SupabaseSignInRequest(
    @Json(name = "email") val email: String,
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseRefreshRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class SupabaseUpdateUserRequest(
    @Json(name = "password") val password: String
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthUserDto(
    @Json(name = "id") val id: String = "",
    @Json(name = "email") val email: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseAuthSessionDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    @Json(name = "user") val user: SupabaseAuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseSignUpResponseDto(
    @Json(name = "id") val id: String? = null,
    @Json(name = "email") val email: String? = null,
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "user") val user: SupabaseAuthUserDto? = null,
    @Json(name = "session") val session: SupabaseAuthSessionDto? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseErrorDto(
    @Json(name = "code") val code: String? = null,
    @Json(name = "error_code") val errorCode: String? = null,
    @Json(name = "msg") val msg: String? = null,
    @Json(name = "message") val message: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    @Json(name = "error") val error: String? = null
) {
    fun bestMessage(): String =
        message?.takeIf { it.isNotBlank() }
            ?: msg?.takeIf { it.isNotBlank() }
            ?: errorDescription?.takeIf { it.isNotBlank() }
            ?: error?.takeIf { it.isNotBlank() }
            ?: "Supabase request failed"
}

// --- Supabase PostgREST Table DTOs (15 Entities) ---

@JsonClass(generateAdapter = true)
data class RemoteOrganizationDto(
    @Json(name = "id") val id: String,
    @Json(name = "owner_user_id") val ownerUserId: String,
    @Json(name = "unique_code") val uniqueCode: String = "",
    @Json(name = "contractor_unique_code") val contractorUniqueCode: String = "",
    @Json(name = "name") val name: String = "",
    @Json(name = "address") val address: String = "",
    @Json(name = "phone") val phone: String = "",
    @Json(name = "contractor_mobile") val contractorMobile: String = "",
    @Json(name = "contractor_email") val contractorEmail: String = "",
    @Json(name = "contractor_name") val contractorName: String = "",
    @Json(name = "logo_photo_url") val logoPhotoUrl: String? = null,
    @Json(name = "contractor_photo_url") val contractorPhotoUrl: String? = null,
    @Json(name = "default_geofence_meters") val defaultGeofenceMeters: Int = 150,
    @Json(name = "show_worker_count_to_client") val showWorkerCountToClient: Boolean = false,
    @Json(name = "is_setup_complete") val isSetupComplete: Boolean = false
)

@JsonClass(generateAdapter = true)
data class RemoteClientDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "mobile") val mobile: String,
    @Json(name = "email") val email: String = "",
    @Json(name = "address") val address: String = "",
    @Json(name = "profile_photo_url") val profilePhotoUrl: String? = null,
    @Json(name = "unique_code") val uniqueCode: String = "",
    @Json(name = "created_at") val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteDesignationDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "name_bengali") val nameBengali: String,
    @Json(name = "name_english") val nameEnglish: String,
    @Json(name = "daily_wage") val dailyWage: Double,
    @Json(name = "hourly_overtime_rate") val hourlyOvertimeRate: Double,
    @Json(name = "half_day_ratio") val halfDayRatio: Double = 0.5
)

@JsonClass(generateAdapter = true)
data class RemoteProjectDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "type") val type: String,
    @Json(name = "status") val status: String = "ACTIVE",
    @Json(name = "site_address") val siteAddress: String,
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double,
    @Json(name = "geofence_radius_meters") val geofenceRadiusMeters: Int = 150,
    @Json(name = "client_id") val clientId: String,
    @Json(name = "total_estimated_area_or_value") val totalEstimatedAreaOrValue: Double = 0.0,
    @Json(name = "unit_rate_or_milestone_count") val unitRateOrMilestoneCount: Double = 0.0,
    @Json(name = "start_date") val startDate: String = "2026-11-05",
    @Json(name = "project_category") val projectCategory: String = "আবাসিক ভবন",
    @Json(name = "material_scope") val materialScope: String = "WITHOUT_MATERIALS",
    @Json(name = "labor_billing_mode") val laborBillingMode: String = "NOT_APPLICABLE",
    @Json(name = "labor_per_head_rate") val laborPerHeadRate: Double = 0.0,
    @Json(name = "labor_settlement_stages") val laborSettlementStages: Int = 0,
    @Json(name = "building_spec") val buildingSpec: String = "",
    @Json(name = "project_notes") val projectNotes: String = "",
    @Json(name = "expected_end_date") val expectedEndDate: String = "",
    @Json(name = "estimated_budget") val estimatedBudget: Double = 0.0,
    @Json(name = "advance_payment_amount") val advancePaymentAmount: Double = 0.0,
    @Json(name = "milestone_terms") val milestoneTerms: String = "",
    @Json(name = "daily_worker_count_estimate") val dailyWorkerCountEstimate: Int = 0,
    @Json(name = "overtime_hourly_rate") val overtimeHourlyRate: Double = 0.0,
    @Json(name = "unique_code") val uniqueCode: String = "",
    @Json(name = "created_at") val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteWorkerDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "name") val name: String,
    @Json(name = "mobile") val mobile: String,
    @Json(name = "designation_id") val designationId: String,
    @Json(name = "is_supervisor") val isSupervisor: Boolean = false,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "has_logged_in") val hasLoggedIn: Boolean = false,
    @Json(name = "profile_photo_url") val profilePhotoUrl: String? = null,
    @Json(name = "father_name") val fatherName: String = "",
    @Json(name = "nid_number") val nidNumber: String = "",
    @Json(name = "blood_group") val bloodGroup: String = "",
    @Json(name = "emergency_contact_name") val emergencyContactName: String = "",
    @Json(name = "emergency_contact_phone") val emergencyContactPhone: String = "",
    @Json(name = "present_address") val presentAddress: String = "",
    @Json(name = "permanent_address") val permanentAddress: String = "",
    @Json(name = "skill_level") val skillLevel: String = "দক্ষ (Skilled)",
    @Json(name = "experience_years") val experienceYears: Int = 0,
    @Json(name = "joining_date") val joiningDate: String = "2026-11-05",
    @Json(name = "payment_method_preference") val paymentMethodPreference: String = "ক্যাশ (Cash)",
    @Json(name = "payment_account_number") val paymentAccountNumber: String = "",
    @Json(name = "special_notes") val specialNotes: String = "",
    @Json(name = "custom_daily_wage") val customDailyWage: Double? = null,
    @Json(name = "custom_hourly_overtime_rate") val customHourlyOvertimeRate: Double? = null,
    @Json(name = "default_password_rule") val defaultPasswordRule: String = "মোবাইলের শেষ ৬ সংখ্যা",
    @Json(name = "assigned_project_ids") val assignedProjectIds: String = "",
    @Json(name = "unique_code") val uniqueCode: String = "",
    @Json(name = "created_at") val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteDailyEntryDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "supervisor_id") val supervisorId: String,
    @Json(name = "entry_date") val entryDate: String,
    @Json(name = "status") val status: String = "SUBMITTED",
    @Json(name = "note") val note: String = "",
    @Json(name = "is_backdated") val isBackdated: Boolean = false,
    @Json(name = "backdated_days") val backdatedDays: Int = 0,
    @Json(name = "backdated_reason") val backdatedReason: String = "",
    @Json(name = "handover_from_supervisor_id") val handoverFromSupervisorId: String? = null,
    @Json(name = "approved_at") val approvedAt: Long? = null,
    @Json(name = "created_at") val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class RemoteAttendanceDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "daily_entry_id") val dailyEntryId: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "worker_id") val workerId: String,
    @Json(name = "attendance_date") val attendanceDate: String,
    @Json(name = "status") val status: String,
    @Json(name = "overtime_hours") val overtimeHours: Double = 0.0,
    @Json(name = "latitude") val latitude: Double = 0.0,
    @Json(name = "longitude") val longitude: Double = 0.0,
    @Json(name = "distance_from_site_meters") val distanceFromSiteMeters: Double = 0.0,
    @Json(name = "is_within_geofence") val isWithinGeofence: Boolean = true,
    @Json(name = "is_backdated") val isBackdated: Boolean = false,
    @Json(name = "approval_status") val approvalStatus: String = "APPROVED",
    @Json(name = "approval_note") val approvalNote: String = "",
    @Json(name = "earned_wage") val earnedWage: Double = 0.0,
    @Json(name = "allocated_paid_amount") val allocatedPaidAmount: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class RemotePaymentDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "worker_id") val workerId: String,
    @Json(name = "amount") val amount: Double,
    @Json(name = "payment_date") val paymentDate: String,
    @Json(name = "note") val note: String = "",
    @Json(name = "method") val method: String = "ক্যাশ (Cash)",
    @Json(name = "created_at") val createdAt: Long
)

@JsonClass(generateAdapter = true)
data class RemotePaymentAllocationDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "payment_id") val paymentId: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "worker_id") val workerId: String,
    @Json(name = "allocated_amount") val allocatedAmount: Double,
    @Json(name = "allocation_date") val allocationDate: String,
    @Json(name = "note") val note: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteMaterialDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "item_name") val itemName: String,
    @Json(name = "unit") val unit: String,
    @Json(name = "quantity") val quantity: Double,
    @Json(name = "unit_price") val unitPrice: Double,
    @Json(name = "total_amount") val totalAmount: Double,
    @Json(name = "delivery_date") val deliveryDate: String,
    @Json(name = "added_by_role") val addedByRole: String = "CONTRACTOR",
    @Json(name = "invoice_or_slip_number") val invoiceOrSlipNumber: String = "",
    @Json(name = "note") val note: String = "",
    @Json(name = "voucher_photo_url") val voucherPhotoUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteSiteExpenseDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "supervisor_id") val supervisorId: String,
    @Json(name = "expense_category") val expenseCategory: String,
    @Json(name = "amount") val amount: Double,
    @Json(name = "date") val date: String,
    @Json(name = "status") val status: String = "PENDING",
    @Json(name = "rejection_reason") val rejectionReason: String = "",
    @Json(name = "note") val note: String = "",
    @Json(name = "voucher_photo_url") val voucherPhotoUrl: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteClientPaymentDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "client_id") val clientId: String,
    @Json(name = "amount") val amount: Double,
    @Json(name = "payment_date") val paymentDate: String,
    @Json(name = "payment_method") val paymentMethod: String = "ব্যাংক ট্রান্সফার / চেক",
    @Json(name = "receipt_number") val receiptNumber: String = "",
    @Json(name = "note") val note: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteAuditLogDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "timestamp") val timestamp: Long,
    @Json(name = "actor_name") val actorName: String,
    @Json(name = "actor_role") val actorRole: String = "ঠিকাদার (Contractor)",
    @Json(name = "action_type") val actionType: String,
    @Json(name = "target_record") val targetRecord: String,
    @Json(name = "old_values") val oldValues: String = "",
    @Json(name = "new_values") val newValues: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteBillLedgerDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "project_id") val projectId: String,
    @Json(name = "client_id") val clientId: String,
    @Json(name = "period_title") val periodTitle: String,
    @Json(name = "start_date") val startDate: String,
    @Json(name = "end_date") val endDate: String,
    @Json(name = "total_wages") val totalWages: Double,
    @Json(name = "total_materials") val totalMaterials: Double,
    @Json(name = "total_site_expenses") val totalSiteExpenses: Double,
    @Json(name = "total_client_paid") val totalClientPaid: Double,
    @Json(name = "balance_due") val balanceDue: Double,
    @Json(name = "sent_at") val sentAt: Long,
    @Json(name = "is_locked") val isLocked: Boolean = true
)

@JsonClass(generateAdapter = true)
data class RemoteAuthAccountDto(
    @Json(name = "organization_id") val organizationId: String,
    @Json(name = "id") val id: String,
    @Json(name = "mobile") val mobile: String,
    @Json(name = "full_name") val fullName: String,
    @Json(name = "organization_name") val organizationName: String = "",
    @Json(name = "email") val email: String = "",
    @Json(name = "role") val role: String,
    @Json(name = "linked_entity_id") val linkedEntityId: String = "",
    @Json(name = "password_salt") val passwordSalt: String,
    @Json(name = "password_hash") val passwordHash: String,
    @Json(name = "must_change_password") val mustChangePassword: Boolean = false,
    @Json(name = "is_active") val isActive: Boolean = true,
    @Json(name = "unique_code") val uniqueCode: String = "",
    @Json(name = "created_at") val createdAt: Long
)

// --- Member Cross-Device RPC Models ---

@JsonClass(generateAdapter = true)
data class MemberSaltLookupRequest(
    @Json(name = "p_mobile") val mobile: String
)

@JsonClass(generateAdapter = true)
data class MemberSaltLookupResponse(
    @Json(name = "password_salt") val passwordSalt: String = "",
    @Json(name = "role") val role: String = "",
    @Json(name = "is_active") val isActive: Boolean = true
)

@JsonClass(generateAdapter = true)
data class MemberAuthPullRequest(
    @Json(name = "p_mobile") val mobile: String,
    @Json(name = "p_password_hash") val passwordHash: String
)

@JsonClass(generateAdapter = true)
data class MemberAuthPullResponse(
    @Json(name = "ok") val ok: Boolean = false,
    @Json(name = "reason") val reason: String? = null,
    @Json(name = "organization") val organization: RemoteOrganizationDto? = null,
    @Json(name = "account") val account: RemoteAuthAccountDto? = null,
    @Json(name = "designations") val designations: List<RemoteDesignationDto> = emptyList(),
    @Json(name = "clients") val clients: List<RemoteClientDto> = emptyList(),
    @Json(name = "projects") val projects: List<RemoteProjectDto> = emptyList(),
    @Json(name = "workers") val workers: List<RemoteWorkerDto> = emptyList(),
    @Json(name = "daily_entries") val dailyEntries: List<RemoteDailyEntryDto> = emptyList(),
    @Json(name = "attendances") val attendances: List<RemoteAttendanceDto> = emptyList(),
    @Json(name = "payments") val payments: List<RemotePaymentDto> = emptyList(),
    @Json(name = "payment_allocations") val paymentAllocations: List<RemotePaymentAllocationDto> = emptyList(),
    @Json(name = "materials") val materials: List<RemoteMaterialDto> = emptyList(),
    @Json(name = "site_expenses") val siteExpenses: List<RemoteSiteExpenseDto> = emptyList(),
    @Json(name = "client_payments") val clientPayments: List<RemoteClientPaymentDto> = emptyList(),
    @Json(name = "bill_ledgers") val billLedgers: List<RemoteBillLedgerDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MemberPasswordUpdateRpcRequest(
    @Json(name = "p_mobile") val mobile: String,
    @Json(name = "p_current_password_hash") val currentPasswordHash: String,
    @Json(name = "p_new_salt") val newSalt: String,
    @Json(name = "p_new_hash") val newHash: String
)

sealed class SupabaseMemberLoginOutcome {
    data class Success(val payload: MemberAuthPullResponse) : SupabaseMemberLoginOutcome()
    data class Failure(
        val isNetworkOrNotFoundFallback: Boolean,
        val messageBn: String,
        val messageEn: String
    ) : SupabaseMemberLoginOutcome()
}
