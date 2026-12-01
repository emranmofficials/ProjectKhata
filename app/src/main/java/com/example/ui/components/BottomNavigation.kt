package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Core 5 Contractor Tabs defined in the PRD:
 * 0: Home (হোম)
 * 1: Projects (প্রজেক্ট)
 * 2: Workers (শ্রমিক)
 * 3: Accounts (হিসাব)
 * 4: More (আরও)
 */
enum class ContractorTab(
    val index: Int,
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTagId: String
) {
    HOME(
        index = 0,
        route = "tab_home",
        labelBn = "হোম",
        labelEn = "Home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTagId = "bottom_nav_tab_home"
    ),
    PROJECTS(
        index = 1,
        route = "tab_projects",
        labelBn = "প্রজেক্ট",
        labelEn = "Projects",
        selectedIcon = Icons.Filled.Apartment,
        unselectedIcon = Icons.Outlined.Apartment,
        testTagId = "bottom_nav_tab_projects"
    ),
    WORKERS(
        index = 2,
        route = "tab_workers",
        labelBn = "শ্রমিক",
        labelEn = "Workers",
        selectedIcon = Icons.Filled.Groups,
        unselectedIcon = Icons.Outlined.Groups,
        testTagId = "bottom_nav_tab_workers"
    ),
    ACCOUNTS(
        index = 3,
        route = "tab_accounts",
        labelBn = "হিসাব",
        labelEn = "Accounts",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTagId = "bottom_nav_tab_accounts"
    ),
    MORE(
        index = 4,
        route = "tab_more",
        labelBn = "আরও",
        labelEn = "More",
        selectedIcon = Icons.Filled.MoreHoriz,
        unselectedIcon = Icons.Outlined.MoreHoriz,
        testTagId = "bottom_nav_tab_more"
    );

    companion object {
        fun fromIndex(index: Int): ContractorTab =
            entries.find { it.index == index } ?: HOME
    }
}

/**
 * Stateful Navigation & Scroll Controller for the 5-Tab BottomNavigation architecture.
 *
 * Ensures that each of the 5 tabs maintains:
 * 1. Its own independent internal navigation backstack ([subStacks])
 * 2. Its own primary scroll state ([listStates])
 * 3. Cross-tab backstack history ([tabHistory]) so pressing Back unwinds the active
 *    tab's internal stack first before returning to previous tabs / Home.
 */
