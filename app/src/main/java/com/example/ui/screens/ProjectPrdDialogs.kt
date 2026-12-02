package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.ClientBillCalculator
import com.example.util.PdfBillGenerator

/**
 * PRD CT-P6 & CT-07: Full Edit Project Settings dialog.
 * Client mobile number is strictly immutable (CT-07) and shown as a locked verification badge.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectSettingsDialog(
    project: ProjectEntity,
    client: ClientEntity?,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onDismiss: () -> Unit,
    onSave: (ProjectEntity) -> Unit
) {
    var name by remember(project.id) { mutableStateOf(project.name) }
    var siteAddress by remember(project.id) { mutableStateOf(project.siteAddress) }
    var buildingSpec by remember(project.id) { mutableStateOf(project.buildingSpec) }
    var expectedEndDate by remember(project.id) { mutableStateOf(project.expectedEndDate) }
    var geofenceRadius by remember(project.id) { mutableFloatStateOf(project.geofenceRadiusMeters.toFloat().coerceIn(50f, 500f)) }
    var materialScope by remember(project.id) { mutableStateOf(project.materialScope) }
    var laborBillingMode by remember(project.id) {
        mutableStateOf(
            if (project.type == ProjectType.SQFT || project.type == ProjectType.CONTRACT) {
                if (project.laborBillingMode == LaborBillingMode.NOT_APPLICABLE) LaborBillingMode.PER_HEAD else project.laborBillingMode
            } else LaborBillingMode.NOT_APPLICABLE
        )
    }
    var laborPerHeadRate by remember(project.id) {
        mutableStateOf(if (project.laborPerHeadRate > 0.0) project.laborPerHeadRate.toLong().toString() else "")
    }
    var laborSettlementStages by remember(project.id) {
        mutableStateOf(if (project.laborSettlementStages > 0) project.laborSettlementStages.toString() else "")
    }
    var advanceAmount by remember(project.id) {
        mutableStateOf(if (project.advancePaymentAmount > 0.0) project.advancePaymentAmount.toLong().toString() else "")
    }
    var estimatedBudget by remember(project.id) {
        mutableStateOf(if (project.estimatedBudget > 0.0) project.estimatedBudget.toLong().toString() else "")
    }
    var projectNotes by remember(project.id) { mutableStateOf(project.projectNotes) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useEnglish) "Edit Project Settings" else "প্রজেক্ট সেটিংস সম্পাদনা",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${if (useEnglish) project.type.englishLabel else project.type.banglaLabel} • CT-P6",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("edit_project_close_btn")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // CT-07 Locked Client Mobile Notice
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (useEnglish) "Client (Immutable Mobile — CT-07)" else "ক্লায়েন্ট (মোবাইল অপরিবর্তনীয় — CT-07)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${client?.name ?: "-"} • ${BanglaFormatter.toBanglaDigits(client?.mobile ?: "-", useEnglishNums)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; validationError = null },
                        label = { Text(if (useEnglish) "Project Name *" else "প্রজেক্টের নাম *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_project_name_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = siteAddress,
                        onValueChange = { siteAddress = it; validationError = null },
                        label = { Text(if (useEnglish) "Site Address *" else "সাইটের ঠিকানা *") },
                        modifier = Modifier.fillMaxWidth().testTag("edit_project_address_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = buildingSpec,
                        onValueChange = { buildingSpec = it },
                        label = { Text(if (useEnglish) "Building Specification" else "ভবনের বিবরণ (যেমন: G+6, ইউনিট ইত্যাদি)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = expectedEndDate,
                        onValueChange = { expectedEndDate = it },
                        label = { Text(if (useEnglish) "Expected End Date (YYYY-MM-DD)" else "সম্ভাব্য সমাপ্তির তারিখ (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Material Scope Selector
                    Text(
                        text = if (useEnglish) "Material Scope" else "মালামালের ধরন",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MaterialScope.entries.forEach { scope ->
                            FilterChip(
                                selected = materialScope == scope,
                                onClick = { materialScope = scope },
                                label = {
                                    Text(
                                        text = if (useEnglish) scope.englishLabel else scope.banglaLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Billing Mode for SQFT / CONTRACT or Per-Head Rate for ROJ
                    if (project.type == ProjectType.SQFT || project.type == ProjectType.CONTRACT) {
                        Text(
                            text = if (useEnglish) "Labor Billing Mode" else "লেবার বিলিং ধরন",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(LaborBillingMode.PER_HEAD, LaborBillingMode.SETTLEMENT).forEach { mode ->
                                FilterChip(
                                    selected = laborBillingMode == mode,
                                    onClick = { laborBillingMode = mode },
                                    label = {
                                        Text(
                                            text = if (useEnglish) mode.englishLabel else mode.banglaLabel,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (laborBillingMode == LaborBillingMode.PER_HEAD) {
                            OutlinedTextField(
                                value = laborPerHeadRate,
                                onValueChange = { laborPerHeadRate = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                                label = { Text(if (useEnglish) "Per-Head Labor Bill Rate (৳) *" else "মাথা পিছু লেবার বিল (৳) *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        } else if (laborBillingMode == LaborBillingMode.SETTLEMENT) {
                            OutlinedTextField(
                                value = laborSettlementStages,
                                onValueChange = { laborSettlementStages = it.filter { ch -> ch.isDigit() }; validationError = null },
                                label = { Text(if (useEnglish) "Settlement Stages *" else "সেটেলমেন্ট ধাপ সংখ্যা *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }

                        OutlinedTextField(
                            value = advanceAmount,
                            onValueChange = { advanceAmount = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(if (useEnglish) "Advance Payment Received (৳)" else "অ্যাডভান্স পেমেন্ট (৳)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    } else if (project.type == ProjectType.ROJ) {
                        OutlinedTextField(
                            value = laborPerHeadRate,
                            onValueChange = { laborPerHeadRate = it.filter { ch -> ch.isDigit() || ch == '.' }; validationError = null },
                            label = { Text(if (useEnglish) "Per-Head Daily Labor Rate (৳) *" else "মাথা পিছু লেবার কত টাকা (৳) *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    OutlinedTextField(
                        value = estimatedBudget,
                        onValueChange = { estimatedBudget = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text(if (useEnglish) "Estimated Total Budget (৳)" else "আনুমানিক মোট বাজেট (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Geofence Slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (useEnglish) "Site GPS Geofence Radius" else "সাইট GPS জিওফেন্স ব্যাসার্ধ",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${BanglaFormatter.toBanglaDigits(geofenceRadius.toInt(), useEnglishNums)} ${if (useEnglish) "m" else "মিটার"}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = geofenceRadius,
                            onValueChange = { geofenceRadius = it },
                            valueRange = 50f..500f,
                            steps = 8
                        )
                    }

                    OutlinedTextField(
                        value = projectNotes,
                        onValueChange = { projectNotes = it },
                        label = { Text(if (useEnglish) "Project Notes / Terms" else "প্রজেক্ট নোট / বিশেষ শর্তাবলি") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    validationError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (useEnglish) "Cancel" else "বাতিল")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val cleanAddr = siteAddress.trim()
                            val parsedPerHead = laborPerHeadRate.toDoubleOrNull() ?: 0.0
                            val parsedStages = laborSettlementStages.toIntOrNull() ?: 0
                            when {
                                cleanName.length < 2 -> validationError = if (useEnglish) "Enter a valid project name." else "প্রজেক্টের সঠিক নাম লিখুন।"
                                cleanAddr.length < 3 -> validationError = if (useEnglish) "Enter site address." else "সাইটের ঠিকানা লিখুন।"
                                (project.type == ProjectType.ROJ || laborBillingMode == LaborBillingMode.PER_HEAD) && parsedPerHead <= 0.0 ->
                                    validationError = if (useEnglish) "Enter per-head labor rate greater than 0." else "মাথা পিছু লেবার টাকার পরিমাণ দিন।"
                                laborBillingMode == LaborBillingMode.SETTLEMENT && parsedStages <= 0 ->
                                    validationError = if (useEnglish) "Enter settlement stages greater than 0." else "সেটেলমেন্ট ধাপ সংখ্যা দিন।"
                                else -> {
                                    val resolvedMode = if (project.type == ProjectType.ROJ) LaborBillingMode.NOT_APPLICABLE else laborBillingMode
                                    val updated = project.copy(
                                        name = cleanName,
                                        siteAddress = cleanAddr,
                                        buildingSpec = buildingSpec.trim(),
                                        expectedEndDate = expectedEndDate.trim(),
                                        geofenceRadiusMeters = geofenceRadius.toInt(),
                                        materialScope = materialScope,
                                        laborBillingMode = resolvedMode,
                                        laborPerHeadRate = if (project.type == ProjectType.ROJ || resolvedMode == LaborBillingMode.PER_HEAD) parsedPerHead else 0.0,
                                        laborSettlementStages = if (resolvedMode == LaborBillingMode.SETTLEMENT) parsedStages else 0,
                                        advancePaymentAmount = if (project.type == ProjectType.ROJ) 0.0 else (advanceAmount.toDoubleOrNull() ?: 0.0),
                                        estimatedBudget = estimatedBudget.toDoubleOrNull() ?: 0.0,
                                        projectNotes = projectNotes.trim()
                                    )
                                    onSave(updated)
                                }
                            }
                        },
                        modifier = Modifier.testTag("edit_project_save_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (useEnglish) "Save Changes" else "পরিবর্তন সংরক্ষণ")
                    }
                }
            }
        }
    }
}

/**
 * PRD CT-10: Direct Contractor Daily Attendance Entry dialog.
 * Allows contractor to mark daily attendance directly for a project (auto-approved),
 * immediately driving worker wages, FIFO payments, and per-head Client Bill calculation.
 */
