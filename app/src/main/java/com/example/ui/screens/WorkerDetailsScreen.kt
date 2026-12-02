package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.DashboardMetricsSkeleton
import com.example.ui.components.SkeletonBox
import com.example.ui.components.SkeletonCircle
import com.example.ui.components.SkeletonList
import com.example.ui.components.StatusChip
import com.example.ui.components.WorkerCardSkeleton
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.ContractorStrings
import com.example.util.UniqueCodeGenerator
import com.example.util.VoucherPhotoStorage
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveUniqueCode
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.util.toBn
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Attendance Status Filter options for Section 4 (হাজিরার ইতিহাস).
 */
enum class AttendanceFilterOption(val label: String) {
    ALL(ContractorStrings.FILTER_ALL_STATUS),
    PRESENT(ContractorStrings.ATT_PRESENT),
    ABSENT(ContractorStrings.ATT_ABSENT),
    HALF_DAY(ContractorStrings.ATT_HALF_DAY),
    OVERTIME(ContractorStrings.ATT_OVERTIME)
}

/**
 * Full-Screen Worker Details Screen (` রুট: /contractor/workers/:id `).
 *
 * Implements the 5-section specification from top to bottom:
 * 1. প্রোফাইল কার্ড (Circular photo/initial, large name, designation, mobile call/SMS, active/inactive chip,
 *    first-login chip & mobile edit lock rule, AppBar with Back & ⋯ overflow menu: Edit, Activate/Deactivate, Password Reset)
 * 2. মজুরির তথ্য (Read-only Daily Wage, Overtime Rate, and Half-Day Wage = Daily / 2)
 * 3. পরিসংখ্যান (Time period segments: এই মাস / এই সপ্তাহ / সব সময়, Present/Absent/Half-day/Overtime cards, All-time Net Due)
 * 4. হাজিরার ইতিহাস (Sorted newest first, Project Name ONLY inside attendance rows, no permanent project list,
 *    Attendance/GPS/Approval chips, Project & Status filters, Empty message "এখনো কোনো হাজিরা নেই।", 15-item pagination "আরও দেখুন")
 * 5. মজুরি ও পেমেন্ট সারাংশ (Total Earned, Total Paid, Remaining Due, "পেমেন্ট করুন" pre-selected worker payment form,
 *    latest 5 payments with project-wise allocation breakdown)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDetailsScreen(
    workerId: String,
    uiState: UiState,
    viewModel: ContractorViewModel,
    onBack: () -> Unit,
    initialEditMode: Boolean = false,
    hasError: Boolean = false,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val useEnglishNums = uiState.isEnglishNumerals

    // Intercept system Back button to return to Workers list
    BackHandler(onBack = onBack)

    // Observe memberDetails(id) reactively from ViewModel / UiState
    val memberDetails = remember(
        workerId,
        uiState.workers,
        uiState.designations,
        uiState.projects,
        uiState.attendances,
        uiState.payments,
        uiState.paymentAllocations
    ) {
        viewModel.getMemberDetailsFromState(workerId, uiState)
    }

    var isRefreshing by remember { mutableStateOf(false) }
    var simulatedError by remember { mutableStateOf(hasError) }
    var showOverflowMenu by remember { mutableStateOf(false) }

    // Action Dialog states
    var showDeactivateConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showPasswordResetConfirmDialog by rememberSaveable { mutableStateOf(false) }
    var showEditWorkerDialog by rememberSaveable { mutableStateOf(initialEditMode) }
    var showPaymentDialog by rememberSaveable { mutableStateOf(false) }
    var showPromoteSupervisorDialog by rememberSaveable { mutableStateOf(false) }

    // Section 3: Selected time period segment (এই মাস / এই সপ্তাহ / সব সময়)
    var selectedPeriod by rememberSaveable { mutableStateOf(WorkerTimePeriod.THIS_MONTH) }

    // Section 4: Attendance Filters & 15-item Pagination
    var selectedProjectFilterId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedStatusFilter by rememberSaveable { mutableStateOf(AttendanceFilterOption.ALL) }
    var visibleAttendanceCount by rememberSaveable { mutableStateOf(15) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("worker_details_screen")
    ) {
        // Top AppBar with Back, Refresh & Overflow Menu (⋯)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("worker_details_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = ContractorStrings.BACK,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ContractorStrings.WORKER_DETAILS_TITLE,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = memberDetails?.let { "${it.name} • ${it.designationName}" } ?: "শ্রমিকের পূর্ণাঙ্গ প্রোফাইল ও খতিয়ান",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (memberDetails != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                coroutineScope.launch {
                                    isRefreshing = true
                                    viewModel.refreshData()
                                    delay(500)
                                    isRefreshing = false
                                }
                            },
                            modifier = Modifier.testTag("worker_details_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = ContractorStrings.REFRESH,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("worker_details_overflow_menu")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "অ্যাকশন মেনু",
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                // 1. সম্পাদনা (/contractor/workers/:id/edit)
                                DropdownMenuItem(
                                    text = { Text(ContractorStrings.ACTION_EDIT) },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showEditWorkerDialog = true
                                    },
                                    modifier = Modifier.testTag("menu_action_edit")
                                )
                                // 2. নিষ্ক্রিয় করা / সক্রিয় করা
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (memberDetails.isActive) ContractorStrings.ACTION_DEACTIVATE
                                            else ContractorStrings.ACTION_ACTIVATE
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (memberDetails.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = if (memberDetails.isActive) StatusDanger else StatusSuccess
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        showDeactivateConfirmDialog = true
                                    },
                                    modifier = Modifier.testTag("menu_action_toggle_active")
                                )
                                // 3. পাসওয়ার্ড রিসেট
                                DropdownMenuItem(
                                    text = { Text(ContractorStrings.ACTION_RESET_PASSWORD) },
                                    leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showPasswordResetConfirmDialog = true
                                    },
                                    modifier = Modifier.testTag("menu_action_reset_password")
                                )
                                // 4. সুপারভাইজারে পদোন্নতি (শুধুমাত্র শ্রমিকদের জন্য)
                                if (memberDetails.role != "supervisor") {
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text(ContractorStrings.ACTION_PROMOTE_SUPERVISOR) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.SupervisorAccount,
                                                contentDescription = null,
                                                tint = AppRole.SUPERVISOR.adaptiveAccent()
                                            )
                                        },
                                        onClick = {
                                            showOverflowMenu = false
                                            showPromoteSupervisorDialog = true
                                        },
                                        modifier = Modifier.testTag("menu_action_promote_supervisor")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // State 1: Loading Skeleton
        if (uiState.isLoading) {
            WorkerDetailsSkeleton(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            return@Column
        }

        // State 2: Error State with Bengali message and Retry button
        if (simulatedError) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("worker_details_error_state"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = StatusDanger,
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = ContractorStrings.ERROR_LOADING_WORKER,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            simulatedError = false
                            onRetry()
                            viewModel.refreshData()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.testTag("worker_details_retry_button")
                    ) {
                        Text(ContractorStrings.RETRY)
                    }
                }
            }
            return@Column
        }

        // State 3: Worker Not Found State
        if (memberDetails == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
                    .testTag("worker_details_not_found_state"),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.PersonOff,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = ContractorStrings.WORKER_NOT_FOUND,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("worker_not_found_back_button")
                    ) {
                        Text(ContractorStrings.BACK)
                    }
                }
            }
            return@Column
        }

        // State 4: Loaded Content with Pull-to-Refresh
        val periodStats = remember(memberDetails, selectedPeriod) {
            memberDetails.statsForPeriod(selectedPeriod)
        }

        val filteredAttendances = remember(
            memberDetails.attendanceHistory,
            selectedProjectFilterId,
            selectedStatusFilter
        ) {
            memberDetails.attendanceHistory.filter { att ->
                val matchesProject = selectedProjectFilterId == null || att.projectId == selectedProjectFilterId
                val matchesStatus = when (selectedStatusFilter) {
                    AttendanceFilterOption.ALL -> true
                    AttendanceFilterOption.PRESENT -> att.status == AttendanceStatus.PRESENT
                    AttendanceFilterOption.ABSENT -> att.status == AttendanceStatus.ABSENT
                    AttendanceFilterOption.HALF_DAY -> att.status == AttendanceStatus.HALF_DAY
                    AttendanceFilterOption.OVERTIME -> att.overtimeHours > 0.0
                }
                matchesProject && matchesStatus
            }
        }

        val displayedAttendances = remember(filteredAttendances, visibleAttendanceCount) {
            filteredAttendances.take(visibleAttendanceCount)
        }

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                coroutineScope.launch {
                    isRefreshing = true
                    viewModel.refreshData()
                    delay(500)
                    isRefreshing = false
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
                    .testTag("worker_details_lazy_column"),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 16.dp, bottom = 110.dp)
            ) {
                // =========================================================================
                // ১. প্রোফাইল কার্ড (Section 1: Profile Card)
                // =========================================================================
                item {
                    WorkerProfileCard(
                        member = memberDetails,
                        useEnglishNums = useEnglishNums,
                        onCallClick = {
                            com.example.util.VoucherPhotoStorage.safeDialPhone(context, memberDetails.mobile)
                        },
                        onSmsClick = {
                            com.example.util.VoucherPhotoStorage.safeSendSms(context, memberDetails.mobile)
                        },
                        onEditClick = { showEditWorkerDialog = true },
                        onToggleActiveClick = { showDeactivateConfirmDialog = true },
                        onResetPasswordClick = { showPasswordResetConfirmDialog = true },
                        onPromoteToSupervisorClick = if (memberDetails.role != "supervisor") {
                            { showPromoteSupervisorDialog = true }
                        } else null
                    )
                }

                // =========================================================================
                // ২. মজুরির তথ্য (Section 2: Wage Information - Read-Only from Designation)
                // =========================================================================
                item {
                    WorkerWageInfoCard(
                        member = memberDetails,
                        useEnglishNums = useEnglishNums
                    )
                }

                // =========================================================================
                // ৩. পরিসংখ্যান (Section 3: Statistics by Selected Time Period + All-Time Due)
                // =========================================================================
                item {
                    WorkerStatisticsCard(
                        selectedPeriod = selectedPeriod,
                        onSelectPeriod = { selectedPeriod = it },
                        stats = periodStats,
                        allTimeDue = memberDetails.remainingDueWage,
                        useEnglishNums = useEnglishNums
                    )
                }

                // =========================================================================
                // ৪. হাজিরার ইতিহাস (Section 4: Attendance History - Newest First)
                // কঠোর নিয়ম: কোনো স্থায়ী প্রজেক্ট দেখাবে না। প্রজেক্ট শুধু হাজিরার সারিতে থাকবে।
                // =========================================================================
                item {
                    WorkerAttendanceHeaderAndFilters(
                        availableProjects = memberDetails.availableProjects,
                        selectedProjectId = selectedProjectFilterId,
                        onSelectProject = {
                            selectedProjectFilterId = it
                            visibleAttendanceCount = 15
                        },
                        selectedStatus = selectedStatusFilter,
                        onSelectStatus = {
                            selectedStatusFilter = it
                            visibleAttendanceCount = 15
                        },
                        totalCount = filteredAttendances.size,
                        useEnglishNums = useEnglishNums
                    )
                }

                if (filteredAttendances.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_attendance_empty_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EventBusy,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = ContractorStrings.EMPTY_ATTENDANCE,
                                    color = TextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    items(displayedAttendances, key = { it.id }) { attRecord ->
                        WorkerAttendanceRowCard(
                            record = attRecord,
                            useEnglishNums = useEnglishNums
                        )
                    }

                    // Pagination: "আরও দেখুন" (15 items per page)
                    if (filteredAttendances.size > visibleAttendanceCount) {
                        item {
                            OutlinedButton(
                                onClick = { visibleAttendanceCount += 15 },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_load_more_button")
                            ) {
                                Icon(Icons.Default.ExpandMore, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${ContractorStrings.LOAD_MORE} (${(filteredAttendances.size - visibleAttendanceCount).toBn(useEnglishNums)}টি বাকি)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // =========================================================================
                // ৫. মজুরি ও পেমেন্ট সারাংশ (সর্বমোট) (Section 5: Wage & Payment Summary)
                // =========================================================================
                item {
                    WorkerPaymentSummaryCard(
                        member = memberDetails,
                        useEnglishNums = useEnglishNums,
                        onMakePaymentClick = { showPaymentDialog = true }
                    )
                }
            }
        }
    }

    // =========================================================================
    // Action Confirmation Dialogs & Edit / Payment Modals
    // =========================================================================

    // Deactivate / Activate Confirmation Dialog
    if (showDeactivateConfirmDialog && memberDetails != null) {
        val isDeactivating = memberDetails.isActive
        AlertDialog(
            onDismissRequest = { showDeactivateConfirmDialog = false },
            title = {
                Text(
                    text = if (isDeactivating) ContractorStrings.DEACTIVATE_DIALOG_TITLE
                    else ContractorStrings.ACTIVATE_DIALOG_TITLE,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = if (isDeactivating) ContractorStrings.DEACTIVATE_DIALOG_MESSAGE
                    else ContractorStrings.ACTIVATE_DIALOG_MESSAGE,
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val workerEntity = uiState.workers.find { it.id == memberDetails.id }
                        if (workerEntity != null) {
                            viewModel.toggleWorkerActive(workerEntity)
                        }
                        showDeactivateConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDeactivating) StatusDanger else StatusSuccess
                    ),
                    modifier = Modifier.testTag("confirm_toggle_active_yes_button")
                ) {
                    Text(ContractorStrings.YES)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeactivateConfirmDialog = false },
                    modifier = Modifier.testTag("confirm_toggle_active_no_button")
                ) {
                    Text(ContractorStrings.NO)
                }
            },
            modifier = Modifier.testTag("worker_toggle_active_dialog")
        )
    }

    // Password Reset Confirmation Dialog (Never displays or logs the password)
    if (showPasswordResetConfirmDialog && memberDetails != null) {
        AlertDialog(
            onDismissRequest = { showPasswordResetConfirmDialog = false },
            title = {
                Text(
                    text = ContractorStrings.PASSWORD_RESET_DIALOG_TITLE,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = ContractorStrings.PASSWORD_RESET_DIALOG_MESSAGE,
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetWorkerPassword(memberDetails.id)
                        showPasswordResetConfirmDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.testTag("confirm_password_reset_yes_button")
                ) {
                    Text(ContractorStrings.YES)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPasswordResetConfirmDialog = false },
                    modifier = Modifier.testTag("confirm_password_reset_no_button")
                ) {
                    Text(ContractorStrings.NO)
                }
            },
            modifier = Modifier.testTag("worker_password_reset_dialog")
        )
    }

    // Worker Edit Screen / Modal (/contractor/workers/:id/edit)
    if (showEditWorkerDialog && memberDetails != null) {
        WorkerEditDialog(
            member = memberDetails,
            designations = uiState.designations,
            useEnglishNums = useEnglishNums,
            onDismiss = { showEditWorkerDialog = false },
            onSave = { newName, newDesigId, newMobile, photoPath, updatePhoto, customWage, customOt, updateWages, father, nid, blood, emName, emPhone, presAddr, permAddr, skill, expYears, payPref, payAcc, notes ->
                viewModel.updateWorkerDetails(
                    workerId = memberDetails.id,
                    name = newName,
                    designationId = newDesigId,
                    mobile = newMobile,
                    profilePhotoUrl = photoPath,
                    updatePhoto = updatePhoto,
                    customDailyWage = customWage,
                    customHourlyOvertimeRate = customOt,
                    updateCustomWages = updateWages,
                    fatherName = father,
                    nidNumber = nid,
                    bloodGroup = blood,
                    emergencyContactName = emName,
                    emergencyContactPhone = emPhone,
                    presentAddress = presAddr,
                    permanentAddress = permAddr,
                    skillLevel = skill,
                    experienceYears = expYears,
                    paymentMethodPreference = payPref,
                    paymentAccountNumber = payAcc,
                    specialNotes = notes,
                    onSuccess = { showEditWorkerDialog = false }
                )
            }
        )
    }

    // Pre-selected Worker Payment Form Modal ("পেমেন্ট করুন" -> শ্রমিক প্রি-সিলেক্টেড)
    if (showPaymentDialog && memberDetails != null) {
        PreselectedWorkerPaymentDialog(
            member = memberDetails,
            useEnglishNums = useEnglishNums,
            onDismiss = { showPaymentDialog = false },
            onSubmitPayment = { amount, date, note ->
                viewModel.recordCashPayment(
                    workerId = memberDetails.id,
                    amount = amount,
                    date = date,
                    note = note,
                    onSuccess = { showPaymentDialog = false }
                )
            }
        )
    }

    // Promote Worker to Supervisor Modal
    if (showPromoteSupervisorDialog && memberDetails != null && memberDetails.role != "supervisor") {
        PromoteToSupervisorDialog(
            member = memberDetails,
            designations = uiState.designations,
            projects = uiState.projects,
            useEnglishNums = useEnglishNums,
            onDismiss = { showPromoteSupervisorDialog = false },
            onConfirm = { newDesigId, selectedProjectIds ->
                viewModel.promoteWorkerToSupervisor(
                    workerId = memberDetails.id,
                    newDesignationId = newDesigId,
                    assignedProjectIds = selectedProjectIds,
                    onSuccess = {
                        showPromoteSupervisorDialog = false
                        onBack()
                    }
                )
            }
        )
    }
}

/**
 * ১. প্রোফাইল কার্ড (Section 1: Profile Card)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerProfileCard(
    member: MemberDetails,
    useEnglishNums: Boolean,
    onCallClick: () -> Unit,
    onSmsClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleActiveClick: () -> Unit,
    onResetPasswordClick: () -> Unit,
    onPromoteToSupervisorClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_profile_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular Photo or First Letter of Name (গোল; ছবি না থাকলে নামের প্রথম অক্ষর)
                WorkerProfileAvatar(
                    name = member.name,
                    photoPathOrUri = member.profilePhotoUrl,
                    size = 64.dp,
                    backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    fallbackTextSize = 26.sp,
                    modifier = Modifier
                        .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                        .testTag("worker_avatar_circle")
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = member.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("worker_profile_name")
                        )

                        StatusChip(
                            text = if (member.isActive) ContractorStrings.STATUS_ACTIVE else ContractorStrings.STATUS_INACTIVE,
                            backgroundColor = if (member.isActive) StatusSuccessBg else Color(0xFFF1F5F9),
                            textColor = if (member.isActive) StatusSuccess else TextMuted,
                            modifier = Modifier.testTag("worker_active_status_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // পদ (Designation)
                    Text(
                        text = member.designationName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = NavyPrimary,
                        modifier = Modifier.testTag("worker_profile_designation")
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // মোবাইল ও প্রথম লগইন স্ট্যাটাস চিপ
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = member.mobile.toBn(useEnglishNums),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier.testTag("worker_profile_mobile")
                        )

                        StatusChip(
                            text = if (member.hasLoggedIn) ContractorStrings.LOGIN_DONE else ContractorStrings.LOGIN_NOT_YET,
                            backgroundColor = if (member.hasLoggedIn) StatusInfoBg else StatusWarningBg,
                            textColor = if (member.hasLoggedIn) StatusInfo else StatusWarning,
                            modifier = Modifier.testTag("worker_login_status_chip")
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    UniqueIdBadge(
                        code = member.effectiveUniqueCode(),
                        label = if (member.role == "supervisor") "সুপারভাইজার আইডি" else "শ্রমিক আইডি",
                        accentColor = NavyPrimary,
                        useEnglish = false
                    )
                }
            }

            // Professional Badges Row (Skill Level, Experience, Blood Group, Payment Method)
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (member.skillLevel.isNotBlank()) {
                    StatusChip(
                        text = member.skillLevel,
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        textColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (member.experienceYears > 0) {
                    StatusChip(
                        text = "অভিজ্ঞতা: ${member.experienceYears.toBn(useEnglishNums)} বছর",
                        backgroundColor = StatusSuccessBg,
                        textColor = StatusSuccess
                    )
                }
                if (member.bloodGroup.isNotBlank()) {
                    StatusChip(
                        text = "রক্ত: ${member.bloodGroup}",
                        backgroundColor = MaterialTheme.colorScheme.errorContainer,
                        textColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                if (member.paymentMethodPreference.isNotBlank()) {
                    StatusChip(
                        text = member.paymentMethodPreference,
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        textColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Detailed Personal, Emergency & Address Info Box (if any present)
            if (member.fatherName.isNotBlank() ||
                member.nidNumber.isNotBlank() ||
                member.emergencyContactPhone.isNotBlank() ||
                member.permanentAddress.isNotBlank() ||
                member.specialNotes.isNotBlank()
            ) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_professional_details_box")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (member.fatherName.isNotBlank()) {
                            Text(
                                text = "পিতা/অভিভাবক: ${member.fatherName}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        if (member.nidNumber.isNotBlank()) {
                            Text(
                                text = "এনআইডি (NID): ${member.nidNumber.toBn(useEnglishNums)}",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        if (member.emergencyContactName.isNotBlank() || member.emergencyContactPhone.isNotBlank()) {
                            Text(
                                text = "জরুরি যোগাযোগ: ${member.emergencyContactName} ${member.emergencyContactPhone.toBn(useEnglishNums)}".trim(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
                            )
                        }
                        if (member.presentAddress.isNotBlank() || member.permanentAddress.isNotBlank()) {
                            Text(
                                text = buildString {
                                    if (member.presentAddress.isNotBlank()) append("বর্তমান: ${member.presentAddress}")
                                    if (member.permanentAddress.isNotBlank()) {
                                        if (isNotEmpty()) append(" • ")
                                        append("স্থায়ী: ${member.permanentAddress}")
                                    }
                                },
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        if (member.paymentAccountNumber.isNotBlank()) {
                            Text(
                                text = "পেমেন্ট হিসাব (${member.paymentMethodPreference}): ${member.paymentAccountNumber.toBn(useEnglishNums)}",
                                fontSize = 12.sp,
                                color = NavyPrimary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (member.specialNotes.isNotBlank()) {
                            Text(
                                text = "বিশেষ দক্ষতা: ${member.specialNotes}",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = BorderLight)
            Spacer(modifier = Modifier.height(12.dp))

            // Call, SMS & Mobile Edit Lock Rule
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCallClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("worker_call_button")
                ) {
                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ContractorStrings.ACTION_CALL, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onSmsClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("worker_sms_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(ContractorStrings.ACTION_SMS, fontSize = 12.sp)
                }

                // মোবাইল সম্পাদনা বোতাম (প্রথম লগইন হয়ে গেলে নিষ্ক্রিয়)
                OutlinedButton(
                    onClick = onEditClick,
                    enabled = !member.hasLoggedIn,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .testTag("worker_mobile_edit_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(ContractorStrings.ACTION_EDIT_MOBILE, fontSize = 11.sp, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mobile edit lock explanation banner
            Text(
                text = if (member.hasLoggedIn) ContractorStrings.MOBILE_EDIT_LOCKED_MSG
                else ContractorStrings.MOBILE_EDIT_ALLOWED_MSG,
                fontSize = 11.sp,
                color = if (member.hasLoggedIn) StatusWarning else TextSecondary,
                modifier = Modifier.testTag("worker_mobile_edit_rule_message")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Action Row for Deactivate/Activate & Password Reset
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(
                    onClick = onEditClick,
                    modifier = Modifier.testTag("quick_edit_worker_button")
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(ContractorStrings.ACTION_EDIT, fontSize = 12.sp)
                }

                TextButton(
                    onClick = onToggleActiveClick,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = if (member.isActive) StatusDanger else StatusSuccess
                    ),
                    modifier = Modifier.testTag("quick_toggle_active_button")
                ) {
                    Icon(
                        if (member.isActive) Icons.Default.PersonOff else Icons.Default.PersonAddAlt1,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        if (member.isActive) ContractorStrings.ACTION_DEACTIVATE else ContractorStrings.ACTION_ACTIVATE,
                        fontSize = 12.sp
                    )
                }

                TextButton(
                    onClick = onResetPasswordClick,
                    modifier = Modifier.testTag("quick_reset_password_button")
                ) {
                    Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(ContractorStrings.ACTION_RESET_PASSWORD, fontSize = 12.sp)
                }
            }

            if (onPromoteToSupervisorClick != null) {
                Spacer(modifier = Modifier.height(6.dp))
                val supervisorAccent = AppRole.SUPERVISOR.adaptiveAccent()
                FilledTonalButton(
                    onClick = onPromoteToSupervisorClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = supervisorAccent.copy(alpha = 0.12f),
                        contentColor = supervisorAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("promote_to_supervisor_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.SupervisorAccount,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${ContractorStrings.ACTION_PROMOTE_SUPERVISOR} (WRK → SUP)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * ২. মজুরির তথ্য (Section 2: Read-Only Wage Information from Designation)
 * - দৈনিক মজুরি ও ওভারটাইম হার (পদ থেকে, শুধু পড়া)
 * - অর্ধদিবসের মজুরি = দৈনিক মজুরির অর্ধেক (দেখাবে, সম্পাদনা নয়)
 */
