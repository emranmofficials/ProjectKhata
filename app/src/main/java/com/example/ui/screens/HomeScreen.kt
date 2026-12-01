package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.AnimatedElevatedCard
import com.example.ui.components.DashboardMetricsSkeleton
import com.example.ui.components.NavyGradientCard
import com.example.ui.components.ProjectCardSkeleton
import com.example.ui.components.StatusChip
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter

@Composable
fun HomeScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onNavigateToNewProject: () -> Unit,
    onNavigateToNewWorker: () -> Unit,
    onNavigateToApprovals: () -> Unit,
    onNavigateToBills: () -> Unit,
    onNavigateToProjects: () -> Unit,
    onNavigateToWorkers: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    // Memoized calculations to avoid redundant list scans during recomposition
    val activeProjects = remember(uiState.projects) {
        uiState.projects.filter { it.status == ProjectStatus.ACTIVE }
    }
    val latestAttendanceDate = remember(uiState.attendances) {
        uiState.attendances.maxOfOrNull { it.attendanceDate } ?: BanglaFormatter.todayIsoDate()
    }
    val presentWorkersCount = remember(uiState.attendances, latestAttendanceDate) {
        uiState.attendances.count {
            it.attendanceDate == latestAttendanceDate &&
                (it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.HALF_DAY)
        }
    }
    val totalPendingAlerts = remember(uiState.attendances, uiState.dailyEntries, uiState.siteExpenses) {
        val outOfGeofencePending = uiState.attendances.count { !it.isWithinGeofence && it.approvalStatus == ApprovalStatus.PENDING }
        val backdatedEntriesPending = uiState.dailyEntries.count { it.isBackdated && it.status == DailyEntryStatus.SUBMITTED }
        val handoverNeededEntries = uiState.dailyEntries.count { it.status == DailyEntryStatus.HANDOVER_NEEDED }
        val pendingExpenses = uiState.siteExpenses.count { it.status == ApprovalStatus.PENDING }
        outOfGeofencePending + backdatedEntriesPending + handoverNeededEntries + pendingExpenses
    }
    val latestEntries = remember(uiState.dailyEntries) {
        uiState.dailyEntries.sortedByDescending { it.entryDate }.take(4)
    }
    val clientsById = remember(uiState.clients) { uiState.clients.associateBy { it.id } }
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }
    val workersById = remember(uiState.workers) { uiState.workers.associateBy { it.id } }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 90.dp)
    ) {
        // 1. Time-based Greeting & Today's Live Presence Pill (PRD 6.2)
        item(key = "home_greeting") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${BanglaFormatter.getGreeting(useEnglish)}, ${uiState.organization?.contractorName ?: "ঠিকাদার"}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (useEnglish) "Overview of construction activities & labor force" else "দৈনিক সাইট তদারকি ও ব্যয়ের ড্যাশবোর্ড",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusChip(
                    text = if (useEnglish) {
                        "${BanglaFormatter.toBanglaDigits(presentWorkersCount, useEnglishNums)} On-Site"
                    } else {
                        "আজ উপস্থিত ${BanglaFormatter.toBanglaDigits(presentWorkersCount, useEnglishNums)}"
                    },
                    backgroundColor = StatusSuccessBg,
                    textColor = StatusSuccess,
                    modifier = Modifier.testTag("home_today_present_chip")
                )
            }
        }

        // 2. Room-Backed Summary Dashboard Cards (Active Projects, Total Workers, Current Site Expenditure)
        item(key = "home_summary_cards") {
            if (uiState.isLoading) {
                DashboardMetricsSkeleton()
            } else {
                SummaryDashboardCards(
                    summary = uiState.dashboardSummary,
                    useEnglish = useEnglish,
                    useEnglishNums = useEnglishNums,
                    onActiveProjectsClick = onNavigateToProjects,
                    onTotalWorkersClick = onNavigateToWorkers,
                    onExpenditureClick = onNavigateToBills
                )
            }
        }

        // 3. Quick Actions Panel (PRD 6.2, 7.1)
        item(key = "home_quick_actions") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QuickActionButton(
                        icon = Icons.Default.AddBusiness,
                        label = if (useEnglish) "New Project" else "নতুন প্রজেক্ট",
                        color = Color(0xFF2563EB),
                        onClick = onNavigateToNewProject,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Default.PersonAdd,
                        label = if (useEnglish) "New Worker" else "নতুন শ্রমিক",
                        color = Color(0xFF0D9488),
                        onClick = onNavigateToNewWorker,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Default.VerifiedUser,
                        label = if (useEnglish) "Approvals" else "এন্ট্রি অনুমোদন",
                        color = Color(0xFFEA580C),
                        badgeCount = totalPendingAlerts,
                        onClick = onNavigateToApprovals,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        icon = Icons.Default.ReceiptLong,
                        label = if (useEnglish) "Ledgers" else "বিল খতিয়ান",
                        color = Color(0xFF7C3AED),
                        onClick = onNavigateToBills,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Alert Banner (if pending approvals)
        if (totalPendingAlerts > 0) {
            item {
                AnimatedElevatedCard(
                    onClick = onNavigateToApprovals,
                    containerColor = StatusWarningBg,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_alert_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(StatusWarning),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationImportant,
                                contentDescription = "সতর্কতা",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (useEnglish) "$totalPendingAlerts Items Awaiting Approval" else "${BanglaFormatter.toBanglaDigits(totalPendingAlerts, useEnglishNums)} টি এন্ট্রি আপনার অনুমোদনের অপেক্ষায়",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF92400E),
                                fontSize = 14.sp
                            )
                            Text(
                                text = if (useEnglish) "Geofence deviations, backdated entries & site expenses require review."
                                else "সাইটের বাইরের হাজিরা, ব্যাকডেটেড এন্ট্রি ও সাইট খরচ পর্যালোচনা করুন।",
                                fontSize = 12.sp,
                                color = Color(0xFF78350F)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "যাও",
                            tint = StatusWarning
                        )
                    }
                }
            }
        }

        // 5. Ongoing Projects Header & List
        item(key = "home_ongoing_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (useEnglish) "Ongoing Sites" else "চলমান প্রজেক্টসমূহ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onNavigateToProjects) {
                    Text(
                        text = if (useEnglish) "View All →" else "সব দেখুন →",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (uiState.isLoading || uiState.isProjectsLoading) {
            items(2) {
                ProjectCardSkeleton()
            }
        } else if (activeProjects.isEmpty()) {
            item(key = "home_empty_projects") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Construction,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (useEnglish) "No ongoing projects" else "বর্তমানে কোনো চলমান প্রজেক্ট নেই",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onNavigateToNewProject) {
                            Text(if (useEnglish) "Create First Project" else "প্রথম প্রজেক্ট তৈরি করুন")
                        }
                    }
                }
            }
        } else {
            items(activeProjects.take(3), key = { it.id }) { project ->
                val client = clientsById[project.clientId]
                AnimatedElevatedCard(
                    onClick = onNavigateToProjects,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_active_project_${project.id}")
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = project.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusChip(
                                text = project.type.banglaLabel,
                                backgroundColor = StatusInfoBg,
                                textColor = StatusInfo
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${if (useEnglish) "Client: " else "ক্লায়েন্ট: "}${client?.name ?: "অজানা"}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = project.siteAddress,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 6. Recent Daily Work Logs
        item(key = "home_today_logs_header") {
            Text(
                text = if (useEnglish) "Latest Site Work Logs" else "সাম্প্রতিক কাজের এন্ট্রি",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (latestEntries.isEmpty()) {
            item(key = "home_empty_today_logs") {
                Text(
                    text = if (useEnglish) "No logs submitted yet" else "এখনও কোনো এন্ট্রি জমা পড়েনি",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        } else {
            items(latestEntries, key = { it.id }) { entry ->
                val project = projectsById[entry.projectId]
                val sup = workersById[entry.supervisorId]

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project?.name ?: "প্রজেক্ট",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${if (useEnglish) "Supervisor: " else "তত্ত্বাবধায়ক: "}${sup?.name ?: "সুপারভাইজার"}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.note.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = entry.note,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        StatusChip(
                            text = entry.status.banglaLabel,
                            backgroundColor = when (entry.status) {
                                DailyEntryStatus.APPROVED -> StatusSuccessBg
                                DailyEntryStatus.SUBMITTED -> StatusWarningBg
                                DailyEntryStatus.HANDOVER_NEEDED -> StatusUrgentBg
                                DailyEntryStatus.OPEN -> StatusInfoBg
                            },
                            textColor = when (entry.status) {
                                DailyEntryStatus.APPROVED -> StatusSuccess
                                DailyEntryStatus.SUBMITTED -> StatusWarning
                                DailyEntryStatus.HANDOVER_NEEDED -> StatusUrgent
                                DailyEntryStatus.OPEN -> StatusInfo
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag("quick_action_${label}")
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(25.dp)
                )
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDC2626)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}
