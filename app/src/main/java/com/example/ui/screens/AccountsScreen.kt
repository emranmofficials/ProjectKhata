package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AddedByRole
import com.example.data.model.ApprovalStatus
import com.example.ui.components.DailyEntrySkeleton
import com.example.ui.components.DashboardMetricsSkeleton
import com.example.ui.components.NavyGradientCard
import com.example.ui.components.StatusChip
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    listState: LazyListState = rememberLazyListState(),
    currentSubRoute: String = "root",
    onSubRouteChange: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    var selectedSubSection by rememberSaveable { mutableStateOf(0) } // 0: Overview, 1: Wages & Payments, 2: Materials, 3: Site Expenses, 4: Client Inflow

    LaunchedEffect(currentSubRoute) {
        selectedSubSection = when (currentSubRoute) {
            "payments" -> 1
            "materials" -> 2
            "expenses" -> 3
            "client_inflow" -> 4
            else -> 0
        }
    }

    fun selectSection(index: Int) {
        selectedSubSection = index
        val route = when (index) {
            1 -> "payments"
            2 -> "materials"
            3 -> "expenses"
            4 -> "client_inflow"
            else -> "root"
        }
        onSubRouteChange(route)
    }

    // Memoized financial totals to prevent recomputing sums on every recomposition
    val totalClientInflow = remember(uiState.clientPayments) {
        uiState.clientPayments.sumOf { it.amount }
    }
    val totalWagesEarned = remember(uiState.attendances) {
        uiState.attendances.sumOf { it.earnedWage }
    }
    val totalMaterials = remember(uiState.materials) {
        uiState.materials.sumOf { it.totalAmount }
    }
    val totalSiteExpenses = remember(uiState.siteExpenses) {
        uiState.siteExpenses
            .filter { it.status == ApprovalStatus.APPROVED }
            .sumOf { it.amount }
    }
    val totalExpenditure = totalWagesEarned + totalMaterials + totalSiteExpenses
    val totalLaborPaid = remember(uiState.payments) {
        uiState.payments.sumOf { it.amount }
    }
    val netLaborDue = (totalWagesEarned - totalLaborPaid).coerceAtLeast(0.0)

    var showNewPaymentDialog by rememberSaveable { mutableStateOf(false) }
    var showNewMaterialDialog by rememberSaveable { mutableStateOf(false) }
    var showNewClientPaymentDialog by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))

        // Title
        Text(
            text = if (useEnglish) "Financial Accounts & Costing" else "হিসাব ও ব্যয় বিবরণী",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Sub-navigation Scrollable Tabs
        ScrollableTabRow(
            selectedTabIndex = selectedSubSection,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            Tab(
                selected = selectedSubSection == 0,
                onClick = { selectSection(0) },
                text = { Text(if (useEnglish) "Overview" else "ড্যাশবোর্ড", maxLines = 1) }
            )
            Tab(
                selected = selectedSubSection == 1,
                onClick = { selectSection(1) },
                text = { Text(if (useEnglish) "Labor Payments" else "মজুরি ও পেমেন্ট", maxLines = 1) }
            )
            Tab(
                selected = selectedSubSection == 2,
                onClick = { selectSection(2) },
                text = { Text(if (useEnglish) "Materials" else "মালামাল খরচ", maxLines = 1) }
            )
            Tab(
                selected = selectedSubSection == 3,
                onClick = { selectSection(3) },
                text = { Text(if (useEnglish) "Site Expenses" else "সাইট খরচ", maxLines = 1) }
            )
            Tab(
                selected = selectedSubSection == 4,
                onClick = { selectSection(4) },
                text = { Text(if (useEnglish) "Client Inflow" else "ক্লায়েন্ট পেমেন্ট", maxLines = 1) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedSubSection) {
            0 -> AccountsDashboard(
                totalClientInflow = totalClientInflow,
                totalExpenditure = totalExpenditure,
                totalWages = totalWagesEarned,
                totalMaterials = totalMaterials,
                totalSiteExpenses = totalSiteExpenses,
                netLaborDue = netLaborDue,
                useEnglish = useEnglish,
                useEnglishNums = useEnglishNums,
                isLoading = uiState.isLoading || uiState.isEntriesLoading,
                listState = listState,
                onNewPaymentClick = { showNewPaymentDialog = true },
                onNewMaterialClick = { showNewMaterialDialog = true },
                onNewClientPaymentClick = { showNewClientPaymentDialog = true }
            )
            1 -> LaborPaymentsTab(
                uiState = uiState,
                useEnglish = useEnglish,
                useEnglishNums = useEnglishNums,
                onAddPaymentClick = { showNewPaymentDialog = true }
            )
            2 -> MaterialsTab(
                uiState = uiState,
                useEnglish = useEnglish,
                useEnglishNums = useEnglishNums,
                onAddMaterialClick = { showNewMaterialDialog = true }
            )
            3 -> SiteExpensesTab(
                uiState = uiState,
                viewModel = viewModel,
                useEnglish = useEnglish,
                useEnglishNums = useEnglishNums
            )
            4 -> ClientInflowTab(
                uiState = uiState,
                viewModel = viewModel,
                useEnglish = useEnglish,
                useEnglishNums = useEnglishNums,
                onAddClientPaymentClick = { showNewClientPaymentDialog = true }
            )
        }
    }

    // Modal: New Cash Payment with FIFO info (PRD CT-C4, CT-16)
    if (showNewPaymentDialog) {
        NewPaymentDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showNewPaymentDialog = false }
        )
    }

    // Modal: New Material Entry (PRD CT-C7)
    if (showNewMaterialDialog) {
        NewMaterialDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showNewMaterialDialog = false }
        )
    }

    // Modal: New Client Payment (PRD CT-C6)
    if (showNewClientPaymentDialog) {
        NewClientPaymentDialog(
            uiState = uiState,
            viewModel = viewModel,
            onDismiss = { showNewClientPaymentDialog = false }
        )
    }
}

