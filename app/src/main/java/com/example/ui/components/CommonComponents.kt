package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.util.BanglaFormatter

/**
 * Common Polished Status Chip with smooth color transition and subtle border tint (PRD 7.4)
 */
@Composable
fun StatusChip(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    val animatedBgColor by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "chip_bg_color"
    )
    val animatedTextColor by animateColorAsState(
        targetValue = textColor,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "chip_text_color"
    )

    Surface(
        color = animatedBgColor,
        shape = RoundedCornerShape(12.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(animatedTextColor.copy(alpha = 0.25f))
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            color = animatedTextColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Enhanced Navy Gradient Summary Card with animated sheen and architectural accents
 */
@Composable
fun NavyGradientCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("navy_gradient_card"),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF1E3A8A), // Deep Navy
                            Color(0xFF1E40AF), // Royal Navy Accent
                            Color(0xFF0F172A)  // Slate Navy Dark
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(1000f, 800f)
                    )
                )
                .padding(20.dp)
        ) {
            // Subtle architectural grid background
            Canvas(modifier = Modifier.matchParentSize()) {
                val step = 40.dp.toPx()
                for (x in 0..(size.width / step).toInt()) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.035f),
                        start = Offset(x * step, 0f),
                        end = Offset(x * step, size.height),
                        strokeWidth = 1f
                    )
                }
                for (y in 0..(size.height / step).toInt()) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.035f),
                        start = Offset(0f, y * step),
                        end = Offset(size.width, y * step),
                        strokeWidth = 1f
                    )
                }
            }

            Column(content = content)
        }
    }
}

/**
 * Animated Interactive Elevation Card:
 * Smoothly interpolates elevation, scale, and border color on press/click
 * to deliver a responsive, tactile Material 3 premium feel.
 */
@Composable
fun AnimatedElevatedCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(18.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    pressedElevation: androidx.compose.ui.unit.Dp = 8.dp,
    defaultElevation: androidx.compose.ui.unit.Dp = 2.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // Smooth elevation transition
    val elevation by animateDpAsState(
        targetValue = if (isPressed) pressedElevation else defaultElevation,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "card_elevation"
    )

    // Subtle tactile scale animation
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1.0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "card_scale"
    )

    // Theme-aware border transition
    val primaryColor = MaterialTheme.colorScheme.primary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val borderColor by animateColorAsState(
        targetValue = if (isPressed) primaryColor.copy(alpha = 0.45f) else outlineColor,
        animationSpec = tween(durationMillis = 200),
        label = "card_border_color"
    )

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(borderColor)
        ),
        modifier = modifier
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
    ) {
        Column(content = content)
    }
}

/**
 * Interactive Geofence Map Location Picker (PRD CT-P2, CT-05)
 * Allows dragging the pin, tapping anywhere on the site terrain,
 * and visualizing the 100m-200m circular geofence boundary with animated pulse.
 */
