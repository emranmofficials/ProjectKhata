package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LaborBillingMode
import com.example.data.model.MaterialScope
import com.example.data.model.ProjectType
import com.example.ui.theme.*

/**
 * Shared business rules for contract material scope and client labor billing mode + details.
 */
object ProjectContractScopeRules {
    fun requiresLaborBillingMode(type: ProjectType): Boolean =
        type == ProjectType.SQFT || type == ProjectType.CONTRACT

    fun isLaborBillingSelectionValid(type: ProjectType, selectedMode: LaborBillingMode?): Boolean {
        if (!requiresLaborBillingMode(type)) return true
        return selectedMode == LaborBillingMode.PER_HEAD || selectedMode == LaborBillingMode.SETTLEMENT
    }

    /**
     * Validates both mode selection and the mode-specific required amount:
     * - PER_HEAD requires perHeadRate > 0
     * - SETTLEMENT requires settlementStages >= 1
     * - ROJ does not require either
     */
    fun isLaborBillingDetailValid(
        type: ProjectType,
        selectedMode: LaborBillingMode?,
        perHeadRate: Double?,
        settlementStages: Int?
    ): Boolean {
        if (!requiresLaborBillingMode(type)) return true
        return when (selectedMode) {
            LaborBillingMode.PER_HEAD -> (perHeadRate ?: 0.0) > 0.0
            LaborBillingMode.SETTLEMENT -> (settlementStages ?: 0) >= 1
            else -> false
        }
    }

    fun resolveLaborBillingMode(type: ProjectType, selectedMode: LaborBillingMode?): LaborBillingMode {
        return if (requiresLaborBillingMode(type)) {
            selectedMode ?: LaborBillingMode.SETTLEMENT
        } else {
            LaborBillingMode.NOT_APPLICABLE
        }
    }
}

/**
 * Explicit confirmation selector for whether the contractor took the project
 * with materials (মালামাল সহ) or without materials (মালামাল ছাড়া).
 */
