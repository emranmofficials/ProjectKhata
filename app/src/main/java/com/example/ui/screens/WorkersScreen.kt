package com.example.ui.screens

import android.app.DatePickerDialog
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRole
import com.example.data.model.DesignationEntity
import com.example.data.model.WorkerEntity
import com.example.ui.components.AnimatedElevatedCard
import com.example.ui.components.SkeletonList
import com.example.ui.components.StatusChip
import com.example.ui.components.WorkerCardSkeleton
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.screens.profile.WorkerOrSupervisorDetailedProfileScreen
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.ContractorStrings
import com.example.util.PasswordHasher
import com.example.util.VoucherPhotoStorage
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveUniqueCode
import java.util.Calendar
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkersScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    listState: LazyListState = rememberLazyListState(),
    currentSubRoute: String = "root",
    onPushSubRoute: (String) -> Unit = {},
    onPopSubRoute: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    var selectedTab by rememberSaveable { mutableStateOf(0) } // 0: Workers (শ্রমিক), 1: Supervisors (সুপারভাইজার)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedDesignationFilter by rememberSaveable { mutableStateOf<String?>(null) }

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var selectedWorkerIdForDetails by rememberSaveable { mutableStateOf<String?>(null) }

    val isAddingWorker = showAddDialog || currentSubRoute == "new_worker"
    val activeDetailWorkerId = when {
        currentSubRoute.startsWith("/contractor/workers/") -> currentSubRoute.removePrefix("/contractor/workers/")
        currentSubRoute.startsWith("worker_details:") -> currentSubRoute.removePrefix("worker_details:")
        else -> selectedWorkerIdForDetails
    }
    val selectedWorkerForDetails = activeDetailWorkerId?.let { id ->
        uiState.workers.find { it.id == id }
    }

    // Full-screen Worker Details Screen for workers (/contractor/workers/:id)
    // (Supervisors have a separate details screen later per Prompt 7)
    if (activeDetailWorkerId != null && selectedWorkerForDetails?.isSupervisor != true) {
        WorkerDetailsScreen(
            workerId = activeDetailWorkerId,
            uiState = uiState,
            viewModel = viewModel,
            onBack = {
                selectedWorkerIdForDetails = null
                onPopSubRoute()
            },
            modifier = modifier
        )
        return
    }

    val workersCount = remember(uiState.workers) { uiState.workers.count { !it.isSupervisor } }
    val supervisorsCount = remember(uiState.workers) { uiState.workers.count { it.isSupervisor } }
    val designationsById = remember(uiState.designations) { uiState.designations.associateBy { it.id } }

    val filteredList = remember(uiState.workers, selectedTab, searchQuery, selectedDesignationFilter) {
        uiState.workers.filter { worker ->
            val matchesRole = if (selectedTab == 0) !worker.isSupervisor else worker.isSupervisor
            if (!matchesRole) return@filter false
            val matchesSearch = worker.name.contains(searchQuery, ignoreCase = true) ||
                    worker.mobile.contains(searchQuery) ||
                    worker.effectiveUniqueCode().contains(searchQuery, ignoreCase = true)
            val matchesDesig = selectedTab == 1 || selectedDesignationFilter == null || worker.designationId == selectedDesignationFilter
            matchesSearch && matchesDesig
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    showAddDialog = true
                    onPushSubRoute("new_worker")
                },
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = {
                    Text(
                        if (selectedTab == 0) (if (useEnglish) "New Worker" else "নতুন শ্রমিক")
                        else (if (useEnglish) "New Supervisor" else "নতুন সুপারভাইজার")
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_worker_fab")
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Tab Selector: শ্রমিক vs সুপারভাইজার (PRD CT-W1)
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "${if (useEnglish) "Workers" else "শ্রমিক"} (${BanglaFormatter.toBanglaDigits(workersCount, useEnglishNums)})",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "${if (useEnglish) "Supervisors" else "সুপারভাইজার"} (${BanglaFormatter.toBanglaDigits(supervisorsCount, useEnglishNums)})",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar with instant Clear button
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (useEnglish) "Search by name or mobile..." else "নাম বা মোবাইল দিয়ে খুঁজুন...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = if (useEnglish) "Clear search" else "সার্চ মুছুন")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Horizontally Scrollable Designation Filter Chips (shows all designations without clipping)
            if (selectedTab == 0 && uiState.designations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedDesignationFilter == null,
                        onClick = { selectedDesignationFilter = null },
                        label = { Text(if (useEnglish) "All" else "সব পদ") }
                    )
                    uiState.designations.forEach { d ->
                        FilterChip(
                            selected = selectedDesignationFilter == d.id,
                            onClick = { selectedDesignationFilter = d.id },
                            label = { Text(d.nameBengali) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.isLoading) {
                SkeletonList(count = 5, spacing = 10.dp) {
                    WorkerCardSkeleton()
                }
            } else if (filteredList.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (useEnglish) "No records found" else "কোনো তথ্য পাওয়া যায়নি",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(filteredList, key = { it.id }) { worker ->
                        val designation = designationsById[worker.designationId]
                        val effectiveWage = worker.effectiveDailyWage(designation)
                        val isCustomWage = worker.customDailyWage != null

                        AnimatedElevatedCard(
                            onClick = {
                                selectedWorkerIdForDetails = worker.id
                                val route = if (worker.isSupervisor) "worker_details:${worker.id}" else "/contractor/workers/${worker.id}"
                                onPushSubRoute(route)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_card_${worker.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                WorkerProfileAvatar(
                                    name = worker.name,
                                    photoPathOrUri = worker.profilePhotoUrl,
                                    size = 48.dp,
                                    backgroundColor = if (worker.isSupervisor) MaterialTheme.colorScheme.primaryContainer else StatusSuccessBg,
                                    contentColor = if (worker.isSupervisor) MaterialTheme.colorScheme.onPrimaryContainer else StatusSuccess,
                                    fallbackTextSize = 18.sp,
                                    modifier = Modifier.border(
                                        width = 1.5.dp,
                                        color = if (worker.isSupervisor) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else StatusSuccess.copy(alpha = 0.45f),
                                        shape = CircleShape
                                    )
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = worker.name,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusChip(
                                            text = if (worker.isActive) (if (useEnglish) "Active" else "সক্রিয়") else (if (useEnglish) "Inactive" else "নিষ্ক্রিয়"),
                                            backgroundColor = if (worker.isActive) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                                            textColor = if (worker.isActive) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    UniqueIdBadge(
                                        code = worker.effectiveUniqueCode(),
                                        compact = true,
                                        accentColor = if (worker.isSupervisor) AppRole.SUPERVISOR.adaptiveAccent() else AppRole.WORKER.adaptiveAccent(),
                                        useEnglish = useEnglish
                                    )

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${designation?.nameBengali ?: "সাধারণ"} • ৳ ${BanglaFormatter.toBanglaDigits(effectiveWage.toInt(), useEnglishNums)}/দিন",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isCustomWage) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (useEnglish) "Custom" else "ব্যক্তিগত হার",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = worker.mobile,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (worker.skillLevel.isNotBlank()) {
                                            Text(
                                                text = "• ${worker.skillLevel}",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                        }
                                        if (worker.bloodGroup.isNotBlank()) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = worker.bloodGroup,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (worker.permanentAddress.isNotBlank() || worker.experienceYears > 0) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = buildString {
                                                if (worker.experienceYears > 0) {
                                                    append("অভিজ্ঞতা: ${BanglaFormatter.toBanglaDigits(worker.experienceYears, useEnglishNums)} বছর")
                                                }
                                                if (worker.permanentAddress.isNotBlank()) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append(worker.permanentAddress)
                                                }
                                            },
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

    // Modal: New Worker / Supervisor Form (CT-W2 - Professional Detailed Registration)
    if (isAddingWorker) {
        NewWorkerDialog(
            isSupervisor = selectedTab == 1,
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = {
                showAddDialog = false
                onPopSubRoute()
            }
        )
    }

    // Modal: Supervisor Details & Actions (for supervisors until Prompt 7)
    selectedWorkerForDetails?.takeIf { it.isSupervisor }?.let { worker ->
        WorkerDetailsDialog(
            worker = worker,
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = {
                selectedWorkerIdForDetails = null
                onPopSubRoute()
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewWorkerDialog(
    isSupervisor: Boolean,
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    val sortedDesignations = remember(uiState.designations, isSupervisor) {
        if (isSupervisor) {
            uiState.designations.sortedByDescending {
                it.nameBengali.contains("সুপারভাইজার") || it.nameBengali.contains("ফোরম্যান")
            }
        } else {
            uiState.designations.sortedBy {
                it.nameBengali.contains("সুপারভাইজার")
            }
        }
    }

    // ১. জরুরি তথ্য ও ছবি (Essential Info & Photo)
    var profilePhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isPhotoSaving by remember { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }

    var selectedDesignationId by rememberSaveable {
        mutableStateOf(
            sortedDesignations.firstOrNull {
                if (isSupervisor) it.nameBengali.contains("সুপারভাইজার") else !it.nameBengali.contains("সুপারভাইজার")
            }?.id ?: sortedDesignations.firstOrNull()?.id ?: ""
        )
    }

    val initialDesig = sortedDesignations.find { it.id == selectedDesignationId }
    var dailyWageText by rememberSaveable {
        mutableStateOf(initialDesig?.dailyWage?.toInt()?.takeIf { it > 0 }?.toString() ?: "")
    }
    var overtimeRateText by rememberSaveable {
        mutableStateOf(initialDesig?.hourlyOvertimeRate?.toInt()?.takeIf { it >= 0 }?.toString() ?: "")
    }
    var wageEditedManually by rememberSaveable { mutableStateOf(false) }

    // Inline Quick Add Designation dialog state
    var showQuickAddDesignation by rememberSaveable { mutableStateOf(false) }
    var pendingCreatedDesigName by rememberSaveable { mutableStateOf<String?>(null) }

    // Supervisor optional project assignments
    var selectedProjectIds by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }

    // ২. ঐচ্ছিক তথ্য (Optional Collapsible Section)
    var showOptionalSection by rememberSaveable { mutableStateOf(false) }
    var fatherName by rememberSaveable { mutableStateOf("") }
    var nidNumber by rememberSaveable { mutableStateOf("") }
    var selectedBloodGroup by rememberSaveable { mutableStateOf("") }
    var emergencyContactName by rememberSaveable { mutableStateOf("") }
    var emergencyContactPhone by rememberSaveable { mutableStateOf("") }
    var presentAddress by rememberSaveable { mutableStateOf("") }
    var permanentAddress by rememberSaveable { mutableStateOf("") }
    var selectedSkillLevel by rememberSaveable { mutableStateOf("") }
    var experienceYears by rememberSaveable { mutableStateOf(0) }
    var joiningDate by rememberSaveable { mutableStateOf(BanglaFormatter.todayIsoDate()) }
    var paymentMethodPreference by rememberSaveable { mutableStateOf("ক্যাশ (Cash)") }
    var paymentAccountNumber by rememberSaveable { mutableStateOf("") }
    var specialNotes by rememberSaveable { mutableStateOf("") }

    // Auto-select newly created designation when Room Flow emits it
    LaunchedEffect(uiState.designations, pendingCreatedDesigName) {
        val targetName = pendingCreatedDesigName
        if (!targetName.isNullOrBlank()) {
            val match = uiState.designations.lastOrNull { it.nameBengali.equals(targetName, ignoreCase = true) }
            if (match != null) {
                selectedDesignationId = match.id
                dailyWageText = match.dailyWage.toInt().toString()
                overtimeRateText = match.hourlyOvertimeRate.toInt().toString()
                wageEditedManually = false
                pendingCreatedDesigName = null
            }
        } else if (selectedDesignationId.isBlank() && sortedDesignations.isNotEmpty()) {
            val first = sortedDesignations.first()
            selectedDesignationId = first.id
            if (!wageEditedManually) {
                dailyWageText = first.dailyWage.toInt().toString()
                overtimeRateText = first.hourlyOvertimeRate.toInt().toString()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isPhotoSaving = true
            coroutineScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistProfilePhoto(context, uri)
                }
                if (savedPath.isNotBlank()) {
                    profilePhotoPath = savedPath
                } else {
                    viewModel.showSnackbar(if (useEnglish) "Could not save photo" else "ছবি সংরক্ষণ করা যায়নি")
                }
                isPhotoSaving = false
            }
        }
    }

    val bloodGroups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
    val skillLevels = listOf("ওস্তাদ / সিনিয়র", "দক্ষ (Skilled)", "সহকারী / শিক্ষানবিশ")
    val paymentMethods = listOf("ক্যাশ (Cash)", "বিকাশ (bKash)", "নগদ (Nagad)", "রকেট (Rocket)", "ব্যাংক হিসাব")

    val selectedDesig = uiState.designations.find { it.id == selectedDesignationId }
    val normalizedMobile = remember(mobile) { PasswordHasher.normalizeBangladeshiMobile(mobile) }
    val isMobileValid = PasswordHasher.isValidBangladeshiMobile(normalizedMobile)
    val isNidValid = nidNumber.isBlank() || (nidNumber.trim().all { it.isDigit() } && nidNumber.trim().length in listOf(10, 13, 17))

    val parsedDailyWage = remember(dailyWageText) {
        ProjectFormInputParser.parseLocalizedDouble(dailyWageText)
    }
    val parsedOtRate = remember(overtimeRateText) {
        ProjectFormInputParser.parseLocalizedDouble(overtimeRateText) ?: 0.0
    }
    val isWageValid = parsedDailyWage != null && parsedDailyWage > 0.0

    val isWageCustomized = remember(parsedDailyWage, parsedOtRate, selectedDesig) {
        if (selectedDesig == null || parsedDailyWage == null) false
        else abs(parsedDailyWage - selectedDesig.dailyWage) > 0.01 ||
            abs(parsedOtRate - selectedDesig.hourlyOvertimeRate) > 0.01
    }

    val optionalFilledCount = remember(
        fatherName, nidNumber, selectedBloodGroup,
        emergencyContactName, emergencyContactPhone,
        presentAddress, permanentAddress,
        selectedSkillLevel, experienceYears,
        paymentMethodPreference, paymentAccountNumber, specialNotes
    ) {
        listOf(
            fatherName.isNotBlank(),
            nidNumber.isNotBlank(),
            selectedBloodGroup.isNotBlank(),
            emergencyContactName.isNotBlank() || emergencyContactPhone.isNotBlank(),
            presentAddress.isNotBlank(),
            permanentAddress.isNotBlank(),
            selectedSkillLevel.isNotBlank(),
            experienceYears > 0,
            paymentMethodPreference != "ক্যাশ (Cash)" || paymentAccountNumber.isNotBlank(),
            specialNotes.isNotBlank()
        ).count { it }
    }

    val isValid = name.trim().length >= 2 &&
        isMobileValid &&
        selectedDesignationId.isNotBlank() &&
        isWageValid &&
        isNidValid &&
        !isPhotoSaving

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.93f)
            .testTag("professional_new_worker_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // =====================================================================
                // Top Professional Header Banner with Live Photo Avatar
                // =====================================================================
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            WorkerProfileAvatar(
                                name = name.ifBlank { if (isSupervisor) "সু" else "শ্র" },
                                photoPathOrUri = profilePhotoPath,
                                size = 50.dp,
                                backgroundColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                fallbackTextSize = 20.sp,
                                modifier = Modifier.border(
                                    width = 1.5.dp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.65f),
                                    shape = CircleShape
                                )
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isSupervisor) {
                                        if (useEnglish) "Add Supervisor" else "নতুন সুপারভাইজার নিবন্ধন"
                                    } else {
                                        if (useEnglish) "Add Worker" else "নতুন শ্রমিক নিবন্ধন"
                                    },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Text(
                                    text = buildString {
                                        append(if (name.isNotBlank()) name.trim() else (if (useEnglish) "Essential details only" else "শুধুমাত্র দরকারি তথ্য দিন, বাকিগুলো ঐচ্ছিক"))
                                        if (selectedDesig != null) {
                                            append(" • ${selectedDesig.nameBengali}")
                                        }
                                        if (parsedDailyWage != null && parsedDailyWage > 0) {
                                            append(" • ৳${BanglaFormatter.toBanglaDigits(parsedDailyWage.toInt(), useEnglishNums)}")
                                        }
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = if (useEnglish) "Close" else "বন্ধ করুন",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                // =====================================================================
                // Scrollable Body: Photo & Essential Fields + Collapsible Optional Info
                // =====================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // -----------------------------------------------------------------
                    // Section 1: ছবি ও মৌলিক তথ্য (Photo & Essential Details)
                    // -----------------------------------------------------------------
                    ProfessionalFormSectionCard(
                        icon = Icons.Default.Badge,
                        title = if (useEnglish) "1. Essential Profile & Photo" else "১. প্রয়োজনীয় তথ্য ও ছবি",
                        subtitle = if (useEnglish) "Name & mobile are required; photo is optional" else "নাম ও মোবাইল নম্বর বাধ্যতামূলক • ছবি ঐচ্ছিক"
                    ) {
                        // Interactive Photo Upload Banner
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(enabled = !isPhotoSaving) {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("new_worker_photo_picker_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    WorkerProfileAvatar(
                                        name = name.ifBlank { if (isSupervisor) "সু" else "শ্র" },
                                        photoPathOrUri = profilePhotoPath,
                                        size = 66.dp,
                                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fallbackTextSize = 24.sp,
                                        modifier = Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                            shape = CircleShape
                                        )
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (isPhotoSaving) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoCamera,
                                                    contentDescription = if (useEnglish) "Upload photo" else "ছবি যুক্ত করুন",
                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (profilePhotoPath == null) {
                                            if (useEnglish) "Upload Profile Photo (Optional)" else "প্রোফাইল ছবি আপলোড করুন (ঐচ্ছিক)"
                                        } else {
                                            if (useEnglish) "Profile Photo Added" else "প্রোফাইল ছবি যুক্ত হয়েছে"
                                        },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (profilePhotoPath == null) {
                                            if (useEnglish) "Tap to select from gallery" else "গ্যালারি থেকে ছবি নির্বাচন করতে ট্যাপ করুন"
                                        } else {
                                            if (useEnglish) "Tap to change or remove" else "পরিবর্তন বা বাতিল করতে পারেন"
                                        },
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 36.dp)
                                                .testTag("new_worker_upload_photo_btn")
                                        ) {
                                            Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (profilePhotoPath == null) {
                                                    if (useEnglish) "Choose Photo" else "ছবি দিন"
                                                } else {
                                                    if (useEnglish) "Change" else "পরিবর্তন"
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (profilePhotoPath != null) {
                                            OutlinedButton(
                                                onClick = { profilePhotoPath = null },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 36.dp)
                                                    .testTag("new_worker_remove_photo_btn")
                                            ) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusDanger, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (useEnglish) "Remove" else "মুছুন", fontSize = 12.sp, color = StatusDanger)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(if (useEnglish) "Full Name *" else ContractorStrings.LABEL_FULL_NAME) },
                            placeholder = { Text("যেমন: মোঃ কালাম মিয়া") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            isError = name.isNotEmpty() && name.trim().length < 2,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_name_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }
                                if (filtered.length <= 11) {
                                    mobile = filtered
                                }
                            },
                            label = { Text(if (useEnglish) "Mobile Number (11 Digits) *" else ContractorStrings.LABEL_MOBILE) },
                            placeholder = { Text("017XXXXXXXX") },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            trailingIcon = {
                                Text(
                                    text = "${BanglaFormatter.toBanglaDigits(normalizedMobile.length, useEnglishNums)}/${BanglaFormatter.toBanglaDigits(11, useEnglishNums)}",
                                    fontSize = 11.sp,
                                    color = if (isMobileValid) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 10.dp)
                                )
                            },
                            isError = mobile.isNotEmpty() && !isMobileValid,
                            supportingText = {
                                Text(
                                    text = if (mobile.isNotEmpty() && !isMobileValid) {
                                        "০১ দিয়ে শুরু ১১ সংখ্যার সঠিক মোবাইল নম্বর দিন"
                                    } else {
                                        "প্রথম লগইনের পর মোবাইল নম্বর পরিবর্তন করা যাবে না"
                                    },
                                    fontSize = 11.sp,
                                    color = if (mobile.isNotEmpty() && !isMobileValid) StatusUrgent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_mobile_input")
                        )
                    }

                    // -----------------------------------------------------------------
                    // Section 2: পদ ও নমনীয় মজুরি (Designation & Flexible Wage)
                    // -----------------------------------------------------------------
                    ProfessionalFormSectionCard(
                        icon = Icons.Default.Engineering,
                        title = if (useEnglish) "2. Designation & Flexible Wage" else "২. পদ ও নমনীয় মজুরি",
                        subtitle = if (useEnglish) "Select or create designation, then customize daily & OT rate freely" else "পদ নির্বাচন করুন এবং প্রয়োজনে এই ব্যক্তির মজুরি পরিবর্তন করুন"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (useEnglish) "Designation *" else "পদ নির্বাচন করুন *",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FilledTonalButton(
                                onClick = { showQuickAddDesignation = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 36.dp)
                                    .testTag("quick_add_designation_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (useEnglish) "+ Add Role" else "নতুন পদ",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Compact, scannable FlowRow of all 15+ designations
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            sortedDesignations.forEach { d ->
                                val isSelected = selectedDesignationId == d.id
                                Surface(
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            selectedDesignationId = d.id
                                            if (!wageEditedManually) {
                                                dailyWageText = d.dailyWage.toInt().toString()
                                                overtimeRateText = d.hourlyOvertimeRate.toInt().toString()
                                            }
                                        }
                                        .testTag("designation_option_${d.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                        }
                                        Column {
                                            Text(
                                                text = d.nameBengali,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "৳ ${BanglaFormatter.toBanglaDigits(d.dailyWage.toInt(), useEnglishNums)}/দিন",
                                                fontSize = 10.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Flexible Wage & OT Header + Quick Reset to Designation Default
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (useEnglish) "Wage Rate (Editable)" else "মজুরি ও ওভারটাইম (নির্ধারিত নয় — ইচ্ছামতো দিন)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            if (selectedDesig != null && (isWageCustomized || wageEditedManually)) {
                                TextButton(
                                    onClick = {
                                        dailyWageText = selectedDesig.dailyWage.toInt().toString()
                                        overtimeRateText = selectedDesig.hourlyOvertimeRate.toInt().toString()
                                        wageEditedManually = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 32.dp)
                                ) {
                                    Text(
                                        text = if (useEnglish) "Use role rate" else "পদের হার বসান",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = dailyWageText,
                                onValueChange = { input ->
                                    dailyWageText = input
                                    wageEditedManually = true
                                },
                                label = { Text(if (useEnglish) "Daily Wage (৳) *" else "দৈনিক মজুরি (৳) *") },
                                placeholder = { Text("৯০০") },
                                leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = StatusSuccess) },
                                isError = dailyWageText.isNotEmpty() && !isWageValid,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_worker_daily_wage_input")
                            )

                            OutlinedTextField(
                                value = overtimeRateText,
                                onValueChange = { input ->
                                    overtimeRateText = input
                                    wageEditedManually = true
                                },
                                label = { Text(if (useEnglish) "OT / Hour (৳)" else "ওভারটাইম/ঘণ্টা (৳)") },
                                placeholder = { Text("১২০") },
                                leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_worker_ot_rate_input")
                            )
                        }

                        // Live Half-Day & Active Rate Summary Strip
                        if (parsedDailyWage != null && parsedDailyWage > 0.0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("দৈনিক", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = BanglaFormatter.formatTaka(parsedDailyWage, useEnglishNums),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = StatusSuccess
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("অর্ধদিবস (৫০%)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = BanglaFormatter.formatTaka(parsedDailyWage / 2.0, useEnglishNums),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("ওভারটাইম/ঘণ্টা", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = BanglaFormatter.formatTaka(parsedOtRate, useEnglishNums),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Supervisor Optional Project Assignment
                        if (isSupervisor && uiState.projects.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (useEnglish) "Assign Projects (Optional)" else "প্রজেক্ট দায়িত্ব দিন (ঐচ্ছিক)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                uiState.projects.forEach { proj ->
                                    val assigned = selectedProjectIds.contains(proj.id)
                                    FilterChip(
                                        selected = assigned,
                                        onClick = {
                                            selectedProjectIds = if (assigned) {
                                                selectedProjectIds - proj.id
                                            } else {
                                                selectedProjectIds + proj.id
                                            }
                                        },
                                        label = { Text(proj.name, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                    )
                                }
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // Section 3: অতিরিক্ত ও ঐচ্ছিক তথ্য (Expandable Accordion — Collapsed by Default)
                    // -----------------------------------------------------------------
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showOptionalSection = !showOptionalSection }
                                    .padding(14.dp)
                                    .testTag("toggle_optional_worker_fields"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = if (useEnglish) "Additional Details (Optional)" else "অতিরিক্ত ও ঐচ্ছিক তথ্য",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (optionalFilledCount > 0) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = "${BanglaFormatter.toBanglaDigits(optionalFilledCount, useEnglishNums)} টি যুক্ত",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (useEnglish) "Father's name, NID, blood group, address, skill, payment method"
                                        else "পিতার নাম, এনআইডি, রক্তের গ্রুপ, ঠিকানা, দক্ষতা, পেমেন্ট মাধ্যম",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = if (showOptionalSection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = if (showOptionalSection) "সংকুচিত করুন" else "বিস্তারিত খুলুন",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            AnimatedVisibility(visible = showOptionalSection) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    OutlinedTextField(
                                        value = fatherName,
                                        onValueChange = { fatherName = it },
                                        label = { Text(if (useEnglish) "Father's / Guardian's Name" else ContractorStrings.LABEL_FATHER_NAME) },
                                        placeholder = { Text("যেমন: আলহাজ্ব করিম উদ্দিন") },
                                        leadingIcon = { Icon(Icons.Default.FamilyRestroom, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("new_worker_father_input")
                                    )

                                    OutlinedTextField(
                                        value = nidNumber,
                                        onValueChange = { input ->
                                            if (input.length <= 17 && input.all { it.isDigit() }) {
                                                nidNumber = input
                                            }
                                        },
                                        label = { Text(if (useEnglish) "NID / Birth Reg No." else ContractorStrings.LABEL_NID_NUMBER) },
                                        placeholder = { Text("১০, ১৩ বা ১৭ সংখ্যার নম্বর") },
                                        leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null) },
                                        isError = !isNidValid,
                                        supportingText = if (!isNidValid) {
                                            { Text("সঠিক ১০, ১৩ অথবা ১৭ সংখ্যার এনআইডি নম্বর দিন", color = StatusUrgent, fontSize = 11.sp) }
                                        } else null,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("new_worker_nid_input")
                                    )

                                    Text(
                                        text = if (useEnglish) "Blood Group" else ContractorStrings.LABEL_BLOOD_GROUP,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        bloodGroups.forEach { bg ->
                                            val isSelected = selectedBloodGroup == bg
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { selectedBloodGroup = if (isSelected) "" else bg },
                                                label = { Text(bg, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer
                                                ),
                                                modifier = Modifier.testTag("blood_group_chip_$bg")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = emergencyContactName,
                                            onValueChange = { emergencyContactName = it },
                                            label = { Text(if (useEnglish) "Emergency Person" else "জরুরি ব্যক্তি") },
                                            placeholder = { Text("স্ত্রী / ভাই") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("new_worker_emergency_name_input")
                                        )

                                        OutlinedTextField(
                                            value = emergencyContactPhone,
                                            onValueChange = { input ->
                                                if (input.length <= 11 && input.all { it.isDigit() }) {
                                                    emergencyContactPhone = input
                                                }
                                            },
                                            label = { Text(if (useEnglish) "Emergency Phone" else "জরুরি মোবাইল") },
                                            placeholder = { Text("018XXXXXXXX") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("new_worker_emergency_phone_input")
                                        )
                                    }

                                    OutlinedTextField(
                                        value = presentAddress,
                                        onValueChange = { presentAddress = it },
                                        label = { Text(if (useEnglish) "Present Address" else ContractorStrings.LABEL_PRESENT_ADDRESS) },
                                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("new_worker_present_address_input")
                                    )

                                    OutlinedTextField(
                                        value = permanentAddress,
                                        onValueChange = { permanentAddress = it },
                                        label = { Text(if (useEnglish) "Permanent Address" else ContractorStrings.LABEL_PERMANENT_ADDRESS) },
                                        leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("new_worker_permanent_address_input")
                                    )

                                    Text(
                                        text = if (useEnglish) "Skill Level" else ContractorStrings.LABEL_SKILL_LEVEL,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        skillLevels.forEach { level ->
                                            val selected = selectedSkillLevel == level
                                            FilterChip(
                                                selected = selected,
                                                onClick = { selectedSkillLevel = if (selected) "" else level },
                                                label = { Text(level, fontSize = 11.sp) }
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text("অভিজ্ঞতা", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(
                                                        text = "${BanglaFormatter.toBanglaDigits(experienceYears, useEnglishNums)} বছর",
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { if (experienceYears > 0) experienceYears-- },
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Icon(Icons.Default.RemoveCircleOutline, contentDescription = "কমান")
                                                    }
                                                    IconButton(
                                                        onClick = { if (experienceYears < 50) experienceYears++ },
                                                        modifier = Modifier.size(36.dp)
                                                    ) {
                                                        Icon(Icons.Default.AddCircleOutline, contentDescription = "বাড়ান", tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = joiningDate,
                                            onValueChange = { joiningDate = it },
                                            label = { Text(if (useEnglish) "Joining Date" else "যোগদানের তারিখ") },
                                            trailingIcon = {
                                                IconButton(onClick = {
                                                    val cal = Calendar.getInstance()
                                                    DatePickerDialog(
                                                        context,
                                                        { _, year, month, day ->
                                                            joiningDate = String.format("%04d-%02d-%02d", year, month + 1, day)
                                                        },
                                                        cal.get(Calendar.YEAR),
                                                        cal.get(Calendar.MONTH),
                                                        cal.get(Calendar.DAY_OF_MONTH)
                                                    ).show()
                                                }) {
                                                    Icon(Icons.Default.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                                                }
                                            },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("new_worker_joining_date_input")
                                        )
                                    }

                                    Text(
                                        text = if (useEnglish) "Preferred Payment Method" else ContractorStrings.LABEL_PAYMENT_PREF,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        paymentMethods.forEach { method ->
                                            val isSelected = paymentMethodPreference == method
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = {
                                                    paymentMethodPreference = method
                                                    if (method != "ক্যাশ (Cash)" && paymentAccountNumber.isBlank() && isMobileValid) {
                                                        paymentAccountNumber = normalizedMobile
                                                    }
                                                },
                                                label = { Text(method, fontSize = 12.sp) }
                                            )
                                        }
                                    }

                                    if (paymentMethodPreference != "ক্যাশ (Cash)") {
                                        OutlinedTextField(
                                            value = paymentAccountNumber,
                                            onValueChange = { paymentAccountNumber = it },
                                            label = { Text(ContractorStrings.LABEL_PAYMENT_ACCOUNT) },
                                            placeholder = { Text("বিকাশ / নগদ / ব্যাংক হিসাব নম্বর") },
                                            leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = StatusSuccess) },
                                            trailingIcon = if (normalizedMobile.isNotBlank() && paymentAccountNumber != normalizedMobile) {
                                                {
                                                    TextButton(onClick = { paymentAccountNumber = normalizedMobile }) {
                                                        Text("নিজের নম্বর দিন", fontSize = 11.sp)
                                                    }
                                                }
                                            } else null,
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("new_worker_payment_account_input")
                                        )
                                    }

                                    OutlinedTextField(
                                        value = specialNotes,
                                        onValueChange = { specialNotes = it },
                                        label = { Text(if (useEnglish) "Special Skills / Notes" else ContractorStrings.LABEL_SPECIAL_NOTES) },
                                        placeholder = { Text("যেমন: প্লাস্টার, টাইলস ও ফিনিশিং কাজে বিশেষ দক্ষ") },
                                        leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) },
                                        maxLines = 2,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("new_worker_notes_input")
                                    )
                                }
                            }
                        }
                    }

                    // Default Password Security Hint
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (useEnglish) "Auto-Generated Login Credential" else "স্বয়ংক্রিয় লগইন নিরাপত্তা নিয়ম",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (useEnglish) "Initial Password: Last 6 digits of mobile. Mandatory reset on first login."
                                    else "প্রাথমিক পাসওয়ার্ড: মোবাইলের শেষ ৬ সংখ্যা। ১ম লগইনে পরিবর্তন বাধ্যতামূলক।",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // =====================================================================
                // Sticky Bottom Action Bar
                // =====================================================================
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("new_worker_cancel_button")
                        ) {
                            Text(if (useEnglish) "Cancel" else "বাতিল", fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                val wageToStore = if (
                                    selectedDesig != null &&
                                    parsedDailyWage != null &&
                                    abs(parsedDailyWage - selectedDesig.dailyWage) > 0.01
                                ) parsedDailyWage else null

                                val otToStore = if (
                                    selectedDesig != null &&
                                    abs(parsedOtRate - selectedDesig.hourlyOvertimeRate) > 0.01
                                ) parsedOtRate else null

                                viewModel.createWorker(
                                    name = name,
                                    mobile = normalizedMobile,
                                    designationId = selectedDesignationId,
                                    isSupervisor = isSupervisor,
                                    assignedProjects = if (isSupervisor) selectedProjectIds else emptyList(),
                                    profilePhotoUrl = profilePhotoPath,
                                    customDailyWage = wageToStore,
                                    customHourlyOvertimeRate = otToStore,
                                    fatherName = fatherName,
                                    nidNumber = nidNumber,
                                    bloodGroup = selectedBloodGroup,
                                    emergencyContactName = emergencyContactName,
                                    emergencyContactPhone = emergencyContactPhone,
                                    presentAddress = presentAddress,
                                    permanentAddress = permanentAddress,
                                    skillLevel = selectedSkillLevel,
                                    experienceYears = experienceYears,
                                    joiningDate = joiningDate,
                                    paymentMethodPreference = paymentMethodPreference,
                                    paymentAccountNumber = paymentAccountNumber,
                                    specialNotes = specialNotes,
                                    onSuccess = onDismiss
                                )
                            },
                            enabled = isValid,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("new_worker_save_button")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (useEnglish) "Register & Save" else "নিবন্ধন ও সংরক্ষণ করুন",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showQuickAddDesignation) {
        QuickAddDesignationDialog(
            useEnglish = useEnglish,
            onDismiss = { showQuickAddDesignation = false },
            onSave = { bnTitle, enTitle, wage, ot ->
                pendingCreatedDesigName = bnTitle
                viewModel.addDesignation(
                    nameBengali = bnTitle,
                    nameEnglish = enTitle,
                    dailyWage = wage,
                    otRate = ot,
                    onSuccess = { showQuickAddDesignation = false }
                )
            }
        )
    }
}

@Composable
private fun QuickAddDesignationDialog(
    useEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double) -> Unit
) {
    var bnTitle by rememberSaveable { mutableStateOf("") }
    var enTitle by rememberSaveable { mutableStateOf("") }
    var wageText by rememberSaveable { mutableStateOf("") }
    var otText by rememberSaveable { mutableStateOf("100") }

    val parsedWage = ProjectFormInputParser.parseLocalizedDouble(wageText) ?: 0.0
    val parsedOt = ProjectFormInputParser.parseLocalizedDouble(otText) ?: 0.0
    val canSave = bnTitle.trim().length >= 2 && parsedWage > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (useEnglish) "Add New Designation" else "নতুন পদ যোগ করুন",
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bnTitle,
                    onValueChange = { bnTitle = it },
                    label = { Text(if (useEnglish) "Role Title (Bengali) *" else "পদের নাম (বাংলা) *") },
                    placeholder = { Text("যেমন: লিফট ও জেনারেটর মিস্ত্রি") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_desig_bn_input")
                )
                OutlinedTextField(
                    value = enTitle,
                    onValueChange = { enTitle = it },
                    label = { Text(if (useEnglish) "Role Title (Optional)" else "ইংরেজি নাম (ঐচ্ছিক)") },
                    placeholder = { Text("Lift Technician") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wageText,
                        onValueChange = { wageText = it },
                        label = { Text(if (useEnglish) "Daily Wage (৳) *" else "দৈনিক মজুরি *") },
                        placeholder = { Text("১০০০") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_desig_wage_input")
                    )
                    OutlinedTextField(
                        value = otText,
                        onValueChange = { otText = it },
                        label = { Text(if (useEnglish) "OT/hr (৳)" else "ওভারটাইম/ঘণ্টা") },
                        placeholder = { Text("১২৫") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        bnTitle.trim(),
                        enTitle.trim().ifBlank { bnTitle.trim() },
                        parsedWage,
                        parsedOt
                    )
                },
                enabled = canSave,
                modifier = Modifier.testTag("quick_desig_save_button")
            ) {
                Text(if (useEnglish) "Add & Select" else "যুক্ত ও নির্বাচন করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (useEnglish) "Cancel" else "বাতিল")
            }
        }
    )
}

@Composable
private fun ProfessionalFormSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            content()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerDetailsDialog(
    worker: WorkerEntity,
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val desig = uiState.designations.find { it.id == worker.designationId }
    val effectiveDailyWage = worker.effectiveDailyWage(desig)

    val workerAttendances = uiState.attendances.filter { it.workerId == worker.id }
    val presentCount = workerAttendances.count { it.status == com.example.data.model.AttendanceStatus.PRESENT }
    val totalEarned = workerAttendances.sumOf { it.earnedWage }
    val totalPaid = uiState.payments.filter { it.workerId == worker.id }.sumOf { it.amount }
    val dueBalance = (totalEarned - totalPaid).coerceAtLeast(0.0)

    var showFullProfileScreen by remember { mutableStateOf(false) }
    var showEditSupervisorDialog by remember { mutableStateOf(false) }

    val assignedProjects = remember(uiState.projects, worker) {
        val ids = worker.assignedProjectIds.split(",").map { it.trim() }.filter { it.isNotBlank() }
        uiState.projects.filter { it.id in ids }
    }
    val memberDetails = remember(worker, uiState.designations, uiState.projects, uiState.attendances, uiState.payments, uiState.paymentAllocations) {
        com.example.data.repository.ProjectKhataRepository.buildMemberDetails(
            worker = worker,
            designations = uiState.designations,
            projects = uiState.projects,
            attendances = uiState.attendances,
            payments = uiState.payments,
            allocations = uiState.paymentAllocations
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        WorkerProfileAvatar(
                            name = worker.name,
                            photoPathOrUri = worker.profilePhotoUrl,
                            size = 48.dp,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            fallbackTextSize = 18.sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(worker.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(
                                text = "${desig?.nameBengali ?: "সুপারভাইজার"} • ${worker.mobile}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            UniqueIdBadge(
                                code = worker.effectiveUniqueCode(),
                                accentColor = AppRole.SUPERVISOR.adaptiveAccent(),
                                useEnglish = useEnglish
                            )
                        }
                    }
                    StatusChip(
                        text = if (worker.isActive) (if (useEnglish) "Active" else "সক্রিয়") else (if (useEnglish) "Inactive" else "নিষ্ক্রিয়"),
                        backgroundColor = if (worker.isActive) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                        textColor = if (worker.isActive) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Text(
                    text = if (useEnglish) "Wage & Attendance Summary" else "মজুরি ও হাজিরার খতিয়ান",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Present Days" else "উপস্থিত দিন", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${BanglaFormatter.toBanglaDigits(presentCount, useEnglishNums)} দিন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Daily Wage" else "দৈনিক মজুরি", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "৳ ${BanglaFormatter.toBanglaDigits(effectiveDailyWage.toInt(), useEnglishNums)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Total Earned" else "মোট অর্জিত", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "৳ ${BanglaFormatter.toBanglaDigits(totalEarned.toInt(), useEnglishNums)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Net Due" else "বকেয়া মজুরি", fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                            Text(
                                "৳ ${BanglaFormatter.toBanglaDigits(dueBalance.toInt(), useEnglishNums)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (assignedProjects.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (useEnglish) "Assigned Sites (${assignedProjects.size})" else "দায়িত্বপ্রাপ্ত সাইট (${BanglaFormatter.toBanglaDigits(assignedProjects.size, useEnglishNums)})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        assignedProjects.forEach { proj ->
                            StatusChip(
                                text = proj.name,
                                backgroundColor = AppRole.SUPERVISOR.adaptiveContainer(),
                                textColor = AppRole.SUPERVISOR.adaptiveAccent()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showFullProfileScreen = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("supervisor_open_full_profile_btn")
                    ) {
                        Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (useEnglish) "Full Profile" else "বিস্তারিত",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { showEditSupervisorDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("supervisor_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (useEnglish) "Edit Info" else "সম্পাদনা",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.toggleWorkerActive(worker)
                            onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (worker.isActive) (if (useEnglish) "Deactivate" else "নিষ্ক্রিয় করুন")
                            else (if (useEnglish) "Activate" else "সক্রিয় করুন"),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (worker.isActive) StatusDanger else StatusSuccess
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.resetWorkerPassword(worker.id)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (useEnglish) "Reset Pass" else "পাসওয়ার্ড রিসেট",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (showEditSupervisorDialog) {
        WorkerEditDialog(
            member = memberDetails,
            designations = uiState.designations,
            useEnglishNums = useEnglishNums,
            onDismiss = { showEditSupervisorDialog = false },
            onSave = { newName, newDesigId, newMobile, photoPath, updatePhoto, customWage, customOt, updateWages, father, nid, blood, emName, emPhone, presAddr, permAddr, skill, expYears, payPref, payAcc, notes ->
                viewModel.updateWorkerDetails(
                    workerId = worker.id,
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
                    onSuccess = { showEditSupervisorDialog = false }
                )
            }
        )
    }

    if (showFullProfileScreen) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showFullProfileScreen = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            WorkerOrSupervisorDetailedProfileScreen(
                uiState = uiState,
                member = memberDetails,
                assignedProjects = assignedProjects,
                accentColor = AppRole.SUPERVISOR.adaptiveAccent(),
                onBack = { showFullProfileScreen = false },
                onOpenOrganizationProfile = { showFullProfileScreen = false }
            )
        }
    }
}
