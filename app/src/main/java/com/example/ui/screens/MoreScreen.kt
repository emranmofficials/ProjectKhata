package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.*
import com.example.ui.components.StatusChip
import com.example.ui.screens.profile.ContractorUserProfileScreen
import com.example.ui.screens.profile.SharedOrganizationProfileScreen
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.VoucherPhotoStorage
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveContractorCode
import com.example.util.effectiveUniqueCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MoreScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    initialSubPage: String? = null,
    listState: LazyListState = rememberLazyListState(),
    currentSubRoute: String = "root",
    onPushSubRoute: (String) -> Unit = {},
    onPopSubRoute: () -> Unit = {},
    onOpenRoleSwitcher: () -> Unit = {},
    onLogout: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage

    var localSubPage by rememberSaveable { mutableStateOf(initialSubPage) }

    LaunchedEffect(initialSubPage) {
        if (initialSubPage != null) {
            localSubPage = initialSubPage
        }
    }

    val activeSubPage = when {
        currentSubRoute != "root" -> currentSubRoute
        else -> localSubPage
    }

    val handleBackFromSubPage: () -> Unit = {
        localSubPage = null
        onPopSubRoute()
    }

    when (activeSubPage) {
        "approvals" -> ApprovalsHubScreen(
            uiState = uiState,
            viewModel = viewModel,
            onBack = handleBackFromSubPage
        )
        "designations" -> DesignationsScreen(
            uiState = uiState,
            viewModel = viewModel,
            onBack = handleBackFromSubPage
        )
        "audit" -> AuditLogsScreen(
            uiState = uiState,
            onBack = handleBackFromSubPage
        )
        "settings" -> SettingsScreen(
            uiState = uiState,
            viewModel = viewModel,
            onBack = handleBackFromSubPage
        )
        "contractor_profile" -> ContractorUserProfileScreen(
            uiState = uiState,
            viewModel = viewModel,
            onBack = handleBackFromSubPage,
            onOpenOrganizationProfile = {
                localSubPage = "profile"
                onPushSubRoute("profile")
            }
        )
        "profile" -> SharedOrganizationProfileScreen(
            uiState = uiState,
            isContractorOwner = uiState.currentAccount?.role == AppRole.CONTRACTOR,
            onBack = handleBackFromSubPage,
            onEditOrganization = {
                localSubPage = "edit_org"
                onPushSubRoute("edit_org")
            }
        )
        "edit_org" -> OrgProfileScreen(
            uiState = uiState,
            viewModel = viewModel,
            onBack = handleBackFromSubPage
        )
        "help" -> HelpAndInfoScreen(
            useEnglish = useEnglish,
            onBack = handleBackFromSubPage
        )
        else -> MoreMainMenu(
            uiState = uiState,
            viewModel = viewModel,
            listState = listState,
            onOpenRoleSwitcher = onOpenRoleSwitcher,
            onLogout = onLogout,
            onNavigateToSubPage = { subPage ->
                localSubPage = subPage
                onPushSubRoute(subPage)
            },
            modifier = modifier
        )
    }
}

