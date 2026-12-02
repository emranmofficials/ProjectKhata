package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProjectStatus
import com.example.data.model.WorkerEntity
import com.example.ui.components.GeofenceLocationPicker
import com.example.ui.theme.*
import com.example.util.BanglaFormatter
import java.util.Locale

/**
 * Architectural Navy hero header with live completion progress bar
 * and 3 live section readiness pills.
 */
@Composable
fun CreateProjectHeroProgressHeader(
    organizationName: String,
    completedCount: Int,
    totalRequiredCount: Int,
    isSection1Ready: Boolean,
    isSection2Ready: Boolean,
    isSection3Ready: Boolean,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    onStepClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val targetProgress = if (totalRequiredCount > 0) {
        (completedCount.toFloat() / totalRequiredCount.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        label = "form_completion_progress"
    )
    val percent = (animatedProgress * 100).toInt()

    Surface(
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF1E3A8A), Color(0xFF1E40AF), Color(0xFF0F2557))
                    )
                )
                .padding(16.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 28.dp.toPx()
                for (x in 0..(size.width / step).toInt()) {
                    drawLine(
                        Color.White.copy(alpha = 0.05f),
                        Offset(x * step, 0f),
                        Offset(x * step, size.height),
                        1f
                    )
                }
                for (y in 0..(size.height / step).toInt()) {
                    drawLine(
                        Color.White.copy(alpha = 0.05f),
                        Offset(0f, y * step),
                        Offset(size.width, y * step),
                        1f
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = organizationName.ifBlank {
                                if (useEnglish) "Contractor Workspace" else "ঠিকাদার প্রজেক্ট খাতা"
                            },
                            color = Color(0xFFBFDBFE),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (useEnglish) "New Construction Site Setup" else "নতুন নির্মাণ প্রজেক্ট প্রোফাইল",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (completedCount == totalRequiredCount) Color(0xFF16A34A)
                        else Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${BanglaFormatter.toBanglaDigits(percent, useEnglishNums)}%",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (useEnglish) "Required fields completed" else "আবশ্যক তথ্য সম্পন্ন হয়েছে",
                            color = Color(0xFFDBEAFE),
                            fontSize = 11.sp
                        )
                        Text(
                            text = "${BanglaFormatter.toBanglaDigits(completedCount, useEnglishNums)} / ${BanglaFormatter.toBanglaDigits(totalRequiredCount, useEnglishNums)}",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = if (completedCount == totalRequiredCount) Color(0xFF4ADE80) else Color(0xFF93C5FD),
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HeroStepChip(
                        label = if (useEnglish) "1. Site" else "১. সাইট",
                        done = isSection1Ready,
                        onClick = { onStepClick(1) },
                        modifier = Modifier.weight(1f)
                    )
                    HeroStepChip(
                        label = if (useEnglish) "2. Contract" else "২. চুক্তি ও বিল",
                        done = isSection2Ready,
                        onClick = { onStepClick(2) },
                        modifier = Modifier.weight(1f)
                    )
                    HeroStepChip(
                        label = if (useEnglish) "3. Client" else "৩. ক্লায়েন্ট",
                        done = isSection3Ready,
                        onClick = { onStepClick(3) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStepChip(
    label: String,
    done: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (done) Color(0xFF16A34A).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f),
        border = BorderStroke(
            1.dp,
            if (done) Color(0xFF86EFAC).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.18f)
        ),
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) Color(0xFF86EFAC) else Color(0xFFBFDBFE),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Zero-truncation tappable date card that fixes tap-to-edit on both Start and End dates.
 */
@Composable
fun ProjectDateSelectorCard(
    label: String,
    formattedDate: String,
    placeholder: String,
    icon: ImageVector,
    isRequired: Boolean,
    isError: Boolean = false,
    onClick: () -> Unit,
    onClear: (() -> Unit)? = null,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val hasValue = formattedDate.isNotBlank()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isError) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            when {
                isError -> MaterialTheme.colorScheme.error
                hasValue && isRequired -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .heightIn(min = 66.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTagName)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (hasValue) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (hasValue) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 11.sp,
                    color = if (isError) StatusUrgent else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (hasValue) formattedDate else placeholder,
                    fontSize = 13.sp,
                    fontWeight = if (hasValue) FontWeight.Bold else FontWeight.Normal,
                    color = if (hasValue) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (hasValue && onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "তারিখ মুছুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.EditCalendar,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Initial Project Status selector: Active (চলমান) vs Planning (পরিকল্পনা).
 */
@Composable
fun ProjectStatusSelectorRow(
    selectedStatus: ProjectStatus,
    onSelectStatus: (ProjectStatus) -> Unit,
    useEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (useEnglish) "Initial Project Status" else "প্রজেক্টের বর্তমান অবস্থা",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(
                Triple(
                    ProjectStatus.ACTIVE,
                    if (useEnglish) "Active Site" else "চলমান সাইট",
                    Icons.Default.PlayCircle
                ),
                Triple(
                    ProjectStatus.PLANNING,
                    if (useEnglish) "Planning Stage" else "পরিকল্পনাধীন",
                    Icons.Default.PendingActions
                )
            ).forEach { (status, label, icon) ->
                val isSelected = selectedStatus == status
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        if (isSelected) 1.5.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectStatus(status) }
                        .testTag("project_status_${status.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

/**
 * Multi-select Supervisor assignment directly during project creation.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupervisorAssignmentSection(
    supervisors: List<WorkerEntity>,
    selectedSupervisorIds: Set<String>,
    onToggleSupervisor: (String) -> Unit,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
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
                text = if (useEnglish) "Assign Site Supervisor (Optional)" else "সাইট সুপারভাইজার নিয়োগ (ঐচ্ছিক)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (selectedSupervisorIds.isNotEmpty()) {
                Text(
                    text = "${BanglaFormatter.toBanglaDigits(selectedSupervisorIds.size, useEnglishNums)} ${if (useEnglish) "selected" else "জন নির্বাচিত"}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = StatusSuccess
                )
            }
        }

        if (supervisors.isEmpty()) {
            Text(
                text = if (useEnglish) {
                    "No active supervisors yet. You can add and assign them later from the Workers tab."
                } else {
                    "এখনো কোনো সক্রিয় সুপারভাইজার নেই। পরে শ্রমিক ট্যাব থেকে যুক্ত ও নিয়োগ করতে পারবেন।"
                },
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                supervisors.forEach { sup ->
                    val isSelected = sup.id in selectedSupervisorIds
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleSupervisor(sup.id) },
                        label = {
                            Text(
                                text = sup.name,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = sup.name.trim().take(1),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("assign_supervisor_${sup.id}")
                    )
                }
            }
        }
    }
}

/**
 * Sticky bottom bar with live contract recap, validation warning, and primary/cancel actions.
 */
@Composable
fun CreateProjectBottomActionBar(
    recapSummary: String,
    validationErrorBanner: String?,
    isSubmitting: Boolean,
    onCancel: () -> Unit,
    onSubmit: () -> Unit,
    useEnglish: Boolean
) {
    Surface(
        tonalElevation = 6.dp,
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (!validationErrorBanner.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = validationErrorBanner,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (recapSummary.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.FactCheck,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = recapSummary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("cancel_project_button")
                ) {
                    Text(
                        text = if (useEnglish) "Cancel" else "বাতিল",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_project_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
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
 * Unified Site GPS & Geofence Panel fixing touch targets (>=48dp) and preventing horizontal crowding.
 */
@Composable
fun SiteLocationGeofencePanel(
    latitude: Double,
    longitude: Double,
    geofenceRadius: Int,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    onLocationChanged: (Double, Double) -> Unit,
    onRadiusChanged: (Int) -> Unit,
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (useEnglish) "GPS & Attendance Geofence" else "GPS ও হাজিরা জিও-ফেন্স",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${String.format(Locale.US, "%.4f", latitude)}, ${String.format(Locale.US, "%.4f", longitude)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleExpanded)
                        .testTag("location_picker_placeholder")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Radar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (useEnglish) {
                                "${geofenceRadius}m"
                            } else {
                                "${BanglaFormatter.toBanglaDigits(geofenceRadius, useEnglishNums)} মি"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            FilledTonalButton(
                onClick = onToggleExpanded,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("toggle_location_picker_button")
            ) {
                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.AddLocationAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isExpanded) {
                        if (useEnglish) "Hide Map & Geofence Controls" else "ম্যাপ ও জিও-ফেন্স বন্ধ করুন"
                    } else {
                        if (useEnglish) "Adjust Site Location & Geofence Radius" else "ম্যাপ থেকে লোকেশন ও জিও-ফেন্স সেট করুন"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                GeofenceLocationPicker(
                    latitude = latitude,
                    longitude = longitude,
                    radiusMeters = geofenceRadius,
                    onLocationChanged = onLocationChanged,
                    onRadiusChanged = onRadiusChanged,
                    useEnglish = useEnglish
                )
            }
        }
    }
}
