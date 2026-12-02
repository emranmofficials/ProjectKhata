package com.example.util

import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

object BanglaFormatter {
    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun todayIsoDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /**
     * Computes how many calendar days earlier [entryIsoDate] is compared to [todayIsoDate].
     * Returns 0 if the date is today, in the future, or invalid.
     */
    fun computeBackdatedDays(entryIsoDate: String, todayIsoDate: String = todayIsoDate()): Int {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            val entryDate = sdf.parse(entryIsoDate.trim()) ?: return 0
            val todayDate = sdf.parse(todayIsoDate.trim()) ?: return 0
            val diffMillis = todayDate.time - entryDate.time
            val days = (diffMillis / (24L * 60L * 60L * 1000L)).toInt()
            days.coerceAtLeast(0)
        } catch (_: Exception) {
            0
        }
    }

    /**
     * Converts English numbers or numeric strings into Bengali numerals.
     */
    fun toBanglaDigits(number: Any?, useEnglish: Boolean = false): String {
        if (number == null) return if (useEnglish) "0" else "০"
        val str = number.toString()
        if (useEnglish) return str

        val sb = StringBuilder()
        for (char in str) {
            if (char in '0'..'9') {
                sb.append(banglaDigits[char - '0'])
            } else {
                sb.append(char)
            }
        }
        return sb.toString()
    }

    /**
     * Formats currency with Taka symbol ৳ (e.g. ৳ ১২,৫০০)
     */
    fun formatTaka(amount: Double, useEnglish: Boolean = false): String {
        val formatter = DecimalFormat("#,##,###")
        val formattedNumber = formatter.format(amount.toLong())
        return if (useEnglish) {
            "৳ $formattedNumber"
        } else {
            "৳ ${toBanglaDigits(formattedNumber, false)}"
        }
    }

    /**
     * Formats dates into Bengali strings like "০৫ নভেম্বর ২০২৬"
     */
    fun formatBanglaDate(dateString: String, useEnglish: Boolean = false): String {
        return try {
            val parts = dateString.split("-")
            if (parts.size == 3) {
                val year = parts[0]
                val month = parts[1].toInt()
                val day = parts[2]

                val monthNamesBangla = listOf(
                    "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
                    "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
                )
                val monthNamesEnglish = listOf(
                    "January", "February", "March", "April", "May", "June",
                    "July", "August", "September", "October", "November", "December"
                )

                if (useEnglish) {
                    "$day ${monthNamesEnglish.getOrElse(month - 1) { "" }} $year"
                } else {
                    "${toBanglaDigits(day)} ${monthNamesBangla.getOrElse(month - 1) { "" }} ${toBanglaDigits(year)}"
                }
            } else {
                dateString
            }
        } catch (e: Exception) {
            dateString
        }
    }

    /**
     * Returns time-based Bengali greeting for Home tab (CT-H)
     */
    fun getGreeting(useEnglish: Boolean = false): String {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return if (useEnglish) {
            when (hour) {
                in 5..11 -> "Good Morning"
                in 12..15 -> "Good Afternoon"
                in 16..18 -> "Good Evening"
                else -> "Good Night"
            }
        } else {
            when (hour) {
                in 5..11 -> "শুভ সকাল"
                in 12..15 -> "শুভ দুপুর"
                in 16..18 -> "শুভ বিকাল"
                else -> "শুভ সন্ধ্যা"
            }
        }
    }

    /**
     * Haversine formula to compute distance between two GPS coordinates in meters.
     */
    fun computeDistanceMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val earthRadius = 6371000.0 // meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }
}

/**
 * Extension function to convert any number or numeric string to Bengali numerals (`toBn()`).
 */
fun Any?.toBn(useEnglish: Boolean = false): String =
    BanglaFormatter.toBanglaDigits(this, useEnglish)