@Composable
fun MoreMainMenu(
    uiState: UiState,
    viewModel: ContractorViewModel,
    listState: LazyListState = rememberLazyListState(),
    onOpenRoleSwitcher: () -> Unit = {},
    onLogout: () -> Unit = {},
    onNavigateToSubPage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val pendingApprovalsCount = remember(uiState.attendances, uiState.dailyEntries, uiState.siteExpenses) {
        uiState.attendances.count { !it.isWithinGeofence && it.approvalStatus == ApprovalStatus.PENDING } +
            uiState.dailyEntries.count { it.isBackdated && it.status == DailyEntryStatus.SUBMITTED } +
            uiState.dailyEntries.count { it.status == DailyEntryStatus.HANDOVER_NEEDED } +
            uiState.siteExpenses.count { it.status == ApprovalStatus.PENDING }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        // Header Card with Contractor Info & Unique IDs (PRD CT-M1, CT-M6)
        item {
            val contractorCode = uiState.organization?.effectiveContractorCode() ?: "CTR-000000"
            val orgCode = uiState.organization?.effectiveUniqueCode() ?: "ORG-000000"
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onNavigateToSubPage("contractor_profile") }
                    .testTag("more_contractor_profile_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WorkerProfileAvatar(
                            name = uiState.organization?.contractorName ?: "ঠ",
                            photoPathOrUri = uiState.organization?.contractorPhotoUrl,
                            size = 54.dp,
                            backgroundColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            fallbackTextSize = 20.sp
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.organization?.contractorName ?: "ঠিকাদার",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = uiState.organization?.name ?: "প্রতিষ্ঠান",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = uiState.organization?.contractorMobile ?: "",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UniqueIdBadge(
                            code = contractorCode,
                            compact = true,
                            accentColor = MaterialTheme.colorScheme.primary,
                            useEnglish = useEnglish
                        )
                        UniqueIdBadge(
                            code = orgCode,
                            compact = true,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            useEnglish = useEnglish
                        )
                    }
                }
            }
        }

        // Quick 4-Role Switcher Tile
        item {
            MenuTile(
                icon = Icons.Default.SwitchAccount,
                title = if (useEnglish) "Switch Interface Role (4 Roles)" else "রোল / ইন্টারফেস পরিবর্তন (৪টি রোল)",
                subtitle = if (useEnglish) "Contractor, Supervisor, Worker, or Client portal" else "ঠিকাদার, সুপারভাইজার, শ্রমিক বা ক্লায়েন্ট ইন্টারফেসে যান",
                onClick = onOpenRoleSwitcher
            )
        }

        // Section 1: Operations
        item {
            Text(
                text = if (useEnglish) "Management & Approvals" else "ব্যবস্থাপনা ও অনুমোদন",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.VerifiedUser,
                title = if (useEnglish) "Entry Approvals Hub" else "এন্ট্রি অনুমোদন হাব",
                subtitle = if (useEnglish) "Geofence deviations, backdated, handover & site bills" else "সাইটের বাইরের হাজিরা, ব্যাকডেটেড, হস্তান্তর ও সাইট খরচ",
                badgeCount = pendingApprovalsCount,
                onClick = { onNavigateToSubPage("approvals") }
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.Badge,
                title = if (useEnglish) "Designations & Wage Rates" else "পদ ও মজুরি হার",
                subtitle = if (useEnglish) "Daily wages, OT rates, half-day ratios" else "দৈনিক মজুরি, ওভারটাইম রেট ও পদের তালিকা",
                onClick = { onNavigateToSubPage("designations") }
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.Security,
                title = if (useEnglish) "Audit Logs" else "অডিট লগ (নিরাপত্তা খতিয়ান)",
                subtitle = if (useEnglish) "Immutable record of all changes" else "প্রতিটি পরিবর্তন ও অনুমোদনের রেকর্ড",
                onClick = { onNavigateToSubPage("audit") }
            )
        }

        // Section 2: Organization & Preferences
        item {
            Text(
                text = if (useEnglish) "Settings & Preferences" else "সেটিংস ও প্রতিষ্ঠান",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.Person,
                title = if (useEnglish) "My Profile & Details" else "আমার প্রোফাইল ও বিস্তারিত",
                subtitle = if (useEnglish) "Contractor ID, photo, email, security & password" else "ইউজার আইডি, ছবি, ইমেইল ও পাসওয়ার্ড পরিবর্তন",
                onClick = { onNavigateToSubPage("contractor_profile") }
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.Business,
                title = if (useEnglish) "Organization Profile" else "প্রতিষ্ঠানের প্রোফাইল ও বিবরণ",
                subtitle = if (useEnglish) "Firm ID, logo, address, phone & geofence" else "প্রতিষ্ঠানের আইডি, লোগো, ঠিকানা ও জিওফেন্স",
                onClick = { onNavigateToSubPage("profile") }
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.Tune,
                title = if (useEnglish) "Language & System Settings" else "ভাষা ও সিস্টেম সেটিংস",
                subtitle = if (useEnglish) "Bengali/English, numerals, dark mode" else "বাংলা/ইংরেজি, বাংলা সংখ্যা ও ডার্ক থিম",
                onClick = { onNavigateToSubPage("settings") }
            )
        }

        item {
            MenuTile(
                icon = Icons.Default.HelpOutline,
                title = if (useEnglish) "Help & Documentation" else "সহায়তা ও তথ্য",
                subtitle = if (useEnglish) "User guide, version, privacy rules" else "ব্যবহার নির্দেশিকা, সংস্করণ ও নীতি",
                onClick = { onNavigateToSubPage("help") }
            )
        }

        item {
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp)
                    .heightIn(min = 50.dp)
                    .testTag("contractor_logout_button")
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

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            icon = { Icon(Icons.Default.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(if (useEnglish) "Sign Out?" else "লগআউট করবেন?") },
            text = {
                Text(
                    if (useEnglish) "You will be returned to the login screen. All saved data remains intact."
                    else "আপনি লগইন স্ক্রিনে ফিরে যাবেন। আপনার সংরক্ষিত সকল তথ্য নিরাপদ থাকবে।"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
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
                TextButton(onClick = { showLogoutConfirm = false }) {
                    Text(if (useEnglish) "Cancel" else "বাতিল")
                }
            }
        )
    }
}

