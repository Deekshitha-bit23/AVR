package com.deeksha.avr.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deeksha.avr.model.Project
import com.deeksha.avr.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import javax.inject.Inject
import android.util.Log

@HiltViewModel
class ProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository
) : ViewModel() {
    
    private val _projects = MutableStateFlow<List<Project>>(emptyList())
    val projects: StateFlow<List<Project>> = _projects.asStateFlow()
    
    private val _currentProject = MutableStateFlow<Project?>(null)
    val currentProject: StateFlow<Project?> = _currentProject.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private var currentJob: kotlinx.coroutines.Job? = null
    
    fun loadProjects(userId: String? = null) {
        // Cancel previous job if exists
        currentJob?.cancel()
        
        currentJob = viewModelScope.launch {
            Log.d("ProjectViewModel", "🚀 Starting to load projects")
            Log.d("ProjectViewModel", "🚀 User ID: $userId")
            _isLoading.value = true
            _error.value = null
            
            try {
                if (userId != null && userId.isNotEmpty()) {
                    // Load projects for specific user using flow
                    Log.d("ProjectViewModel", "🔄 Loading projects for user: $userId")
                    
                    // Use timeout to handle cases where Flow doesn't emit
                    kotlinx.coroutines.withTimeout(10000) { // 10 second timeout
                        projectRepository.getUserProjects(userId)
                            .catch { e ->
                                Log.e("ProjectViewModel", "❌ Error in Flow: ${e.message}", e)
                                _error.value = "Failed to load projects: ${e.message}"
                                _isLoading.value = false
                            }
                            .collect { projectList ->
                                Log.d("ProjectViewModel", "📦 Received ${projectList.size} projects for user $userId")
                                projectList.forEach { project ->
                                    Log.d("ProjectViewModel", "  📋 Project: ${project.name} (ID: ${project.id})")
                                }
                                _projects.value = projectList
                                _isLoading.value = false
                            }
                    }
                } else {
                    // Load all projects for production heads using flow
                    Log.d("ProjectViewModel", "🔄 Loading all projects")
                    
                    kotlinx.coroutines.withTimeout(10000) { // 10 second timeout
                        projectRepository.getAllProjectsFlow()
                            .catch { e ->
                                Log.e("ProjectViewModel", "❌ Error in Flow: ${e.message}", e)
                                _error.value = "Failed to load projects: ${e.message}"
                                _isLoading.value = false
                            }
                            .collect { projectList ->
                                Log.d("ProjectViewModel", "📦 Received ${projectList.size} projects")
                                projectList.forEach { project ->
                                    Log.d("ProjectViewModel", "  📋 Project: ${project.name} (ID: ${project.id})")
                                }
                                _projects.value = projectList
                                _isLoading.value = false
                            }
                    }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e("ProjectViewModel", "⏱️ Timeout loading projects: ${e.message}")
                _error.value = "Request timed out. Please try again."
                _isLoading.value = false
                // Retry once after timeout
                kotlinx.coroutines.delay(1000)
                loadProjects(userId)
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "❌ Error loading projects: ${e.message}", e)
                _error.value = e.message ?: "Failed to load projects"
                _isLoading.value = false
            }
        }
    }

    
    suspend fun createProject(project: Project, customerId: String): Result<String> {
        return projectRepository.createProject(project, customerId)
    }
    
    suspend fun updateProject(projectId: String, project: Project): Result<Unit> {
        return projectRepository.updateProject(projectId, project)
    }
    
    fun clearError() {
        _error.value = null
    }

    // Assign approvers and production heads to a project
    fun assignProjectMembers(
        projectId: String,
        approverIds: List<String>,
        productionHeadIds: List<String>
    ) {
        viewModelScope.launch {
            try {
                Log.d("ProjectViewModel", "🔄 Assigning project members to project: $projectId")
                
                val result = projectRepository.updateProjectAssignments(projectId, approverIds, productionHeadIds)
                
                if (result.isSuccess) {
                    Log.d("ProjectViewModel", "✅ Successfully assigned project members")
                    // Reload projects to get updated data
                    loadProjects()
                } else {
                    Log.e("ProjectViewModel", "❌ Failed to assign project members: ${result.exceptionOrNull()?.message}")
                    _error.value = "Failed to assign project members: ${result.exceptionOrNull()?.message}"
                }
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "❌ Error assigning project members: ${e.message}")
                _error.value = "Error assigning project members: ${e.message}"
            }
        }
    }
} 