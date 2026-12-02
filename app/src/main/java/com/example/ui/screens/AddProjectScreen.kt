package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.LaborBillingMode
import com.example.data.model.MaterialScope
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectType
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.util.BanglaFormatter
import com.example.util.PasswordHasher
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Professional Create Project Screen (PRD v3.0: CT-05, CT-06, CT-07, CT-08, CT-P2).
 * Features live completion progress, 4 cleanly organized cards, adaptive max-width container,
 * zero-truncation tappable dates with range validation, unified GPS/geofence controls,
 * supervisor pre-assignment, sticky bottom recap bar, and auto-scroll-to-first-error.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddProjectScreen(
    viewModel: ContractorViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    var section1Y by remember { mutableIntStateOf(0) }
    var section2Y by remember { mutableIntStateOf(0) }
    var section3Y by remember { mutableIntStateOf(0) }

    BackHandler(onBack = onNavigateBack)

    // Section 1: Site & Project Identity
    var name by remember { mutableStateOf("") }
    var projectCategory by remember { mutableStateOf("আবাসিক ভবন") }
    var initialStatus by remember { mutableStateOf(ProjectStatus.ACTIVE) }
    var buildingSpec by remember { mutableStateOf("") }
    var siteAddress by remember { mutableStateOf("") }

    val todayFormatted = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var startDate by remember { mutableStateOf(todayFormatted) }
    var expectedEndDate by remember { mutableStateOf("") }

    // Geofence & Coordinates (CT-05)
    var latitude by remember { mutableStateOf(23.8103) }
    var longitude by remember { mutableStateOf(90.4125) }
    val orgDefaultGeofence = uiState.organization?.defaultGeofenceMeters ?: 150
    var geofenceRadius by remember { mutableIntStateOf(orgDefaultGeofence) }
    var userEditedGeofence by remember { mutableStateOf(false) }
    var isMapPickerExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(orgDefaultGeofence) {
        if (!userEditedGeofence) geofenceRadius = orgDefaultGeofence
    }

    // Section 2: Contract, Material Scope & Billing
    var materialScope by remember { mutableStateOf<MaterialScope?>(null) }
    var projectType by remember { mutableStateOf(ProjectType.SQFT) }
    var laborBillingMode by remember { mutableStateOf<LaborBillingMode?>(null) }
    var laborPerHeadRateInput by remember { mutableStateOf("") }
    var laborSettlementStagesInput by remember { mutableStateOf("") }

    var sqftRate by remember { mutableStateOf("") }
    var sqftArea by remember { mutableStateOf("") }
    var contractValue by remember { mutableStateOf("") }
    var advancePayment by remember { mutableStateOf("") }
    var milestoneTerms by remember { mutableStateOf("") }
    var dailyWageRate by remember { mutableStateOf("") }
    var estimatedBudget by remember { mutableStateOf("") }

    // Section 3: Client Information (CT-06, CT-07)
    var clientName by remember { mutableStateOf("") }
    var clientMobileInput by remember { mutableStateOf("") }
    var clientEmail by remember { mutableStateOf("") }
    var clientAddress by remember { mutableStateOf("") }
    var lastAutoFilledClientId by remember { mutableStateOf<String?>(null) }

    // Section 4: Team & Optional Notes
    val activeSupervisors = remember(uiState.workers) {
        uiState.workers.filter { it.isSupervisor && it.isActive }
    }
    var selectedSupervisorIds by remember { mutableStateOf(emptySet<String>()) }
    var projectNotes by remember { mutableStateOf("") }

    // Collapsible optional detail sections for a focused, uncluttered form
    var showOptionalSiteDetails by remember { mutableStateOf(false) }
    var showOptionalBudget by remember { mutableStateOf(false) }
    var showOptionalClientDetails by remember { mutableStateOf(false) }
    var showTeamAndNotesSection by remember { mutableStateOf(false) }

    val normalizedClientMobile = remember(clientMobileInput) {
        ProjectFormInputParser.normalizeClientPhoneInput(clientMobileInput)
    }
    val mobileDigitCount = remember(normalizedClientMobile) {
        normalizedClientMobile.count { it.isDigit() }.coerceAtMost(11)
    }
    val isClientMobileValid = remember(normalizedClientMobile) {
        PasswordHasher.isValidBangladeshiMobile(normalizedClientMobile)
    }
    val matchedClient = remember(normalizedClientMobile, uiState.clients) {
        if (isClientMobileValid) {
            uiState.clients.firstOrNull {
                PasswordHasher.normalizeBangladeshiMobile(it.mobile) == normalizedClientMobile
            }
        } else null
    }

    // PRD CT-06: Auto-populate existing client profile when mobile matches
    LaunchedEffect(matchedClient?.id) {
        val found = matchedClient
        if (found != null && lastAutoFilledClientId != found.id) {
            if (clientName.isBlank()) clientName = found.name
            if (clientEmail.isBlank() && found.email.isNotBlank()) clientEmail = found.email
            if (clientAddress.isBlank() && found.address.isNotBlank()) clientAddress = found.address
            if (found.email.isNotBlank() || found.address.isNotBlank()) {
                showOptionalClientDetails = true
            }
            lastAutoFilledClientId = found.id
        } else if (found == null) {
            lastAutoFilledClientId = null
        }
    }

    // Validation & Progress State
    var showValidationErrors by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }

    val isNameValid = name.trim().length >= 2
    val isAddressValid = siteAddress.trim().length >= 3
    val isStartDateValid = startDate.isNotBlank()
    val isEndDateValid = ProjectFormInputParser.isEndDateValid(startDate, expectedEndDate)
    val isClientNameValid = clientName.trim().length >= 2
    val isClientEmailValid = PasswordHasher.isValidOptionalEmail(clientEmail)

    LaunchedEffect(isEndDateValid) {
        if (!isEndDateValid) showOptionalSiteDetails = true
    }
    LaunchedEffect(showValidationErrors, isClientEmailValid) {
        if (showValidationErrors && !isClientEmailValid) showOptionalClientDetails = true
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val successIconTint = if (isDark) Color(0xFF4ADE80) else StatusSuccess

    val parsedSqftRate = ProjectFormInputParser.parseLocalizedDouble(sqftRate)
    val parsedSqftArea = ProjectFormInputParser.parseLocalizedDouble(sqftArea)
    val parsedContractValue = ProjectFormInputParser.parseLocalizedDouble(contractValue)
    val parsedDailyWageRate = ProjectFormInputParser.parseLocalizedDouble(dailyWageRate)
    val parsedLaborPerHeadRate = ProjectFormInputParser.parseLocalizedDouble(laborPerHeadRateInput)
    val parsedLaborSettlementStages = ProjectFormInputParser.parseLocalizedInt(laborSettlementStagesInput)

    val billingValid = when (projectType) {
        ProjectType.SQFT -> (parsedSqftRate ?: 0.0) > 0.0 && (parsedSqftArea ?: 0.0) > 0.0
        ProjectType.CONTRACT -> (parsedContractValue ?: 0.0) > 0.0
        ProjectType.ROJ -> (parsedDailyWageRate ?: 0.0) > 0.0
    }
    val isMaterialScopeConfirmed = materialScope != null
    val requiresLaborMode = ProjectContractScopeRules.requiresLaborBillingMode(projectType)
    val isLaborBillingConfirmed = ProjectContractScopeRules.isLaborBillingDetailValid(
        type = projectType,
        selectedMode = laborBillingMode,
        perHeadRate = parsedLaborPerHeadRate,
        settlementStages = parsedLaborSettlementStages
    )

    val isSection1Ready = isNameValid && isAddressValid && isStartDateValid && isEndDateValid
    val isSection2Ready = isMaterialScopeConfirmed && billingValid && isLaborBillingConfirmed
    val isSection3Ready = isClientNameValid && isClientMobileValid && isClientEmailValid
    val isFormValid = isSection1Ready && isSection2Ready && isSection3Ready

    val requiredChecklist = buildList {
        add(isNameValid)
        add(isAddressValid)
        add(isStartDateValid && isEndDateValid)
        add(isMaterialScopeConfirmed)
        add(billingValid)
        if (requiresLaborMode) add(isLaborBillingConfirmed)
        add(isClientNameValid)
        add(isClientMobileValid && isClientEmailValid)
    }
    val completedRequired = requiredChecklist.count { it }
    val totalRequired = requiredChecklist.size

    // Compact live summary strip shown above sticky primary button
    val recapSummary = remember(
        projectType, materialScope, laborBillingMode, parsedSqftRate, parsedSqftArea,
        parsedContractValue, parsedDailyWageRate, parsedLaborPerHeadRate, parsedLaborSettlementStages,
        useEnglish, useEnglishNums
    ) {
        val parts = mutableListOf<String>()
        parts += if (useEnglish) projectType.englishLabel else projectType.banglaLabel
        materialScope?.let { parts += if (useEnglish) it.englishLabel else it.banglaLabel }
        when (projectType) {
            ProjectType.SQFT -> {
                val total = (parsedSqftRate ?: 0.0) * (parsedSqftArea ?: 0.0)
                if (total > 0.0) parts += BanglaFormatter.formatTaka(total, useEnglishNums)
            }
            ProjectType.CONTRACT -> {
                val total = parsedContractValue ?: 0.0
                if (total > 0.0) parts += BanglaFormatter.formatTaka(total, useEnglishNums)
            }
            ProjectType.ROJ -> {
                val rate = parsedDailyWageRate ?: 0.0
                if (rate > 0.0) {
                    parts += "${BanglaFormatter.formatTaka(rate, useEnglishNums)}/${if (useEnglish) "head" else "জন"}"
                }
            }
        }
        if (requiresLaborMode) {
            when (laborBillingMode) {
                LaborBillingMode.PER_HEAD -> parsedLaborPerHeadRate?.takeIf { it > 0.0 }?.let {
                    parts += "${if (useEnglish) "Labor" else "লেবার"} ${BanglaFormatter.formatTaka(it, useEnglishNums)}/${if (useEnglish) "head" else "জন"}"
                }
                LaborBillingMode.SETTLEMENT -> parsedLaborSettlementStages?.takeIf { it >= 1 }?.let {
                    parts += "${BanglaFormatter.toBanglaDigits(it, useEnglishNums)} ${if (useEnglish) "stages" else "ধাপ"}"
                }
                else -> Unit
            }
        }
        parts.joinToString(" • ")
    }

    val validationErrorBanner = if (showValidationErrors && !isFormValid) {
        when {
            !isSection1Ready -> if (useEnglish) "Complete Section 1 (Site details & valid dates)."
            else "অনুগ্রহ করে সেকশন ১ (প্রজেক্টের নাম, ঠিকানা ও সঠিক তারিখ) পূরণ করুন।"
            !isSection2Ready -> if (useEnglish) "Complete Section 2 (Material scope, contract & labor billing)."
            else "অনুগ্রহ করে সেকশন ২ (মালামাল, চুক্তি ও লেবার বিলিং শর্ত) নিশ্চিত করুন।"
            else -> if (useEnglish) "Complete Section 3 (Client name & 11-digit mobile)."
            else "অনুগ্রহ করে সেকশন ৩ (ক্লায়েন্টের নাম ও সঠিক ১১ সংখ্যার মোবাইল) পূরণ করুন।"
        }
    } else null

    fun showDatePicker(initialDate: String, onPicked: (String) -> Unit) {
        val calendar = Calendar.getInstance()
        val parts = initialDate.split("-")
        val year = parts.getOrNull(0)?.toIntOrNull() ?: calendar.get(Calendar.YEAR)
        val month = parts.getOrNull(1)?.toIntOrNull()?.minus(1) ?: calendar.get(Calendar.MONTH)
        val day = parts.getOrNull(2)?.toIntOrNull() ?: calendar.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(
            context,
            { _, y, m, d ->
                onPicked(String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d))
            },
            year, month, day
        ).show()
    }

    fun handleSubmit() {
        showValidationErrors = true
        if (!isFormValid) {
            val targetY = when {
                !isSection1Ready -> section1Y
                !isSection2Ready -> section2Y
                else -> section3Y
            }
            coroutineScope.launch {
                scrollState.animateScrollTo((targetY - 24).coerceAtLeast(0))
            }
            return
        }
        if (isSubmitting) return

        isSubmitting = true
        val parsedBudget = ProjectFormInputParser.parseLocalizedDouble(estimatedBudget) ?: 0.0
        val parsedAdvance = ProjectFormInputParser.parseLocalizedDouble(advancePayment) ?: 0.0

        val totalAreaOrVal = when (projectType) {
            ProjectType.SQFT -> parsedSqftArea ?: 0.0
            ProjectType.CONTRACT -> parsedContractValue ?: 0.0
            ProjectType.ROJ -> parsedBudget
        }
        val rateOrMilestonesVal = when (projectType) {
            ProjectType.SQFT -> parsedSqftRate ?: 0.0
            ProjectType.CONTRACT -> 0.0
            ProjectType.ROJ -> parsedDailyWageRate ?: 0.0
        }

        viewModel.createProject(
            name = name.trim(),
            type = projectType,
            siteAddress = siteAddress.trim(),
            latitude = latitude,
            longitude = longitude,
            geofenceRadius = geofenceRadius,
            clientName = clientName.trim(),
            clientMobile = normalizedClientMobile,
            totalAreaOrValue = totalAreaOrVal,
            rateOrMilestones = rateOrMilestonesVal,
            startDate = startDate,
            projectCategory = projectCategory,
            materialScope = materialScope ?: MaterialScope.WITHOUT_MATERIALS,
            laborBillingMode = ProjectContractScopeRules.resolveLaborBillingMode(projectType, laborBillingMode),
            laborPerHeadRate = when {
                projectType == ProjectType.ROJ -> parsedDailyWageRate ?: 0.0
                laborBillingMode == LaborBillingMode.PER_HEAD -> parsedLaborPerHeadRate ?: 0.0
                else -> 0.0
            },
            laborSettlementStages = if (laborBillingMode == LaborBillingMode.SETTLEMENT) parsedLaborSettlementStages ?: 0 else 0,
            initialStatus = initialStatus,
            buildingSpec = buildingSpec.trim(),
            projectNotes = projectNotes.trim(),
            assignedSupervisorIds = selectedSupervisorIds.toList(),
            expectedEndDate = expectedEndDate,
            estimatedBudget = parsedBudget,
            advancePaymentAmount = if (projectType == ProjectType.SQFT || projectType == ProjectType.CONTRACT) parsedAdvance else 0.0,
            milestoneTerms = if (projectType == ProjectType.CONTRACT) milestoneTerms.trim() else "",
            clientEmail = clientEmail.trim(),
            clientAddress = clientAddress.trim(),
            onSuccess = {
                isSubmitting = false
                onNavigateBack()
            }
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    Column {
                        Text(
                            text = if (useEnglish) "Create New Project" else "নতুন প্রজেক্ট তৈরি করুন",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = if (useEnglish) "Construction Site & Billing Profile" else "নির্মাণ সাইট ও চুক্তির প্রোফাইল",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("add_project_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (useEnglish) "Back" else "ফিরে যান"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        bottomBar = {
            CreateProjectBottomActionBar(
                recapSummary = recapSummary,
                validationErrorBanner = validationErrorBanner,
                isSubmitting = isSubmitting,
                onCancel = onNavigateBack,
                onSubmit = { handleSubmit() },
                useEnglish = useEnglish
            )
        }
    ) { innerPadding ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                CreateProjectHeroProgressHeader(
                    organizationName = uiState.organization?.name.orEmpty(),
                    completedCount = completedRequired,
                    totalRequiredCount = totalRequired,
                    isSection1Ready = isSection1Ready,
                    isSection2Ready = isSection2Ready,
                    isSection3Ready = isSection3Ready,
                    useEnglish = useEnglish,
                    useEnglishNums = useEnglishNums,
                    onStepClick = { step ->
                        val targetY = when (step) {
                            1 -> section1Y
                            2 -> section2Y
                            else -> section3Y
                        }
                        coroutineScope.launch {
                            scrollState.animateScrollTo((targetY - 24).coerceAtLeast(0))
                        }
                    }
                )

                // SECTION 1: Site & Schedule Details
                ProjectFormSectionCard(
                    icon = Icons.Default.Apartment,
                    title = if (useEnglish) "1. Project & Site Profile" else "১. প্রজেক্ট ও সাইটের বিবরণ",
                    subtitle = if (useEnglish) "Identity, structure specs, GPS geofence & dates" else "নাম, ভবনের ধরন, লোকেশন ও সময়সূচি",
                    requiredBadgeText = if (useEnglish) "* Required" else "* আবশ্যক",
                    modifier = Modifier.onGloballyPositioned { section1Y = it.positionInParent().y.toInt() }
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (useEnglish) "Project Name *" else "প্রজেক্টের নাম *") },
                        placeholder = {
                            Text(
                                if (useEnglish) "e.g., Green Valley Residential Complex"
                                else "যেমন: রূপালী টাওয়ার ও কমার্শিয়াল স্পেস"
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                        trailingIcon = if (isNameValid) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = successIconTint) }
                        } else null,
                        isError = showValidationErrors && !isNameValid,
                        supportingText = if (showValidationErrors && !isNameValid) {
                            { Text(if (useEnglish) "Enter a project name (min 2 chars)." else "কমপক্ষে ২ অক্ষরের প্রজেক্টের নাম লিখুন।") }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_project_name_input")
                    )

                    ProjectCategoryChipsRow(
                        selectedCategory = projectCategory,
                        onSelectCategory = { projectCategory = it },
                        useEnglish = useEnglish
                    )

                    ProjectStatusSelectorRow(
                        selectedStatus = initialStatus,
                        onSelectStatus = { initialStatus = it },
                        useEnglish = useEnglish
                    )

                    OutlinedTextField(
                        value = siteAddress,
                        onValueChange = { siteAddress = it },
                        label = { Text(if (useEnglish) "Site Location / Full Address *" else "সাইটের অবস্থান বা পূর্ণ ঠিকানা *") },
                        placeholder = {
                            Text(
                                if (useEnglish) "Plot, Road, Sector, Area, District"
                                else "প্লট, রোড নম্বর, এলাকা, থানা ও জেলা"
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
                        trailingIcon = if (isAddressValid) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = successIconTint) }
                        } else null,
                        isError = showValidationErrors && !isAddressValid,
                        supportingText = if (showValidationErrors && !isAddressValid) {
                            { Text(if (useEnglish) "Please enter the site address." else "সাইটের পূর্ণ ঠিকানা লিখুন।") }
                        } else null,
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_project_site_address_input")
                    )

                    ProjectDateSelectorCard(
                        label = if (useEnglish) "Work Start Date *" else "কাজ শুরুর তারিখ *",
                        formattedDate = BanglaFormatter.formatBanglaDate(startDate, useEnglishNums),
                        placeholder = if (useEnglish) "Select start date" else "শুরুর তারিখ বাছুন",
                        icon = Icons.Default.CalendarMonth,
                        isRequired = true,
                        isError = showValidationErrors && !isStartDateValid,
                        onClick = { showDatePicker(startDate) { startDate = it } },
                        testTagName = "add_project_start_date_input",
                        modifier = Modifier.fillMaxWidth()
                    )

                    SiteLocationGeofencePanel(
                        latitude = latitude,
                        longitude = longitude,
                        geofenceRadius = geofenceRadius,
                        isExpanded = isMapPickerExpanded,
                        onToggleExpanded = { isMapPickerExpanded = !isMapPickerExpanded },
                        onLocationChanged = { lat, lon ->
                            latitude = lat
                            longitude = lon
                        },
                        onRadiusChanged = {
                            userEditedGeofence = true
                            geofenceRadius = it
                        },
                        useEnglish = useEnglish,
                        useEnglishNums = useEnglishNums
                    )

                    val filledSiteOptionalCount = listOf(
                        buildingSpec.isNotBlank(),
                        expectedEndDate.isNotBlank()
                    ).count { it }
                    OptionalFieldsAccordionToggle(
                        title = if (useEnglish) "Structure Spec & Target End Date" else "ভবনের ধরন ও সম্ভাব্য সমাপ্তির তারিখ",
                        subtitle = if (useEnglish) "Building floors, area spec & handover schedule" else "ভবনের তলা/বিবরণ এবং কাজ শেষের লক্ষ্যমাত্রা",
                        badgeText = if (filledSiteOptionalCount > 0) {
                            "${BanglaFormatter.toBanglaDigits(filledSiteOptionalCount, useEnglishNums)}/${BanglaFormatter.toBanglaDigits(2, useEnglishNums)} ${if (useEnglish) "added" else "পূরণ"}"
                        } else {
                            if (useEnglish) "Optional" else "ঐচ্ছিক"
                        },
                        isExpanded = showOptionalSiteDetails,
                        onToggle = { showOptionalSiteDetails = !showOptionalSiteDetails },
                        testTagName = "toggle_optional_site_details"
                    )

                    AnimatedVisibility(visible = showOptionalSiteDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = buildingSpec,
                                onValueChange = { buildingSpec = it },
                                label = {
                                    Text(
                                        if (useEnglish) "Building / Structure Spec (Optional)"
                                        else "ভবন বা কাঠামোর বিবরণ (ঐচ্ছিক)"
                                    )
                                },
                                placeholder = {
                                    Text(
                                        if (useEnglish) "e.g., G+6 RCC Building, 2400 SFT/floor"
                                        else "যেমন: জি+৬ তলা আরসিসি ভবন / বেইজমেন্ট সহ"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Architecture, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_project_building_spec_input")
                            )

                            ProjectDateSelectorCard(
                                label = if (useEnglish) "Expected Handover / End Date (Optional)" else "সম্ভাব্য সমাপ্তির তারিখ (ঐচ্ছিক)",
                                formattedDate = if (expectedEndDate.isNotBlank()) {
                                    BanglaFormatter.formatBanglaDate(expectedEndDate, useEnglishNums)
                                } else "",
                                placeholder = if (useEnglish) "Tap to select target handover date" else "সম্ভাব্য সমাপ্তির তারিখ নির্বাচন করুন",
                                icon = Icons.Default.EventAvailable,
                                isRequired = false,
                                isError = !isEndDateValid,
                                onClick = {
                                    showDatePicker(expectedEndDate.ifBlank { startDate }) { expectedEndDate = it }
                                },
                                onClear = if (expectedEndDate.isNotBlank()) {
                                    { expectedEndDate = "" }
                                } else null,
                                testTagName = "add_project_end_date_input",
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (!isEndDateValid) {
                                Text(
                                    text = if (useEnglish) {
                                        "Expected end date cannot be earlier than the start date."
                                    } else {
                                        "সম্ভাব্য সমাপ্তির তারিখ কাজ শুরুর তারিখের আগে হতে পারবে না।"
                                    },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // SECTION 2: Contract, Material Scope & Billing Terms
                ProjectFormSectionCard(
                    icon = Icons.Default.ReceiptLong,
                    title = if (useEnglish) "2. Contract, Materials & Billing" else "২. চুক্তি, মালামাল ও বিলিং শর্তাবলী",
                    subtitle = if (useEnglish) "Material supply, contract type & client labor billing" else "মালামাল সরবরাহ, চুক্তির ধরন ও লেবার বিল পদ্ধতি",
                    requiredBadgeText = if (useEnglish) "* Required" else "* আবশ্যক",
                    modifier = Modifier.onGloballyPositioned { section2Y = it.positionInParent().y.toInt() }
                ) {
                    MaterialScopeSelector(
                        selectedScope = materialScope,
                        onSelectScope = { materialScope = it },
                        showError = showValidationErrors,
                        useEnglish = useEnglish
                    )

                    ContractBasisSelector(
                        selectedType = projectType,
                        onSelectType = { projectType = it },
                        useEnglish = useEnglish
                    )

                    AnimatedVisibility(visible = requiresLaborMode) {
                        LaborBillingModeSelector(
                            projectType = projectType,
                            selectedMode = laborBillingMode,
                            onSelectMode = { laborBillingMode = it },
                            perHeadRateInput = laborPerHeadRateInput,
                            onPerHeadRateChange = { laborPerHeadRateInput = it },
                            settlementStagesInput = laborSettlementStagesInput,
                            onSettlementStagesChange = { laborSettlementStagesInput = it },
                            showError = showValidationErrors,
                            useEnglish = useEnglish
                        )
                    }

                    AnimatedContent(
                        targetState = projectType,
                        label = "billing_config_panel"
                    ) { activeType ->
                        when (activeType) {
                            ProjectType.SQFT -> SqftBillingPanel(
                                ratePerSqft = sqftRate,
                                onRateChange = { sqftRate = it },
                                totalAreaSqft = sqftArea,
                                onAreaChange = { sqftArea = it },
                                advancePayment = advancePayment,
                                onAdvancePaymentChange = { advancePayment = it },
                                rateError = if (showValidationErrors && (parsedSqftRate ?: 0.0) <= 0.0) {
                                    if (useEnglish) "Enter valid rate per SFT" else "সঠিক প্রতি স্কয়ার ফিট রেট লিখুন"
                                } else null,
                                areaError = if (showValidationErrors && (parsedSqftArea ?: 0.0) <= 0.0) {
                                    if (useEnglish) "Enter valid area in SFT" else "সঠিক স্কয়ার ফিটের পরিমাণ লিখুন"
                                } else null,
                                useEnglish = useEnglish,
                                useEnglishNums = useEnglishNums
                            )
                            ProjectType.CONTRACT -> ContractBillingPanel(
                                contractValue = contractValue,
                                onContractValueChange = { contractValue = it },
                                advancePayment = advancePayment,
                                onAdvancePaymentChange = { advancePayment = it },
                                milestoneTerms = milestoneTerms,
                                onMilestoneTermsChange = { milestoneTerms = it },
                                contractValueError = if (showValidationErrors && (parsedContractValue ?: 0.0) <= 0.0) {
                                    if (useEnglish) "Enter total contract value" else "মোট চুক্তির পরিমাণ লিখুন"
                                } else null,
                                useEnglish = useEnglish,
                                useEnglishNums = useEnglishNums
                            )
                            ProjectType.ROJ -> DailyWageBillingPanel(
                                dailyWageRate = dailyWageRate,
                                onDailyWageRateChange = { dailyWageRate = it },
                                wageRateError = if (showValidationErrors && (parsedDailyWageRate ?: 0.0) <= 0.0) {
                                    if (useEnglish) "Enter per-head daily labor amount" else "মাথা পিছু লেবার কত টাকা তা লিখুন"
                                } else null,
                                useEnglish = useEnglish
                            )
                        }
                    }

                    val parsedBudgetVal = ProjectFormInputParser.parseLocalizedDouble(estimatedBudget)
                    OptionalFieldsAccordionToggle(
                        title = if (useEnglish) "Overall Estimated Budget" else "সামগ্রিক প্রাক্কলিত প্রজেক্ট বাজেট",
                        subtitle = if (useEnglish) "Optional cap for site expense alerts" else "ব্যয় ও বাজেট তুলনার জন্য ঐচ্ছিক সীমা",
                        badgeText = if (parsedBudgetVal != null && parsedBudgetVal > 0.0) {
                            BanglaFormatter.formatTaka(parsedBudgetVal, useEnglishNums)
                        } else {
                            if (useEnglish) "Optional" else "ঐচ্ছিক"
                        },
                        isExpanded = showOptionalBudget,
                        onToggle = { showOptionalBudget = !showOptionalBudget },
                        testTagName = "toggle_optional_budget"
                    )

                    AnimatedVisibility(visible = showOptionalBudget) {
                        OutlinedTextField(
                            value = estimatedBudget,
                            onValueChange = { estimatedBudget = it },
                            label = {
                                Text(
                                    if (useEnglish) "Overall Estimated Budget (৳) (Optional)"
                                    else "প্রাক্কলিত বা সামগ্রিক প্রজেক্ট বাজেট (ঐচ্ছিক)"
                                )
                            },
                            placeholder = { Text(if (useEnglish) "e.g., 3500000" else "যেমন: ৩৫,০০,০০০") },
                            prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                            supportingText = {
                                Text(
                                    if (useEnglish) "Used to track site expense variance and budget alerts."
                                    else "সাইটের মোট ব্যয় ও বাজেট তুলনার জন্য ব্যবহৃত হবে।"
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_project_budget_input")
                        )
                    }
                }

                // SECTION 3: Client / Owner Information (CT-06, CT-07)
                ProjectFormSectionCard(
                    icon = Icons.Default.PersonPin,
                    title = if (useEnglish) "3. Client / Owner Information" else "৩. ক্লায়েন্ট বা মালিকের তথ্য",
                    subtitle = if (useEnglish) "Project owner details & isolated portal access" else "মালিকের বিবরণ ও স্বতন্ত্র ক্লায়েন্ট পোর্টাল অ্যাক্সেস",
                    requiredBadgeText = if (useEnglish) "* Required" else "* আবশ্যক",
                    modifier = Modifier.onGloballyPositioned { section3Y = it.positionInParent().y.toInt() }
                ) {
                    ClientIsolationShieldCard(useEnglish = useEnglish)

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text(if (useEnglish) "Client Full Name *" else "ক্লায়েন্টের পূর্ণ নাম *") },
                        placeholder = { Text(if (useEnglish) "e.g., Engr. Kamal Hossain" else "যেমন: মোঃ আব্দুল লতিফ") },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        trailingIcon = if (isClientNameValid) {
                            { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = successIconTint) }
                        } else null,
                        isError = showValidationErrors && !isClientNameValid,
                        supportingText = if (showValidationErrors && !isClientNameValid) {
                            { Text(if (useEnglish) "Please enter client full name." else "ক্লায়েন্টের পূর্ণ নাম লিখুন।") }
                        } else null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_project_client_name_input")
                    )

                    // Clean 11-digit BD mobile field without confusing +880 017... double-zero prefix
                    OutlinedTextField(
                        value = clientMobileInput,
                        onValueChange = { clientMobileInput = it },
                        label = { Text(if (useEnglish) "Client Mobile (11 digits) *" else "ক্লায়েন্টের মোবাইল নম্বর *") },
                        placeholder = { Text(if (useEnglishNums) "017XXXXXXXX" else "০১৭XXXXXXXX") },
                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                        trailingIcon = {
                            if (isClientMobileValid) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = if (useEnglish) "Valid mobile" else "সঠিক নম্বর",
                                    tint = successIconTint
                                )
                            } else if (clientMobileInput.isNotBlank()) {
                                Text(
                                    text = "${BanglaFormatter.toBanglaDigits(mobileDigitCount, useEnglishNums)}/${BanglaFormatter.toBanglaDigits(11, useEnglishNums)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        },
                        isError = showValidationErrors && !isClientMobileValid,
                        supportingText = if (showValidationErrors && !isClientMobileValid) {
                            {
                                Text(
                                    if (useEnglish) "Enter a valid 11-digit BD mobile (013–019)."
                                    else "সঠিক ১১ সংখ্যার বাংলাদেশি মোবাইল নম্বর (০১৩–০১৯) লিখুন।"
                                )
                            }
                        } else {
                            {
                                Text(
                                    if (useEnglish) "11-digit BD mobile number (e.g., 017XXXXXXXX)"
                                    else "১১ সংখ্যার মোবাইল নম্বর লিখুন (যেমন: ০১৭XXXXXXXX)"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_project_client_mobile_input")
                    )

                    ClientMobileStatusBanner(
                        matchedClient = matchedClient,
                        isValidMobile = isClientMobileValid,
                        normalizedMobile = normalizedClientMobile,
                        useEnglish = useEnglish
                    )

                    val filledClientOptionalCount = listOf(
                        clientEmail.isNotBlank(),
                        clientAddress.isNotBlank()
                    ).count { it }
                    OptionalFieldsAccordionToggle(
                        title = if (useEnglish) "Client Email & Contact Address" else "ক্লায়েন্টের ইমেইল ও যোগাযোগের ঠিকানা",
                        subtitle = if (useEnglish) "Optional email and mailing address" else "অতিরিক্ত যোগাযোগের তথ্য",
                        badgeText = if (filledClientOptionalCount > 0) {
                            "${BanglaFormatter.toBanglaDigits(filledClientOptionalCount, useEnglishNums)}/${BanglaFormatter.toBanglaDigits(2, useEnglishNums)} ${if (useEnglish) "added" else "পূরণ"}"
                        } else {
                            if (useEnglish) "Optional" else "ঐচ্ছিক"
                        },
                        isExpanded = showOptionalClientDetails,
                        onToggle = { showOptionalClientDetails = !showOptionalClientDetails },
                        testTagName = "toggle_optional_client_details"
                    )

                    AnimatedVisibility(visible = showOptionalClientDetails) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = clientEmail,
                                onValueChange = { clientEmail = it },
                                label = { Text(if (useEnglish) "Client Email (Optional)" else "ক্লায়েন্টের ইমেইল (ঐচ্ছিক)") },
                                placeholder = { Text("client@example.com") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                isError = showValidationErrors && !isClientEmailValid,
                                supportingText = if (showValidationErrors && !isClientEmailValid) {
                                    { Text(if (useEnglish) "Enter a valid email address." else "সঠিক ইমেইল ঠিকানা লিখুন।") }
                                } else null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_project_client_email_input")
                            )

                            OutlinedTextField(
                                value = clientAddress,
                                onValueChange = { clientAddress = it },
                                label = { Text(if (useEnglish) "Client Contact Address (Optional)" else "ক্লায়েন্টের যোগাযোগের ঠিকানা (ঐচ্ছিক)") },
                                placeholder = {
                                    Text(
                                        if (useEnglish) "House, Road, Area, City"
                                        else "বাসা/অফিস নম্বর, রোড, এলাকা, শহর"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_project_client_address_input")
                            )
                        }
                    }
                }

                // SECTION 4: Site Team & Special Notes (Optional, collapsible)
                ProjectFormSectionCard(
                    icon = Icons.Default.Engineering,
                    title = if (useEnglish) "4. Site Team & Notes" else "৪. সাইট টিম ও বিশেষ নোট",
                    subtitle = if (useEnglish) "Pre-assign supervisors and record handover instructions" else "শুরুতেই সুপারভাইজার নিয়োগ ও গুরুত্বপূর্ণ নির্দেশনা (ঐচ্ছিক)"
                ) {
                    val teamBadgeText = when {
                        selectedSupervisorIds.isNotEmpty() -> {
                            "${BanglaFormatter.toBanglaDigits(selectedSupervisorIds.size, useEnglishNums)} ${if (useEnglish) "sup" else "সুপারভাইজার"}"
                        }
                        projectNotes.isNotBlank() -> if (useEnglish) "Notes added" else "নোট যুক্ত"
                        else -> if (useEnglish) "Optional" else "ঐচ্ছিক"
                    }
                    OptionalFieldsAccordionToggle(
                        title = if (useEnglish) "Supervisors & Project Instructions" else "সুপারভাইজার নিয়োগ ও প্রজেক্ট নোট",
                        subtitle = if (useEnglish) {
                            "${activeSupervisors.size} active supervisors available"
                        } else {
                            "${BanglaFormatter.toBanglaDigits(activeSupervisors.size, useEnglishNums)} জন সক্রিয় সুপারভাইজার"
                        },
                        badgeText = teamBadgeText,
                        isExpanded = showTeamAndNotesSection,
                        onToggle = { showTeamAndNotesSection = !showTeamAndNotesSection },
                        testTagName = "toggle_team_and_notes_section"
                    )

                    AnimatedVisibility(visible = showTeamAndNotesSection) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SupervisorAssignmentSection(
                                supervisors = activeSupervisors,
                                selectedSupervisorIds = selectedSupervisorIds,
                                onToggleSupervisor = { id ->
                                    selectedSupervisorIds = if (id in selectedSupervisorIds) {
                                        selectedSupervisorIds - id
                                    } else {
                                        selectedSupervisorIds + id
                                    }
                                },
                                useEnglish = useEnglish,
                                useEnglishNums = useEnglishNums
                            )

                            OutlinedTextField(
                                value = projectNotes,
                                onValueChange = { projectNotes = it },
                                label = { Text(if (useEnglish) "Project Notes / Instructions (Optional)" else "বিশেষ নির্দেশনা বা প্রজেক্ট নোট (ঐচ্ছিক)") },
                                placeholder = {
                                    Text(
                                        if (useEnglish) "e.g., Soil test done, piling begins next week, RAJUK drawing attached"
                                        else "যেমন: সয়েল টেস্ট সম্পন্ন, পাইলিং বা কাজের বিশেষ শর্তাবলী"
                                    )
                                },
                                leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_project_notes_input")
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (useEnglish) {
                                            "Project details can be edited anytime from Project Settings (except the client mobile number)."
                                        } else {
                                            "তথ্যসমূহ পরবর্তীতে প্রজেক্ট সেটিংস থেকে সংশোধন করা যাবে (ক্লায়েন্টের মোবাইল নম্বর ব্যতীত)।"
                                        },
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
