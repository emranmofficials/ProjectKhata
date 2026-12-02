package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.util.VoucherPhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Global App Header Component:
 * - Left: App Logo + App Name ("প্রজেক্ট খাতা") • Organization / Active User Subtitle
 * - Right: Notification Bell (Contractor) + User Avatar
 * - Enforces >= 48dp accessible touch targets and Dark/Light theme legibility.
 */
@Composable
fun GlobalAppHeader(
    appName: String = "প্রজেক্ট খাতা",
    orgName: String = "মেসার্স খান বিল্ডার্স",
    notificationCount: Int = 0,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    activeRole: AppRole = AppRole.CONTRACTOR,
    useEnglish: Boolean = false,
    showNotifications: Boolean = true,
    orgLogoUrl: String? = null,
    userPhotoUrl: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val roleBrand = activeRole.accentColor
    val roleAccent = activeRole.adaptiveAccent()

    var orgLogoBitmap by remember(orgLogoUrl) { mutableStateOf<Bitmap?>(null) }
    var userPhotoBitmap by remember(userPhotoUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(orgLogoUrl) {
        orgLogoBitmap = if (orgLogoUrl.isNullOrBlank()) null else {
            withContext(Dispatchers.IO) { VoucherPhotoStorage.loadProfileBitmap(context, orgLogoUrl) }
        }
    }
    LaunchedEffect(userPhotoUrl) {
        userPhotoBitmap = if (userPhotoUrl.isNullOrBlank()) null else {
            withContext(Dispatchers.IO) { VoucherPhotoStorage.loadProfileBitmap(context, userPhotoUrl) }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("global_app_header")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // LEFT: App Logo + App Name & Organization / Role Subtitle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onProfileClick)
                        .padding(horizontal = 2.dp, vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(roleBrand)
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val loadedLogo = orgLogoBitmap
                        if (loadedLogo != null) {
                            Image(
                                bitmap = loadedLogo.asImageBitmap(),
                                contentDescription = orgName.ifBlank { "প্রজেক্ট খাতা লোগো" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.app_logo_icon_1793904556653),
                                contentDescription = "প্রজেক্ট খাতা লোগো",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(9.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = appName,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = 0.1.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = orgName,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // RIGHT: Notification Bell + User Avatar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    if (showNotifications) {
                        IconButton(
                            onClick = onNotificationClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("header_notification_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (notificationCount > 0) {
                                        Badge(
                                            containerColor = Color(0xFFDC2626),
                                            contentColor = Color.White
                                        ) {
                                            Text(
                                                text = if (notificationCount > 99) "99+" else "$notificationCount",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (notificationCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                    contentDescription = if (useEnglish) "Notifications" else "বিজ্ঞপ্তি",
                                    tint = if (notificationCount > 0) roleAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onProfileClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("header_user_avatar")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(roleAccent.copy(alpha = 0.16f))
                                .border(1.5.dp, roleAccent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            val loadedUserPhoto = userPhotoBitmap
                            if (loadedUserPhoto != null) {
                                Image(
                                    bitmap = loadedUserPhoto.asImageBitmap(),
                                    contentDescription = if (useEnglish) "User profile" else "ইউজার প্রোফাইল",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = if (useEnglish) "User profile" else "ইউজার প্রোফাইল",
                                    tint = roleAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
            // Role-coded subtle bottom accent indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(roleAccent.copy(alpha = 0.35f))
            )
        }
    }
}