@Composable
private fun WorkerWageInfoCard(
    member: MemberDetails,
    useEnglishNums: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_wage_info_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ContractorStrings.SECTION_WAGE_INFO,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = ContractorStrings.READ_ONLY_FROM_DESIGNATION,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = ContractorStrings.READ_ONLY_FROM_DESIGNATION,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Daily Wage
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wage_info_daily_box")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(ContractorStrings.DAILY_WAGE_LABEL, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = BanglaFormatter.formatTaka(member.dailyWage, useEnglishNums),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.testTag("wage_info_daily_value")
                        )
                    }
                }

                // Overtime Rate
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wage_info_overtime_box")
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(ContractorStrings.OVERTIME_RATE_LABEL, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${BanglaFormatter.formatTaka(member.overtimeRate, useEnglishNums)}/ঘণ্টা",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = StatusSuccess,
                            modifier = Modifier.testTag("wage_info_overtime_value")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Half-day wage (= daily wage / 2)
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wage_info_half_day_box")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ContractorStrings.HALF_DAY_WAGE_LABEL,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = BanglaFormatter.formatTaka(member.halfDayWage, useEnglishNums),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("wage_info_half_day_value")
                    )
                }
            }
        }
    }
}

/**
 * ৩. পরিসংখ্যান (Section 3: Statistics by Selected Time Period + All-Time Net Due)
 */