@Composable
fun ContractorDailyAttendanceDialog(
    project: ProjectEntity,
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val activeWorkers = remember(uiState.workers) {
        uiState.workers.filter { it.isActive }
    }
    var entryDate by remember { mutableStateOf(BanglaFormatter.todayIsoDate()) }
    var note by remember { mutableStateOf("") }

    val statusMap = remember(activeWorkers) {
        mutableStateMapOf<String, AttendanceStatus>().apply {
            activeWorkers.forEach { put(it.id, AttendanceStatus.PRESENT) }
        }
    }
    val otMap = remember(activeWorkers) {
        mutableStateMapOf<String, String>().apply {
            activeWorkers.forEach { put(it.id, "0") }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.FactCheck, contentDescription = null, tint = StatusSuccess)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useEnglish) "Record Daily Attendance" else "দৈনিক হাজিরা এন্ট্রি (ঠিকাদার)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = project.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = entryDate,
                        onValueChange = { entryDate = it },
                        label = { Text(if (useEnglish) "Attendance Date (YYYY-MM-DD)" else "হাজিরার তারিখ (YYYY-MM-DD)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contractor_att_date_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (activeWorkers.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Rounded.GroupOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(40.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (useEnglish) "No active workers registered yet." else "এখনো কোনো সক্রিয় শ্রমিক যুক্ত করা হয়নি।",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (useEnglish) "Add workers from the Workers tab first to record daily attendance." else "হাজিরা যুক্ত করতে প্রথমে 'শ্রমিক' ট্যাব থেকে শ্রমিক নিবন্ধন করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val presentCount = statusMap.values.count { it == AttendanceStatus.PRESENT }
                        val halfCount = statusMap.values.count { it == AttendanceStatus.HALF_DAY }
                        Surface(
                            color = StatusSuccess.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (useEnglish) {
                                    "Summary: $presentCount Present • $halfCount Half-day (Auto-approved)"
                                } else {
                                    "সারসংক্ষেপ: ${BanglaFormatter.toBanglaDigits(presentCount, useEnglishNums)} উপস্থিত • ${BanglaFormatter.toBanglaDigits(halfCount, useEnglishNums)} অর্ধদিবস (স্বয়ংক্রিয় অনুমোদিত)"
                                },
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusSuccess
                            )
                        }

                        activeWorkers.forEach { worker ->
                            val desig = uiState.designations.find { it.id == worker.designationId }
                            val currentStatus = statusMap[worker.id] ?: AttendanceStatus.PRESENT
                            val otText = otMap[worker.id] ?: "0"

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = worker.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${desig?.nameBengali ?: "-"} • ${BanglaFormatter.formatTaka(worker.effectiveDailyWage(desig), useEnglishNums)}/দিন",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedTextField(
                                            value = otText,
                                            onValueChange = { otMap[worker.id] = it.filter { ch -> ch.isDigit() || ch == '.' }.take(4) },
                                            label = { Text(if (useEnglish) "OT hr" else "ওভারটাইম") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            enabled = currentStatus != AttendanceStatus.ABSENT,
                                            modifier = Modifier.width(92.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AttendanceStatus.entries.forEach { st ->
                                            val selected = currentStatus == st
                                            FilterChip(
                                                selected = selected,
                                                onClick = { statusMap[worker.id] = st },
                                                label = {
                                                    Text(
                                                        text = when (st) {
                                                            AttendanceStatus.PRESENT -> if (useEnglish) "Present" else "উপস্থিত"
                                                            AttendanceStatus.HALF_DAY -> if (useEnglish) "Half" else "অর্ধদিবস"
                                                            AttendanceStatus.ABSENT -> if (useEnglish) "Absent" else "অনুপস্থিত"
                                                        },
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text(if (useEnglish) "Work Note (Optional)" else "কাজের বিবরণ / নোট (ঐচ্ছিক)") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (useEnglish) "Cancel" else "বাতিল")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = activeWorkers.isNotEmpty() && entryDate.isNotBlank(),
                        onClick = {
                            val rows = activeWorkers.map { w ->
                                val st = statusMap[w.id] ?: AttendanceStatus.PRESENT
                                val ot = otMap[w.id]?.toDoubleOrNull() ?: 0.0
                                Triple(w, st, ot)
                            }
                            viewModel.submitContractorDailyAttendance(
                                project = project,
                                entryDate = entryDate.trim(),
                                attendanceRows = rows,
                                note = note,
                                onSuccess = onDismiss
                            )
                        },
                        modifier = Modifier.testTag("contractor_att_save_btn"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (useEnglish) "Save Attendance" else "হাজিরা সংরক্ষণ")
                    }
                }
            }
        }
    }
}

/**
 * PRD CT-C9: Live Bill Ledger (বিল খতিয়ান) snapshot & native A4 PDF export/share dialog.
 */
@Composable
fun BillLedgerSheetDialog(
    project: ProjectEntity,
    uiState: UiState,
    viewModel: ContractorViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    val client = uiState.clients.find { it.id == project.clientId }

    val billSummary = remember(
        project, uiState.attendances, uiState.materials, uiState.siteExpenses, uiState.clientPayments
    ) {
        ClientBillCalculator.calculateProjectClientBill(
            project = project,
            attendances = uiState.attendances,
            materials = uiState.materials,
            siteExpenses = uiState.siteExpenses,
            clientPayments = uiState.clientPayments
        )
    }
    val dailyLaborRows = remember(project, uiState.attendances) {
        ClientBillCalculator.calculateDailyClientLaborBills(project, uiState.attendances)
    }
    val projectMaterials = remember(project.id, uiState.materials) {
        uiState.materials.filter { it.projectId == project.id }
    }
    val savedLedgers = remember(project.id, uiState.billLedgers) {
        uiState.billLedgers.filter { it.projectId == project.id }
    }
    val totalReceived = billSummary.recordedClientPayments + project.advancePaymentAmount
    val netBalanceDue = (billSummary.totalClientBillable - totalReceived).coerceAtLeast(0.0)

    var periodTitle by remember {
        val todayStr = BanglaFormatter.formatBanglaDate(BanglaFormatter.todayIsoDate(), useEnglishNums)
        mutableStateOf(if (useEnglish) "Bill Statement ($todayStr)" else "বিল খতিয়ান ($todayStr)")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (useEnglish) "Bill Ledger & PDF Export" else "বিল খতিয়ান ও PDF এক্সপোর্ট",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${project.name} • ${client?.name ?: ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Live Financial Breakdown Card
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (useEnglish) "Live Client Bill Summary" else "সর্বশেষ ক্লায়েন্ট বিল হিসাব",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            val laborLabel = if (billSummary.isPerHeadBilling) {
                                val u = ClientBillCalculator.formatHeadUnits(billSummary.effectiveHeadUnits, useEnglishNums)
                                val r = BanglaFormatter.formatTaka(billSummary.perHeadRate, useEnglishNums)
                                if (useEnglish) "Labor ($u head-days × $r)" else "লেবার বিল ($u জন × $r)"
                            } else {
                                if (useEnglish) "Labor / Contract Scope" else "লেবার / চুক্তি বিল"
                            }

                            LedgerLineRow(laborLabel, BanglaFormatter.formatTaka(billSummary.clientLaborBill, useEnglishNums))
                            LedgerLineRow(
                                if (useEnglish) "Materials Delivered" else "মালামাল বাবদ ব্যয়",
                                BanglaFormatter.formatTaka(billSummary.materialsAmount, useEnglishNums)
                            )
                            LedgerLineRow(
                                if (useEnglish) "Approved Site Expenses" else "অনুমোদিত সাইট খরচ",
                                BanglaFormatter.formatTaka(billSummary.approvedSiteExpenses, useEnglishNums)
                            )
                            HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                            LedgerLineRow(
                                if (useEnglish) "Total Billable" else "মোট বিলযোগ্য",
                                BanglaFormatter.formatTaka(billSummary.totalClientBillable, useEnglishNums),
                                isBold = true
                            )
                            LedgerLineRow(
                                if (useEnglish) "Advance & Payments Received" else "অ্যাডভান্স ও জমাকৃত কিস্তি",
                                BanglaFormatter.formatTaka(totalReceived, useEnglishNums),
                                valueColor = StatusSuccess
                            )
                            LedgerLineRow(
                                if (useEnglish) "Net Balance Due" else "নিট বকেয়া / প্রাপ্য বিল",
                                BanglaFormatter.formatTaka(netBalanceDue, useEnglishNums),
                                isBold = true,
                                valueColor = if (netBalanceDue > 0.0) Color(0xFFDC2626) else StatusSuccess
                            )
                        }
                    }

                    // Daily Per-Head Labor Breakdown if applicable
                    if (dailyLaborRows.isNotEmpty()) {
                        Text(
                            text = if (useEnglish) "Date-wise Per-Head Labor Log" else "তারিখভিত্তিক মাথা পিছু লেবার বিল",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        dailyLaborRows.take(7).forEach { row ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${BanglaFormatter.formatBanglaDate(row.date, useEnglishNums)} • ${ClientBillCalculator.formatHeadUnits(row.effectiveHeadUnits, useEnglishNums)} ${if (useEnglish) "heads" else "জন"}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = BanglaFormatter.formatTaka(row.billAmount, useEnglishNums),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    // Snapshot title input + CT-C9 Save & Share actions
                    OutlinedTextField(
                        value = periodTitle,
                        onValueChange = { periodTitle = it },
                        label = { Text(if (useEnglish) "Ledger Title / Period" else "খতিয়ানের শিরোনাম / সময়কাল") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("bill_ledger_title_input"),
                        shape = RoundedCornerShape(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.saveBillLedgerSnapshot(
                                    project = project,
                                    summary = billSummary,
                                    periodTitle = periodTitle
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("save_bill_ledger_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (useEnglish) "Save & Send" else "খতিয়ান সংরক্ষণ",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    val pdfFile = PdfBillGenerator.generateProjectBillPdf(
                                        context = context,
                                        organization = uiState.organization,
                                        project = project,
                                        client = client,
                                        summary = billSummary,
                                        materials = projectMaterials,
                                        useEnglish = useEnglish,
                                        useEnglishNums = useEnglishNums
                                    )
                                    PdfBillGenerator.sharePdf(
                                        context = context,
                                        pdfFile = pdfFile,
                                        title = "${project.name} - $periodTitle"
                                    )
                                } catch (e: Exception) {
                                    viewModel.showSnackbar("PDF তৈরি ব্যর্থ: ${e.localizedMessage}")
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("export_pdf_bill_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (useEnglish) "Share PDF" else "PDF শেয়ার",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Saved Locked Bill Ledger History
                    if (savedLedgers.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = if (useEnglish) "Saved Bill Snapshots (${savedLedgers.size})" else "সংরক্ষিত বিল খতিয়ান (${BanglaFormatter.toBanglaDigits(savedLedgers.size, useEnglishNums)})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        savedLedgers.forEach { ledger ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = ledger.periodTitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = StatusSuccess.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (useEnglish) "Locked" else "সংরক্ষিত",
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusSuccess,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${BanglaFormatter.formatBanglaDate(ledger.startDate, useEnglishNums)} → ${BanglaFormatter.formatBanglaDate(ledger.endDate, useEnglishNums)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (useEnglish) {
                                            "Labor: ${BanglaFormatter.formatTaka(ledger.totalWages, useEnglishNums)} • Materials: ${BanglaFormatter.formatTaka(ledger.totalMaterials, useEnglishNums)} • Due: ${BanglaFormatter.formatTaka(ledger.balanceDue, useEnglishNums)}"
                                        } else {
                                            "লেবার: ${BanglaFormatter.formatTaka(ledger.totalWages, useEnglishNums)} • মালামাল: ${BanglaFormatter.formatTaka(ledger.totalMaterials, useEnglishNums)} • বকেয়া: ${BanglaFormatter.formatTaka(ledger.balanceDue, useEnglishNums)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium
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
private fun LedgerLineRow(
    label: String,
    value: String,
    isBold: Boolean = false,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (isBold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (isBold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
