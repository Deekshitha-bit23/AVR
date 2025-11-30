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
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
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
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.model.UserRole
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.rememberDatePickerState
import java.util.Date
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Calendar
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

// Reusable composable for truncated text with popup
@Composable
private fun TruncatedTextWithPopup(
    text: String,
    maxLength: Int = 10,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.Black,
    modifier: Modifier = Modifier
) {
    var showPopup by remember { mutableStateOf(false) }
    val shouldTruncate = text.length > maxLength
    val displayText = if (shouldTruncate) text.take(maxLength) else text
    
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayText,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = color
        )
        if (shouldTruncate) {
            Text(
                text = "...",
                fontSize = fontSize,
                fontWeight = fontWeight,
                color = color,
                modifier = Modifier
                    .clickable { showPopup = true }
                    .padding(start = 2.dp)
            )
        }
    }
    
    // Popup dialog to show full text
    if (showPopup) {
        Dialog(
            onDismissRequest = { showPopup = false },
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = text,
                        fontSize = 16.sp,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showPopup = false }) {
                            Text(
                                text = "Close",
                                color = Color(0xFF007AFF),
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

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
    approverProjectViewModel: ApproverProjectViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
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
    val authState by authViewModel.authState.collectAsState()
    
    // Load project data to get phases - only if not already loaded
    LaunchedEffect(projectId) {
        val currentPhases = approverProjectViewModel.allPhases.value
        val currentPhaseBreakdowns = approverProjectViewModel.phaseBreakdowns.value
        // Check if we need to load - if phases are empty or phase breakdowns are empty for this project
        if (currentPhases.isEmpty() || currentPhaseBreakdowns.isEmpty()) {
            approverProjectViewModel.loadProjectBudgetSummary(projectId)
        }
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
    
    // Extract phaseId from department name if it's in format "phaseId_departmentName"
    // This is used to filter budget and expenses to only show data from that specific phase
    val extractedPhaseId = remember(departmentName, allPhases) {
        if (departmentName.contains("_") && !isPhaseSpecificOthers) {
            // Extract phaseId from format "phaseId_departmentName"
            val parts = departmentName.split("_", limit = 2)
            if (parts.size == 2) {
                val possiblePhaseId = parts[0]
                // Verify this is actually a phaseId by checking if it exists in allPhases
                val phaseExists = allPhases.any { it.id == possiblePhaseId }
                if (phaseExists) {
                    possiblePhaseId
                } else {
                    null
                }
            } else {
                null
            }
        } else {
            null
        }
    }
    
    // Extract the display department name (without phaseId prefix)
    val displayDepartmentName = remember(departmentName, extractedPhaseId) {
        if (extractedPhaseId != null) {
            // Remove the phaseId prefix to get the actual department name
            departmentName.substringAfter("${extractedPhaseId}_")
        } else {
            // Use FormatUtils to extract display name (handles backward compatibility)
            FormatUtils.getDepartmentDisplayName(departmentName)
        }
    }
    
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
                // If we have an extracted phaseId, filter by both department name AND phaseId
                reportData.detailedExpenses.filter { expense ->
                    val departmentMatches = expense.department.equals(departmentName, ignoreCase = true)
                    if (extractedPhaseId != null) {
                        // Filter by both department name and phaseId to show only expenses from this specific phase
                        departmentMatches && expense.phaseId.equals(extractedPhaseId, ignoreCase = true)
                    } else {
                        departmentMatches
                    }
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
    // If extractedPhaseId is present, only show budget from that specific phase
    val departmentBudget = remember(departmentName, phaseBreakdowns, currentProject, isPhaseSpecificOthers, extractedPhaseId) {
        if (departmentName == "Others" || isPhaseSpecificOthers) {
            // "Others" has no budget allocated (deleted departments)
            0.0
        } else {
            var totalBudget = 0.0
            
            // If we have an extracted phaseId, only show budget from that specific phase
            if (extractedPhaseId != null) {
                Log.d("DepartmentDetailScreen", "🔍 Looking for budget - phaseId: $extractedPhaseId, departmentName: $departmentName, displayName: $displayDepartmentName")
                
                // First, try to get it directly from the phase (most reliable)
                val specificPhase = allPhases.find { it.id == extractedPhaseId }
                if (specificPhase != null) {
                    Log.d("DepartmentDetailScreen", "📋 Phase found: ${specificPhase.phaseName}, departments: ${specificPhase.departments.keys}")
                    // The phase.departments map has keys in format "phaseId_departmentName"
                    // Our departmentName is also in format "phaseId_departmentName", so match directly
                    specificPhase.departments.forEach { (deptKey, budget) ->
                        Log.d("DepartmentDetailScreen", "  Checking: '$deptKey' == '$departmentName'")
                        if (deptKey.trim().equals(departmentName.trim(), ignoreCase = true)) {
                            totalBudget = budget
                            Log.d("DepartmentDetailScreen", "✅ Found budget directly from phase: ${specificPhase.phaseName} - $deptKey: ₹$budget")
                        }
                    }
                } else {
                    Log.d("DepartmentDetailScreen", "⚠️ Phase not found for phaseId: $extractedPhaseId")
                }
                
                // If not found directly, try phase breakdown (might have display names)
                if (totalBudget == 0.0) {
                    val specificPhaseBreakdown = phaseBreakdowns.find { it.phaseId == extractedPhaseId }
                    if (specificPhaseBreakdown != null) {
                        Log.d("DepartmentDetailScreen", "📋 Phase breakdown found: ${specificPhaseBreakdown.phaseTitle}, departments: ${specificPhaseBreakdown.departments.map { it.department }}")
                        // The department name in phaseBreakdown might be in display format or full format
                        // Try matching both the full format and the display format
                        specificPhaseBreakdown.departments.forEach { dept ->
                            val deptName = dept.department.trim()
                            val displayName = displayDepartmentName.trim()
                            Log.d("DepartmentDetailScreen", "  Checking breakdown: '$deptName' == '$departmentName' or '$displayName'")
                            // Match by full format OR display format
                            if (deptName.equals(departmentName.trim(), ignoreCase = true) ||
                                deptName.equals(displayName, ignoreCase = true)) {
                                totalBudget = dept.budgetAllocated
                                Log.d("DepartmentDetailScreen", "✅ Found budget in phase breakdown (${specificPhaseBreakdown.phaseTitle}): ${dept.department}: ₹${dept.budgetAllocated}")
                            }
                        }
                    } else {
                        Log.d("DepartmentDetailScreen", "⚠️ Phase breakdown not found for phaseId: $extractedPhaseId")
                    }
                }
                
                if (totalBudget == 0.0) {
                    Log.d("DepartmentDetailScreen", "❌ No budget found for phaseId: $extractedPhaseId, departmentName: $departmentName")
                }
            } else {
                // No phaseId extracted - show budget from all phases (backward compatibility)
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
    
    // Debug logging - removed to improve performance
    
    // Filter state
    var selectedStatus by remember { mutableStateOf<String?>("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showFilterDialog by remember { mutableStateOf(false) }
    
    // Sort state
    var sortBy by remember { mutableStateOf<String?>(null) }
    var showSortDialog by remember { mutableStateOf(false) }
    
    // Date range state
    var dateRangeEnabled by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    val startDatePickerState = rememberDatePickerState()
    val endDatePickerState = rememberDatePickerState()
    
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    
    // Filtered and sorted expenses
    val filteredExpenses = remember(
        departmentExpenses, 
        selectedStatus, 
        searchQuery, 
        dateRangeEnabled, 
        startDate, 
        endDate,
        sortBy
    ) {
        var filtered = departmentExpenses.filter { expense ->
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
            
            // Date range filter
            val dateMatch = if (dateRangeEnabled && (startDate != null || endDate != null)) {
                val expenseDate = expense.date?.toDate()
                if (expenseDate != null) {
                    val afterStart = startDate == null || !expenseDate.before(startDate)
                    val beforeEnd = endDate == null || !expenseDate.after(endDate)
                    afterStart && beforeEnd
                } else {
                    false
                }
            } else {
                true
            }
            
            statusMatch && searchMatch && dateMatch
        }
        
        // Sort expenses
        filtered = when (sortBy) {
            "Amount (High to Low)" -> filtered.sortedByDescending { it.amount }
            "Amount (Low to High)" -> filtered.sortedBy { it.amount }
            "Date (Newest First)" -> filtered.sortedByDescending { it.date?.toDate() ?: Date(0) }
            "Date (Oldest First)" -> filtered.sortedBy { it.date?.toDate() ?: Date(0) }
            "Status" -> filtered.sortedBy { it.status.name }
            else -> filtered
        }
        
        // Debug logging
        Log.d("DepartmentDetailScreen", "🔍 Filtering expenses:")
        Log.d("DepartmentDetailScreen", "  Total department expenses: ${departmentExpenses.size}")
        Log.d("DepartmentDetailScreen", "  Selected status filter: $selectedStatus")
        Log.d("DepartmentDetailScreen", "  Search query: '$searchQuery'")
        Log.d("DepartmentDetailScreen", "  Date range enabled: $dateRangeEnabled")
        Log.d("DepartmentDetailScreen", "  Sort by: $sortBy")
        Log.d("DepartmentDetailScreen", "  Filtered result: ${filtered.size} expenses")
        
        filtered
    }
    
    // Optimize loading - only load if data is empty and not already loading
    LaunchedEffect(projectId) {
        if (reportData.detailedExpenses.isEmpty() && !isLoading) {
            reportsViewModel.loadReportsForProject(projectId)
        }
        // Only load projects if not already loaded
        if (projects.isEmpty()) {
            projectViewModel.loadProjects()
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
    ) {
        // Top Bar - Center aligned to match reference image
        CenterAlignedTopAppBar(
            title = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        TruncatedTextWithPopup(
                            text = if (isPhaseSpecificOthers) "Others" else displayDepartmentName,
                            maxLength = 10,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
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
                                        // If we have an extracted phaseId, only get budget from that specific phase
                                        // Otherwise, calculate total budget across all phases for this department
                                        val phases = approverProjectViewModel.getPhasesForProject(projectId)
                                        val totalBudget = if (extractedPhaseId != null) {
                                            // Only get budget from the specific phase
                                            val specificPhase = phases.find { it.id == extractedPhaseId }
                                            // The phase.departments map has keys in format "phaseId_departmentName"
                                            // We need to find the department that matches our departmentName
                                            specificPhase?.departments?.entries?.firstOrNull { (deptKey, _) ->
                                                deptKey.trim().equals(departmentName.trim(), ignoreCase = true)
                                            }?.value ?: 0.0
                                        } else {
                                            // Sum across all phases (backward compatibility)
                                            phases.sumOf { phase ->
                                                phase.departments[departmentName] ?: 0.0
                                            }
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
            LaunchedEffect(showEditBudgetSheet, departmentName, extractedPhaseId) {
                if (showEditBudgetSheet) {
                    try {
                        val phases = approverProjectViewModel.getPhasesForProject(projectId)
                        val totalBudget = if (extractedPhaseId != null) {
                            // Only get budget from the specific phase
                            val specificPhase = phases.find { it.id == extractedPhaseId }
                            // The phase.departments map has keys in format "phaseId_departmentName"
                            // We need to find the department that matches our departmentName
                            specificPhase?.departments?.entries?.firstOrNull { (deptKey, _) ->
                                deptKey.trim().equals(departmentName.trim(), ignoreCase = true)
                            }?.value ?: 0.0
                        } else {
                            // Sum across all phases (backward compatibility)
                            phases.sumOf { phase ->
                                // Use case-insensitive matching
                                phase.departments.entries.firstOrNull { 
                                    it.key.trim().equals(departmentName.trim(), ignoreCase = true) 
                                }?.value ?: 0.0
                            }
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
                                        // If we have an extracted phaseId, update only that specific phase
                                        // Otherwise, update all phases (backward compatibility)
                                        val result = if (extractedPhaseId != null) {
                                            // Extract the actual department name (without phaseId prefix)
                                            val actualDepartmentName = displayDepartmentName
                                            approverProjectViewModel.updateDepartmentBudget(
                                                projectId = projectId,
                                                phaseId = extractedPhaseId,
                                                departmentName = departmentName, // Pass full format for matching
                                                newBudget = budgetValue
                                            )
                                        } else {
                                            // Update in all phases (backward compatibility)
                                            approverProjectViewModel.updateDepartmentBudgetInAllPhases(
                                                projectId = projectId,
                                                departmentName = departmentName,
                                                newBudget = budgetValue
                                            )
                                        }
                                        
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
                            text = "Edit budget for $displayDepartmentName",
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
        
        // Skip loading screen for Production Head users - show content directly
        if (isLoading && authState.user?.role != UserRole.PRODUCTION_HEAD) {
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
                            
                            // Budget Utilization Section - Single continuous bar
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
                                // Single continuous progress bar
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE0E0E0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(minOf((budgetUtilization / 100.0).coerceIn(0.0, 1.0)).toFloat())
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF34C759))
                                    )
                                }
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
                
                // Search Bar with Filter & Sort button
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Search expenses...", color = Color(0xFF999999)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = Color(0xFF999999)
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF4285F4),
                                unfocusedBorderColor = Color(0xFFE0E0E0),
                                unfocusedContainerColor = Color(0xFFF5F5F5),
                                focusedContainerColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = { showFilterDialog = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE3F2FD)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.FilterList,
                                    contentDescription = "Filter & Sort",
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "Filter & Sort",
                                    color = Color(0xFF1976D2),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                }
                
                // Filter Chips with amounts
                item {
                    val approvedAmount = departmentExpenses
                        .filter { it.status == ExpenseStatus.APPROVED }
                        .sumOf { it.amount }
                    val pendingAmount = departmentExpenses
                        .filter { it.status == ExpenseStatus.PENDING }
                        .sumOf { it.amount }
                    val rejectedAmount = departmentExpenses
                        .filter { it.status == ExpenseStatus.REJECTED }
                        .sumOf { it.amount }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Approved Chip
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFE8F5E9)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF4CAF50))
                                    )
                                    Text(
                                        "Approved",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.Black
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    FormatUtils.formatCurrency(approvedAmount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50)
                                )
                            }
                        }
                        
                        // Pending Chip
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFFF3E0)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFF9800))
                                    )
                                    Text(
                                        "Pending",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.Black
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    FormatUtils.formatCurrency(pendingAmount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFF9800)
                                )
                            }
                        }
                        
                        // Rejected Chip
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFFFEBEE)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFF44336))
                                    )
                                    Text(
                                        "Rejected",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.Black
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    FormatUtils.formatCurrency(rejectedAmount),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF44336)
                                )
                            }
                        }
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
        
        // Filter & Sort Dialog - Overlay on top
        if (showFilterDialog) {
            FilterSortDialog(
                selectedStatus = selectedStatus ?: "All",
                onStatusSelected = { selectedStatus = it },
                sortBy = sortBy,
                onSortSelected = { sortBy = it },
                showSortDialog = showSortDialog,
                onShowSortDialog = { showSortDialog = it },
                dateRangeEnabled = dateRangeEnabled,
                onDateRangeEnabledChanged = { dateRangeEnabled = it },
                startDate = startDate,
                endDate = endDate,
                onStartDateSelected = { 
                    startDate = it
                    showStartDatePicker = false
                },
                onEndDateSelected = { 
                    endDate = it
                    showEndDatePicker = false
                },
                showStartDatePicker = showStartDatePicker,
                showEndDatePicker = showEndDatePicker,
                onShowStartDatePicker = { showStartDatePicker = it },
                onShowEndDatePicker = { showEndDatePicker = it },
                onDismiss = { showFilterDialog = false },
                dateFormatter = dateFormatter
            )
        }
        
        // Start Date Picker - Overlay on top
        if (showStartDatePicker) {
            DatePickerDialog(
                title = "Select Start Date",
                datePickerState = startDatePickerState,
                onDateSelected = { date ->
                    startDate = date
                    showStartDatePicker = false
                },
                onDismiss = { showStartDatePicker = false }
            )
        }
        
        // End Date Picker - Overlay on top
        if (showEndDatePicker) {
            DatePickerDialog(
                title = "Select End Date",
                datePickerState = endDatePickerState,
                onDateSelected = { date ->
                    endDate = date
                    showEndDatePicker = false
                },
                onDismiss = { showEndDatePicker = false }
            )
        }
    }
}