@Composable
private fun WorkerStatisticsCard(
    selectedPeriod: WorkerTimePeriod,
    onSelectPeriod: (WorkerTimePeriod) -> Unit,
    stats: WorkerPeriodStats,
    allTimeDue: Double,
    useEnglishNums: Boolean
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_statistics_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ContractorStrings.SECTION_STATISTICS,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // সময়কাল সেগমেন্ট: এই মাস / এই সপ্তাহ / সব সময়
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1F5F9))
                    .padding(4.dp)
                    .testTag("stats_period_segment_row"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WorkerTimePeriod.entries.forEach { period ->
                    val isSelected = selectedPeriod == period
                    Surface(
                        color = if (isSelected) NavyPrimary else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectPeriod(period) }
                            .testTag("stats_period_${period.name}")
                    ) {
                        Text(
                            text = period.banglaLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Small Stat Cards Row: উপস্থিত দিন, অনুপস্থিত দিন, অর্ধদিবস, ওভারটাইম ঘণ্টা
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallStatItem(
                    label = ContractorStrings.STAT_PRESENT_DAYS,
                    value = "${stats.presentDays.toBn(useEnglishNums)} দিন",
                    valueColor = StatusSuccess,
                    bgColor = StatusSuccessBg,
                    modifier = Modifier.weight(1f).testTag("stat_present_days")
                )
                SmallStatItem(
                    label = ContractorStrings.STAT_ABSENT_DAYS,
                    value = "${stats.absentDays.toBn(useEnglishNums)} দিন",
                    valueColor = StatusDanger,
                    bgColor = StatusDangerBg,
                    modifier = Modifier.weight(1f).testTag("stat_absent_days")
                )
                SmallStatItem(
                    label = ContractorStrings.STAT_HALF_DAYS,
                    value = "${stats.halfDays.toBn(useEnglishNums)} দিন",
                    valueColor = StatusWarning,
                    bgColor = StatusWarningBg,
                    modifier = Modifier.weight(1f).testTag("stat_half_days")
                )
                SmallStatItem(
                    label = ContractorStrings.STAT_OVERTIME_HOURS,
                    value = "${stats.overtimeHours.toInt().toBn(useEnglishNums)} ঘণ্টা",
                    valueColor = StatusInfo,
                    bgColor = StatusInfoBg,
                    modifier = Modifier.weight(1f).testTag("stat_overtime_hours")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // বকেয়া মজুরি (সব সময়ের জন্য, পরিশোধ বাদে)
            Surface(
                color = Color(0xFFFEF2F2),
                shape = RoundedCornerShape(12.dp),
                border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(StatusDanger.copy(alpha = 0.25f))),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stat_all_time_due_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ContractorStrings.STAT_ALL_TIME_DUE,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = StatusDanger,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = BanglaFormatter.formatTaka(allTimeDue, useEnglishNums),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = StatusDanger
                    )
                }
            }
        }
    }
}