@Composable
fun MaterialScopeSelector(
    selectedScope: MaterialScope?,
    onSelectScope: (MaterialScope) -> Unit,
    showError: Boolean,
    useEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (useEnglish) "Material Supply Scope *" else "মালামাল সরবরাহের ধরন *",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            ConfirmationStatusPill(
                isConfirmed = selectedScope != null,
                isError = showError && selectedScope == null,
                useEnglish = useEnglish
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ScopeChoiceCard(
                title = if (useEnglish) "With Materials" else "মালামাল সহ",
                description = if (useEnglish) "Contractor supplies materials" else "ঠিকাদার মালামাল সরবরাহ করবেন",
                icon = Icons.Default.Inventory2,
                selected = selectedScope == MaterialScope.WITH_MATERIALS,
                isError = showError && selectedScope == null,
                onClick = { onSelectScope(MaterialScope.WITH_MATERIALS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("material_scope_with")
            )
            ScopeChoiceCard(
                title = if (useEnglish) "Without Materials" else "মালামাল ছাড়া",
                description = if (useEnglish) "Labor/work only, client buys materials" else "শুধু কাজ/লেবার, মালামাল ক্লায়েন্টের",
                icon = Icons.Default.Handyman,
                selected = selectedScope == MaterialScope.WITHOUT_MATERIALS,
                isError = showError && selectedScope == null,
                onClick = { onSelectScope(MaterialScope.WITHOUT_MATERIALS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("material_scope_without")
            )
        }

        if (showError && selectedScope == null) {
            Text(
                text = if (useEnglish) {
                    "Please confirm whether the project is with materials or without materials."
                } else {
                    "প্রজেক্টটি মালামাল সহ নাকি মালামাল ছাড়া নেওয়া হয়েছে তা নিশ্চিত করুন।"
                },
                fontSize = 12.sp,
                color = StatusUrgent,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Explicit confirmation selector exclusively for SQFT and CONTRACT projects:
 * - PER_HEAD (মাথা পিছু) -> reveals required "মাথা পিছু কত টাকা" input
 * - SETTLEMENT (সেটেলমেন্ট) -> reveals required "কয় ধাপে লেবার বিল নিবেন" input
 */
@Composable
fun LaborBillingModeSelector(
    projectType: ProjectType,
    selectedMode: LaborBillingMode?,
    onSelectMode: (LaborBillingMode) -> Unit,
    perHeadRateInput: String,
    onPerHeadRateChange: (String) -> Unit,
    settlementStagesInput: String,
    onSettlementStagesChange: (String) -> Unit,
    showError: Boolean,
    useEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    val parsedPerHead = ProjectFormInputParser.parseLocalizedDouble(perHeadRateInput)
    val parsedStages = ProjectFormInputParser.parseLocalizedInt(settlementStagesInput)
    val isFullyConfirmed = ProjectContractScopeRules.isLaborBillingDetailValid(
        type = projectType,
        selectedMode = selectedMode,
        perHeadRate = parsedPerHead,
        settlementStages = parsedStages
    )

    val perHeadError = showError && selectedMode == LaborBillingMode.PER_HEAD && (parsedPerHead ?: 0.0) <= 0.0
    val stagesError = showError && selectedMode == LaborBillingMode.SETTLEMENT && (parsedStages ?: 0) < 1
    val modeNotPickedError = showError && selectedMode == null

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (modeNotPickedError || perHeadError || stagesError) StatusUrgent
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useEnglish) {
                            "Client Labor Bill Collection *"
                        } else {
                            "ক্লায়েন্ট থেকে লেবার বিল আদায়ের ধরন *"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (useEnglish) {
                            "Required for ${projectType.englishLabel} projects"
                        } else {
                            "${projectType.banglaLabel} প্রজেক্টের জন্য নিশ্চিত করা আবশ্যক"
                        },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                ConfirmationStatusPill(
                    isConfirmed = isFullyConfirmed,
                    isError = modeNotPickedError || perHeadError || stagesError,
                    useEnglish = useEnglish
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ScopeChoiceCard(
                    title = if (useEnglish) "Per Head" else "মাথা পিছু",
                    description = if (useEnglish) "Fixed amount per worker from client" else "প্রতি শ্রমিক হিসেবে নির্দিষ্ট লেবার বিল",
                    icon = Icons.Default.PeopleAlt,
                    selected = selectedMode == LaborBillingMode.PER_HEAD,
                    isError = modeNotPickedError,
                    onClick = { onSelectMode(LaborBillingMode.PER_HEAD) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("labor_billing_per_head")
                )
                ScopeChoiceCard(
                    title = if (useEnglish) "Settlement" else "সেটেলমেন্ট",
                    description = if (useEnglish) "Stage-wise labor bill settlement" else "নির্দিষ্ট কয়েকটি ধাপে লেবার বিল সেটেলমেন্ট",
                    icon = Icons.Default.Handshake,
                    selected = selectedMode == LaborBillingMode.SETTLEMENT,
                    isError = modeNotPickedError,
                    onClick = { onSelectMode(LaborBillingMode.SETTLEMENT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("labor_billing_settlement")
                )
            }

            // Detail Input 1: Per Head Rate (৳ / জন)
            AnimatedVisibility(visible = selectedMode == LaborBillingMode.PER_HEAD) {
                OutlinedTextField(
                    value = perHeadRateInput,
                    onValueChange = onPerHeadRateChange,
                    label = {
                        Text(
                            if (useEnglish) "Per-Head Labor Bill Amount (৳) *"
                            else "মাথা পিছু কত টাকা দিতে হবে (টাকা) *"
                        )
                    },
                    placeholder = { Text(if (useEnglish) "e.g. 850" else "যেমন: ৮৫০") },
                    prefix = {
                        Text("৳ ", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    },
                    suffix = {
                        Text(
                            if (useEnglish) "/ head" else "/ জন",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    isError = perHeadError,
                    supportingText = if (perHeadError) {
                        {
                            Text(
                                if (useEnglish) "Enter a valid per-head labor amount."
                                else "মাথা পিছু লেবার বিলের সঠিক পরিমাণ (টাকা) লিখুন।"
                            )
                        }
                    } else {
                        {
                            Text(
                                if (useEnglish) "Client will pay this amount per worker headcount."
                                else "ক্লায়েন্ট প্রতি শ্রমিকের জন্য এই পরিমাণ লেবার বিল দেবেন।"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("labor_per_head_rate_input")
                )
            }

            // Detail Input 2: Settlement Stages Count (কয় ধাপে)
            AnimatedVisibility(visible = selectedMode == LaborBillingMode.SETTLEMENT) {
                OutlinedTextField(
                    value = settlementStagesInput,
                    onValueChange = onSettlementStagesChange,
                    label = {
                        Text(
                            if (useEnglish) "Number of Settlement Stages *"
                            else "কয় ধাপে লেবার বিল নিবেন (ধাপ সংখ্যা) *"
                        )
                    },
                    placeholder = { Text(if (useEnglish) "e.g. 4" else "যেমন: ৪") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    suffix = {
                        Text(
                            if (useEnglish) "stages" else "ধাপ",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    isError = stagesError,
                    supportingText = if (stagesError) {
                        {
                            Text(
                                if (useEnglish) "Enter at least 1 settlement stage."
                                else "কমপক্ষে ১টি ধাপ সংখ্যা লিখুন (যেমন: ৩ বা ৫)।"
                            )
                        }
                    } else {
                        {
                            Text(
                                if (useEnglish) "Total stages in which labor bills will be settled."
                                else "মোট কতটি ধাপে বা কিস্তিতে লেবার বিল সেটেলমেন্ট করা হবে।"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("labor_settlement_stages_input")
                )
            }

            if (modeNotPickedError) {
                Text(
                    text = if (useEnglish) {
                        "Please select either Per Head or Settlement for client labor billing."
                    } else {
                        "ক্লায়েন্ট থেকে লেবার বিল মাথা পিছু নাকি সেটেলমেন্ট হবে তা নিশ্চিত করুন।"
                    },
                    fontSize = 12.sp,
                    color = StatusUrgent,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun ConfirmationStatusPill(
    isConfirmed: Boolean,
    isError: Boolean,
    useEnglish: Boolean
) {
    val bgColor = when {
        isConfirmed -> StatusSuccess.copy(alpha = 0.14f)
        isError -> MaterialTheme.colorScheme.errorContainer
        else -> StatusWarning.copy(alpha = 0.14f)
    }
    val fgColor = when {
        isConfirmed -> StatusSuccess
        isError -> MaterialTheme.colorScheme.onErrorContainer
        else -> StatusWarning
    }
    val text = when {
        isConfirmed -> if (useEnglish) "Confirmed" else "নিশ্চিত"
        else -> if (useEnglish) "Confirm" else "নিশ্চিত করুন"
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isConfirmed) Icons.Default.CheckCircle else Icons.Default.PriorityHigh,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}

@Composable
private fun ScopeChoiceCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = when {
        selected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        isError -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 92.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Icon(
                    imageVector = if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                    contentDescription = title,
                    tint = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
            }

            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