@Composable
private fun FilterSortDialog(
    selectedStatus: String,
    onStatusSelected: (String) -> Unit,
    sortBy: String?,
    onSortSelected: (String?) -> Unit,
    showSortDialog: Boolean,
    onShowSortDialog: (Boolean) -> Unit,
    dateRangeEnabled: Boolean,
    onDateRangeEnabledChanged: (Boolean) -> Unit,
    startDate: Date?,
    endDate: Date?,
    onStartDateSelected: (Date) -> Unit,
    onEndDateSelected: (Date) -> Unit,
    showStartDatePicker: Boolean,
    showEndDatePicker: Boolean,
    onShowStartDatePicker: (Boolean) -> Unit,
    onShowEndDatePicker: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    dateFormatter: SimpleDateFormat
) {
    // Overlay background
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { onDismiss() }
    ) {
        // Dialog card positioned below the Filter & Sort button (right side, below search bar)
        Card(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(280.dp)
                .padding(top = 200.dp, end = 16.dp) // Position below search bar area, aligned to right
                .clickable(enabled = false) { }, // Prevent click propagation
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clickable(enabled = false) { } // Prevent click propagation
            ) {
                // Status Section - Blur when sort dialog is open
                Column(
                    modifier = Modifier
                        .alpha(if (showSortDialog) 0.3f else 1f)
                        .clickable(enabled = !showSortDialog) { }
                ) {
                    Text(
                        text = "Status",
                        fontSize = 14.sp,
                        color = Color(0xFF999999),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    // Status Options - Close dialog when status is selected
                    StatusOption("All", selectedStatus == "All") { 
                        onStatusSelected("All")
                        onDismiss()
                    }
                    StatusOption("Pending", selectedStatus == "Pending") { 
                        onStatusSelected("Pending")
                        onDismiss()
                    }
                    StatusOption("Approved", selectedStatus == "Approved") { 
                        onStatusSelected("Approved")
                        onDismiss()
                    }
                    StatusOption("Rejected", selectedStatus == "Rejected") { 
                        onStatusSelected("Rejected")
                        onDismiss()
                    }
                }
                
                // Divider
                Divider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Color(0xFFE0E0E0),
                    thickness = 1.dp
                )
                
                // Sort by Section
                if (!showSortDialog) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onShowSortDialog(true) }
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (sortBy != null) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = "Sort by",
                                fontSize = 14.sp,
                                color = Color.Black
                            )
                        }
                    }
                } else {
                    // Sort Options - Inline when sort dialog is open
                    Column {
                        // Sort by Header with checkmark
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Sort by",
                                    fontSize = 14.sp,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        
                        // Sort Options
                        val sortOptions = listOf(
                            "Date (Newest First)" to Icons.Default.DateRange,
                            "Date (Oldest First)" to Icons.Default.DateRange,
                            "Amount (High to Low)" to Icons.Default.ArrowDownward,
                            "Amount (Low to High)" to Icons.Default.ArrowUpward,
                            "Status" to Icons.Default.Label
                        )
                        
                        sortOptions.forEach { (option, icon) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { 
                                        onSortSelected(option)
                                        onShowSortDialog(false)
                                        onDismiss() // Close the main dialog
                                    }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (sortBy == option) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF1976D2),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = option,
                                        fontSize = 14.sp,
                                        color = Color.Black
                                    )
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = Color(0xFF999999),
                                    modifier = Modifier.size(18.dp)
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
private fun StatusOption(
    status: String,
    isSelected: Boolean,
    onSelected: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelected(status) }
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = status,
            fontSize = 14.sp,
            color = Color.Black
        )
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF1976D2),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SortOptionsDialog(
    selectedSort: String?,
    onSortSelected: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.3f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .width(240.dp)
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                val sortOptions = listOf(
                    "Date (Newest First)" to Icons.Default.DateRange,
                    "Date (Oldest First)" to Icons.Default.DateRange,
                    "Amount (High to Low)" to Icons.Default.ArrowDownward,
                    "Amount (Low to High)" to Icons.Default.ArrowUpward,
                    "Status" to Icons.Default.Label
                )
                
                sortOptions.forEach { (option, icon) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSortSelected(option) }
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (selectedSort == option) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = option,
                                fontSize = 14.sp,
                                color = Color.Black
                            )
                        }
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = Color(0xFF999999),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialog(
    title: String,
    datePickerState: DatePickerState,
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        onDateSelected(Date(millis))
                    }
                }
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = title,
                    modifier = Modifier.padding(16.dp)
                )
            },
            showModeToggle = false
        )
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left side: Amount, Description, Sub Category, Submitted By
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Amount at top left (bold)
                Text(
                    text = FormatUtils.formatCurrency(expense.amount),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Description below amount
                if (expense.description.isNotEmpty()) {
                    TruncatedTextWithPopup(
                        text = expense.description,
                        maxLength = 10,
                        fontSize = 14.sp,
                        color = Color.Black,
                        fontWeight = FontWeight.Normal
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
                
                // Sub Category below description
                if (expense.category.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Label,
                            contentDescription = "Sub Category",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        TruncatedTextWithPopup(
                            text = expense.category,
                            maxLength = 10,
                            fontSize = 12.sp,
                            color = Color(0xFF999999),
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                
                // Submitted By below sub category
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Submitted By",
                        tint = Color(0xFF999999),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    TruncatedTextWithPopup(
                        text = expense.by.ifEmpty { "Unknown" },
                        maxLength = 10,
                        fontSize = 12.sp,
                        color = Color(0xFF999999),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
            
            // Right side: Status chip, Chat icon (for pending), Mode of payment, Attachment/Proof icons
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1f)
            ) {
                // Status chip at top right
                val statusBg: Color
                val statusFg: Color
                val statusLabel: String
                when (expense.status) {
                    ExpenseStatus.APPROVED -> {
                        statusBg = Color(0xFFE8F5E9); statusFg = Color(0xFF4CAF50); statusLabel = "Approved"
                    }
                    ExpenseStatus.PENDING -> {
                        statusBg = Color(0xFFFFF3E0); statusFg = Color(0xFFFF9800); statusLabel = "Pending"
                    }
                    ExpenseStatus.REJECTED -> {
                        statusBg = Color(0xFFFFEBEE); statusFg = Color(0xFFD32F2F); statusLabel = "Rejected"
                    }
                    ExpenseStatus.DRAFT -> {
                        statusBg = Color(0xFFE0E0E0); statusFg = Color(0xFF616161); statusLabel = "Draft"
                    }
                }
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = statusBg),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusFg)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = statusLabel,
                            color = statusFg,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Chat icon for pending expenses
                if (expense.status == ExpenseStatus.PENDING) {
                    IconButton(
                        onClick = { onNavigateToExpenseChat(expense.id) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Chat",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                
                // Mode of payment with icons
                if (expense.modeOfPayment.isNotEmpty()) {
                    val paymentLabel = when (expense.modeOfPayment.lowercase()) {
                        "cash" -> "By cash"
                        "upi" -> "By UPI"
                        "check", "cheque" -> "By Cheque"
                        else -> "By ${expense.modeOfPayment}"
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$",
                            fontSize = 12.sp,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Bold
                        )
                        TruncatedTextWithPopup(
                            text = paymentLabel,
                            maxLength = 10,
                            fontSize = 12.sp,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Normal
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    // Attachment and Payment Proof icons
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Payment Proof Icon (if exists)
                        if (expense.paymentProofUrl.isNotEmpty()) {
                            val context = LocalContext.current
                            Icon(
                                Icons.Default.Image,
                                contentDescription = "Payment Proof",
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        com.deeksha.avr.utils.ImageUriHelper.openFirebaseStorageFile(
                                            context = context,
                                            storageUrl = expense.paymentProofUrl,
                                            fileName = expense.paymentProofFileName,
                                            onError = { error ->
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "Error: $error",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                    }
                            )
                        }
                        
                        // Attachment Icon (if exists)
                        if (expense.attachmentUrl.isNotEmpty()) {
                            val context = LocalContext.current
                            val attachmentIcon = if (expense.attachmentFileName.contains(".jpg", ignoreCase = true) ||
                                expense.attachmentFileName.contains(".jpeg", ignoreCase = true) ||
                                expense.attachmentFileName.contains(".png", ignoreCase = true) ||
                                expense.attachmentFileName.contains("image", ignoreCase = true)) {
                                Icons.Default.Image
                            } else {
                                Icons.Default.Description
                            }
                            
                            val attachmentColor = if (attachmentIcon == Icons.Default.Image) {
                                Color(0xFF4CAF50)
                            } else {
                                Color(0xFF2196F3)
                            }
                            
                            Icon(
                                attachmentIcon,
                                contentDescription = "Attachment",
                                tint = attachmentColor,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable {
                                        com.deeksha.avr.utils.ImageUriHelper.openFirebaseStorageFile(
                                            context = context,
                                            storageUrl = expense.attachmentUrl,
                                            fileName = expense.attachmentFileName,
                                            onError = { error ->
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "Error: $error",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        )
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}