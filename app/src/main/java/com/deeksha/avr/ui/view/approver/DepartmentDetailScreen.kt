package com.deeksha.avr.ui.view.approver

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Expense
import com.deeksha.avr.model.ExpenseStatus
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.DetailedExpense
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.viewmodel.ReportsViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.viewmodel.ApproverProjectViewModel
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentDetailScreen(
    projectId: String,
    departmentName: String,
    onNavigateBack: () -> Unit,
    onNavigateToExpenseChat: (String) -> Unit = {},
    onNavigateToReview: (String) -> Unit = {},
    onNavigateToDetail: (String) -> Unit = {},
    reportsViewModel: ReportsViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel(),
    approverProjectViewModel: ApproverProjectViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }
    var showEditBudgetSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCannotDeleteDialog by remember { mutableStateOf(false) }
    var newBudget by remember { mutableStateOf("") }
    var isLoadingDelete by remember { mutableStateOf(false) }
    var isSavingBudget by remember { mutableStateOf(false) }
    val savingBudgetRef = remember { mutableStateOf(false) }
    val reportData by reportsViewModel.reportData.collectAsState()
    val isLoading by reportsViewModel.isLoading.collectAsState()
    val projects by projectViewModel.projects.collectAsState()
    val currentProject = projects.find { it.id == projectId }
    
    // Load project data to get phases
    LaunchedEffect(projectId) {
        approverProjectViewModel.loadProjectBudgetSummary(projectId)
    }
    
    // Get phase breakdowns from view model
    val phaseBreakdowns by approverProjectViewModel.phaseBreakdowns.collectAsState()
    val allPhases by approverProjectViewModel.allPhases.collectAsState()
    
    // Get all anonymous (deleted) departments from all phases
    val anonymousDepartments = remember(allPhases) {
        allPhases.flatMap { phase ->
            phase.isanonymous.filter { it.value == true }.keys
        }.distinct()
    }
    
    // Check if this is phase-specific "Others" (format: "Others_phaseId")
    val isPhaseSpecificOthers = departmentName.startsWith("Others_")
    val specificPhaseId = if (isPhaseSpecificOthers) {
        departmentName.substringAfter("Others_")
    } else null
    
    // Get the specific phase's anonymous departments if this is phase-specific
    val phaseSpecificAnonymousDepartments = remember(allPhases, specificPhaseId) {
        if (specificPhaseId != null) {
            val phase = allPhases.firstOrNull { it.id == specificPhaseId }
            phase?.isanonymous?.filter { it.value == true }?.keys?.toList() ?: emptyList()
        } else {
            emptyList()
        }
    }
    
    // Filter expenses for this specific department
    // If departmentName is "Others" or "Others_phaseId", show expenses from anonymous departments
    val departmentExpenses = remember(reportData.detailedExpenses, departmentName, anonymousDepartments, phaseSpecificAnonymousDepartments, specificPhaseId) {
        val filtered = when {
            isPhaseSpecificOthers && specificPhaseId != null -> {
                // Show expenses from anonymous departments of this specific phase only
                Log.d("DepartmentDetailScreen", "🔍 Filtering phase-specific Others: phaseId='$specificPhaseId'")
                Log.d("DepartmentDetailScreen", "📋 Anonymous departments for this phase: $phaseSpecificAnonymousDepartments")
                Log.d("DepartmentDetailScreen", "📊 Total expenses: ${reportData.detailedExpenses.size}")
                
                // If no anonymous departments, return empty list
                if (phaseSpecificAnonymousDepartments.isEmpty()) {
                    Log.d("DepartmentDetailScreen", "⚠️ No anonymous departments found for this phase")
                    return@remember emptyList()
                }
                
                val result = reportData.detailedExpenses.filter { expense ->
                    // Match by department name first (more reliable)
                    val deptMatch = phaseSpecificAnonymousDepartments.any { anonymousDept ->
                        val expenseDept = expense.department.trim()
                        val anonymousDeptTrimmed = anonymousDept.trim()
                        val matches = expenseDept.equals(anonymousDeptTrimmed, ignoreCase = true)
                        
                        if (matches) {
                            Log.d("DepartmentDetailScreen", "✅ Department match: '$expenseDept' == '$anonymousDeptTrimmed'")
                        }
                        
                        matches
                    }
                    
                    // If department matches, check phaseId (if phaseId is empty, still include it)
                    val phaseMatch = if (expense.phaseId.isBlank()) {
                        Log.d("DepartmentDetailScreen", "⚠️ Expense ${expense.id} has empty phaseId, including anyway")
                        true // Include expenses with empty phaseId if department matches
                    } else {
                        val matches = expense.phaseId.trim().equals(specificPhaseId.trim(), ignoreCase = true)
                        if (matches) {
                            Log.d("DepartmentDetailScreen", "✅ Phase match: '${expense.phaseId}' == '$specificPhaseId'")
                        } else {
                            Log.d("DepartmentDetailScreen", "❌ Phase mismatch: '${expense.phaseId}' != '$specificPhaseId'")
                        }
                        matches
                    }
                    
                    val shouldInclude = deptMatch && (phaseMatch || expense.phaseId.isBlank())
                    
                    if (shouldInclude) {
                        Log.d("DepartmentDetailScreen", "✅ Including expense: ${expense.id} - Phase: '${expense.phaseId}', Dept: '${expense.department}', Status: ${expense.status}, Amount: ₹${expense.amount}")
                    }
                    
                    shouldInclude
                }
                
                Log.d("DepartmentDetailScreen", "✅ Filtered ${result.size} expenses for phase-specific Others")
                result
            }
            departmentName == "Others" -> {
                // Show expenses from all anonymous (deleted) departments across all phases
                Log.d("DepartmentDetailScreen", "🔍 Filtering global Others")
                Log.d("DepartmentDetailScreen", "📋 Anonymous departments: $anonymousDepartments")
                Log.d("DepartmentDetailScreen", "📊 Total expenses: ${reportData.detailedExpenses.size}")
                
                // If no anonymous departments, return empty list
                if (anonymousDepartments.isEmpty()) {
                    Log.d("DepartmentDetailScreen", "⚠️ No anonymous departments found")
                    return@remember emptyList()
                }
                
                val result = reportData.detailedExpenses.filter { expense ->
                    val deptMatch = anonymousDepartments.any { anonymousDept ->
                        val expenseDept = expense.department.trim()
                        val anonymousDeptTrimmed = anonymousDept.trim()
                        val matches = expenseDept.equals(anonymousDeptTrimmed, ignoreCase = true)
                        
                        if (matches) {
                            Log.d("DepartmentDetailScreen", "✅ Department match: '$expenseDept' == '$anonymousDeptTrimmed'")
                        }
                        
                        matches
                    }
                    
                    if (deptMatch) {
                        Log.d("DepartmentDetailScreen", "✅ Including expense: ${expense.id} - Phase: '${expense.phaseId}', Dept: '${expense.department}', Status: ${expense.status}, Amount: ₹${expense.amount}")
                    }
                    
                    deptMatch
                }
                
                Log.d("DepartmentDetailScreen", "✅ Filtered ${result.size} expenses for global Others")
                result
            }
            else -> {
                // Show expenses for the specific department
                reportData.detailedExpenses.filter { expense ->
                    expense.department.equals(departmentName, ignoreCase = true)
                }
            }
        }
        
        // Log all filtered expenses
        Log.d("DepartmentDetailScreen", "📋 Final filtered expenses (${filtered.size}):")
        filtered.forEach { expense ->
            Log.d("DepartmentDetailScreen", "  - ${expense.id}: ${expense.department} (${expense.status}) - ₹${expense.amount}")
        }
        
        filtered
    }
    
    // Calculate budget summary for this specific department
    // For "Others", show 0 budget allocated (deleted departments have no budget)
    // For regular departments, calculate from phases or project
    val departmentBudget = remember(departmentName, phaseBreakdowns, currentProject, isPhaseSpecificOthers) {
        if (departmentName == "Others" || isPhaseSpecificOthers) {
            // "Others" has no budget allocated (deleted departments)
            0.0
        } else {
            var totalBudget = 0.0
            
            // Calculate total budget from all phases for this department
            // Use case-insensitive matching to handle any name variations
            phaseBreakdowns.forEach { phaseBreakdown ->
                phaseBreakdown.departments.forEach { dept ->
                    if (dept.department.trim().equals(departmentName.trim(), ignoreCase = true)) {
                        totalBudget += dept.budgetAllocated
                        Log.d("DepartmentDetailScreen", "📊 Found budget in phase: ${phaseBreakdown.phaseTitle} - ${dept.department}: ₹${dept.budgetAllocated}")
                    }
                }
            }
            
            // If no budget found in phases, try project departmentBudgets (also case-insensitive)
            if (totalBudget == 0.0 && currentProject?.departmentBudgets != null) {
                currentProject.departmentBudgets.forEach { (deptName, budget) ->
                    if (deptName.trim().equals(departmentName.trim(), ignoreCase = true)) {
                        totalBudget += budget
                        Log.d("DepartmentDetailScreen", "📊 Found budget in project departmentBudgets: $deptName: ₹$budget")
                    }
                }
            }
            
            totalBudget
        }
    }
    
    // Always count only APPROVED expenses for "Spent" (for both "Others" and regular departments)
    // This ensures consistency - "Spent" represents actual approved spending
    val totalSpent = departmentExpenses
        .filter { it.status == ExpenseStatus.APPROVED }
        .sumOf { it.amount }
    val remaining = departmentBudget - totalSpent
    
    // Calculate budget utilization with proper precision (use Double, not Int)
    // Show percentage even for very small amounts (e.g., ₹1)
    // If budget is 0, show 0% (can't calculate utilization without a budget)
    val budgetUtilization = if (departmentBudget > 0) {
        val utilization = (totalSpent / departmentBudget) * 100.0
        // Ensure we show at least 2 decimal places for small amounts
        utilization
    } else {
        0.0
    }
    
    // Debug logging
    LaunchedEffect(departmentName, currentProject, phaseBreakdowns, allPhases, isPhaseSpecificOthers, specificPhaseId, departmentExpenses) {
        Log.d("DepartmentDetailScreen", "🏢 Department: $departmentName")
        Log.d("DepartmentDetailScreen", "🔍 Is Phase-Specific Others: $isPhaseSpecificOthers")
        Log.d("DepartmentDetailScreen", "🔍 Specific Phase ID: $specificPhaseId")
        Log.d("DepartmentDetailScreen", "📋 All Phases: ${allPhases.size}")
        Log.d("DepartmentDetailScreen", "📋 Anonymous Departments (all): $anonymousDepartments")
        Log.d("DepartmentDetailScreen", "📋 Phase-Specific Anonymous Departments: $phaseSpecificAnonymousDepartments")
        Log.d("DepartmentDetailScreen", "💰 Department Budget: ₹$departmentBudget")
        Log.d("DepartmentDetailScreen", "💸 Total Spent: ₹$totalSpent")
        Log.d("DepartmentDetailScreen", "📊 Budget Utilization: ${String.format("%.2f", budgetUtilization)}%")
        Log.d("DepartmentDetailScreen", "📋 Available Department Budgets: ${currentProject?.departmentBudgets}")
        Log.d("DepartmentDetailScreen", "📋 Phase Breakdowns: ${phaseBreakdowns.size} phases")
        Log.d("DepartmentDetailScreen", "📊 Total Expenses in ReportData: ${reportData.detailedExpenses.size}")
        Log.d("DepartmentDetailScreen", "📊 Filtered Department Expenses: ${departmentExpenses.size}")
        
        // Log all expenses with their phaseId and department
        reportData.detailedExpenses.take(10).forEach { expense ->
            Log.d("DepartmentDetailScreen", "  📋 Expense: ${expense.id} - Phase: '${expense.phaseId}', Dept: '${expense.department}', Status: ${expense.status}")
        }
    }
    
    // Filter state
    var selectedStatus by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    
    // Filtered expenses based on status and search
    val filteredExpenses = remember(departmentExpenses, selectedStatus, searchQuery) {
        val filtered = departmentExpenses.filter { expense ->
            val statusMatch = when (selectedStatus) {
                null, "All" -> true
                "Pending" -> expense.status == ExpenseStatus.PENDING
                "Approved" -> expense.status == ExpenseStatus.APPROVED
                "Rejected" -> expense.status == ExpenseStatus.REJECTED
                else -> true
            }
            val searchMatch = searchQuery.isEmpty() || 
                expense.by.contains(searchQuery, ignoreCase = true) ||
                expense.invoice.contains(searchQuery, ignoreCase = true)
            statusMatch && searchMatch
        }
        
        // Debug logging
        Log.d("DepartmentDetailScreen", "🔍 Filtering expenses:")
        Log.d("DepartmentDetailScreen", "  Total department expenses: ${departmentExpenses.size}")
        Log.d("DepartmentDetailScreen", "  Selected status filter: $selectedStatus")
        Log.d("DepartmentDetailScreen", "  Search query: '$searchQuery'")
        Log.d("DepartmentDetailScreen", "  Filtered result: ${filtered.size} expenses")
        
        // Log each expense and its status for debugging
        departmentExpenses.forEach { expense ->
            Log.d("DepartmentDetailScreen", "  📋 Expense: ${expense.id} - Status: ${expense.status} - Amount: ₹${expense.amount}")
        }
        
        filtered
    }
    
    LaunchedEffect(projectId) {
        if (reportData.detailedExpenses.isEmpty()) {
            reportsViewModel.loadReportsForProject(projectId)
        }
        projectViewModel.loadProjects()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Top Bar - Center aligned to match reference image
        CenterAlignedTopAppBar(
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isPhaseSpecificOthers) "Others" else departmentName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "Department Expenses",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            },
            navigationIcon = {
                TextButton(onClick = onNavigateBack) {
                    Text(
                        text = "Done",
                        color = Color(0xFF4285F4),
                        fontSize = 16.sp
                    )
                }
            },
            actions = {
                // Hide menu for "Others" since it's not a real department
                if (departmentName != "Others" && !isPhaseSpecificOthers) {
                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = Color(0xFFE3F2FD),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More options",
                                tint = Color(0xFF1976D2),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        
                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            offset = androidx.compose.ui.unit.DpOffset(x = 0.dp, y = 8.dp),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.background(
                                color = Color.White,
                                shape = RoundedCornerShape(12.dp)
                            )
                        ) {
                            // Edit Budget Item
                            DropdownMenuItem(
                                text = { 
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Edit Budget", 
                                            color = Color.Black,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    showMenu = false
                                    coroutineScope.launch {
                                        // Calculate total budget across all phases for this department
                                        val phases = approverProjectViewModel.getPhasesForProject(projectId)
                                        val totalBudget = phases.sumOf { phase ->
                                            phase.departments[departmentName] ?: 0.0
                                        }
                                        newBudget = if (totalBudget > 0) totalBudget.toString() else departmentBudget.toString()
                                        showEditBudgetSheet = true
                                    }
                                }
                            )
                            
                            HorizontalDivider(
                                color = Color(0xFFE5E5E5),
                                thickness = 1.dp,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            
                            // Delete Department Item
                            DropdownMenuItem(
                                text = { 
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Delete Department", 
                                            color = Color(0xFFD32F2F),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = Color(0xFFD32F2F),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                },
                                onClick = {
                                    showMenu = false
                                    coroutineScope.launch {
                                        val canDelete = approverProjectViewModel.canDeleteDepartment(projectId, departmentName)
                                        if (canDelete) {
                                            showDeleteDialog = true
                                        } else {
                                            showCannotDeleteDialog = true
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )
        
        // Edit Budget Bottom Sheet
        if (showEditBudgetSheet) {
            // State for current budget
            var currentBudget by remember { mutableStateOf(departmentBudget) }
            
            // Calculate current budget when sheet opens
            LaunchedEffect(showEditBudgetSheet, departmentName) {
                if (showEditBudgetSheet) {
                    try {
                        val phases = approverProjectViewModel.getPhasesForProject(projectId)
                        val totalBudget = phases.sumOf { phase ->
                            // Use case-insensitive matching
                            phase.departments.entries.firstOrNull { 
                                it.key.trim().equals(departmentName.trim(), ignoreCase = true) 
                            }?.value ?: 0.0
                        }
                        currentBudget = if (totalBudget > 0) totalBudget else departmentBudget
                        // Initialize newBudget with current budget
                        if (newBudget.isEmpty()) {
                            newBudget = currentBudget.toString()
                        }
                    } catch (e: Exception) {
                        Log.e("DepartmentDetailScreen", "Error loading current budget: ${e.message}")
                        currentBudget = departmentBudget
                        if (newBudget.isEmpty()) {
                            newBudget = departmentBudget.toString()
                        }
                    }
                }
            }
            
            ModalBottomSheet(
                onDismissRequest = { showEditBudgetSheet = false },
                containerColor = Color.White,
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { showEditBudgetSheet = false }) {
                            Text(
                                "Cancel", 
                                color = Color(0xFF007AFF),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                        Text(
                            text = "Edit Budget",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        TextButton(
                            onClick = {
                                // Prevent multiple clicks - check immediately using ref
                                if (savingBudgetRef.value || isSavingBudget) return@TextButton
                                
                                val budgetValue = newBudget.toDoubleOrNull() ?: 0.0
                                if (budgetValue < 0) return@TextButton
                                
                                // Set both states immediately (synchronously) before launching coroutine
                                savingBudgetRef.value = true
                                isSavingBudget = true
                                
                                coroutineScope.launch {
                                    try {
                                        // Update budget - this will refresh data synchronously
                                        val result = approverProjectViewModel.updateDepartmentBudgetInAllPhases(
                                            projectId = projectId,
                                            departmentName = departmentName,
                                            newBudget = budgetValue
                                        )
                                        
                                        if (result.isSuccess) {
                                            // Refresh reports data (non-blocking, doesn't wait)
                                            reportsViewModel.loadReportsForProject(projectId)
                                            
                                            // Close sheet and show success message
                                            showEditBudgetSheet = false
                                            android.widget.Toast.makeText(
                                                context,
                                                "Budget updated successfully",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        } else {
                                            // Show error message
                                            val errorMsg = result.exceptionOrNull()?.message ?: "Failed to update budget"
                                            android.widget.Toast.makeText(
                                                context,
                                                "Error: $errorMsg",
                                                android.widget.Toast.LENGTH_LONG
                                            ).show()
                                            Log.e("DepartmentDetailScreen", "Failed to update budget: $errorMsg")
                                        }
                                    } catch (e: Exception) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Error: ${e.message}",
                                            android.widget.Toast.LENGTH_LONG
                                        ).show()
                                        Log.e("DepartmentDetailScreen", "Exception updating budget: ${e.message}", e)
                                    } finally {
                                        savingBudgetRef.value = false
                                        isSavingBudget = false
                                    }
                                }
                            },
                            enabled = !isSavingBudget && !savingBudgetRef.value && newBudget.isNotBlank() && run {
                                val value = newBudget.toDoubleOrNull()
                                value != null && value >= 0
                            }
                        ) {
                            Text(
                                "Save",
                                color = if (newBudget.isNotBlank() && newBudget.toDoubleOrNull() != null) 
                                    Color(0xFF007AFF) else Color(0xFFC7C7CC),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                    
                    Divider(
                        color = Color(0xFFE5E5E5),
                        thickness = 1.dp
                    )
                    
                    // Content
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // "Edit budget for [Department Name]" label
                        Text(
                            text = "Edit budget for $departmentName",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                        
                        // "BUDGET DETAILS" label
                        Text(
                            text = "BUDGET DETAILS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF9E9E9E),
                            letterSpacing = 0.5.sp
                        )
                        
                        // Budget Input Field
                        OutlinedTextField(
                            value = newBudget,
                            onValueChange = { 
                                // Only allow numbers and decimal point
                                if (it.isEmpty() || it.matches(Regex("^\\d*\\.?\\d*$"))) {
                                    newBudget = it
                                }
                            },
                            label = { Text("Budget") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            prefix = { 
                                Text(
                                    FormatUtils.formatCurrency(newBudget.toDoubleOrNull() ?: 0.0),
                                    color = Color.Gray,
                                    fontSize = 16.sp
                                )
                            },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFC7C7CC),
                                focusedLabelColor = Color(0xFF007AFF),
                                unfocusedLabelColor = Color(0xFF9E9E9E)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        
                        // Helper Text
                        Text(
                            text = "Current budget: ${FormatUtils.formatCurrency(currentBudget)}",
                            fontSize = 12.sp,
                            color = Color(0xFF9E9E9E),
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
        
        // Delete Confirmation Dialog
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = { Text("Delete Department") },
                text = { Text("Are you sure you want to delete this department? This will remove it from all phases.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            isLoadingDelete = true
                            approverProjectViewModel.deleteDepartment(
                                projectId = projectId,
                                departmentName = departmentName,
                                onSuccess = {
                                    isLoadingDelete = false
                                    showDeleteDialog = false
                                    onNavigateBack()
                                },
                                onError = {
                                    isLoadingDelete = false
                                    showDeleteDialog = false
                                }
                            )
                        },
                        enabled = !isLoadingDelete
                    ) {
                        Text("Delete", color = Color(0xFFD32F2F))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = false }) {
                        Text("Cancel", color = Color(0xFF007AFF))
                    }
                }
            )
        }
        
        // Cannot Delete Dialog (from reference image)
        if (showCannotDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showCannotDeleteDialog = false },
                title = { 
                    Text(
                        "Cannot Delete Department",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.Black
                    ) 
                },
                text = { 
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            "There should be at least one department in each phase. Please add a new department before deleting this one.",
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = Color.Black
                        )
                        
                        // Buttons - Only "Add Department" and "Cancel" as per reference
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    showCannotDeleteDialog = false
                                    // Navigate to add department - for now just close
                                    // You can add navigation here if needed
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = Color(0xFF007AFF)
                                )
                            ) {
                                Text(
                                    "Add Department", 
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                            TextButton(
                                onClick = { showCannotDeleteDialog = false },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = Color(0xFF007AFF)
                                )
                            ) {
                                Text(
                                    "Cancel", 
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {},
                shape = RoundedCornerShape(16.dp),
                containerColor = Color.White
            )
        }
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4285F4))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Budget Summary Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Total Budget at top center
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Total Budget",
                                    fontSize = 13.sp,
                                    color = Color(0xFF999999),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = FormatUtils.formatCurrency(departmentBudget),
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Spent and Remaining at bottom
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                // Spent Column - Left aligned
                                Column(
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Text(
                                        text = "Spent",
                                        fontSize = 13.sp,
                                        color = Color(0xFF999999)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = FormatUtils.formatCurrency(totalSpent),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4CAF50)
                                    )
                                }
                                
                                // Remaining Column - Right aligned with triangle
                                Column(
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = "Remaining",
                                        fontSize = 13.sp,
                                        color = Color(0xFF999999)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = FormatUtils.formatCurrency(remaining),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (remaining < 0) Color(0xFFF44336) else Color(0xFF4285F4)
                                        )
                                        // Triangle shape
                                        Canvas(
                                            modifier = Modifier.size(12.dp)
                                        ) {
                                            val trianglePath = Path().apply {
                                                moveTo(size.width / 2f, 0f) // Top point
                                                lineTo(0f, size.height) // Bottom left
                                                lineTo(size.width, size.height) // Bottom right
                                                close()
                                            }
                                            drawPath(
                                                path = trianglePath,
                                                color = if (remaining < 0) Color(0xFFF44336) else Color(0xFF4285F4)
                                            )
                                        }
                                    }
                                }
                            }
                            
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            // Budget Utilization Section
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Budget Utilization",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                LinearProgressIndicator(
                                    progress = minOf((budgetUtilization / 100.0).toFloat(), 1f),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp),
                                    color = Color(0xFF4CAF50),
                                    trackColor = Color(0xFFE0E0E0)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = if (budgetUtilization == 0.0) {
                                        "0%"
                                    } else if (budgetUtilization < 0.01) {
                                        // For very small amounts (< 0.01%), show with 3 decimal places
                                        String.format("%.3f%%", budgetUtilization)
                                    } else if (budgetUtilization < 1.0) {
                                        // For small amounts (< 1%), show with 2 decimal places
                                        String.format("%.2f%%", budgetUtilization)
                                    } else {
                                        // For larger amounts (>= 1%), show with 1 decimal place
                                        String.format("%.1f%%", budgetUtilization)
                                    },
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
                
                // Search Bar
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search expenses...") },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search",
                                tint = Color.Gray
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF4285F4),
                            unfocusedBorderColor = Color.LightGray
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                
                // Filter Tabs
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            onClick = { selectedStatus = null },
                            label = { Text("All") },
                            selected = selectedStatus == null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4285F4),
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            onClick = { selectedStatus = "Pending" },
                            label = { Text("Pending") },
                            selected = selectedStatus == "Pending",
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFFF9800),
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            onClick = { selectedStatus = "Approved" },
                            label = { Text("Approved") },
                            selected = selectedStatus == "Approved",
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFF4CAF50),
                                selectedLabelColor = Color.White
                            )
                        )
                        FilterChip(
                            onClick = { selectedStatus = "Rejected" },
                            label = { Text("Rejected") },
                            selected = selectedStatus == "Rejected",
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color(0xFFF44336),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                
                // Expenses List
                if (filteredExpenses.isNotEmpty()) {
                    items(filteredExpenses) { expense ->
                        ModernExpenseCard(
                            expense = expense,
                            onNavigateToExpenseChat = { expenseId ->
                                onNavigateToExpenseChat(expenseId)
                            },
                            onNavigateToReview = { expenseId ->
                                onNavigateToReview(expenseId)
                            },
                            onNavigateToDetail = { expenseId ->
                                onNavigateToDetail(expenseId)
                            }
                        )
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🔍 No Expenses Found",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Gray
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No expenses found for this department",
                                    fontSize = 14.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModernExpenseCard(
    expense: DetailedExpense,
    onNavigateToExpenseChat: (String) -> Unit = {},
    onNavigateToReview: (String) -> Unit = {},
    onNavigateToDetail: (String) -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .let { base ->
                when (expense.status) {
                    ExpenseStatus.PENDING -> base.clickable { onNavigateToReview(expense.id) }
                    ExpenseStatus.APPROVED -> base.clickable { onNavigateToDetail(expense.id) }
                    else -> base
                }
            },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Top row: Amount (left) and date + status + chat (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Amount
                Text(
                    text = FormatUtils.formatCurrency(expense.amount),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                Text(
                        text = expense.date?.let { FormatUtils.formatDate(it) } ?: "No date",
                        fontSize = 12.sp,
                    color = Color.Gray
                )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Softer status pill with icon
                        val statusBg: Color
                        val statusFg: Color
                        val statusLabel: String
                        val statusIcon = when (expense.status) {
                            ExpenseStatus.APPROVED -> {
                                statusBg = Color(0xFFE8F5E9); statusFg = Color(0xFF4CAF50); statusLabel = "Approved"; Icons.Default.CheckCircle
                            }
                            ExpenseStatus.PENDING -> {
                                statusBg = Color(0xFFFFF3E0); statusFg = Color(0xFFFF9800); statusLabel = "Pending"; Icons.Default.Info
                            }
                            ExpenseStatus.REJECTED -> {
                                statusBg = Color(0xFFFFEBEE); statusFg = Color(0xFFD32F2F); statusLabel = "Rejected"; Icons.Default.Close
                            }
                            ExpenseStatus.DRAFT -> {
                                statusBg = Color(0xFFE0E0E0); statusFg = Color(0xFF616161); statusLabel = "Draft"; Icons.Default.Edit
                            }
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = statusBg),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(statusIcon, contentDescription = null, tint = statusFg, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(statusLabel, color = statusFg, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        // Attachment indicator
                        if (expense.attachmentUrl.isNotEmpty() || expense.attachmentFileName.isNotEmpty()) {
                            Icon(
                                Icons.Default.AttachFile,
                                contentDescription = "Has attachment",
                                tint = Color(0xFF1976D2),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        
                        // Chat bubble
                        if (expense.status == ExpenseStatus.PENDING) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE3F2FD))
                                    .clickable { onNavigateToExpenseChat(expense.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chat,
                                    contentDescription = "Chat",
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Description - below the amount/date
            if (expense.description.isNotEmpty()) {
                Text(
                    text = expense.description,
                    fontSize = 14.sp,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // Category - below description
            if (expense.category.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Payment,
                        contentDescription = "Category",
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = expense.category,
                        fontSize = 13.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            // Bottom row: Submitted By (left) and Mode of Payment (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Submitted By - left side
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Submitted by",
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Submitted by: ${expense.by}",
                        fontSize = 12.sp,
                        color = Color.Black
                    )
                }
                
                // Mode of Payment - right side
                if (expense.modeOfPayment.isNotEmpty()) {
                    val paymentLabel = when (expense.modeOfPayment.lowercase()) {
                        "cash" -> "By cash"
                        "upi" -> "By UPI"
                        "check", "cheque" -> "By Cheque"
                        else -> "By ${expense.modeOfPayment}"
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Payment,
                            contentDescription = "Payment mode",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = paymentLabel,
                            fontSize = 12.sp,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}