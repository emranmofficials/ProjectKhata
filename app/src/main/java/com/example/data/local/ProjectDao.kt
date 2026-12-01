package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.ProjectStatus
import kotlinx.coroutines.flow.Flow

/**
 * ProjectDao: Data Access Object for the 'Project' entity.
 * Provides Room database methods for:
 * - inserting projects
 * - updating projects
 * - querying all projects
 * - fetching a project by its ID
 */
@Dao
interface ProjectDao {

    /**
     * Query all projects ordered by creation date descending
     */
    @Query("SELECT * FROM projects_v2 ORDER BY createdAt DESC")
    fun getAllProjects(): Flow<List<Project>>

    /**
     * Fetch a specific project by its unique ID
     */
    @Query("SELECT * FROM projects_v2 WHERE id = :id LIMIT 1")
    fun getProjectById(id: String): Flow<Project?>

    /**
     * Insert a new project (or replace on conflict)
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    /**
     * Update existing project details
     */
    @Update
    suspend fun updateProject(project: Project)

    /**
     * Delete a project from the database
     */
    @Delete
    suspend fun deleteProject(project: Project)

    /**
     * Query projects filtered by their status
     */
    @Query("SELECT * FROM projects_v2 WHERE status = :status ORDER BY createdAt DESC")
    fun getProjectsByStatus(status: ProjectStatus): Flow<List<Project>>
}
