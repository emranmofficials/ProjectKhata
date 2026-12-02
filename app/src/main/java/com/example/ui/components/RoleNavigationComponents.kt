package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRole

// =========================================================================
// 2. SUPERVISOR 4-TAB BOTTOM NAVIGATION (সুপারভাইজার ইন্টারফেস)
// =========================================================================

enum class SupervisorTab(
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagId: String
) {
    HOME(
        labelBn = "হোম",
        labelEn = "Home",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTagId = "sup_nav_home"
    ),
    ATTENDANCE(
        labelBn = "হাজিরা",
        labelEn = "Attendance",
        selectedIcon = Icons.Filled.FactCheck,
        unselectedIcon = Icons.Outlined.FactCheck,
        testTagId = "sup_nav_attendance"
    ),
    EXPENSES(
        labelBn = "সাইট খরচ",
        labelEn = "Expenses",
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTagId = "sup_nav_expenses"
    ),
    PROFILE(
        labelBn = "প্রোফাইল",
        labelEn = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTagId = "sup_nav_profile"
    )
}

@Composable
fun SupervisorBottomNavigation(
    selectedTab: SupervisorTab,
    onTabSelected: (SupervisorTab) -> Unit,
    useEnglish: Boolean = false,
    pendingExpensesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val activeColor = AppRole.SUPERVISOR.adaptiveAccent()
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("supervisor_bottom_nav")
        ) {
            SupervisorTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.10f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "sup_scale_${tab.name}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeColor else inactiveColor,
                    animationSpec = tween(220),
                    label = "sup_color_${tab.name}"
                )

                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag(tab.testTagId),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeColor,
                        selectedTextColor = activeColor,
                        indicatorColor = activeColor.copy(alpha = 0.16f),
                        unselectedIconColor = inactiveColor,
                        unselectedTextColor = inactiveColor
                    ),
                    icon = {
                        if (tab == SupervisorTab.EXPENSES && pendingExpensesCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(containerColor = Color(0xFFD97706), contentColor = Color.White) {
                                        Text(
                                            text = if (pendingExpensesCount > 99) "99+" else "$pendingExpensesCount",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = if (useEnglish) tab.labelEn else tab.labelBn,
                                    modifier = Modifier.scale(iconScale)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = if (useEnglish) tab.labelEn else tab.labelBn,
                                modifier = Modifier.scale(iconScale)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = if (useEnglish) tab.labelEn else tab.labelBn,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

// =========================================================================
// 3. WORKER 4-TAB BOTTOM NAVIGATION (শ্রমিক ইন্টারফেস)
// =========================================================================

enum class WorkerTab(
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagId: String
) {
    HOME(
        labelBn = "হোম",
        labelEn = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTagId = "worker_nav_home"
    ),
    ATTENDANCE(
        labelBn = "হাজিরা",
        labelEn = "Attendance",
        selectedIcon = Icons.Filled.EventAvailable,
        unselectedIcon = Icons.Outlined.EventAvailable,
        testTagId = "worker_nav_attendance"
    ),
    WAGES(
        labelBn = "মজুরি",
        labelEn = "Wages",
        selectedIcon = Icons.Filled.Payments,
        unselectedIcon = Icons.Outlined.Payments,
        testTagId = "worker_nav_wages"
    ),
    PROFILE(
        labelBn = "প্রোফাইল",
        labelEn = "Profile",
        selectedIcon = Icons.Filled.Badge,
        unselectedIcon = Icons.Outlined.Badge,
        testTagId = "worker_nav_profile"
    )
}

@Composable
fun WorkerBottomNavigation(
    selectedTab: WorkerTab,
    onTabSelected: (WorkerTab) -> Unit,
    useEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeColor = AppRole.WORKER.adaptiveAccent()
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("worker_bottom_nav")
        ) {
            WorkerTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.10f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "wrk_scale_${tab.name}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeColor else inactiveColor,
                    animationSpec = tween(220),
                    label = "wrk_color_${tab.name}"
                )

                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag(tab.testTagId),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeColor,
                        selectedTextColor = activeColor,
                        indicatorColor = activeColor.copy(alpha = 0.16f),
                        unselectedIconColor = inactiveColor,
                        unselectedTextColor = inactiveColor
                    ),
                    icon = {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = if (useEnglish) tab.labelEn else tab.labelBn,
                            modifier = Modifier.scale(iconScale)
                        )
                    },
                    label = {
                        Text(
                            text = if (useEnglish) tab.labelEn else tab.labelBn,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

// =========================================================================
// 4. CLIENT 5-TAB BOTTOM NAVIGATION (ক্লায়েন্ট ইন্টারফেস)
// =========================================================================

enum class ClientTab(
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagId: String
) {
    OVERVIEW(
        labelBn = "ড্যাশবোর্ড",
        labelEn = "Overview",
        selectedIcon = Icons.Filled.PieChart,
        unselectedIcon = Icons.Outlined.PieChart,
        testTagId = "client_nav_overview"
    ),
    PROJECTS(
        labelBn = "প্রজেক্ট",
        labelEn = "Sites",
        selectedIcon = Icons.Filled.Apartment,
        unselectedIcon = Icons.Outlined.Apartment,
        testTagId = "client_nav_projects"
    ),
    MATERIALS(
        labelBn = "মালামাল",
        labelEn = "Materials",
        selectedIcon = Icons.Filled.Inventory2,
        unselectedIcon = Icons.Outlined.Inventory2,
        testTagId = "client_nav_materials"
    ),
    BILLING(
        labelBn = "বিল হিসাব",
        labelEn = "Billing",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTagId = "client_nav_billing"
    ),
    PROFILE(
        labelBn = "প্রোফাইল",
        labelEn = "Profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        testTagId = "client_nav_profile"
    )
}

@Composable
fun ClientBottomNavigation(
    selectedTab: ClientTab,
    onTabSelected: (ClientTab) -> Unit,
    useEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeColor = AppRole.CLIENT.adaptiveAccent()
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("client_bottom_nav")
        ) {
            ClientTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.10f else 1.0f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                    label = "cli_scale_${tab.name}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeColor else inactiveColor,
                    animationSpec = tween(220),
                    label = "cli_color_${tab.name}"
                )

                NavigationBarItem(
                    selected = isSelected,
                    onClick = { onTabSelected(tab) },
                    alwaysShowLabel = true,
                    modifier = Modifier.testTag(tab.testTagId),
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeColor,
                        selectedTextColor = activeColor,
                        indicatorColor = activeColor.copy(alpha = 0.16f),
                        unselectedIconColor = inactiveColor,
                        unselectedTextColor = inactiveColor
                    ),
                    icon = {
                        Icon(
                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = if (useEnglish) tab.labelEn else tab.labelBn,
                            modifier = Modifier.scale(iconScale)
                        )
                    },
                    label = {
                        Text(
                            text = if (useEnglish) tab.labelEn else tab.labelBn,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = labelColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }
    }
}

// =========================================================================
// ROLE SWITCHER MODAL BOTTOM SHEET (৪টি রোল সুইচার)
// =========================================================================

fun AppRole.icon(): ImageVector = when (this) {
    AppRole.CONTRACTOR -> Icons.Default.BusinessCenter
    AppRole.SUPERVISOR -> Icons.Default.SupervisorAccount
    AppRole.WORKER -> Icons.Default.Engineering
    AppRole.CLIENT -> Icons.Default.Domain
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSwitcherSheet(
    activeRole: AppRole,
    useEnglish: Boolean,
    roleUserLabels: Map<AppRole, String> = emptyMap(),
    canSwitchRoles: Boolean = true,
    onSelectRole: (AppRole) -> Unit,
    onLogout: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val activeAccent = activeRole.adaptiveAccent()
    val visibleRoles = if (canSwitchRoles) AppRole.entries else listOf(activeRole)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("role_switcher_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(activeAccent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SwitchAccount,
                        contentDescription = null,
                        tint = activeAccent
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (canSwitchRoles) {
                            if (useEnglish) "Switch User Interface" else "রোল / ইন্টারফেস পরিবর্তন করুন"
                        } else {
                            if (useEnglish) "Active Account Portal" else "বর্তমান অ্যাকাউন্ট পোর্টাল"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (canSwitchRoles) {
                            if (useEnglish) "Each role has its own features & navigation bar"
                            else "প্রতিটি রোলের জন্য আলাদা ইন্টারফেস, ফিচার ও নেভিগেশন বার"
                        } else {
                            if (useEnglish) "Sign out to log in with a different role account"
                            else "অন্য রোলের অ্যাকাউন্টে প্রবেশ করতে নিচে লগআউট করুন"
                        },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            visibleRoles.forEach { role ->
                val isSelected = role == activeRole
                val roleAccent = role.adaptiveAccent()
                val userLabel = roleUserLabels[role]

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) roleAccent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) roleAccent else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 68.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = canSwitchRoles) {
                            onSelectRole(role)
                            onDismiss()
                        }
                        .testTag(role.testTagId)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(role.accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = role.icon(),
                                contentDescription = if (useEnglish) role.labelEn else role.labelBn,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (useEnglish) role.labelEn else role.labelBn,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    color = roleAccent.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (useEnglish) role.tabCountEn else role.tabCountBn,
                                        color = roleAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        color = role.accentColor,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (useEnglish) "Active" else "চালু",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            if (!userLabel.isNullOrBlank()) {
                                Text(
                                    text = userLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = roleAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (useEnglish) role.subtitleEn else role.subtitleBn,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = roleAccent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (onLogout != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onLogout()
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("role_sheet_logout_button")
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (useEnglish) "Sign Out / Switch Account" else "লগআউট করুন (অ্যাকাউন্ট পরিবর্তন)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