@Composable
fun GeofenceLocationPicker(
    latitude: Double,
    longitude: Double,
    radiusMeters: Int,
    onLocationChanged: (Double, Double) -> Unit,
    onRadiusChanged: (Int) -> Unit,
    useEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    var pinOffsetRatio by remember { mutableStateOf(Offset(0.5f, 0.5f)) }

    // Pulse animation for the geofence perimeter
    val infiniteTransition = rememberInfiniteTransition(label = "geofence_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outline)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "মানচিত্র",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = if (useEnglish) "Site Location & Geofence" else "সাইট লোকেশন ও জিও-ফেন্স সীমা",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(8.dp),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    )
                ) {
                    Text(
                        text = "${BanglaFormatter.toBanglaDigits(radiusMeters, useEnglish)} ${if (useEnglish) "m" else "মিটার"}",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Map Simulation Canvas with responsive BoxWithConstraints pin positioning
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val rx = (offset.x / size.width).coerceIn(0.1f, 0.9f)
                            val ry = (offset.y / size.height).coerceIn(0.1f, 0.9f)
                            pinOffsetRatio = Offset(rx, ry)
                            val newLat = 23.8103 + (ry - 0.5) * 0.04
                            val newLon = 90.4125 + (rx - 0.5) * 0.04
                            onLocationChanged(newLat, newLon)
                        }
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val curX = (pinOffsetRatio.x * size.width + dragAmount.x).coerceIn(
                                size.width * 0.1f,
                                size.width * 0.9f
                            )
                            val curY = (pinOffsetRatio.y * size.height + dragAmount.y).coerceIn(
                                size.height * 0.1f,
                                size.height * 0.9f
                            )
                            val rx = curX / size.width
                            val ry = curY / size.height
                            pinOffsetRatio = Offset(rx, ry)
                            val newLat = 23.8103 + (ry - 0.5) * 0.04
                            val newLon = 90.4125 + (rx - 0.5) * 0.04
                            onLocationChanged(newLat, newLon)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Street grid lines
                    for (i in 1..4) {
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(0f, h * (i / 5f)),
                            end = Offset(w, h * (i / 5f)),
                            strokeWidth = 3.dp.toPx()
                        )
                        drawLine(
                            color = Color(0xFFCBD5E1),
                            start = Offset(w * (i / 5f), 0f),
                            end = Offset(w * (i / 5f), h),
                            strokeWidth = 3.dp.toPx()
                        )
                    }

                    val centerX = pinOffsetRatio.x * w
                    val centerY = pinOffsetRatio.y * h

                    // Geofence radius with live subtle pulse
                    val radiusPx = (radiusMeters / 2.5f).dp.toPx() * pulseScale

                    // Translucent circular coverage
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x402563EB),
                                Color(0x152563EB)
                            ),
                            center = Offset(centerX, centerY),
                            radius = radiusPx
                        ),
                        radius = radiusPx,
                        center = Offset(centerX, centerY)
                    )

                    // Dashed perimeter circle
                    drawCircle(
                        color = Color(0xFF2563EB),
                        radius = radiusPx,
                        center = Offset(centerX, centerY),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        )
                    )
                }

                // Center Pin Icon accurately anchored to container maxWidth/maxHeight
                val pinSize = 34.dp
                val pinX = (maxWidth * pinOffsetRatio.x - pinSize / 2).coerceIn(0.dp, (maxWidth - pinSize).coerceAtLeast(0.dp))
                val pinY = (maxHeight * pinOffsetRatio.y - pinSize).coerceIn(0.dp, (maxHeight - pinSize).coerceAtLeast(0.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = pinX, y = pinY)
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = "পিন",
                        tint = Color(0xFFDC2626),
                        modifier = Modifier.size(pinSize)
                    )
                }

                // Interactive Guidance Pill
                Surface(
                    color = Color(0xCC0F172A),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = Color(0xFF93A8F4),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (useEnglish) "Drag pin or tap map to set coordinates" else "পিন টেনে বা স্পর্শ করে সাইট নির্ধারণ করুন",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Coordinates details bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(10.dp),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.outlineVariant)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${if (useEnglish) "Lat" else "অক্ষাংশ"}: ${String.format("%.4f", latitude)}, ${if (useEnglish) "Lon" else "দ্রাঘিমাংশ"}: ${String.format("%.4f", longitude)}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Default: 150m" else "প্রস্তাবিত: ১৫০মি",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Slider for 100m to 200m with step 10
            Slider(
                value = radiusMeters.toFloat(),
                onValueChange = { onRadiusChanged(it.toInt()) },
                valueRange = 100f..200f,
                steps = 9,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.testTag("geofence_slider")
            )

            Text(
                text = if (useEnglish)
                    "Workers within this circle during clock-in are marked 'Inside Geofence'."
                else
                    "শ্রমিক বা সুপারভাইজার এই সীমার মধ্যে থাকলে হাজিরা 'সঠিক' ধরা হবে।",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
