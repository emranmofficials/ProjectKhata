package com.example.ui.screens.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.AppRole
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusUrgent
import com.example.ui.theme.StatusWarning
import com.example.util.PasswordHasher

private val HeroNavyDeep = Color(0xFF071636)
private val HeroNavyAccent = Color(0xFF1D4ED8)
private val HeroGoldAccent = Color(0xFFF5B731)

/**
 * Full-bleed architectural blueprint hero backdrop that sits behind the status bar
 * and seamlessly frames the top edge of the elevated auth card.
 */
@Composable
internal fun AuthHeroBackdrop(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroNavyDeep, NavyPrimary, HeroNavyAccent)
                )
            )
            .drawBehind {
                val gridStep = 26.dp.toPx()
                val lineColor = Color.White.copy(alpha = 0.05f)
                var x = 0f
                while (x <= size.width) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
                    x += gridStep
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                    y += gridStep
                }
                // Subtle diagonal blueprint structural beam lines
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(size.width * 0.62f, 0f),
                    end = Offset(size.width, size.height * 0.55f),
                    strokeWidth = 2f
                )
                drawLine(
                    color = HeroGoldAccent.copy(alpha = 0.14f),
                    start = Offset(size.width * 0.72f, 0f),
                    end = Offset(size.width, size.height * 0.40f),
                    strokeWidth = 1.5f
                )
                // Warm architectural gold ambient glow at top-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(HeroGoldAccent.copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.22f),
                        radius = size.width * 0.50f
                    ),
                    radius = size.width * 0.50f,
                    center = Offset(size.width * 0.90f, size.height * 0.22f)
                )
            }
    )
}

/**
 * Executive brand header inside the hero area with custom app logo, welcome headline,
 * and 48dp language & theme toggles.
 */
@Composable
internal fun AuthHeaderContent(
    useEnglish: Boolean,
    isDarkMode: Boolean,
    isRegisterMode: Boolean,
    onToggleLanguage: () -> Unit,
    onToggleDarkMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Utility Bar: Brand Logo + Language / Theme Pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(1.5.dp, HeroGoldAccent.copy(alpha = 0.65f), RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo_icon_1793904556653),
                        contentDescription = if (useEnglish) "Project Khata Logo" else "প্রজেক্ট খাতা লোগো",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useEnglish) "Project Khata" else "প্রজেক্ট খাতা",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (useEnglish) "Construction Management Suite" else "স্মার্ট নির্মাণ ও হিসাব ব্যবস্থাপনা",
                        color = Color(0xFFBFDBFE),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("auth_language_toggle")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = if (useEnglish) "বাংলা" else "EN",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleDarkMode)
                        .testTag("auth_theme_toggle")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (useEnglish) "Toggle theme" else "থিম পরিবর্তন",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Welcome Headline & Contextual Subtitle
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (isRegisterMode) {
                    if (useEnglish) "Create Contractor Account" else "নতুন ঠিকাদার অ্যাকাউন্ট"
                } else {
                    if (useEnglish) "Welcome Back" else "আপনার অ্যাকাউন্টে প্রবেশ করুন"
                },
                color = Color.White,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (isRegisterMode) {
                    if (useEnglish) "Set up your construction firm and start managing sites"
                    else "প্রতিষ্ঠান সেটআপ করে ডিজিটাল সাইট খাতা পরিচালনা শুরু করুন"
                } else {
                    if (useEnglish) "Access Contractor, Supervisor, Worker & Client portals securely"
                    else "ঠিকাদার, সুপারভাইজার, শ্রমিক ও ক্লায়েন্ট পোর্টালে নিরাপদে লগইন করুন"
                },
                color = Color(0xFFDBEAFE),
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AuthModeToggle(
    isRegisterMode: Boolean,
    useEnglish: Boolean,
    onSelectMode: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AuthTogglePill(
                label = if (useEnglish) "Sign In" else "লগইন",
                icon = Icons.Default.Login,
                selected = !isRegisterMode,
                onClick = { onSelectMode(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_tab_login")
            )
            AuthTogglePill(
                label = if (useEnglish) "Sign Up" else "রেজিস্ট্রেশন",
                icon = Icons.Default.BusinessCenter,
                selected = isRegisterMode,
                onClick = { onSelectMode(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_tab_register")
            )
        }
    }
}

@Composable
private fun AuthTogglePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(200),
        label = "auth_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "auth_pill_fg"
    )

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tactile dual credential selector cards for Contractor (Email) vs Staff & Client (Mobile).
 */
@Composable
internal fun LoginCredentialTypeSelector(
    isContractorEmailLogin: Boolean,
    useEnglish: Boolean,
    onSelectContractorEmail: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (useEnglish) "Select Account Type" else "অ্যাকাউন্টের ধরণ নির্বাচন করুন",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CredentialTypeCard(
                title = if (useEnglish) "Contractor" else "ঠিকাদার",
                subtitle = if (useEnglish) "Email sign in" else "ইমেইল ও পাসওয়ার্ড",
                icon = Icons.Default.Engineering,
                accentColor = AppRole.CONTRACTOR.adaptiveAccent(),
                selected = isContractorEmailLogin,
                onClick = { onSelectContractorEmail(true) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_login_type_contractor_email")
            )
            CredentialTypeCard(
                title = if (useEnglish) "Team / Client" else "টিম ও ক্লায়েন্ট",
                subtitle = if (useEnglish) "Mobile sign in" else "মোবাইল নম্বর দিয়ে",
                icon = Icons.Default.Groups,
                accentColor = AppRole.SUPERVISOR.adaptiveAccent(),
                selected = !isContractorEmailLogin,
                onClick = { onSelectContractorEmail(false) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_login_type_other_mobile")
            )
        }
    }
}

@Composable
private fun CredentialTypeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selected) Icons.Default.Check else icon,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
}

