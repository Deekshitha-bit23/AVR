package com.deeksha.avr.ui.view.productionhead

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.DepartmentBudget
import com.deeksha.avr.model.User
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import android.widget.Toast
import androidx.compose.material.icons.filled.Add

// Draft model for building phases in the UI before saving
data class PhaseDraft(
    var phaseName: String = "",
    var start: Date? = null,
    var end: Date? = null,
    var departments: MutableList<DepartmentBudget> = mutableListOf(),
    var categories: MutableList<String> = mutableListOf()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectScreen(
    onNavigateBack: () -> Unit,
    onProjectCreated: () -> Unit,
    onNavigateToReview: (String, String, String, String, String, List<PhaseDraft>, User?, List<User>) -> Unit = { _, _, _, _, _, _, _, _ -> },
    viewModel: ProductionHeadViewModel = hiltViewModel()
) {
    var projectName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("INR") }
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    
    // Date picker states
    val startDatePickerState = rememberDatePickerState()
    val endDatePickerState = rememberDatePickerState()
    
    // Toast context
    val context = LocalContext.current
    
    // Team Assignment
    var selectedApprover by remember { mutableStateOf<User?>(null) }
    var selectedTeamMembers by remember { mutableStateOf<List<User>>(emptyList()) }
    var showApproverSearch by remember { mutableStateOf(false) }
    var showTeamMemberSearch by remember { mutableStateOf(false) }
    var approverSearchQuery by remember { mutableStateOf("") }
    var teamMemberSearchQuery by remember { mutableStateOf("") }
    
    // Debug logging for state changes
    LaunchedEffect(selectedTeamMembers) {
        android.util.Log.d("NewProjectScreen", "Selected team members updated: ${selectedTeamMembers.size}")
        selectedTeamMembers.forEach { user ->
            android.util.Log.d("NewProjectScreen", "Team member: ${user.name} (${user.uid})")
        }
    }
    
    LaunchedEffect(selectedApprover) {
        android.util.Log.d("NewProjectScreen", "Selected approver updated: ${selectedApprover?.name ?: "null"}")
    }
    
    // Safe team member operations
    fun addTeamMember(user: User) {
        try {
            android.util.Log.d("NewProjectScreen", "Adding team member: ${user.name} (${user.uid})")
            
            // Validate user object
            if (user.uid.isNullOrEmpty()) {
                android.util.Log.e("NewProjectScreen", "User UID is null or empty")
                Toast.makeText(context, "Invalid user data", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Check if user is already selected
            val isAlreadySelected = selectedTeamMembers.any { selectedUser -> 
                selectedUser.uid == user.uid
            }
            
            if (!isAlreadySelected) {
                selectedTeamMembers = selectedTeamMembers + user
                android.util.Log.d("NewProjectScreen", "Successfully added team member. New count: ${selectedTeamMembers.size}")
            } else {
                android.util.Log.d("NewProjectScreen", "User already selected: ${user.name}")
                Toast.makeText(context, "${user.name} is already selected", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("NewProjectScreen", "Error adding team member: ${e.message}", e)
            Toast.makeText(context, "Error adding team member: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    fun removeTeamMember(user: User) {
        try {
            android.util.Log.d("NewProjectScreen", "Removing team member: ${user.name} (${user.uid})")
            selectedTeamMembers = selectedTeamMembers.filter { it.uid != user.uid }
            android.util.Log.d("NewProjectScreen", "Successfully removed team member. New count: ${selectedTeamMembers.size}")
        } catch (e: Exception) {
            android.util.Log.e("NewProjectScreen", "Error removing team member: ${e.message}", e)
            Toast.makeText(context, "Error removing team member: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    // Department Budgets
    var departmentName by remember { mutableStateOf("") }
    var departmentBudgetAmount by remember { mutableStateOf("") }
    
    // Categories
    var categoryName by remember { mutableStateOf("") }
    var projectCategories by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // No predefined departments - users can type any department name
    
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val availableApprovers by viewModel.availableApprovers.collectAsState()
    val availableUsers by viewModel.availableUsers.collectAsState()
    val reviewData by viewModel.reviewData.collectAsState()
    val phases = remember { mutableStateListOf(PhaseDraft()) }
    var activePhaseIndexForStart by remember { mutableStateOf<Int?>(null) }
    var activePhaseIndexForEnd by remember { mutableStateOf<Int?>(null) }
    
    // Track which reviewData we've loaded to prevent re-loading the same data
    var loadedReviewDataKey by remember { mutableStateOf<String?>(null) }
    
    // Load data from reviewData when available (e.g., when returning from Review screen via Edit button)
    // This happens when user clicks "Edit" on Review screen and navigates back
    LaunchedEffect(reviewData.projectName) {
        // Create a unique key from reviewData to detect changes
        val reviewDataKey = if (reviewData.projectName.isNotEmpty()) {
            "${reviewData.projectName}_${reviewData.phases.size}_${reviewData.teamMembers.size}"
        } else {
            null
        }
        
        // Load if we have reviewData and haven't loaded this specific data yet
        if (reviewData.projectName.isNotEmpty() && loadedReviewDataKey != reviewDataKey) {
            android.util.Log.d("NewProjectScreen", "Loading data from reviewData: ${reviewData.projectName}")
            
            // Populate all form fields from reviewData
            projectName = reviewData.projectName
            description = reviewData.description
            client = reviewData.client
            location = reviewData.location
            currency = reviewData.currency.ifEmpty { "INR" }
            selectedApprover = reviewData.approver
            selectedTeamMembers = reviewData.teamMembers.toList()
            
            // Clear existing phases and populate from reviewData
            phases.clear()
            reviewData.phases.forEach { phase ->
                phases.add(
                    PhaseDraft(
                        phaseName = phase.phaseName,
                        start = phase.start,
                        end = phase.end,
                        departments = phase.departments.toMutableList(),
                        categories = phase.categories.toMutableList()
                    )
                )
            }
            
            // If no phases in reviewData, ensure at least one empty phase exists
            if (phases.isEmpty()) {
                phases.add(PhaseDraft())
            }
            
            loadedReviewDataKey = reviewDataKey
            android.util.Log.d("NewProjectScreen", "Successfully loaded reviewData. Phases: ${phases.size}, Approver: ${reviewData.approver?.name}, Team Members: ${reviewData.teamMembers.size}")
        } else if (reviewData.projectName.isEmpty()) {
            // Reset key when reviewData is cleared
            loadedReviewDataKey = null
        }
    }
    
    // Debug logging for available data
    LaunchedEffect(availableUsers) {
        android.util.Log.d("NewProjectScreen", "Available users updated: ${availableUsers.size}")
        availableUsers.forEach { user ->
            android.util.Log.d("NewProjectScreen", "Available user: ${user.name} (${user.uid})")
        }
    }
    
    LaunchedEffect(availableApprovers) {
        android.util.Log.d("NewProjectScreen", "Available approvers updated: ${availableApprovers.size}")
        availableApprovers.forEach { approver ->
            android.util.Log.d("NewProjectScreen", "Available approver: ${approver.name} (${approver.uid})")
        }
    }
    
    // Handle success
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            // Clear review data after successful project creation
            viewModel.setReviewData("", "", "", "", "", emptyList(), null, emptyList())
            loadedReviewDataKey = null
            onProjectCreated()
            viewModel.clearSuccessMessage()
        }
    }
    
    
    // Date formatters
    val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        item {
            // Top App Bar
            Surface(
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                        
                        Text(
                            text = "New Project",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        
                        // Refresh button for users
                        IconButton(
                            onClick = { 
                                viewModel.refreshUsers()
                                Toast.makeText(context, "Refreshing users...", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Refresh Users",
                                tint = Color(0xFF4285F4)
                            )
                        }
                        
                        TextButton(
                            onClick = { /* Handle Cancel */ },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Cancel")
                        }
                    }
            }
        }
        
        item {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // PROJECT DETAILS Section - iOS White Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Create,
                                contentDescription = null,
                                tint = Color(0xFF007AFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PROJECT DETAILS",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93)
                            )
                        }
                
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { projectName = it },
                            label = { Text("Project Name") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                )
                
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                            modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                            minLines = 3,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        // Client
                        OutlinedTextField(
                            value = client,
                            onValueChange = { client = it },
                            label = { Text("Client") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        // Location
                        OutlinedTextField(
                            value = location,
                            onValueChange = { location = it },
                            label = { Text("Location") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        // Currency Picker (INR only for now)
                        var currencyExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = currencyExpanded,
                            onExpandedChange = { currencyExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = currency,
                                onValueChange = { },
                                readOnly = true,
                                label = { Text("Currency") },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Select Currency",
                                        tint = Color(0xFF007AFF)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = currencyExpanded,
                                onDismissRequest = { currencyExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("INR - Indian Rupee") },
                                    onClick = {
                                        currency = "INR"
                                        currencyExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                
                // PHASES - List with add button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PHASES",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8E8E93)
                    )
                    IconButton(onClick = { phases.add(PhaseDraft()) }) {
                        Icon(Icons.Default.Add, contentDescription = "Add Phase", tint = Color(0xFF007AFF))
                    }
                }

                phases.forEachIndexed { index, phaseDraft ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.DateRange,
                                contentDescription = null,
                                tint = Color(0xFF007AFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PHASE ${index + 1}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93)
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            if (phases.size > 1) {
                                IconButton(onClick = { phases.removeAt(index) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove Phase", tint = Color(0xFFD32F2F))
                                }
                            }
                        }

                        // Phase Name
                        OutlinedTextField(
                            value = phaseDraft.phaseName,
                            onValueChange = { newText ->
                                phases[index] = phases[index].copy(phaseName = newText)
                            },
                            label = { Text("Phase Name") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        // Phase Start Date
                        OutlinedTextField(
                            value = phaseDraft.start?.let { dateFormatter.format(it) } ?: "",
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Start Date *") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Select Date",
                                    tint = Color(0xFF007AFF),
                                    modifier = Modifier.clickable { activePhaseIndexForStart = index; showStartDatePicker = true }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activePhaseIndexForStart = index; showStartDatePicker = true },
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        // Phase End Date - Now Required
                        OutlinedTextField(
                            value = phaseDraft.end?.let { dateFormatter.format(it) } ?: "",
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("End Date *") },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Select Date",
                                    tint = Color(0xFF007AFF),
                                    modifier = Modifier.clickable { activePhaseIndexForEnd = index; showEndDatePicker = true }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activePhaseIndexForEnd = index; showEndDatePicker = true },
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFE0E0E0)
                            )
                        )

                        // Inline error if end date is before start date
                        if (phaseDraft.end != null && phaseDraft.start != null && phaseDraft.end!!.time < phaseDraft.start!!.time) {
                            Text(
                                text = "End Planned date must be on or after Start Planned date",
                                color = Color(0xFFD32F2F),
                                fontSize = 12.sp
                            )
                        }

                        // Departments for this phase
                        var deptName by remember(index) { mutableStateOf("") }
                        var deptAmt by remember(index) { mutableStateOf("") }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = deptName,
                                onValueChange = { deptName = it },
                                label = { Text("DEPARTMENT") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                ),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = deptAmt,
                                onValueChange = { deptAmt = it },
                                label = { Text("BUDGET") },
                                placeholder = { Text("0") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                prefix = { Text("₹") },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                )
                            )
                        }
                        Button(
                            onClick = {
                                // Default to 0 if nothing is provided or if empty
                                val amt = if (deptAmt.isBlank()) {
                                    0.0
                                } else {
                                    deptAmt.toDoubleOrNull() ?: 0.0
                                }
                                if (deptName.isNotEmpty() && amt >= 0) {
                                    val newList = phases[index].departments.toMutableList()
                                    newList.add(DepartmentBudget(deptName, amt))
                                    phases[index] = phases[index].copy(departments = newList)
                                    deptName = ""
                                    deptAmt = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF), contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Add Department")
                        }

                        // Department list
                        if (phaseDraft.departments.isNotEmpty()) {
                            phaseDraft.departments.forEach { dept ->
                                DepartmentBudgetItem(
                                    department = dept,
                                    onRemove = {
                                        // Prevent removing the last department from a phase
                                        if (phases[index].departments.size == 1) {
                                            Toast.makeText(
                                                context,
                                                "Cannot remove the last department. Each phase must have at least one department.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            val newList = phases[index].departments.toMutableList()
                                            newList.removeIf { it.departmentName == dept.departmentName }
                                            phases[index] = phases[index].copy(departments = newList)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
                }
                
                // TEAM ASSIGNMENT Section - iOS White Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF007AFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                Text(
                                text = "TEAM ASSIGNMENT",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93)
                            )
                        }
                        
                        // Project Manager (Approver)
                        Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                                text = "Project Manager (Approver)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                                color = Color.Black
                )
                            Spacer(modifier = Modifier.height(8.dp))
                
                            // Show selected approver if exists
                selectedApprover?.let { approver ->
                    Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                    shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                            .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF34A853),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = approver.name,
                                    fontWeight = FontWeight.Medium,
                                                color = Color.Black
                                )
                                Text(
                                                text = approver.phone,
                                    fontSize = 12.sp,
                                                color = Color(0xFF8E8E93)
                                )
                            }
                            IconButton(
                                onClick = { selectedApprover = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                                tint = Color(0xFF8E8E93),
                                                modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                                Spacer(modifier = Modifier.height(8.dp))
                }

                            // Search field (only show if no approver selected)
                if (selectedApprover == null) {
                            ExposedDropdownMenuBox(
                                expanded = showApproverSearch,
                                onExpandedChange = { 
                                    android.util.Log.d("ApproverSearch", "Dropdown expanded changed to: $it")
                                    showApproverSearch = it 
                                }
                            ) {
                                OutlinedTextField(
                                        value = approverSearchQuery,
                                        onValueChange = { 
                                            approverSearchQuery = it
                                            showApproverSearch = true  // Auto-open dropdown when typing
                                        },
                                        placeholder = { Text("Search name or phone number...") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Search, 
                                            contentDescription = "Search",
                                                tint = Color(0xFF007AFF),
                                                modifier = Modifier.clickable { 
                                                    showApproverSearch = !showApproverSearch 
                                                }
                                        )
                                    },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (approverSearchQuery.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = { 
                                                            approverSearchQuery = ""
                                                            showApproverSearch = false
                                                        },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Close,
                                                            contentDescription = "Clear",
                                                            tint = Color(0xFF8E8E93),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Dropdown",
                                                    tint = Color(0xFF007AFF),
                                                    modifier = Modifier.clickable { 
                                                        showApproverSearch = !showApproverSearch 
                                                    }
                                                )
                                            }
                                        },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                            .menuAnchor()
                                            .clickable { showApproverSearch = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF007AFF),
                                        unfocusedBorderColor = Color(0xFFE0E0E0)
                                    )
                                )
                                    
                                    val filteredApprovers = if (approverSearchQuery.isEmpty()) {
                                        availableApprovers.filter { it.isActive }
                                    } else {
                                        availableApprovers.filter { it.isActive }.filter { 
                                            it.name.contains(approverSearchQuery, ignoreCase = true) || 
                                            it.phone.contains(approverSearchQuery, ignoreCase = true)
                                        }
                                    }
                                
                                ExposedDropdownMenu(
                                    expanded = showApproverSearch,
                                    onDismissRequest = { 
                                        android.util.Log.d("ApproverSearch", "Dropdown dismissed")
                                        showApproverSearch = false 
                                            // Don't clear search query on dismiss - keep it for continued typing
                                    }
                                ) {
                                        android.util.Log.d("ApproverSearch", "Filtered approvers count: ${filteredApprovers.size}")
                                        if (filteredApprovers.isEmpty()) {
                                        DropdownMenuItem(
                                                text = { Text("No approvers found") },
                                            onClick = { }
                                        )
                                    } else {
                                            filteredApprovers.forEach { item ->
                                            android.util.Log.d("ApproverSearch", "Rendering approver: ${item.name} (${item.uid})")
                                            DropdownMenuItem(
                                                text = { 
                                                    Column {
                                                        Text(
                                                            text = item.name,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = item.phone,
                                                            fontSize = 12.sp,
                                                            color = Color.Gray
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    try {
                                                        android.util.Log.d("ApproverSearch", "Approver clicked: ${item.name} (${item.uid})")
                                                        
                                                        // Validate user object
                                                        if (item.uid.isNullOrEmpty()) {
                                                            android.util.Log.e("ApproverSearch", "Approver UID is null or empty")
                                                            Toast.makeText(context, "Invalid approver data", Toast.LENGTH_SHORT).show()
                                                            return@DropdownMenuItem
                                                        }
                                                        
                                                            selectedApprover = item
                                                            showApproverSearch = false
                                                            approverSearchQuery = "" // Clear only on selection
                                                            android.util.Log.d("ApproverSearch", "Approver selected and dropdown closed")
                                                    } catch (e: Exception) {
                                                        android.util.Log.e("ApproverSearch", "Error selecting approver: ${e.message}", e)
                                                        Toast.makeText(context, "Error selecting approver: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Default.Person,
                                                        contentDescription = "User",
                                                            tint = Color(0xFF007AFF)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                }
                
                // Team Members
                        Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                                text = "Team Members (Users)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Show selected team members if any
                            if (selectedTeamMembers.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedTeamMembers.forEach { member ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF34A853),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                Text(
                                                        text = member.name,
                    fontWeight = FontWeight.Medium,
                                                        color = Color.Black
                )
                Text(
                                                        text = member.phone,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF8E8E93)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { removeTeamMember(member) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove",
                                                        tint = Color(0xFF8E8E93),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            
                            // Search field (always visible for adding multiple)
                        ExposedDropdownMenuBox(
                            expanded = showTeamMemberSearch,
                            onExpandedChange = { 
                                android.util.Log.d("TeamMemberSearch", "Dropdown expanded changed to: $it")
                                showTeamMemberSearch = it 
                            }
                        ) {
                            OutlinedTextField(
                                    value = teamMemberSearchQuery,
                                    onValueChange = { 
                                        teamMemberSearchQuery = it
                                        showTeamMemberSearch = true  // Auto-open dropdown when typing
                                    },
                                    placeholder = { Text("Search name or phone number...") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Search, 
                                        contentDescription = "Search",
                                            tint = Color(0xFF007AFF),
                                            modifier = Modifier.clickable { 
                                                showTeamMemberSearch = !showTeamMemberSearch 
                                            }
                                    )
                                },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (teamMemberSearchQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { 
                                                        teamMemberSearchQuery = ""
                                                        showTeamMemberSearch = false
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Clear",
                                                        tint = Color(0xFF8E8E93),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Dropdown",
                                                tint = Color(0xFF007AFF),
                                                modifier = Modifier.clickable { 
                                                    showTeamMemberSearch = !showTeamMemberSearch 
                                                }
                                            )
                                        }
                                    },
                                modifier = Modifier
                                    .fillMaxWidth()
                                        .menuAnchor()
                                        .clickable { showTeamMemberSearch = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                )
                            )
                                
                                val filteredUsers = if (teamMemberSearchQuery.isEmpty()) {
                                    availableUsers.filter { it.isActive }
                                } else {
                                    availableUsers.filter { it.isActive }.filter { 
                                        it.name.contains(teamMemberSearchQuery, ignoreCase = true) || 
                                        it.phone.contains(teamMemberSearchQuery, ignoreCase = true)
                                    }
                                }
                            
                            ExposedDropdownMenu(
                                expanded = showTeamMemberSearch,
                                onDismissRequest = { 
                                    android.util.Log.d("TeamMemberSearch", "Dropdown dismissed")
                                    showTeamMemberSearch = false 
                                        // Don't clear search query on dismiss - keep it for continued typing
                                }
                            ) {
                                    android.util.Log.d("TeamMemberSearch", "Filtered users count: ${filteredUsers.size}")
                                    if (filteredUsers.isEmpty()) {
                                    DropdownMenuItem(
                                            text = { Text("No users found") },
                                        onClick = { }
                                    )
                                } else {
                                        filteredUsers.forEach { item ->
                                        android.util.Log.d("TeamMemberSearch", "Rendering user: ${item.name} (${item.uid})")
                                        DropdownMenuItem(
                                            text = { 
                                                Column {
                                                    Text(
                                                        text = item.name.ifEmpty { "Unknown User" },
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = item.phone.ifEmpty { "No phone" },
                                                        fontSize = 12.sp,
                                                        color = Color.Gray
                                                    )
                                                }
                                            },
                                            onClick = {
                                                android.util.Log.d("TeamMemberSearch", "User clicked: ${item.name} (${item.uid})")
                                                android.util.Log.d("TeamMemberSearch", "Current selected team members: ${selectedTeamMembers.size}")
                                                
                                                // Validate user object
                                                if (item.uid.isNullOrEmpty()) {
                                                    android.util.Log.e("TeamMemberSearch", "User UID is null or empty")
                                                    Toast.makeText(context, "Invalid user data", Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                
                                                // Check if user is already selected
                                                val isAlreadySelected = selectedTeamMembers.any { selectedUser -> 
                                                    selectedUser.uid == item.uid
                                                }
                                                
                                                android.util.Log.d("TeamMemberSearch", "Is already selected: $isAlreadySelected")
                                                
                                                if (!isAlreadySelected) {
                                                    android.util.Log.d("TeamMemberSearch", "Adding user to team members")
                                                    addTeamMember(item)
                                                    android.util.Log.d("TeamMemberSearch", "Updated team members count: ${selectedTeamMembers.size}")
                                                } else {
                                                    android.util.Log.d("TeamMemberSearch", "User already selected, skipping")
                                                    Toast.makeText(context, "${item.name} is already selected", Toast.LENGTH_SHORT).show()
                                                }
                                                
                                                    showTeamMemberSearch = false
                                                    teamMemberSearchQuery = "" // Clear only on selection
                                                    android.util.Log.d("TeamMemberSearch", "Dropdown closed")
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Person,
                                                    contentDescription = "User",
                                                        tint = Color(0xFF007AFF)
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
                
                // Removed old shared departments section; departments are now managed per phase
                
                // Categories section removed as per user request
                
                // Review Button - iOS Style
                Button(
                    onClick = {
                        // Navigate to Review screen instead of creating directly
                        if (isFormValidForPhases(projectName, selectedApprover, selectedTeamMembers, phases)) {
                            onNavigateToReview(
                                projectName,
                                description,
                                client,
                                location,
                                currency,
                                phases,
                                selectedApprover,
                                selectedTeamMembers
                            )
                        } else {
                            val validationError = getPhaseFormValidationError(projectName, selectedApprover, selectedTeamMembers, phases)
                            Toast.makeText(context, validationError, Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !isLoading && isFormValidForPhases(projectName, selectedApprover, selectedTeamMembers, phases),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF007AFF),
                        disabledContainerColor = Color(0xFF8E8E93)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Review",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                
                // Error Message
                error?.let { errorMessage ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = Color(0xFFD32F2F)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                color = Color(0xFFD32F2F)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
    
    // Start Date Picker (per-phase)
    if (showStartDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                activePhaseIndexForStart?.let { idx ->
                    phases[idx] = phases[idx].copy(start = selectedDate)
                }
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
            datePickerState = startDatePickerState,
            title = "Select Start Date"
        )
    }
    
    // End Date Picker (per-phase)
    if (showEndDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                activePhaseIndexForEnd?.let { idx ->
                    val start = phases[idx].start
                    if (start != null && selectedDate.time < start.time) {
                        Toast.makeText(context, "End Planned date must be on or after Start Planned date", Toast.LENGTH_SHORT).show()
                    } else {
                        phases[idx] = phases[idx].copy(end = selectedDate)
                    }
                }
                showEndDatePicker = false
            },
            onDismiss = { showEndDatePicker = false },
            datePickerState = endDatePickerState,
            title = "Select End Date"
        )
    }
}

@Composable
fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 16.dp)
    ) {
        Icon(
            icon,
            contentDescription = title,
            tint = Color(0xFF4285F4),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4285F4)
        )
    }
}

@Composable
fun TeamMemberChip(
    user: User,
    onRemove: () -> Unit
) {
    val chipColors = listOf(
        Color(0xFFFFF3E0), // Light Orange
        Color(0xFFF3E5F5), // Light Purple
        Color(0xFFE8F5E8), // Light Green
        Color(0xFFE3F2FD), // Light Blue
        Color(0xFFFFF8E1), // Light Yellow
        Color(0xFFFCE4EC)  // Light Pink
    )
    
    val chipColor = chipColors[user.hashCode().let { if (it < 0) -it else it } % chipColors.size]
    
    Card(
        modifier = Modifier.padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = chipColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = user.name.ifEmpty { "Unknown User" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF424242)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove",
                    tint = Color(0xFF757575),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    datePickerState: DatePickerState,
    title: String
) {
    DatePickerDialog(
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
            modifier = Modifier.padding(16.dp),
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableDropdown(
    label: String,
    items: List<User>,
    selectedItem: User?,
    onItemSelected: (User?) -> Unit,
    itemText: (User) -> String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    availableCount: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange
            ) {
                OutlinedTextField(
                    value = selectedItem?.let { itemText(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text(label) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = "Search",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dropdown",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4285F4),
                        unfocusedBorderColor = Color(0xFFE0E0E0)
                    )
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = availableCount,
                        fontSize = 12.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                    
                    // Selected item is now displayed separately above
                }
                
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    items.forEach { item ->
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = item.phone,
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            },
                            onClick = {
                                onItemSelected(item)
                                onExpandedChange(false)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "User",
                                    tint = Color(0xFF4285F4)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectDropdown(
    label: String,
    items: List<User>,
    selectedItems: List<User>,
    onItemsSelected: (List<User>) -> Unit,
    itemText: (User) -> String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    availableCount: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange
            ) {
                OutlinedTextField(
                    value = "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text(label) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = "Search",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dropdown",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4285F4),
                        unfocusedBorderColor = Color(0xFFE0E0E0)
                    )
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = availableCount,
                        fontSize = 12.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                    
                    // Selected items are now displayed separately above
                }
                
                // Note: Selected items are now displayed separately above the dropdown
                
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    items.forEach { item ->
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = item.phone,
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            },
                            onClick = {
                                // Add item to existing selectedItems if not already present
                                if (!selectedItems.contains(item)) {
                                    onItemsSelected(selectedItems + item)
                                }
                                onExpandedChange(false)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "User",
                                    tint = Color(0xFF4285F4)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DepartmentBudgetItem(
    department: DepartmentBudget,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = department.departmentName,
                    fontWeight = FontWeight.Medium
                )
                val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
                Text(
                    text = formatter.format(department.allocatedBudget),
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }
            
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = Color(0xFFD32F2F)
                )
            }
        }
    }
}

@Composable
fun CategoryItem(
    category: String,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.List,
                contentDescription = "Category",
                tint = Color(0xFF9C27B0),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = category,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF424242)
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Remove",
                    tint = Color(0xFFD32F2F)
                )
            }
        }
    }
}

@Composable
fun BudgetSummaryCard(
    totalBudget: Double,
    totalAllocated: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Budget Summary",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4285F4),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
            val remainingBudget = totalBudget - totalAllocated
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Allocated:")
                Text(
                    text = formatter.format(totalAllocated),
                    fontWeight = FontWeight.Medium
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Budget:")
                Text(
                    text = formatter.format(totalBudget),
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Remaining Budget:",
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatter.format(remainingBudget),
                    fontWeight = FontWeight.Bold,
                    color = if (remainingBudget >= 0) Color(0xFF4CAF50) else Color(0xFFD32F2F)
                )
            }
            
            // Show warning if allocated exceeds budget
            if (totalAllocated > totalBudget) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Allocated amount exceeds total budget!",
                        color = Color(0xFFD32F2F),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else if (remainingBudget > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Info",
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "₹${formatter.format(remainingBudget)} available for allocation",
                        color = Color(0xFF2196F3),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

fun isFormValidForPhases(
    projectName: String,
    selectedApprover: User?,
    selectedTeamMembers: List<User>,
    phases: List<PhaseDraft>
): Boolean {
    if (projectName.isEmpty()) return false
    if (selectedApprover == null) return false
    if (selectedTeamMembers.isEmpty()) return false
    if (phases.isEmpty()) return false
    // validate phase dates (both start and end are required; end must be >= start)
    phases.forEach { p ->
        val start = p.start ?: return false
        val end = p.end ?: return false // End date is now required
        if (end.time < start.time) return false
        // Each phase must have at least one department
        if (p.departments.isEmpty()) return false
    }
    return true
}

fun getPhaseFormValidationError(
    projectName: String,
    selectedApprover: User?,
    selectedTeamMembers: List<User>,
    phases: List<PhaseDraft>
): String {
    if (projectName.isEmpty()) return "Project name is required"
    if (selectedApprover == null) return "Please select a project manager (approver)"
    if (selectedTeamMembers.isEmpty()) return "Please select at least one team member"
    if (phases.isEmpty()) return "Please add at least one phase"
    // Ensure every phase has both start and end dates, and end >= start
    phases.forEachIndexed { idx, p ->
        val phaseNumber = idx + 1
        if (p.start == null) {
            return "Phase $phaseNumber requires a Start Date"
        }
        if (p.end == null) {
            return "Phase $phaseNumber requires an End Date"
        }
        // End date must be >= start date
        val startMillis = p.start!!.time
        val endMillis = p.end!!.time
        if (endMillis < startMillis) {
            return "Phase $phaseNumber: End Date must be on or after Start Date"
        }
        // Each phase must have at least one department
        if (p.departments.isEmpty()) {
            return "Phase $phaseNumber must have at least one department"
        }
    }
    return ""
}