@Composable
fun AccountsDashboard(
    totalClientInflow: Double,
    totalExpenditure: Double,
    totalWages: Double,
    totalMaterials: Double,
    totalSiteExpenses: Double,
    netLaborDue: Double,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    isLoading: Boolean = false,
    listState: LazyListState = rememberLazyListState(),
    onNewPaymentClick: () -> Unit,
    onNewMaterialClick: () -> Unit,
    onNewClientPaymentClick: () -> Unit
) {
    val trackEmptyColor = MaterialTheme.colorScheme.outlineVariant

    LazyColumn(
        state = listState,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            if (isLoading) {
                DashboardMetricsSkeleton()
            } else {
                NavyGradientCard {
                    Text(
                        text = if (useEnglish) "Net Financial Position" else "প্রতিষ্ঠানিক আর্থিক সারাংশ",
                        color = Color(0xFFDBEAFE),
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (useEnglish) "Total Received" else "মোট আদায় (ক্লায়েন্ট)",
                                fontSize = 11.sp,
                                color = Color(0xFFBFDBFE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BanglaFormatter.formatTaka(totalClientInflow, useEnglishNums),
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (useEnglish) "Total Expense" else "মোট ব্যয় (সাইট)",
                                fontSize = 11.sp,
                                color = Color(0xFFBFDBFE),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = BanglaFormatter.formatTaka(totalExpenditure, useEnglishNums),
                                color = Color(0xFFFCA5A5),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color(0x33FFFFFF))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${if (useEnglish) "Pending Labor Wage Due: " else "শ্রমিকদের বকেয়া মজুরি: "} ${BanglaFormatter.formatTaka(netLaborDue, useEnglishNums)}",
                        color = Color(0xFFFEF08A),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Expense Distribution Chart (Donut Chart representation)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (useEnglish) "Expense Breakdown" else "ব্যয়ের অনুপাত ও ভাগ",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    val rawTotal = totalWages + totalMaterials + totalSiteExpenses
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Donut Graphic
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                                if (rawTotal <= 0.0) {
                                    drawArc(
                                        color = trackEmptyColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                } else {
                                    val sweep1 = ((totalWages / rawTotal) * 360f).toFloat()
                                    val sweep2 = ((totalMaterials / rawTotal) * 360f).toFloat()
                                    val sweep3 = ((totalSiteExpenses / rawTotal) * 360f).toFloat()

                                    if (sweep1 > 0f) {
                                        drawArc(
                                            color = Color(0xFF2563EB),
                                            startAngle = -90f,
                                            sweepAngle = sweep1,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                    if (sweep2 > 0f) {
                                        drawArc(
                                            color = Color(0xFFEAB308),
                                            startAngle = -90f + sweep1,
                                            sweepAngle = sweep2,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                    if (sweep3 > 0f) {
                                        drawArc(
                                            color = Color(0xFFEC4899),
                                            startAngle = -90f + sweep1 + sweep2,
                                            sweepAngle = sweep3,
                                            useCenter = false,
                                            style = stroke
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (rawTotal > 0.0) BanglaFormatter.toBanglaDigits("100%", useEnglishNums) else BanglaFormatter.toBanglaDigits("0%", useEnglishNums),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LegendItem(
                                color = Color(0xFF2563EB),
                                label = if (useEnglish) "Wages" else "শ্রমিক মজুরি",
                                amount = totalWages,
                                useEnglishNums = useEnglishNums
                            )
                            LegendItem(
                                color = Color(0xFFEAB308),
                                label = if (useEnglish) "Materials" else "মালামাল ক্রয়",
                                amount = totalMaterials,
                                useEnglishNums = useEnglishNums
                            )
                            LegendItem(
                                color = Color(0xFFEC4899),
                                label = if (useEnglish) "Site Cost" else "অনুষঙ্গিক খরচ",
                                amount = totalSiteExpenses,
                                useEnglishNums = useEnglishNums
                            )
                        }
                    }
                }
            }
        }

        // Quick Finance Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onNewPaymentClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("accounts_quick_pay_wage_button")
                ) {
                    Text(
                        text = if (useEnglish) "+ Pay Wage" else "+ মজুরি",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onNewMaterialClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF0D9488),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("accounts_quick_add_material_button")
                ) {
                    Text(
                        text = if (useEnglish) "+ Material" else "+ মালামাল",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onNewClientPaymentClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF15803D),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("accounts_quick_client_cash_button")
                ) {
                    Text(
                        text = if (useEnglish) "+ Client Bill" else "+ ক্লায়েন্ট বিল",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String, amount: Double, useEnglishNums: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, shape = RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = BanglaFormatter.formatTaka(amount, useEnglishNums),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
fun LaborPaymentsTab(
    uiState: UiState,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onAddPaymentClick: () -> Unit
) {
    val workersById = remember(uiState.workers) { uiState.workers.associateBy { it.id } }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (useEnglish) "Labor Payment Records (FIFO)" else "মজুরি প্রদানের ইতিহাস (FIFO বরাদ্দ)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAddPaymentClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (useEnglish) "+ Payment" else "+ পেমেন্ট",
                        maxLines = 1
                    )
                }
            }
        }

        if (uiState.isLoading || uiState.isEntriesLoading) {
            items(4) {
                DailyEntrySkeleton()
            }
        } else if (uiState.payments.isEmpty()) {
            item {
                AccountsEmptyCard(
                    icon = Icons.Default.Payments,
                    message = if (useEnglish) "No cash payments recorded yet" else "কোনো পেমেন্ট রেকর্ড পাওয়া যায়নি"
                )
            }
        } else {
            items(uiState.payments, key = { it.id }) { pay ->
                val worker = workersById[pay.workerId]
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = worker?.name ?: "শ্রমিক",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "তারিখ: ${BanglaFormatter.formatBanglaDate(pay.paymentDate, useEnglishNums)} • পদ্ধতি: ${pay.method}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (pay.note.isNotEmpty()) {
                                Text(
                                    text = pay.note,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = BanglaFormatter.formatTaka(pay.amount, useEnglishNums),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = StatusSuccess,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MaterialsTab(
    uiState: UiState,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onAddMaterialClick: () -> Unit
) {
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }
    var previewVoucher by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (useEnglish) "Site Materials Received" else "সাইটে প্রাপ্ত মালামালের তালিকা",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAddMaterialClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = if (useEnglish) "+ Material" else "+ মালামাল",
                        maxLines = 1
                    )
                }
            }
        }

        if (uiState.isLoading || uiState.isEntriesLoading) {
            items(3) {
                DailyEntrySkeleton()
            }
        } else if (uiState.materials.isEmpty()) {
            item {
                AccountsEmptyCard(
                    icon = Icons.Default.Inventory2,
                    message = if (useEnglish) "No material entries recorded yet" else "কোনো মালামালের এন্ট্রি পাওয়া যায়নি"
                )
            }
        } else {
            items(uiState.materials, key = { it.id }) { mat ->
                val project = projectsById[mat.projectId]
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
                                text = mat.itemName,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusChip(
                                text = if (mat.addedByRole == AddedByRole.CLIENT) "ক্লায়েন্ট যুক্ত (লক)" else "ঠিকাদার যুক্ত",
                                backgroundColor = if (mat.addedByRole == AddedByRole.CLIENT) StatusWarningBg else StatusInfoBg,
                                textColor = if (mat.addedByRole == AddedByRole.CLIENT) StatusWarning else StatusInfo
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "প্রজেক্ট: ${project?.name ?: "সাইট"} • পরিমাণ: ${BanglaFormatter.toBanglaDigits(mat.quantity, useEnglishNums)} ${mat.unit} @ ৳ ${BanglaFormatter.toBanglaDigits(mat.unitPrice.toInt(), useEnglishNums)}",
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
                                text = "চালান: ${mat.invoiceOrSlipNumber.ifEmpty { "নাই" }}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = BanglaFormatter.formatTaka(mat.totalAmount, useEnglishNums),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1
                            )
                        }
                        if (mat.voucherPhotoUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusSuccessBg,
                                modifier = Modifier.clickable {
                                    previewVoucher = mat.voucherPhotoUrl to mat.itemName
                                }
                            ) {
                                Text(
                                    text = if (useEnglish) "View Voucher Photo ✓" else "ভাউচার ছবি দেখুন ✓",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    previewVoucher?.let { (photoPath, title) ->
        com.example.util.VoucherPhotoViewerDialog(
            photoPathOrUri = photoPath,
            title = title,
            useEnglish = useEnglish,
            onDismiss = { previewVoucher = null }
        )
    }
}

@Composable
fun SiteExpensesTab(
    uiState: UiState,
    viewModel: ContractorViewModel,
    useEnglish: Boolean,
    useEnglishNums: Boolean
) {
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }
    val workersById = remember(uiState.workers) { uiState.workers.associateBy { it.id } }
    var previewVoucher by remember { mutableStateOf<Pair<String, String>?>(null) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Text(
                text = if (useEnglish) "Supervisor Incidentals & Site Expenses" else "সুপারভাইজারের সাইট অনুষঙ্গিক খরচ",
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (uiState.siteExpenses.isEmpty()) {
            item {
                AccountsEmptyCard(
                    icon = Icons.Default.ReceiptLong,
                    message = if (useEnglish) "No site expenses submitted yet" else "কোনো সাইট খরচ জমা দেওয়া হয়নি"
                )
            }
        } else {
            items(uiState.siteExpenses, key = { it.id }) { exp ->
                val project = projectsById[exp.projectId]
                val sup = workersById[exp.supervisorId]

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
                                text = exp.expenseCategory,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusChip(
                                text = exp.status.banglaLabel,
                                backgroundColor = when (exp.status) {
                                    ApprovalStatus.APPROVED -> StatusSuccessBg
                                    ApprovalStatus.PENDING -> StatusWarningBg
                                    ApprovalStatus.REJECTED -> StatusUrgentBg
                                },
                                textColor = when (exp.status) {
                                    ApprovalStatus.APPROVED -> StatusSuccess
                                    ApprovalStatus.PENDING -> StatusWarning
                                    ApprovalStatus.REJECTED -> StatusUrgent
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "প্রজেক্ট: ${project?.name ?: "সাইট"} • সুপারভাইজার: ${sup?.name ?: "অজানা"}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (exp.note.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = exp.note,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (exp.voucherPhotoUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusSuccessBg,
                                modifier = Modifier.clickable {
                                    previewVoucher = exp.voucherPhotoUrl to exp.expenseCategory
                                }
                            ) {
                                Text(
                                    text = if (useEnglish) "View Voucher Photo ✓" else "ভাউচার ছবি দেখুন ✓",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusSuccess,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = BanglaFormatter.formatTaka(exp.amount, useEnglishNums),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )

                            if (exp.status == ApprovalStatus.PENDING) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = { viewModel.approveSiteExpense(exp, approve = true) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color(0xFF15803D),
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 40.dp)
                                    ) {
                                        Text(if (useEnglish) "Approve" else "অনুমোদন", fontSize = 12.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.approveSiteExpense(exp, approve = false, reason = "যথাযথ ভাউচার জমা নেই") },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.heightIn(min = 40.dp)
                                    ) {
                                        Text(if (useEnglish) "Reject" else "বাতিল", color = StatusUrgent, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewVoucher?.let { (photoPath, title) ->
        com.example.util.VoucherPhotoViewerDialog(
            photoPathOrUri = photoPath,
            title = title,
            useEnglish = useEnglish,
            onDismiss = { previewVoucher = null }
        )
    }
}

@Composable
fun ClientInflowTab(
    uiState: UiState,
    viewModel: ContractorViewModel,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onAddClientPaymentClick: () -> Unit
) {
    val projectsById = remember(uiState.projects) { uiState.projects.associateBy { it.id } }
    val clientsById = remember(uiState.clients) { uiState.clients.associateBy { it.id } }
    var selectedProjectIdForLedger by remember { mutableStateOf<String?>(null) }
    val allProjectBillSummaries = remember(
        uiState.projects,
        uiState.attendances,
        uiState.materials,
        uiState.siteExpenses,
        uiState.clientPayments
    ) {
        uiState.projects.map { proj ->
            com.example.util.ClientBillCalculator.calculateProjectClientBill(
                project = proj,
                attendances = uiState.attendances,
                materials = uiState.materials,
                siteExpenses = uiState.siteExpenses,
                clientPayments = uiState.clientPayments
            )
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        if (allProjectBillSummaries.isNotEmpty()) {
            item {
                Text(
                    text = if (useEnglish) "Project Bill Ledgers & PDF Export (CT-C9)" else "প্রজেক্টভিত্তিক বিল খতিয়ান ও PDF",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            items(allProjectBillSummaries, key = { "client_bill_${it.project.id}" }) { summary ->
                val client = clientsById[summary.project.clientId]
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                text = BanglaFormatter.formatTaka(summary.totalClientBillable, useEnglishNums),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = if (summary.isPerHeadBilling) {
                                if (useEnglish) {
                                    "Client: ${client?.name ?: "Unknown"} • ${com.example.util.ClientBillCalculator.formatHeadUnits(summary.effectiveHeadUnits, useEnglishNums)} head-days × ${BanglaFormatter.formatTaka(summary.perHeadRate, useEnglishNums)}/head"
                                } else {
                                    "ক্লায়েন্ট: ${client?.name ?: "অজানা"} • হাজিরা: ${com.example.util.ClientBillCalculator.formatHeadUnits(summary.effectiveHeadUnits, useEnglishNums)} জন × ${BanglaFormatter.formatTaka(summary.perHeadRate, useEnglishNums)}/জন"
                                }
                            } else {
                                if (useEnglish) {
                                    "Client: ${client?.name ?: "Unknown"} • Materials: ${BanglaFormatter.formatTaka(summary.materialsAmount, useEnglishNums)}"
                                } else {
                                    "ক্লায়েন্ট: ${client?.name ?: "অজানা"} • মালামাল: ${BanglaFormatter.formatTaka(summary.materialsAmount, useEnglishNums)}"
                                }
                            },
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            FilledTonalButton(
                                onClick = { selectedProjectIdForLedger = summary.project.id },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (useEnglish) "Ledger & PDF" else "বিল খতিয়ান ও PDF",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (useEnglish) "Client Payments Received" else "ক্লায়েন্টের জমাকৃত কিস্তির তালিকা",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onAddClientPaymentClick,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(if (useEnglish) "+ Inflow" else "+ কিস্তি", maxLines = 1)
                }
            }
        }

        if (uiState.clientPayments.isEmpty()) {
            item {
                AccountsEmptyCard(
                    icon = Icons.Default.AccountBalanceWallet,
                    message = if (useEnglish) "No client payments recorded yet" else "কোনো ক্লায়েন্ট কিস্তি এখনো জমা হয়নি"
                )
            }
        } else {
            items(uiState.clientPayments, key = { it.id }) { cp ->
                val project = projectsById[cp.projectId]
                val client = clientsById[cp.clientId]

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = project?.name ?: "প্রজেক্ট",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ক্লায়েন্ট: ${client?.name ?: "অজানা"} • রসিদ: ${cp.receiptNumber.ifEmpty { "নাই" }}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "পদ্ধতি: ${cp.paymentMethod} • ${BanglaFormatter.formatBanglaDate(cp.paymentDate, useEnglishNums)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = BanglaFormatter.formatTaka(cp.amount, useEnglishNums),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = StatusSuccess,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    selectedProjectIdForLedger?.let { projId ->
        val proj = projectsById[projId]
        if (proj != null) {
            BillLedgerSheetDialog(
                project = proj,
                uiState = uiState,
                viewModel = viewModel,
                onDismiss = { selectedProjectIdForLedger = null }
            )
        }
    }
}

@Composable
private fun AccountsEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun openAccountsDatePicker(
    context: android.content.Context,
    currentIso: String,
    onPicked: (String) -> Unit
) {
    val cal = Calendar.getInstance()
    val parts = currentIso.split("-")
    val y = parts.getOrNull(0)?.toIntOrNull() ?: cal.get(Calendar.YEAR)
    val m = (parts.getOrNull(1)?.toIntOrNull()?.minus(1)) ?: cal.get(Calendar.MONTH)
    val d = parts.getOrNull(2)?.toIntOrNull() ?: cal.get(Calendar.DAY_OF_MONTH)
    DatePickerDialog(context, { _, year, month, day ->
        onPicked(String.format("%04d-%02d-%02d", year, month + 1, day))
    }, y, m, d).show()
}

// Dialog: New Cash Payment with FIFO info (PRD CT-C4, CT-16)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewPaymentDialog(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val activeWorkers = remember(uiState.workers) { uiState.workers.filter { it.isActive } }
    val defaultDate = remember(uiState.attendances) {
        uiState.attendances.maxOfOrNull { it.attendanceDate } ?: BanglaFormatter.todayIsoDate()
    }

    var selectedWorkerId by remember { mutableStateOf(activeWorkers.firstOrNull()?.id ?: "") }
    var amount by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(defaultDate) }
    var note by remember { mutableStateOf("") }

    val selectedWorkerDue = remember(selectedWorkerId, uiState.attendances, uiState.payments) {
        val earned = uiState.attendances.filter { it.workerId == selectedWorkerId }.sumOf { it.earnedWage }
        val paid = uiState.payments.filter { it.workerId == selectedWorkerId }.sumOf { it.amount }
        (earned - paid).coerceAtLeast(0.0)
    }
    val parsedAmount = amount.toDoubleOrNull() ?: 0.0
    val isValid = selectedWorkerId.isNotBlank() && parsedAmount > 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (useEnglish) "Record Cash Payment (FIFO)" else "ক্যাশ মজুরি পেমেন্ট (FIFO বরাদ্দ)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (useEnglish) "Select Worker *" else "শ্রমিক নির্বাচন করুন *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeWorkers.forEach { w ->
                        FilterChip(
                            selected = selectedWorkerId == w.id,
                            onClick = { selectedWorkerId = w.id },
                            label = { Text(w.name, maxLines = 1) }
                        )
                    }
                }

                if (selectedWorkerId.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${if (useEnglish) "Current Wage Due: " else "বর্তমান বকেয়া মজুরি: "}${BanglaFormatter.formatTaka(selectedWorkerDue, useEnglishNums)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = BanglaFormatter.formatBanglaDate(date, useEnglishNums),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (useEnglish) "Payment Date" else "পেমেন্টের তারিখ") },
                    trailingIcon = {
                        IconButton(onClick = { openAccountsDatePicker(context, date) { date = it } }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openAccountsDatePicker(context, date) { date = it } }
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(if (useEnglish) "Amount (৳) *" else "পরিমাণ (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (useEnglish) "Note / Voucher" else "নোট বা মন্তব্য") },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (useEnglish) "Cancel" else "বাতিল") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (isValid) {
                                viewModel.recordCashPayment(selectedWorkerId, parsedAmount, date, note.trim(), onDismiss)
                            }
                        },
                        enabled = isValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (useEnglish) "Save" else "সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

// Dialog: New Material Entry (PRD CT-C7)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewMaterialDialog(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val defaultDate = remember(uiState.attendances) {
        uiState.attendances.maxOfOrNull { it.attendanceDate } ?: BanglaFormatter.todayIsoDate()
    }

    var selectedProjectId by remember { mutableStateOf(uiState.projects.firstOrNull()?.id ?: "") }
    var itemName by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf("বস্তা") }
    var qty by remember { mutableStateOf("") }
    var unitPrice by remember { mutableStateOf("") }
    var entryDate by remember { mutableStateOf(defaultDate) }
    var invoice by remember { mutableStateOf("") }
    var voucherPhotoUrl by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            voucherPhotoUrl = com.example.util.VoucherPhotoStorage.persistVoucherPhoto(context, uri)
        }
    }

    val q = qty.toDoubleOrNull() ?: 0.0
    val up = unitPrice.toDoubleOrNull() ?: 0.0
    val calculatedTotal = q * up
    val isValid = selectedProjectId.isNotBlank() && itemName.trim().isNotBlank() && q > 0.0 && up > 0.0
    val quickUnits = listOf("বস্তা", "টন", "সিএফটি", "পিস")

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (useEnglish) "Add Construction Material" else "নতুন মালামাল অন্তর্ভুক্ত করুন",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (useEnglish) "Select Project *" else "প্রজেক্ট নির্বাচন করুন *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.projects.forEach { p ->
                        FilterChip(
                            selected = selectedProjectId == p.id,
                            onClick = { selectedProjectId = p.id },
                            label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = itemName,
                    onValueChange = { itemName = it },
                    label = { Text(if (useEnglish) "Material Name *" else "মালামালের নাম (সিমেন্ট, রড) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it },
                        label = { Text(if (useEnglish) "Qty *" else "পরিমাণ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text(if (useEnglish) "Unit" else "একক") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickUnits.forEach { u ->
                        FilterChip(
                            selected = unit == u,
                            onClick = { unit = u },
                            label = { Text(u, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = unitPrice,
                    onValueChange = { unitPrice = it },
                    label = { Text(if (useEnglish) "Unit Price (৳) *" else "প্রতি একক দর (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (calculatedTotal > 0.0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (useEnglish) "Estimated Total" else "মোট মূল্য",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = BanglaFormatter.formatTaka(calculatedTotal, useEnglishNums),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = BanglaFormatter.formatBanglaDate(entryDate, useEnglishNums),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (useEnglish) "Date" else "তারিখ") },
                    trailingIcon = {
                        IconButton(onClick = { openAccountsDatePicker(context, entryDate) { entryDate = it } }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openAccountsDatePicker(context, entryDate) { entryDate = it } }
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = invoice,
                    onValueChange = { invoice = it },
                    label = { Text(if (useEnglish) "Invoice / Slip No." else "চালান / মেমো নম্বর") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (voucherPhotoUrl.isBlank()) {
                                if (useEnglish) "Attach Voucher Photo" else "ভাউচার ছবি যুক্ত করুন"
                            } else {
                                if (useEnglish) "Photo Attached ✓" else "ভাউচার সংযুক্ত ✓"
                            },
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (voucherPhotoUrl.isNotBlank()) {
                        IconButton(onClick = { voucherPhotoUrl = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Remove photo")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (useEnglish) "Cancel" else "বাতিল") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (isValid) {
                                viewModel.addMaterial(
                                    projectId = selectedProjectId,
                                    itemName = itemName.trim(),
                                    unit = unit.trim().ifEmpty { "পিস" },
                                    qty = q,
                                    unitPrice = up,
                                    date = entryDate,
                                    invoice = invoice.trim(),
                                    voucherPhotoUrl = voucherPhotoUrl,
                                    onSuccess = onDismiss
                                )
                            }
                        },
                        enabled = isValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (useEnglish) "Save" else "সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}

// Dialog: New Client Payment
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewClientPaymentDialog(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val defaultDate = remember(uiState.attendances) {
        uiState.attendances.maxOfOrNull { it.attendanceDate } ?: BanglaFormatter.todayIsoDate()
    }

    var selectedProjectId by remember { mutableStateOf(uiState.projects.firstOrNull()?.id ?: "") }
    val project = uiState.projects.find { it.id == selectedProjectId }
    val client = uiState.clients.find { it.id == project?.clientId }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("ব্যাংক চেক") }
    var paymentDate by remember { mutableStateOf(defaultDate) }
    var receipt by remember { mutableStateOf("") }

    val parsedAmount = amount.toDoubleOrNull() ?: 0.0
    val isValid = project != null && parsedAmount > 0.0
    val paymentMethods = listOf("ব্যাংক চেক", "ক্যাশ", "ব্যাংক ট্রান্সফার", "বিকাশ/নগদ")

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = if (useEnglish) "Record Client Payment" else "ক্লায়েন্ট পেমেন্ট গ্রহণ",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (useEnglish) "Select Project *" else "প্রজেক্ট নির্বাচন করুন *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.projects.forEach { p ->
                        FilterChip(
                            selected = selectedProjectId == p.id,
                            onClick = { selectedProjectId = p.id },
                            label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }

                if (client != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${if (useEnglish) "Client: " else "ক্লায়েন্ট: "}${client.name}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(if (useEnglish) "Amount Received (৳) *" else "জমাকৃত টাকার পরিমাণ (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    paymentMethods.forEach { pm ->
                        FilterChip(
                            selected = method == pm,
                            onClick = { method = pm },
                            label = { Text(pm, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = BanglaFormatter.formatBanglaDate(paymentDate, useEnglishNums),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (useEnglish) "Payment Date" else "পেমেন্টের তারিখ") },
                    trailingIcon = {
                        IconButton(onClick = { openAccountsDatePicker(context, paymentDate) { paymentDate = it } }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "তারিখ নির্বাচন")
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { openAccountsDatePicker(context, paymentDate) { paymentDate = it } }
                )

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = receipt,
                    onValueChange = { receipt = it },
                    label = { Text(if (useEnglish) "Money Receipt No." else "মানি রসিদ নম্বর") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text(if (useEnglish) "Cancel" else "বাতিল") }
                    Spacer(modifier = Modifier.width(6.dp))
                    Button(
                        onClick = {
                            if (isValid && project != null) {
                                viewModel.addClientPayment(
                                    project.id,
                                    project.clientId,
                                    parsedAmount,
                                    paymentDate,
                                    method,
                                    receipt.trim(),
                                    "",
                                    onDismiss
                                )
                            }
                        },
                        enabled = isValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (useEnglish) "Save" else "সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}
