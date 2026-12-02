package com.example.data.model

import com.example.util.ContractorStrings

/**
 * GPS verification status for a worker's attendance record:
 * - ACCURATE ("সঠিক")
 * - OUTSIDE_SITE ("সাইটের বাইরে")
 * - NOT_FOUND ("পাওয়া যায়নি")
 */
enum class GpsStatus(val banglaLabel: String) {
    ACCURATE(ContractorStrings.GPS_ACCURATE),
    OUTSIDE_SITE(ContractorStrings.GPS_OUTSIDE_SITE),
    NOT_FOUND(ContractorStrings.GPS_NOT_FOUND)
}

/**
 * Time period segment for worker attendance statistics:
 * - THIS_MONTH ("এই মাস")
 * - THIS_WEEK ("এই সপ্তাহ")
 * - ALL_TIME ("সব সময়")
 */
enum class WorkerTimePeriod(val banglaLabel: String) {
    THIS_MONTH(ContractorStrings.PERIOD_THIS_MONTH),
    THIS_WEEK(ContractorStrings.PERIOD_THIS_WEEK),
    ALL_TIME(ContractorStrings.PERIOD_ALL_TIME)
}

/**
 * Aggregated statistics for a selected time period.
 */
data class WorkerPeriodStats(
    val presentDays: Int = 0,
    val absentDays: Int = 0,
    val halfDays: Int = 0,
    val overtimeHours: Double = 0.0
)

/**
 * Enriched attendance record for the Worker Details Screen.
 * Note: Workers do NOT have a permanent project list; project name is shown ONLY per attendance row.
 */
data class WorkerAttendanceRecord(
    val id: String,
    val date: String, // YYYY-MM-DD (sorted newest first)
    val projectId: String,
    val projectName: String,
    val status: AttendanceStatus,
    val overtimeHours: Double = 0.0,
    val gpsStatus: GpsStatus = GpsStatus.ACCURATE,
    val approvalStatus: ApprovalStatus = ApprovalStatus.APPROVED,
    val earnedWage: Double = 0.0
)

/**
 * Project-wise allocation breakdown for a payment entry (FIFO allocated).
 */
data class WorkerPaymentAllocationItem(
    val projectId: String,
    val projectName: String,
    val allocatedAmount: Double
)

/**
 * Enriched payment record for the Worker Details Screen (latest 5 shown).
 */
data class WorkerPaymentRecord(
    val id: String,
    val date: String, // YYYY-MM-DD
    val amount: Double,
    val method: String = "ক্যাশ (Cash)",
    val note: String = "",
    val allocations: List<WorkerPaymentAllocationItem> = emptyList()
)

/**
 * Comprehensive MemberDetails domain model (`role = "worker"`) returned by `memberDetails(id)`.
 * Strictly excludes any password value so passwords are never exposed or logged.
 */
data class MemberDetails(
    val id: String,
    val name: String,
    val role: String = "worker",
    val designationId: String,
    val designationName: String,
    val mobile: String,
    val profilePhotoUrl: String? = null,
    val isActive: Boolean = true,
    val hasLoggedIn: Boolean = false,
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
    val dailyWage: Double,
    val overtimeRate: Double,
    val halfDayWage: Double = dailyWage / 2.0,
    val totalEarnedWage: Double,
    val totalPaidWage: Double,
    val remainingDueWage: Double = (totalEarnedWage - totalPaidWage).coerceAtLeast(0.0),
    val attendanceHistory: List<WorkerAttendanceRecord> = emptyList(),
    val paymentHistory: List<WorkerPaymentRecord> = emptyList(),
    val availableProjects: List<Pair<String, String>> = emptyList(), // (projectId, projectName) for attendance filter
    val uniqueCode: String = ""
) {
    /**
     * First character of the worker's name for the circular avatar fallback.
     */
    val avatarInitial: String
        get() = name.trim().firstOrNull()?.toString() ?: "শ্র"

    /**
     * Computes attendance statistics for the selected [period].
     * Reference date defaults dynamically to today's ISO date (`YYYY-MM-DD`).
     */
    fun statsForPeriod(
        period: WorkerTimePeriod,
        referenceDate: String = com.example.util.BanglaFormatter.todayIsoDate()
    ): WorkerPeriodStats {
        val filtered = when (period) {
            WorkerTimePeriod.ALL_TIME -> attendanceHistory
            WorkerTimePeriod.THIS_MONTH -> {
                val yearMonthPrefix = referenceDate.take(7) // e.g. "2026-11"
                attendanceHistory.filter { it.date.startsWith(yearMonthPrefix) }
            }
            WorkerTimePeriod.THIS_WEEK -> {
                val weekStart = subtractDaysIso(referenceDate, 6)
                attendanceHistory.filter { it.date in weekStart..referenceDate }
            }
        }

        return WorkerPeriodStats(
            presentDays = filtered.count { it.status == AttendanceStatus.PRESENT },
            absentDays = filtered.count { it.status == AttendanceStatus.ABSENT },
            halfDays = filtered.count { it.status == AttendanceStatus.HALF_DAY },
            overtimeHours = filtered.sumOf { it.overtimeHours }
        )
    }

    private fun subtractDaysIso(isoDate: String, days: Int): String {
        return runCatching {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
            val parsed = fmt.parse(isoDate) ?: return isoDate
            val cal = java.util.Calendar.getInstance().apply {
                time = parsed
                add(java.util.Calendar.DAY_OF_YEAR, -days)
            }
            fmt.format(cal.time)
        }.getOrDefault(isoDate)
    }
}
