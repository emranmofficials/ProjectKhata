package com.example.ui.screens.worker

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.border
import com.example.data.model.*
import com.example.data.repository.ProjectKhataRepository
import com.example.ui.components.StatusChip
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.screens.profile.WorkerOrSupervisorDetailedProfileScreen
import com.example.ui.screens.supervisor.RoleDisplaySettingsCard
import com.example.ui.screens.supervisor.RoleEmptyStateCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveUniqueCode

private val WorkerBrand = AppRole.WORKER.accentColor

@Composable
fun WorkerHomeScreen(
    uiState: UiState,
    worker: WorkerEntity?,
    onGoToAttendance: () -> Unit,
    onGoToWages: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.WORKER.adaptiveAccent()

    val details = remember(worker, uiState.designations, uiState.projects, uiState.attendances, uiState.payments, uiState.paymentAllocations) {
        worker?.let {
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

    val earned = details?.totalEarnedWage ?: 0.0
    val paid = details?.totalPaidWage ?: 0.0
    val paidRatio = if (earned > 0.0) (paid / earned).toFloat().coerceIn(0f, 1f) else 0f
    val paidPercent = (paidRatio * 100).toInt()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("worker_home_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
    ) {
        // Emerald Green Financial Hero Card with subtle architectural grid + settlement progress
        item(key = "wrk_hero") {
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
                                listOf(Color(0xFF15803D), Color(0xFF166534), Color(0xFF103F24))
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

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${BanglaFormatter.getGreeting(useEnglish)}, ${details?.name ?: "শ্রমিক"}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = details?.designationName ?: "সাধারণ শ্রমিক",
                                    color = Color(0xFFDCFCE7),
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
                                        text = if (details?.isActive != false) (if (useEnglish) "Active" else "সক্রিয়") else (if (useEnglish) "Inactive" else "নিষ্ক্রিয়"),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                details?.let { d ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = d.effectiveUniqueCode(),
                                            color = Color(0xFFDCFCE7),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column {
                            Text(
                                text = if (useEnglish) "Remaining Due Balance" else "বকেয়া মজুরি পাওনা",
                                color = Color(0xFFBBF7D0),
                                fontSize = 12.sp
                            )
                            Text(
                                text = BanglaFormatter.formatTaka(details?.remainingDueWage ?: 0.0, useEnglishNums),
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        // Settlement Progress Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (useEnglish) "Wage Settled" else "মজুরি পরিশোধের হার",
                                    color = Color(0xFFDCFCE7),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "${BanglaFormatter.toBanglaDigits(paidPercent, useEnglishNums)}%",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { paidRatio },
                                color = Color(0xFF86EFAC),
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WorkerBalancePill(
                                label = if (useEnglish) "Total Earned" else "মোট অর্জিত",
                                value = BanglaFormatter.formatTaka(earned, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                            WorkerBalancePill(
                                label = if (useEnglish) "Total Received" else "মোট প্রাপ্ত",
                                value = BanglaFormatter.formatTaka(paid, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Read-Only Wage Rate Strip
        item(key = "wrk_rates") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (useEnglish) "My Approved Wage Rates" else "আমার নির্ধারিত মজুরি হার",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (useEnglish) "Read-only" else "শুধু পঠনযোগ্য",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WageRateMini(
                            label = if (useEnglish) "Daily" else "দৈনিক",
                            value = BanglaFormatter.formatTaka(details?.dailyWage ?: 0.0, useEnglishNums),
                            color = accent,
                            modifier = Modifier.weight(1f)
                        )
                        WageRateMini(
                            label = if (useEnglish) "Half-Day" else "অর্ধদিবস",
                            value = BanglaFormatter.formatTaka(details?.halfDayWage ?: 0.0, useEnglishNums),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                            alignment = Alignment.CenterHorizontally
                        )
                        WageRateMini(
                            label = if (useEnglish) "OT / Hr" else "ওভারটাইম/ঘণ্টা",
                            value = BanglaFormatter.formatTaka(details?.overtimeRate ?: 0.0, useEnglishNums),
                            color = AppRole.SUPERVISOR.adaptiveAccent(),
                            modifier = Modifier.weight(1f),
                            alignment = Alignment.End
                        )
                    }
                }
            }
        }

        // Quick Actions
        item(key = "wrk_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGoToAttendance,
                    colors = ButtonDefaults.buttonColors(containerColor = WorkerBrand, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useEnglish) "Attendance" else "আমার হাজিরা",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onGoToWages,
                    border = BorderStroke(1.2.dp, accent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useEnglish) "Payments" else "পেমেন্ট খতিয়ান",
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Latest Attendance Preview
        item(key = "wrk_recent_att_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (useEnglish) "Recent Attendance" else "সর্বশেষ হাজিরার রেকর্ড",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onGoToAttendance, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (useEnglish) "See All →" else "সব দেখুন →", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }

        val recentAtts = details?.attendanceHistory?.take(4).orEmpty()
        if (recentAtts.isEmpty()) {
            item(key = "wrk_recent_att_empty") {
                RoleEmptyStateCard(
                    icon = Icons.Default.EventAvailable,
                    title = if (useEnglish) "No Attendance Yet" else "এখনো কোনো হাজিরা নেই",
                    subtitle = if (useEnglish) "Your supervisor's daily attendance records will appear here." else "সুপারভাইজার হাজিরা জমা দিলে আপনার দৈনিক রেকর্ড এখানে দেখাবে।",
                    accent = accent
                )
            }
        } else {
            items(recentAtts, key = { it.id }) { rec ->
                WorkerAttendanceCard(rec = rec, accent = accent, useEnglishNums = useEnglishNums)
            }
        }
    }
}

@Composable
private fun WorkerBalancePill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(text = label, color = Color(0xFFDCFCE7), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WageRateMini(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
    alignment: Alignment.Horizontal = Alignment.Start
) {
    Column(modifier = modifier, horizontalAlignment = alignment) {
        Text(text = label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(text = value, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WorkerAttendanceCard(rec: WorkerAttendanceRecord, accent: Color, useEnglishNums: Boolean) {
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
                        text = BanglaFormatter.formatBanglaDate(rec.date, useEnglishNums),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = rec.projectName,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = BanglaFormatter.formatTaka(rec.earnedWage, useEnglishNums),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = accent
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusChip(
                    text = rec.status.banglaLabel,
                    backgroundColor = when (rec.status) {
                        AttendanceStatus.PRESENT -> StatusSuccessBg
                        AttendanceStatus.HALF_DAY -> StatusWarningBg
                        AttendanceStatus.ABSENT -> StatusUrgentBg
                    },
                    textColor = when (rec.status) {
                        AttendanceStatus.PRESENT -> StatusSuccess
                        AttendanceStatus.HALF_DAY -> StatusWarning
                        AttendanceStatus.ABSENT -> StatusUrgent
                    }
                )
                if (rec.overtimeHours > 0) {
                    StatusChip(
                        text = "ওভারটাইম ${BanglaFormatter.toBanglaDigits(rec.overtimeHours.toInt(), useEnglishNums)} ঘণ্টা",
                        backgroundColor = StatusInfoBg,
                        textColor = StatusInfo
                    )
                }
                StatusChip(
                    text = rec.gpsStatus.banglaLabel,
                    backgroundColor = if (rec.gpsStatus == GpsStatus.ACCURATE) StatusSuccessBg else StatusWarningBg,
                    textColor = if (rec.gpsStatus == GpsStatus.ACCURATE) StatusSuccess else StatusWarning
                )
                StatusChip(
                    text = rec.approvalStatus.banglaLabel,
                    backgroundColor = when (rec.approvalStatus) {
                        ApprovalStatus.APPROVED -> StatusSuccessBg
                        ApprovalStatus.PENDING -> StatusWarningBg
                        ApprovalStatus.REJECTED -> StatusUrgentBg
                    },
                    textColor = when (rec.approvalStatus) {
                        ApprovalStatus.APPROVED -> StatusSuccess
                        ApprovalStatus.PENDING -> StatusWarning
                        ApprovalStatus.REJECTED -> StatusUrgent
                    }
                )
            }
        }
    }
}

@Composable
fun WorkerAttendanceScreen(
    uiState: UiState,
    worker: WorkerEntity?,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.WORKER.adaptiveAccent()
    // 0: All, 1: Present, 2: Half-Day, 3: Absent, 4: Overtime
    var selectedFilter by rememberSaveable { mutableStateOf(0) }

    val details = remember(worker, uiState.designations, uiState.projects, uiState.attendances, uiState.payments, uiState.paymentAllocations) {
        worker?.let {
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
    val allHistory = details?.attendanceHistory.orEmpty()
    val filteredHistory = remember(allHistory, selectedFilter) {
        when (selectedFilter) {
            1 -> allHistory.filter { it.status == AttendanceStatus.PRESENT }
            2 -> allHistory.filter { it.status == AttendanceStatus.HALF_DAY }
            3 -> allHistory.filter { it.status == AttendanceStatus.ABSENT }
            4 -> allHistory.filter { it.overtimeHours > 0 }
            else -> allHistory
        }
    }

    val presentDays = remember(allHistory) { allHistory.count { it.status == AttendanceStatus.PRESENT } }
    val halfDays = remember(allHistory) { allHistory.count { it.status == AttendanceStatus.HALF_DAY } }
    val absentDays = remember(allHistory) { allHistory.count { it.status == AttendanceStatus.ABSENT } }
    val otHours = remember(allHistory) { allHistory.sumOf { it.overtimeHours }.toInt() }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("worker_attendance_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        item {
            Text(
                text = if (useEnglish) "My Attendance History" else "আমার হাজিরার সম্পূর্ণ ইতিহাস",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStatBox(if (useEnglish) "Present" else "উপস্থিত", BanglaFormatter.toBanglaDigits(presentDays, useEnglishNums), StatusSuccess, Modifier.weight(1f))
                MiniStatBox(if (useEnglish) "Half" else "অর্ধদিবস", BanglaFormatter.toBanglaDigits(halfDays, useEnglishNums), StatusWarning, Modifier.weight(1f))
                MiniStatBox(if (useEnglish) "Absent" else "অনুপস্থিত", BanglaFormatter.toBanglaDigits(absentDays, useEnglishNums), StatusUrgent, Modifier.weight(1f))
                MiniStatBox(if (useEnglish) "OT" else "ওভারটাইম", "${BanglaFormatter.toBanglaDigits(otHours, useEnglishNums)}ঘ", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            }
        }

        item {
            val filters = listOf(
                0 to (if (useEnglish) "All" else "সব হাজিরা"),
                1 to (if (useEnglish) "Present" else "উপস্থিত"),
                2 to (if (useEnglish) "Half-Day" else "অর্ধদিবস"),
                3 to (if (useEnglish) "Absent" else "অনুপস্থিত"),
                4 to (if (useEnglish) "Overtime" else "ওভারটাইম")
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEach { (idx, label) ->
                    FilterChip(
                        selected = selectedFilter == idx,
                        onClick = { selectedFilter = idx },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.16f),
                            selectedLabelColor = accent
                        ),
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                RoleEmptyStateCard(
                    icon = Icons.Default.EventBusy,
                    title = if (useEnglish) "No Matching Records" else "কোনো হাজিরার রেকর্ড নেই",
                    subtitle = if (useEnglish) "Try changing the filter above to view other attendance records." else "অন্য ফিল্টার নির্বাচন করে আপনার হাজিরা দেখুন।",
                    accent = accent
                )
            }
        } else {
            items(filteredHistory, key = { it.id }) { rec ->
                WorkerAttendanceCard(rec = rec, accent = accent, useEnglishNums = useEnglishNums)
            }
        }
    }
}

@Composable
private fun MiniStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = color, maxLines = 1)
            Text(
                text = label,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WorkerWagesScreen(
    uiState: UiState,
    worker: WorkerEntity?,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.WORKER.adaptiveAccent()

    val details = remember(worker, uiState.designations, uiState.projects, uiState.attendances, uiState.payments, uiState.paymentAllocations) {
        worker?.let {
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
    val earned = details?.totalEarnedWage ?: 0.0
    val paid = details?.totalPaidWage ?: 0.0
    val due = details?.remainingDueWage ?: 0.0
    val paidRatio = if (earned > 0.0) (paid / earned).toFloat().coerceIn(0f, 1f) else 0f

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("worker_wages_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        item {
            Text(
                text = if (useEnglish) "Wages & Payment Ledger" else "মজুরি ও প্রাপ্ত পেমেন্টের খতিয়ান",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WageRateMini(if (useEnglish) "Earned" else "মোট অর্জিত", BanglaFormatter.formatTaka(earned, useEnglishNums), MaterialTheme.colorScheme.onSurface, Modifier.weight(1f))
                        WageRateMini(if (useEnglish) "Paid" else "পরিশোধিত", BanglaFormatter.formatTaka(paid, useEnglishNums), accent, Modifier.weight(1f), Alignment.CenterHorizontally)
                        WageRateMini(if (useEnglish) "Due" else "বকেয়া পাওনা", BanglaFormatter.formatTaka(due, useEnglishNums), StatusUrgent, Modifier.weight(1f), Alignment.End)
                    }
                    LinearProgressIndicator(
                        progress = { paidRatio },
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        item {
            Text(
                text = if (useEnglish) "Payment Receipts (FIFO Allocated)" else "পেমেন্ট প্রাপ্তির ইতিহাস",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        val payments = details?.paymentHistory.orEmpty()
        if (payments.isEmpty()) {
            item {
                RoleEmptyStateCard(
                    icon = Icons.Default.Payments,
                    title = if (useEnglish) "No Payment Receipts" else "এখনো কোনো পেমেন্ট রেকর্ড নেই",
                    subtitle = if (useEnglish) "Payments recorded by your contractor will appear here with FIFO project allocations." else "ঠিকাদার মজুরি পরিশোধ করলে প্রজেক্ট বরাদ্দসহ এখানে দেখাবে।",
                    accent = accent
                )
            }
        } else {
            items(payments, key = { it.id }) { pay ->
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
                                    text = BanglaFormatter.formatBanglaDate(pay.date, useEnglishNums),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${pay.method}${if (pay.note.isNotBlank()) " • ${pay.note}" else ""}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = BanglaFormatter.formatTaka(pay.amount, useEnglishNums),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = accent
                            )
                        }
                        if (pay.allocations.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                pay.allocations.forEach { alloc ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 5.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = alloc.projectName,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = BanglaFormatter.formatTaka(alloc.allocatedAmount, useEnglishNums),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkerProfileScreen(
    uiState: UiState,
    worker: WorkerEntity?,
    viewModel: ContractorViewModel,
    onOpenRoleSwitcher: () -> Unit,
    onOpenOrganizationProfile: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val workers = remember(uiState.workers) { uiState.workers.filter { !it.isSupervisor } }
    val desig = remember(uiState.designations, worker) {
        uiState.designations.find { it.id == worker?.designationId }
    }
    val useEnglish = uiState.isEnglishLanguage
    val accent = AppRole.WORKER.adaptiveAccent()
    var showDetailedProfile by rememberSaveable { mutableStateOf(false) }

    val memberDetails = remember(
        worker,
        uiState.designations,
        uiState.projects,
        uiState.attendances,
        uiState.payments,
        uiState.paymentAllocations
    ) {
        worker?.let {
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
            .testTag("worker_profile_screen"),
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
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        WorkerProfileAvatar(
                            name = worker?.name ?: "শ্র",
                            photoPathOrUri = worker?.profilePhotoUrl,
                            size = 58.dp,
                            backgroundColor = WorkerBrand,
                            contentColor = Color.White,
                            fallbackTextSize = 22.sp,
                            modifier = Modifier.border(2.dp, accent, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = worker?.name ?: "শ্রমিক",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${desig?.nameBengali ?: "শ্রমিক"}${if (!worker?.skillLevel.isNullOrBlank()) " • ${worker?.skillLevel}" else ""}",
                                fontSize = 13.sp,
                                color = accent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = worker?.mobile ?: "",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            worker?.let { w ->
                                UniqueIdBadge(
                                    code = w.effectiveUniqueCode(),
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
                                    .testTag("wrk_detailed_profile_btn")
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
                            colors = ButtonDefaults.buttonColors(containerColor = WorkerBrand, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wrk_org_profile_btn")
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (!worker?.nidNumber.isNullOrBlank()) {
                        ProfileDetailRow(Icons.Default.CreditCard, if (useEnglish) "NID" else "জাতীয় পরিচয়পত্র", worker?.nidNumber ?: "")
                    }
                    if (!worker?.bloodGroup.isNullOrBlank()) {
                        ProfileDetailRow(Icons.Default.Bloodtype, if (useEnglish) "Blood Group" else "রক্তের গ্রুপ", worker?.bloodGroup ?: "", valueColor = StatusUrgent)
                    }
                    if (!worker?.presentAddress.isNullOrBlank()) {
                        ProfileDetailRow(Icons.Default.LocationOn, if (useEnglish) "Address" else "ঠিকানা", worker?.presentAddress ?: "")
                    }
                    ProfileDetailRow(
                        Icons.Default.AccountBalanceWallet,
                        if (useEnglish) "Preferred Payout" else "পেমেন্ট মাধ্যম",
                        worker?.paymentMethodPreference?.ifBlank { "ক্যাশ" } ?: "ক্যাশ"
                    )

                    uiState.organization?.contractorMobile?.takeIf { it.isNotBlank() }?.let { contractorPhone ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    com.example.util.VoucherPhotoStorage.safeDialPhone(context, contractorPhone)
                                },
                                border = BorderStroke(1.dp, accent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (useEnglish) "Call" else "ঠিকাদারকে কল", color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    com.example.util.VoucherPhotoStorage.safeSendSms(context, contractorPhone)
                                },
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (useEnglish) "SMS" else "মেসেজ", fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        if (uiState.currentAccount?.role == AppRole.CONTRACTOR && workers.size > 1) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (useEnglish) "Switch Worker Account" else "অন্য শ্রমিকের অ্যাকাউন্ট দেখুন",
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
                            workers.forEach { w ->
                                FilterChip(
                                    selected = w.id == worker?.id,
                                    onClick = { viewModel.setActiveWorker(w.id) },
                                    label = { Text(w.name) }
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
                brandColor = WorkerBrand,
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
                assignedProjects = emptyList(),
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
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        Text(text = "$label:", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
