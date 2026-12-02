package com.example.ui.screens.profile

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.StatusChip
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessBg
import com.example.ui.theme.StatusUrgent
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Contractor personal & account detail screen (with CTR-... ID, photo upload,
 * password change, and direct link to Organization Profile).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContractorUserProfileScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onBack: () -> Unit,
    onOpenOrganizationProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val org = uiState.organization ?: OrganizationEntity(id = "org_1")
    val contractorCode = remember(org) { org.effectiveContractorCode() }
    val orgCode = remember(org) { org.effectiveUniqueCode() }
    val accent = AppRole.CONTRACTOR.adaptiveAccent()

    var showPasswordDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistContractorPhoto(context, uri)
                }
                if (saved.isNotBlank()) {
                    viewModel.updateOrganizationProfile(
                        name = org.name,
                        address = org.address,
                        phone = org.phone,
                        contractorName = org.contractorName,
                        defaultGeofenceMeters = org.defaultGeofenceMeters,
                        showWorkerCountToClient = org.showWorkerCountToClient,
                        logoPhotoUrl = org.logoPhotoUrl,
                        contractorPhotoUrl = saved,
                        updatePhotos = true
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("contractor_user_profile_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (useEnglish) "Contractor Profile" else "আমার বিস্তারিত প্রোফাইল",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (useEnglish) "Back" else "ফিরে যান"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        WorkerProfileAvatar(
                            name = org.contractorName.ifBlank { "ঠ" },
                            photoPathOrUri = org.contractorPhotoUrl,
                            size = 84.dp,
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            fallbackTextSize = 30.sp,
                            modifier = Modifier
                                .border(2.dp, accent, CircleShape)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        )
                        Surface(
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = if (useEnglish) "Change Photo" else "ছবি পরিবর্তন",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = org.contractorName.ifBlank { uiState.currentAccount?.fullName ?: "ঠিকাদার" },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (useEnglish) "Principal Contractor" else "প্রধান ঠিকাদার ও স্বত্বাধিকারী",
                        fontSize = 13.sp,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                    UniqueIdBadge(
                        code = contractorCode,
                        label = if (useEnglish) "User ID" else "ইউজার আইডি",
                        accentColor = accent,
                        useEnglish = useEnglish
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (useEnglish) "Update Profile Photo" else "প্রোফাইল ছবি পরিবর্তন করুন", fontSize = 13.sp)
                    }
                }
            }

            ProfileSectionCard(
                title = if (useEnglish) "Account & Contact Information" else "অ্যাকাউন্ট ও যোগাযোগের তথ্য",
                icon = Icons.Default.Badge,
                accentColor = accent
            ) {
                ProfileInfoRow(
                    icon = Icons.Default.Email,
                    label = if (useEnglish) "Registered Email" else "নিবন্ধিত ইমেইল",
                    value = org.contractorEmail.ifBlank { uiState.currentAccount?.email ?: "-" }
                )
                ProfileInfoRow(
                    icon = Icons.Default.Phone,
                    label = if (useEnglish) "Registered Mobile" else "নিবন্ধিত মোবাইল নম্বর",
                    value = org.contractorMobile.ifBlank { uiState.currentAccount?.mobile ?: "-" }
                )
                ProfileInfoRow(
                    icon = Icons.Default.Business,
                    label = if (useEnglish) "Linked Organization" else "সংযুক্ত প্রতিষ্ঠান",
                    value = "${org.name.ifBlank { "-" }} ($orgCode)"
                )
            }

            ProfileSectionCard(
                title = if (useEnglish) "Summary & Security" else "কাজের সারসংক্ষেপ ও নিরাপত্তা",
                icon = Icons.Default.Security,
                accentColor = accent
            ) {
                ProfileInfoRow(
                    icon = Icons.Default.Apartment,
                    label = if (useEnglish) "Managed Projects" else "মোট পরিচালিত প্রজেক্ট",
                    value = "${BanglaFormatter.toBanglaDigits(uiState.projects.size, useEnglishNums)} টি"
                )
                ProfileInfoRow(
                    icon = Icons.Default.Groups,
                    label = if (useEnglish) "Total Team & Workers" else "মোট সুপারভাইজার ও শ্রমিক",
                    value = "${BanglaFormatter.toBanglaDigits(uiState.workers.size, useEnglishNums)} জন"
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPasswordDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("contractor_change_pwd_btn")
                    ) {
                        Icon(Icons.Default.LockReset, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (useEnglish) "Change Password" else "পাসওয়ার্ড বদলান", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onOpenOrganizationProfile,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("contractor_open_org_btn")
                    ) {
                        Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (useEnglish) "Org Profile" else "প্রতিষ্ঠান প্রোফাইল", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }

    if (showPasswordDialog) {
        ChangePasswordModal(
            useEnglish = useEnglish,
            onDismiss = { showPasswordDialog = false },
            onSubmit = { newPwd ->
                viewModel.changeAccountPassword(newPwd) {
                    showPasswordDialog = false
                }
            }
        )
    }
}

/**
 * Full Detailed Profile Screen for a Worker or Supervisor.
 * Shows WRK-... / SUP-... Unique ID, Photo, Wages, Personal/NID/Blood Group,
 * Emergency Contact, Addresses, Payment Preferences, Assigned Sites (PRJ-...),
 * and Organization Profile shortcut.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerOrSupervisorDetailedProfileScreen(
    uiState: UiState,
    member: MemberDetails,
    assignedProjects: List<ProjectEntity>,
    accentColor: androidx.compose.ui.graphics.Color,
    onBack: () -> Unit,
    onOpenOrganizationProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val memberCode = remember(member) { member.effectiveUniqueCode() }
    val isSupervisor = member.role == "supervisor"

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("worker_supervisor_detailed_profile"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isSupervisor) {
                            if (useEnglish) "Supervisor Full Profile" else "সুপারভাইজার বিস্তারিত প্রোফাইল"
                        } else {
                            if (useEnglish) "Worker Full Profile" else "শ্রমিকের বিস্তারিত প্রোফাইল"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (useEnglish) "Back" else "ফিরে যান"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Header Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        WorkerProfileAvatar(
                            name = member.name,
                            photoPathOrUri = member.profilePhotoUrl,
                            size = 68.dp,
                            backgroundColor = accentColor.copy(alpha = 0.16f),
                            contentColor = accentColor,
                            fallbackTextSize = 24.sp,
                            modifier = Modifier.border(2.dp, accentColor, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = member.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = member.designationName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusChip(
                                    text = if (member.isActive) (if (useEnglish) "Active" else "সক্রিয়") else (if (useEnglish) "Inactive" else "নিষ্ক্রিয়"),
                                    backgroundColor = if (member.isActive) StatusSuccessBg else MaterialTheme.colorScheme.surfaceVariant,
                                    textColor = if (member.isActive) StatusSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (member.bloodGroup.isNotBlank()) {
                                    StatusChip(
                                        text = member.bloodGroup,
                                        backgroundColor = MaterialTheme.colorScheme.errorContainer,
                                        textColor = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UniqueIdBadge(
                            code = memberCode,
                            label = if (useEnglish) "ID" else "আইডি",
                            accentColor = accentColor,
                            useEnglish = useEnglish
                        )
                        Text(
                            text = member.mobile,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Wage & Balance Details
            ProfileSectionCard(
                title = if (useEnglish) "Wage & Financial Summary" else "মজুরি হার ও হিসাব সারাংশ",
                icon = Icons.Default.Payments,
                accentColor = accentColor
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricPill(
                        label = if (useEnglish) "Daily Wage" else "দৈনিক মজুরি",
                        value = BanglaFormatter.formatTaka(member.dailyWage, useEnglishNums),
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricPill(
                        label = if (useEnglish) "Half Day" else "অর্ধদিবস",
                        value = BanglaFormatter.formatTaka(member.halfDayWage, useEnglishNums),
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricPill(
                        label = if (useEnglish) "OT / Hr" else "ওভারটাইম/ঘঃ",
                        value = BanglaFormatter.formatTaka(member.overtimeRate, useEnglishNums),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailMetricPill(
                        label = if (useEnglish) "Total Earned" else "মোট অর্জিত",
                        value = BanglaFormatter.formatTaka(member.totalEarnedWage, useEnglishNums),
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricPill(
                        label = if (useEnglish) "Paid" else "পরিশোধিত",
                        value = BanglaFormatter.formatTaka(member.totalPaidWage, useEnglishNums),
                        modifier = Modifier.weight(1f)
                    )
                    DetailMetricPill(
                        label = if (useEnglish) "Due" else "বকেয়া",
                        value = BanglaFormatter.formatTaka(member.remainingDueWage, useEnglishNums),
                        valueColor = if (member.remainingDueWage > 0) StatusUrgent else StatusSuccess,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Personal, Emergency & Address Details
            ProfileSectionCard(
                title = if (useEnglish) "Personal & Emergency Details" else "ব্যক্তিগত ও জরুরি তথ্য",
                icon = Icons.Default.Person,
                accentColor = accentColor
            ) {
                ProfileInfoRow(Icons.Default.PersonOutline, if (useEnglish) "Father's Name" else "পিতার নাম", member.fatherName.ifBlank { "-" })
                ProfileInfoRow(Icons.Default.CreditCard, if (useEnglish) "NID Number" else "জাতীয় পরিচয়পত্র (NID)", member.nidNumber.ifBlank { "-" })
                ProfileInfoRow(Icons.Default.Bloodtype, if (useEnglish) "Blood Group" else "রক্তের গ্রুপ", member.bloodGroup.ifBlank { "-" }, valueColor = StatusUrgent)
                ProfileInfoRow(Icons.Default.Home, if (useEnglish) "Present Address" else "বর্তমান ঠিকানা", member.presentAddress.ifBlank { "-" })
                ProfileInfoRow(Icons.Default.LocationOn, if (useEnglish) "Permanent Address" else "স্থায়ী ঠিকানা", member.permanentAddress.ifBlank { "-" })

                val emergencyText = listOf(member.emergencyContactName, member.emergencyContactPhone)
                    .filter { it.isNotBlank() }
                    .joinToString(" • ")
                if (emergencyText.isNotBlank()) {
                    ProfileInfoRow(Icons.Default.ContactPhone, if (useEnglish) "Emergency Contact" else "জরুরি যোগাযোগ", emergencyText)
                    if (member.emergencyContactPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { VoucherPhotoStorage.safeDialPhone(context, member.emergencyContactPhone) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (useEnglish) "Call Emergency Contact" else "জরুরি নম্বরে কল করুন")
                        }
                    }
                }
            }

            // Work & Payout Preferences
            ProfileSectionCard(
                title = if (useEnglish) "Skill & Payout Settings" else "দক্ষতা ও পেমেন্ট মাধ্যম",
                icon = Icons.Default.Engineering,
                accentColor = accentColor
            ) {
                ProfileInfoRow(Icons.Default.Verified, if (useEnglish) "Skill Level" else "দক্ষতার স্তর", member.skillLevel.ifBlank { "-" })
                ProfileInfoRow(
                    Icons.Default.WorkHistory,
                    if (useEnglish) "Experience" else "অভিজ্ঞতা",
                    if (member.experienceYears > 0) "${BanglaFormatter.toBanglaDigits(member.experienceYears, useEnglishNums)} ${if (useEnglish) "years" else "বছর"}" else "-"
                )
                ProfileInfoRow(
                    Icons.Default.CalendarToday,
                    if (useEnglish) "Joining Date" else "যোগদানের তারিখ",
                    BanglaFormatter.formatBanglaDate(member.joiningDate, useEnglishNums)
                )
                ProfileInfoRow(
                    Icons.Default.AccountBalanceWallet,
                    if (useEnglish) "Payment Method" else "পেমেন্ট মাধ্যম",
                    member.paymentMethodPreference.ifBlank { "ক্যাশ" }
                )
                if (member.paymentAccountNumber.isNotBlank()) {
                    ProfileInfoRow(Icons.Default.Numbers, if (useEnglish) "Account Number" else "অ্যাকাউন্ট / মোবাইল ব্যাংকিং নম্বর", member.paymentAccountNumber)
                }
                if (member.specialNotes.isNotBlank()) {
                    ProfileInfoRow(Icons.Default.Notes, if (useEnglish) "Notes" else "বিশেষ নোট", member.specialNotes)
                }
            }

            // Assigned Sites (primarily for Supervisors)
            if (isSupervisor && assignedProjects.isNotEmpty()) {
                ProfileSectionCard(
                    title = if (useEnglish) "Assigned Projects" else "দায়িত্বপ্রাপ্ত প্রজেক্টসমূহ",
                    icon = Icons.Default.Apartment,
                    accentColor = accentColor
                ) {
                    assignedProjects.forEach { proj ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(proj.siteAddress, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                UniqueIdBadge(code = proj.effectiveUniqueCode(), compact = true, accentColor = accentColor, useEnglish = useEnglish)
                            }
                        }
                    }
                }
            }

            // Shortcut to Organization Profile
            Button(
                onClick = onOpenOrganizationProfile,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (useEnglish) "View Organization Profile" else "প্রতিষ্ঠানের প্রোফাইল দেখুন",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Client Full / Detailed Profile Screen (used inside Client Profile modal or tab)
 * with CLT-... Unique ID, Client Photo PickVisualMedia upload, editable Name/Email/Address,
 * Linked Projects (with PRJ-... IDs), and Organization Profile shortcut.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientDetailedProfileScreen(
    uiState: UiState,
    client: ClientEntity?,
    clientProjects: List<ProjectEntity>,
    viewModel: ContractorViewModel,
    onBack: () -> Unit,
    onOpenOrganizationProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.CLIENT.adaptiveAccent()
    val clientCode = remember(client) { client?.effectiveUniqueCode() ?: "CLT-000000" }

    var name by remember(client) { mutableStateOf(client?.name ?: "") }
    var email by remember(client) { mutableStateOf(client?.email ?: "") }
    var address by remember(client) { mutableStateOf(client?.address ?: "") }
    var photoPath by remember(client) { mutableStateOf(client?.profilePhotoUrl) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && client != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistProfilePhoto(context, uri)
                }
                if (saved.isNotBlank()) {
                    photoPath = saved
                    viewModel.updateClientProfile(
                        clientId = client.id,
                        name = name,
                        email = email,
                        address = address,
                        profilePhotoUrl = saved,
                        updatePhoto = true
                    )
                }
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("client_detailed_profile_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (useEnglish) "Client Detailed Profile" else "ক্লায়েন্ট বিস্তারিত প্রোফাইল",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (useEnglish) "Back" else "ফিরে যান"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        WorkerProfileAvatar(
                            name = client?.name ?: "ক",
                            photoPathOrUri = photoPath,
                            size = 82.dp,
                            backgroundColor = accent.copy(alpha = 0.16f),
                            contentColor = accent,
                            fallbackTextSize = 28.sp,
                            modifier = Modifier
                                .border(2.dp, accent, CircleShape)
                                .clickable(enabled = client != null) {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        )
                        Surface(
                            shape = CircleShape,
                            color = accent,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }

                    Text(
                        text = client?.name ?: "ক্লায়েন্ট",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    UniqueIdBadge(
                        code = clientCode,
                        label = if (useEnglish) "Client ID" else "ক্লায়েন্ট আইডি",
                        accentColor = accent,
                        useEnglish = useEnglish
                    )
                }
            }

            if (client != null) {
                ProfileSectionCard(
                    title = if (useEnglish) "Personal Details & Contact" else "ব্যক্তিগত তথ্য ও ঠিকানা",
                    icon = Icons.Default.Edit,
                    accentColor = accent
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (useEnglish) "Full Name *" else "ক্লায়েন্টের নাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ProfileInfoRow(
                        icon = Icons.Default.Phone,
                        label = if (useEnglish) "Registered Mobile (Fixed)" else "নিবন্ধিত মোবাইল (অপরিবর্তনীয়)",
                        value = client.mobile
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(if (useEnglish) "Email Address" else "ইমেইল ঠিকানা") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(if (useEnglish) "Address" else "ঠিকানা") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Button(
                        onClick = {
                            viewModel.updateClientProfile(
                                clientId = client.id,
                                name = name,
                                email = email,
                                address = address,
                                profilePhotoUrl = photoPath,
                                updatePhoto = true
                            )
                        },
                        enabled = name.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (useEnglish) "Save Profile" else "প্রোফাইল সংরক্ষণ করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }

            ProfileSectionCard(
                title = if (useEnglish) "Linked Projects (${clientProjects.size})" else "যুক্ত প্রজেক্টসমূহ (${BanglaFormatter.toBanglaDigits(clientProjects.size, useEnglishNums)})",
                icon = Icons.Default.Apartment,
                accentColor = accent
            ) {
                if (clientProjects.isEmpty()) {
                    Text(
                        text = if (useEnglish) "No projects linked yet." else "এখনো কোনো প্রজেক্ট যুক্ত হয়নি।",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    clientProjects.forEach { proj ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(proj.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(proj.siteAddress, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                UniqueIdBadge(code = proj.effectiveUniqueCode(), compact = true, accentColor = accent, useEnglish = useEnglish)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onOpenOrganizationProfile,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
            ) {
                Icon(Icons.Default.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (useEnglish) "View Organization Profile" else "প্রতিষ্ঠানের প্রোফাইল দেখুন", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun DetailMetricPill(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = valueColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun ChangePasswordModal(
    useEnglish: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var pwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    val valid = pwd.length >= 6 && pwd == confirmPwd

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (useEnglish) "Change Password" else "নতুন পাসওয়ার্ড সেট করুন", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pwd,
                    onValueChange = { pwd = it },
                    label = { Text(if (useEnglish) "New Password (min 6 chars)" else "নতুন পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = pwd.isNotEmpty() && pwd.length < 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_new_input")
                )
                OutlinedTextField(
                    value = confirmPwd,
                    onValueChange = { confirmPwd = it },
                    label = { Text(if (useEnglish) "Confirm Password" else "পুনরায় পাসওয়ার্ড লিখুন") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    isError = confirmPwd.isNotEmpty() && pwd != confirmPwd,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("change_password_confirm_input")
                )
                if (confirmPwd.isNotEmpty() && pwd != confirmPwd) {
                    Text(
                        text = if (useEnglish) "Passwords do not match" else "পাসওয়ার্ড দুটি মিলছে না",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(pwd) },
                enabled = valid,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_password_save_button")
            ) {
                Text(if (useEnglish) "Save" else "সংরক্ষণ")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("change_password_cancel_button")
            ) {
                Text(if (useEnglish) "Cancel" else "বাতিল")
            }
        }
    )
}
