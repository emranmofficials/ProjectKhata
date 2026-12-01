package com.example.data.model

/**
 * Aggregated summary metrics queried reactively from Room database tables
 * (`projects`, `workers`, `materials`, `payments`, and `site_expenses`)
 * for the Summary Dashboard screen cards.
 */
data class DashboardSummary(
    val activeProjectsCount: Int = 0,
    val totalProjectsCount: Int = 0,
    val totalWorkersCount: Int = 0,
    val activeWorkersCount: Int = 0,
    val activeSupervisorsCount: Int = 0,
    val materialsExpenditure: Double = 0.0,
    val wagePaymentsExpenditure: Double = 0.0,
    val siteExpensesExpenditure: Double = 0.0
) {
    /**
     * Total current site expenditure combining construction materials,
     * wage payments disbursed to workers, and non-rejected incidental site expenses.
     */
    val totalSiteExpenditure: Double
        get() = materialsExpenditure + wagePaymentsExpenditure + siteExpensesExpenditure
}
