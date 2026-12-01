package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.DashboardSummary
import com.example.ui.components.AnimatedElevatedCard
import com.example.ui.components.DashboardMetricsSkeleton
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.util.BanglaFormatter

/**
 * Standalone Summary Dashboard Screen backed directly by Room database aggregate queries
 * (`ContractorViewModel.dashboardSummary`).
 */
@Composable
fun SummaryDashboardScreen(
    viewModel: ContractorViewModel,
    onActiveProjectsClick: () -> Unit = {},
    onTotalWorkersClick: () -> Unit = {},
    onExpenditureClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("summary_dashboard_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
    ) {
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (uiState.isEnglishLanguage) "Summary Dashboard" else "সারসংক্ষেপ ড্যাশবোর্ড",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (uiState.isEnglishLanguage) "Real-time overview of active sites, workforce, and expenditure"
                    else "চলমান প্রজেক্ট, মোট শ্রমিক ও বর্তমান সাইট ব্যয়ের তাৎক্ষণিক হিসাব",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            if (uiState.isLoading) {
                DashboardMetricsSkeleton()
            } else {
                SummaryDashboardCards(
                    summary = summary,
                    useEnglish = uiState.isEnglishLanguage,
                    useEnglishNums = uiState.isEnglishNumerals,
                    onActiveProjectsClick = onActiveProjectsClick,
                    onTotalWorkersClick = onTotalWorkersClick,
                    onExpenditureClick = onExpenditureClick
                )
            }
        }
    }
}

/**
 * Responsive Summary Dashboard Card Suite:
 * - Compact screens: 2-column metric cards (Active Projects & Total Workers) + full-width Expenditure Hero Card.
 * - Expanded screens (tablets/foldables): Balanced horizontal layout preventing awkward stretching.
 */
