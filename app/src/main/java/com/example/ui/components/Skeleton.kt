package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BorderLight

/**
 * Reusable Modifier extension for adding an animated shimmer effect
 * to any Composable container or placeholder shape.
 *
 * Automatically adapts to Light and Dark mode with calibrated low-friction gradient colors.
 */
fun Modifier.shimmerEffect(
    shape: Shape = RoundedCornerShape(8.dp),
    customColors: List<Color>? = null,
    durationMillis: Int = 1100
): Modifier = composed {
    var size by remember { mutableStateOf(IntSize.Zero) }
    val isDark = isSystemInDarkTheme()

    val colors = customColors ?: if (isDark) {
        listOf(
            Color(0xFF1E293B),
            Color(0xFF334155),
            Color(0xFF1E293B)
        )
    } else {
        listOf(
            Color(0xFFE2E8F0),
            Color(0xFFF8FAFC),
            Color(0xFFE2E8F0)
        )
    }

    val transition = rememberInfiniteTransition(label = "shimmer_transition")
    val translateAnim by transition.animateFloat(
        initialValue = -2 * (if (size.width > 0) size.width.toFloat() else 600f),
        targetValue = 2 * (if (size.width > 0) size.width.toFloat() else 600f),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translation"
    )

    this
        .onGloballyPositioned { size = it.size }
        .clip(shape)
        .background(
            brush = Brush.linearGradient(
                colors = colors,
                start = Offset(translateAnim, 0f),
                end = Offset(translateAnim + (if (size.width > 0) size.width.toFloat() else 600f), if (size.height > 0) size.height.toFloat() else 200f)
            )
        )
}

/**
 * Low-level reusable Skeleton Box placeholder
 */
@Composable
fun SkeletonBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    customColors: List<Color>? = null
) {
    Box(
        modifier = modifier
            .shimmerEffect(shape = shape, customColors = customColors)
            .testTag("skeleton_box")
    )
}

/**
 * Low-level reusable Skeleton Text Line placeholder
 */
@Composable
fun SkeletonLine(
    modifier: Modifier = Modifier,
    widthFraction: Float = 1f,
    height: Dp = 14.dp,
    shape: Shape = RoundedCornerShape(6.dp)
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .shimmerEffect(shape = shape)
            .testTag("skeleton_line")
    )
}

/**
 * Low-level reusable Skeleton Circle placeholder (e.g. for avatars or icon badges)
 */
@Composable
fun SkeletonCircle(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .shimmerEffect(shape = CircleShape)
            .testTag("skeleton_circle")
    )
}

/**
 * Reusable Project Card Skeleton:
 * Accurately replicates the layout silhouette of a project card in ProjectsScreen or HomeScreen
 * while project data is being fetched from Room database.
 */
@Composable
fun ProjectCardSkeleton(
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(BorderLight)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_project_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header: Title + Status Chip Placeholder
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(20.dp),
                    shape = RoundedCornerShape(6.dp)
                )
                SkeletonBox(
                    modifier = Modifier
                        .width(72.dp)
                        .height(24.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Subtitle: Type & Geofence pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .width(110.dp)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp)
                )
                SkeletonBox(
                    modifier = Modifier
                        .width(90.dp)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp)
                )
            }

            // Client & Start Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp)
                )
                SkeletonBox(
                    modifier = Modifier
                        .width(80.dp)
                        .height(14.dp),
                    shape = RoundedCornerShape(4.dp)
                )
            }

            // Supervisor Tag placeholder
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(12.dp),
                shape = RoundedCornerShape(4.dp)
            )
        }
    }
}

/**
 * Reusable Worker Card Skeleton:
 * Replicates the avatar, name, designation, and wage rate layout of workers/supervisors.
 */
@Composable
fun WorkerCardSkeleton(
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(BorderLight)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_worker_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar circle shimmer
            SkeletonCircle(size = 46.dp)

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Name & Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SkeletonBox(
                        modifier = Modifier
                            .fillMaxWidth(0.5f)
                            .height(16.dp),
                        shape = RoundedCornerShape(4.dp)
                    )
                    SkeletonBox(
                        modifier = Modifier
                            .width(55.dp)
                            .height(20.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                }

                // Designation & wage rate
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .height(13.dp),
                    shape = RoundedCornerShape(4.dp)
                )

                // Phone number
                SkeletonBox(
                    modifier = Modifier
                        .fillMaxWidth(0.4f)
                        .height(11.dp),
                    shape = RoundedCornerShape(4.dp)
                )
            }
        }
    }
}

/**
 * Reusable Daily Entry / Attendance Entry Skeleton:
 * Replicates daily logs, supervisor reviews, and site expense entries.
 */
@Composable
fun DailyEntrySkeleton(
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(BorderLight)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_daily_entry_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Row: Date & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .width(140.dp)
                        .height(18.dp),
                    shape = RoundedCornerShape(6.dp)
                )
                SkeletonBox(
                    modifier = Modifier
                        .width(85.dp)
                        .height(22.dp),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Middle Stats: Worker Count & Expense Summary
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(8.dp)
                )
                SkeletonBox(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                    shape = RoundedCornerShape(8.dp)
                )
            }

            // Bottom description line
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(12.dp),
                shape = RoundedCornerShape(4.dp)
            )
        }
    }
}

/**
 * Reusable Dashboard Metrics Skeleton:
 * Replicates the top summary card on HomeScreen / AccountsScreen.
 */
@Composable
fun DashboardMetricsSkeleton(
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(BorderLight)
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("skeleton_dashboard_metrics")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SkeletonBox(
                modifier = Modifier
                    .width(160.dp)
                    .height(16.dp),
                shape = RoundedCornerShape(4.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBox(modifier = Modifier.width(90.dp).height(12.dp))
                    SkeletonBox(modifier = Modifier.width(130.dp).height(24.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SkeletonBox(modifier = Modifier.width(90.dp).height(12.dp))
                    SkeletonBox(modifier = Modifier.width(130.dp).height(24.dp))
                }
            }
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
            )
            SkeletonBox(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(14.dp)
            )
        }
    }
}

/**
 * Reusable Skeleton List Container:
 * Repeatedly renders [count] skeleton items in a spaced column with consistent padding.
 */
@Composable
fun SkeletonList(
    count: Int = 3,
    modifier: Modifier = Modifier,
    spacing: Dp = 12.dp,
    itemContent: @Composable (index: Int) -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        repeat(count) { index ->
            itemContent(index)
        }
    }
}