@Composable
private fun SmallStatItem(
    label: String,
    value: String,
    valueColor: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * ৪. হাজিরার ইতিহাস হেডার ও ফিল্টার (Section 4: Attendance History Header & Filters)
 */
@Composable
private fun WorkerAttendanceHeaderAndFilters(
    availableProjects: List<Pair<String, String>>,
    selectedProjectId: String?,
    onSelectProject: (String?) -> Unit,
    selectedStatus: AttendanceFilterOption,
    onSelectStatus: (AttendanceFilterOption) -> Unit,
    totalCount: Int,
    useEnglishNums: Boolean
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ContractorStrings.SECTION_ATTENDANCE_HISTORY,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Text(
                text = "মোট ${totalCount.toBn(useEnglishNums)}টি রেকর্ড",
                fontSize = 12.sp,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Filter 1: প্রজেক্ট ফিল্টার (Project Filter)
        if (availableProjects.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedProjectId == null,
                    onClick = { onSelectProject(null) },
                    label = { Text(ContractorStrings.FILTER_ALL_PROJECTS, fontSize = 12.sp) },
                    modifier = Modifier.testTag("att_filter_project_all")
                )
                availableProjects.forEach { (projId, projName) ->
                    FilterChip(
                        selected = selectedProjectId == projId,
                        onClick = { onSelectProject(projId) },
                        label = { Text(projName, fontSize = 12.sp) },
                        modifier = Modifier.testTag("att_filter_project_$projId")
                    )
                }
            }
        }

        // Filter 2: হাজিরা স্ট্যাটাস ফিল্টার (Status Filter)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AttendanceFilterOption.entries.forEach { option ->
                FilterChip(
                    selected = selectedStatus == option,
                    onClick = { onSelectStatus(option) },
                    label = { Text(option.label, fontSize = 12.sp) },
                    modifier = Modifier.testTag("att_filter_status_${option.name}")
                )
            }
        }
    }
}