@Stable
class TabNavigationState(
    initialTab: ContractorTab = ContractorTab.HOME
) {
    var currentTab by mutableStateOf(initialTab)
        private set

    // Cross-tab navigation history (bottom is always HOME)
    private val tabHistory: SnapshotStateList<ContractorTab> = mutableStateListOf(initialTab)

    // Independent internal navigation stack per tab (each starts with "root")
    private val subStacks: Map<ContractorTab, SnapshotStateList<String>> =
        ContractorTab.entries.associateWith { mutableStateListOf("root") }

    // Independent primary LazyListState per tab to preserve scroll offsets across tab switches
    private val listStates: Map<ContractorTab, LazyListState> =
        ContractorTab.entries.associateWith { LazyListState() }

    /**
     * Returns the preserved [LazyListState] for the given [tab].
     */
    fun getListState(tab: ContractorTab): LazyListState =
        listStates.getValue(tab)

    /**
     * Returns the current top sub-route on [tab]'s internal navigation stack.
     */
    fun getCurrentSubRoute(tab: ContractorTab = currentTab): String =
        subStacks.getValue(tab).lastOrNull() ?: "root"

    /**
     * Returns an immutable snapshot of [tab]'s internal navigation backstack.
     */
    fun getBackStack(tab: ContractorTab = currentTab): List<String> =
        subStacks.getValue(tab).toList()

    /**
     * Selects a tab:
     * - If switching to a different tab, preserves both the outgoing and incoming tabs'
     *   internal navigation stacks and scroll positions.
     * - If re-selecting the already active tab and [popToRootOnReselect] is true,
     *   pops that tab's internal stack back to `"root"`.
     */
    fun selectTab(tab: ContractorTab, popToRootOnReselect: Boolean = true) {
        if (currentTab == tab) {
            if (popToRootOnReselect) {
                clearTabStackToRoot(tab)
            }
        } else {
            currentTab = tab
            tabHistory.remove(tab)
            tabHistory.add(tab)
        }
    }

    /**
     * Pushes a new sub-route onto [tab]'s internal navigation stack and switches to [tab] if needed.
     */
    fun pushSubRoute(tab: ContractorTab, subRoute: String) {
        if (currentTab != tab) {
            selectTab(tab, popToRootOnReselect = false)
        }
        val stack = subStacks.getValue(tab)
        if (stack.lastOrNull() != subRoute) {
            stack.add(subRoute)
        }
    }

    /**
     * Replaces the top sub-route (or sets the sub-route above "root") on [tab]'s internal stack.
     * Useful for sub-tab switches within a tab (e.g., Accounts sub-sections or Workers/Supervisors toggle).
     */
    fun setSubRoute(tab: ContractorTab, subRoute: String) {
        val stack = subStacks.getValue(tab)
        if (subRoute == "root") {
            clearTabStackToRoot(tab)
        } else if (stack.size <= 1) {
            stack.add(subRoute)
        } else {
            stack[stack.lastIndex] = subRoute
        }
    }

    /**
     * Pops the top entry from [tab]'s internal navigation stack if it is deeper than "root".
     * @return true if an internal sub-route was popped, false if already at "root".
     */
    fun popSubRoute(tab: ContractorTab = currentTab): Boolean {
        val stack = subStacks.getValue(tab)
        return if (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
            true
        } else {
            false
        }
    }

    /**
     * Resets [tab]'s internal navigation stack back to "root".
     */
    fun clearTabStackToRoot(tab: ContractorTab = currentTab) {
        val stack = subStacks.getValue(tab)
        while (stack.size > 1) {
            stack.removeAt(stack.lastIndex)
        }
    }

    /**
     * True if pressing Back should be intercepted (either current tab has a sub-route on its
     * internal stack, or we are on a non-Home tab).
     */
    val canHandleBack: Boolean
        get() = (subStacks[currentTab]?.size ?: 1) > 1 || currentTab != ContractorTab.HOME

    /**
     * Handles system Back press:
     * 1. First pops the active tab's internal navigation stack if deeper than "root".
     * 2. Otherwise pops the cross-tab history stack (or returns to HOME).
     */
    fun handleBack(): Boolean {
        if (popSubRoute(currentTab)) {
            return true
        }
        if (currentTab != ContractorTab.HOME) {
            if (tabHistory.size > 1) {
                tabHistory.removeAt(tabHistory.lastIndex)
                currentTab = tabHistory.lastOrNull() ?: ContractorTab.HOME
            } else {
                currentTab = ContractorTab.HOME
                tabHistory.clear()
                tabHistory.add(ContractorTab.HOME)
            }
            return true
        }
        return false
    }
}

/**
 * Remembers a [TabNavigationState] instance across recompositions.
 */
@Composable
fun rememberTabNavigationState(
    initialTab: ContractorTab = ContractorTab.HOME
): TabNavigationState {
    return remember { TabNavigationState(initialTab = initialTab) }
}

/**
 * Reusable 5-Tab BottomNavigation Component for Project Khata (প্রজেক্ট খাতা).
 *
 * Uses Compose [State] via [TabNavigationState] to manage navigation between:
 * - Home (হোম)
 * - Projects (প্রজেক্ট)
 * - Workers (শ্রমিক)
 * - Accounts (হিসাব)
 * - More (আরও)
 */
@Composable
fun BottomNavigation(
    selectedTab: ContractorTab,
    onTabSelected: (ContractorTab) -> Unit,
    useEnglish: Boolean = false,
    pendingAlertsCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant

    androidx.compose.foundation.layout.Column(modifier = modifier.fillMaxWidth()) {
        androidx.compose.material3.HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contractor_bottom_nav")
        ) {
            ContractorTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val iconScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.10f else 1.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "tab_icon_scale_${tab.name}"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeColor else inactiveColor,
                    animationSpec = tween(durationMillis = 250),
                    label = "tab_label_color_${tab.name}"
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
                        if (tab == ContractorTab.MORE && pendingAlertsCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = Color(0xFFDC2626),
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = if (pendingAlertsCount > 99) "99+" else "$pendingAlertsCount",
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