@Composable
fun MenuTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("menu_tile_$title")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (badgeCount > 0) {
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = Color(0xFFDC2626),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 4-Tab Approvals Hub (PRD CT-M2 + Supervisor Site Expense Approvals):
 * 1. Out-of-geofence attendances
 * 2. Backdated entries
 * 3. Handover needed
 * 4. Pending Site Expenses
 */
@Composable
fun ApprovalsHubScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onBack: () -> Unit
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    var selectedApprovalTab by rememberSaveable { mutableStateOf(0) }

    val pendingGeofence = remember(uiState.attendances) {
        uiState.attendances.filter { !it.isWithinGeofence && it.approvalStatus == ApprovalStatus.PENDING }
    }
    val pendingBackdated = remember(uiState.dailyEntries) {
        uiState.dailyEntries.filter { it.isBackdated && it.status == DailyEntryStatus.SUBMITTED }
    }
    val handoverEntries = remember(uiState.dailyEntries) {
        uiState.dailyEntries.filter { it.status == DailyEntryStatus.HANDOVER_NEEDED }
    }
    val pendingExpenses = remember(uiState.siteExpenses) {
        uiState.siteExpenses.filter { it.status == ApprovalStatus.PENDING }
    }
    val workersById = remember(uiState.workers) { uiState.workers.associateBy { it.id } }
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = if (useEnglish) "Entry Approvals Hub" else "এন্ট্রি অনুমোদন হাব",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        ScrollableTabRow(
            selectedTabIndex = selectedApprovalTab,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedApprovalTab == 0,
                onClick = { selectedApprovalTab = 0 },
                text = { Text("সাইটের বাইরে (${BanglaFormatter.toBanglaDigits(pendingGeofence.size, useEnglishNums)})", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedApprovalTab == 1,
                onClick = { selectedApprovalTab = 1 },
                text = { Text("ব্যাকডেটেড (${BanglaFormatter.toBanglaDigits(pendingBackdated.size, useEnglishNums)})", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedApprovalTab == 2,
                onClick = { selectedApprovalTab = 2 },
                text = { Text("হস্তান্তর (${BanglaFormatter.toBanglaDigits(handoverEntries.size, useEnglishNums)})", fontSize = 12.sp) }
            )
            Tab(
                selected = selectedApprovalTab == 3,
                onClick = { selectedApprovalTab = 3 },
                text = { Text("সাইট খরচ (${BanglaFormatter.toBanglaDigits(pendingExpenses.size, useEnglishNums)})", fontSize = 12.sp) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedApprovalTab) {
            0 -> {
                if (pendingGeofence.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("সাইটের বাইরে কোনো অনিষ্পন্ন হাজিরা নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(pendingGeofence, key = { it.id }) { att ->
                            val worker = workersById[att.workerId]
                            val project = projectsById[att.projectId]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = worker?.name ?: "শ্রমিক",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusChip("দূরত্ব: ${BanglaFormatter.toBanglaDigits(att.distanceFromSiteMeters.toInt(), useEnglishNums)}মি", StatusUrgentBg, StatusUrgent)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("প্রজেক্ট: ${project?.name ?: "সাইট"}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (att.approvalNote.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("কারণ: ${att.approvalNote}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.approveAttendance(att, approve = true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("অনুমোদন করুন", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.approveAttendance(att, approve = false, reason = "সাইট সীমার বাইরে অবস্থান") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("প্রত্যাখ্যান", color = Color(0xFFDC2626), fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                if (pendingBackdated.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("কোনো ব্যাকডেটেড এন্ট্রি অপেক্ষমাণ নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(pendingBackdated, key = { it.id }) { entry ->
                            val project = projectsById[entry.projectId]
                            val sup = workersById[entry.supervisorId]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(project?.name ?: "প্রজেক্ট", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("তারিখ: ${BanglaFormatter.formatBanglaDate(entry.entryDate, useEnglishNums)} (${entry.backdatedDays} দিন বিলম্বিত)", fontSize = 12.sp, color = StatusWarning)
                                    Text("সুপারভাইজার: ${sup?.name ?: "অজানা"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (entry.backdatedReason.isNotEmpty()) {
                                        Text("কারণ: ${entry.backdatedReason}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.approveDailyEntry(entry, approve = true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("অনুমোদন", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.approveDailyEntry(entry, approve = false, reason = "বিলম্বিত এন্ট্রির গ্রহণযোগ্য কারণ নেই") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("বাতিল", color = Color(0xFFDC2626), fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                if (handoverEntries.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("কোনো হস্তান্তরযোগ্য এন্ট্রি নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(handoverEntries, key = { it.id }) { entry ->
                            val project = projectsById[entry.projectId]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(project?.name ?: "প্রজেক্ট", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
                                    Text("সুপারভাইজার অ্যাসাইনমেন্ট পরিবর্তনের ফলে এন্ট্রিটি অনিষ্পন্ন আছে।", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Button(
                                        onClick = { viewModel.approveDailyEntry(entry, approve = true, reason = "ঠিকাদার কর্তৃক সরাসরি ক্লোজ করা হয়েছে") },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("এন্ট্রি সমাপ্ত বা বন্ধ করুন")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                if (pendingExpenses.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("কোনো অপেক্ষমাণ সাইট খরচ নেই।", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(pendingExpenses, key = { it.id }) { exp ->
                            val project = projectsById[exp.projectId]
                            val sup = workersById[exp.supervisorId]
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(exp.expenseCategory, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                        Text(BanglaFormatter.formatTaka(exp.amount, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Text("${project?.name ?: "সাইট"} • সুপারভাইজার: ${sup?.name ?: "অজানা"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (exp.note.isNotBlank()) {
                                        Text(exp.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { viewModel.approveSiteExpense(exp, approve = true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("অনুমোদন", fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.approveSiteExpense(exp, approve = false, reason = "যথাযথ ভাউচার জমা নেই") },
                                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                        ) {
                                            Text("প্রত্যাখ্যান", color = Color(0xFFDC2626), fontSize = 12.sp)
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

/**
 * Designations & Wage Rates Screen (PRD CT-M4, CT-14, CT-21)
 */
@Composable
fun DesignationsScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onBack: () -> Unit
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    var showAddDesigDialog by rememberSaveable { mutableStateOf(false) }
    var editingDesignation by remember { mutableStateOf<DesignationEntity?>(null) }
    var deletingDesignation by remember { mutableStateOf<DesignationEntity?>(null) }

    val workerCountByDesig = remember(uiState.workers) {
        uiState.workers.groupingBy { it.designationId }.eachCount()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    text = if (useEnglish) "Designations & Wages" else "পদ ও মজুরি হার",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = { showAddDesigDialog = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("add_designation_btn")
            ) {
                Text(if (useEnglish) "+ Add" else "+ নতুন পদ", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            items(uiState.designations, key = { it.id }) { d ->
                val assignedCount = workerCountByDesig[d.id] ?: 0
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(d.nameBengali, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                            Text(
                                text = "৳ ${BanglaFormatter.toBanglaDigits(d.dailyWage.toInt(), useEnglishNums)}/দিন",
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ইংরেজি নাম: ${d.nameEnglish} • ওভারটাইম: ৳ ${BanglaFormatter.toBanglaDigits(d.hourlyOvertimeRate.toInt(), useEnglishNums)}/ঘণ্টা",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (assignedCount > 0) {
                                    "নিযুক্ত শ্রমিক: ${BanglaFormatter.toBanglaDigits(assignedCount, useEnglishNums)} জন • অর্ধদিবস ৫০%"
                                } else {
                                    "অর্ধদিবস নিয়ম: মূল মজুরির ৫০%"
                                },
                                fontSize = 11.sp,
                                color = if (assignedCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Row {
                                IconButton(
                                    onClick = { editingDesignation = d },
                                    modifier = Modifier.size(48.dp).testTag("edit_desig_${d.id}")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = { deletingDesignation = d },
                                    modifier = Modifier.size(48.dp).testTag("delete_desig_${d.id}")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "মুছুন",
                                        tint = if (assignedCount > 0) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f) else MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDesigDialog) {
        var nameBn by remember { mutableStateOf("") }
        var nameEn by remember { mutableStateOf("") }
        var dailyWage by remember { mutableStateOf("") }
        var otRate by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDesigDialog = false },
            title = { Text("নতুন পদ ও মজুরি নির্ধারণ", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("পদের বাংলা নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("ইংরেজি নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = dailyWage, onValueChange = { dailyWage = it }, label = { Text("দৈনিক মজুরি (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = otRate, onValueChange = { otRate = it }, label = { Text("ওভারটাইম রেট প্রতি ঘণ্টা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                val wage = dailyWage.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        val ot = otRate.toDoubleOrNull() ?: 0.0
                        viewModel.addDesignation(nameBn, nameEn, wage, ot) {
                            showAddDesigDialog = false
                        }
                    },
                    enabled = nameBn.isNotBlank() && wage > 0
                ) {
                    Text("সংরক্ষণ")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDesigDialog = false }) { Text("বাতিল") }
            }
        )
    }

    editingDesignation?.let { current ->
        var nameBn by remember(current.id) { mutableStateOf(current.nameBengali) }
        var nameEn by remember(current.id) { mutableStateOf(current.nameEnglish) }
        var dailyWage by remember(current.id) { mutableStateOf(current.dailyWage.toInt().toString()) }
        var otRate by remember(current.id) { mutableStateOf(current.hourlyOvertimeRate.toInt().toString()) }

        AlertDialog(
            onDismissRequest = { editingDesignation = null },
            title = { Text(if (useEnglish) "Edit Designation" else "পদ ও মজুরি সম্পাদনা", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("পদের বাংলা নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("ইংরেজি নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = dailyWage, onValueChange = { dailyWage = it }, label = { Text("দৈনিক মজুরি (৳) *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = otRate, onValueChange = { otRate = it }, label = { Text("ওভারটাইম রেট প্রতি ঘণ্টা (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                val wage = dailyWage.toDoubleOrNull() ?: 0.0
                Button(
                    onClick = {
                        viewModel.updateDesignation(
                            current.copy(
                                nameBengali = nameBn.trim(),
                                nameEnglish = nameEn.trim(),
                                dailyWage = wage,
                                hourlyOvertimeRate = otRate.toDoubleOrNull() ?: 0.0
                            )
                        ) { editingDesignation = null }
                    },
                    enabled = nameBn.isNotBlank() && wage > 0
                ) {
                    Text(if (useEnglish) "Update" else "আপডেট")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingDesignation = null }) { Text(if (useEnglish) "Cancel" else "বাতিল") }
            }
        )
    }

    deletingDesignation?.let { target ->
        val assignedCount = workerCountByDesig[target.id] ?: 0
        AlertDialog(
            onDismissRequest = { deletingDesignation = null },
            title = { Text(if (useEnglish) "Delete Designation?" else "পদটি মুছে ফেলবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (assignedCount > 0) {
                        if (useEnglish) "This designation is assigned to $assignedCount worker(s) and cannot be deleted (PRD CT-21)."
                        else "এই পদটিতে বর্তমানে ${BanglaFormatter.toBanglaDigits(assignedCount, useEnglishNums)} জন শ্রমিক নিযুক্ত আছে, তাই এটি মুছে ফেলা যাবে না (PRD CT-21)।"
                    } else {
                        if (useEnglish) "Are you sure you want to permanently remove '${target.nameBengali}'?"
                        else "আপনি কি নিশ্চিতভাবে '${target.nameBengali}' পদটি মুছে ফেলতে চান?"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDesignation(target)
                        deletingDesignation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (useEnglish) "Delete" else "মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDesignation = null }) { Text(if (useEnglish) "Cancel" else "বাতিল") }
            }
        )
    }
}

/**
 * Immutable Audit Logs Viewer (PRD CT-M9, CT-22)
 */
@Composable
fun AuditLogsScreen(
    uiState: UiState,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("অডিট লগ (সিকিউরিটি জার্নাল)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "ব্যবসায়িক নিয়ম CT-22: প্রতিটি গুরুত্বপূর্ণ কার্যক্রম অপরিবর্তনীয়ভাবে লিপিবদ্ধ হয়।",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            items(uiState.auditLogs, key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.actionType, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                            Text(log.actorRole, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("টার্গেট: ${log.targetRecord}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
                        if (log.newValues.isNotEmpty()) {
                            Text("বিবরণ: ${log.newValues}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Settings Screen (PRD CT-M10)
 */
@Composable
fun SettingsScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = if (uiState.isEnglishLanguage) "System & Display Settings" else "সিস্টেম ও ডিসপ্লে সেটিংস",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Language toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.isEnglishLanguage) "Language" else "ভাষা (Language)",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.isEnglishLanguage) "English" else "বাংলা (ডিফল্ট)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.isEnglishLanguage,
                        onCheckedChange = { viewModel.toggleLanguage() },
                        modifier = Modifier.testTag("settings_language_switch")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

                // Numerals toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.isEnglishLanguage) "Number Format" else "সংখ্যা ফরম্যাট (Numerals)",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.isEnglishNumerals) "English (1, 2, 3)" else "বাংলা সংখ্যা (১, ২, ৩)",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.isEnglishNumerals,
                        onCheckedChange = { viewModel.toggleNumerals() },
                        modifier = Modifier.testTag("settings_numerals_switch")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = MaterialTheme.colorScheme.outlineVariant)

                // Dark Mode toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.isEnglishLanguage) "Dark Mode" else "ডার্ক মোড (Dark Mode)",
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.isDarkMode) (if (uiState.isEnglishLanguage) "Dark theme enabled" else "রাতের ব্যবহারের জন্য ডার্ক থিম চালু")
                            else (if (uiState.isEnglishLanguage) "Light theme active" else "লাইট থিম চালু আছে"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = uiState.isDarkMode,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                        modifier = Modifier.testTag("settings_dark_mode_switch")
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        SupabaseCloudSyncCard(
            uiState = uiState,
            viewModel = viewModel
        )

        Spacer(modifier = Modifier.height(100.dp))
    }
}

@Composable
private fun SupabaseCloudSyncCard(
    uiState: UiState,
    viewModel: ContractorViewModel
) {
    val useEnglish = uiState.isEnglishLanguage
    var showConfigDialog by rememberSaveable { mutableStateOf(false) }

    val statusText = when {
        !uiState.supabaseConfigured -> if (useEnglish) "Not configured" else "কনফিগার করা হয়নি"
        uiState.supabaseConnected == true -> if (useEnglish) "Connected" else "সংযুক্ত (Connected)"
        uiState.supabaseConnected == false -> if (useEnglish) "Attention needed" else "সংযোগ সমস্যা"
        uiState.supabaseHasSession -> if (useEnglish) "Session active" else "সেশন সক্রিয়"
        else -> if (useEnglish) "Configured (untested)" else "কনফিগার করা আছে"
    }

    val badgeContainer = when {
        uiState.supabaseConnected == true -> MaterialTheme.colorScheme.primaryContainer
        uiState.supabaseConnected == false -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeContent = when {
        uiState.supabaseConnected == true -> MaterialTheme.colorScheme.onPrimaryContainer
        uiState.supabaseConnected == false -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    Icon(
                        imageVector = if (uiState.supabaseConnected == true) Icons.Default.CloudDone else Icons.Default.Cloud,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Supabase Cloud Sync" else "Supabase ক্লাউড সিঙ্ক",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    color = badgeContainer,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeContent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = if (useEnglish) {
                    "Offline-first mode: all changes save to local Room DB first and sync automatically to Supabase Postgres."
                } else {
                    "অফলাইন-ফার্স্ট মোড: সব ডেটা প্রথমে লোকাল Room ডাটাবেজে সেভ হয় এবং অনলাইনে থাকলে Supabase Postgres-এ সিঙ্ক হয়।"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (uiState.supabaseConfigured) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "URL: ${uiState.supabaseUrl}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Anon Key: ${uiState.supabaseAnonKeyMasked}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val syncTimeText = uiState.lastSyncedAt?.let { ts ->
                            val formatted = remember(ts) {
                                java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                                    .format(java.util.Date(ts))
                            }
                            if (useEnglish) "Last synced: $formatted" else "সর্বশেষ সিঙ্ক: $formatted"
                        } ?: if (useEnglish) "Not synced yet" else "এখনো সিঙ্ক হয়নি"
                        Text(
                            text = syncTimeText + if (uiState.hasPendingCloudSync) {
                                if (useEnglish) " • Pending changes" else " • পেন্ডিং পরিবর্তন আছে"
                            } else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            uiState.supabaseStatusMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.supabaseConnected == false) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.testSupabaseConnection() },
                    enabled = !uiState.isSupabaseTesting && !uiState.isSupabaseSyncing,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supabase_test_connection_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (uiState.isSupabaseTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useEnglish) "Test" else "টেস্ট",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = { viewModel.syncWithSupabase(silent = false) },
                    enabled = uiState.supabaseConfigured && !uiState.isSupabaseSyncing && !uiState.isSupabaseTesting,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("supabase_sync_now_btn"),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (uiState.isSupabaseSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (useEnglish) "Sync Now" else "সিঙ্ক করুন",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            TextButton(
                onClick = { showConfigDialog = true },
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("supabase_configure_btn")
            ) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (useEnglish) "Configure URL & Key" else "URL ও Key সেটআপ করুন")
            }
        }
    }

    if (showConfigDialog) {
        var urlInput by remember(uiState.supabaseUrl) { mutableStateOf(uiState.supabaseUrl) }
        var keyInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showConfigDialog = false },
            title = {
                Text(
                    text = if (useEnglish) "Configure Supabase Project" else "Supabase প্রজেক্ট সেটআপ",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (useEnglish) {
                            "You can also set SUPABASE_URL and SUPABASE_ANON_KEY in your .env file."
                        } else {
                            "চাইলে প্রজেক্টের .env ফাইলেও SUPABASE_URL এবং SUPABASE_ANON_KEY সেট করতে পারেন।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Supabase Project URL *") },
                        placeholder = { Text("https://xxxx.supabase.co") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = keyInput,
                        onValueChange = { keyInput = it },
                        label = { Text("Supabase Anon / Publishable Key *") },
                        placeholder = { Text("eyJhbGciOi...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveSupabaseCredentials(urlInput, keyInput)
                        showConfigDialog = false
                    },
                    enabled = urlInput.trim().isNotEmpty() && keyInput.trim().isNotEmpty()
                ) {
                    Text(if (useEnglish) "Save & Test" else "সংরক্ষণ ও টেস্ট")
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            viewModel.resetSupabaseCredentialsToDefaults()
                            showConfigDialog = false
                        }
                    ) {
                        Text(if (useEnglish) "Use .env" else ".env ব্যবহার")
                    }
                    TextButton(onClick = { showConfigDialog = false }) {
                        Text(if (useEnglish) "Cancel" else "বাতিল")
                    }
                }
            }
        )
    }
}

/**
 * Organization Profile (PRD CT-M3)
 */
@Composable
fun OrgProfileScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val org = uiState.organization
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    var orgName by remember(org) { mutableStateOf(org?.name ?: "") }
    var orgAddress by remember(org) { mutableStateOf(org?.address ?: "") }
    var orgPhone by remember(org) { mutableStateOf(org?.phone ?: "") }
    var contractorName by remember(org) { mutableStateOf(org?.contractorName ?: "") }
    var orgLogoPath by remember(org) { mutableStateOf(org?.logoPhotoUrl) }
    var contractorPhotoPath by remember(org) { mutableStateOf(org?.contractorPhotoUrl) }
    var geofenceMeters by remember(org) { mutableFloatStateOf((org?.defaultGeofenceMeters ?: 150).toFloat().coerceIn(50f, 500f)) }
    var showWorkerCountToClient by remember(org) { mutableStateOf(org?.showWorkerCountToClient ?: false) }

    val orgLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistOrganizationLogo(context, uri)
                }
                if (saved.isNotBlank()) orgLogoPath = saved
            }
        }
    }
    val contractorPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistContractorPhoto(context, uri)
                }
                if (saved.isNotBlank()) contractorPhotoPath = saved
            }
        }
    }

    BackHandler(onBack = onBack)

    var orgLogoBitmap by remember(orgLogoPath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(orgLogoPath) {
        orgLogoBitmap = if (orgLogoPath.isNullOrBlank()) null else {
            withContext(Dispatchers.IO) { VoucherPhotoStorage.loadProfileBitmap(context, orgLogoPath) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(
                text = if (useEnglish) "Edit Organization Profile" else "প্রতিষ্ঠানের তথ্য সম্পাদনা",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (org != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UniqueIdBadge(
                    code = org.effectiveUniqueCode(),
                    label = if (useEnglish) "Org ID" else "প্রতিষ্ঠান",
                    useEnglish = useEnglish,
                    modifier = Modifier.weight(1f)
                )
                UniqueIdBadge(
                    code = org.effectiveContractorCode(),
                    label = if (useEnglish) "User ID" else "ঠিকাদার",
                    useEnglish = useEnglish,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                contractorPhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WorkerProfileAvatar(
                                name = contractorName.ifBlank { "ঠ" },
                                photoPathOrUri = contractorPhotoPath,
                                size = 44.dp,
                                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                fallbackTextSize = 16.sp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (useEnglish) "Your Photo" else "ঠিকাদারের ছবি",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (useEnglish) "Tap to change" else "পরিবর্তন করুন",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 72.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                orgLogoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val loaded = orgLogoBitmap
                                if (loaded != null) {
                                    Image(
                                        bitmap = loaded.asImageBitmap(),
                                        contentDescription = if (useEnglish) "Firm Logo" else "প্রতিষ্ঠানের লোগো",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Business,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (useEnglish) "Firm Logo" else "প্রতিষ্ঠানের লোগো",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (useEnglish) "Tap to change" else "পরিবর্তন করুন",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = orgName,
                    onValueChange = { orgName = it },
                    label = { Text(if (useEnglish) "Organization Name *" else "প্রতিষ্ঠানের নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("org_profile_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = orgAddress,
                    onValueChange = { orgAddress = it },
                    label = { Text(if (useEnglish) "Office Address *" else "অফিসের ঠিকানা *") },
                    modifier = Modifier.fillMaxWidth().testTag("org_profile_address_input"),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = orgPhone,
                    onValueChange = { orgPhone = it },
                    label = { Text(if (useEnglish) "Business Phone" else "অফিস ফোন নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = contractorName,
                    onValueChange = { contractorName = it },
                    label = { Text(if (useEnglish) "Contractor Full Name *" else "ঠিকাদারের পূর্ণ নাম *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                if (!org?.contractorEmail.isNullOrBlank() || !org?.contractorMobile.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (useEnglish) "Registered Login Credentials" else "নিবন্ধিত লগইন তথ্য",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text("ইমেইল: ${org?.contractorEmail ?: "-"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("মোবাইল: ${org?.contractorMobile ?: "-"}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (useEnglish) "Default Site Geofence" else "ডিফল্ট সাইট জিও-ফেন্স",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${BanglaFormatter.toBanglaDigits(geofenceMeters.toInt(), useEnglishNums)} ${if (useEnglish) "m" else "মিটার"}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = geofenceMeters,
                        onValueChange = { geofenceMeters = it },
                        valueRange = 50f..500f,
                        steps = 8
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useEnglish) "Show Worker Count to Client" else "ক্লায়েন্টকে শ্রমিক সংখ্যা দেখান",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = if (useEnglish) "Allow clients to view active headcount on sites" else "ক্লায়েন্ট পোর্টালে দৈনিক শ্রমিক সংখ্যা দৃশ্যমান রাখুন",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showWorkerCountToClient,
                        onCheckedChange = { showWorkerCountToClient = it }
                    )
                }

                Button(
                    onClick = {
                        viewModel.updateOrganizationProfile(
                            name = orgName,
                            address = orgAddress,
                            phone = orgPhone,
                            contractorName = contractorName,
                            defaultGeofenceMeters = geofenceMeters.toInt(),
                            showWorkerCountToClient = showWorkerCountToClient,
                            logoPhotoUrl = orgLogoPath,
                            contractorPhotoUrl = contractorPhotoPath,
                            updatePhotos = true
                        )
                    },
                    enabled = orgName.trim().length >= 2 && orgAddress.trim().length >= 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("org_profile_save_btn"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Save Organization Profile" else "প্রতিষ্ঠানের তথ্য সংরক্ষণ করুন",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(100.dp))
    }
}

/**
 * Help & Information Screen (PRD CT-M11)
 */
@Composable
fun HelpAndInfoScreen(
    useEnglish: Boolean,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "ফিরে যান", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text(if (useEnglish) "Help & App Info" else "সহায়তা ও তথ্য", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onBackground)
        }

        Spacer(modifier = Modifier.height(14.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("প্রজেক্ট খাতা (Project Khata)", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                Text("ভার্সন: ৪.০ (৪-রোল পূর্ণাঙ্গ ইন্টারফেস)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Text("• ঠিকাদার: প্রজেক্ট, শ্রমিক, অনুমোদন, FIFO মজুরি পেমেন্ট ও পূর্ণাঙ্গ হিসাব।", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• সুপারভাইজার: দৈনিক হাজিরা গ্রহণ, ওভারটাইম ও সাইট খরচ জমা।", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• শ্রমিক: নিজের হাজিরা, নির্ধারিত মজুরি ও পেমেন্ট রশিদ দেখা।", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Text("• ক্লায়েন্ট: সাইট অগ্রগতি, মালামাল সরবরাহ ও বিল খতিয়ান।", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Text("সহায়তা হেল্পলাইন: 01712-345678", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(100.dp))
    }
}