@Composable
internal fun AuthSectionStepHeader(
    stepBadge: String,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = stepBadge,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
internal fun PasswordStrengthBar(score: Int, useEnglish: Boolean) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val barColor = when (score) {
        0, 1 -> if (isDark) Color(0xFFF87171) else StatusUrgent
        2 -> if (isDark) Color(0xFFFBBF24) else StatusWarning
        else -> if (isDark) Color(0xFF4ADE80) else StatusSuccess
    }
    val label = when (score) {
        0 -> if (useEnglish) "Too short (min 6 characters)" else "অত্যন্ত ছোট (কমপক্ষে ৬ অক্ষর)"
        1 -> if (useEnglish) "Basic password" else "সাধারণ পাসওয়ার্ড"
        2 -> if (useEnglish) "Medium strength" else "মাঝারি শক্তিশালী"
        else -> if (useEnglish) "Strong password" else "শক্তিশালী পাসওয়ার্ড"
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(3) { idx ->
                val active = score > idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (active) barColor else MaterialTheme.colorScheme.outlineVariant)
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = barColor
        )
    }
}

@Composable
internal fun AuthSecurityFooter(
    useEnglish: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.VerifiedUser,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (useEnglish) {
                "Role-protected access • Contractor, Supervisor, Worker & Client"
            } else {
                "নিরাপদ রোল-ভিত্তিক প্রবেশাধিকার • ঠিকাদার, সুপারভাইজার, শ্রমিক ও ক্লায়েন্ট"
            },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Mandatory first-login / post-reset password change modal dialog (PRD CT-09, CT-20, CT-W2).
 */
@Composable
fun ForcePasswordChangeDialog(
    accountName: String,
    useEnglish: Boolean,
    isLoading: Boolean,
    errorMessage: String?,
    onSubmitNewPassword: (String) -> Unit,
    onLogout: () -> Unit
) {
    var newPassword by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }

    val passwordsMatch = confirmPassword.isEmpty() || newPassword == confirmPassword
    val canSubmit = !isLoading && newPassword.length >= 6 && newPassword == confirmPassword

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        icon = {
            Icon(
                imageVector = Icons.Default.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = if (useEnglish) "Set New Password" else "নতুন পাসওয়ার্ড সেট করুন",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (useEnglish)
                        "Hello $accountName, for your security please replace your temporary initial password before continuing."
                    else
                        "স্বাগতম $accountName, নিরাপত্তার জন্য প্রবেশের আগে আপনার প্রাথমিক পাসওয়ার্ড পরিবর্তন করুন।",
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }

                OutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it },
                    label = { Text(if (useEnglish) "New Password (6+ chars) *" else "নতুন পাসওয়ার্ড (৬+ অক্ষর) *") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (visible) {
                                    if (useEnglish) "Hide password" else "পাসওয়ার্ড লুকান"
                                } else {
                                    if (useEnglish) "Show password" else "পাসওয়ার্ড দেখুন"
                                }
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (newPassword.isNotEmpty()) {
                    PasswordStrengthBar(
                        score = PasswordHasher.passwordStrengthScore(newPassword),
                        useEnglish = useEnglish
                    )
                }

                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text(if (useEnglish) "Confirm Password *" else "পাসওয়ার্ড নিশ্চিত করুন *") },
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = !passwordsMatch,
                    supportingText = if (!passwordsMatch) {
                        { Text(if (useEnglish) "Passwords do not match" else "পাসওয়ার্ড দুটি মিলছে না") }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmitNewPassword(newPassword) },
                enabled = canSubmit,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (useEnglish) "Update Password" else "সংরক্ষণ করুন")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onLogout,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (useEnglish) "Sign Out" else "লগআউট")
            }
        }
    )
}