/**
 * প্রতি সারি: তারিখ, প্রজেক্টের নাম, হাজিরা স্ট্যাটাস চিপ (উপস্থিত / অনুপস্থিত / অর্ধদিবস / ওভারটাইম),
 * GPS স্ট্যাটাস চিপ (সঠিক / সাইটের বাইরে / পাওয়া যায়নি) ও অনুমোদন স্ট্যাটাস (অনুমোদিত / অপেক্ষমাণ / প্রত্যাখ্যাত)।
 */
@Composable
private fun WorkerAttendanceRowCard(
    record: WorkerAttendanceRecord,
    useEnglishNums: Boolean
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_attendance_row_${record.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Top Row: Bengali Date ("০৫ নভেম্বর ২০২৬" / "৩১ অক্টোবর ২০২৬") + Earned Wage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = BanglaFormatter.formatBanglaDate(record.date, useEnglishNums),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.testTag("att_row_date_${record.id}")
                    )
                }

                Text(
                    text = BanglaFormatter.formatTaka(record.earnedWage, useEnglishNums),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = NavyPrimary
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Project Name (প্রজেক্ট শুধু হাজিরার সারিতে থাকবে)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Apartment,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = record.projectName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextSecondary,
                    modifier = Modifier.testTag("att_row_project_${record.id}")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Chips Row: Attendance Status + Overtime (if any) + GPS Status + Approval Status
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. হাজিরা স্ট্যাটাস চিপ (উপস্থিত / অনুপস্থিত / অর্ধদিবস)
                StatusChip(
                    text = record.status.banglaLabel,
                    backgroundColor = when (record.status) {
                        AttendanceStatus.PRESENT -> StatusSuccessBg
                        AttendanceStatus.HALF_DAY -> StatusWarningBg
                        AttendanceStatus.ABSENT -> StatusDangerBg
                    },
                    textColor = when (record.status) {
                        AttendanceStatus.PRESENT -> StatusSuccess
                        AttendanceStatus.HALF_DAY -> StatusWarning
                        AttendanceStatus.ABSENT -> StatusDanger
                    },
                    modifier = Modifier.testTag("att_row_status_chip_${record.id}")
                )

                // ওভারটাইম চিপ (if overtimeHours > 0)
                if (record.overtimeHours > 0.0) {
                    StatusChip(
                        text = "${ContractorStrings.ATT_OVERTIME} (+${record.overtimeHours.toInt().toBn(useEnglishNums)}ঘঃ)",
                        backgroundColor = StatusInfoBg,
                        textColor = StatusInfo,
                        modifier = Modifier.testTag("att_row_overtime_chip_${record.id}")
                    )
                }

                // 2. GPS স্ট্যাটাস চিপ (সঠিক / সাইটের বাইরে / পাওয়া যায়নি)
                StatusChip(
                    text = "GPS: ${record.gpsStatus.banglaLabel}",
                    backgroundColor = when (record.gpsStatus) {
                        GpsStatus.ACCURATE -> Color(0xFFECFDF5)
                        GpsStatus.OUTSIDE_SITE -> StatusWarningBg
                        GpsStatus.NOT_FOUND -> Color(0xFFF1F5F9)
                    },
                    textColor = when (record.gpsStatus) {
                        GpsStatus.ACCURATE -> StatusSuccess
                        GpsStatus.OUTSIDE_SITE -> StatusWarning
                        GpsStatus.NOT_FOUND -> TextMuted
                    },
                    modifier = Modifier.testTag("att_row_gps_chip_${record.id}")
                )

                // 3. অনুমোদন স্ট্যাটাস চিপ (অনুমোদিত / অপেক্ষমাণ / প্রত্যাখ্যাত)
                StatusChip(
                    text = record.approvalStatus.banglaLabel,
                    backgroundColor = when (record.approvalStatus) {
                        ApprovalStatus.APPROVED -> StatusSuccessBg
                        ApprovalStatus.PENDING -> StatusWarningBg
                        ApprovalStatus.REJECTED -> StatusDangerBg
                    },
                    textColor = when (record.approvalStatus) {
                        ApprovalStatus.APPROVED -> StatusSuccess
                        ApprovalStatus.PENDING -> StatusWarning
                        ApprovalStatus.REJECTED -> StatusDanger
                    },
                    modifier = Modifier.testTag("att_row_approval_chip_${record.id}")
                )
            }
        }
    }
}

/**
 * ৫. মজুরি ও পেমেন্ট সারাংশ (সর্বমোট) (Section 5: Wage & Payment Summary + Latest 5 Payments with Project Allocations)
 */
