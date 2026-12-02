package com.example.ui.screens.profile

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppRole
import com.example.data.model.OrganizationEntity
import com.example.ui.components.StatusChip
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.VoucherPhotoStorage
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveContractorCode
import com.example.util.effectiveUniqueCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared Organization Profile Screen visible from EVERY user portal
 * (Contractor, Supervisor, Worker, Client).
 * - Tapping the Header Avatar in any role opens this Organization Profile Page.
 * - Contractors also see an "Edit Organization Info & Photos" CTA.
 * - Non-contractors only see public firm & contractor contact details (zero sensitive data leakage).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedOrganizationProfileScreen(
    uiState: UiState,
    isContractorOwner: Boolean,
    onBack: () -> Unit,
    onEditOrganization: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val org = uiState.organization ?: OrganizationEntity(id = "org_1")
    val orgCode = remember(org) { org.effectiveUniqueCode() }
    val contractorCode = remember(org) { org.effectiveContractorCode() }
    val accent = uiState.activeRole.adaptiveAccent()

    var logoBitmap by remember(org.logoPhotoUrl) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(org.logoPhotoUrl) {
        logoBitmap = if (org.logoPhotoUrl.isNullOrBlank()) null else {
            withContext(Dispatchers.IO) { VoucherPhotoStorage.loadProfileBitmap(context, org.logoPhotoUrl) }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("shared_organization_profile_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (useEnglish) "Organization Profile" else "প্রতিষ্ঠানের প্রোফাইল ও বিবরণ",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("org_profile_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (useEnglish) "Back" else "ফিরে যান"
                        )
                    }
                },
                actions = {
                    if (isContractorOwner) {
                        TextButton(
                            onClick = onEditOrganization,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("org_profile_top_edit_btn")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (useEnglish) "Edit" else "সম্পাদনা",
                                fontWeight = FontWeight.Bold
                            )
                        }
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
            // Hero Organization Banner
            Surface(
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F2C59), Color(0xFF1E3A8A), Color(0xFF1E40AF))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White.copy(alpha = 0.16f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val loaded = logoBitmap
                                if (loaded != null) {
                                    Image(
                                        bitmap = loaded.asImageBitmap(),
                                        contentDescription = org.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Image(
                                        painter = painterResource(id = R.drawable.app_logo_icon_1793904556653),
                                        contentDescription = org.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = org.name.ifBlank { if (useEnglish) "Construction Firm" else "নির্মাণ প্রতিষ্ঠান" },
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (org.address.isNotBlank()) {
                                    Text(
                                        text = org.address,
                                        color = Color(0xFFDBEAFE),
                                        fontSize = 12.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QrCode2,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = orgCode,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                    )
                                }
                            }
                            StatusChip(
                                text = if (org.isSetupComplete) {
                                    if (useEnglish) "Verified Firm" else "নিবন্ধিত প্রতিষ্ঠান"
                                } else {
                                    if (useEnglish) "Active Firm" else "সক্রিয় প্রতিষ্ঠান"
                                },
                                backgroundColor = Color.White.copy(alpha = 0.18f),
                                textColor = Color.White
                            )
                        }
                    }
                }
            }

            // Copyable Org ID Card + Organization Information
            ProfileSectionCard(
                title = if (useEnglish) "Organization Details" else "প্রতিষ্ঠানের পরিচিতি ও তথ্য",
                icon = Icons.Default.Business,
                accentColor = accent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (useEnglish) "Organization ID" else "প্রতিষ্ঠানের ইউনিক আইডি",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    UniqueIdBadge(
                        code = orgCode,
                        accentColor = accent,
                        useEnglish = useEnglish
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                ProfileInfoRow(
                    icon = Icons.Default.Apartment,
                    label = if (useEnglish) "Organization Name" else "প্রতিষ্ঠানের নাম",
                    value = org.name.ifBlank { "-" }
                )
                ProfileInfoRow(
                    icon = Icons.Default.LocationOn,
                    label = if (useEnglish) "Office Address" else "অফিসের ঠিকানা",
                    value = org.address.ifBlank { if (useEnglish) "Not provided" else "নির্ধারিত নয়" }
                )
                ProfileInfoRow(
                    icon = Icons.Default.Phone,
                    label = if (useEnglish) "Office Phone" else "অফিস ফোন নম্বর",
                    value = org.phone.ifBlank { org.contractorMobile.ifBlank { "-" } }
                )
                ProfileInfoRow(
                    icon = Icons.Default.MyLocation,
                    label = if (useEnglish) "Default Site Geofence" else "ডিফল্ট সাইট জিও-ফেন্স সীমা",
                    value = "${BanglaFormatter.toBanglaDigits(org.defaultGeofenceMeters, useEnglishNums)} ${if (useEnglish) "meters" else "মিটার"}"
                )
                ProfileInfoRow(
                    icon = Icons.Default.Visibility,
                    label = if (useEnglish) "Client Worker Headcount Visibility" else "ক্লায়েন্টকে শ্রমিক সংখ্যা প্রদর্শন",
                    value = if (org.showWorkerCountToClient) {
                        if (useEnglish) "Visible to clients" else "চালু আছে"
                    } else {
                        if (useEnglish) "Hidden from clients" else "বন্ধ আছে"
                    }
                )

                val officePhone = org.phone.ifBlank { org.contractorMobile }
                if (officePhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = { VoucherPhotoStorage.safeDialPhone(context, officePhone) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (useEnglish) "Call Office ($officePhone)" else "অফিসে কল করুন ($officePhone)",
                            color = accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Contractor Owner Card
            ProfileSectionCard(
                title = if (useEnglish) "Contractor / Managing Director" else "প্রতিষ্ঠানের প্রধান ঠিকাদার",
                icon = Icons.Default.Person,
                accentColor = AppRole.CONTRACTOR.adaptiveAccent()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    WorkerProfileAvatar(
                        name = org.contractorName.ifBlank { "ঠ" },
                        photoPathOrUri = org.contractorPhotoUrl,
                        size = 56.dp,
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        fallbackTextSize = 20.sp,
                        modifier = Modifier.border(1.5.dp, AppRole.CONTRACTOR.adaptiveAccent(), androidx.compose.foundation.shape.CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = org.contractorName.ifBlank { if (useEnglish) "Contractor" else "প্রধান ঠিকাদার" },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        UniqueIdBadge(
                            code = contractorCode,
                            accentColor = AppRole.CONTRACTOR.adaptiveAccent(),
                            useEnglish = useEnglish
                        )
                    }
                }

                if (org.contractorMobile.isNotBlank()) {
                    ProfileInfoRow(
                        icon = Icons.Default.Smartphone,
                        label = if (useEnglish) "Mobile Number" else "মোবাইল নম্বর",
                        value = org.contractorMobile
                    )
                }
                if (org.contractorEmail.isNotBlank()) {
                    ProfileInfoRow(
                        icon = Icons.Default.Email,
                        label = if (useEnglish) "Email Address" else "ইমেইল ঠিকানা",
                        value = org.contractorEmail
                    )
                }

                if (org.contractorMobile.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { VoucherPhotoStorage.safeDialPhone(context, org.contractorMobile) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (useEnglish) "Call" else "কল করুন", color = accent, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { VoucherPhotoStorage.safeSendSms(context, org.contractorMobile) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (useEnglish) "SMS" else "মেসেজ", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (isContractorOwner) {
                // Contractor-only stats & Edit button
                ProfileSectionCard(
                    title = if (useEnglish) "Organization Overview" else "প্রতিষ্ঠানের পরিসংখ্যান",
                    icon = Icons.Default.Assessment,
                    accentColor = accent
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OrgStatMiniBox(
                            label = if (useEnglish) "Projects" else "প্রজেক্ট",
                            value = BanglaFormatter.toBanglaDigits(uiState.projects.size, useEnglishNums),
                            modifier = Modifier.weight(1f)
                        )
                        OrgStatMiniBox(
                            label = if (useEnglish) "Supervisors" else "সুপারভাইজার",
                            value = BanglaFormatter.toBanglaDigits(uiState.workers.count { it.isSupervisor }, useEnglishNums),
                            modifier = Modifier.weight(1f)
                        )
                        OrgStatMiniBox(
                            label = if (useEnglish) "Workers" else "শ্রমিক",
                            value = BanglaFormatter.toBanglaDigits(uiState.workers.count { !it.isSupervisor }, useEnglishNums),
                            modifier = Modifier.weight(1f)
                        )
                        OrgStatMiniBox(
                            label = if (useEnglish) "Clients" else "ক্লায়েন্ট",
                            value = BanglaFormatter.toBanglaDigits(uiState.clients.size, useEnglishNums),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = onEditOrganization,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("org_profile_edit_cta")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Edit Organization Info & Logo" else "প্রতিষ্ঠানের তথ্য ও ছবি সম্পাদনা করুন",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OrgStatMiniBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
