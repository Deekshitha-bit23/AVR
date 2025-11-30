package com.deeksha.avr.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deeksha.avr.model.Expense
import com.deeksha.avr.model.Phase
import com.deeksha.avr.model.Project
import com.deeksha.avr.repository.ExpenseRepository
import com.deeksha.avr.repository.ProjectRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import com.deeksha.avr.model.CategoryBudget
import com.deeksha.avr.model.DepartmentBudgetBreakdown
import com.deeksha.avr.model.ProjectBudgetSummary
import com.deeksha.avr.model.PhaseBreakdown

@HiltViewModel
class ApproverProjectViewModel @Inject constructor(
    private val projectRepository: ProjectRepository,
    private val expenseRepository: ExpenseRepository
) : ViewModel() {
    
    private val _projects = MutableStateFlow<List<Project>>(emptyList())
    val projects: StateFlow<List<Project>> = _projects.asStateFlow()
    
    private val _selectedProject = MutableStateFlow<Project?>(null)
    val selectedProject: StateFlow<Project?> = _selectedProject.asStateFlow()
    
    private val _projectBudgetSummary = MutableStateFlow(ProjectBudgetSummary())
    val projectBudgetSummary: StateFlow<ProjectBudgetSummary> = _projectBudgetSummary.asStateFlow()
    private val _phaseBreakdowns = MutableStateFlow<List<PhaseBreakdown>>(emptyList())
    val phaseBreakdowns: StateFlow<List<PhaseBreakdown>> = _phaseBreakdowns.asStateFlow()
    
    // Store all phases (unfiltered) for "View All Phases" functionality
    private val _allPhases = MutableStateFlow<List<Phase>>(emptyList())
    val allPhases: StateFlow<List<Phase>> = _allPhases.asStateFlow()
    
    private val _projectExpenses = MutableStateFlow<List<Expense>>(emptyList())
    val projectExpenses: StateFlow<List<Expense>> = _projectExpenses.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    private val _phaseRequests = MutableStateFlow<List<Map<String, Any>>>(emptyList())
    val phaseRequests: StateFlow<List<Map<String, Any>>> = _phaseRequests.asStateFlow()
    
    private val _phaseRequestCount = MutableStateFlow(0)
    val phaseRequestCount: StateFlow<Int> = _phaseRequestCount.asStateFlow()
    
    fun loadProjects(userId: String? = null) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                if (userId != null && userId.isNotEmpty() && userId != "1234567891") {
                    // Load both regular and temporary projects using combine
                    combine(
                        projectRepository.getApproverProjects(userId),
                        projectRepository.getTemporaryApproverProjects(userId)
                    ) { regularList, temporaryList ->
                        // Combine and deduplicate projects
                        val allProjects = (regularList + temporaryList).distinctBy { it.id }
                        allProjects
                    }.collect { allProjects ->
                        _projects.value = allProjects
                        _isLoading.value = false
                    }
                } else {
                    // Load all active projects (fallback) - this is a one-time call
                    val projectList = projectRepository.getAllProjects()
                    _projects.value = projectList
                    _isLoading.value = false
                }
            } catch (e: Exception) {
                _error.value = "Failed to load projects: ${e.message}"
                _isLoading.value = false
            }
        }
    }
    
    fun addDepartmentToPhase(
        projectId: String,
        phaseId: String,
        departmentName: String,
        budget: Double
    ) {
        viewModelScope.launch {
            try {
                // Get phase to check if department name matches phase name
                val phases = projectRepository.getPhasesForProject(projectId)
                val phase = phases.firstOrNull { it.id == phaseId }
                
                // Prevent department name from being the same as phase name
                if (phase != null && departmentName.trim().equals(phase.phaseName.trim(), ignoreCase = true)) {
                    return@launch
                }
                
                val result = projectRepository.addDepartmentToPhase(
                    projectId = projectId,
                    phaseId = phaseId,
                    departmentName = departmentName,
                    budget = budget
                )
                if (result.isSuccess) {
                    loadProjectBudgetSummary(projectId)
                }
            } catch (e: Exception) {
            }
        }
    }
    
    fun selectProject(project: Project) {
        _selectedProject.value = project
        project.id?.let { loadProjectBudgetSummary(it) }
    }
    
    fun clearError() {
        _error.value = null
    }
    
    // Preload project data instantly (for smooth navigation)
    fun preloadProjectData(project: Project) {
        _selectedProject.value = project
        _isLoading.value = false
    }
    
    fun loadProjectBudgetSummary(projectId: String) {
        // If project is already loaded and matches, skip reloading
        if (_selectedProject.value?.id == projectId && _allPhases.value.isNotEmpty() && _projectExpenses.value.isNotEmpty()) {
            return
        }
        
        viewModelScope.launch {
            val isPreloaded = _selectedProject.value?.id == projectId
            if (!isPreloaded) {
                _isLoading.value = true
            }
            _error.value = null
            
            try {
                // Load project, phases, and expenses in parallel for fastest loading
                var project: Project? = _selectedProject.value?.takeIf { it.id == projectId }
                var phases: List<Phase>
                var initialExpenses: List<Expense>
                
                coroutineScope {
                    val projectDeferred = if (project == null) {
                        async { projectRepository.getProjectById(projectId) }
                    } else {
                        async { project }
                    }
                    
                    val phasesDeferred = async { projectRepository.getPhasesForProject(projectId) }
                    val expensesDeferred = async { 
                        expenseRepository.getProjectExpenses(projectId).first() 
                    }
                    
                    project = projectDeferred.await()
                    phases = phasesDeferred.await()
                    initialExpenses = expensesDeferred.await()
                }
                
                if (project == null) {
                    _error.value = "Project not found"
                    _isLoading.value = false
                    return@launch
                }
                
                // Update project immediately so UI can show it
                _selectedProject.value = project
                _allPhases.value = phases
                
                // Calculate summary with phases first for faster display
                if (initialExpenses.isEmpty()) {
                    updateBudgetSummary(project, phases, emptyList())
                }
                
                _projectExpenses.value = initialExpenses
                updateBudgetSummary(project, phases, initialExpenses)
                
                // Set up real-time listener for ongoing updates (non-blocking)
                // Only update expenses and summary, don't reload project/phases unless needed
                launch {
                    expenseRepository.getProjectExpenses(projectId)
                        .collect { expenses ->
                            _projectExpenses.value = expenses
                            // Use cached project and phases for faster updates
                            val currentProject = _selectedProject.value ?: project
                            val currentPhases = _allPhases.value.ifEmpty { phases }
                            updateBudgetSummary(currentProject, currentPhases, expenses)
                        }
                }
                
                _isLoading.value = false
            } catch (e: Exception) {
                _error.value = e.message ?: "Failed to load project data"
                _isLoading.value = false
            }
        }
    }
    
    private suspend fun updateBudgetSummary(project: Project, phases: List<Phase>, expenses: List<Expense>) {
        try {
            // Fetch department names for all department IDs
            val allDepartmentIds = phases.flatMap { it.departments.keys }.distinct()
            val departmentNameMap = if (allDepartmentIds.isNotEmpty()) {
                getDepartmentNamesByIds(allDepartmentIds)
            } else {
                emptyMap()
            }
            
            // Calculate total budget from all enabled phases' departments (sum of all department budgets)
            // Exclude anonymous (deleted) departments from budget calculation
            val totalBudget = if (phases.isNotEmpty()) {
                // Sum all department budgets across all enabled phases only
                // Exclude anonymous departments
                phases
                    .filter { it.isEnabled } // Only count enabled phases
                    .sumOf { phase ->
                        phase.departments.filter { (deptName, _) ->
                            phase.isanonymous[deptName] != true // Exclude anonymous departments
                        }.values.sum()
                    }
            } else {
                // Fallback to project.budget if no phases
                project.budget
            }
            
            val approvedExpenses = expenses.filter { it.status.name == "APPROVED" }
            val totalSpent = approvedExpenses.sumOf { it.amount }
            val totalRemaining = totalBudget - totalSpent
            val spentPercentage = if (totalBudget > 0) (totalSpent / totalBudget) * 100 else 0.0
            
            // Calculate category breakdown
            val categoryBreakdown = calculateCategoryBreakdown(expenses, totalBudget)
            
            // Build phase-wise breakdowns - FILTER: only show enabled phases in overview
            // This will be filtered for overview display, but all phases will be available for "View All Phases"
            val phaseBreakdowns = if (phases.isNotEmpty()) {
                phases
                    .filter { it.isEnabled } // Only show enabled phases in overview
                    .map { phase ->
                        // Exclude anonymous departments from phase breakdown
                        val nonAnonymousDepartments = phase.departments.filter { (deptName, _) ->
                            phase.isanonymous[deptName] != true
                        }
                        val breakdown = calculateDepartmentBreakdownFromMap(expenses, nonAnonymousDepartments, phase.isanonymous, departmentNameMap)
                        PhaseBreakdown(
                            phaseId = phase.id,
                            phaseTitle = if (phase.phaseName.isNotEmpty()) phase.phaseName else "Phase ${phase.phaseNumber}",
                            startDate = phase.startDate,
                            endDate = phase.endDate,
                            departments = breakdown,
                            isActive = phase.isEnabled // Keep isActive field name for PhaseBreakdown compatibility
                        )
                    }
            } else emptyList()

            // Collect all anonymous departments from all phases
            val allAnonymousDepartments = phases.flatMap { phase ->
                phase.isanonymous.filter { it.value == true }.keys
            }.toSet()
            
            val departmentBreakdown = if (phaseBreakdowns.isNotEmpty()) {
                // aggregate across phases
                val merged: MutableMap<String, Double> = mutableMapOf()
                phaseBreakdowns.forEach { pb ->
                    pb.departments.forEach { d ->
                        merged[d.department] = (merged[d.department] ?: 0.0) + d.budgetAllocated
                    }
                }
                // Pass anonymous departments map from all phases
                val allPhasesAnonymousMap = phases.flatMap { phase ->
                    phase.isanonymous.map { it.key to it.value }
                }.toMap()
                calculateDepartmentBreakdownFromMap(expenses, merged, allPhasesAnonymousMap, departmentNameMap)
            } else {
                calculateDepartmentBreakdown(expenses, project)
            }
            // Get recent expenses (last 5)
            val recentExpenses = expenses.sortedByDescending { 
                it.submittedAt?.toDate()?.time ?: 0L 
            }.take(5)
            
            // Count pending and approved
            val pendingCount = expenses.count { it.status.name == "PENDING" }
            val approvedCount = expenses.count { it.status.name == "APPROVED" }
            
            val summary = ProjectBudgetSummary(
                project = project,
                totalBudget = totalBudget,
                totalSpent = totalSpent,
                totalRemaining = totalRemaining,
                spentPercentage = spentPercentage,
                categoryBreakdown = categoryBreakdown,
                departmentBreakdown = departmentBreakdown,
                recentExpenses = recentExpenses,
                pendingApprovalsCount = pendingCount,
                approvedExpensesCount = approvedCount
            )
            
            _projectBudgetSummary.value = summary
            _phaseBreakdowns.value = phaseBreakdowns
        } catch (e: Exception) {
            // Error handled silently
        }
    }
    
    private fun calculateCategoryBreakdown(expenses: List<Expense>, totalBudget: Double): List<CategoryBudget> {
        // Get approved expenses and group by category
        val approvedExpenses = expenses.filter { it.status.name == "APPROVED" }
        val expensesByCategory = approvedExpenses.groupBy { it.category.trim() }
            .filter { it.key.isNotEmpty() } // Remove empty categories
        
        if (expensesByCategory.isEmpty()) {
            return emptyList()
        }
        
        // Calculate total spent across all categories
        val totalSpent = approvedExpenses.sumOf { it.amount }
        
        // Create dynamic category budget breakdown
        val result = expensesByCategory.map { (category, categoryExpenses) ->
            val spent = categoryExpenses.sumOf { it.amount }
            
            // Calculate allocated budget proportionally based on actual spending
            // If no expenses yet, use equal distribution; otherwise use proportional allocation
            val allocatedBudget = if (totalSpent > 0) {
                // Proportional allocation based on spending pattern
                val spendingRatio = spent / totalSpent
                totalBudget * spendingRatio
            } else {
                // Equal distribution if no spending yet
                totalBudget / expensesByCategory.size
            }
            
            val remaining = maxOf(0.0, allocatedBudget - spent) // Ensure non-negative
            val usedPercentage = if (allocatedBudget > 0) (spent / allocatedBudget) * 100 else 0.0
            
            CategoryBudget(
                category = category,
                budgetAllocated = allocatedBudget,
                spent = spent,
                remaining = remaining,
                percentage = usedPercentage
            )
        }.sortedByDescending { it.spent } // Sort by highest spending first
        
        return result
    }
    
    private fun calculateDepartmentBreakdown(expenses: List<Expense>, project: Project): List<DepartmentBudgetBreakdown> {
        // Map of approved spend by department
        val approvedExpenses = expenses.filter { it.status.name == "APPROVED" }
        val spendByDepartment: Map<String, Double> = approvedExpenses
            .groupBy { it.department.trim() }
            .filter { it.key.isNotEmpty() }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        // Build breakdown strictly from project's configured departmentBudgets
        val breakdownFromProjectBudgets = project.departmentBudgets?.entries?.map { (department, allocatedBudget) ->
            val spent = spendByDepartment[department] ?: 0.0
            val remaining = maxOf(0.0, allocatedBudget - spent)
            val usedPercentage = if (allocatedBudget > 0) (spent / allocatedBudget) * 100 else 0.0
            DepartmentBudgetBreakdown(
                department = department,
                budgetAllocated = allocatedBudget,
                spent = spent,
                remaining = remaining,
                percentage = usedPercentage
            )
        } ?: emptyList()

        // Optionally include departments that have spend but no configured budget (allocated = 0)
        val extras = spendByDepartment.keys
            .filter { it.isNotEmpty() && !(project.departmentBudgets?.containsKey(it) ?: false) }
            .map { department ->
                val spent = spendByDepartment[department] ?: 0.0
                DepartmentBudgetBreakdown(
                    department = department,
                    budgetAllocated = 0.0,
                    spent = spent,
                    remaining = 0.0,
                    percentage = 0.0
                )
            }

        val result = (breakdownFromProjectBudgets + extras)
            .sortedByDescending { it.spent }

        return result
    }

    private fun calculateDepartmentBreakdownFromMap(
        expenses: List<Expense>, 
        departmentBudgets: Map<String, Double>,
        anonymousDepartments: Map<String, Boolean> = emptyMap(),
        departmentNameMap: Map<String, String> = emptyMap()
    ): List<DepartmentBudgetBreakdown> {
        val approvedExpenses = expenses.filter { it.status.name == "APPROVED" }
        val spendByDepartment: Map<String, Double> = approvedExpenses
            .groupBy { it.department.trim() }
            .filter { it.key.isNotEmpty() }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        // Normalize department names to avoid duplicates (case-insensitive, trim whitespace)
        val normalizedDepartmentBudgets = departmentBudgets.entries
            .groupBy { (dept, _) -> dept.trim().lowercase() }
            .map { (normalizedKey, entries) ->
                // Sum budgets if same department appears multiple times with different cases
                val totalBudget = entries.sumOf { it.value }
                // Use the first occurrence's original name (preserve case)
                val originalName = entries.first().key
                originalName to totalBudget
            }
            .toMap()

        val breakdown = normalizedDepartmentBudgets.entries.map { (departmentId, allocatedBudget) ->
            // Get department name from map, or use ID if name not found
            val departmentName = departmentNameMap[departmentId] ?: departmentId
            // Match spending by normalized name (case-insensitive) - try both ID and name
            val normalizedDept = departmentId.trim().lowercase()
            val normalizedName = departmentName.trim().lowercase()
            val spent = spendByDepartment.entries
                .firstOrNull { 
                    val key = it.key.trim().lowercase()
                    key == normalizedDept || key == normalizedName
                }
                ?.value ?: 0.0
            val remaining = maxOf(0.0, allocatedBudget - spent)
            val usedPercentage = if (allocatedBudget > 0) (spent / allocatedBudget) * 100 else 0.0
            DepartmentBudgetBreakdown(
                department = departmentName, // Use name instead of ID
                budgetAllocated = allocatedBudget,
                spent = spent,
                remaining = remaining,
                percentage = usedPercentage
            )
        }

        // Group expenses from anonymous (deleted) departments under "Others"
        val normalizedBudgetKeys = normalizedDepartmentBudgets.keys.map { it.trim().lowercase() }.toSet()
        val normalizedAnonymousKeys = anonymousDepartments.filter { it.value == true }
            .keys.map { it.trim().lowercase() }.toSet()
        
        // Calculate "Others" category: expenses from anonymous departments
        val othersExpenses = spendByDepartment.entries
            .filter { (dept, _) ->
                val normalizedDept = dept.trim().lowercase()
                normalizedAnonymousKeys.contains(normalizedDept)
            }
        val othersSpent = othersExpenses.sumOf { it.value }
        
        // Include departments with spend but no budget (normalized matching)
        // Exclude anonymous departments as they go to "Others"
        val extras = spendByDepartment.entries
            .filter { (dept, _) ->
                val normalizedDept = dept.trim().lowercase()
                dept.isNotEmpty() && 
                !normalizedBudgetKeys.contains(normalizedDept) &&
                !normalizedAnonymousKeys.contains(normalizedDept)
            }
            .map { (department, spent) ->
                DepartmentBudgetBreakdown(
                    department = department,
                    budgetAllocated = 0.0,
                    spent = spent,
                    remaining = 0.0,
                    percentage = 0.0
                )
            }

        // Add "Others" category if there are expenses from anonymous departments
        val othersCategory = if (othersSpent > 0) {
            listOf(
                DepartmentBudgetBreakdown(
                    department = "Others",
                    budgetAllocated = 0.0,
                    spent = othersSpent,
                    remaining = 0.0,
                    percentage = 0.0
                )
            )
        } else {
            emptyList()
        }

        // Deduplicate final result by department name (case-insensitive)
        val deduplicated = (breakdown + extras + othersCategory)
            .groupBy { it.department.trim().lowercase() }
            .map { (_, deptList) ->
                if (deptList.size > 1) {
                    // Merge duplicates
                    deptList.reduce { acc, dept ->
                        DepartmentBudgetBreakdown(
                            department = acc.department, // Use first occurrence's name
                            budgetAllocated = acc.budgetAllocated + dept.budgetAllocated,
                            spent = acc.spent + dept.spent,
                            remaining = (acc.budgetAllocated + dept.budgetAllocated) - (acc.spent + dept.spent),
                            percentage = if ((acc.budgetAllocated + dept.budgetAllocated) > 0) {
                                ((acc.spent + dept.spent) / (acc.budgetAllocated + dept.budgetAllocated)) * 100
                            } else 0.0
                        )
                    }
                } else {
                    deptList.first()
                }
            }

        return deduplicated.sortedByDescending { it.spent }
    }
    
    fun refreshProjectData() {
        _selectedProject.value?.let { project ->
            project.id?.let { loadProjectBudgetSummary(it) }
        }
    }
    
    suspend fun canDeleteDepartment(projectId: String, departmentName: String): Boolean {
        return projectRepository.canDeleteDepartment(projectId, departmentName)
    }
    
    fun deleteDepartment(projectId: String, departmentName: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val result = projectRepository.deleteDepartmentFromAllPhases(projectId, departmentName)
                if (result.isSuccess) {
                    // Refresh project data
                    loadProjectBudgetSummary(projectId)
                    onSuccess()
                } else {
                    onError(result.exceptionOrNull()?.message ?: "Failed to delete department")
                }
            } catch (e: Exception) {
                onError(e.message ?: "Error deleting department")
            }
        }
    }
    
    suspend fun updateDepartmentBudget(projectId: String, phaseId: String, departmentName: String, newBudget: Double): Result<Unit> {
        return try {
            val result = projectRepository.updateDepartmentBudgetInPhase(projectId, phaseId, departmentName, newBudget)
            if (result.isSuccess) {
                loadProjectBudgetSummary(projectId)
            }
            result
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun updateDepartmentBudgetInAllPhases(projectId: String, departmentName: String, newBudget: Double): Result<Unit> {
        return try {
            // Use cached phases if available, otherwise fetch
            val phases = _allPhases.value.ifEmpty { 
                projectRepository.getPhasesForProject(projectId) 
            }
            // Use case-insensitive matching to find departments
            val results = phases.mapNotNull { phase ->
                // Find department with case-insensitive matching
                val matchingDeptName = phase.departments.keys.firstOrNull { 
                    it.trim().equals(departmentName.trim(), ignoreCase = true) 
                }
                
                if (matchingDeptName != null) {
                    projectRepository.updateDepartmentBudgetInPhase(projectId, phase.id, matchingDeptName, newBudget)
                } else {
                    null
                }
            }
            
            if (results.isNotEmpty() && results.all { it.isSuccess }) {
                // Optimistically update phases with new budget values before refreshing UI
                val updatedPhases = phases.map { phase ->
                    val matchingDeptName = phase.departments.keys.firstOrNull { 
                        it.trim().equals(departmentName.trim(), ignoreCase = true) 
                    }
                    if (matchingDeptName != null) {
                        // Create updated phase with new budget
                        val updatedDepartments = phase.departments.toMutableMap()
                        updatedDepartments[matchingDeptName] = newBudget
                        phase.copy(departments = updatedDepartments)
                    } else {
                        phase
                    }
                }
                // Optimistically update UI immediately with new budget values
                refreshPhasesAndSummaryOptimized(projectId, departmentName, newBudget, updatedPhases)
                Result.success(Unit)
            } else {
                val firstFailure = results.firstOrNull { it.isFailure }
                val errorMsg = firstFailure?.exceptionOrNull()?.message ?: 
                    if (results.isEmpty()) "Department not found in any phase" else "Failed to update budget in some phases"
                Result.failure(Exception(errorMsg))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    suspend fun getPhasesForProject(projectId: String) = projectRepository.getPhasesForProject(projectId)
    
    suspend fun getDepartmentNamesByIds(departmentIds: List<String>) = projectRepository.getDepartmentNamesByIds(departmentIds)
    
    /**
     * Optimized refresh that updates UI immediately with new budget values
     * Uses cached data and optimistically updates the UI
     */
    private suspend fun refreshPhasesAndSummaryOptimized(
        projectId: String, 
        departmentName: String, 
        newBudget: Double,
        updatedPhases: List<Phase>
    ) {
        try {
            // Get current project and expenses from cache (no network calls)
            val project = _selectedProject.value
            if (project == null) {
                refreshPhasesAndSummary(projectId)
                return
            }
            
            // Update phases in state immediately
            _allPhases.value = updatedPhases
            
            // Use cached expenses (no network call)
            val expenses = _projectExpenses.value
            if (expenses.isEmpty()) {
                // Only fetch if cache is empty
                val fetchedExpenses = expenseRepository.getProjectExpenses(projectId).first()
                _projectExpenses.value = fetchedExpenses
                updateBudgetSummary(project, updatedPhases, fetchedExpenses)
            } else {
                // Update summary immediately with cached data
                updateBudgetSummary(project, updatedPhases, expenses)
            }
            
        } catch (e: Exception) {
            // Fallback to full refresh if fast refresh fails
            refreshPhasesAndSummary(projectId)
        }
    }
    
    /**
     * Full refresh that reloads everything from repository
     * Used as fallback when fast refresh fails
     */
    private suspend fun refreshPhasesAndSummary(projectId: String) {
        try {
            // Get current project and expenses
            val project = _selectedProject.value ?: projectRepository.getProjectById(projectId)
            if (project == null) {
                return
            }
            
            // Reload phases
            val updatedPhases = projectRepository.getPhasesForProject(projectId)
            _allPhases.value = updatedPhases
            
            // Get current expenses
            val expenses = _projectExpenses.value.ifEmpty { 
                expenseRepository.getProjectExpenses(projectId).first() 
            }
            
            // Update summary
            updateBudgetSummary(project, updatedPhases, expenses)
            
        } catch (e: Exception) {
        }
    }

    fun updatePhaseEnabled(projectId: String, phaseId: String, isEnabled: Boolean) {
        viewModelScope.launch {
            val result = projectRepository.updatePhaseEnabled(projectId, phaseId, isEnabled)
            if (result.isSuccess) {
                loadProjectBudgetSummary(projectId)
            } else {
            }
        }
    }
    
    /**
     * Complete a phase by setting end date to today and disabling it
     */
    fun completePhase(projectId: String, phaseId: String, endDate: String) {
        viewModelScope.launch {
            try {
                val result = projectRepository.completePhase(projectId, phaseId, endDate)
                if (result.isSuccess) {
                    // Force reload phases to get updated endDate and isEnabled
                    val phases = projectRepository.getPhasesForProject(projectId)
                    _allPhases.value = phases
                    
                    // Also refresh project budget summary
                    loadProjectBudgetSummary(projectId)
                } else {
                    val error = result.exceptionOrNull()
                }
            } catch (e: Exception) {
            }
        }
    }
    
    fun addPhase(
        customerId: String,
        projectId: String,
        phaseName: String,
        startDate: String,
        endDate: String,
        departments: Map<String, Double>
    ) {
        viewModelScope.launch {
            try {
                // Get existing phases to determine next phase number
                val existingPhases = projectRepository.getPhasesForProject(projectId)
                val nextPhaseNumber = if (existingPhases.isEmpty()) {
                    1
                } else {
                    existingPhases.maxOfOrNull { it.phaseNumber }?.plus(1) ?: 1
                }
                
                val newPhase = com.deeksha.avr.model.Phase(
                    phaseName = phaseName,
                    phaseNumber = nextPhaseNumber,
                    startDate = startDate,
                    endDate = endDate,
                    departments = departments,
                    categories = emptyList(),
                    isEnabled = true // New phases are enabled by default
                )
                
                // Use customerId to add phase under customers/{customerId}/Projects/{projectId}/phases
                val result = projectRepository.addPhaseToProject(customerId, projectId, newPhase)
                if (result.isSuccess) {
                    // Refresh project data
                    loadProjectBudgetSummary(projectId)
                } else {
                }
            } catch (e: Exception) {
            }
        }
    }
    
    fun updatePhaseDetails(
        projectId: String,
        phaseId: String,
        phaseName: String,
        startDate: String?,
        endDate: String?
    ) {
        viewModelScope.launch {
            try {
                val result = projectRepository.updatePhaseDetails(
                    projectId = projectId,
                    phaseId = phaseId,
                    phaseName = phaseName,
                    startDate = startDate,
                    endDate = endDate
                )
                if (result.isSuccess) {
                    // Force reload phases to get updated dates and isEnabled
                    val phases = projectRepository.getPhasesForProject(projectId)
                    _allPhases.value = phases
                    
                    // Also refresh project budget summary
                    loadProjectBudgetSummary(projectId)
                } else {
                }
            } catch (e: Exception) {
            }
        }
    }
    
    /**
     * Load all pending phase requests for a project
     */
    fun loadPhaseRequests(projectId: String) {
        viewModelScope.launch {
            try {
                val requests = projectRepository.getAllPendingPhaseRequests(projectId)
                _phaseRequests.value = requests
                _phaseRequestCount.value = requests.size
            } catch (e: Exception) {
                _phaseRequests.value = emptyList()
                _phaseRequestCount.value = 0
            }
        }
    }
    
    /**
     * Load phase request count only (faster, for badge display)
     */
    fun loadPhaseRequestCount(projectId: String) {
        viewModelScope.launch {
            try {
                val requests = projectRepository.getAllPendingPhaseRequests(projectId)
                _phaseRequestCount.value = requests.size
                // Also update the full list if not already loaded
                if (_phaseRequests.value.isEmpty()) {
                    _phaseRequests.value = requests
                }
            } catch (e: Exception) {
                _phaseRequestCount.value = 0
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
        reason: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val result = projectRepository.approvePhaseRequest(
                    projectId = projectId,
                    phaseId = phaseId,
                    requestId = requestId,
                    extendedDate = extendedDate,
                    reason = reason
                )
                if (result.isSuccess) {
                    // Refresh the count and list
                    loadPhaseRequests(projectId)
                    onComplete()
                } else {
                }
            } catch (e: Exception) {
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
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            try {
                val result = projectRepository.rejectPhaseRequest(
                    projectId = projectId,
                    phaseId = phaseId,
                    requestId = requestId,
                    reason = reason
                )
                if (result.isSuccess) {
                    // Refresh the count and list
                    loadPhaseRequests(projectId)
                    onComplete()
                } else {
                }
            } catch (e: Exception) {
            }
        }
    }
    
    /**
     * Check if a phase has an approved override request
     */
    suspend fun hasApprovedPhaseRequest(projectId: String, phaseId: String): Boolean {
        return try {
            projectRepository.hasApprovedPhaseRequest(projectId, phaseId)
        } catch (e: Exception) {
            false
        }
    }
    
    /**
     * Update project status (e.g., for approval/rejection)
     */
    suspend fun updateProjectStatus(projectId: String, newStatus: String, rejectionReason: String? = null, rejectedBy: String? = null): Result<Unit> {
        return try {
            val result = projectRepository.updateProjectStatus(projectId, newStatus, rejectionReason, rejectedBy)
            if (result.isSuccess) {
                // Reload project data to reflect status change
                loadProjectBudgetSummary(projectId)
            }
            result
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
} 