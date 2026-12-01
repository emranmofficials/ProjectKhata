package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.Project
import com.example.data.local.ProjectDao
import com.example.data.model.ProjectStatus
import com.example.data.model.ProjectType
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * UI State for ProjectViewModel
 */
data class ProjectListUiState(
    val projects: List<Project> = emptyList(),
    val isLoading: Boolean = false,
    val selectedProject: Project? = null,
    val selectedFilterStatus: ProjectStatus? = null,
    val userMessage: String? = null
)

/**
 * ProjectViewModel: Handles business logic for:
 * - Adding projects (addProject, insert)
 * - Retrieving projects (getAllProjects as StateFlow, getProjectById)
 * - Updating projects (updateProject, updateProjectStatus)
 * - Deleting projects (deleteProject)
 * using the ProjectDao and local Room database.
 */
class ProjectViewModel(
    private val projectDao: ProjectDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProjectListUiState(isLoading = true))
    val uiState: StateFlow<ProjectListUiState> = _uiState.asStateFlow()

    // Expose all projects as a reactive StateFlow
    val allProjects: StateFlow<List<Project>> = projectDao.getAllProjects()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    init {
        // Collect reactive project stream from Room and update uiState
        viewModelScope.launch {
            projectDao.getAllProjects().collect { list ->
                _uiState.update { current ->
                    current.copy(
                        projects = list,
                        isLoading = false
                    )
                }
            }
        }
    }

    /**
     * Add a new project with business validation and unique ID generation
     */
    fun addProject(
        name: String,
        projectType: ProjectType = ProjectType.SQFT,
        locationAddress: String,
        latitude: Double = 23.8103,
        longitude: Double = 90.4125,
        geofenceRadius: Int = 150,
        clientName: String,
        clientMobile: String,
        status: ProjectStatus = ProjectStatus.ACTIVE,
        startDate: String = "2026-11-05",
        totalEstimatedAreaOrValue: Double = 0.0,
        unitRateOrMilestoneCount: Double = 0.0,
        onSuccess: (() -> Unit)? = null
    ) {
        viewModelScope.launch {
            try {
                val newProject = Project(
                    id = "proj_local_" + UUID.randomUUID().toString().take(8),
                    name = name.trim(),
                    projectType = projectType,
                    locationAddress = locationAddress.trim(),
                    latitude = latitude,
                    longitude = longitude,
                    geofenceRadius = geofenceRadius,
                    clientName = clientName.trim(),
                    clientMobile = clientMobile.trim(),
                    status = status,
                    startDate = startDate,
                    totalEstimatedAreaOrValue = totalEstimatedAreaOrValue,
                    unitRateOrMilestoneCount = unitRateOrMilestoneCount,
                    createdAt = System.currentTimeMillis()
                )
                projectDao.insertProject(newProject)
                _uiState.update { it.copy(userMessage = "প্রজেক্ট সফলভাবে সংরক্ষিত হয়েছে!") }
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiState.update { it.copy(userMessage = "সংরক্ষণে ত্রুটি: ${e.localizedMessage}") }
            }
        }
    }

    /**
     * Insert an already constructed Project entity
     */
    fun insert(project: Project, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                projectDao.insertProject(project)
                _uiState.update { it.copy(userMessage = "প্রজেক্ট সংরক্ষিত হয়েছে") }
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiState.update { it.copy(userMessage = "ত্রুটি: ${e.localizedMessage}") }
            }
        }
    }

    /**
     * Retrieve a specific project by its ID as a Flow
     */
    fun getProjectById(id: String): Flow<Project?> {
        return projectDao.getProjectById(id)
    }

    /**
     * Select and retrieve a project into the UI state
     */
    fun selectProject(projectId: String) {
        viewModelScope.launch {
            projectDao.getProjectById(projectId).collect { project ->
                _uiState.update { it.copy(selectedProject = project) }
            }
        }
    }

    /**
     * Update an existing project in the Room database
     */
    fun updateProject(project: Project, onSuccess: (() -> Unit)? = null) {
        viewModelScope.launch {
            try {
                projectDao.updateProject(project)
                _uiState.update { it.copy(userMessage = "প্রজেক্ট তথ্য আপডেট হয়েছে") }
                onSuccess?.invoke()
            } catch (e: Exception) {
                _uiState.update { it.copy(userMessage = "আপডেটে ত্রুটি: ${e.localizedMessage}") }
            }
        }
    }

    /**
     * Update project lifecycle status (e.g., ACTIVE -> COMPLETED, PAUSED)
     */
    fun updateProjectStatus(projectId: String, newStatus: ProjectStatus) {
        viewModelScope.launch {
            try {
                val current = _uiState.value.projects.find { it.id == projectId } ?: return@launch
                val updated = current.copy(status = newStatus)
                projectDao.updateProject(updated)
                _uiState.update { it.copy(userMessage = "স্ট্যাটাস পরিবর্তিত: ${newStatus.banglaLabel}") }
            } catch (e: Exception) {
                _uiState.update { it.copy(userMessage = "ত্রুটি: ${e.localizedMessage}") }
            }
        }
    }

    /**
     * Delete a project from Room database
     */
    fun deleteProject(project: Project) {
        viewModelScope.launch {
            try {
                projectDao.deleteProject(project)
                _uiState.update { it.copy(userMessage = "প্রজেক্ট মোছা হয়েছে") }
            } catch (e: Exception) {
                _uiState.update { it.copy(userMessage = "ত্রুটি: ${e.localizedMessage}") }
            }
        }
    }

    /**
     * Filter projects by status
     */
    fun filterByStatus(status: ProjectStatus?) {
        _uiState.update { it.copy(selectedFilterStatus = status) }
    }

    fun refreshProjects() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            kotlinx.coroutines.delay(450)
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    /**
     * Factory for creating ProjectViewModel with ProjectDao injection
     */
    class Factory(private val projectDao: ProjectDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ProjectViewModel::class.java)) {
                return ProjectViewModel(projectDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
