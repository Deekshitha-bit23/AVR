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
    private var currentProjectJob: kotlinx.coroutines.Job? = null
    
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
                    
                    // Removed timeout - let it load naturally
                    projectRepository.getUserProjects(userId)
                        .catch { e ->
                            Log.e("ProjectViewModel", "❌ Error in Flow: ${e.message}", e)
                            _error.value = "Failed to load projects: ${e.message}"
                            _isLoading.value = false
                        }
                        .collect { projectList ->
                            Log.d("ProjectViewModel", "📦 Received ${projectList.size} projects for user $userId")
                            _projects.value = projectList
                            _isLoading.value = false
                        }
                } else {
                    // Load all projects for production heads using flow
                    Log.d("ProjectViewModel", "🔄 Loading all projects")
                    
                    // Removed timeout - let it load naturally
                    projectRepository.getAllProjectsFlow()
                        .catch { e ->
                            Log.e("ProjectViewModel", "❌ Error in Flow: ${e.message}", e)
                            _error.value = "Failed to load projects: ${e.message}"
                            _isLoading.value = false
                        }
                        .collect { projectList ->
                            Log.d("ProjectViewModel", "📦 Received ${projectList.size} projects")
                            _projects.value = projectList
                            _isLoading.value = false
                        }
                }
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
    
    // State for phase requests across all projects
    private val _allPhaseRequests = MutableStateFlow<List<Map<String, Any>>>(emptyList())
    val allPhaseRequests: StateFlow<List<Map<String, Any>>> = _allPhaseRequests.asStateFlow()
    
    private val _isLoadingPhaseRequests = MutableStateFlow(false)
    val isLoadingPhaseRequests: StateFlow<Boolean> = _isLoadingPhaseRequests.asStateFlow()
    
    /**
     * Load all pending phase requests across all projects for production head
     */
    fun loadAllPhaseRequests() {
        viewModelScope.launch {
            _isLoadingPhaseRequests.value = true
            try {
                Log.d("ProjectViewModel", "🔄 Loading all phase requests across all projects")
                val requests = projectRepository.getAllPendingPhaseRequestsAcrossAllProjects()
                _allPhaseRequests.value = requests
                Log.d("ProjectViewModel", "✅ Loaded ${requests.size} phase requests")
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "❌ Error loading all phase requests: ${e.message}")
                _allPhaseRequests.value = emptyList()
            } finally {
                _isLoadingPhaseRequests.value = false
            }
        }
    }
    
    /**
     * Approve a phase request
     */
    fun approvePhaseRequest(
        projectId: String,
        phaseId: String,
        requestId: String,
        extendedDate: String,
        reason: String = "Approved",
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isLoadingPhaseRequests.value = true
            try {
                Log.d("ProjectViewModel", "✅ Approving phase request: $requestId")
                Log.d("ProjectViewModel", "📅 Extended date: $extendedDate")
                Log.d("ProjectViewModel", "💬 Reason: $reason")
                
                val result = projectRepository.approvePhaseRequest(
                    projectId = projectId,
                    phaseId = phaseId,
                    requestId = requestId,
                    extendedDate = extendedDate,
                    reason = reason
                )
                if (result.isSuccess) {
                    Log.d("ProjectViewModel", "✅ Phase request approved - updating phase end date to $extendedDate")
                    Log.d("ProjectViewModel", "✅ Extended badge will now show for this phase")
                    
                    // Reload phase requests to remove approved request from list
                    loadAllPhaseRequests()
                    
                    // Reload projects to update phase end dates (so Extended badge shows)
                    loadProjects()
                    
                    onComplete(true)
                } else {
                    Log.e("ProjectViewModel", "❌ Failed to approve phase request")
                    onComplete(false)
                }
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "❌ Error approving phase request: ${e.message}")
                onComplete(false)
            } finally {
                _isLoadingPhaseRequests.value = false
            }
        }
    }
    
    /**
     * Reject a phase request
     */
    fun rejectPhaseRequest(
        projectId: String,
        phaseId: String,
        requestId: String,
        reason: String,
        onComplete: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _isLoadingPhaseRequests.value = true
            try {
                Log.d("ProjectViewModel", "❌ Rejecting phase request: $requestId")
                Log.d("ProjectViewModel", "💬 Rejection reason: $reason")
                
                val result = projectRepository.rejectPhaseRequest(
                    projectId = projectId,
                    phaseId = phaseId,
                    requestId = requestId,
                    reason = reason
                )
                if (result.isSuccess) {
                    Log.d("ProjectViewModel", "✅ Phase request rejected - user will see REJECTED status")
                    
                    // Reload phase requests to remove rejected request from list
                    loadAllPhaseRequests()
                    
                    onComplete(true)
                } else {
                    Log.e("ProjectViewModel", "❌ Failed to reject phase request")
                    onComplete(false)
                }
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "❌ Error rejecting phase request: ${e.message}")
                onComplete(false)
            } finally {
                _isLoadingPhaseRequests.value = false
            }
        }
    }
    
    // Load a single project by ID - faster than loading all projects
    fun loadProjectById(projectId: String) {
        // Cancel previous job if exists
        currentProjectJob?.cancel()
        
        currentProjectJob = viewModelScope.launch {
            Log.d("ProjectViewModel", "🚀 Loading project by ID: $projectId")
            _isLoading.value = true
            _error.value = null
            _currentProject.value = null
            
            try {
                val project = projectRepository.getProjectById(projectId)
                if (project != null) {
                    Log.d("ProjectViewModel", "✅ Found project: ${project.name}")
                    _currentProject.value = project
                    _isLoading.value = false
                } else {
                    Log.e("ProjectViewModel", "❌ Project not found: $projectId")
                    _error.value = "Project not found"
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                Log.e("ProjectViewModel", "❌ Error loading project: ${e.message}", e)
                _error.value = "Failed to load project: ${e.message}"
                _isLoading.value = false
            }
        }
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