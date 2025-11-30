package com.deeksha.avr.ui.view.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.Expense
import com.deeksha.avr.model.ExpenseStatus
import com.deeksha.avr.model.Phase
import com.deeksha.avr.viewmodel.ExpenseViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.utils.ImageUriHelper
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllExpensesScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    onNavigateToExpenseChat: (String) -> Unit = {},
    onEditExpense: (String) -> Unit = {},
    expenseViewModel: ExpenseViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel()
) {
    val expenses by expenseViewModel.expenses.collectAsState()
    val isLoading by expenseViewModel.isLoading.collectAsState()
    val error by expenseViewModel.error.collectAsState()
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(projectId) {
        println("🔍 AllExpensesScreen: Loading expenses for project: $projectId")
        expenseViewModel.loadProjectExpenses(projectId)
        projectViewModel.loadProjects()
        
        // Load phases using ProjectViewModel
        scope.launch {
            try {
                // Wait for projects to load
                kotlinx.coroutines.delay(300)
                val project = projectViewModel.projects.value.find { it.id == projectId }
                if (project != null) {
                    // Get phases from ExpenseViewModel which has access to ProjectRepository
                    expenseViewModel.setSelectedProject(project)
                    // Wait a bit for phases to load
                    kotlinx.coroutines.delay(1000)
                } else {
                    // Retry if project not found
                    kotlinx.coroutines.delay(500)
                    val retryProject = projectViewModel.projects.value.find { it.id == projectId }
                    if (retryProject != null) {
                        expenseViewModel.setSelectedProject(retryProject)
                        kotlinx.coroutines.delay(1000)
                    }
                }
            } catch (e: Exception) {
                println("⚠️ AllExpensesScreen: Error loading phases: ${e.message}")
            }
        }
        
        // Add a timeout to prevent infinite loading
        kotlinx.coroutines.delay(10000) // 10 seconds timeout
        if (isLoading) {
            println("⚠️ AllExpensesScreen: Loading timeout reached")
        }
    }
    
    // Get phases from ExpenseViewModel
    val phases by expenseViewModel.phases.collectAsState()
    val allPhasesState = remember(phases) { phases }
    
    // Debug logging for phases
    LaunchedEffect(allPhasesState.size) {
        println("🔍 AllExpensesScreen: Loaded ${allPhasesState.size} phases")
        allPhasesState.forEach { phase ->
            println("  - Phase: ${phase.id} -> ${phase.phaseName}")
        }
    }
    
    // Debug logging
    LaunchedEffect(expenses.size, isLoading, error) {
        println("🔍 AllExpensesScreen: expenses.size=${expenses.size}, isLoading=$isLoading, error=$error")
    }
    
    // Search and filter state
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("All") }
    
    // Filter & Sort modal state
    var showFilterModal by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedDepartment by remember { mutableStateOf("All") }
    var selectedStatus by remember { mutableStateOf("All") }
    var dateRangeEnabled by remember { mutableStateOf(true) }
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    
    // Get unique departments and categories from expenses
    val uniqueDepartments = remember(expenses) {
        expenses.map { it.department }.distinct().filter { it.isNotEmpty() }.sorted()
    }
    val uniqueCategories = remember(expenses) {
        expenses.map { it.category }.distinct().filter { it.isNotEmpty() }.sorted()
    }
    
    // Filter expenses based on search query, filter type, and advanced filters
    val filteredExpenses = remember(expenses, searchQuery, selectedFilter, selectedCategory, selectedDepartment, selectedStatus, startDate, endDate, dateRangeEnabled) {
        expenses.filter { expense ->
            // Search filter
            val matchesSearch = when (selectedFilter) {
                "Amount" -> {
                    val amountStr = FormatUtils.formatCurrency(expense.amount)
                    amountStr.contains(searchQuery, ignoreCase = true) ||
                    expense.amount.toString().contains(searchQuery, ignoreCase = true)
                }
                "Description" -> {
                    expense.description.contains(searchQuery, ignoreCase = true) ||
                    expense.department.contains(searchQuery, ignoreCase = true)
                }
                "Category" -> {
                    expense.category.contains(searchQuery, ignoreCase = true)
                }
                else -> { // "All"
                    expense.description.contains(searchQuery, ignoreCase = true) ||
                    expense.department.contains(searchQuery, ignoreCase = true) ||
                    expense.category.contains(searchQuery, ignoreCase = true) ||
                    FormatUtils.formatCurrency(expense.amount).contains(searchQuery, ignoreCase = true) ||
                    expense.amount.toString().contains(searchQuery, ignoreCase = true)
                }
            }
            
            // Advanced filters
            val matchesCategory = selectedCategory == "All" || expense.category == selectedCategory
            val matchesDepartment = selectedDepartment == "All" || expense.department == selectedDepartment
            val matchesStatus = selectedStatus == "All" || when (selectedStatus) {
                "Approved" -> expense.status == ExpenseStatus.APPROVED
                "Pending" -> expense.status == ExpenseStatus.PENDING
                "Rejected" -> expense.status == ExpenseStatus.REJECTED
                else -> true
            }
            
            // Date range filter
            val matchesDateRange = if (dateRangeEnabled && (startDate != null || endDate != null)) {
                expense.date?.toDate()?.let { expenseDate ->
                    val afterStart = startDate == null || expenseDate >= startDate
                    val beforeEnd = endDate == null || expenseDate <= endDate
                    afterStart && beforeEnd
                } ?: true
            } else {
                true
            }
            
            (matchesSearch || searchQuery.isEmpty()) && matchesCategory && matchesDepartment && matchesStatus && matchesDateRange
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F8F8))
    ) {
        // Top Bar - iOS style with Close button and Filter icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Close button
            TextButton(onClick = onNavigateBack) {
                Text(
                    text = "Close",
                    fontSize = 17.sp,
                    color = Color(0xFF007AFF),
                    fontWeight = FontWeight.Medium
                )
            }
            
            // Title
            Text(
                    text = "All Expenses",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
            )
            
            // Filter icon
            IconButton(onClick = { showFilterModal = true }) {
                Icon(
                    Icons.Default.FilterList,
                    contentDescription = "Filter",
                    tint = Color(0xFF007AFF)
                )
            }
        }
        
        // Search Bar
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            color = Color(0xFFF5F5F5),
            shape = RoundedCornerShape(8.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        text = "Search expenses...",
                        fontSize = 14.sp,
                        color = Color(0xFF999999)
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF999999),
                        modifier = Modifier.size(20.dp)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color(0xFFF5F5F5),
                    unfocusedContainerColor = Color(0xFFF5F5F5),
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true
            )
        }
        
        // Filter Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // All filter
            Box(modifier = Modifier.weight(1f)) {
                FilterTab(
                    text = "All",
                    isSelected = selectedFilter == "All",
                    onClick = { selectedFilter = "All" },
                    showDivider = false
                )
            }
            
            // Amount filter
            Box(modifier = Modifier.weight(1f)) {
                FilterTab(
                    text = "Amount",
                    isSelected = selectedFilter == "Amount",
                    onClick = { selectedFilter = "Amount" },
                    showDivider = true
                )
            }
            
            // Description filter
            Box(modifier = Modifier.weight(1f)) {
                FilterTab(
                    text = "Description",
                    isSelected = selectedFilter == "Description",
                    onClick = { selectedFilter = "Description" },
                    showDivider = true
                )
            }
            
            // Category filter
            Box(modifier = Modifier.weight(1f)) {
                FilterTab(
                    text = "Category",
                    isSelected = selectedFilter == "Category",
                    onClick = { selectedFilter = "Category" },
                    showDivider = true
                )
            }
        }
        
        if (error != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Error loading expenses",
                        fontSize = 16.sp,
                        color = Color.Red,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = error ?: "Unknown error",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { expenseViewModel.loadProjectExpenses(projectId) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
                    ) {
                        Text("Retry", color = Color.White)
                    }
                }
            }
        } else if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CircularProgressIndicator(color = Color(0xFF007AFF))
                    Text(
                        text = "Loading expenses...",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            }
        } else if (expenses.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "No expenses found",
                        fontSize = 18.sp,
                        color = Color.Black,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "This project doesn't have any expenses yet.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    // Debug button to create demo expenses
                    Button(
                        onClick = { 
                            expenseViewModel.addDemoExpenses(
                                projectId = projectId,
                                userId = "test_user", // You can get this from AuthViewModel
                                userName = "Test User"
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF))
                    ) {
                        Text("Create Demo Expenses (Debug)", color = Color.White)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    // White card container for all expenses
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp)
                        ) {
                            if (filteredExpenses.isEmpty() && searchQuery.isNotEmpty()) {
                                Text(
                                    text = "No expenses found",
                                    fontSize = 15.sp,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(vertical = 20.dp)
                                )
                            } else {
                                filteredExpenses.forEachIndexed { index, expense ->
                    ExpenseRowAllExpenses(
                        expense = expense,
                        allPhases = allPhasesState,
                                        onNavigateToChat = { onNavigateToExpenseChat(expense.id) },
                                        onEditExpense = { expenseId ->
                                            onEditExpense(expenseId)
                }
                                    )
                                    if (index < filteredExpenses.size - 1) {
                                        Spacer(modifier = Modifier.height(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // Filter & Sort Modal
        if (showFilterModal) {
            FilterSortModal(
                selectedCategory = selectedCategory,
                selectedDepartment = selectedDepartment,
                selectedStatus = selectedStatus,
                dateRangeEnabled = dateRangeEnabled,
                startDate = startDate,
                endDate = endDate,
                uniqueCategories = uniqueCategories,
                uniqueDepartments = uniqueDepartments,
                onCategorySelected = { selectedCategory = it },
                onDepartmentSelected = { selectedDepartment = it },
                onStatusSelected = { selectedStatus = it },
                onDateRangeToggled = { dateRangeEnabled = it },
                onStartDateSelected = { startDate = it },
                onEndDateSelected = { endDate = it },
                onClearAllFilters = {
                    selectedCategory = "All"
                    selectedDepartment = "All"
                    selectedStatus = "All"
                    dateRangeEnabled = true
                    startDate = null
                    endDate = null
                },
                onDismiss = { showFilterModal = false }
            )
        }
    }
}

@Composable
private fun ExpenseRowAllExpenses(
    expense: Expense,
    allPhases: List<Phase> = emptyList(),
    onNavigateToChat: () -> Unit = {},
    onEditExpense: (String) -> Unit = {}
) {
    val statusColor = when (expense.status) {
        ExpenseStatus.APPROVED -> Color(0xFF34C759) // Green
        ExpenseStatus.PENDING -> Color(0xFFFF9800) // Orange
        ExpenseStatus.REJECTED -> Color(0xFFFF3B30) // Red
        else -> Color(0xFF999999) // Gray
    }
    
    val formattedDate = FormatUtils.formatDateLong(expense.date)
    val paymentMethod = when (expense.modeOfPayment.lowercase()) {
        "cash" -> "By cash"
        "upi" -> "By UPI"
        "check" -> "By check"
        else -> if (expense.modeOfPayment.isNotEmpty()) "By ${expense.modeOfPayment}" else ""
    }
    
    // Get phase name if available (for the light gray text on top)
    val phaseName = remember(expense.phaseId, allPhases) {
        if (expense.phaseId.isNotEmpty() && allPhases.isNotEmpty()) {
            val foundPhase = allPhases.find { 
                it.id.trim() == expense.phaseId.trim() 
            } ?: allPhases.find { 
                it.id.trim().equals(expense.phaseId.trim(), ignoreCase = true)
            }
            foundPhase?.phaseName?.takeIf { it.isNotEmpty() } ?: expense.description.take(15).ifEmpty { "Phase" }
        } else {
            expense.description.take(15).ifEmpty { "Phase" }
        }
    }
    
    val context = LocalContext.current
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left side: Status dot + Phase (blue) + Department + Payment + Category (all left-aligned)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top
            ) {
                // Status dot
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(statusColor, CircleShape)
                        .padding(top = 4.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    // Phase name in blue color
                    Text(
                        text = phaseName,
                        fontSize = 13.sp,
                        color = Color(0xFF007AFF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    // Department name
                    Text(
                        text = if (expense.department.isNotEmpty()) FormatUtils.getDepartmentDisplayName(expense.department) else "Department...",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    
                    // Payment method
                    if (paymentMethod.isNotEmpty()) {
                        Text(
                            text = paymentMethod,
                            fontSize = 12.sp,
                            color = Color(0xFF999999),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    
                    // Category
                    Text(
                        text = expense.category.ifEmpty { "Category..." },
                        fontSize = 12.sp,
                        color = Color(0xFF999999),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Right side: Amount + Attachment/Proof icons + Edit/Chat icons + Date (all right-aligned)
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.width(100.dp)
            ) {
                // Amount at top
                Text(
                    text = FormatUtils.formatCurrency(expense.amount),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.End
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Attachment and proof icons (below amount)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Attachment icon (blue if exists)
                    if (expense.attachmentUrl.isNotEmpty()) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = "Attachment",
                            modifier = Modifier
                                .size(18.dp)
                                .clickable {
                                    ImageUriHelper.openFirebaseStorageFile(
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
                                },
                            tint = Color(0xFF007AFF)
                        )
                    }
                    
                    // Payment proof icon (green if exists)
                            if (expense.paymentProofUrl.isNotEmpty()) {
                                Icon(
                                    Icons.Default.Image,
                                    contentDescription = "Payment Proof",
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable {
                                            ImageUriHelper.openFirebaseStorageFile(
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
                                },
                            tint = Color(0xFF34C759)
                                )
                    }
                            }
                            
                // Edit and Chat icons (below attachments, only for pending)
                if (expense.status == ExpenseStatus.PENDING) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Edit icon
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onEditExpense(expense.id) },
                            tint = Color(0xFFFF9800)
                        )
                        
                        // Chat icon
                                Icon(
                            Icons.Default.Chat,
                            contentDescription = "Chat",
                                    modifier = Modifier
                                        .size(18.dp)
                                .clickable { onNavigateToChat() },
                            tint = Color(0xFF007AFF)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Date at bottom right
                Text(
                    text = formattedDate,
                    fontSize = 12.sp,
                    color = Color(0xFF999999),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterSortModal(
    selectedCategory: String,
    selectedDepartment: String,
    selectedStatus: String,
    dateRangeEnabled: Boolean,
    startDate: Date?,
    endDate: Date?,
    uniqueCategories: List<String>,
    uniqueDepartments: List<String>,
    onCategorySelected: (String) -> Unit,
    onDepartmentSelected: (String) -> Unit,
    onStatusSelected: (String) -> Unit,
    onDateRangeToggled: (Boolean) -> Unit,
    onStartDateSelected: (Date) -> Unit,
    onEndDateSelected: (Date) -> Unit,
    onClearAllFilters: () -> Unit,
    onDismiss: () -> Unit
) {
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showDepartmentDropdown by remember { mutableStateOf(false) }
    var showStatusDropdown by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    
    val startDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = startDate?.time ?: System.currentTimeMillis()
    )
    val endDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = endDate?.time ?: System.currentTimeMillis()
    )
    
    val dateFormatter = remember { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault()) }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Title
            Text(
                text = "Filter & Sort",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                textAlign = TextAlign.Center
            )
            
            // Category Filter
            FilterDropdownRow(
                label = "",
                selectedValue = selectedCategory,
                options = listOf("All") + uniqueCategories,
                showDropdown = showCategoryDropdown,
                onToggleDropdown = { showCategoryDropdown = !showCategoryDropdown },
                onOptionSelected = {
                    onCategorySelected(it)
                    showCategoryDropdown = false
                }
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Department Filter
            FilterDropdownRow(
                label = "DEPARTMENT",
                selectedValue = selectedDepartment,
                options = listOf("All") + uniqueDepartments,
                showDropdown = showDepartmentDropdown,
                onToggleDropdown = { showDepartmentDropdown = !showDepartmentDropdown },
                onOptionSelected = {
                    onDepartmentSelected(it)
                    showDepartmentDropdown = false
                }
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Status Filter
            FilterDropdownRow(
                label = "STATUS",
                selectedValue = selectedStatus,
                options = listOf("All", "Approved", "Pending", "Rejected"),
                showDropdown = showStatusDropdown,
                onToggleDropdown = { showStatusDropdown = !showStatusDropdown },
                onOptionSelected = {
                    onStatusSelected(it)
                    showStatusDropdown = false
                }
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Date Range
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                                Text(
                    text = "Date Range",
                    fontSize = 13.sp,
                    color = Color(0xFF999999),
                                    fontWeight = FontWeight.Medium
                                )
                Switch(
                    checked = dateRangeEnabled,
                    onCheckedChange = onDateRangeToggled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF007AFF),
                        checkedTrackColor = Color(0xFF007AFF)
                    )
                )
            }
            
            if (dateRangeEnabled) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // Start Date
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStartDatePicker = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                                    Text(
                        text = "Start",
                        fontSize = 15.sp,
                        color = Color.Black
                    )
                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                                Text(
                            text = startDate?.let { dateFormatter.format(it) } ?: "10 Nov 2025",
                            fontSize = 14.sp,
                            color = Color(0xFF999999),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // End Date
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEndDatePicker = true },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "End",
                        fontSize = 15.sp,
                        color = Color.Black
                    )
                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = endDate?.let { dateFormatter.format(it) } ?: "10 Nov 2025",
                            fontSize = 14.sp,
                            color = Color(0xFF999999),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Clear All Filters button
            TextButton(
                onClick = {
                    onClearAllFilters()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Clear All Filters",
                    fontSize = 17.sp,
                    color = Color(0xFFFF3B30),
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    
    // Date Pickers
    if (showStartDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        startDatePickerState.selectedDateMillis?.let { millis ->
                            onStartDateSelected(Date(millis))
                        }
                        showStartDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(
                state = startDatePickerState,
                showModeToggle = false
            )
        }
    }
    
    if (showEndDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        endDatePickerState.selectedDateMillis?.let { millis ->
                            onEndDateSelected(Date(millis))
                        }
                        showEndDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(
                state = endDatePickerState,
                showModeToggle = false
            )
        }
    }
}

@Composable
private fun FilterDropdownRow(
    label: String,
    selectedValue: String,
    options: List<String>,
    showDropdown: Boolean,
    onToggleDropdown: () -> Unit,
    onOptionSelected: (String) -> Unit
) {
    Column {
        if (label.isNotEmpty()) {
                    Text(
                text = label,
                        fontSize = 13.sp,
                color = Color(0xFF999999),
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleDropdown() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = selectedValue,
                fontSize = 15.sp,
                color = Color.Black,
                fontWeight = FontWeight.Medium
            )
            
                        Icon(
                imageVector = if (showDropdown) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = Color(0xFF999999)
            )
        }
        
        // Dropdown menu
        if (showDropdown) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(8.dp)
            ) {
                Column {
                    options.forEach { option ->
                        TextButton(
                            onClick = { onOptionSelected(option) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = option,
                                fontSize = 15.sp,
                                color = if (option == selectedValue) Color(0xFF007AFF) else Color.Black,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                        }
                        if (option != options.last()) {
                            Divider(color = Color(0xFFE0E0E0), thickness = 0.5.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTab(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    showDivider: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showDivider) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(16.dp)
                    .background(Color(0xFFE0E0E0))
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        
        if (isSelected) {
            // Selected state - white card with shadow
            Card(
                modifier = Modifier.padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Text(
                    text = text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        } else {
            // Unselected state - plain text
            Text(
                text = text,
                fontSize = 14.sp,
                color = Color.Black,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
            )
        }
    }
}

