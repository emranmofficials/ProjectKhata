package com.example.ui.screens.supervisor

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import com.example.data.model.*
import com.example.data.repository.ProjectKhataRepository
import com.example.ui.components.AnimatedElevatedCard
import com.example.ui.components.StatusChip
import com.example.ui.screens.profile.ChangePasswordModal
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.screens.profile.WorkerOrSupervisorDetailedProfileScreen
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveUniqueCode
import java.util.Calendar

private val SupervisorBrand = AppRole.SUPERVISOR.accentColor

@Composable
fun SupervisorHomeScreen(
    uiState: UiState,
    supervisor: WorkerEntity?,
    onGoToAttendance: (String?) -> Unit,
    onGoToExpenses: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.SUPERVISOR.adaptiveAccent()

    val assignedProjects = remember(uiState.projects, supervisor) {
        val ids = supervisor?.assignedProjectIds?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        if (ids.isEmpty()) uiState.projects.filter { it.status == ProjectStatus.ACTIVE }
        else uiState.projects.filter { it.id in ids }
    }
    val myEntries = remember(uiState.dailyEntries, supervisor) {
        if (supervisor == null) emptyList()
        else uiState.dailyEntries.filter { it.supervisorId == supervisor.id }
    }
    val myPendingExpenses = remember(uiState.siteExpenses, supervisor) {
        if (supervisor == null) 0
        else uiState.siteExpenses.count { it.supervisorId == supervisor.id && it.status == ApprovalStatus.PENDING }
    }
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("supervisor_home_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
    ) {
        // Teal Hero Summary Card with subtle architectural grid
        item(key = "sup_hero") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F766E), Color(0xFF115E59), Color(0xFF0B3B39))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val step = 36.dp.toPx()
                        for (x in 0..(size.width / step).toInt()) {
                            drawLine(Color.White.copy(alpha = 0.04f), Offset(x * step, 0f), Offset(x * step, size.height), 1f)
                        }
                        for (y in 0..(size.height / step).toInt()) {
                            drawLine(Color.White.copy(alpha = 0.04f), Offset(0f, y * step), Offset(size.width, y * step), 1f)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${BanglaFormatter.getGreeting(useEnglish)}, ${supervisor?.name ?: "সুপারভাইজার"}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (useEnglish) "Field Supervisor Command Center" else "ফিল্ড সুপারভাইজার সাইট ড্যাশবোর্ড",
                                    color = Color(0xFFCCFBF1),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = if (useEnglish) "Supervisor" else "সুপারভাইজার",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                supervisor?.let { sup ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = sup.effectiveUniqueCode(),
                                            color = Color(0xFFCCFBF1),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SupervisorStatPill(
                                label = if (useEnglish) "Assigned Sites" else "নির্ধারিত সাইট",
                                value = BanglaFormatter.toBanglaDigits(assignedProjects.size, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                            SupervisorStatPill(
                                label = if (useEnglish) "Logs Sent" else "জমাকৃত এন্ট্রি",
                                value = BanglaFormatter.toBanglaDigits(myEntries.size, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                            SupervisorStatPill(
                                label = if (useEnglish) "Pending Bills" else "অপেক্ষমাণ খরচ",
                                value = BanglaFormatter.toBanglaDigits(myPendingExpenses, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Primary Field Actions
        item(key = "sup_quick_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onGoToAttendance(assignedProjects.firstOrNull()?.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = SupervisorBrand, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("sup_action_take_attendance")
                ) {
                    Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useEnglish) "Take Attendance" else "হাজিরা নিন",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onGoToExpenses,
                    border = BorderStroke(1.2.dp, accent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("sup_action_add_expense")
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useEnglish) "Site Expense" else "সাইট খরচ",
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Assigned Sites Section
        item(key = "sup_sites_header") {
            Text(
                text = if (useEnglish) "My Assigned Construction Sites" else "আমার দায়িত্বপ্রাপ্ত সাইটসমূহ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (assignedProjects.isEmpty()) {
            item(key = "sup_sites_empty") {
                RoleEmptyStateCard(
                    icon = Icons.Default.Apartment,
                    title = if (useEnglish) "No Assigned Sites" else "কোনো সাইট অ্যাসাইন করা হয়নি",
                    subtitle = if (useEnglish) "Ask your contractor to assign you to an active project." else "ঠিকাদার আপনাকে প্রজেক্টে অ্যাসাইন করলে এখানে দেখাবে।",
                    accent = accent
                )
            }
        } else {
            items(assignedProjects, key = { it.id }) { project ->
                AnimatedElevatedCard(
                    onClick = { onGoToAttendance(project.id) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                text = project.status.banglaLabel,
                                backgroundColor = when (project.status) {
                                    ProjectStatus.ACTIVE -> StatusSuccessBg
                                    ProjectStatus.PLANNING -> StatusInfoBg
                                    ProjectStatus.PAUSED -> StatusWarningBg
                                    ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                textColor = when (project.status) {
                                    ProjectStatus.ACTIVE -> StatusSuccess
                                    ProjectStatus.PLANNING -> StatusInfo
                                    ProjectStatus.PAUSED -> StatusWarning
                                    ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        UniqueIdBadge(
                            code = project.effectiveUniqueCode(),
                            compact = true,
                            accentColor = accent,
                            useEnglish = useEnglish
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                            Text(
                                text = project.siteAddress,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (useEnglish) "Geofence" else "জিও-ফেন্স"}: ${BanglaFormatter.toBanglaDigits(project.geofenceRadiusMeters, useEnglishNums)} মিটার",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                            Text(
                                text = if (useEnglish) "Mark Attendance →" else "হাজিরা নিন →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent
                            )
                        }
                    }
                }
            }
        }

        // Recent Daily Submissions
        item(key = "sup_logs_header") {
            Text(
                text = if (useEnglish) "Recent Daily Work Logs" else "সাম্প্রতিক দৈনিক এন্ট্রি",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (myEntries.isEmpty()) {
            item(key = "sup_logs_empty") {
                RoleEmptyStateCard(
                    icon = Icons.Default.FactCheck,
                    title = if (useEnglish) "No Daily Entries Yet" else "এখনো কোনো দৈনিক এন্ট্রি নেই",
                    subtitle = if (useEnglish) "Submit today's worker attendance to start logging." else "আজকের হাজিরা জমা দিলে এখানে রেকর্ড দেখাবে।",
                    accent = accent
                )
            }
        } else {
            items(myEntries.take(5), key = { it.id }) { entry ->
                val projName = projectsById[entry.projectId]?.name ?: "প্রজেক্ট"
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = projName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BanglaFormatter.formatBanglaDate(entry.entryDate, useEnglishNums),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.note.isNotBlank()) {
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
private fun SupervisorStatPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(text = value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, maxLines = 1)
            Text(
                text = label,
                color = Color(0xFFCCFBF1),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SupervisorAttendanceScreen(
    uiState: UiState,
    supervisor: WorkerEntity?,
    viewModel: ContractorViewModel,
    preselectedProjectId: String? = null,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.SUPERVISOR.adaptiveAccent()

    val assignedProjects = remember(uiState.projects, supervisor) {
        val ids = supervisor?.assignedProjectIds?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        if (ids.isEmpty()) uiState.projects.filter { it.status == ProjectStatus.ACTIVE }
        else uiState.projects.filter { it.id in ids }
    }
    val activeLaborers = remember(uiState.workers) {
        uiState.workers.filter { !it.isSupervisor && it.isActive }
    }
    val designationsById = remember(uiState.designations) { uiState.designations.associateBy { it.id } }

    var selectedProjectId by rememberSaveable(assignedProjects) {
        mutableStateOf(
            preselectedProjectId?.takeIf { pid -> assignedProjects.any { it.id == pid } }
                ?: assignedProjects.firstOrNull()?.id
                ?: ""
        )
    }
    LaunchedEffect(preselectedProjectId) {
        if (!preselectedProjectId.isNullOrBlank() && assignedProjects.any { it.id == preselectedProjectId }) {
            selectedProjectId = preselectedProjectId
        }
    }

    var entryDate by rememberSaveable { mutableStateOf(BanglaFormatter.todayIsoDate()) }
    var workNote by rememberSaveable { mutableStateOf("") }
    var backdatedReason by rememberSaveable { mutableStateOf("") }
    var isWithinGeofence by rememberSaveable { mutableStateOf(true) }

    val backdatedDays = remember(entryDate) { BanglaFormatter.computeBackdatedDays(entryDate) }
    val isBackdated = backdatedDays > 0

    val workerStatusMap = remember { mutableStateMapOf<String, AttendanceStatus>() }
    val workerOtMap = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(activeLaborers) {
        activeLaborers.forEach { worker ->
            if (!workerStatusMap.containsKey(worker.id)) {
                workerStatusMap[worker.id] = AttendanceStatus.PRESENT
            }
            if (!workerOtMap.containsKey(worker.id)) {
                workerOtMap[worker.id] = 0
            }
        }
    }

    // Live summary calculation
    val presentCount = activeLaborers.count { (workerStatusMap[it.id] ?: AttendanceStatus.PRESENT) == AttendanceStatus.PRESENT }
    val halfDayCount = activeLaborers.count { workerStatusMap[it.id] == AttendanceStatus.HALF_DAY }
    val absentCount = activeLaborers.count { workerStatusMap[it.id] == AttendanceStatus.ABSENT }
    val estimatedDailyWage = activeLaborers.sumOf { w ->
        val d = designationsById[w.designationId]
        val daily = w.effectiveDailyWage(d)
        val otRate = w.effectiveOvertimeRate(d)
        val st = workerStatusMap[w.id] ?: AttendanceStatus.PRESENT
        val ot = if (st == AttendanceStatus.ABSENT) 0 else (workerOtMap[w.id] ?: 0)
        val base = when (st) {
            AttendanceStatus.PRESENT -> daily
            AttendanceStatus.HALF_DAY -> daily * 0.5
            AttendanceStatus.ABSENT -> 0.0
        }
        base + (ot * otRate)
    }

    fun openDatePicker() {
        val parts = entryDate.split("-")
        val cal = Calendar.getInstance()
        val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
        val m = (parts.getOrNull(1)?.toIntOrNull()?.minus(1)) ?: cal.get(Calendar.MONTH)
        val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, year, month, day ->
            entryDate = String.format("%04d-%02d-%02d", year, month + 1, day)
        }, y, m, d).show()
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("supervisor_attendance_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        item(key = "sup_att_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useEnglish) "Daily Site Attendance" else "দৈনিক সাইট হাজিরা গ্রহণ",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (useEnglish) "Mark worker attendance, overtime & GPS status" else "প্রজেক্ট নির্বাচন করে শ্রমিকদের উপস্থিতি ও ওভারটাইম জমা দিন",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = {
                        activeLaborers.forEach { w ->
                            workerStatusMap[w.id] = AttendanceStatus.PRESENT
                        }
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (useEnglish) "All Present" else "সবাই উপস্থিত",
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Live Attendance Summary Strip
        item(key = "sup_att_live_strip") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AppRole.SUPERVISOR.adaptiveContainer(),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "উপস্থিত ${BanglaFormatter.toBanglaDigits(presentCount, useEnglishNums)} • অর্ধ ${BanglaFormatter.toBanglaDigits(halfDayCount, useEnglishNums)} • অনুপ. ${BanglaFormatter.toBanglaDigits(absentCount, useEnglishNums)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = BanglaFormatter.formatTaka(estimatedDailyWage, useEnglishNums),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accent
                    )
                }
            }
        }

        // Project Selector Chips
        item(key = "sup_att_project_picker") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (useEnglish) "Select Site *" else "সাইট নির্বাচন করুন *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (assignedProjects.isEmpty()) {
                    Text(
                        text = if (useEnglish) "No active sites available" else "কোনো সক্রিয় সাইট পাওয়া যায়নি",
                        fontSize = 12.sp,
                        color = StatusUrgent
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        assignedProjects.forEach { proj ->
                            FilterChip(
                                selected = selectedProjectId == proj.id,
                                onClick = { selectedProjectId = proj.id },
                                label = { Text(proj.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = accent.copy(alpha = 0.18f),
                                    selectedLabelColor = accent
                                )
                            )
                        }
                    }
                }
            }
        }

        // Date Picker & Geofence Verification Card
        item(key = "sup_att_meta") {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = BanglaFormatter.formatBanglaDate(entryDate, useEnglishNums),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (useEnglish) "Attendance Date" else "হাজিরার তারিখ") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = accent) },
                        trailingIcon = {
                            IconButton(
                                onClick = { openDatePicker() },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.EditCalendar, contentDescription = "তারিখ নির্বাচন", tint = accent)
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openDatePicker() }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (useEnglish) "GPS Inside Geofence" else "জিপিএস সাইটের সীমার ভেতরে",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isWithinGeofence) "সঠিক লোকেশন (সরাসরি অনুমোদিত হবে)"
                                else "সাইটের বাইরে (ঠিকাদারের অনুমোদন লাগবে)",
                                fontSize = 11.sp,
                                color = if (isWithinGeofence) StatusSuccess else StatusWarning
                            )
                        }
                        Switch(
                            checked = isWithinGeofence,
                            onCheckedChange = { isWithinGeofence = it }
                        )
                    }
                    OutlinedTextField(
                        value = workNote,
                        onValueChange = { workNote = it },
                        label = { Text(if (useEnglish) "Daily Work Summary Note" else "আজকের কাজের সংক্ষিপ্ত বিবরণ") },
                        placeholder = { Text("যেমন: ২য় তলার ছাদ ঢালাই ও রড বাঁধাই কাজ সম্পন্ন") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isBackdated) {
                        StatusChip(
                            text = if (useEnglish) {
                                "Backdated ($backdatedDays days earlier) — Contractor approval required"
                            } else {
                                "${BanglaFormatter.toBanglaDigits(backdatedDays, useEnglishNums)} দিন পূর্বের ব্যাকডেটেড এন্ট্রি — ঠিকাদারের অনুমোদন লাগবে"
                            },
                            backgroundColor = StatusWarningBg,
                            textColor = StatusWarning,
                            modifier = Modifier.testTag("sup_backdated_warning_chip")
                        )
                        OutlinedTextField(
                            value = backdatedReason,
                            onValueChange = { backdatedReason = it },
                            label = { Text(if (useEnglish) "Reason for Backdated Entry *" else "ব্যাকডেটেড এন্ট্রির কারণ *") },
                            placeholder = {
                                Text(
                                    if (useEnglish) "e.g., Network issue on site yesterday"
                                    else "যেমন: গতকাল সাইটে নেটওয়ার্ক না থাকায় আজ জমা দেওয়া হচ্ছে"
                                )
                            },
                            singleLine = true,
                            isError = backdatedReason.trim().length < 3,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sup_backdated_reason_input")
                        )
                    }
                }
            }
        }

        if (activeLaborers.isEmpty()) {
            item(key = "sup_att_no_workers") {
                RoleEmptyStateCard(
                    icon = Icons.Default.Groups,
                    title = if (useEnglish) "No Active Workers" else "কোনো সক্রিয় শ্রমিক নেই",
                    subtitle = if (useEnglish) "Workers added by the contractor will appear here." else "ঠিকাদার সক্রিয় শ্রমিক যুক্ত করলে এখানে তালিকা আসবে।",
                    accent = accent
                )
            }
        } else {
            // Worker Attendance Marking Cards
            items(activeLaborers, key = { it.id }) { worker ->
                val currentStatus = workerStatusMap[worker.id] ?: AttendanceStatus.PRESENT
                val otHours = workerOtMap[worker.id] ?: 0
                val desig = designationsById[worker.designationId]

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = worker.name,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${desig?.nameBengali ?: "শ্রমিক"} • ৳ ${BanglaFormatter.toBanglaDigits(worker.effectiveDailyWage(desig).toInt(), useEnglishNums)}/দিন",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (currentStatus != AttendanceStatus.ABSENT) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("OT", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    IconButton(
                                        onClick = { if (otHours > 0) workerOtMap[worker.id] = otHours - 1 },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "ওভারটাইম কমান", modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "${BanglaFormatter.toBanglaDigits(otHours, useEnglishNums)}ঘ",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = accent
                                    )
                                    IconButton(
                                        onClick = { if (otHours < 8) workerOtMap[worker.id] = otHours + 1 },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Default.AddCircleOutline, contentDescription = "ওভারটাইম বাড়ান", tint = accent, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AttendanceStatus.entries.forEach { st ->
                                val selected = currentStatus == st
                                val chipBg = when (st) {
                                    AttendanceStatus.PRESENT -> StatusSuccessBg
                                    AttendanceStatus.HALF_DAY -> StatusWarningBg
                                    AttendanceStatus.ABSENT -> StatusUrgentBg
                                }
                                val chipFg = when (st) {
                                    AttendanceStatus.PRESENT -> StatusSuccess
                                    AttendanceStatus.HALF_DAY -> StatusWarning
                                    AttendanceStatus.ABSENT -> StatusUrgent
                                }
                                FilterChip(
                                    selected = selected,
                                    onClick = { workerStatusMap[worker.id] = st },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = chipBg,
                                        selectedLabelColor = chipFg
                                    ),
                                    label = {
                                        Text(
                                            text = st.banglaLabel,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Submit Button
        item(key = "sup_att_submit") {
            Button(
                onClick = {
                    val projId = selectedProjectId.ifBlank { assignedProjects.firstOrNull()?.id ?: return@Button }
                    val supId = supervisor?.id ?: return@Button
                    val marks = activeLaborers.map { w ->
                        Triple(w.id, workerStatusMap[w.id] ?: AttendanceStatus.PRESENT, (workerOtMap[w.id] ?: 0).toDouble())
                    }
                    viewModel.submitSupervisorDailyAttendance(
                        projectId = projId,
                        supervisorId = supId,
                        entryDate = entryDate.ifBlank { BanglaFormatter.todayIsoDate() },
                        note = workNote,
                        isWithinGeofence = isWithinGeofence,
                        workerMarks = marks,
                        backdatedReason = backdatedReason,
                        onSuccess = {
                            workNote = ""
                            backdatedReason = ""
                        }
                    )
                },
                enabled = selectedProjectId.isNotBlank() &&
                    activeLaborers.isNotEmpty() &&
                    supervisor != null &&
                    (!isBackdated || backdatedReason.trim().length >= 3),
                colors = ButtonDefaults.buttonColors(containerColor = SupervisorBrand, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("sup_submit_attendance_button")
            ) {
                Icon(Icons.Default.CloudDone, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        isBackdated && useEnglish -> "Submit Backdated Attendance"
                        isBackdated -> "ব্যাকডেটেড হাজিরা অনুমোদনের জন্য জমা দিন"
                        useEnglish -> "Submit Daily Attendance"
                        else -> "আজকের হাজিরা সংরক্ষণ ও জমা দিন"
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
fun SupervisorExpensesScreen(
    uiState: UiState,
    supervisor: WorkerEntity?,
    viewModel: ContractorViewModel,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.SUPERVISOR.adaptiveAccent()
    var showAddExpenseDialog by rememberSaveable { mutableStateOf(false) }
    var statusFilterName by rememberSaveable { mutableStateOf<String?>(null) }
    var previewVoucher by remember { mutableStateOf<Pair<String, String>?>(null) }
    val statusFilter = statusFilterName?.let { n -> ApprovalStatus.entries.find { it.name == n } }

    val assignedProjects = remember(uiState.projects, supervisor) {
        val ids = supervisor?.assignedProjectIds?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        if (ids.isEmpty()) uiState.projects else uiState.projects.filter { it.id in ids }
    }
    val myExpenses = remember(uiState.siteExpenses, supervisor) {
        if (supervisor == null) uiState.siteExpenses
        else uiState.siteExpenses.filter { it.supervisorId == supervisor.id }
    }
    val filteredExpenses = remember(myExpenses, statusFilter) {
        if (statusFilter == null) myExpenses else myExpenses.filter { it.status == statusFilter }
    }
    val totalClaimed = remember(myExpenses) { myExpenses.sumOf { it.amount } }
    val approvedTotal = remember(myExpenses) { myExpenses.filter { it.status == ApprovalStatus.APPROVED }.sumOf { it.amount } }
    val pendingTotal = remember(myExpenses) { myExpenses.filter { it.status == ApprovalStatus.PENDING }.sumOf { it.amount } }
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddExpenseDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (useEnglish) "Add Expense" else "নতুন খরচ জমা") },
                containerColor = SupervisorBrand,
                contentColor = Color.White,
                modifier = Modifier.testTag("sup_add_expense_fab")
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 16.dp)
                .testTag("supervisor_expenses_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
        ) {
            item(key = "sup_exp_title") {
                Text(
                    text = if (useEnglish) "Site Expense Claims" else "সাইট খরচের তালিকা ও স্ট্যাটাস",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Summary Strip
            item(key = "sup_exp_summary") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (useEnglish) "Total Claims" else "মোট জমা", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(BanglaFormatter.formatTaka(totalClaimed, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(if (useEnglish) "Approved" else "অনুমোদিত", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(BanglaFormatter.formatTaka(approvedTotal, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = StatusSuccess, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text(if (useEnglish) "Pending" else "অপেক্ষমাণ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(BanglaFormatter.formatTaka(pendingTotal, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = StatusWarning, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // Filter Chips
            item(key = "sup_exp_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilterName = null },
                        label = { Text(if (useEnglish) "All" else "সব (${BanglaFormatter.toBanglaDigits(myExpenses.size, useEnglishNums)})") }
                    )
                    ApprovalStatus.entries.forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilterName = st.name },
                            label = { Text(st.banglaLabel) }
                        )
                    }
                }
            }

            if (filteredExpenses.isEmpty()) {
                item(key = "sup_exp_empty") {
                    RoleEmptyStateCard(
                        icon = Icons.Default.ReceiptLong,
                        title = if (useEnglish) "No Expense Claims Found" else "কোনো সাইট খরচ পাওয়া যায়নি",
                        subtitle = if (useEnglish) "Tap 'Add Expense' below to submit transport, tea, or tool bills." else "পরিবহন, চা-নাস্তা বা টুলসের বিল জমা দিতে নিচের বাটনে ট্যাপ করুন।",
                        accent = accent
                    )
                }
            } else {
                items(filteredExpenses, key = { it.id }) { exp ->
                    val projName = projectsById[exp.projectId]?.name ?: "প্রজেক্ট"
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = exp.expenseCategory,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = BanglaFormatter.formatTaka(exp.amount, useEnglishNums),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = accent
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$projName • ${BanglaFormatter.formatBanglaDate(exp.date, useEnglishNums)}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusChip(
                                    text = exp.status.banglaLabel,
                                    backgroundColor = when (exp.status) {
                                        ApprovalStatus.APPROVED -> StatusSuccessBg
                                        ApprovalStatus.PENDING -> StatusWarningBg
                                        ApprovalStatus.REJECTED -> StatusUrgentBg
                                    },
                                    textColor = when (exp.status) {
                                        ApprovalStatus.APPROVED -> StatusSuccess
                                        ApprovalStatus.PENDING -> StatusWarning
                                        ApprovalStatus.REJECTED -> StatusUrgent
                                    }
                                )
                            }
                            if (exp.note.isNotBlank()) {
                                Text(text = exp.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (exp.voucherPhotoUrl.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StatusSuccessBg,
                                    modifier = Modifier.clickable {
                                        previewVoucher = exp.voucherPhotoUrl to exp.expenseCategory
                                    }
                                ) {
                                    Text(
                                        text = if (useEnglish) "View Voucher Photo ✓" else "ভাউচার ছবি দেখুন ✓",
                                        fontSize = 11.sp,
                                        color = StatusSuccess,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            if (exp.status == ApprovalStatus.REJECTED && exp.rejectionReason.isNotBlank()) {
                                Text(
                                    text = "প্রত্যাখ্যানের কারণ: ${exp.rejectionReason}",
                                    fontSize = 11.sp,
                                    color = StatusUrgent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewVoucher?.let { (photoPath, title) ->
        com.example.util.VoucherPhotoViewerDialog(
            photoPathOrUri = photoPath,
            title = title,
            useEnglish = useEnglish,
            onDismiss = { previewVoucher = null }
        )
    }

    if (showAddExpenseDialog && supervisor != null) {
        var selectedProjId by remember { mutableStateOf(assignedProjects.firstOrNull()?.id ?: "") }
        var category by remember { mutableStateOf("পরিবহন ও ভাড়া") }
        var amountText by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(BanglaFormatter.todayIsoDate()) }
        var note by remember { mutableStateOf("") }
        var voucherPhotoUrl by remember { mutableStateOf("") }
        val expensePhotoLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                voucherPhotoUrl = com.example.util.VoucherPhotoStorage.persistVoucherPhoto(context, uri)
            }
        }
        val presets = listOf("পরিবহন ও ভাড়া", "চা-নাস্তা", "টুলস ও যন্ত্রপাতি", "বিদ্যুৎ/পানি বিল")
        val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
        val isFormValid = selectedProjId.isNotBlank() && category.isNotBlank() && parsedAmount > 0.0

        AlertDialog(
            onDismissRequest = { showAddExpenseDialog = false },
            title = { Text(if (useEnglish) "Submit Site Expense" else "নতুন সাইট খরচ জমা দিন", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(if (useEnglish) "Select Site *" else "সাইট নির্বাচন করুন *", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        assignedProjects.forEach { p ->
                            FilterChip(
                                selected = selectedProjId == p.id,
                                onClick = { selectedProjId = p.id },
                                label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            FilterChip(
                                selected = category == preset,
                                onClick = { category = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("খরচের খাত *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it },
                        label = { Text("পরিমাণ (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = amountText.isNotEmpty() && parsedAmount <= 0.0,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = BanglaFormatter.formatBanglaDate(date, useEnglishNums),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("খরচের তারিখ") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    DatePickerDialog(context, { _, y, m, d ->
                                        date = String.format("%04d-%02d-%02d", y, m + 1, d)
                                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                                }
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("বিবরণ / ভাউচার নোট") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                expensePhotoLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (voucherPhotoUrl.isBlank()) {
                                    if (useEnglish) "Attach Voucher Photo" else "ভাউচার ছবি যুক্ত করুন"
                                } else {
                                    if (useEnglish) "Voucher Attached ✓" else "ভাউচার সংযুক্ত ✓"
                                },
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (voucherPhotoUrl.isNotBlank()) {
                            IconButton(onClick = { voucherPhotoUrl = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove photo")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitSupervisorSiteExpense(
                            projectId = selectedProjId,
                            supervisorId = supervisor.id,
                            category = category,
                            amount = parsedAmount,
                            date = date,
                            note = note,
                            voucherPhotoUrl = voucherPhotoUrl,
                            onSuccess = { showAddExpenseDialog = false }
                        )
                    },
                    enabled = isFormValid,
                    colors = ButtonDefaults.buttonColors(containerColor = SupervisorBrand, contentColor = Color.White)
                ) {
                    Text(if (useEnglish) "Submit" else "জমা দিন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddExpenseDialog = false }) { Text(if (useEnglish) "Cancel" else "বাতিল") }
            }
        )
    }
}

@Composable
fun SupervisorProfileScreen(
    uiState: UiState,
    supervisor: WorkerEntity?,
    viewModel: ContractorViewModel,
    onOpenRoleSwitcher: () -> Unit,
    onOpenOrganizationProfile: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val supervisors = remember(uiState.workers) { uiState.workers.filter { it.isSupervisor } }
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.SUPERVISOR.adaptiveAccent()
    val assignedProjects = remember(uiState.projects, supervisor) {
        val ids = supervisor?.assignedProjectIds?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() }.orEmpty()
        uiState.projects.filter { it.id in ids }
    }
    val assignedCount = assignedProjects.size
    var showDetailedProfile by rememberSaveable { mutableStateOf(false) }

    val memberDetails = remember(
        supervisor,
        uiState.designations,
        uiState.projects,
        uiState.attendances,
        uiState.payments,
        uiState.paymentAllocations
    ) {
        supervisor?.let {
            ProjectKhataRepository.buildMemberDetails(
                worker = it,
                designations = uiState.designations,
                projects = uiState.projects,
                attendances = uiState.attendances,
                payments = uiState.payments,
                allocations = uiState.paymentAllocations
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("supervisor_profile_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WorkerProfileAvatar(
                            name = supervisor?.name ?: "সু",
                            photoPathOrUri = supervisor?.profilePhotoUrl,
                            size = 58.dp,
                            backgroundColor = SupervisorBrand,
                            contentColor = Color.White,
                            fallbackTextSize = 22.sp,
                            modifier = Modifier.border(2.dp, accent, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = supervisor?.name ?: "সুপারভাইজার",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = supervisor?.mobile ?: "",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${uiState.organization?.name?.ifBlank { null } ?: "প্রজেক্ট খাতা"} • ${BanglaFormatter.toBanglaDigits(assignedCount, useEnglishNums)}টি সাইট",
                                fontSize = 12.sp,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            supervisor?.let { sup ->
                                UniqueIdBadge(
                                    code = sup.effectiveUniqueCode(),
                                    accentColor = accent,
                                    useEnglish = useEnglish
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (memberDetails != null) {
                            FilledTonalButton(
                                onClick = { showDetailedProfile = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("sup_detailed_profile_btn")
                            ) {
                                Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (useEnglish) "Full Profile" else "বিস্তারিত প্রোফাইল",
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Button(
                            onClick = onOpenOrganizationProfile,
                            colors = ButtonDefaults.buttonColors(containerColor = SupervisorBrand, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("sup_org_profile_btn")
                        ) {
                            Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (useEnglish) "Org Profile" else "প্রতিষ্ঠানের প্রোফাইল",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    uiState.organization?.contractorMobile?.takeIf { it.isNotBlank() }?.let { phone ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        OutlinedButton(
                            onClick = {
                                com.example.util.VoucherPhotoStorage.safeDialPhone(context, phone)
                            },
                            border = BorderStroke(1.dp, accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (useEnglish) "Call Contractor ($phone)" else "ঠিকাদারকে কল করুন ($phone)",
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        if (uiState.currentAccount?.role == AppRole.CONTRACTOR && supervisors.size > 1) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (useEnglish) "Switch Supervisor Account" else "অন্য সুপারভাইজার প্রোফাইল দেখুন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            supervisors.forEach { sup ->
                                FilterChip(
                                    selected = sup.id == supervisor?.id,
                                    onClick = { viewModel.setActiveSupervisor(sup.id) },
                                    label = { Text(sup.name) }
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            RoleDisplaySettingsCard(
                uiState = uiState,
                viewModel = viewModel,
                brandColor = SupervisorBrand,
                onOpenRoleSwitcher = onOpenRoleSwitcher
            )
        }
    }

    if (showDetailedProfile && memberDetails != null) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showDetailedProfile = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            WorkerOrSupervisorDetailedProfileScreen(
                uiState = uiState,
                member = memberDetails,
                assignedProjects = assignedProjects,
                accentColor = accent,
                onBack = { showDetailedProfile = false },
                onOpenOrganizationProfile = {
                    showDetailedProfile = false
                    onOpenOrganizationProfile()
                }
            )
        }
    }
}

@Composable
internal fun RoleEmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
internal fun RoleDisplaySettingsCard(
    uiState: UiState,
    viewModel: ContractorViewModel,
    brandColor: Color,
    onOpenRoleSwitcher: () -> Unit
) {
    val useEnglish = uiState.isEnglishLanguage
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showChangePasswordModal by remember { mutableStateOf(false) }
    val isContractor = uiState.currentAccount?.role == AppRole.CONTRACTOR

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (useEnglish) "Dark Mode" else "ডার্ক মোড", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (uiState.isDarkMode) (if (useEnglish) "Dark theme enabled" else "ডার্ক থিম চালু") else (if (useEnglish) "Light theme active" else "লাইট থিম চালু"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = uiState.isDarkMode, onCheckedChange = { viewModel.toggleDarkMode() })
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (useEnglish) "English Language" else "ইংরেজি ভাষা (English)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (useEnglish) "English UI labels" else "বাংলা (ডিফল্ট)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = uiState.isEnglishLanguage, onCheckedChange = { viewModel.toggleLanguage() })
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(if (useEnglish) "English Numerals" else "ইংরেজি সংখ্যা (1, 2, 3)", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (uiState.isEnglishNumerals) "1, 2, 3" else "বাংলা সংখ্যা (১, ২, ৩)",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = uiState.isEnglishNumerals, onCheckedChange = { viewModel.toggleNumerals() })
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if (!isContractor && uiState.currentAccount != null) {
                OutlinedButton(
                    onClick = { showChangePasswordModal = true },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, brandColor.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = brandColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("portal_change_password_button")
                ) {
                    Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Change Password" else "পাসওয়ার্ড পরিবর্তন করুন",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (isContractor) {
                Button(
                    onClick = onOpenRoleSwitcher,
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("portal_role_switcher_button")
                ) {
                    Icon(Icons.Default.SwitchAccount, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Switch App Role (4 Roles)" else "অন্য রোলে সুইচ করুন (৪টি ইন্টারফেস)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("portal_logout_button")
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (useEnglish) "Sign Out" else "লগআউট করুন",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showChangePasswordModal) {
        ChangePasswordModal(
            useEnglish = useEnglish,
            onDismiss = { showChangePasswordModal = false },
            onSubmit = { newPwd ->
                viewModel.changeAccountPassword(newPwd)
                showChangePasswordModal = false
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = { Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(if (useEnglish) "Sign Out?" else "লগআউট করবেন?") },
            text = {
                Text(
                    if (useEnglish) "You will return to the login screen. Your data stays safely stored."
                    else "আপনি লগইন স্ক্রিনে ফিরে যাবেন। আপনার সকল তথ্য নিরাপদ থাকবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(if (useEnglish) "Sign Out" else "হ্যাঁ, লগআউট")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(if (useEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }
}
