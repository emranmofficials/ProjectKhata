package com.example.util

import com.example.data.model.*

/**
 * Date-wise breakdown row of a client's per-head labor bill for a single project.
 */
data class DailyClientLaborBillRow(
    val date: String,
    val presentCount: Int,
    val halfDayCount: Int,
    val effectiveHeadUnits: Double,
    val perHeadRate: Double,
    val billAmount: Double
)

/**
 * Complete client-facing bill calculation for a project.
 *
 * CRITICAL BUSINESS RULE:
 * Whenever a project bills the client per-head (either ROJ daily-wage projects OR
 * SQFT / CONTRACT projects with LaborBillingMode.PER_HEAD), the client's labor bill
 * is calculated strictly from the per-head amount entered by the contractor at project
 * creation (`project.laborPerHeadRate`), NOT from workers' internal designation wages (`earnedWage`).
 */
data class ProjectClientBillSummary(
    val project: ProjectEntity,
    val isPerHeadBilling: Boolean,
    val perHeadRate: Double,
    val fullPresentHeadcount: Int,
    val halfDayHeadcount: Int,
    val effectiveHeadUnits: Double,
    val clientLaborBill: Double,
    val materialsAmount: Double,
    val approvedSiteExpenses: Double,
    val totalClientBillable: Double,
    val recordedClientPayments: Double,
    val balanceDue: Double,
    val estimatedContractValue: Double,
    val settlementStages: Int,
    val perStageSettlementEstimate: Double
)

object ClientBillCalculator {

    fun isPerHeadClientBilling(project: ProjectEntity): Boolean =
        project.type == ProjectType.ROJ ||
            ((project.type == ProjectType.SQFT || project.type == ProjectType.CONTRACT) &&
                project.laborBillingMode == LaborBillingMode.PER_HEAD)

    fun effectivePerHeadRate(project: ProjectEntity): Double {
        if (!isPerHeadClientBilling(project)) return 0.0
        return when {
            project.laborPerHeadRate > 0.0 -> project.laborPerHeadRate
            project.type == ProjectType.ROJ && project.unitRateOrMilestoneCount > 0.0 -> project.unitRateOrMilestoneCount
            else -> 0.0
        }
    }

    fun attendanceHeadUnit(attendance: AttendanceEntity): Double {
        if (attendance.approvalStatus == ApprovalStatus.REJECTED) return 0.0
        return when (attendance.status) {
            AttendanceStatus.PRESENT -> 1.0
            AttendanceStatus.HALF_DAY -> 0.5
            AttendanceStatus.ABSENT -> 0.0
        }
    }

    /**
     * Computes the exact client-billable labor amount for a single attendance record
     * using the project's confirmed per-head rate.
     */
    fun calculateAttendanceClientBill(project: ProjectEntity, attendance: AttendanceEntity): Double {
        if (!isPerHeadClientBilling(project)) return 0.0
        val rate = effectivePerHeadRate(project)
        if (rate <= 0.0) return 0.0
        return attendanceHeadUnit(attendance) * rate
    }

    fun calculateContractTotalValue(project: ProjectEntity): Double = when (project.type) {
        ProjectType.SQFT -> project.totalEstimatedAreaOrValue * project.unitRateOrMilestoneCount
        ProjectType.CONTRACT -> project.totalEstimatedAreaOrValue
        ProjectType.ROJ -> project.estimatedBudget
    }

    fun calculateProjectClientBill(
        project: ProjectEntity,
        attendances: List<AttendanceEntity>,
        materials: List<MaterialEntity>,
        siteExpenses: List<SiteExpenseEntity>,
        clientPayments: List<ClientPaymentEntity>
    ): ProjectClientBillSummary {
        val projectAttendances = attendances.filter {
            it.projectId == project.id && it.approvalStatus != ApprovalStatus.REJECTED
        }
        val isPerHead = isPerHeadClientBilling(project)
        val perHeadRate = effectivePerHeadRate(project)

        val fullPresentCount = projectAttendances.count { it.status == AttendanceStatus.PRESENT }
        val halfDayCount = projectAttendances.count { it.status == AttendanceStatus.HALF_DAY }
        val effectiveHeadUnits = fullPresentCount + (halfDayCount * 0.5)

        val clientLaborBill = if (isPerHead) {
            effectiveHeadUnits * perHeadRate
        } else {
            0.0
        }

        val materialsAmount = materials
            .filter { it.projectId == project.id }
            .sumOf { it.totalAmount }

        val approvedSiteExpenses = siteExpenses
            .filter { it.projectId == project.id && it.status == ApprovalStatus.APPROVED }
            .sumOf { it.amount }

        val totalClientBillable = clientLaborBill + materialsAmount + approvedSiteExpenses

        val recordedPayments = clientPayments
            .filter { it.projectId == project.id }
            .sumOf { it.amount }

        val balanceDue = (totalClientBillable - recordedPayments).coerceAtLeast(0.0)
        val contractValue = calculateContractTotalValue(project)
        val stages = if (project.laborBillingMode == LaborBillingMode.SETTLEMENT) {
            project.laborSettlementStages.coerceAtLeast(0)
        } else 0
        val perStageEstimate = if (stages > 0 && contractValue > 0.0) contractValue / stages else 0.0

        return ProjectClientBillSummary(
            project = project,
            isPerHeadBilling = isPerHead,
            perHeadRate = perHeadRate,
            fullPresentHeadcount = fullPresentCount,
            halfDayHeadcount = halfDayCount,
            effectiveHeadUnits = effectiveHeadUnits,
            clientLaborBill = clientLaborBill,
            materialsAmount = materialsAmount,
            approvedSiteExpenses = approvedSiteExpenses,
            totalClientBillable = totalClientBillable,
            recordedClientPayments = recordedPayments,
            balanceDue = balanceDue,
            estimatedContractValue = contractValue,
            settlementStages = stages,
            perStageSettlementEstimate = perStageEstimate
        )
    }

    fun calculateDailyClientLaborBills(
        project: ProjectEntity,
        attendances: List<AttendanceEntity>
    ): List<DailyClientLaborBillRow> {
        if (!isPerHeadClientBilling(project)) return emptyList()
        val rate = effectivePerHeadRate(project)
        if (rate <= 0.0) return emptyList()

        return attendances
            .filter { it.projectId == project.id && it.approvalStatus != ApprovalStatus.REJECTED }
            .groupBy { it.attendanceDate }
            .map { (date, list) ->
                val fullCount = list.count { it.status == AttendanceStatus.PRESENT }
                val halfCount = list.count { it.status == AttendanceStatus.HALF_DAY }
                val units = fullCount + (halfCount * 0.5)
                DailyClientLaborBillRow(
                    date = date,
                    presentCount = fullCount,
                    halfDayCount = halfCount,
                    effectiveHeadUnits = units,
                    perHeadRate = rate,
                    billAmount = units * rate
                )
            }
            .filter { it.effectiveHeadUnits > 0.0 }
            .sortedByDescending { it.date }
    }

    fun formatHeadUnits(units: Double, useEnglishNums: Boolean): String {
        val formatted = if (units % 1.0 == 0.0) {
            units.toInt().toString()
        } else {
            String.format(java.util.Locale.US, "%.1f", units)
        }
        return BanglaFormatter.toBanglaDigits(formatted, useEnglishNums)
    }
}
