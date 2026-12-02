package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ClientEntity
import com.example.data.model.ProjectType
import com.example.ui.theme.*
import com.example.util.BanglaFormatter
import com.example.util.PasswordHasher

/**
 * Form parsing and normalization helpers for the Create Project flow.
 * Supports both Bengali (০-৯) and English (0-9) numerals seamlessly.
 */
object ProjectFormInputParser {
    private val bnToEnDigits = mapOf(
        '০' to '0', '১' to '1', '২' to '2', '৩' to '3', '৪' to '4',
        '৫' to '5', '৬' to '6', '৭' to '7', '৮' to '8', '৯' to '9'
    )

    val projectCategories: List<Pair<String, String>> = listOf(
        "আবাসিক ভবন" to "Residential",
        "বাণিজ্যিক টাওয়ার" to "Commercial Tower",
        "রাস্তা ও সেতু" to "Road & Bridge",
        "সংস্কার / ইন্টেরিয়র" to "Renovation / Interior"
    )

    fun toAsciiDigits(raw: String): String =
        raw.map { bnToEnDigits[it] ?: it }.joinToString("")

    fun parseLocalizedDouble(raw: String): Double? {
        val cleaned = toAsciiDigits(raw)
            .replace(",", "")
            .replace("৳", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return cleaned.toDoubleOrNull()
    }

    fun parseLocalizedInt(raw: String): Int? {
        val parsed = parseLocalizedDouble(raw) ?: return null
        if (parsed < 0) return null
        return parsed.toInt()
    }

    /**
     * Normalizes client mobile numbers typed either as 11-digit (017XXXXXXXX),
     * 10-digit after +880 prefix pill (17XXXXXXXX), or +88017XXXXXXXX (Bengali or English digits).
     */
    fun normalizeClientPhoneInput(raw: String): String {
        val digitsOnly = toAsciiDigits(raw).filter { it.isDigit() }
        return when {
            digitsOnly.startsWith("880") && digitsOnly.length == 13 -> "0" + digitsOnly.substring(3)
            digitsOnly.length == 10 && digitsOnly.startsWith("1") -> "0$digitsOnly"
            else -> PasswordHasher.normalizeBangladeshiMobile(raw)
        }
    }

    /**
     * Validates that an optional ISO yyyy-MM-dd expected end date is not earlier than startDate.
     */
    fun isEndDateValid(startDate: String, expectedEndDate: String): Boolean {
        if (expectedEndDate.isBlank()) return true
        if (startDate.isBlank()) return true
        return expectedEndDate >= startDate
    }
}

@Composable
fun ProjectFormSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    requiredBadgeText: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (!requiredBadgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                    ) {
                        Text(
                            text = requiredBadgeText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProjectCategoryChipsRow(
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    useEnglish: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (useEnglish) "Project Category" else "প্রজেক্টের ধরণ বা ক্যাটাগরি",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ProjectFormInputParser.projectCategories.forEach { (bnLabel, enLabel) ->
                val isSelected = selectedCategory == bnLabel
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(bnLabel) },
                    label = {
                        Text(
                            text = if (useEnglish) enLabel else bnLabel,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("category_chip_$enLabel")
                )
            }
        }
    }
}

@Composable
fun ContractBasisSelector(
    selectedType: ProjectType,
    onSelectType: (ProjectType) -> Unit,
    useEnglish: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (useEnglish) "Contract Basis *" else "চুক্তির ধরণ বা কাজের ভিত্তি *",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (useEnglish) "Billing method" else "হিসাব ও বিলিং পদ্ধতি",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ContractBasisOptionCard(
                title = if (useEnglish) "Sq. Ft." else "স্কয়ার ফিট ভিত্তিক",
                subtitle = if (useEnglish) "Rate × SFT" else "দর × আয়তন",
                icon = Icons.Default.SquareFoot,
                selected = selectedType == ProjectType.SQFT,
                onClick = { onSelectType(ProjectType.SQFT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("contract_type_sqft")
            )
            ContractBasisOptionCard(
                title = if (useEnglish) "Contract" else "চুক্তি ভিত্তিক",
                subtitle = if (useEnglish) "Fixed Value" else "নির্ধারিত মূল্য",
                icon = Icons.Default.Description,
                selected = selectedType == ProjectType.CONTRACT,
                onClick = { onSelectType(ProjectType.CONTRACT) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("contract_type_contract")
            )
            ContractBasisOptionCard(
                title = if (useEnglish) "Daily Wage" else "রোজ ভিত্তিক",
                subtitle = if (useEnglish) "Daily Labor" else "দৈনিক হাজিরা",
                icon = Icons.Default.Groups,
                selected = selectedType == ProjectType.ROJ,
                onClick = { onSelectType(ProjectType.ROJ) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("contract_type_roj")
            )
        }
    }
}

@Composable
private fun ContractBasisOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) Icons.Default.Check else icon,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SqftBillingPanel(
    ratePerSqft: String,
    onRateChange: (String) -> Unit,
    totalAreaSqft: String,
    onAreaChange: (String) -> Unit,
    advancePayment: String,
    onAdvancePaymentChange: (String) -> Unit,
    rateError: String?,
    areaError: String?,
    useEnglish: Boolean,
    useEnglishNums: Boolean
) {
    val parsedRate = ProjectFormInputParser.parseLocalizedDouble(ratePerSqft) ?: 0.0
    val parsedArea = ProjectFormInputParser.parseLocalizedDouble(totalAreaSqft) ?: 0.0
    val parsedAdvance = ProjectFormInputParser.parseLocalizedDouble(advancePayment) ?: 0.0
    val computedTotal = parsedRate * parsedArea
    val remaining = (computedTotal - parsedAdvance).coerceAtLeast(0.0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (useEnglish) "Square-Foot Billing Setup" else "স্কয়ার ফিট হিসাব ও দর নির্ধারণ",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = totalAreaSqft,
                onValueChange = onAreaChange,
                label = { Text(if (useEnglish) "Total Area (Sq. Ft.) *" else "মোট স্কয়ার ফিটের পরিমাণ (SFT) *") },
                placeholder = { Text(if (useEnglish) "e.g. 4500" else "যেমন: ৪৫০০") },
                suffix = {
                    Text(
                        if (useEnglish) "SFT" else "স্কয়ার ফিট",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = areaError != null,
                supportingText = areaError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sqft_area_input")
            )

            OutlinedTextField(
                value = ratePerSqft,
                onValueChange = onRateChange,
                label = { Text(if (useEnglish) "Rate per Sq. Ft. (৳) *" else "প্রতি স্কয়ার ফিটের রেট (টাকা) *") },
                placeholder = { Text(if (useEnglish) "e.g. 450" else "যেমন: ৪৫০") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                suffix = { Text("/ SFT", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                isError = rateError != null,
                supportingText = rateError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sqft_rate_input")
            )

            OutlinedTextField(
                value = advancePayment,
                onValueChange = onAdvancePaymentChange,
                label = {
                    Text(
                        if (useEnglish) "Advance Payment Amount (Optional)"
                        else "অ্যাডভান্স টাকার পরিমাণ (ঐচ্ছিক)"
                    )
                },
                placeholder = { Text(if (useEnglish) "e.g. 300000" else "যেমন: ৩,০০,০০০") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sqft_advance_input")
            )

            LiveCalculationStrip(
                label = if (useEnglish) "Auto-Calculated Total Contract Value" else "স্বয়ংক্রিয় মোট চুক্তিমূল্য হিসাব",
                valueText = BanglaFormatter.formatTaka(computedTotal, useEnglishNums),
                isHighlighted = computedTotal > 0.0
            )

            if (computedTotal > 0.0 && parsedAdvance > 0.0) {
                LiveCalculationStrip(
                    label = if (useEnglish) "Remaining Balance After Advance" else "অ্যাডভান্স বাদে অবশিষ্ট প্রাপ্য",
                    valueText = BanglaFormatter.formatTaka(remaining, useEnglishNums),
                    isHighlighted = true
                )
            }
        }
    }
}

@Composable
fun ContractBillingPanel(
    contractValue: String,
    onContractValueChange: (String) -> Unit,
    advancePayment: String,
    onAdvancePaymentChange: (String) -> Unit,
    milestoneTerms: String,
    onMilestoneTermsChange: (String) -> Unit,
    contractValueError: String?,
    useEnglish: Boolean,
    useEnglishNums: Boolean
) {
    val totalVal = ProjectFormInputParser.parseLocalizedDouble(contractValue) ?: 0.0
    val advVal = ProjectFormInputParser.parseLocalizedDouble(advancePayment) ?: 0.0
    val remaining = (totalVal - advVal).coerceAtLeast(0.0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (useEnglish) "Fixed Contract Billing Setup" else "চুক্তি ভিত্তিক মূল্য ও অ্যাডভান্স বিবরণ",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = contractValue,
                onValueChange = onContractValueChange,
                label = { Text(if (useEnglish) "Total Contract Amount (৳) *" else "মোট চুক্তির পরিমাণ (টাকা) *") },
                placeholder = { Text(if (useEnglish) "e.g. 2500000" else "যেমন: ২৫,০০,০০০") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                isError = contractValueError != null,
                supportingText = contractValueError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contract_value_input")
            )

            OutlinedTextField(
                value = advancePayment,
                onValueChange = onAdvancePaymentChange,
                label = { Text(if (useEnglish) "Advance Payment Amount (Optional)" else "অ্যাডভান্স টাকার পরিমাণ (ঐচ্ছিক)") },
                placeholder = { Text(if (useEnglish) "e.g. 500000" else "যেমন: ৫,০০,০০০") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contract_advance_input")
            )

            OutlinedTextField(
                value = milestoneTerms,
                onValueChange = onMilestoneTermsChange,
                label = { Text(if (useEnglish) "Payment Milestones / Terms (Optional)" else "পেমেন্ট কিস্তি বা শর্তাবলী (ঐচ্ছিক)") },
                placeholder = {
                    Text(
                        if (useEnglish) "e.g. 30% on foundation, 40% on slab, 30% on handover"
                        else "যেমন: ফাউন্ডেশনে ৩০%, ছাদ ঢালাইয়ে ৪০%, হ্যান্ডওভারে ৩০%"
                    )
                },
                minLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contract_milestones_input")
            )

            if (totalVal > 0.0) {
                LiveCalculationStrip(
                    label = if (useEnglish) "Remaining Contract Balance" else "অবশিষ্ট প্রাপ্য চুক্তিমূল্য",
                    valueText = BanglaFormatter.formatTaka(remaining, useEnglishNums),
                    isHighlighted = true
                )
            }
        }
    }
}

@Composable
fun DailyWageBillingPanel(
    dailyWageRate: String,
    onDailyWageRateChange: (String) -> Unit,
    wageRateError: String?,
    useEnglish: Boolean
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (useEnglish) "Daily Wage — Per-Head Labor Bill" else "রোজ ভিত্তিক — মাথা পিছু লেবার বিল",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            OutlinedTextField(
                value = dailyWageRate,
                onValueChange = onDailyWageRateChange,
                label = {
                    Text(
                        if (useEnglish) "Per-Head Labor Amount (৳) *"
                        else "মাথা পিছু লেবার কত টাকা দিতে হবে (টাকা) *"
                    )
                },
                placeholder = { Text(if (useEnglish) "e.g. 850" else "যেমন: ৮৫০") },
                prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                suffix = {
                    Text(
                        if (useEnglish) "/ head" else "/ জন (দিন)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = wageRateError != null,
                supportingText = if (wageRateError != null) {
                    { Text(wageRateError) }
                } else {
                    {
                        Text(
                            if (useEnglish) "Amount charged per worker per day for this daily-wage project."
                            else "রোজ ভিত্তিক প্রজেক্টে প্রতি শ্রমিক (মাথা পিছু) দৈনিক এই পরিমাণ টাকা হিসাব হবে।"
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("roj_daily_rate_input")
            )
        }
    }
}

@Composable
private fun LiveCalculationStrip(
    label: String,
    valueText: String,
    isHighlighted: Boolean
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val successBg = if (isDark) Color(0xFF16A34A).copy(alpha = 0.18f) else StatusSuccess.copy(alpha = 0.12f)
    val successFg = if (isDark) Color(0xFF4ADE80) else StatusSuccess

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isHighlighted) successBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isHighlighted) successFg.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = null,
                    tint = if (isHighlighted) successFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isHighlighted) successFg else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (isHighlighted) successFg else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ClientIsolationShieldCard(useEnglish: Boolean) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = if (useEnglish) {
                    "This client will only have access to this specific project and cannot view any other projects in your organization."
                } else {
                    "এই ক্লায়েন্ট শুধুমাত্র এই নির্দিষ্ট প্রজেক্টের সাথে যুক্ত থাকবেন। প্রতিষ্ঠানের অন্যান্য প্রজেক্টে তার কোনো প্রবেশাধিকার থাকবে না।"
                },
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun ClientMobileStatusBanner(
    matchedClient: ClientEntity?,
    isValidMobile: Boolean,
    normalizedMobile: String,
    useEnglish: Boolean
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val successBg = if (isDark) Color(0xFF16A34A).copy(alpha = 0.18f) else StatusSuccess.copy(alpha = 0.12f)
    val successFg = if (isDark) Color(0xFF4ADE80) else StatusSuccess
    val warningBg = if (isDark) Color(0xFFD97706).copy(alpha = 0.18f) else StatusWarning.copy(alpha = 0.12f)
    val warningFg = if (isDark) Color(0xFFFBBF24) else StatusWarning

    when {
        matchedClient != null -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = successBg,
                border = BorderStroke(1.dp, successFg.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = successFg,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (useEnglish) {
                            "Existing client '${matchedClient.name}' detected — this project will be linked automatically to their account."
                        } else {
                            "বিদ্যমান ক্লায়েন্ট '${matchedClient.name}' শনাক্ত হয়েছে — এই প্রজেক্টটি স্বয়ংক্রিয়ভাবে তার অ্যাকাউন্টে যুক্ত হবে।"
                        },
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = successFg,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        isValidMobile -> {
            val lastSix = normalizedMobile.takeLast(6)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = warningBg,
                border = BorderStroke(1.dp, warningFg.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = null,
                        tint = warningFg,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (useEnglish) {
                            "A new client login account will be created automatically (initial password: last 6 digits $lastSix). Client mobile cannot be changed later."
                        } else {
                            "নতুন ক্লায়েন্ট অ্যাকাউন্ট স্বয়ংক্রিয়ভাবে তৈরি হবে (প্রাথমিক পাসওয়ার্ড: শেষ ৬ সংখ্যা ${BanglaFormatter.toBanglaDigits(lastSix, false)})। প্রজেক্ট তৈরির পর ক্লায়েন্টের মোবাইল পরিবর্তন করা যাবে না।"
                        },
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = warningFg
                    )
                }
            }
        }
    }
}

/**
 * Clean expandable accordion header to declutter secondary/optional inputs inside form sections.
 */
@Composable
fun OptionalFieldsAccordionToggle(
    title: String,
    subtitle: String? = null,
    badgeText: String? = null,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isExpanded) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(
            1.dp,
            if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.Tune else Icons.Default.AddCircleOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!badgeText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
