package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room database Entity for 'Worker' to store worker details like name,
 * contact info, daily wage rate, and associated project ID.
 *
 * @param id Unique worker identifier
 * @param name Worker full name (e.g. মোঃ কালাম মিয়া)
 * @param contactInfo Contact phone number / email
 * @param dailyWageRate Daily wage rate in Bangladeshi Taka (৳)
 * @param associatedProjectId Associated project ID
 * @param designation Worker designation / skill role (e.g., রাজমিস্ত্রি, রডবাইন্ডার, জোগালি)
 * @param isSupervisor Whether this worker is a site supervisor
 * @param isActive Active status for employment
 * @param createdAt Creation timestamp in milliseconds
 */
@Entity(tableName = "workers_v2")
data class Worker(
    @PrimaryKey val id: String,
    val name: String,
    val contactInfo: String,
    val dailyWageRate: Double,
    val associatedProjectId: String,
    val designation: String = "শ্রমিক",
    val isSupervisor: Boolean = false,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
