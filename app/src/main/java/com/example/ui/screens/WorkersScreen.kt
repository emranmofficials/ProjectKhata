package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DesignationEntity
import com.example.data.model.WorkerEntity
import com.example.ui.components.AnimatedElevatedCard
import com.example.ui.components.SkeletonList
import com.example.ui.components.StatusChip
import com.example.ui.components.WorkerCardSkeleton
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter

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
                    worker.mobile.contains(searchQuery)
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
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(if (worker.isSupervisor) MaterialTheme.colorScheme.primaryContainer else StatusSuccessBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (worker.isSupervisor) Icons.Default.SupervisorAccount else Icons.Default.Engineering,
                                        contentDescription = null,
                                        tint = if (worker.isSupervisor) MaterialTheme.colorScheme.onPrimaryContainer else StatusSuccess,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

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

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${designation?.nameBengali ?: "সাধারণ"} • ৳ ${BanglaFormatter.toBanglaDigits(designation?.dailyWage?.toInt() ?: 0, useEnglishNums)}/দিন",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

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
                                                color = Color(0xFFFEF2F2),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = worker.bloodGroup,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StatusUrgent,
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
                                            color = TextSecondary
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
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    // ১. ব্যক্তিগত ও পরিচয় তথ্য (Personal & Identity)
    var name by rememberSaveable { mutableStateOf("") }
    var fatherName by rememberSaveable { mutableStateOf("") }
    var nidNumber by rememberSaveable { mutableStateOf("") }
    var selectedBloodGroup by rememberSaveable { mutableStateOf("") }

    // ২. যোগাযোগ ও জরুরি তথ্য (Contact & Emergency)
    var mobile by rememberSaveable { mutableStateOf("") }
    var emergencyContactName by rememberSaveable { mutableStateOf("") }
    var emergencyContactPhone by rememberSaveable { mutableStateOf("") }
    var presentAddress by rememberSaveable { mutableStateOf("") }
    var permanentAddress by rememberSaveable { mutableStateOf("") }

    // ৩. পেশাগত পদ, দক্ষতা ও মজুরি (Professional Role, Skill & Joining)
    var selectedDesignationId by rememberSaveable {
        mutableStateOf(
            uiState.designations.firstOrNull {
                if (isSupervisor) it.nameBengali.contains("সুপারভাইজার") else !it.nameBengali.contains("সুপারভাইজার")
            }?.id ?: uiState.designations.firstOrNull()?.id ?: ""
        )
    }
    var selectedSkillLevel by rememberSaveable { mutableStateOf("দক্ষ (Skilled)") }
    var experienceYears by rememberSaveable { mutableStateOf(3) }
    var joiningDate by rememberSaveable { mutableStateOf(BanglaFormatter.todayIsoDate()) }

    // ৪. পেমেন্ট মাধ্যম ও অতিরিক্ত নোট (Payment Preference & Notes)
    var paymentMethodPreference by rememberSaveable { mutableStateOf("ক্যাশ (Cash)") }
    var paymentAccountNumber by rememberSaveable { mutableStateOf("") }
    var specialNotes by rememberSaveable { mutableStateOf("") }

    val bloodGroups = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")
    val skillLevels = listOf("ওস্তাদ / সিনিয়র", "দক্ষ (Skilled)", "সহকারী / শিক্ষানবিশ")
    val paymentMethods = listOf("ক্যাশ (Cash)", "বিকাশ (bKash)", "নগদ (Nagad)", "রকেট (Rocket)", "ব্যাংক হিসাব")

    val selectedDesig = uiState.designations.find { it.id == selectedDesignationId }
    val cleanMobile = mobile.trim()
    val isMobileValid = cleanMobile.length == 11 && cleanMobile.all { it.isDigit() } && cleanMobile.startsWith("01")
    val isNidValid = nidNumber.isBlank() || (nidNumber.trim().all { it.isDigit() } && nidNumber.trim().length in listOf(10, 13, 17))
    val isValid = name.trim().length >= 2 && isMobileValid && selectedDesignationId.isNotBlank() && isNidValid

    val avatarInitial = name.trim().firstOrNull()?.toString() ?: if (isSupervisor) "সু" else "শ্র"

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .fillMaxHeight(0.92f)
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
                // Top Professional Header Banner with Live Avatar & Role Badge
                // =====================================================================
                Surface(
                    color = NavyPrimary,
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
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = avatarInitial,
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isSupervisor) {
                                        if (useEnglish) "Supervisor Registration Form" else "নতুন সুপারভাইজার নিবন্ধন ফর্ম"
                                    } else {
                                        if (useEnglish) "Worker Registration Form" else "নতুন শ্রমিক নিবন্ধন ফর্ম"
                                    },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                                Text(
                                    text = if (name.isNotBlank()) {
                                        "${name.trim()} • ${selectedDesig?.nameBengali ?: "পদ নির্বাচন করুন"}"
                                    } else {
                                        if (useEnglish) "Complete official profile, wage & emergency records"
                                        else "পরিচয়, জরুরি যোগাযোগ, দক্ষতা ও মজুরির পূর্ণাঙ্গ প্রোফাইল"
                                    },
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "বন্ধ করুন",
                                tint = Color.White
                            )
                        }
                    }
                }

                // =====================================================================
                // Scrollable 4-Section Form Body
                // =====================================================================
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // -----------------------------------------------------------------
                    // Section 1: ১. ব্যক্তিগত ও পরিচয় তথ্য (Personal & Identity)
                    // -----------------------------------------------------------------
                    ProfessionalFormSectionCard(
                        icon = Icons.Default.Badge,
                        title = if (useEnglish) "1. Personal & Identity Details" else com.example.util.ContractorStrings.FORM_SECTION_PERSONAL,
                        subtitle = if (useEnglish) "Official name, father's name, NID & blood group" else "শ্রমিকের নাম, পিতার নাম, এনআইডি ও রক্তের গ্রুপ"
                    ) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(if (useEnglish) "Full Name *" else com.example.util.ContractorStrings.LABEL_FULL_NAME) },
                            placeholder = { Text("যেমন: মোঃ কালাম মিয়া") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = NavyPrimary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_name_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = fatherName,
                            onValueChange = { fatherName = it },
                            label = { Text(if (useEnglish) "Father's / Guardian's Name" else com.example.util.ContractorStrings.LABEL_FATHER_NAME) },
                            placeholder = { Text("যেমন: আলহাজ্ব করিম উদ্দিন") },
                            leadingIcon = { Icon(Icons.Default.FamilyRestroom, contentDescription = null, tint = TextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_father_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = nidNumber,
                            onValueChange = { input ->
                                if (input.length <= 17 && input.all { it.isDigit() }) {
                                    nidNumber = input
                                }
                            },
                            label = { Text(if (useEnglish) "NID / Birth Reg No. (10/13/17 digits)" else com.example.util.ContractorStrings.LABEL_NID_NUMBER) },
                            placeholder = { Text("১০, ১৩ বা ১৭ সংখ্যার নম্বর") },
                            leadingIcon = { Icon(Icons.Default.CreditCard, contentDescription = null, tint = TextSecondary) },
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

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (useEnglish) "Blood Group (For Site Safety)" else "${com.example.util.ContractorStrings.LABEL_BLOOD_GROUP} (সাইট নিরাপত্তার জন্য)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            bloodGroups.forEach { bg ->
                                val isSelected = selectedBloodGroup == bg
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        selectedBloodGroup = if (isSelected) "" else bg
                                    },
                                    label = {
                                        Text(
                                            text = bg,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFFFEF2F2),
                                        selectedLabelColor = StatusUrgent
                                    ),
                                    modifier = Modifier.testTag("blood_group_chip_$bg")
                                )
                            }
                        }
                    }

                    // -----------------------------------------------------------------
                    // Section 2: ২. যোগাযোগ ও জরুরি তথ্য (Contact & Emergency)
                    // -----------------------------------------------------------------
                    ProfessionalFormSectionCard(
                        icon = Icons.Default.ContactPhone,
                        title = if (useEnglish) "2. Contact & Emergency Info" else com.example.util.ContractorStrings.FORM_SECTION_CONTACT,
                        subtitle = if (useEnglish) "Login mobile number, emergency contact & address" else "লগইন মোবাইল নম্বর, জরুরি যোগাযোগ ও ঠিকানা"
                    ) {
                        OutlinedTextField(
                            value = mobile,
                            onValueChange = { input ->
                                if (input.length <= 11 && input.all { it.isDigit() }) {
                                    mobile = input
                                }
                            },
                            label = { Text(if (useEnglish) "Mobile Number (11 Digits) *" else com.example.util.ContractorStrings.LABEL_MOBILE) },
                            placeholder = { Text("017XXXXXXXX") },
                            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = NavyPrimary) },
                            trailingIcon = {
                                Text(
                                    text = "${BanglaFormatter.toBanglaDigits(cleanMobile.length, useEnglishNums)}/${BanglaFormatter.toBanglaDigits(11, useEnglishNums)}",
                                    fontSize = 11.sp,
                                    color = if (isMobileValid) StatusSuccess else TextMuted,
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
                                    color = if (mobile.isNotEmpty() && !isMobileValid) StatusUrgent else TextMuted
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_mobile_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = emergencyContactName,
                                onValueChange = { emergencyContactName = it },
                                label = { Text(if (useEnglish) "Emergency Person" else "জরুরি যোগাযোগের ব্যক্তি") },
                                placeholder = { Text("যেমন: স্ত্রী / ভাই") },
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

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = presentAddress,
                            onValueChange = { presentAddress = it },
                            label = { Text(if (useEnglish) "Present Address" else com.example.util.ContractorStrings.LABEL_PRESENT_ADDRESS) },
                            placeholder = { Text("যেমন: কুড়িল বিশ্বরোড, ভাটারা, ঢাকা") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = TextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_present_address_input")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = permanentAddress,
                            onValueChange = { permanentAddress = it },
                            label = { Text(if (useEnglish) "Permanent Address / Home District" else com.example.util.ContractorStrings.LABEL_PERMANENT_ADDRESS) },
                            placeholder = { Text("যেমন: পীরগঞ্জ, রংপুর") },
                            leadingIcon = { Icon(Icons.Default.Home, contentDescription = null, tint = TextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_permanent_address_input")
                        )
                    }

                    // -----------------------------------------------------------------
                    // Section 3: ৩. পেশাগত পদ, দক্ষতা ও মজুরি (Role, Skill & Wage Preview)
                    // -----------------------------------------------------------------
                    ProfessionalFormSectionCard(
                        icon = Icons.Default.Engineering,
                        title = if (useEnglish) "3. Designation, Skill & Wage Rate" else com.example.util.ContractorStrings.FORM_SECTION_PROFESSIONAL,
                        subtitle = if (useEnglish) "Select trade designation, skill tier & experience" else "পদ নির্বাচন করলে স্বয়ংক্রিয়ভাবে দৈনিক, অর্ধদিবস ও ওভারটাইম হার নির্ধারিত হবে"
                    ) {
                        Text(
                            text = if (useEnglish) "Select Designation *" else "পদ ও মজুরি হার নির্বাচন করুন *",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.designations.forEach { d ->
                                val isSelected = selectedDesignationId == d.id
                                Surface(
                                    color = if (isSelected) Color(0xFFEFF6FF) else Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(12.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) NavyPrimary else BorderLight
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedDesignationId = d.id }
                                        .testTag("designation_option_${d.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { selectedDesignationId = d.id }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = d.nameBengali,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) NavyPrimary else TextPrimary
                                            )
                                            Text(
                                                text = "দৈনিক: ৳ ${BanglaFormatter.toBanglaDigits(d.dailyWage.toInt(), useEnglishNums)} • অর্ধদিবস: ৳ ${BanglaFormatter.toBanglaDigits((d.dailyWage / 2).toInt(), useEnglishNums)} • OT: ৳ ${BanglaFormatter.toBanglaDigits(d.hourlyOvertimeRate.toInt(), useEnglishNums)}/ঘণ্টা",
                                                fontSize = 12.sp,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Live Read-Only Wage Summary Banner
                        selectedDesig?.let { desig ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = Color(0xFFF0FDF4),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBBF7D0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("দৈনিক মজুরি", fontSize = 11.sp, color = TextSecondary)
                                        Text(
                                            text = BanglaFormatter.formatTaka(desig.dailyWage, useEnglishNums),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.sp,
                                            color = StatusSuccess
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("অর্ধদিবস (৫০%)", fontSize = 11.sp, color = TextSecondary)
                                        Text(
                                            text = BanglaFormatter.formatTaka(desig.dailyWage / 2.0, useEnglishNums),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = NavyPrimary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("ওভারটাইম/ঘণ্টা", fontSize = 11.sp, color = TextSecondary)
                                        Text(
                                            text = BanglaFormatter.formatTaka(desig.hourlyOvertimeRate, useEnglishNums),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color(0xFF0D9488)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Skill Level Selector Chips
                        Text(
                            text = if (useEnglish) "Skill Level" else com.example.util.ContractorStrings.LABEL_SKILL_LEVEL,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            skillLevels.forEach { level ->
                                val selected = selectedSkillLevel == level
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedSkillLevel = level },
                                    label = {
                                        Text(
                                            text = level,
                                            fontSize = 11.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StatusInfoBg,
                                        selectedLabelColor = NavyPrimary
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Experience Years Stepper & Joining Date
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "কমান", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        IconButton(
                                            onClick = { if (experienceYears < 50) experienceYears++ },
                                            modifier = Modifier.size(40.dp)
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
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("new_worker_joining_date_input")
                            )
                        }
                    }

                    // -----------------------------------------------------------------
                    // Section 4: ৪. পেমেন্ট মাধ্যম ও নিরাপত্তা (Payment Preference & Notes)
                    // -----------------------------------------------------------------
                    ProfessionalFormSectionCard(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = if (useEnglish) "4. Payment Preference & Security" else com.example.util.ContractorStrings.FORM_SECTION_PAYMENT,
                        subtitle = if (useEnglish) "Preferred wage payout channel & special skill notes" else "মজুরি পরিশোধের মাধ্যম, মোবাইল ব্যাংকিং নম্বর ও বিশেষ নোট"
                    ) {
                        Text(
                            text = if (useEnglish) "Preferred Payment Method" else com.example.util.ContractorStrings.LABEL_PAYMENT_PREF,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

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
                                            paymentAccountNumber = cleanMobile
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = method,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StatusSuccessBg,
                                        selectedLabelColor = StatusSuccess
                                    )
                                )
                            }
                        }

                        if (paymentMethodPreference != "ক্যাশ (Cash)") {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = paymentAccountNumber,
                                onValueChange = { paymentAccountNumber = it },
                                label = { Text(com.example.util.ContractorStrings.LABEL_PAYMENT_ACCOUNT) },
                                placeholder = { Text("বিকাশ / নগদ / ব্যাংক হিসাব নম্বর") },
                                leadingIcon = { Icon(Icons.Default.Payments, contentDescription = null, tint = StatusSuccess) },
                                trailingIcon = if (cleanMobile.isNotBlank() && paymentAccountNumber != cleanMobile) {
                                    {
                                        TextButton(onClick = { paymentAccountNumber = cleanMobile }) {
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

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedTextField(
                            value = specialNotes,
                            onValueChange = { specialNotes = it },
                            label = { Text(if (useEnglish) "Special Skills / Notes" else com.example.util.ContractorStrings.LABEL_SPECIAL_NOTES) },
                            placeholder = { Text("যেমন: প্লাস্টার, টাইলস ও ফিনিশিং কাজে বিশেষ দক্ষ") },
                            leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null, tint = TextSecondary) },
                            maxLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_worker_notes_input")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Default Password Advice (PRD CT-W2)
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFEFF6FF))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VerifiedUser,
                                    contentDescription = null,
                                    tint = NavyPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = if (useEnglish) "Auto-Generated Login Credential" else "স্বয়ংক্রিয় লগইন নিরাপত্তা নিয়ম",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = NavyPrimary
                                    )
                                    Text(
                                        text = if (useEnglish) "Initial Password: Last 6 digits of mobile. Mandatory reset on first login."
                                        else "প্রাথমিক পাসওয়ার্ড: মোবাইলের শেষ ৬ সংখ্যা। ১ম লগইনে পরিবর্তন বাধ্যতামূলক।",
                                        fontSize = 11.sp,
                                        color = NavyPrimary
                                    )
                                }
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
                                viewModel.createWorker(
                                    name = name,
                                    mobile = cleanMobile,
                                    designationId = selectedDesignationId,
                                    isSupervisor = isSupervisor,
                                    assignedProjects = emptyList(),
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
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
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
        border = androidx.compose.foundation.BorderStroke(1.dp, BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = NavyPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = NavyPrimary
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
            }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = BorderLight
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

    val workerAttendances = uiState.attendances.filter { it.workerId == worker.id }
    val presentCount = workerAttendances.count { it.status == com.example.data.model.AttendanceStatus.PRESENT }
    val halfDayCount = workerAttendances.count { it.status == com.example.data.model.AttendanceStatus.HALF_DAY }
    val totalEarned = workerAttendances.sumOf { it.earnedWage }
    val totalPaid = uiState.payments.filter { it.workerId == worker.id }.sumOf { it.amount }
    val dueBalance = (totalEarned - totalPaid).coerceAtLeast(0.0)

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
                    Column {
                        Text(worker.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(worker.mobile, fontSize = 13.sp, color = TextSecondary)
                    }
                    StatusChip(
                        text = if (worker.isActive) (if (useEnglish) "Active" else "সক্রিয়") else (if (useEnglish) "Inactive" else "নিষ্ক্রিয়"),
                        backgroundColor = if (worker.isActive) StatusSuccessBg else Color(0xFFF1F5F9),
                        textColor = if (worker.isActive) StatusSuccess else TextMuted
                    )
                }

                Divider(modifier = Modifier.padding(vertical = 12.dp))

                // Stats Grid
                Text(
                    text = if (useEnglish) "Wage & Attendance Summary" else "মজুরি ও হাজিরার খতিয়ান",
                    fontWeight = FontWeight.Bold,
                    color = NavyPrimary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Present Days" else "উপস্থিত দিন", fontSize = 11.sp, color = TextSecondary)
                            Text(
                                "${BanglaFormatter.toBanglaDigits(presentCount, useEnglishNums)} দিন",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Daily Wage" else "দৈনিক মজুরি", fontSize = 11.sp, color = TextSecondary)
                            Text(
                                "৳ ${BanglaFormatter.toBanglaDigits(desig?.dailyWage?.toInt() ?: 0, useEnglishNums)}",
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
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8FAFC))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Total Earned" else "মোট অর্জিত", fontSize = 11.sp, color = TextSecondary)
                            Text(
                                "৳ ${BanglaFormatter.toBanglaDigits(totalEarned.toInt(), useEnglishNums)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = NavyPrimary
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(if (useEnglish) "Net Due" else "বকেয়া মজুরি", fontSize = 11.sp, color = Color(0xFFDC2626))
                            Text(
                                "৳ ${BanglaFormatter.toBanglaDigits(dueBalance.toInt(), useEnglishNums)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFFDC2626)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Actions (CT-20 Deactivation, Password Reset)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.toggleWorkerActive(worker)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (worker.isActive) (if (useEnglish) "Deactivate" else "নিষ্ক্রিয় করুন")
                            else (if (useEnglish) "Activate" else "পুনরায় সক্রিয় করুন"),
                            fontSize = 12.sp,
                            color = if (worker.isActive) Color(0xFFDC2626) else Color(0xFF16A34A)
                        )
                    }

                    Button(
                        onClick = {
                            viewModel.showSnackbar("পাসওয়ার্ড রিসেট করা হয়েছে (${worker.mobile.takeLast(6)})")
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (useEnglish) "Reset Password" else "পাসওয়ার্ড রিসেট", fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
