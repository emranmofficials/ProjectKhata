package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectType

/**
 * Room database Entity for 'Project' representing contractor site projects
 * per PRD requirements (CT-05, CT-06, CT-07, CT-08, CT-P2).
 *
 * @param id Unique project identifier
 * @param name Project title (e.g., বসুন্ধরা আর/এ রেসিডেন্স)
 * @param projectType Contract type: SQFT (স্কয়ার ফিট), CONTRACT (চুক্তি), ROJ (রোজ)
 * @param locationAddress Mandatory site physical address
 * @param latitude Site GPS Latitude
 * @param longitude Site GPS Longitude
 * @param geofenceRadius Geofence radius in meters (100m to 200m, default 150m)
 * @param clientName Associated client full name
 * @param clientMobile Client's Bangladeshi phone number (11 digits, immutable after creation CT-07)
 * @param status Lifecycle status: PLANNING, ACTIVE, COMPLETED, PAUSED
 * @param startDate Project commencement date in YYYY-MM-DD format
 * @param totalEstimatedAreaOrValue Scope estimation (total sqft area or contract lump sum)
 * @param unitRateOrMilestoneCount Rate per unit or number of milestone phases
 * @param createdAt Creation timestamp in milliseconds
 */
@Entity(tableName = "projects_v2")
data class Project(
    @PrimaryKey val id: String,
    val name: String,
    val projectType: ProjectType = ProjectType.SQFT,
    val locationAddress: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadius: Int = 150,
    val clientName: String,
    val clientMobile: String,
    val status: ProjectStatus = ProjectStatus.ACTIVE,
    val startDate: String = "2026-11-05",
    val totalEstimatedAreaOrValue: Double = 0.0,
    val unitRateOrMilestoneCount: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis()
)
