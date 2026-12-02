package com.example.ui.screens.client

import android.app.DatePickerDialog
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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import com.example.data.model.*
import com.example.ui.components.StatusChip
import com.example.ui.screens.profile.ClientDetailedProfileScreen
import com.example.ui.screens.profile.UniqueIdBadge
import com.example.ui.screens.supervisor.RoleDisplaySettingsCard
import com.example.ui.screens.supervisor.RoleEmptyStateCard
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.ClientBillCalculator
import com.example.util.VoucherPhotoStorage
import com.example.util.WorkerProfileAvatar
import com.example.util.effectiveUniqueCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val ClientBrand = AppRole.CLIENT.accentColor

@Composable
fun ClientOverviewScreen(
    uiState: UiState,
    client: ClientEntity?,
    onGoToProjects: () -> Unit,
    onGoToMaterials: () -> Unit,
    onGoToBilling: () -> Unit,
    onOpenOrganizationProfile: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.CLIENT.adaptiveAccent()

    val clientProjects = remember(uiState.projects, client, uiState.currentAccount) {
        when {
            client != null -> uiState.projects.filter { it.clientId == client.id }
            uiState.currentAccount?.role == AppRole.CONTRACTOR -> uiState.projects
            else -> emptyList()
        }
    }
    val projectIds = remember(clientProjects) { clientProjects.map { it.id }.toSet() }

    val clientBillSummaries = remember(
        clientProjects,
        uiState.attendances,
        uiState.materials,
        uiState.siteExpenses,
        uiState.clientPayments
    ) {
        clientProjects.map { proj ->
            ClientBillCalculator.calculateProjectClientBill(
                project = proj,
                attendances = uiState.attendances,
                materials = uiState.materials,
                siteExpenses = uiState.siteExpenses,
                clientPayments = uiState.clientPayments
            )
        }
    }

    val totalWages = remember(clientBillSummaries) { clientBillSummaries.sumOf { it.clientLaborBill } }
    val totalMaterials = remember(clientBillSummaries) { clientBillSummaries.sumOf { it.materialsAmount } }
    val totalSiteExpenses = remember(clientBillSummaries) { clientBillSummaries.sumOf { it.approvedSiteExpenses } }
    val totalProjectCost = remember(clientBillSummaries) { clientBillSummaries.sumOf { it.totalClientBillable } }
    val totalPaidByClient = remember(clientBillSummaries, clientProjects) {
        clientBillSummaries.sumOf { it.recordedClientPayments } + clientProjects.sumOf { it.advancePaymentAmount }
    }
    val balanceDue = (totalProjectCost - totalPaidByClient).coerceAtLeast(0.0)
    val paidRatio = if (totalProjectCost > 0.0) (totalPaidByClient / totalProjectCost).toFloat().coerceIn(0f, 1f) else 0f

    val recentLogs = remember(uiState.dailyEntries, projectIds) {
        uiState.dailyEntries.filter { it.projectId in projectIds }.take(4)
    }
    val projectsById = remember(clientProjects) { clientProjects.associateBy { it.id } }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("client_overview_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 96.dp)
    ) {
        // Royal Indigo Transparency Hero Card with architectural grid & payment ratio
        item(key = "cli_hero") {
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
                                listOf(Color(0xFF4338CA), Color(0xFF3730A3), Color(0xFF231F6B))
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
                                    text = "${BanglaFormatter.getGreeting(useEnglish)}, ${client?.name ?: "ক্লায়েন্ট"}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uiState.organization?.name?.ifBlank { null } ?: "প্রজেক্ট খাতা",
                                    color = Color(0xFFE0E7FF),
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
                                        text = "${BanglaFormatter.toBanglaDigits(clientProjects.size, useEnglishNums)} ${if (useEnglish) "Sites" else "প্রজেক্ট"}",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                client?.let { cl ->
                                    Surface(
                                        color = Color.White.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = cl.effectiveUniqueCode(),
                                            color = Color(0xFFE0E7FF),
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
                                text = if (useEnglish) "Total Project Cost to Date" else "এ পর্যন্ত মোট প্রজেক্ট ব্যয়",
                                color = Color(0xFFC7D2FE),
                                fontSize = 12.sp
                            )
                            Text(
                                text = BanglaFormatter.formatTaka(totalProjectCost, useEnglishNums),
                                color = Color.White,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(if (useEnglish) "Bill Settled" else "বিল পরিশোধের হার", color = Color(0xFFE0E7FF), fontSize = 11.sp)
                                Text("${BanglaFormatter.toBanglaDigits((paidRatio * 100).toInt(), useEnglishNums)}%", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            LinearProgressIndicator(
                                progress = { paidRatio },
                                color = Color(0xFFA5B4FC),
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
                            ClientSummaryPill(
                                label = if (useEnglish) "Paid by You" else "আপনার পরিশোধিত",
                                value = BanglaFormatter.formatTaka(totalPaidByClient, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                            ClientSummaryPill(
                                label = if (useEnglish) "Balance Due" else "বাকি ব্যালেন্স",
                                value = BanglaFormatter.formatTaka(balanceDue, useEnglishNums),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Transparent Cost Breakdown Card
        item(key = "cli_cost_breakdown") {
            val safeTotal = totalProjectCost.coerceAtLeast(1.0)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (useEnglish) "Cost Transparency Breakdown" else "খরচের স্বচ্ছ বিভাজন",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    CostBreakdownRow(
                        label = if (useEnglish) "Materials" else "মালামাল সরবরাহ",
                        amount = BanglaFormatter.formatTaka(totalMaterials, useEnglishNums),
                        ratio = (totalMaterials / safeTotal).toFloat().coerceIn(0f, 1f),
                        barColor = accent
                    )
                    CostBreakdownRow(
                        label = if (useEnglish) "Client Labor Bill (Per-Head)" else "লেবার বিল (মাথা পিছু হিসাব)",
                        amount = BanglaFormatter.formatTaka(totalWages, useEnglishNums),
                        ratio = (totalWages / safeTotal).toFloat().coerceIn(0f, 1f),
                        barColor = AppRole.WORKER.adaptiveAccent()
                    )
                    CostBreakdownRow(
                        label = if (useEnglish) "Approved Site Expenses" else "অনুমোদিত সাইট খরচ",
                        amount = BanglaFormatter.formatTaka(totalSiteExpenses, useEnglishNums),
                        ratio = (totalSiteExpenses / safeTotal).toFloat().coerceIn(0f, 1f),
                        barColor = Color(0xFFD97706)
                    )
                }
            }
        }

        // Quick Actions Row
        item(key = "cli_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGoToMaterials,
                    colors = ButtonDefaults.buttonColors(containerColor = ClientBrand, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (useEnglish) "Materials" else "মালামাল", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onGoToBilling,
                    border = BorderStroke(1.2.dp, accent),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (useEnglish) "Bill Ledger" else "বিল খতিয়ান", color = accent, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Direct Contact Contractor Card with Call + SMS (48dp touch targets)
        uiState.organization?.let { org ->
            item(key = "cli_contractor_contact") {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = org.contractorName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${org.name} • ${org.contractorMobile}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                onClick = {
                                    com.example.util.VoucherPhotoStorage.safeDialPhone(context, org.contractorMobile)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "ঠিকাদারকে কল করুন", tint = accent)
                            }
                            IconButton(
                                onClick = {
                                    com.example.util.VoucherPhotoStorage.safeSendSms(context, org.contractorMobile)
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Message, contentDescription = "ঠিকাদারকে মেসেজ পাঠান", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(
                                onClick = onOpenOrganizationProfile,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Default.Business, contentDescription = if (useEnglish) "Organization Profile" else "প্রতিষ্ঠানের প্রোফাইল", tint = accent)
                            }
                        }
                    }
                }
            }
        }

        // Latest Site Work Progress Updates
        item(key = "cli_logs_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (useEnglish) "Latest Site Progress" else "সর্বশেষ সাইট কাজের অগ্রগতি",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(onClick = onGoToProjects, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(if (useEnglish) "All Sites →" else "সব প্রজেক্ট →", color = accent, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (recentLogs.isEmpty()) {
            item {
                RoleEmptyStateCard(
                    icon = Icons.Default.Construction,
                    title = if (useEnglish) "No Progress Updates Yet" else "এখনো কোনো কাজের আপডেট নেই",
                    subtitle = if (useEnglish) "Daily site reports submitted by your contractor's team will appear here." else "সাইটের দৈনিক কাজের বিবরণ এখানে যুক্ত হবে।",
                    accent = accent
                )
            }
        } else {
            items(recentLogs, key = { it.id }) { log ->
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
                                text = projectsById[log.projectId]?.name ?: "প্রজেক্ট",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BanglaFormatter.formatBanglaDate(log.entryDate, useEnglishNums),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (log.note.isNotBlank()) {
                                Text(
                                    text = log.note,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusChip(
                            text = log.status.banglaLabel,
                            backgroundColor = if (log.status == DailyEntryStatus.APPROVED) StatusSuccessBg else StatusInfoBg,
                            textColor = if (log.status == DailyEntryStatus.APPROVED) StatusSuccess else StatusInfo
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CostBreakdownRow(label: String, amount: String, ratio: Float, barColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(amount, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun ClientSummaryPill(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(text = label, color = Color(0xFFE0E7FF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(text = value, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun ClientProjectsScreen(
    uiState: UiState,
    client: ClientEntity?,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.CLIENT.adaptiveAccent()

    val clientProjects = remember(uiState.projects, client, uiState.currentAccount) {
        when {
            client != null -> uiState.projects.filter { it.clientId == client.id }
            uiState.currentAccount?.role == AppRole.CONTRACTOR -> uiState.projects
            else -> emptyList()
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("client_projects_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        item {
            Text(
                text = if (useEnglish) "My Construction Projects" else "আমার প্রজেক্টসমূহ",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (clientProjects.isEmpty()) {
            item {
                RoleEmptyStateCard(
                    icon = Icons.Default.Apartment,
                    title = if (useEnglish) "No Projects Yet" else "কোনো প্রজেক্ট পাওয়া যায়নি",
                    subtitle = if (useEnglish) "Projects linked to your client account will appear here." else "আপনার অ্যাকাউন্টের অধীনে যুক্ত প্রজেক্টগুলো এখানে দেখাবে।",
                    accent = accent
                )
            }
        } else {
            items(clientProjects, key = { it.id }) { proj ->
                val billSummary = remember(
                    proj,
                    uiState.attendances,
                    uiState.materials,
                    uiState.siteExpenses,
                    uiState.clientPayments
                ) {
                    ClientBillCalculator.calculateProjectClientBill(
                        project = proj,
                        attendances = uiState.attendances,
                        materials = uiState.materials,
                        siteExpenses = uiState.siteExpenses,
                        clientPayments = uiState.clientPayments
                    )
                }
                val projMaterials = billSummary.materialsAmount
                val projWages = billSummary.clientLaborBill
                val projSiteCosts = billSummary.approvedSiteExpenses
                val totalCost = billSummary.totalClientBillable

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = proj.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusChip(
                                text = proj.status.banglaLabel,
                                backgroundColor = when (proj.status) {
                                    ProjectStatus.ACTIVE -> StatusSuccessBg
                                    ProjectStatus.PLANNING -> StatusInfoBg
                                    ProjectStatus.PAUSED -> StatusWarningBg
                                    ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                                },
                                textColor = when (proj.status) {
                                    ProjectStatus.ACTIVE -> StatusSuccess
                                    ProjectStatus.PLANNING -> StatusInfo
                                    ProjectStatus.PAUSED -> StatusWarning
                                    ProjectStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                        UniqueIdBadge(
                            code = proj.effectiveUniqueCode(),
                            compact = true,
                            accentColor = accent,
                            useEnglish = useEnglish
                        )
                        Text(
                            text = "${proj.type.banglaLabel} • ${proj.materialScope.banglaLabel} • ${proj.siteAddress}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (billSummary.isPerHeadBilling && billSummary.perHeadRate > 0.0) {
                            Text(
                                text = if (useEnglish) {
                                    "Per-Head Rate: ${BanglaFormatter.formatTaka(billSummary.perHeadRate, useEnglishNums)}/head • ${ClientBillCalculator.formatHeadUnits(billSummary.effectiveHeadUnits, useEnglishNums)} head-days"
                                } else {
                                    "মাথা পিছু দর: ${BanglaFormatter.formatTaka(billSummary.perHeadRate, useEnglishNums)}/জন • মোট হাজিরা: ${ClientBillCalculator.formatHeadUnits(billSummary.effectiveHeadUnits, useEnglishNums)} জন"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusSuccess
                            )
                        } else if (billSummary.settlementStages > 0) {
                            Text(
                                text = if (useEnglish) {
                                    "Settlement Billing (${billSummary.settlementStages} stages)"
                                } else {
                                    "সেটেলমেন্ট পদ্ধতি (${BanglaFormatter.toBanglaDigits(billSummary.settlementStages, useEnglishNums)} ধাপ)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accent
                            )
                        }
                        if (uiState.organization?.showWorkerCountToClient == true) {
                            val latestAttendanceSummary = remember(uiState.attendances, proj.id) {
                                val projAtts = uiState.attendances.filter {
                                    it.projectId == proj.id && it.approvalStatus != ApprovalStatus.REJECTED
                                }
                                val latestDate = projAtts.maxOfOrNull { it.attendanceDate }
                                if (latestDate == null) {
                                    null
                                } else {
                                    val onSiteCount = projAtts.count {
                                        it.attendanceDate == latestDate &&
                                            (it.status == AttendanceStatus.PRESENT || it.status == AttendanceStatus.HALF_DAY)
                                    }
                                    latestDate to onSiteCount
                                }
                            }
                            StatusChip(
                                text = if (latestAttendanceSummary != null) {
                                    val (latestDate, headCount) = latestAttendanceSummary
                                    val formattedDate = BanglaFormatter.formatBanglaDate(latestDate, useEnglishNums)
                                    if (useEnglish) {
                                        "On-site Workers ($formattedDate): ${BanglaFormatter.toBanglaDigits(headCount, useEnglishNums)}"
                                    } else {
                                        "সাইটে উপস্থিত শ্রমিক ($formattedDate): ${BanglaFormatter.toBanglaDigits(headCount, useEnglishNums)} জন"
                                    }
                                } else {
                                    if (useEnglish) "On-site Workers: 0 recorded" else "সাইটে উপস্থিত শ্রমিক: এখনো হাজিরা নেই"
                                },
                                backgroundColor = AppRole.CLIENT.adaptiveContainer(),
                                textColor = accent,
                                modifier = Modifier.testTag("client_project_worker_count_${proj.id}")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${if (useEnglish) "Started" else "শুরু"}: ${BanglaFormatter.formatBanglaDate(proj.startDate, useEnglishNums)}",
                                fontSize = 12.sp,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            Surface(
                                color = AppRole.CLIENT.adaptiveContainer(),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "${if (useEnglish) "Total" else "মোট"}: ${BanglaFormatter.formatTaka(totalCost, useEnglishNums)}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (billSummary.isPerHeadBilling) (if (useEnglish) "Labor Bill" else "মাথা পিছু বিল")
                                    else (if (useEnglish) "Settlement" else "সেটেলমেন্ট"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (billSummary.isPerHeadBilling) BanglaFormatter.formatTaka(projWages, useEnglishNums)
                                    else "${BanglaFormatter.toBanglaDigits(billSummary.settlementStages, useEnglishNums)} ${if (useEnglish) "stages" else "ধাপ"}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (useEnglish) "Materials" else "মালামাল", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(BanglaFormatter.formatTaka(projMaterials, useEnglishNums), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                Text(if (useEnglish) "Site Cost" else "সাইট খরচ", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(BanglaFormatter.formatTaka(projSiteCosts, useEnglishNums), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClientMaterialsScreen(
    uiState: UiState,
    client: ClientEntity?,
    viewModel: ContractorViewModel,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.CLIENT.adaptiveAccent()
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var sourceFilter by rememberSaveable { mutableStateOf(0) } // 0: All, 1: Client, 2: Contractor

    val clientProjects = remember(uiState.projects, client, uiState.currentAccount) {
        when {
            client != null -> uiState.projects.filter { it.clientId == client.id }
            uiState.currentAccount?.role == AppRole.CONTRACTOR -> uiState.projects
            else -> emptyList()
        }
    }
    val projectIds = remember(clientProjects) { clientProjects.map { it.id }.toSet() }
    val projectsById = remember(clientProjects) { clientProjects.associateBy { it.id } }

    val allMaterials = remember(uiState.materials, projectIds) {
        uiState.materials.filter { it.projectId in projectIds }
    }
    val filteredMaterials = remember(allMaterials, sourceFilter) {
        when (sourceFilter) {
            1 -> allMaterials.filter { it.addedByRole == AddedByRole.CLIENT }
            2 -> allMaterials.filter { it.addedByRole == AddedByRole.CONTRACTOR }
            else -> allMaterials
        }
    }
    val totalMaterialsSum = remember(filteredMaterials) { filteredMaterials.sumOf { it.totalAmount } }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(if (useEnglish) "Add Material" else "মালামাল যোগ করুন") },
                containerColor = ClientBrand,
                contentColor = Color.White,
                modifier = Modifier.testTag("client_add_material_fab")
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
                .testTag("client_materials_screen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
        ) {
            item {
                Text(
                    text = if (useEnglish) "Delivered Site Materials" else "সাইটে সরবরাহকৃত মালামালের তালিকা",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Total Value Strip
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AppRole.CLIENT.adaptiveContainer(),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${BanglaFormatter.toBanglaDigits(filteredMaterials.size, useEnglishNums)} ${if (useEnglish) "entries" else "টি চালান এন্ট্রি"}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${if (useEnglish) "Total" else "মোট মূল্য"}: ${BanglaFormatter.formatTaka(totalMaterialsSum, useEnglishNums)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accent
                        )
                    }
                }
            }

            // Source Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = sourceFilter == 0, onClick = { sourceFilter = 0 }, label = { Text(if (useEnglish) "All" else "সব মালামাল") })
                    FilterChip(selected = sourceFilter == 1, onClick = { sourceFilter = 1 }, label = { Text(if (useEnglish) "By Client" else "ক্লায়েন্ট যুক্ত") })
                    FilterChip(selected = sourceFilter == 2, onClick = { sourceFilter = 2 }, label = { Text(if (useEnglish) "By Contractor" else "ঠিকাদার যুক্ত") })
                }
            }

            if (filteredMaterials.isEmpty()) {
                item {
                    RoleEmptyStateCard(
                        icon = Icons.Default.Inventory2,
                        title = if (useEnglish) "No Materials Found" else "কোনো মালামাল পাওয়া যায়নি",
                        subtitle = if (useEnglish) "Tap 'Add Material' below to log cement, rods, sand, or bricks you supplied." else "আপনার সরবরাহ করা রড, সিমেন্ট বা বালু যোগ করতে নিচের বাটনে ট্যাপ করুন।",
                        accent = accent
                    )
                }
            } else {
                items(filteredMaterials, key = { it.id }) { mat ->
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
                                    text = mat.itemName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = BanglaFormatter.formatTaka(mat.totalAmount, useEnglishNums),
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
                                    text = "${projectsById[mat.projectId]?.name ?: "প্রজেক্ট"} • ${BanglaFormatter.toBanglaDigits(mat.quantity.toInt(), useEnglishNums)} ${mat.unit}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                StatusChip(
                                    text = "যোগ: ${mat.addedByRole.banglaLabel}",
                                    backgroundColor = if (mat.addedByRole == AddedByRole.CLIENT) Color(0xFFE0E7FF) else StatusInfoBg,
                                    textColor = if (mat.addedByRole == AddedByRole.CLIENT) ClientBrand else StatusInfo
                                )
                            }
                            Text(
                                text = "তারিখ: ${BanglaFormatter.formatBanglaDate(mat.deliveryDate, useEnglishNums)}${if (mat.invoiceOrSlipNumber.isNotBlank()) " • চালান: ${mat.invoiceOrSlipNumber}" else ""}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var selectedProjId by remember { mutableStateOf(clientProjects.firstOrNull()?.id ?: "") }
        var itemName by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("বস্তা") }
        var qtyText by remember { mutableStateOf("") }
        var priceText by remember { mutableStateOf("") }
        var deliveryDate by remember { mutableStateOf(BanglaFormatter.todayIsoDate()) }
        var invoice by remember { mutableStateOf("") }
        val unitPresets = listOf("বস্তা", "টন", "সিএফটি", "পিস")

        val qty = qtyText.toDoubleOrNull() ?: 0.0
        val price = priceText.toDoubleOrNull() ?: 0.0
        val previewTotal = qty * price
        val isFormValid = selectedProjId.isNotBlank() && itemName.isNotBlank() && qty > 0.0 && price > 0.0

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (useEnglish) "Add Client Material" else "ক্লায়েন্ট কর্তৃক মালামাল যুক্ত করুন", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        clientProjects.forEach { p ->
                            FilterChip(
                                selected = selectedProjId == p.id,
                                onClick = { selectedProjId = p.id },
                                label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            )
                        }
                    }
                    OutlinedTextField(value = itemName, onValueChange = { itemName = it }, label = { Text("মালামালের নাম *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        unitPresets.forEach { u ->
                            FilterChip(selected = unit == u, onClick = { unit = u }, label = { Text(u, fontSize = 11.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text("পরিমাণ *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("একক") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it },
                        label = { Text("একক মূল্য (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (previewTotal > 0.0) {
                        Surface(
                            color = AppRole.CLIENT.adaptiveContainer(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${if (useEnglish) "Calculated Total" else "হিসাবকৃত মোট মূল্য"}: ${BanglaFormatter.formatTaka(previewTotal, useEnglishNums)}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = BanglaFormatter.formatBanglaDate(deliveryDate, useEnglishNums),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("সরবরাহের তারিখ") },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val cal = java.util.Calendar.getInstance()
                                    DatePickerDialog(context, { _, y, m, d ->
                                        deliveryDate = String.format("%04d-%02d-%02d", y, m + 1, d)
                                    }, cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH), cal.get(java.util.Calendar.DAY_OF_MONTH)).show()
                                }
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = invoice, onValueChange = { invoice = it }, label = { Text("চালান / মেমো নম্বর") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addClientMaterial(
                            projectId = selectedProjId,
                            clientName = client?.name ?: "ক্লায়েন্ট",
                            itemName = itemName,
                            unit = unit,
                            qty = qty,
                            unitPrice = price,
                            date = deliveryDate,
                            invoice = invoice,
                            onSuccess = { showAddDialog = false }
                        )
                    },
                    enabled = isFormValid,
                    colors = ButtonDefaults.buttonColors(containerColor = ClientBrand, contentColor = Color.White)
                ) {
                    Text(if (useEnglish) "Save" else "সংরক্ষণ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(if (useEnglish) "Cancel" else "বাতিল") }
            }
        )
    }
}

@Composable
fun ClientBillingScreen(
    uiState: UiState,
    client: ClientEntity?,
    viewModel: ContractorViewModel,
    onOpenRoleSwitcher: () -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.CLIENT.adaptiveAccent()

    val clientProjects = remember(uiState.projects, client, uiState.currentAccount) {
        when {
            client != null -> uiState.projects.filter { it.clientId == client.id }
            uiState.currentAccount?.role == AppRole.CONTRACTOR -> uiState.projects
            else -> emptyList()
        }
    }
    val projectIds = remember(clientProjects) { clientProjects.map { it.id }.toSet() }
    val projectsById = remember(clientProjects) { clientProjects.associateBy { it.id } }

    val payments = remember(uiState.clientPayments, projectIds) {
        uiState.clientPayments.filter { it.projectId in projectIds }
    }
    val savedLedgers = remember(uiState.billLedgers, projectIds) {
        uiState.billLedgers.filter { it.projectId in projectIds }
    }
    val billSummaries = remember(
        clientProjects,
        uiState.attendances,
        uiState.materials,
        uiState.siteExpenses,
        uiState.clientPayments
    ) {
        clientProjects.map { proj ->
            ClientBillCalculator.calculateProjectClientBill(
                project = proj,
                attendances = uiState.attendances,
                materials = uiState.materials,
                siteExpenses = uiState.siteExpenses,
                clientPayments = uiState.clientPayments
            )
        }
    }
    val totalBilled = remember(billSummaries) { billSummaries.sumOf { it.totalClientBillable } }
    val totalPaid = remember(payments, clientProjects) {
        payments.sumOf { it.amount } + clientProjects.sumOf { it.advancePaymentAmount }
    }
    val balanceDue = (totalBilled - totalPaid).coerceAtLeast(0.0)

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("client_billing_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
    ) {
        item {
            Text(
                text = if (useEnglish) "Billing & Payment History" else "বিল খতিয়ান ও পরিশোধের ইতিহাস",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Billing Summary Card
        item {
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
                        Text(if (useEnglish) "Total Billed" else "মোট বিল", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BanglaFormatter.formatTaka(totalBilled, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (useEnglish) "Paid" else "পরিশোধিত", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BanglaFormatter.formatTaka(totalPaid, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = StatusSuccess, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(if (useEnglish) "Balance" else "বাকি", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(BanglaFormatter.formatTaka(balanceDue, useEnglishNums), fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = StatusUrgent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Per-Head Project Labor Bill Breakdown
        val perHeadSummaries = billSummaries.filter { it.isPerHeadBilling }
        if (perHeadSummaries.isNotEmpty()) {
            item {
                Text(
                    text = if (useEnglish) "Per-Head Labor Bill Breakdown" else "মাথা পিছু লেবার বিল বিবরণ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(perHeadSummaries, key = { "perhead_${it.project.id}" }) { summary ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = summary.project.name,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = BanglaFormatter.formatTaka(summary.clientLaborBill, useEnglishNums),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = accent
                            )
                        }
                        Text(
                            text = if (useEnglish) {
                                "${ClientBillCalculator.formatHeadUnits(summary.effectiveHeadUnits, useEnglishNums)} head-days × ${BanglaFormatter.formatTaka(summary.perHeadRate, useEnglishNums)}/head"
                            } else {
                                "মোট হাজিরা: ${ClientBillCalculator.formatHeadUnits(summary.effectiveHeadUnits, useEnglishNums)} জন × মাথা পিছু ${BanglaFormatter.formatTaka(summary.perHeadRate, useEnglishNums)}/জন"
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val projMaterials = uiState.materials.filter { it.projectId == summary.project.id }
                                        val pdf = com.example.util.PdfBillGenerator.generateProjectBillPdf(
                                            context = context,
                                            organization = uiState.organization,
                                            project = summary.project,
                                            client = client,
                                            summary = summary,
                                            materials = projMaterials,
                                            useEnglish = useEnglish,
                                            useEnglishNums = useEnglishNums
                                        )
                                        com.example.util.PdfBillGenerator.sharePdf(
                                            context = context,
                                            pdfFile = pdf,
                                            title = "${summary.project.name} - Bill Ledger"
                                        )
                                    } catch (e: Exception) {
                                        viewModel.showSnackbar("PDF ত্রুটি: ${e.localizedMessage}")
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (useEnglish) "Download PDF" else "PDF বিল শেয়ার", fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Contractor-sent Saved Bill Ledger Snapshots (PRD CT-C9)
        if (savedLedgers.isNotEmpty()) {
            item {
                Text(
                    text = if (useEnglish) "Verified Bill Ledgers from Contractor" else "ঠিকাদার প্রেরিত বিল খতিয়ান",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(savedLedgers, key = { "saved_ledger_${it.id}" }) { ledger ->
                val proj = projectsById[ledger.projectId]
                val matchingSummary = billSummaries.find { it.project.id == ledger.projectId }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${proj?.name ?: "প্রজেক্ট"} • ${ledger.periodTitle}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusChip(
                                text = if (useEnglish) "Locked" else "লকড খতিয়ান",
                                backgroundColor = StatusSuccessBg,
                                textColor = StatusSuccess
                            )
                        }
                        Text(
                            text = "${BanglaFormatter.formatBanglaDate(ledger.startDate, useEnglishNums)} → ${BanglaFormatter.formatBanglaDate(ledger.endDate, useEnglishNums)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "লেবার: ${BanglaFormatter.formatTaka(ledger.totalWages, useEnglishNums)} • মালামাল: ${BanglaFormatter.formatTaka(ledger.totalMaterials, useEnglishNums)} • বকেয়া: ${BanglaFormatter.formatTaka(ledger.balanceDue, useEnglishNums)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (proj != null && matchingSummary != null) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(
                                    onClick = {
                                        try {
                                            val projMaterials = uiState.materials.filter { it.projectId == proj.id }
                                            val pdf = com.example.util.PdfBillGenerator.generateProjectBillPdf(
                                                context = context,
                                                organization = uiState.organization,
                                                project = proj,
                                                client = client,
                                                summary = matchingSummary,
                                                materials = projMaterials,
                                                useEnglish = useEnglish,
                                                useEnglishNums = useEnglishNums
                                            )
                                            com.example.util.PdfBillGenerator.sharePdf(
                                                context = context,
                                                pdfFile = pdf,
                                                title = "${proj.name} - ${ledger.periodTitle}"
                                            )
                                        } catch (e: Exception) {
                                            viewModel.showSnackbar("PDF ত্রুটি: ${e.localizedMessage}")
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp), tint = accent)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (useEnglish) "Share PDF" else "PDF ডাউনলোড / শেয়ার", color = accent, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (payments.isEmpty()) {
            item {
                RoleEmptyStateCard(
                    icon = Icons.Default.ReceiptLong,
                    title = if (useEnglish) "No Payment Receipts" else "এখনো কোনো পেমেন্ট রশিদ নেই",
                    subtitle = if (useEnglish) "Recorded installment receipts will appear here." else "আপনার জমাকৃত বিল কিস্তির রশিদগুলো এখানে দেখাবে।",
                    accent = accent
                )
            }
        } else {
            items(payments, key = { it.id }) { cp ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = projectsById[cp.projectId]?.name ?: "প্রজেক্ট",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = BanglaFormatter.formatTaka(cp.amount, useEnglishNums),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = StatusSuccess
                            )
                        }
                        Text(
                            text = "${BanglaFormatter.formatBanglaDate(cp.paymentDate, useEnglishNums)} • ${cp.paymentMethod}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (cp.receiptNumber.isNotBlank()) {
                            Surface(
                                color = AppRole.CLIENT.adaptiveContainer(),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "রশিদ নম্বর: ${cp.receiptNumber}",
                                    fontSize = 11.sp,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.currentAccount?.role == AppRole.CONTRACTOR && uiState.clients.size > 1) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (useEnglish) "Switch Client Profile" else "অন্য ক্লায়েন্ট প্রোফাইল দেখুন",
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
                            uiState.clients.forEach { cl ->
                                FilterChip(
                                    selected = cl.id == client?.id,
                                    onClick = { viewModel.setActiveClient(cl.id) },
                                    label = { Text(cl.name) }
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
                brandColor = ClientBrand,
                onOpenRoleSwitcher = onOpenRoleSwitcher
            )
        }
    }
}

@Composable
fun ClientProfileScreen(
    uiState: UiState,
    client: ClientEntity?,
    viewModel: ContractorViewModel,
    onOpenRoleSwitcher: () -> Unit,
    onOpenOrganizationProfile: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val accent = AppRole.CLIENT.adaptiveAccent()

    val clientProjects = remember(uiState.projects, client, uiState.currentAccount) {
        when {
            client != null -> uiState.projects.filter { it.clientId == client.id }
            uiState.currentAccount?.role == AppRole.CONTRACTOR -> uiState.projects
            else -> emptyList()
        }
    }

    var showDetailedProfile by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && client != null) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistProfilePhoto(context, uri)
                }
                if (saved.isNotBlank()) {
                    viewModel.updateClientProfile(
                        clientId = client.id,
                        name = client.name,
                        email = client.email,
                        address = client.address,
                        profilePhotoUrl = saved,
                        updatePhoto = true
                    )
                }
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
            .testTag("client_profile_screen"),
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
                        Box(contentAlignment = Alignment.BottomEnd) {
                            WorkerProfileAvatar(
                                name = client?.name ?: "ক",
                                photoPathOrUri = client?.profilePhotoUrl,
                                size = 60.dp,
                                backgroundColor = ClientBrand,
                                contentColor = Color.White,
                                fallbackTextSize = 22.sp,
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
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = client?.name ?: "ক্লায়েন্ট",
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!client?.mobile.isNullOrBlank()) {
                                Text(
                                    text = client?.mobile ?: "",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "${uiState.organization?.name?.ifBlank { null } ?: "প্রজেক্ট খাতা"} • ${BanglaFormatter.toBanglaDigits(clientProjects.size, useEnglishNums)} ${if (useEnglish) "Projects" else "টি প্রজেক্ট"}",
                                fontSize = 12.sp,
                                color = accent,
                                fontWeight = FontWeight.SemiBold
                            )
                            client?.let { cl ->
                                UniqueIdBadge(
                                    code = cl.effectiveUniqueCode(),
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
                        FilledTonalButton(
                            onClick = { showDetailedProfile = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("cli_detailed_profile_btn")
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
                        Button(
                            onClick = onOpenOrganizationProfile,
                            colors = ButtonDefaults.buttonColors(containerColor = ClientBrand, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("cli_org_profile_btn")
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { VoucherPhotoStorage.safeDialPhone(context, phone) },
                                border = BorderStroke(1.dp, accent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (useEnglish) "Call Contractor" else "ঠিকাদারকে কল", color = accent, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { VoucherPhotoStorage.safeSendSms(context, phone) },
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

        if (uiState.currentAccount?.role == AppRole.CONTRACTOR && uiState.clients.size > 1) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (useEnglish) "Switch Client Profile" else "অন্য ক্লায়েন্ট প্রোফাইল দেখুন",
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
                            uiState.clients.forEach { cl ->
                                FilterChip(
                                    selected = cl.id == client?.id,
                                    onClick = { viewModel.setActiveClient(cl.id) },
                                    label = { Text(cl.name) }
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
                brandColor = ClientBrand,
                onOpenRoleSwitcher = onOpenRoleSwitcher
            )
        }
    }

    if (showDetailedProfile) {
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { showDetailedProfile = false },
            properties = androidx.compose.ui.window.DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            ClientDetailedProfileScreen(
                uiState = uiState,
                client = client,
                clientProjects = clientProjects,
                viewModel = viewModel,
                onBack = { showDetailedProfile = false },
                onOpenOrganizationProfile = {
                    showDetailedProfile = false
                    onOpenOrganizationProfile()
                }
            )
        }
    }
}
