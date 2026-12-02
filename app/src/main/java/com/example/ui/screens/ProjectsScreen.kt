package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.*
import com.example.ui.components.AnimatedElevatedCard
import com.example.ui.components.GeofenceLocationPicker
import com.example.ui.components.ProjectCardSkeleton
import com.example.ui.components.SkeletonList
import com.example.ui.components.StatusChip
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.effectiveUniqueCode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectsScreen(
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

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilterStatusName by rememberSaveable { mutableStateOf<String?>(null) }
    val selectedFilterStatus = selectedFilterStatusName?.let { name ->
        ProjectStatus.entries.find { it.name == name }
    }
    var showNewProjectDialog by rememberSaveable { mutableStateOf(false) }
    var selectedProjectIdForDetails by rememberSaveable { mutableStateOf<String?>(null) }

    val isAddingProject = showNewProjectDialog || currentSubRoute == "new_project"
    val activeDetailProjectId = when {
        currentSubRoute.startsWith("project_details:") -> currentSubRoute.removePrefix("project_details:")
        else -> selectedProjectIdForDetails
    }
    val selectedProjectForDetails = activeDetailProjectId?.let { id ->
        uiState.projects.find { it.id == id }
    }

    val filteredProjects = remember(uiState.projects, searchQuery, selectedFilterStatus) {
        uiState.projects.filter { project ->
            val matchesSearch = project.name.contains(searchQuery, ignoreCase = true) ||
                    project.siteAddress.contains(searchQuery, ignoreCase = true) ||
                    project.effectiveUniqueCode().contains(searchQuery, ignoreCase = true)
            val matchesStatus = selectedFilterStatus == null || project.status == selectedFilterStatus
            matchesSearch && matchesStatus
        }
    }
    val clientsById = remember(uiState.clients) { uiState.clients.associateBy { it.id } }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    showNewProjectDialog = true
                    onPushSubRoute("new_project")
                },
                icon = { Icon(Icons.Default.Add, contentDescription = "নতুন প্রজেক্ট") },
                text = { Text(if (useEnglish) "New Project" else "নতুন প্রজেক্ট") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("new_project_fab")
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

            // Search Bar with instant Clear button
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (useEnglish) "Search projects by name, address..." else "প্রজেক্টের নাম বা ঠিকানা দিয়ে খুঁজুন...") },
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("project_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Horizontally Scrollable Filter Chips (prevents clipping on narrow screens / large font scales)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilterStatus == null,
                    onClick = { selectedFilterStatusName = null },
                    label = { Text(if (useEnglish) "All" else "সব") }
                )
                FilterChip(
                    selected = selectedFilterStatus == ProjectStatus.ACTIVE,
                    onClick = { selectedFilterStatusName = ProjectStatus.ACTIVE.name },
                    label = { Text(ProjectStatus.ACTIVE.banglaLabel) }
                )
                FilterChip(
                    selected = selectedFilterStatus == ProjectStatus.PLANNING,
                    onClick = { selectedFilterStatusName = ProjectStatus.PLANNING.name },
                    label = { Text(ProjectStatus.PLANNING.banglaLabel) }
                )
                FilterChip(
                    selected = selectedFilterStatus == ProjectStatus.COMPLETED,
                    onClick = { selectedFilterStatusName = ProjectStatus.COMPLETED.name },
                    label = { Text(ProjectStatus.COMPLETED.banglaLabel) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Projects List
            if (uiState.isLoading || uiState.isProjectsLoading) {
                SkeletonList(count = 4, spacing = 12.dp) {
                    ProjectCardSkeleton()
                }
            } else if (filteredProjects.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (useEnglish) "No matching projects found" else "কোনো প্রজেক্ট পাওয়া যায়নি",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 15.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                    items(filteredProjects, key = { it.id }) { project ->
                        val client = clientsById[project.clientId]
                        val supervisorsAssigned = remember(uiState.workers, project.id) {
                            uiState.workers.filter {
                                it.isSupervisor && it.assignedProjectIds.split(",").contains(project.id)
                            }
                        }

                        AnimatedElevatedCard(
                            onClick = {
                                selectedProjectIdForDetails = project.id
                                onPushSubRoute("project_details:${project.id}")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("project_item_${project.id}")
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
                                        fontSize = 16.sp,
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
                                            ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                                            ProjectStatus.PAUSED -> StatusWarningBg
                                        },
                                        textColor = when (project.status) {
                                            ProjectStatus.ACTIVE -> StatusSuccess
                                            ProjectStatus.PLANNING -> StatusInfo
                                            ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                                            ProjectStatus.PAUSED -> StatusWarning
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                UniqueIdBadge(
                                    code = project.effectiveUniqueCode(),
                                    compact = true,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    useEnglish = useEnglish
                                )

                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${if (useEnglish) "Type: " else "ধরন: "}${project.type.banglaLabel} • ${
                                            if (useEnglish) project.materialScope.englishLabel else project.materialScope.banglaLabel
                                        }",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${if (useEnglish) "Geofence: " else "জিওফেন্স: "}${BanglaFormatter.toBanglaDigits(project.geofenceRadiusMeters, useEnglishNums)}মি",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                if (project.laborBillingMode != LaborBillingMode.NOT_APPLICABLE) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val laborDetailSuffix = when (project.laborBillingMode) {
                                        LaborBillingMode.PER_HEAD -> if (project.laborPerHeadRate > 0.0) {
                                            " (${BanglaFormatter.formatTaka(project.laborPerHeadRate, useEnglishNums)}/${if (useEnglish) "head" else "জন"})"
                                        } else ""
                                        LaborBillingMode.SETTLEMENT -> if (project.laborSettlementStages > 0) {
                                            " (${BanglaFormatter.toBanglaDigits(project.laborSettlementStages, useEnglishNums)} ${if (useEnglish) "stages" else "ধাপ"})"
                                        } else ""
                                        LaborBillingMode.NOT_APPLICABLE -> ""
                                    }
                                    Text(
                                        text = "${if (useEnglish) "Client Labor Bill: " else "লেবার বিল (ক্লায়েন্ট): "}${
                                            if (useEnglish) project.laborBillingMode.englishLabel else project.laborBillingMode.banglaLabel
                                        }$laborDetailSuffix",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                } else if (project.type == ProjectType.ROJ && project.laborPerHeadRate > 0.0) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${if (useEnglish) "Per-Head Labor Rate: " else "মাথা পিছু লেবার বিল: "}${
                                            BanglaFormatter.formatTaka(project.laborPerHeadRate, useEnglishNums)
                                        }/${if (useEnglish) "head" else "জন"}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${if (useEnglish) "Client: " else "ক্লায়েন্ট: "}${client?.name ?: "অজানা"} (${client?.mobile ?: ""})",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${if (useEnglish) "Start: " else "শুরু: "}${BanglaFormatter.formatBanglaDate(project.startDate, useEnglishNums)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${if (useEnglish) "Supervisors: " else "সুপারভাইজার: "}${
                                        if (supervisorsAssigned.isEmpty()) (if (useEnglish) "None assigned" else "কেউ নির্ধারিত নেই")
                                        else supervisorsAssigned.joinToString(", ") { it.name }
                                    }",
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
        }
    }

    // Full-screen AddProjectScreen (Captures name, client info, and location picker)
    if (isAddingProject) {
        Dialog(
            onDismissRequest = {
                showNewProjectDialog = false
                onPopSubRoute()
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            AddProjectScreen(
                viewModel = viewModel,
                onNavigateBack = {
                    showNewProjectDialog = false
                    onPopSubRoute()
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    // Modal: Project Details (CT-P3, CT-P4, CT-P5)
    selectedProjectForDetails?.let { project ->
        ProjectDetailsDialog(
            project = project,
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = {
                selectedProjectIdForDetails = null
                onPopSubRoute()
            }
        )
    }
}

/**
 * New Project Dialog implementing PRD CT-P2 requirements
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectDialog(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val useEnglish = uiState.isEnglishLanguage
    var name by remember { mutableStateOf("") }
    var projectType by remember { mutableStateOf(ProjectType.SQFT) }
    var address by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf(23.8103) }
    var longitude by remember { mutableStateOf(90.4125) }
    var geofenceRadius by remember { mutableStateOf(150) }
    var clientName by remember { mutableStateOf("") }
    var clientMobile by remember { mutableStateOf("") }
    var totalAreaOrValue by remember { mutableStateOf("") }
    var rateOrMilestone by remember { mutableStateOf("") }

    val isValid = name.isNotBlank() && address.isNotBlank() && clientName.isNotBlank() &&
            clientMobile.length >= 11

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.92f)
            .testTag("new_project_dialog")
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (useEnglish) "Create New Project" else "নতুন প্রজেক্ট তৈরি করুন",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Section 1: Project Info
                Text(
                    text = if (useEnglish) "1. Project Information" else "১. প্রজেক্টের তথ্য",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (useEnglish) "Project Name *" else "প্রজেক্টের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (useEnglish) "Project Contract Type *" else "প্রজেক্টের ধরন *",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProjectType.entries.forEach { type ->
                        FilterChip(
                            selected = projectType == type,
                            onClick = { projectType = type },
                            label = { Text(type.banglaLabel) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (useEnglish) "Site Address *" else "সাইটের বিস্তারিত ঠিকানা *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Section 2: Location & Geofence (CT-05)
                Text(
                    text = if (useEnglish) "2. Site Location & Geofence *" else "২. সাইট লোকেশন ও জিও-ফেন্স সীমা *",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                GeofenceLocationPicker(
                    latitude = latitude,
                    longitude = longitude,
                    radiusMeters = geofenceRadius,
                    onLocationChanged = { lat, lon ->
                        latitude = lat
                        longitude = lon
                    },
                    onRadiusChanged = { geofenceRadius = it },
                    useEnglish = useEnglish
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Section 3: Client Info (CT-06)
                Text(
                    text = if (useEnglish) "3. Client Information *" else "৩. ক্লায়েন্টের তথ্য *",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )
                Text(
                    text = if (useEnglish) "If mobile exists, project attaches to existing client profile."
                    else "এই মোবাইল আগে থাকলে বিদ্যমান ক্লায়েন্টের সাথে যুক্ত হবে।",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text(if (useEnglish) "Client Name *" else "ক্লায়েন্টের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = clientMobile,
                    onValueChange = { clientMobile = it },
                    label = { Text(if (useEnglish) "Client Mobile (11 Digits) *" else "ক্লায়েন্টের মোবাইল (১১ সংখ্যা) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = totalAreaOrValue,
                        onValueChange = { totalAreaOrValue = it },
                        label = { Text(if (projectType == ProjectType.SQFT) "মোট এরিয়া (sqft)" else "চুক্তি মূল্য (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rateOrMilestone,
                        onValueChange = { rateOrMilestone = it },
                        label = { Text(if (projectType == ProjectType.SQFT) "প্রতি sqft দর (৳)" else "মাইলস্টোন সংখ্যা") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        viewModel.createProject(
                            name = name,
                            type = projectType,
                            siteAddress = address,
                            latitude = latitude,
                            longitude = longitude,
                            geofenceRadius = geofenceRadius,
                            clientName = clientName,
                            clientMobile = clientMobile,
                            totalAreaOrValue = totalAreaOrValue.toDoubleOrNull() ?: 0.0,
                            rateOrMilestones = rateOrMilestone.toDoubleOrNull() ?: 0.0,
                            onSuccess = onDismiss
                        )
                    },
                    enabled = isValid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_new_project_button")
                ) {
                    Text(
                        text = if (useEnglish) "Create Project" else "প্রজেক্ট তৈরি করুন",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Detailed Project View Modal (CT-P3, CT-P4, CT-P5)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectDetailsDialog(
    project: ProjectEntity,
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val client = uiState.clients.find { it.id == project.clientId }
    val assignedSupervisors = uiState.workers.filter {
        it.isSupervisor && it.assignedProjectIds.split(",").contains(project.id)
    }

    var showStatusBottomSheet by remember { mutableStateOf(false) }
    var showSupervisorAssignSheet by remember { mutableStateOf(false) }
    var showEditSettingsDialog by remember { mutableStateOf(false) }
    var showDailyAttendanceDialog by remember { mutableStateOf(false) }
    var showBillLedgerDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.9f)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = project.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                UniqueIdBadge(
                    code = project.effectiveUniqueCode(),
                    label = if (useEnglish) "Project ID" else "প্রজেক্ট আইডি",
                    accentColor = MaterialTheme.colorScheme.primary,
                    useEnglish = useEnglish
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Hero Status & Type
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(
                        text = "${if (useEnglish) "Type: " else "ধরন: "}${project.type.banglaLabel}",
                        backgroundColor = StatusInfoBg,
                        textColor = StatusInfo
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(
                            text = project.status.banglaLabel,
                            backgroundColor = when (project.status) {
                                ProjectStatus.ACTIVE -> StatusSuccessBg
                                ProjectStatus.PLANNING -> StatusInfoBg
                                ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                                ProjectStatus.PAUSED -> StatusWarningBg
                            },
                            textColor = when (project.status) {
                                ProjectStatus.ACTIVE -> StatusSuccess
                                ProjectStatus.PLANNING -> StatusInfo
                                ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                                ProjectStatus.PAUSED -> StatusWarning
                            }
                        )
                        IconButton(onClick = { showStatusBottomSheet = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "স্ট্যাটাস পরিবর্তন", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusChip(
                        text = if (useEnglish) project.materialScope.englishLabel else project.materialScope.banglaLabel,
                        backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                        textColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    if (project.laborBillingMode != LaborBillingMode.NOT_APPLICABLE) {
                        val useEnglishNums = uiState.isEnglishNumerals
                        val detailText = when (project.laborBillingMode) {
                            LaborBillingMode.PER_HEAD -> if (project.laborPerHeadRate > 0.0) {
                                " (${BanglaFormatter.formatTaka(project.laborPerHeadRate, useEnglishNums)}/${if (useEnglish) "head" else "জন"})"
                            } else ""
                            LaborBillingMode.SETTLEMENT -> if (project.laborSettlementStages > 0) {
                                " (${BanglaFormatter.toBanglaDigits(project.laborSettlementStages, useEnglishNums)} ${if (useEnglish) "stages" else "ধাপ"})"
                            } else ""
                            LaborBillingMode.NOT_APPLICABLE -> ""
                        }
                        StatusChip(
                            text = "${if (useEnglish) "Labor Bill: " else "লেবার বিল: "}${
                                if (useEnglish) project.laborBillingMode.englishLabel else project.laborBillingMode.banglaLabel
                            }$detailText",
                            backgroundColor = StatusSuccessBg,
                            textColor = StatusSuccess
                        )
                    } else if (project.type == ProjectType.ROJ && project.laborPerHeadRate > 0.0) {
                        StatusChip(
                            text = "${if (useEnglish) "Per Head: " else "মাথা পিছু: "}${
                                BanglaFormatter.formatTaka(project.laborPerHeadRate, uiState.isEnglishNumerals)
                            }/${if (useEnglish) "head" else "জন"}",
                            backgroundColor = StatusSuccessBg,
                            textColor = StatusSuccess
                        )
                    }
                }

                if (project.advancePaymentAmount > 0.0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${if (useEnglish) "Advance Received: " else "অ্যাডভান্স পরিমাণ: "}${
                            BanglaFormatter.formatTaka(project.advancePaymentAmount, uiState.isEnglishNumerals)
                        }",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                // Client Labor Bill Summary Card (auto-calculated from project's per-head rate)
                val clientBillSummary = remember(
                    project,
                    uiState.attendances,
                    uiState.materials,
                    uiState.siteExpenses,
                    uiState.clientPayments
                ) {
                    com.example.util.ClientBillCalculator.calculateProjectClientBill(
                        project = project,
                        attendances = uiState.attendances,
                        materials = uiState.materials,
                        siteExpenses = uiState.siteExpenses,
                        clientPayments = uiState.clientPayments
                    )
                }
                if (clientBillSummary.isPerHeadBilling && clientBillSummary.perHeadRate > 0.0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusSuccessBg,
                        border = BorderStroke(1.dp, StatusSuccess.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (useEnglish) "Auto-Calculated Client Labor Bill" else "ক্লায়েন্টের কাছে তৈরি লেবার বিল (মাথা পিছু)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusSuccess
                            )
                            Text(
                                text = BanglaFormatter.formatTaka(clientBillSummary.clientLaborBill, uiState.isEnglishNumerals),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = StatusSuccess
                            )
                            Text(
                                text = if (useEnglish) {
                                    "${com.example.util.ClientBillCalculator.formatHeadUnits(clientBillSummary.effectiveHeadUnits, uiState.isEnglishNumerals)} head-days (Full: ${clientBillSummary.fullPresentHeadcount}, Half: ${clientBillSummary.halfDayHeadcount}) × ${BanglaFormatter.formatTaka(clientBillSummary.perHeadRate, uiState.isEnglishNumerals)}/head"
                                } else {
                                    "মোট কার্যকর হাজিরা: ${com.example.util.ClientBillCalculator.formatHeadUnits(clientBillSummary.effectiveHeadUnits, uiState.isEnglishNumerals)} জন (পূর্ণ ${BanglaFormatter.toBanglaDigits(clientBillSummary.fullPresentHeadcount, uiState.isEnglishNumerals)}, অর্ধদিবস ${BanglaFormatter.toBanglaDigits(clientBillSummary.halfDayHeadcount, uiState.isEnglishNumerals)}) × ${BanglaFormatter.formatTaka(clientBillSummary.perHeadRate, uiState.isEnglishNumerals)}/জন"
                                },
                                fontSize = 11.sp,
                                color = StatusSuccess.copy(alpha = 0.9f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Quick PRD Action Row: Edit Settings (CT-P6), Daily Attendance (CT-10), Bill Ledger & PDF (CT-C9)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { showEditSettingsDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("project_detail_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (useEnglish) "Edit" else "সেটিংস",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalButton(
                        onClick = { showDailyAttendanceDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("project_detail_attendance_btn")
                    ) {
                        Icon(Icons.Default.FactCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (useEnglish) "Attend." else "হাজিরা",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = { showBillLedgerDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("project_detail_bill_pdf_btn")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (useEnglish) "Bill PDF" else "বিল PDF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                // Client Card (CT-P3)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (useEnglish) "Client Details" else "ক্লায়েন্ট তথ্য",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = client?.name ?: "অজানা ক্লায়েন্ট",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        client?.let { c ->
                            Spacer(modifier = Modifier.height(4.dp))
                            UniqueIdBadge(
                                code = c.effectiveUniqueCode(),
                                compact = true,
                                accentColor = AppRole.CLIENT.adaptiveAccent(),
                                useEnglish = useEnglish
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = client?.mobile ?: "",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            client?.mobile?.let { phone ->
                                OutlinedButton(
                                    onClick = {
                                        com.example.util.VoucherPhotoStorage.safeDialPhone(context, phone)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "কল", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (useEnglish) "Call" else "কল")
                                }
                                OutlinedButton(
                                    onClick = {
                                        com.example.util.VoucherPhotoStorage.safeSendSms(context, phone)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) {
                                    Icon(Icons.Default.Message, contentDescription = "মেসেজ", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (useEnglish) "SMS" else "মেসেজ")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Location, Structure & Notes Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (useEnglish) "Site Location & Specifications" else "সাইট লোকেশন ও বিবরণ",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = project.siteAddress,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (project.buildingSpec.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${if (useEnglish) "Structure: " else "ভবনের বিবরণ: "}${project.buildingSpec}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (project.projectNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${if (useEnglish) "Notes: " else "বিশেষ নোট: "}${project.projectNotes}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "জিওফেন্স সীমা: ${BanglaFormatter.toBanglaDigits(project.geofenceRadiusMeters, uiState.isEnglishNumerals)} মিটার",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Supervisors List & Assignment (CT-P5)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (useEnglish) "Assigned Supervisors" else "দায়িত্বপ্রাপ্ত সুপারভাইজার",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { showSupervisorAssignSheet = true },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (useEnglish) "+ Assign" else "+ অ্যাসাইন করুন", color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (assignedSupervisors.isEmpty()) {
                    Text(
                        text = if (useEnglish) "No supervisor assigned yet" else "এই প্রজেক্টে কোনো সুপারভাইজার নির্ধারিত নেই।",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    assignedSupervisors.forEach { sup ->
                        Card(
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = sup.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        UniqueIdBadge(
                                            code = sup.effectiveUniqueCode(),
                                            compact = true,
                                            accentColor = AppRole.SUPERVISOR.adaptiveAccent(),
                                            useEnglish = useEnglish
                                        )
                                        Text(
                                            text = sup.mobile,
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        viewModel.assignSupervisorToProject(sup.id, project, assign = false)
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text(if (useEnglish) "Remove" else "সরান", color = StatusUrgent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Status change sheet (CT-P4)
    if (showStatusBottomSheet) {
        AlertDialog(
            onDismissRequest = { showStatusBottomSheet = false },
            title = { Text(if (useEnglish) "Change Project Status" else "প্রজেক্ট স্ট্যাটাস পরিবর্তন") },
            text = {
                Column {
                    ProjectStatus.values().forEach { st ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updateProjectStatus(project, st)
                                    showStatusBottomSheet = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = project.status == st,
                                onClick = {
                                    viewModel.updateProjectStatus(project, st)
                                    showStatusBottomSheet = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(st.banglaLabel, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showStatusBottomSheet = false }) {
                    Text(if (useEnglish) "Close" else "বাতিল")
                }
            }
        )
    }

    // Supervisor multi-assignment dialog (CT-P5)
    if (showSupervisorAssignSheet) {
        AlertDialog(
            onDismissRequest = { showSupervisorAssignSheet = false },
            title = { Text(if (useEnglish) "Assign Supervisors" else "সুপারভাইজার নির্ধারণ করুন") },
            text = {
                Column {
                    val sups = uiState.workers.filter { it.isSupervisor && it.isActive }
                    if (sups.isEmpty()) {
                        Text(if (useEnglish) "No active supervisors" else "কোনো সক্রিয় সুপারভাইজার নেই")
                    } else {
                        sups.forEach { sup ->
                            val isAssigned = sup.assignedProjectIds.split(",").contains(project.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.assignSupervisorToProject(sup.id, project, !isAssigned)
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isAssigned,
                                    onCheckedChange = {
                                        viewModel.assignSupervisorToProject(sup.id, project, it)
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(sup.name, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                    Text(sup.mobile, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSupervisorAssignSheet = false }) {
                    Text(if (useEnglish) "Done" else "সম্পন্ন")
                }
            }
        )
    }

    if (showEditSettingsDialog) {
        EditProjectSettingsDialog(
            project = project,
            client = client,
            useEnglish = useEnglish,
            useEnglishNums = uiState.isEnglishNumerals,
            onDismiss = { showEditSettingsDialog = false },
            onSave = { updated ->
                viewModel.updateProjectDetails(updated) {
                    showEditSettingsDialog = false
                }
            }
        )
    }

    if (showDailyAttendanceDialog) {
        ContractorDailyAttendanceDialog(
            project = project,
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showDailyAttendanceDialog = false }
        )
    }

    if (showBillLedgerDialog) {
        BillLedgerSheetDialog(
            project = project,
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showBillLedgerDialog = false }
        )
    }
}
