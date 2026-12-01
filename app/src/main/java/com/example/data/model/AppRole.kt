package com.example.data.model

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme

/**
 * The 4 core user roles in Project Khata (প্রজেক্ট খাতা), each with its own
 * dedicated interface, role-specific permissions/features, theme-adaptive accent colors,
 * and bottom navigation bar.
 */
enum class AppRole(
    val labelBn: String,
    val labelEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val tabCountBn: String,
    val tabCountEn: String,
    val accentHex: Long,
    val darkAccentHex: Long,
    val containerHex: Long,
    val darkContainerHex: Long,
    val testTagId: String
) {
    CONTRACTOR(
        labelBn = "ঠিকাদার",
        labelEn = "Contractor",
        subtitleBn = "প্রজেক্ট, শ্রমিক, অনুমোদন, মজুরি পেমেন্ট ও পূর্ণাঙ্গ হিসাব পরিচালনা",
        subtitleEn = "Manage sites, workforce, approvals, FIFO wages & full finances",
        tabCountBn = "৫ ট্যাব",
        tabCountEn = "5 Tabs",
        accentHex = 0xFF1E3A8A,
        darkAccentHex = 0xFF93C5FD,
        containerHex = 0xFFDBEAFE,
        darkContainerHex = 0xFF1E3A8A,
        testTagId = "role_option_contractor"
    ),
    SUPERVISOR(
        labelBn = "সুপারভাইজার",
        labelEn = "Supervisor",
        subtitleBn = "নির্ধারিত সাইটের দৈনিক হাজিরা গ্রহণ, ওভারটাইম ও সাইট খরচ জমা",
        subtitleEn = "Daily attendance marking, overtime tracking & site expense claims",
        tabCountBn = "৪ ট্যাব",
        tabCountEn = "4 Tabs",
        accentHex = 0xFF0F766E,
        darkAccentHex = 0xFF2DD4BF,
        containerHex = 0xFFCCFBF1,
        darkContainerHex = 0xFF115E59,
        testTagId = "role_option_supervisor"
    ),
    WORKER(
        labelBn = "শ্রমিক",
        labelEn = "Worker",
        subtitleBn = "নিজের হাজিরার রেকর্ড, দৈনিক মজুরি, প্রাপ্ত পেমেন্ট ও বকেয়া হিসাব দেখা",
        subtitleEn = "View personal attendance history, daily wage rates & payment ledger",
        tabCountBn = "৪ ট্যাব",
        tabCountEn = "4 Tabs",
        accentHex = 0xFF15803D,
        darkAccentHex = 0xFF4ADE80,
        containerHex = 0xFFDCFCE7,
        darkContainerHex = 0xFF166534,
        testTagId = "role_option_worker"
    ),
    CLIENT(
        labelBn = "ক্লায়েন্ট",
        labelEn = "Client",
        subtitleBn = "নিজের প্রজেক্টের অগ্রগতি, মালামাল সরবরাহ, বিল ও পেমেন্ট খতিয়ান দেখা",
        subtitleEn = "Track project progress, delivered materials, billing & payment history",
        tabCountBn = "৪ ট্যাব",
        tabCountEn = "4 Tabs",
        accentHex = 0xFF4338CA,
        darkAccentHex = 0xFFA5B4FC,
        containerHex = 0xFFE0E7FF,
        darkContainerHex = 0xFF3730A3,
        testTagId = "role_option_client"
    );

    /** Primary saturated brand color (best for filled buttons & gradient hero cards). */
    val accentColor: Color get() = Color(accentHex)

    /** Luminous variant guaranteed to have high WCAG contrast on dark surfaces. */
    val darkAccentColor: Color get() = Color(darkAccentHex)

    val containerColor: Color get() = Color(containerHex)
    val darkContainerColor: Color get() = Color(darkContainerHex)

    /** Returns a contrast-safe accent color for text, icons, and outlines on the current theme surface. */
    @Composable
    fun adaptiveAccent(): Color {
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        return if (isDark) darkAccentColor else accentColor
    }

    /** Returns a contrast-safe tinted container color for the current theme surface. */
    @Composable
    fun adaptiveContainer(): Color {
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
        return if (isDark) darkContainerColor.copy(alpha = 0.35f) else containerColor
    }
}