@Composable
fun SummaryDashboardCards(
    summary: DashboardSummary,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onActiveProjectsClick: () -> Unit,
    onTotalWorkersClick: () -> Unit,
    onExpenditureClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag("summary_dashboard_cards_container")
    ) {
        val isWide = maxWidth >= 600.dp

        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                SummaryMetricCard(
                    title = if (useEnglish) "Active Projects" else "চলমান প্রজেক্ট",
                    value = BanglaFormatter.toBanglaDigits(summary.activeProjectsCount, useEnglishNums),
                    subtitle = if (useEnglish) {
                        "of ${BanglaFormatter.toBanglaDigits(summary.totalProjectsCount, useEnglishNums)} total projects"
                    } else {
                        "মোট ${BanglaFormatter.toBanglaDigits(summary.totalProjectsCount, useEnglishNums)}টি প্রজেক্ট"
                    },
                    icon = Icons.Default.Apartment,
                    accentColor = NavySecondary,
                    accentBgColor = StatusInfoBg,
                    cardTestTag = "dashboard_active_projects_card",
                    valueTestTag = "dashboard_active_projects_value",
                    onClick = onActiveProjectsClick,
                    modifier = Modifier.weight(1f)
                )

                SummaryMetricCard(
                    title = if (useEnglish) "Total Workers" else "মোট শ্রমিক",
                    value = BanglaFormatter.toBanglaDigits(summary.totalWorkersCount, useEnglishNums),
                    subtitle = if (useEnglish) {
                        "${BanglaFormatter.toBanglaDigits(summary.activeWorkersCount, useEnglishNums)} active • ${BanglaFormatter.toBanglaDigits(summary.activeSupervisorsCount, useEnglishNums)} sup."
                    } else {
                        "সক্রিয় ${BanglaFormatter.toBanglaDigits(summary.activeWorkersCount, useEnglishNums)} • সুপারভাইজার ${BanglaFormatter.toBanglaDigits(summary.activeSupervisorsCount, useEnglishNums)}"
                    },
                    icon = Icons.Default.Groups,
                    accentColor = StatusSuccess,
                    accentBgColor = StatusSuccessBg,
                    cardTestTag = "dashboard_total_workers_card",
                    valueTestTag = "dashboard_total_workers_value",
                    onClick = onTotalWorkersClick,
                    modifier = Modifier.weight(1f)
                )

                CurrentSiteExpenditureCard(
                    summary = summary,
                    useEnglish = useEnglish,
                    useEnglishNums = useEnglishNums,
                    onClick = onExpenditureClick,
                    modifier = Modifier.weight(1.5f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SummaryMetricCard(
                        title = if (useEnglish) "Active Projects" else "চলমান প্রজেক্ট",
                        value = BanglaFormatter.toBanglaDigits(summary.activeProjectsCount, useEnglishNums),
                        subtitle = if (useEnglish) {
                            "of ${BanglaFormatter.toBanglaDigits(summary.totalProjectsCount, useEnglishNums)} total"
                        } else {
                            "মোট ${BanglaFormatter.toBanglaDigits(summary.totalProjectsCount, useEnglishNums)}টি প্রজেক্ট"
                        },
                        icon = Icons.Default.Apartment,
                        accentColor = NavySecondary,
                        accentBgColor = StatusInfoBg,
                        cardTestTag = "dashboard_active_projects_card",
                        valueTestTag = "dashboard_active_projects_value",
                        onClick = onActiveProjectsClick,
                        modifier = Modifier.weight(1f)
                    )

                    SummaryMetricCard(
                        title = if (useEnglish) "Total Workers" else "মোট শ্রমিক",
                        value = BanglaFormatter.toBanglaDigits(summary.totalWorkersCount, useEnglishNums),
                        subtitle = if (useEnglish) {
                            "${BanglaFormatter.toBanglaDigits(summary.activeWorkersCount, useEnglishNums)} active • ${BanglaFormatter.toBanglaDigits(summary.activeSupervisorsCount, useEnglishNums)} sup."
                        } else {
                            "সক্রিয় ${BanglaFormatter.toBanglaDigits(summary.activeWorkersCount, useEnglishNums)} • সুপার. ${BanglaFormatter.toBanglaDigits(summary.activeSupervisorsCount, useEnglishNums)}"
                        },
                        icon = Icons.Default.Groups,
                        accentColor = StatusSuccess,
                        accentBgColor = StatusSuccessBg,
                        cardTestTag = "dashboard_total_workers_card",
                        valueTestTag = "dashboard_total_workers_value",
                        onClick = onTotalWorkersClick,
                        modifier = Modifier.weight(1f)
                    )
                }

                CurrentSiteExpenditureCard(
                    summary = summary,
                    useEnglish = useEnglish,
                    useEnglishNums = useEnglishNums,
                    onClick = onExpenditureClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * High-contrast M3 metric card for Active Projects and Total Workers counts.
 */
@Composable
private fun SummaryMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    accentBgColor: Color,
    cardTestTag: String,
    valueTestTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedElevatedCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 128.dp)
            .testTag(cardTestTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentBgColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                AnimatedContent(
                    targetState = value,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "summary_metric_value"
                ) { animatedValue ->
                    Text(
                        text = animatedValue,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag(valueTestTag)
                    )
                }

                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Featured Current Site Expenditure card displaying the live Room SQL total
 * alongside a 3-part breakdown (Materials, Wage Payments, Site Expenses).
 */
@Composable
private fun CurrentSiteExpenditureCard(
    summary: DashboardSummary,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, Color(0xFF1D4ED8).copy(alpha = 0.25f)),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("dashboard_site_expenditure_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NavyPrimary,
                            Color(0xFF1D4ED8),
                            Color(0xFF0F2963)
                        )
                    )
                )
                .padding(18.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = if (useEnglish) "Current Site Expenditure" else "বর্তমান সাইট ব্যয়",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (useEnglish) "Current Site Expenditure" else "বর্তমান সাইট ব্যয়",
                                color = Color(0xFFDBEAFE),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (useEnglish) "Materials, Wages & Site Costs" else "মালামাল, মজুরি ও সাইট খরচ",
                                color = Color(0xFF93C5FD),
                                fontSize = 11.sp
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (useEnglish) "Accounts" else "হিসাব",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = BanglaFormatter.formatTaka(summary.totalSiteExpenditure, useEnglishNums),
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "site_expenditure_amount"
                ) { formattedTotal ->
                    Text(
                        text = formattedTotal,
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.testTag("dashboard_site_expenditure_value")
                    )
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.18f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenditureBreakdownChip(
                        label = if (useEnglish) "Materials" else "মালামাল",
                        amount = BanglaFormatter.formatTaka(summary.materialsExpenditure, useEnglishNums),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_expenditure_materials")
                    )
                    ExpenditureBreakdownChip(
                        label = if (useEnglish) "Wages Paid" else "মজুরি",
                        amount = BanglaFormatter.formatTaka(summary.wagePaymentsExpenditure, useEnglishNums),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_expenditure_wages")
                    )
                    ExpenditureBreakdownChip(
                        label = if (useEnglish) "Site Costs" else "সাইট খরচ",
                        amount = BanglaFormatter.formatTaka(summary.siteExpensesExpenditure, useEnglishNums),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("dashboard_expenditure_site_expenses")
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpenditureBreakdownChip(
    label: String,
    amount: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = Color(0xFFBFDBFE),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = amount,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
