package com.deeksha.avr.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deeksha.avr.model.DepartmentBudget
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.Phase
import com.deeksha.avr.model.User
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.model.PhaseDraft
import com.deeksha.avr.repository.AuthRepository
import com.deeksha.avr.repository.ProjectRepository
import com.deeksha.avr.repository.NotificationRepository
import com.google.firebase.Timestamp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProductionHeadViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val projectRepository: ProjectRepository,
    private val notificationRepository: NotificationRepository
) : ViewModel() {
    
    // UI States
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()
    
    // User Creation States
    private val _availableUsers = MutableStateFlow<List<User>>(emptyList())
    val availableUsers: StateFlow<List<User>> = _availableUsers.asStateFlow()
    
    private val _availableApprovers = MutableStateFlow<List<User>>(emptyList())
    val availableApprovers: StateFlow<List<User>> = _availableApprovers.asStateFlow()
    
    private val _allUsersForManagement = MutableStateFlow<List<User>>(emptyList())
    val allUsersForManagement: StateFlow<List<User>> = _allUsersForManagement.asStateFlow()
    
    // Project Creation States
    private val _departmentBudgets = MutableStateFlow<List<DepartmentBudget>>(emptyList())
    val departmentBudgets: StateFlow<List<DepartmentBudget>> = _departmentBudgets.asStateFlow()
    
    private val _totalBudget = MutableStateFlow(0.0)
    val totalBudget: StateFlow<Double> = _totalBudget.asStateFlow()
    
    private val _totalAllocated = MutableStateFlow(0.0)
    val totalAllocated: StateFlow<Double> = _totalAllocated.asStateFlow()
    
    // Project Edit States
    private val _editingProject = MutableStateFlow<Project?>(null)
    val editingProject: StateFlow<Project?> = _editingProject.asStateFlow()
    
    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()
    
    // Review Project Data
    var projectIdForResubmission: String? = null // For resubmitting REVIEW REJECTED projects
    
    data class ReviewProjectData(
        val projectName: String = "",
        val description: String = "",
        val client: String = "",
        val location: String = "",
        val currency: String = "",
        val plannedStartDate: java.util.Date? = null,
        val handoverDate: java.util.Date? = null,
        val maintenanceDate: java.util.Date? = null,
        val phases: List<PhaseDraft> = emptyList(),
        val approver: User? = null,
        val teamMembers: List<User> = emptyList()
    )
    
    private val _reviewData = MutableStateFlow(ReviewProjectData())
    val reviewData: StateFlow<ReviewProjectData> = _reviewData.asStateFlow()
    
    // All existing phases from all projects (for duplicate checking)
    private val _allExistingPhases = MutableStateFlow<List<Phase>>(emptyList())
    val allExistingPhases: StateFlow<List<Phase>> = _allExistingPhases.asStateFlow()
    
    fun setReviewData(
        projectName: String,
        description: String,
        client: String,
        location: String,
        currency: String,
        plannedStartDate: java.util.Date?,
        handoverDate: java.util.Date?,
        maintenanceDate: java.util.Date?,
        phases: List<PhaseDraft>,
        approver: User?,
        teamMembers: List<User>
    ) {
        // Deep copy phases to ensure departments are preserved
        val phasesCopy = phases.map { phase ->
            PhaseDraft(
                phaseName = phase.phaseName,
                start = phase.start,
                end = phase.end,
                departments = phase.departments.toMutableList(), // Ensure departments are copied
                categories = phase.categories.toMutableList()
            )
        }
        
        // Reduced excessive logging for better performance
        
        _reviewData.value = ReviewProjectData(
            projectName = projectName,
            description = description,
            client = client,
            location = location,
            currency = currency,
            plannedStartDate = plannedStartDate,
            handoverDate = handoverDate,
            maintenanceDate = maintenanceDate,
            phases = phasesCopy, // Use copied phases
            approver = approver,
            teamMembers = teamMembers
        )
        
        android.util.Log.d("ProductionHeadViewModel", "✅ Review data set successfully")
    }
    
    init {
        loadUsers(showLoading = false) // Load users in background without showing loading
        // Removed loadAllExistingPhases() from init - it will be loaded on-demand when needed
        // This significantly improves initial load time
    }
    
    // Load all existing phases from all projects for duplicate checking - optimized
    fun loadAllExistingPhases() {
        viewModelScope.launch {
            try {
                // Get current user's customer ID (their UID)
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                val currentCustomerId = firebaseUser?.uid
                
                if (currentCustomerId == null) {
                    android.util.Log.e("ProductionHeadViewModel", "❌ No current user found for loading phases")
                    _allExistingPhases.value = emptyList()
                    return@launch
                }
                
                // Get all projects for this customer
                val allProjects = projectRepository.getAllProjects()
                
                // Load phases from all projects concurrently for better performance
                val allPhases = mutableListOf<Phase>()
                allProjects.forEach { project ->
                    try {
                        val phases = projectRepository.getPhasesForProject(project.id ?: "")
                        allPhases.addAll(phases)
                    } catch (e: Exception) {
                        android.util.Log.e("ProductionHeadViewModel", "Error loading phases for project ${project.id}")
                    }
                }
                
                _allExistingPhases.value = allPhases
                android.util.Log.d("ProductionHeadViewModel", "✅ Loaded ${allPhases.size} phases from ${allProjects.size} projects")
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error loading all existing phases: ${e.message}", e)
                _allExistingPhases.value = emptyList()
            }
        }
    }
    
    fun loadUsers(showLoading: Boolean = false) {
        viewModelScope.launch {
            if (showLoading) {
                _isLoading.value = true
            }
            try {
                // Get current user's customer ID (their UID)
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                val currentCustomerId = firebaseUser?.uid
                
                if (currentCustomerId == null) {
                    android.util.Log.e("ProductionHeadViewModel", "❌ No current user found")
                    _availableUsers.value = emptyList()
                    _availableApprovers.value = emptyList()
                    _allUsersForManagement.value = emptyList()
                    _isLoading.value = false
                    return@launch
                }
                
                android.util.Log.d("ProductionHeadViewModel", "🔄 Loading users for customer: $currentCustomerId")
                val users = authRepository.getAllUsers()
                android.util.Log.d("ProductionHeadViewModel", "📊 Found ${users.size} total users")
                
                // Filter users by current customer ID - only show users/approvers belonging to this customer
                val customerUsers = users.filter { user ->
                    user.customerId == currentCustomerId || (user.customerId == null && user.uid == currentCustomerId)
                }
                android.util.Log.d("ProductionHeadViewModel", "📋 Filtered to ${customerUsers.size} users for customer: $currentCustomerId")
                
                // Only expose ACTIVE users to the UI for selection
                val regularUsers = customerUsers.filter { it.role == UserRole.USER && (it.isActive == true || it.isActive) }
                val approvers = customerUsers.filter { it.role == UserRole.APPROVER && (it.isActive == true || it.isActive) }
                
                android.util.Log.d("ProductionHeadViewModel", "👥 Regular users: ${regularUsers.size}")
                android.util.Log.d("ProductionHeadViewModel", "✅ Approvers: ${approvers.size}")
                
                regularUsers.forEach { user ->
                    android.util.Log.d("ProductionHeadViewModel", "  👤 User: ${user.name} (${user.uid}) - customerId: ${user.customerId}")
                }
                
                approvers.forEach { approver ->
                    android.util.Log.d("ProductionHeadViewModel", "  ✅ Approver: ${approver.name} (${approver.uid}) - customerId: ${approver.customerId}")
                }
                
                _availableUsers.value = regularUsers
                _availableApprovers.value = approvers
                
                // Also store ALL users (including disabled) for the management screen
                val allRegularUsers = customerUsers.filter { it.role == UserRole.USER }
                val allApprovers = customerUsers.filter { it.role == UserRole.APPROVER }
                _allUsersForManagement.value = allRegularUsers + allApprovers
                
                android.util.Log.d("ProductionHeadViewModel", "✅ Successfully loaded users")
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error loading users: ${e.message}", e)
                _error.value = "Failed to load users: ${e.message}"
            } finally {
                if (showLoading) {
                    _isLoading.value = false
                }
            }
        }
    }
    
    fun updateUserActiveStatus(phoneNumber: String, isActive: Boolean) {
        viewModelScope.launch {
            // Update local state immediately without showing loading
            try {
                android.util.Log.d("ProductionHeadViewModel", "🔄 Updating user active status: $phoneNumber to $isActive")
                
                // Get user's UID before updating
                val userToUpdate = _allUsersForManagement.value.find { it.phone == phoneNumber }
                val userId = userToUpdate?.uid ?: ""
                
                // Update the user in ALL lists immediately
                val updatedUsers = _availableUsers.value.map { user ->
                    if (user.phone == phoneNumber) user.copy(isActive = isActive) else user
                }
                val updatedApprovers = _availableApprovers.value.map { user ->
                    if (user.phone == phoneNumber) user.copy(isActive = isActive) else user
                }
                val updatedAllUsers = _allUsersForManagement.value.map { user ->
                    if (user.phone == phoneNumber) user.copy(isActive = isActive) else user
                }
                
                _availableUsers.value = updatedUsers
                _availableApprovers.value = updatedApprovers
                _allUsersForManagement.value = updatedAllUsers
                
                // Update Firebase in the background
                val result = authRepository.updateUserActiveStatus(phoneNumber, isActive)
                if (result.isSuccess) {
                    android.util.Log.d("ProductionHeadViewModel", "✅ User active status updated successfully in Firebase")
                    
                    // If disabling the user, remove them from all projects
                    if (!isActive && userId.isNotEmpty()) {
                        android.util.Log.d("ProductionHeadViewModel", "🔄 Removing user from all projects")
                        val removeResult = projectRepository.removeUserFromAllProjects(userId)
                        if (removeResult.isSuccess) {
                            val removedCount = removeResult.getOrNull() ?: 0
                            android.util.Log.d("ProductionHeadViewModel", "✅ Successfully removed user from $removedCount project(s)")
                        } else {
                            android.util.Log.e("ProductionHeadViewModel", "❌ Failed to remove user from projects")
                        }
                    }
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to update user status"
                    android.util.Log.e("ProductionHeadViewModel", "❌ User active status update failed: $errorMsg")
                    
                    // Revert the local changes on error
                    loadUsers()
                    _error.value = errorMsg
                }
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error updating user active status: ${e.message}", e)
                // Revert the local changes on error
                loadUsers()
                _error.value = "Error updating user status: ${e.message}"
            }
        }
    }
    
    fun createUser(phoneNumber: String, fullName: String, role: UserRole) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                // Get current user's customer ID (their UID)
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                val currentCustomerId = firebaseUser?.uid
                
                if (currentCustomerId == null) {
                    _error.value = "User not authenticated. Please sign in again."
                    _isLoading.value = false
                    return@launch
                }
                
                val user = User(
                    uid = "", // Will be set by Firebase
                    phone = phoneNumber.replace("+91", "").trim(),
                    name = fullName,
                    role = role,
                    email = "",
                    createdAt = System.currentTimeMillis(),
                    isActive = true,
                    customerId = currentCustomerId // Associate user with current customer
                )
                
                val result = authRepository.createUserByAdmin(user, currentCustomerId)
                if (result.isSuccess) {
                    _successMessage.value = "User created successfully!"
                    loadUsers() // Refresh user list
                } else {
                    _error.value = result.exceptionOrNull()?.message ?: "Failed to create user"
                }
            } catch (e: Exception) {
                _error.value = "Error creating user: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun createProject(
        projectName: String,
        description: String,
        client: String,
        location: String,
        currency: String,
        startDate: Timestamp,
        endDate: Timestamp?,
        handoverDate: String? = null,
        maintenanceDate: String? = null,
        totalBudget: Double,
        managerId: String,
        teamMemberIds: List<String>,
        departmentBudgets: List<DepartmentBudget>,
        categories: List<String> = emptyList(),
        phases: List<Phase> = emptyList()
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                android.util.Log.d("ProductionHeadViewModel", "🚀 Creating project: $projectName with ${teamMemberIds.size} members")
                
                // Validate inputs
                if (projectName.isBlank()) {
                    throw Exception("Project name cannot be empty")
                }
                
                if (managerId.isBlank()) {
                    throw Exception("Manager ID cannot be empty")
                }
                
                if (teamMemberIds.isEmpty()) {
                    throw Exception("At least one team member must be selected")
                }
                
                val budgetMap = departmentBudgets.associate { 
                    it.departmentName to it.allocatedBudget 
                }
                
                // Get current user to get UID for customer lookup
                val currentUser = authRepository.getCurrentUserFromFirebase()
                if (currentUser == null) {
                    throw Exception("User not authenticated. Please sign in again.")
                }
                
                // Get Firebase Auth current user to get UID
                val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                if (firebaseUser == null || firebaseUser.uid.isBlank()) {
                    throw Exception("Firebase user not authenticated")
                }
                
                // Use current user's UID as customerId (as per user requirement)
                val customerId = firebaseUser.uid
                android.util.Log.d("ProductionHeadViewModel", "✅ Using customer ID (current user UID): $customerId")
                
                // Ensure customer document exists with this UID
                val userEmail = if (currentUser.email.isNotBlank()) {
                    currentUser.email
                } else if (currentUser.phone.isNotBlank()) {
                    "${currentUser.phone}@avr.local"
                } else {
                    "user@avr.local"
                }
                
                // Create or update customer document with UID as document ID
                val customerResult = projectRepository.getOrCreateCustomerWithUid(
                    uid = customerId,
                    email = userEmail,
                    name = currentUser.name.ifBlank { "User ${currentUser.phone}" },
                    phoneNumber = currentUser.phone
                )
                
                if (customerResult.isFailure) {
                    android.util.Log.w("ProductionHeadViewModel", "⚠️ Customer creation failed: ${customerResult.exceptionOrNull()?.message}, but continuing with UID")
                } else {
                    android.util.Log.d("ProductionHeadViewModel", "✅ Customer document ensured with UID: $customerId")
                }
                
                // Format dates as "dd/MM/yyyy" strings to match iOS model
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                val startDateString = startDate?.toDate()?.let { dateFormatter.format(it) }
                val endDateString = endDate?.toDate()?.let { dateFormatter.format(it) }
                
                // Create project matching iOS model structure
                val project = Project(
                    id = null, // Will be generated by Firestore
                    name = projectName,
                    description = description,
                    client = client,
                    location = location,
                    currency = currency,
                    budget = totalBudget,
                    status = "IN REVIEW", // Projects start as IN REVIEW when created, awaiting approver approval
                    startDate = startDateString,
                    endDate = endDateString,
                    handoverDate = handoverDate,
                    maintenanceDate = maintenanceDate,
                    teamMembers = teamMemberIds,
                    managerIds = listOf(managerId), // Convert single managerId to list
                    tempApproverID = null,
                    Allow_Template_Overrides = null,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                
                android.util.Log.d("ProductionHeadViewModel", "📦 Project object created, sending to repository")
                
                val result = projectRepository.createProject(project, customerId)
                if (result.isSuccess) {
                    val createdProjectId = result.getOrNull()
                    android.util.Log.d("ProductionHeadViewModel", "✅ Project created successfully with ID: $createdProjectId")
                    
                    // Create project object with the generated ID for notifications
                    val projectWithId = project.copy(id = createdProjectId)
                    
                    // Save phases if provided
                    if (!phases.isNullOrEmpty() && !createdProjectId.isNullOrEmpty()) {
                        android.util.Log.d("ProductionHeadViewModel", "📋 Saving ${phases.size} phases to project: $createdProjectId")
                        phases.forEachIndexed { idx, phase ->
                            val phaseBudget = phase.departments.values.sum()
                            android.util.Log.d("ProductionHeadViewModel", "  Phase ${idx + 1}: ${phase.phaseName} (Budget: $phaseBudget)")
                            phase.departments.forEach { (dept, budget) ->
                                android.util.Log.d("ProductionHeadViewModel", "    - $dept: $budget")
                            }
                        }
                        
                        val phaseResult = projectRepository.addPhasesToProject(customerId, createdProjectId, phases)
                        if (phaseResult.isSuccess) {
                            android.util.Log.d("ProductionHeadViewModel", "✅ Successfully saved ${phases.size} phases")
                        } else {
                            android.util.Log.e("ProductionHeadViewModel", "❌ Failed to add phases: ${phaseResult.exceptionOrNull()?.message}")
                            _error.value = "Project created but failed to save phases: ${phaseResult.exceptionOrNull()?.message}"
                        }
                    } else {
                        android.util.Log.w("ProductionHeadViewModel", "⚠️ No phases to save or project ID is null")
                    }
                    
                    // Send notifications to approvers about the new project
                    if (createdProjectId != null) {
                        sendNewProjectNotifications(projectWithId, managerId, teamMemberIds)
                    }
                    
                    // Reload all existing phases to include the newly created project's phases
                    loadAllExistingPhases()
                    
                    _successMessage.value = "Project created successfully!"
                    clearProjectForm()
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to create project"
                    android.util.Log.e("ProductionHeadViewModel", "❌ Project creation failed: $errorMsg")
                    _error.value = errorMsg
                }
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error creating project: ${e.message}", e)
                _error.value = "Error creating project: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun addDepartmentBudget(departmentName: String, budget: Double) {
        val currentList = _departmentBudgets.value.toMutableList()
        
        // Check if department already exists
        val existingIndex = currentList.indexOfFirst { it.departmentName == departmentName }
        if (existingIndex >= 0) {
            currentList[existingIndex] = DepartmentBudget(departmentName, budget)
        } else {
            currentList.add(DepartmentBudget(departmentName, budget))
        }
        
        _departmentBudgets.value = currentList
        calculateTotalAllocated()
    }
    
    fun removeDepartmentBudget(departmentName: String) {
        val currentList = _departmentBudgets.value.toMutableList()
        currentList.removeAll { it.departmentName == departmentName }
        _departmentBudgets.value = currentList
        calculateTotalAllocated()
    }
    
    fun updateTotalBudget(budget: Double) {
        _totalBudget.value = budget
    }
    
    private fun calculateTotalAllocated() {
        val total = _departmentBudgets.value.sumOf { it.allocatedBudget }
        _totalAllocated.value = total
    }
    
    private fun generateProjectCode(projectName: String): String {
        val words = projectName.split(" ")
        return if (words.size >= 2) {
            "${words[0].take(2).uppercase()}${words[1].take(1).uppercase()}"
        } else {
            projectName.take(3).uppercase()
        }
    }
    
    private fun clearProjectForm() {
        _departmentBudgets.value = emptyList()
        _totalBudget.value = 0.0
        _totalAllocated.value = 0.0
    }
    
    fun clearError() {
        _error.value = null
    }
    
    fun clearSuccessMessage() {
        _successMessage.value = null
    }
    
    fun refreshUsers() {
        loadUsers()
    }
    
    // Preload project data instantly (for smooth navigation)
    fun preloadProjectForEdit(project: Project) {
        _editingProject.value = project
        _isEditMode.value = true
        
        // Load project data into form
        _totalBudget.value = project.budget
        
        // Convert department budgets map to list
        val deptBudgets = project.departmentBudgets?.map { (dept, budget) ->
            DepartmentBudget(dept, budget)
        } ?: emptyList()
        _departmentBudgets.value = deptBudgets
        calculateTotalAllocated()
        
        android.util.Log.d("ProductionHeadViewModel", "✅ Preloaded project for editing: ${project.name}")
    }
    
    // Project Edit Methods
    fun loadProjectForEdit(projectId: String) {
        // If project is already loaded and matches, don't reload
        if (_editingProject.value?.id == projectId) {
            android.util.Log.d("ProductionHeadViewModel", "✅ Project already loaded, skipping reload")
            return
        }
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val project = projectRepository.getProjectById(projectId)
                if (project != null) {
                    _editingProject.value = project
                    _isEditMode.value = true
                    
                    // Load project data into form
                    _totalBudget.value = project.budget
                    
                    // Convert department budgets map to list
                    val deptBudgets = project.departmentBudgets?.map { (dept, budget) ->
                        DepartmentBudget(dept, budget)
                    } ?: emptyList()
                    _departmentBudgets.value = deptBudgets
                    calculateTotalAllocated()
                    
                    android.util.Log.d("ProductionHeadViewModel", "✅ Loaded project for editing: ${project.name}")
                } else {
                    _error.value = "Project not found"
                }
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error loading project for edit: ${e.message}")
                _error.value = "Error loading project: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // Get phases for a project (for resubmission)
    suspend fun getPhasesForProject(projectId: String): List<Phase> {
        return try {
            projectRepository.getPhasesForProject(projectId)
        } catch (e: Exception) {
            android.util.Log.e("ProductionHeadViewModel", "❌ Error getting phases: ${e.message}")
            emptyList()
        }
    }
    
    fun updateProject(
        projectId: String,
        projectName: String,
        description: String,
        client: String,
        location: String,
        currency: String,
        startDate: Timestamp,
        endDate: Timestamp?,
        handoverDate: String? = null,
        maintenanceDate: String? = null,
        totalBudget: Double,
        managerId: String,
        teamMemberIds: List<String>,
        departmentBudgets: List<DepartmentBudget>,
        categories: List<String> = emptyList(),
        phases: List<Phase> = emptyList(),
        status: String? = null,
        isSuspended: Boolean? = null,
        suspensionDate: String? = null,
        suspensionReason: String? = null
    ) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                android.util.Log.d("ProductionHeadViewModel", "🔄 Updating project: $projectName")
                
                // Store original project data for comparison
                val originalProject = _editingProject.value
                
                // Validate inputs
                if (projectName.isBlank()) {
                    throw Exception("Project name cannot be empty")
                }
                
                if (managerId.isBlank()) {
                    throw Exception("Manager ID cannot be empty")
                }
                
                if (teamMemberIds.isEmpty()) {
                    throw Exception("At least one team member must be selected")
                }
                
                val budgetMap = departmentBudgets.associate { 
                    it.departmentName to it.allocatedBudget 
                }
                
                // Format dates as "dd/MM/yyyy" strings to match iOS model
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                var startDateString = startDate?.toDate()?.let { dateFormatter.format(it) }
                val endDateString = endDate?.toDate()?.let { dateFormatter.format(it) }
                
                // Get today's date for comparison
                val today = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.time
                val todayString = dateFormatter.format(today)
                
                // Initialize date variables - will be updated based on finalStatus
                var finalHandoverDate = handoverDate
                var finalMaintenanceDate = maintenanceDate
                
                // Ensure createdAt is non-null Timestamp
                val createdAt = _editingProject.value?.createdAt ?: Timestamp.now()
                
                // Determine final status based on suspension logic
                val finalStatus = when {
                    status == "REVIEW REJECTED" -> "IN REVIEW"
                    isSuspended == true && suspensionDate != null && suspensionReason != null -> {
                        // Check if suspension date has passed
                        try {
                            val suspensionDateParsed = dateFormatter.parse(suspensionDate)
                            val today = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            
                            val suspensionDateAtMidnight = java.util.Calendar.getInstance().apply {
                                time = suspensionDateParsed
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            
                            // If suspension date has passed, set to ACTIVE and clear suspension
                            if (today.time > suspensionDateAtMidnight.time) {
                                "ACTIVE"
                            } else {
                                "SUSPENDED"
                            }
                        } catch (e: Exception) {
                            "SUSPENDED" // Default to SUSPENDED if date parsing fails
                        }
                    }
                    isSuspended == false -> {
                        // If suspension is disabled, restore to previous status or ACTIVE
                        val previousStatus = _editingProject.value?.status
                        if (previousStatus == "SUSPENDED") {
                            status ?: "ACTIVE"
                        } else {
                            status ?: previousStatus ?: "DRAFT"
                        }
                    }
                    else -> status ?: _editingProject.value?.status ?: "DRAFT"
                }
                
                // Clear suspension data if suspension is disabled or date has passed
                val finalIsSuspended = if (isSuspended == true && suspensionDate != null && suspensionReason != null) {
                    try {
                        val suspensionDateParsed = dateFormatter.parse(suspensionDate)
                        val today = java.util.Calendar.getInstance().apply {
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        val suspensionDateAtMidnight = java.util.Calendar.getInstance().apply {
                            time = suspensionDateParsed
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        today.time <= suspensionDateAtMidnight.time
                    } catch (e: Exception) {
                        true
                    }
                } else {
                    false
                }
                
                val finalSuspensionDate = if (finalIsSuspended) suspensionDate else null
                val finalSuspensionReason = if (finalIsSuspended) suspensionReason else null
                
                // Handle date updates based on final status change (only if not SUSPENDED)
                // Note: Dates should already be updated in the UI, but this serves as a backup
                val originalProjectStatus = originalProject?.status
                val statusChanged = originalProjectStatus != null && originalProjectStatus != finalStatus
                
                if (finalStatus.uppercase() != "SUSPENDED" && statusChanged) {
                    when (finalStatus.uppercase()) {
                        "ACTIVE" -> {
                            // If plannedDate (startDate) > current date, set plannedDate = current date
                            if (startDateString != null) {
                                try {
                                    val startDateParsed = dateFormatter.parse(startDateString)
                                    val startDateAtMidnight = java.util.Calendar.getInstance().apply {
                                        time = startDateParsed
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    if (startDateParsed != null && startDateAtMidnight.after(today)) {
                                        startDateString = todayString
                                        android.util.Log.d("ProductionHeadViewModel", "📅 Updated plannedDate to current date for ACTIVE status: $todayString")
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("ProductionHeadViewModel", "❌ Error parsing startDate: ${e.message}", e)
                                }
                            }
                        }
                        "MAINTENANCE" -> {
                            // If handoverDate > current date, set handoverDate = current date
                            if (finalHandoverDate != null && !finalHandoverDate.isNullOrBlank()) {
                                try {
                                    val handoverDateParsed = dateFormatter.parse(finalHandoverDate)
                                    val handoverDateAtMidnight = java.util.Calendar.getInstance().apply {
                                        time = handoverDateParsed
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    if (handoverDateParsed != null && handoverDateAtMidnight.after(today)) {
                                        finalHandoverDate = todayString
                                        android.util.Log.d("ProductionHeadViewModel", "📅 Updated handoverDate to current date for MAINTENANCE status: $todayString")
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("ProductionHeadViewModel", "❌ Error parsing handoverDate: ${e.message}", e)
                                }
                            }
                        }
                        "COMPLETED" -> {
                            // If handoverDate > current date, set handoverDate = current date
                            if (finalHandoverDate != null && !finalHandoverDate.isNullOrBlank()) {
                                try {
                                    val handoverDateParsed = dateFormatter.parse(finalHandoverDate)
                                    val handoverDateAtMidnight = java.util.Calendar.getInstance().apply {
                                        time = handoverDateParsed
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    if (handoverDateParsed != null && handoverDateAtMidnight.after(today)) {
                                        finalHandoverDate = todayString
                                        android.util.Log.d("ProductionHeadViewModel", "📅 Updated handoverDate to current date for COMPLETED status: $todayString")
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("ProductionHeadViewModel", "❌ Error parsing handoverDate: ${e.message}", e)
                                }
                            }
                            
                            // If maintenanceDate > current date, set maintenanceDate = current date
                            if (finalMaintenanceDate != null && !finalMaintenanceDate.isNullOrBlank()) {
                                try {
                                    val maintenanceDateParsed = dateFormatter.parse(finalMaintenanceDate)
                                    val maintenanceDateAtMidnight = java.util.Calendar.getInstance().apply {
                                        time = maintenanceDateParsed
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    if (maintenanceDateParsed != null && maintenanceDateAtMidnight.after(today)) {
                                        finalMaintenanceDate = todayString
                                        android.util.Log.d("ProductionHeadViewModel", "📅 Updated maintenanceDate to current date for COMPLETED status: $todayString")
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("ProductionHeadViewModel", "❌ Error parsing maintenanceDate: ${e.message}", e)
                                }
                            }
                        }
                    }
                }
                
                android.util.Log.d("ProductionHeadViewModel", "📦 Suspension logic: isSuspended=$isSuspended, finalIsSuspended=$finalIsSuspended, finalStatus=$finalStatus")
                
                val updatedProject = Project(
                    id = projectId,
                    name = projectName,
                    description = description,
                    client = client,
                    location = location,
                    currency = currency,
                    budget = totalBudget,
                    status = finalStatus,
                    startDate = startDateString,
                    endDate = endDateString,
                    handoverDate = finalHandoverDate,
                    maintenanceDate = finalMaintenanceDate,
                    teamMembers = teamMemberIds,
                    managerIds = if (managerId.isNotEmpty()) listOf(managerId) else (_editingProject.value?.managerIds ?: emptyList()),
                    tempApproverID = _editingProject.value?.tempApproverID,
                    Allow_Template_Overrides = _editingProject.value?.Allow_Template_Overrides,
                    createdAt = createdAt,
                    updatedAt = Timestamp.now(),
                    // Legacy fields for backward compatibility
                    spent = _editingProject.value?.spent ?: 0.0,
                    managerId = managerId,
                    approverIds = _editingProject.value?.approverIds,
                    productionHeadIds = _editingProject.value?.productionHeadIds,
                    code = _editingProject.value?.code ?: generateProjectCode(projectName),
                    departmentBudgets = budgetMap,
                    categories = categories,
                    rejectionReason = if (finalStatus == "IN REVIEW") null else _editingProject.value?.rejectionReason, // Clear rejection reason when resubmitting
                    // Suspension fields
                    isSuspended = if (finalIsSuspended) true else null,
                    suspensionDate = finalSuspensionDate,
                    suspensionReason = finalSuspensionReason
                )
                
                android.util.Log.d("ProductionHeadViewModel", "📦 Updated project object created, sending to repository")
                
                val result = projectRepository.updateProject(projectId, updatedProject)
                if (result.isSuccess) {
                    android.util.Log.d("ProductionHeadViewModel", "✅ Project updated successfully")
                    
                    // Send notifications for project changes
                    if (originalProject != null) {
                        sendProjectChangeNotifications(originalProject, updatedProject)
                    }
                    
                    // Reload the project to get updated data from backend
                    val reloadedProject = projectRepository.getProjectById(projectId)
                    if (reloadedProject != null) {
                        _editingProject.value = reloadedProject
                        android.util.Log.d("ProductionHeadViewModel", "🔄 Reloaded project after update - status: ${reloadedProject.status}, startDate: ${reloadedProject.startDate}, handoverDate: ${reloadedProject.handoverDate}, maintenanceDate: ${reloadedProject.maintenanceDate}, isSuspended: ${reloadedProject.isSuspended}, suspensionDate: ${reloadedProject.suspensionDate}, suspensionReason: ${reloadedProject.suspensionReason}")
                    }
                    
                    _successMessage.value = "Project updated successfully!"
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to update project"
                    android.util.Log.e("ProductionHeadViewModel", "❌ Project update failed: $errorMsg")
                    _error.value = errorMsg
                }
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error updating project: ${e.message}", e)
                _error.value = "Error updating project: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    fun updateProjectStatus(projectId: String, newStatus: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                android.util.Log.d("ProductionHeadViewModel", "🔄 Updating project status: $projectId to $newStatus")
                
                val result = projectRepository.updateProjectStatus(projectId, newStatus)
                if (result.isSuccess) {
                    android.util.Log.d("ProductionHeadViewModel", "✅ Project status updated successfully")
                    
                    // Send status change notifications
                    sendProjectStatusChangeNotifications(projectId, newStatus)
                    
                    _successMessage.value = "Project status updated to $newStatus!"
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to update project status"
                    android.util.Log.e("ProductionHeadViewModel", "❌ Project status update failed: $errorMsg")
                    _error.value = errorMsg
                }
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error updating project status: ${e.message}", e)
                _error.value = "Error updating project status: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    private fun sendProjectStatusChangeNotifications(projectId: String, newStatus: String) {
        viewModelScope.launch {
            try {
                // Get project details
                val project = projectRepository.getProjectById(projectId)
                if (project == null) {
                    android.util.Log.e("ProductionHeadViewModel", "❌ Project not found for status notifications: $projectId")
                    return@launch
                }
                
                // Get all users to determine their roles
                val allUsers = authRepository.getAllUsers()
                val currentUser = authRepository.getCurrentUser()
                val changedBy = currentUser?.name ?: "Production Head"
                
                val statusMessage = when (newStatus.uppercase()) {
                    "ACTIVE" -> "Project has been activated"
                    "PAUSED" -> "Project has been paused"
                    "COMPLETED" -> "Project has been marked as completed"
                    "CANCELLED" -> "Project has been cancelled"
                    else -> "Project status changed to $newStatus"
                }
                
                // Send notification to manager (approver)
                val managerId = project.managerId ?: project.managerIds.firstOrNull()
                val manager = managerId?.let { id -> allUsers.find { it.phone == id } }
                if (manager != null && managerId != null) {
                    notificationRepository.createProjectChangeNotification(
                        recipientId = manager.phone,
                        recipientRole = manager.role.name,
                        projectId = project.id ?: "",
                        projectName = project.name,
                        changeDescription = statusMessage,
                        changedBy = changedBy
                    )
                }
                
                // Send notifications to approvers (use managerIds from new model or approverIds from legacy)
                val approverIds = project.approverIds ?: project.managerIds
                approverIds.forEach { approverId ->
                    val approver = allUsers.find { it.phone == approverId }
                    if (approver != null) {
                        notificationRepository.createProjectChangeNotification(
                            recipientId = approverId,
                            recipientRole = approver.role.name,
                            projectId = project.id ?: "",
                            projectName = project.name,
                            changeDescription = statusMessage,
                            changedBy = changedBy
                        )
                    }
                }
                
                // Send notifications to team members
                project.teamMembers.forEach { memberId ->
                    val member = allUsers.find { it.phone == memberId }
                    if (member != null) {
                        notificationRepository.createProjectChangeNotification(
                            recipientId = memberId,
                            recipientRole = member.role.name,
                            projectId = project.id ?: "",
                            projectName = project.name,
                            changeDescription = statusMessage,
                            changedBy = changedBy
                        )
                    }
                }
                
                android.util.Log.d("ProductionHeadViewModel", "✅ Sent status change notifications for project: ${project.name}")
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error sending status change notifications: ${e.message}")
            }
        }
    }



    private fun sendNewProjectNotifications(
        project: Project,
        managerId: String,
        teamMemberIds: List<String>
    ) {
        viewModelScope.launch {
            try {
                // Get all users to determine their roles
                val allUsers = authRepository.getAllUsers()
                
                // Send notification to manager (approver)
                val manager = allUsers.find { it.phone == managerId }
                if (manager != null) {
                    notificationRepository.createNewProjectNotification(
                        recipientId = managerId,
                        recipientRole = manager.role.name,
                        projectId = project.id ?: "",
                        projectName = project.name,
                        assignedRole = "Project Manager"
                    )
                }
                
                // Send notifications to team members
                teamMemberIds.forEach { memberId ->
                    val member = allUsers.find { it.phone == memberId }
                    if (member != null) {
                        notificationRepository.createNewProjectNotification(
                            recipientId = memberId,
                            recipientRole = member.role.name,
                            projectId = project.id ?: "",
                            projectName = project.name,
                            assignedRole = "Team Member"
                        )
                    }
                }
                
                // Send notifications to approvers (managers)
                project.managerIds.forEach { approverId ->
                    val approver = allUsers.find { it.phone == approverId }
                    if (approver != null) {
                        notificationRepository.createNewProjectNotification(
                            recipientId = approverId,
                            recipientRole = approver.role.name,
                            projectId = project.id ?: "",
                            projectName = project.name,
                            assignedRole = "Approver"
                        )
                    }
                }
                
                android.util.Log.d("ProductionHeadViewModel", "✅ Sent new project notifications for project: ${project.name}")
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error sending new project notifications: ${e.message}")
            }
        }
    }

    private fun sendProjectChangeNotifications(originalProject: Project, updatedProject: Project) {
        viewModelScope.launch {
            try {
                // Get all users to determine their roles
                val allUsers = authRepository.getAllUsers()
                
                // Detect what changes were made
                val changes = mutableListOf<String>()
                
                if (originalProject.name != updatedProject.name) {
                    changes.add("Project name changed from '${originalProject.name}' to '${updatedProject.name}'")
                }
                
                if (originalProject.description != updatedProject.description) {
                    changes.add("Project description updated")
                }
                
                if (originalProject.budget != updatedProject.budget) {
                    changes.add("Budget changed from ₹${originalProject.budget} to ₹${updatedProject.budget}")
                }
                
                if (originalProject.startDate != updatedProject.startDate) {
                    changes.add("Start date updated")
                }
                
                if (originalProject.endDate != updatedProject.endDate) {
                    changes.add("End date updated")
                }
                
                if (originalProject.managerId != updatedProject.managerId) {
                    changes.add("Project manager changed")
                }
                
                if (originalProject.teamMembers != updatedProject.teamMembers) {
                    changes.add("Team members updated")
                }
                
                if (originalProject.departmentBudgets != updatedProject.departmentBudgets) {
                    changes.add("Department budgets updated")
                }
                
                if (originalProject.categories != updatedProject.categories) {
                    changes.add("Project categories updated")
                }
                
                // If no changes detected, don't send notifications
                if (changes.isEmpty()) {
                    android.util.Log.d("ProductionHeadViewModel", "ℹ️ No significant changes detected, skipping notifications")
                    return@launch
                }
                
                val changeDescription = changes.joinToString(". ")
                val currentUser = authRepository.getCurrentUser()
                val changedBy = currentUser?.name ?: "Production Head"
                
                // Send notification to manager (approver)
                val managerId = updatedProject.managerId ?: updatedProject.managerIds.firstOrNull()
                val manager = managerId?.let { id -> allUsers.find { it.phone == id } }
                if (manager != null && managerId != null) {
                    notificationRepository.createProjectChangeNotification(
                        recipientId = manager.phone,
                        recipientRole = manager.role.name,
                        projectId = updatedProject.id ?: "",
                        projectName = updatedProject.name,
                        changeDescription = changeDescription,
                        changedBy = changedBy
                    )
                }
                
                // Send notifications to approvers
                val approverIds = updatedProject.approverIds ?: updatedProject.managerIds
                approverIds.forEach { approverId ->
                    val approver = allUsers.find { it.phone == approverId }
                    if (approver != null) {
                        notificationRepository.createProjectChangeNotification(
                            recipientId = approverId,
                            recipientRole = approver.role.name,
                            projectId = updatedProject.id ?: "",
                            projectName = updatedProject.name,
                            changeDescription = changeDescription,
                            changedBy = changedBy
                        )
                    }
                }
                
                // Send notifications to team members
                updatedProject.teamMembers.forEach { memberId ->
                    val member = allUsers.find { it.phone == memberId }
                    if (member != null) {
                        notificationRepository.createProjectChangeNotification(
                            recipientId = memberId,
                            recipientRole = member.role.name,
                            projectId = updatedProject.id ?: "",
                            projectName = updatedProject.name,
                            changeDescription = changeDescription,
                            changedBy = changedBy
                        )
                    }
                }
                
                // Send special budget change notifications to approvers if budget was modified
                if (originalProject.budget != updatedProject.budget) {
                    sendBudgetChangeNotifications(updatedProject, originalProject.budget, updatedProject.budget, changedBy)
                }
                
                android.util.Log.d("ProductionHeadViewModel", "✅ Sent change notifications for project: ${updatedProject.name}")
                android.util.Log.d("ProductionHeadViewModel", "📝 Changes detected: $changeDescription")
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error sending change notifications: ${e.message}")
            }
        }
    }
    
    private fun sendBudgetChangeNotifications(
        project: Project,
        oldBudget: Double,
        newBudget: Double,
        changedBy: String
    ) {
        viewModelScope.launch {
            try {
                val allUsers = authRepository.getAllUsers()
                val budgetChangeMessage = "Budget changed from ₹$oldBudget to ₹$newBudget"
                
                // Send to all approvers
                val approverIds = project.approverIds ?: project.managerIds
                approverIds.forEach { approverId ->
                    val approver = allUsers.find { it.phone == approverId }
                    if (approver != null) {
                        notificationRepository.createProjectChangeNotification(
                            recipientId = approverId,
                            recipientRole = approver.role.name,
                            projectId = project.id ?: "",
                            projectName = project.name,
                            changeDescription = budgetChangeMessage,
                            changedBy = changedBy
                        )
                    }
                }
                
                // Send to project manager if they're an approver
                val managerId = project.managerId ?: project.managerIds.firstOrNull()
                val manager = managerId?.let { id -> allUsers.find { it.phone == id } }
                if (manager != null && manager.role == UserRole.APPROVER && managerId != null) {
                    notificationRepository.createProjectChangeNotification(
                        recipientId = managerId,
                        recipientRole = manager.role.name,
                        projectId = project.id ?: "",
                        projectName = project.name,
                        changeDescription = budgetChangeMessage,
                        changedBy = changedBy
                    )
                }
                
                android.util.Log.d("ProductionHeadViewModel", "💰 Sent budget change notifications for project: ${project.name}")
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "❌ Error sending budget change notifications: ${e.message}")
            }
        }
    }

    fun clearEditState() {
        _editingProject.value = null
        _isEditMode.value = false
        clearProjectForm()
    }
    
    // Can delete project state
    private val _canDeleteProject = MutableStateFlow<Boolean?>(null)
    val canDeleteProject: StateFlow<Boolean?> = _canDeleteProject.asStateFlow()
    
    /**
     * Check if a project can be deleted (DRAFT status with no expenses)
     */
    fun checkCanDeleteProject(projectId: String) {
        viewModelScope.launch {
            try {
                val canDelete = projectRepository.canDeleteProject(projectId)
                _canDeleteProject.value = canDelete
            } catch (e: Exception) {
                android.util.Log.e("ProductionHeadViewModel", "Error checking if project can be deleted: ${e.message}")
                _canDeleteProject.value = false
            }
        }
    }
    
    /**
     * Delete a project (only if in DRAFT status with no expenses)
     */
    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val result = projectRepository.deleteProject(projectId)
                result.fold(
                    onSuccess = {
                        _successMessage.value = "Project deleted successfully"
                        _editingProject.value = null
                        _canDeleteProject.value = false
                    },
                    onFailure = { exception ->
                        _error.value = exception.message ?: "Failed to delete project"
                    }
                )
            } catch (e: Exception) {
                _error.value = "Error deleting project: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    

} 