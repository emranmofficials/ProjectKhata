package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * WorkerDao: Data Access Object for 'Worker' entity in Room.
 * Provides methods to insert, update, delete, and query workers.
 */
@Dao
interface WorkerDao {

    /**
     * Query all workers ordered by creation date descending
     */
    @Query("SELECT * FROM workers_v2 ORDER BY createdAt DESC")
    fun getAllWorkers(): Flow<List<Worker>>

    /**
     * Fetch a worker by unique ID
     */
    @Query("SELECT * FROM workers_v2 WHERE id = :id LIMIT 1")
    fun getWorkerById(id: String): Flow<Worker?>

    /**
     * Query workers associated with a specific project ID
     */
    @Query("SELECT * FROM workers_v2 WHERE associatedProjectId = :projectId ORDER BY name ASC")
    fun getWorkersByProject(projectId: String): Flow<List<Worker>>

    /**
     * Query active workers only
     */
    @Query("SELECT * FROM workers_v2 WHERE isActive = 1 ORDER BY name ASC")
    fun getActiveWorkers(): Flow<List<Worker>>

    /**
     * Insert a new worker (or replace on conflict)
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorker(worker: Worker)

    /**
     * Insert multiple workers in batch
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkers(workers: List<Worker>)

    /**
     * Update worker details
     */
    @Update
    suspend fun updateWorker(worker: Worker)

    /**
     * Delete a worker
     */
    @Delete
    suspend fun deleteWorker(worker: Worker)

    /**
     * Delete a worker by ID
     */
    @Query("DELETE FROM workers_v2 WHERE id = :id")
    suspend fun deleteWorkerById(id: String)
}