@Composable
private fun WorkerPaymentSummaryCard(
    member: MemberDetails,
    useEnglishNums: Boolean,
    onMakePaymentClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("worker_payment_summary_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ContractorStrings.SECTION_PAYMENT_SUMMARY,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = NavyPrimary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Total Earned, Total Paid, Remaining Due
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryAmountBox(
                    label = ContractorStrings.TOTAL_EARNED_WAGE,
                    amount = BanglaFormatter.formatTaka(member.totalEarnedWage, useEnglishNums),
                    color = NavyPrimary,
                    bgColor = Color(0xFFEFF6FF),
                    modifier = Modifier.weight(1f).testTag("summary_total_earned")
                )
                SummaryAmountBox(
                    label = ContractorStrings.TOTAL_PAID_WAGE,
                    amount = BanglaFormatter.formatTaka(member.totalPaidWage, useEnglishNums),
                    color = StatusSuccess,
                    bgColor = StatusSuccessBg,
                    modifier = Modifier.weight(1f).testTag("summary_total_paid")
                )
                SummaryAmountBox(
                    label = ContractorStrings.REMAINING_DUE,
                    amount = BanglaFormatter.formatTaka(member.remainingDueWage, useEnglishNums),
                    color = StatusDanger,
                    bgColor = StatusDangerBg,
                    modifier = Modifier.weight(1f).testTag("summary_remaining_due")
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // "পেমেন্ট করুন" বাটন → পেমেন্ট ফর্ম (শ্রমিক প্রি-সিলেক্টেড)
            Button(
                onClick = onMakePaymentClick,
                colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worker_make_payment_button")
            ) {
                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ContractorStrings.MAKE_PAYMENT_BTN,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = BorderLight)
            Spacer(modifier = Modifier.height(12.dp))

            // পেমেন্ট ইতিহাস: তারিখ, পরিমাণ, বরাদ্দ (কোন প্রজেক্টে কত)। ছোট তালিকা (সর্বশেষ ৫টি)।
            Text(
                text = ContractorStrings.PAYMENT_HISTORY_TITLE,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            val latestFivePayments = member.paymentHistory.take(5)
            if (latestFivePayments.isEmpty()) {
                Text(
                    text = ContractorStrings.EMPTY_PAYMENTS,
                    fontSize = 13.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    latestFivePayments.forEach { pay ->
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderLight)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_payment_item_${pay.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = BanglaFormatter.formatBanglaDate(pay.date, useEnglishNums),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = BanglaFormatter.formatTaka(pay.amount, useEnglishNums),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = StatusSuccess
                                    )
                                }

                                if (pay.allocations.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val allocSummary = pay.allocations.joinToString(" • ") { alloc ->
                                        "${alloc.projectName}: ${BanglaFormatter.formatTaka(alloc.allocatedAmount, useEnglishNums)}"
                                    }
                                    Text(
                                        text = "${ContractorStrings.ALLOCATION_LABEL}: $allocSummary",
                                        fontSize = 11.sp,
                                        color = NavyPrimary,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.testTag("payment_allocation_${pay.id}")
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

@Composable
private fun SummaryAmountBox(
    label: String,
    amount: String,
    color: Color,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, fontSize = 10.sp, color = TextSecondary, textAlign = TextAlign.Center, maxLines = 1)
            Spacer(modifier = Modifier.height(4.dp))
            Text(amount, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = color, textAlign = TextAlign.Center)
        }
    }
}

/**
 * Worker Edit Dialog (`/contractor/workers/:id/edit`):
 * - নাম ও পদ: যেকোনো সময়।
 * - মোবাইল: শুধু প্রথম লগইনের আগে।
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun WorkerEditDialog(
    member: MemberDetails,
    designations: List<DesignationEntity>,
    useEnglishNums: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        designationId: String,
        mobile: String?,
        profilePhotoUrl: String?,
        updatePhoto: Boolean,
        customDailyWage: Double?,
        customHourlyOvertimeRate: Double?,
        updateCustomWages: Boolean,
        fatherName: String,
        nidNumber: String,
        bloodGroup: String,
        emergencyContactName: String,
        emergencyContactPhone: String,
        presentAddress: String,
        permanentAddress: String,
        skillLevel: String,
        experienceYears: Int,
        paymentMethodPreference: String,
        paymentAccountNumber: String,
        specialNotes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var photoPath by rememberSaveable { mutableStateOf(member.profilePhotoUrl) }
    var photoChanged by rememberSaveable { mutableStateOf(false) }
    var isPhotoSaving by remember { mutableStateOf(false) }

    var name by rememberSaveable { mutableStateOf(member.name) }
    var selectedDesignationId by rememberSaveable { mutableStateOf(member.designationId) }
    var mobile by rememberSaveable { mutableStateOf(member.mobile) }

    var dailyWageText by rememberSaveable {
        mutableStateOf(member.dailyWage.toInt().takeIf { it > 0 }?.toString() ?: "")
    }
    var overtimeRateText by rememberSaveable {
        mutableStateOf(member.overtimeRate.toInt().takeIf { it >= 0 }?.toString() ?: "0")
    }
    var wageEditedManually by rememberSaveable { mutableStateOf(false) }

    var showOptionalSection by rememberSaveable { mutableStateOf(false) }
    var fatherName by rememberSaveable { mutableStateOf(member.fatherName) }
    var nidNumber by rememberSaveable { mutableStateOf(member.nidNumber) }
    var bloodGroup by rememberSaveable { mutableStateOf(member.bloodGroup) }
    var emergencyContactName by rememberSaveable { mutableStateOf(member.emergencyContactName) }
    var emergencyContactPhone by rememberSaveable { mutableStateOf(member.emergencyContactPhone) }
    var presentAddress by rememberSaveable { mutableStateOf(member.presentAddress) }
    var permanentAddress by rememberSaveable { mutableStateOf(member.permanentAddress) }
    var skillLevel by rememberSaveable { mutableStateOf(member.skillLevel) }
    var experienceYears by rememberSaveable { mutableStateOf(member.experienceYears) }
    var paymentMethodPreference by rememberSaveable { mutableStateOf(member.paymentMethodPreference.ifBlank { "ক্যাশ (Cash)" }) }
    var paymentAccountNumber by rememberSaveable { mutableStateOf(member.paymentAccountNumber) }
    var specialNotes by rememberSaveable { mutableStateOf(member.specialNotes) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isPhotoSaving = true
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistProfilePhoto(context, uri)
                }
                if (saved.isNotBlank()) {
                    photoPath = saved
                    photoChanged = true
                }
                isPhotoSaving = false
            }
        }
    }

    val bloodGroups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
    val skillLevels = listOf("ওস্তাদ / সিনিয়র", "দক্ষ (Skilled)", "সহকারী / শিক্ষানবিশ")
    val paymentMethods = listOf("ক্যাশ (Cash)", "বিকাশ (bKash)", "নগদ (Nagad)", "রকেট (Rocket)", "ব্যাংক হিসাব")

    val selectedDesig = designations.find { it.id == selectedDesignationId }
    val parsedDailyWage = remember(dailyWageText) {
        ProjectFormInputParser.parseLocalizedDouble(dailyWageText)
    }
    val parsedOtRate = remember(overtimeRateText) {
        ProjectFormInputParser.parseLocalizedDouble(overtimeRateText) ?: 0.0
    }
    val isWageValid = parsedDailyWage != null && parsedDailyWage > 0.0
    val isValid = name.trim().length >= 2 &&
        selectedDesignationId.isNotBlank() &&
        mobile.filter { it.isDigit() }.length >= 11 &&
        isWageValid &&
        !isPhotoSaving

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.92f)
            .testTag("worker_edit_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ContractorStrings.WORKER_EDIT_TITLE,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${member.name} • ${selectedDesig?.nameBengali ?: member.designationName}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Photo Upload / Change Card
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            WorkerProfileAvatar(
                                name = name.ifBlank { member.name },
                                photoPathOrUri = photoPath,
                                size = 56.dp,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                fallbackTextSize = 20.sp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "প্রোফাইল ছবি (ঐচ্ছিক)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !isPhotoSaving,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                    ) {
                                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (photoPath == null) "ছবি দিন" else "পরিবর্তন", fontSize = 12.sp)
                                    }
                                    if (photoPath != null) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPath = null
                                                photoChanged = true
                                            },
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                                        ) {
                                            Text("মুছুন", fontSize = 12.sp, color = StatusDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Name (Editable anytime)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(ContractorStrings.LABEL_FULL_NAME) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_worker_name_input")
                    )

                    // Mobile (Editable ONLY before first login)
                    OutlinedTextField(
                        value = mobile,
                        onValueChange = { if (!member.hasLoggedIn) mobile = it },
                        enabled = !member.hasLoggedIn,
                        label = { Text(ContractorStrings.LABEL_MOBILE) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_worker_mobile_input")
                    )
                    if (member.hasLoggedIn) {
                        Text(
                            text = ContractorStrings.MOBILE_EDIT_LOCKED_MSG,
                            fontSize = 11.sp,
                            color = StatusWarning
                        )
                    }

                    // Compact Designation FlowRow
                    Text(
                        text = "পদ নির্বাচন করুন (যেকোনো সময় পরিবর্তনযোগ্য)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        designations.forEach { d ->
                            val isSelected = selectedDesignationId == d.id
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedDesignationId = d.id
                                    if (!wageEditedManually) {
                                        dailyWageText = d.dailyWage.toInt().toString()
                                        overtimeRateText = d.hourlyOvertimeRate.toInt().toString()
                                    }
                                },
                                label = {
                                    Text(
                                        text = "${d.nameBengali} (৳${BanglaFormatter.toBanglaDigits(d.dailyWage.toInt(), useEnglishNums)})",
                                        fontSize = 12.sp
                                    )
                                }
                            )
                        }
                    }

                    // Flexible Daily Wage & OT Rate
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "ব্যক্তিগত দৈনিক মজুরি ও ওভারটাইম",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (selectedDesig != null) {
                            TextButton(
                                onClick = {
                                    dailyWageText = selectedDesig.dailyWage.toInt().toString()
                                    overtimeRateText = selectedDesig.hourlyOvertimeRate.toInt().toString()
                                    wageEditedManually = false
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 32.dp)
                            ) {
                                Text("পদের হার বসান", fontSize = 11.sp)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = dailyWageText,
                            onValueChange = {
                                dailyWageText = it
                                wageEditedManually = true
                            },
                            label = { Text("দৈনিক মজুরি (৳) *") },
                            isError = dailyWageText.isNotEmpty() && !isWageValid,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_worker_daily_wage_input")
                        )
                        OutlinedTextField(
                            value = overtimeRateText,
                            onValueChange = {
                                overtimeRateText = it
                                wageEditedManually = true
                            },
                            label = { Text("ওভারটাইম/ঘণ্টা (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_worker_ot_rate_input")
                        )
                    }

                    // Collapsible Optional Details
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showOptionalSection = !showOptionalSection }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "অতিরিক্ত ও ঐচ্ছিক তথ্য (পিতার নাম, এনআইডি, ঠিকানা, পেমেন্ট)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = if (showOptionalSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null
                                )
                            }

                            AnimatedVisibility(visible = showOptionalSection) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = fatherName,
                                        onValueChange = { fatherName = it },
                                        label = { Text(ContractorStrings.LABEL_FATHER_NAME) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = nidNumber,
                                        onValueChange = { if (it.length <= 17 && it.all { c -> c.isDigit() }) nidNumber = it },
                                        label = { Text(ContractorStrings.LABEL_NID_NUMBER) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Text(ContractorStrings.LABEL_BLOOD_GROUP, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        bloodGroups.forEach { bg ->
                                            FilterChip(
                                                selected = bloodGroup == bg,
                                                onClick = { bloodGroup = if (bloodGroup == bg) "" else bg },
                                                label = { Text(bg, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value = emergencyContactName,
                                            onValueChange = { emergencyContactName = it },
                                            label = { Text("জরুরি ব্যক্তি") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = emergencyContactPhone,
                                            onValueChange = { if (it.length <= 11 && it.all { c -> c.isDigit() }) emergencyContactPhone = it },
                                            label = { Text("জরুরি মোবাইল") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    OutlinedTextField(
                                        value = presentAddress,
                                        onValueChange = { presentAddress = it },
                                        label = { Text(ContractorStrings.LABEL_PRESENT_ADDRESS) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = permanentAddress,
                                        onValueChange = { permanentAddress = it },
                                        label = { Text(ContractorStrings.LABEL_PERMANENT_ADDRESS) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Text(ContractorStrings.LABEL_SKILL_LEVEL, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        skillLevels.forEach { level ->
                                            FilterChip(
                                                selected = skillLevel == level,
                                                onClick = { skillLevel = if (skillLevel == level) "" else level },
                                                label = { Text(level, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    Text(ContractorStrings.LABEL_PAYMENT_PREF, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        paymentMethods.forEach { method ->
                                            FilterChip(
                                                selected = paymentMethodPreference == method,
                                                onClick = { paymentMethodPreference = method },
                                                label = { Text(method, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    if (paymentMethodPreference != "ক্যাশ (Cash)") {
                                        OutlinedTextField(
                                            value = paymentAccountNumber,
                                            onValueChange = { paymentAccountNumber = it },
                                            label = { Text(ContractorStrings.LABEL_PAYMENT_ACCOUNT) },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    OutlinedTextField(
                                        value = specialNotes,
                                        onValueChange = { specialNotes = it },
                                        label = { Text(ContractorStrings.LABEL_SPECIAL_NOTES) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(ContractorStrings.CANCEL)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val customWageToSave = if (
                                selectedDesig != null &&
                                parsedDailyWage != null &&
                                abs(parsedDailyWage - selectedDesig.dailyWage) > 0.01
                            ) parsedDailyWage else null

                            val customOtToSave = if (
                                selectedDesig != null &&
                                abs(parsedOtRate - selectedDesig.hourlyOvertimeRate) > 0.01
                            ) parsedOtRate else null

                            onSave(
                                name,
                                selectedDesignationId,
                                if (!member.hasLoggedIn) mobile else null,
                                photoPath,
                                photoChanged,
                                customWageToSave,
                                customOtToSave,
                                true,
                                fatherName,
                                nidNumber,
                                bloodGroup,
                                emergencyContactName,
                                emergencyContactPhone,
                                presentAddress,
                                permanentAddress,
                                skillLevel,
                                experienceYears,
                                paymentMethodPreference,
                                paymentAccountNumber,
                                specialNotes
                            )
                        },
                        enabled = isValid,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("edit_worker_save_button")
                    ) {
                        Text(ContractorStrings.SAVE)
                    }
                }
            }
        }
    }
}

/**
 * Pre-selected Worker Payment Form ("পেমেন্ট করুন" বাটন → পেমেন্ট ফর্ম, শ্রমিক প্রি-সিলেক্টেড)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreselectedWorkerPaymentDialog(
    member: MemberDetails,
    useEnglishNums: Boolean,
    onDismiss: () -> Unit,
    onSubmitPayment: (Double, String, String) -> Unit
) {
    var amountText by rememberSaveable {
        mutableStateOf(
            if (member.remainingDueWage > 0) member.remainingDueWage.toInt().toString() else ""
        )
    }
    var paymentDate by rememberSaveable { mutableStateOf(BanglaFormatter.todayIsoDate()) }
    var note by rememberSaveable { mutableStateOf("মজুরি পরিশোধ") }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isValid = parsedAmount > 0.0

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preselected_worker_payment_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = ContractorStrings.MAKE_PAYMENT_BTN,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Pre-selected Worker Banner
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "শ্রমিক (প্রি-সিলেক্টেড): ${member.name}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NavyPrimary
                        )
                        Text(
                            text = "পদ: ${member.designationName} • বকেয়া: ${BanglaFormatter.formatTaka(member.remainingDueWage, useEnglishNums)}",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("পেমেন্টের পরিমাণ (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_payment_amount_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = paymentDate,
                    onValueChange = { paymentDate = it },
                    label = { Text("তারিখ (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("নোট / বিবরণ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(ContractorStrings.CANCEL)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmitPayment(parsedAmount, paymentDate, note) },
                        enabled = isValid,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.testTag("worker_payment_submit_button")
                    ) {
                        Text(ContractorStrings.SAVE)
                    }
                }
            }
        }
    }
}

/**
 * Promote Worker to Supervisor Dialog:
 * Shows live WRK-XXXXXX -> SUP-XXXXXX code transition preview, supervisor designation picker,
 * and optional active project assignment checkboxes.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PromoteToSupervisorDialog(
    member: MemberDetails,
    designations: List<DesignationEntity>,
    projects: List<ProjectEntity>,
    useEnglishNums: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (newDesignationId: String, selectedProjectIds: List<String>) -> Unit
) {
    val currentCode = member.effectiveUniqueCode()
    val promotedCode = remember(currentCode, member.id) {
        UniqueCodeGenerator.swapPrefixPreservingSuffix(
            existingCode = currentCode,
            newPrefix = "SUP",
            seedId = member.id
        )
    }

    val sortedDesignations = remember(designations) {
        designations.sortedByDescending {
            it.id == "desig_14" ||
                it.nameBengali.contains("সুপারভাইজার") ||
                it.nameBengali.contains("ফোরম্যান")
        }
    }
    var selectedDesignationId by rememberSaveable {
        mutableStateOf(
            designations.find { it.id == "desig_14" }?.id
                ?: designations.find { it.nameBengali.contains("সুপারভাইজার") }?.id
                ?: member.designationId
        )
    }
    var desigDropdownExpanded by remember { mutableStateOf(false) }

    val assignableProjects = remember(projects) {
        projects.filter { it.status == ProjectStatus.ACTIVE || it.status == ProjectStatus.PLANNING }
    }
    val selectedProjectIds = remember { mutableStateListOf<String>() }
    val supervisorAccent = AppRole.SUPERVISOR.adaptiveAccent()

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("promote_supervisor_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = supervisorAccent.copy(alpha = 0.14f),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SupervisorAccount,
                                contentDescription = null,
                                tint = supervisorAccent
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ContractorStrings.PROMOTE_DIALOG_TITLE,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${member.name} • ${member.mobile.toBn(useEnglishNums)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Unique ID WRK -> SUP Transition Preview
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promote_code_transition_card")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "ইউনিক আইডি পরিবর্তন প্রিভিউ",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            UniqueIdBadge(
                                code = currentCode,
                                label = "আগে",
                                accentColor = NavyPrimary,
                                useEnglish = false,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "থেকে",
                                tint = supervisorAccent,
                                modifier = Modifier
                                    .size(18.dp)
                                    .align(Alignment.CenterVertically)
                            )
                            UniqueIdBadge(
                                code = promotedCode,
                                label = "পদোন্নতির পর",
                                accentColor = supervisorAccent,
                                useEnglish = false,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                        Text(
                            text = ContractorStrings.PROMOTE_DIALOG_SUBTITLE,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Supervisor Designation Selector
                val currentDesig = sortedDesignations.find { it.id == selectedDesignationId }
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = currentDesig?.let {
                            "${it.nameBengali} (৳${BanglaFormatter.toBanglaDigits(it.dailyWage.toInt(), useEnglishNums)})"
                        } ?: member.designationName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("পদ নির্ধারণ (সুপারভাইজার)") },
                        trailingIcon = {
                            Icon(
                                imageVector = if (desigDropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                contentDescription = "পদ বাছাই করুন"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("promote_designation_selector")
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { desigDropdownExpanded = true }
                    )
                    DropdownMenu(
                        expanded = desigDropdownExpanded,
                        onDismissRequest = { desigDropdownExpanded = false }
                    ) {
                        sortedDesignations.forEach { desig ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${desig.nameBengali} • ৳${BanglaFormatter.toBanglaDigits(desig.dailyWage.toInt(), useEnglishNums)}/দিন"
                                    )
                                },
                                onClick = {
                                    selectedDesignationId = desig.id
                                    desigDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                // Optional Active Site Assignment
                if (assignableProjects.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "দায়িত্বপ্রাপ্ত প্রজেক্ট নির্বাচন (ঐচ্ছিক)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        assignableProjects.forEach { project ->
                            val isChecked = project.id in selectedProjectIds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (isChecked) selectedProjectIds.remove(project.id)
                                        else selectedProjectIds.add(project.id)
                                    }
                                    .padding(horizontal = 4.dp)
                                    .testTag("promote_assign_project_${project.id}")
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        if (checked && project.id !in selectedProjectIds) {
                                            selectedProjectIds.add(project.id)
                                        } else if (!checked) {
                                            selectedProjectIds.remove(project.id)
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = project.effectiveUniqueCode(),
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Continuity & Login Portal Note
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StatusInfoBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = StatusInfo,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "আগের সব হাজিরা ও মজুরির হিসাব অক্ষুণ্ণ থাকবে। পরবর্তী লগইনে এই ব্যক্তি সরাসরি সুপারভাইজার পোর্টাল দেখতে পাবেন।",
                            fontSize = 11.sp,
                            color = StatusInfo,
                            lineHeight = 16.sp
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("cancel_promote_supervisor_button")
                    ) {
                        Text(ContractorStrings.CANCEL)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onConfirm(selectedDesignationId, selectedProjectIds.toList()) },
                        colors = ButtonDefaults.buttonColors(containerColor = supervisorAccent),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_promote_supervisor_button")
                    ) {
                        Text(ContractorStrings.PROMOTE_CONFIRM_BUTTON)
                    }
                }
            }
        }
    }
}

/**
 * Shimmer Skeleton for WorkerDetailsScreen while loading.
 */
@Composable
fun WorkerDetailsSkeleton(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag("worker_details_skeleton"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        WorkerCardSkeleton()
        DashboardMetricsSkeleton()
        SkeletonList(count = 3, spacing = 10.dp) {
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}
