package com.deeksha.avr.ui.view.productionhead

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.DepartmentBudget
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.User
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.model.TemporaryApprover
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.deeksha.avr.viewmodel.TemporaryApproverViewModel
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePickerDefaults

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProjectScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    viewModel: ProductionHeadViewModel = hiltViewModel(),
    tempApproverViewModel: TemporaryApproverViewModel = hiltViewModel()
) {
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val editingProject by viewModel.editingProject.collectAsState()
    val isEditMode by viewModel.isEditMode.collectAsState()
    
    // Track if we've attempted to load the project
    var hasAttemptedLoad by remember { mutableStateOf(false) }
    
    val availableUsers by viewModel.availableUsers.collectAsState()
    val availableApprovers by viewModel.availableApprovers.collectAsState()
    val departmentBudgets by viewModel.departmentBudgets.collectAsState()
    val totalBudget by viewModel.totalBudget.collectAsState()
    val totalAllocated by viewModel.totalAllocated.collectAsState()
    
    // Temporary approvers
    val temporaryApprovers by tempApproverViewModel.temporaryApprovers.collectAsState()
    
    
    // Form state
    var projectName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var client by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("INR") }
    var selectedManagerId by remember { mutableStateOf("") }
    var selectedTeamMembers by remember { mutableStateOf(setOf<String>()) }
    var startDate by remember { mutableStateOf<Date?>(null) } // Planned Start Date
    var handoverDate by remember { mutableStateOf<Date?>(null) }
    var maintenanceDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var newDepartmentName by remember { mutableStateOf("") }
    var newDepartmentBudget by remember { mutableStateOf("") }
    
    // Date picker states
    var showPlannedStartDatePicker by remember { mutableStateOf(false) }
    var showHandoverDatePicker by remember { mutableStateOf(false) }
    var showMaintenanceDatePicker by remember { mutableStateOf(false) }
    val plannedStartDatePickerState = rememberDatePickerState()
    val handoverDatePickerState = rememberDatePickerState()
    val maintenanceDatePickerState = rememberDatePickerState()
    
    // Date validation errors
    var handoverDateError by remember { mutableStateOf<String?>(null) }
    var maintenanceDateError by remember { mutableStateOf<String?>(null) }
    
    // Edit states for date fields
    var isEditingPlannedStartDate by remember { mutableStateOf(false) }
    var isEditingHandoverDate by remember { mutableStateOf(false) }
    var isEditingMaintenanceDate by remember { mutableStateOf(false) }
    
    // Delete dialog state
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteMenu by remember { mutableStateOf(false) }
    val canDeleteProject by viewModel.canDeleteProject.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Status change confirmation dialog state
    var showStatusChangeConfirmation by remember { mutableStateOf(false) }
    var pendingStatusChange by remember { mutableStateOf<String?>(null) }
    var originalStatus by remember { mutableStateOf<String?>(null) }
    
    // Project status
    var projectStatus by remember { mutableStateOf("DRAFT") }
    var showStatusDropdown by remember { mutableStateOf(false) }
    val allStatusOptions = listOf("ACTIVE", "COMPLETED", "MAINTENANCE")
    // Filter status options based on current status:
    // - COMPLETED/MAINTENANCE: cannot change to ACTIVE
    // - LOCKED: can only change to ACTIVE (not MAINTENANCE or COMPLETED)
    val statusOptions = remember(projectStatus) {
        when (projectStatus.uppercase()) {
            "COMPLETED", "MAINTENANCE" -> allStatusOptions.filter { it != "ACTIVE" }
            "LOCKED" -> allStatusOptions.filter { it == "ACTIVE" }
            else -> allStatusOptions
        }
    }
    
    // Project Suspension states
    var enableSuspension by remember { mutableStateOf(false) }
    var suspendedUntil by remember { mutableStateOf<Date?>(null) }
    var selectedSuspensionReason by remember { mutableStateOf<String?>(null) }
    var showSuspensionReasonDropdown by remember { mutableStateOf(false) }
    var suspensionNotes by remember { mutableStateOf("") }
    var showSuspendedUntilDatePicker by remember { mutableStateOf(false) }
    var suspensionReasonError by remember { mutableStateOf<String?>(null) }
    var suspensionNotesError by remember { mutableStateOf<String?>(null) }
    val suspendedUntilDatePickerState = rememberDatePickerState()
    val suspensionReasons = listOf(
        "Payment Milestone Delay",
        "Site Access/Permit Hold",
        "Design Approval Pending",
        "Vendor/Material Shortage",
        "Safety Non-Compliance",
        "Regulatory Pending",
        "Resource Reallocation",
        "Weather/Force Majeure",
        "Other"
    )
    
    // Edit states for each field
    var isEditingProjectName by remember { mutableStateOf(false) }
    var isEditingDescription by remember { mutableStateOf(false) }
    var isEditingClient by remember { mutableStateOf(false) }
    var isEditingLocation by remember { mutableStateOf(false) }
    var isEditingTeam by remember { mutableStateOf(false) }
    
    // Search states for Team Management
    var projectManagerSearch by remember { mutableStateOf("") }
    var teamMembersSearch by remember { mutableStateOf("") }
    var showProjectManagerDropdown by remember { mutableStateOf(false) }
    var showTeamMembersDropdown by remember { mutableStateOf(false) }
    
    // View All Team Members sheet state
    var showViewAllTeamMembersSheet by remember { mutableStateOf(false) }
    
    // Add Team Member sheet state
    var showAddTeamMemberSheet by remember { mutableStateOf(false) }
    
    // Check immediately if project is preloaded and handle loading
    LaunchedEffect(projectId, editingProject?.id) {
        // If project is already preloaded, mark as attempted immediately
        if (editingProject?.id == projectId) {
            hasAttemptedLoad = true
            android.util.Log.d("EditProjectScreen", "✅ Project already preloaded")
            tempApproverViewModel.loadTemporaryApprovers(projectId)
        } else if (!hasAttemptedLoad) {
            // Only load if we haven't attempted yet
            viewModel.loadProjectForEdit(projectId)
            tempApproverViewModel.loadTemporaryApprovers(projectId)
        }
    }
    
    // Mark as attempted when project loads or error occurs
    LaunchedEffect(editingProject?.id, error) {
        if (editingProject?.id == projectId) {
            hasAttemptedLoad = true
        } else if (error != null && editingProject == null && !hasAttemptedLoad) {
            hasAttemptedLoad = true
        }
    }
    
    // Update dates when project status changes
    LaunchedEffect(projectStatus) {
        if (originalStatus != null && originalStatus != projectStatus) {
            val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val today = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            when (projectStatus.uppercase()) {
                "ACTIVE" -> {
                    // If plannedDate (startDate) > current date, set plannedDate = current date
                    if (startDate != null) {
                        val currentStartDate = startDate!!
                        val startDateAtMidnight = java.util.Calendar.getInstance().apply {
                            time = currentStartDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        if (startDateAtMidnight.after(today)) {
                            startDate = today
                            plannedStartDatePickerState.selectedDateMillis = today.time
                            android.util.Log.d("EditProjectScreen", "📅 Updated plannedDate to current date for ACTIVE status")
                        }
                    }
                }
                "MAINTENANCE" -> {
                    // Always set handoverDate to today's date when status changes to MAINTENANCE
                    handoverDate = today
                    handoverDatePickerState.selectedDateMillis = today.time
                    android.util.Log.d("EditProjectScreen", "📅 Updated handoverDate to current date for MAINTENANCE status")
                    
                    // If changing from COMPLETED to MAINTENANCE, set maintenance date to 1 month from now
                    if (originalStatus == "COMPLETED") {
                        val calendar = java.util.Calendar.getInstance()
                        calendar.time = today
                        calendar.add(java.util.Calendar.MONTH, 1) // Add 1 month
                        val oneMonthFromNow = calendar.time
                        maintenanceDate = oneMonthFromNow
                        maintenanceDatePickerState.selectedDateMillis = oneMonthFromNow.time
                        android.util.Log.d("EditProjectScreen", "📅 Updated maintenanceDate to 1 month from now (COMPLETED -> MAINTENANCE)")
                    }
                }
                "COMPLETED" -> {
                    // Always set maintenanceDate to today's date when status changes to COMPLETED
                    // Handover Date should remain unchanged (fixed according to latest phase's end date)
                    maintenanceDate = today
                    maintenanceDatePickerState.selectedDateMillis = today.time
                    android.util.Log.d("EditProjectScreen", "📅 Updated maintenanceDate to current date for COMPLETED status")
                }
            }
        }
    }
    
    // Update form when project is loaded - use project ID, suspension state, dates, and status as key to ensure updates
    // This runs immediately when project is preloaded
    LaunchedEffect(editingProject?.id, editingProject?.isSuspended, editingProject?.suspensionDate, editingProject?.suspensionReason, editingProject?.status, editingProject?.startDate, editingProject?.handoverDate, editingProject?.maintenanceDate) {
        editingProject?.let { project ->
            // Only populate if this is the project we're editing
            if (project.id == projectId) {
                try {
                    android.util.Log.d("EditProjectScreen", "Loading project for edit: ${project.name}, status: ${project.status}, maintenanceDate: ${project.maintenanceDate}")
            projectName = project.name
            description = project.description
            client = project.client
            location = project.location
            currency = project.currency.ifEmpty { "INR" }
            selectedManagerId = project.managerId ?: project.managerIds.firstOrNull() ?: ""
            selectedTeamMembers = project.teamMembers.toSet()
            projectStatus = project.status
            originalStatus = project.status
            
            project.startDate?.let { start ->
                try {
                val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    inputFormat.isLenient = false
                startDate = inputFormat.parse(start)
                startDate?.let {
                    plannedStartDatePickerState.selectedDateMillis = it.time
                    }
                } catch (e: Exception) {
                    android.util.Log.e("EditProjectScreen", "Error parsing startDate: $start - ${e.message}", e)
                    startDate = null
                }
            }
            
            project.handoverDate?.let { handover ->
                try {
                val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    inputFormat.isLenient = false
                handoverDate = inputFormat.parse(handover)
                handoverDate?.let {
                    handoverDatePickerState.selectedDateMillis = it.time
                    }
                } catch (e: Exception) {
                    android.util.Log.e("EditProjectScreen", "Error parsing handoverDate: $handover - ${e.message}", e)
                    handoverDate = null
                }
            }
            
            project.maintenanceDate?.let { maintenance ->
                try {
                val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    inputFormat.isLenient = false
                maintenanceDate = inputFormat.parse(maintenance)
                maintenanceDate?.let {
                    maintenanceDatePickerState.selectedDateMillis = it.time
                    }
                } catch (e: Exception) {
                    android.util.Log.e("EditProjectScreen", "Error parsing maintenanceDate: $maintenance - ${e.message}", e)
                    maintenanceDate = null
                }
            }
            
            project.endDate?.let { end ->
                try {
                val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    inputFormat.isLenient = false
                endDate = inputFormat.parse(end)
                } catch (e: Exception) {
                    android.util.Log.e("EditProjectScreen", "Error parsing endDate: $end - ${e.message}", e)
                    endDate = null
                }
            }
            
            // Load suspension data - toggle should be enabled if isSuspended is true
            val wasSuspensionEnabled = enableSuspension
            enableSuspension = project.isSuspended == true
            android.util.Log.d("EditProjectScreen", "🔄 Loading suspension state - isSuspended: ${project.isSuspended}, enableSuspension: $enableSuspension, wasEnabled: $wasSuspensionEnabled")
            
            if (enableSuspension) {
                // Load suspension date if present
                if (!project.suspensionDate.isNullOrBlank()) {
                try {
                    val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    inputFormat.isLenient = false
                    suspendedUntil = inputFormat.parse(project.suspensionDate)
                    suspendedUntil?.let {
                        suspendedUntilDatePickerState.selectedDateMillis = it.time
                    }
                } catch (e: Exception) {
                    android.util.Log.e("EditProjectScreen", "Error parsing suspensionDate: ${project.suspensionDate} - ${e.message}", e)
                        suspendedUntil = null
                    }
                } else {
                    suspendedUntil = null
                }
                
                // Load suspension reason if present
                if (!project.suspensionReason.isNullOrBlank()) {
                    val reason = project.suspensionReason
                    // Check if reason matches any of the predefined reasons
                    if (reason in suspensionReasons) {
                        selectedSuspensionReason = reason
                        suspensionNotes = ""
                    } else {
                        // It's a custom note (from "Other")
                        selectedSuspensionReason = "Other"
                        suspensionNotes = reason
                    }
                } else {
                    selectedSuspensionReason = null
                    suspensionNotes = ""
                }
            } else {
                suspendedUntil = null
                selectedSuspensionReason = null
                suspensionNotes = ""
            }
                } catch (e: Exception) {
                    android.util.Log.e("EditProjectScreen", "❌ Error loading project data: ${e.message}", e)
                    // Don't crash - just log the error
                }
            }
        }
    }
    
    // Handle success message
    LaunchedEffect(successMessage) {
        successMessage?.let { message ->
            if (message.contains("deleted", ignoreCase = true)) {
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                onNavigateBack()
            } else if (message.contains("updated", ignoreCase = true)) {
                // Show toast but don't navigate back - let user see the updated project
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                // Project will be reloaded by ViewModel, and LaunchedEffect will update the UI
            } else {
                onNavigateBack()
            }
        }
    }
    
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Project Details",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                },
                navigationIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 4.dp)
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = Color(0xFF4285F4)
                            )
                        }
                        Text(
                            text = "Back",
                            color = Color(0xFF4285F4),
                            fontSize = 14.sp
                        )
                    }
                },
                actions = {
                    // Show delete menu only for Draft status projects
                    if (projectStatus == "DRAFT") {
                        Box {
                            IconButton(onClick = { showDeleteMenu = true }) {
                                Icon(
                                    Icons.Default.MoreVert,
                                    contentDescription = "More options",
                                    tint = Color(0xFF4285F4)
                                )
                            }
                            DropdownMenu(
                                expanded = showDeleteMenu,
                                onDismissRequest = { showDeleteMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = null,
                                                tint = Color(0xFFD32F2F),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                "Delete Project",
                                                color = Color(0xFFD32F2F)
                                            )
                                        }
                                    },
                                    onClick = {
                                        showDeleteMenu = false
                                        showDeleteDialog = true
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
        },
        containerColor = Color(0xFFF5F5F5)
    ) { paddingValues ->
        // Delete confirmation dialog
        if (showDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showDeleteDialog = false },
                title = {
                    Text(
                        text = "Delete Project",
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                },
                text = {
                    Text(
                        text = "Are you sure you want to delete this project? This action cannot be undone.",
                        color = Color.Black
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showDeleteDialog = false
                            viewModel.deleteProject(projectId)
                        }
                    ) {
                        Text(
                            text = "Delete",
                            color = Color(0xFFD32F2F),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showDeleteDialog = false }
                    ) {
                        Text(
                            text = "Cancel",
                            color = Color.Gray
                        )
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(12.dp)
            )
        }
        
        // Show loading only if we're actively loading project AND it's not already preloaded
        // Don't show loading if project is already available, even if users are still loading
        if (isLoading && editingProject?.id != projectId && !hasAttemptedLoad) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4285F4))
            }
        } else if (editingProject?.id == projectId) {
            val selectedManager = availableApprovers.find { it.phone == selectedManagerId }
            val selectedTeamMembersList = availableUsers.filter { it.phone in selectedTeamMembers }
            
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(Color(0xFFF5F5F5)),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Error message
                error?.let { errorMsg ->
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = errorMsg,
                                color = Color(0xFFD32F2F),
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                
                // Rejection Reason Display (if project is REVIEW REJECTED)
                editingProject?.let { project ->
                    if (project.status == "REVIEW REJECTED" && !project.rejectionReason.isNullOrBlank()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(12.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = Color(0xFFF44336),
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Text(
                                            text = "Rejection Reason",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFF44336)
                                        )
                                    }
                                    Text(
                                        text = project.rejectionReason ?: "",
                                        fontSize = 14.sp,
                                        color = Color.Black,
                                        lineHeight = 20.sp
                                    )
                                    Text(
                                        text = "Please review and update the project details, then resubmit for approval.",
                                        fontSize = 12.sp,
                                        color = Color(0xFF666666),
                                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                                    )
                                }
                            }
                        }
                    }
                }
                
                // Header Section with Project Administration
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Large blue folder icon
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Project Administration",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Manage project settings, team members, and budget allocations.",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
                
                // Project Name Card
                item {
                    ProjectFieldCard(
                        icon = Icons.Default.Title,
                        iconColor = Color(0xFF4285F4),
                        title = "Project Name",
                        content = projectName,
                        isEditing = isEditingProjectName,
                        onEditClick = { isEditingProjectName = !isEditingProjectName },
                        onSave = {
                            isEditingProjectName = false
                            // Save logic will be handled elsewhere
                        },
                        editContent = {
                            OutlinedTextField(
                                value = projectName,
                                onValueChange = { projectName = it },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE5E5E5)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        },
                        displayContent = {
                            Text(
                                text = projectName.ifEmpty { "No project name" },
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
                
                // Description Card
                item {
                    ProjectFieldCard(
                        icon = Icons.Default.Description,
                        iconColor = Color(0xFF4285F4),
                        title = "Description",
                        content = description,
                        isEditing = isEditingDescription,
                        onEditClick = { isEditingDescription = !isEditingDescription },
                        onSave = {
                            isEditingDescription = false
                        },
                        editContent = {
                            OutlinedTextField(
                                value = description,
                                onValueChange = { description = it },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE5E5E5)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        },
                        displayContent = {
                            Text(
                                text = description.ifEmpty { "No description" },
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
                
                // Client Name Card
                item {
                    ProjectFieldCard(
                        icon = Icons.Default.Business,
                        iconColor = Color(0xFF4CAF50),
                        title = "Client Name",
                        content = client,
                        isEditing = isEditingClient,
                        onEditClick = { isEditingClient = !isEditingClient },
                        onSave = {
                            isEditingClient = false
                        },
                        editContent = {
                            OutlinedTextField(
                                value = client,
                                onValueChange = { client = it },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE5E5E5)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        },
                        displayContent = {
                            Text(
                                text = client.ifEmpty { "No client name" },
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
                
                // Location Card
                item {
                    ProjectFieldCard(
                        icon = Icons.Default.LocationOn,
                        iconColor = Color(0xFF9C27B0),
                        title = "Location",
                        content = location,
                        isEditing = isEditingLocation,
                        onEditClick = { isEditingLocation = !isEditingLocation },
                        onSave = {
                            isEditingLocation = false
                        },
                        editContent = {
                            OutlinedTextField(
                                value = location,
                                onValueChange = { location = it },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE5E5E5)
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        },
                        displayContent = {
                            Text(
                                text = location.ifEmpty { "No location" },
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
                
                // Planned Start Date Card
                item {
                    DateFieldCard(
                        icon = Icons.Default.DateRange,
                        iconColor = Color(0xFF4285F4),
                        title = "Planned Start Date",
                        date = startDate,
                        isEditing = isEditingPlannedStartDate,
                        onEditClick = { isEditingPlannedStartDate = !isEditingPlannedStartDate },
                        onDateClick = { showPlannedStartDatePicker = true },
                        onSave = {
                            isEditingPlannedStartDate = false
                        },
                        minDate = null, // No minimum for planned start date
                        errorMessage = null
                    )
                }
                
                // Handover Date Card
                item {
                    DateFieldCard(
                        icon = Icons.Default.CheckCircle,
                        iconColor = Color(0xFF4285F4),
                        title = "Handover Date",
                        date = handoverDate,
                        isEditing = isEditingHandoverDate,
                        onEditClick = { isEditingHandoverDate = !isEditingHandoverDate },
                        onDateClick = { showHandoverDatePicker = true },
                        onSave = {
                            // Validate handover date >= planned start date
                            val currentStartDate = startDate
                            if (currentStartDate != null && handoverDate != null) {
                                val calendarHandover = java.util.Calendar.getInstance().apply {
                                    time = handoverDate!!
                                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                                    set(java.util.Calendar.MINUTE, 0)
                                    set(java.util.Calendar.SECOND, 0)
                                    set(java.util.Calendar.MILLISECOND, 0)
                                }.time
                                
                                val calendarPlanned = java.util.Calendar.getInstance().apply {
                                    time = currentStartDate
                                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                                    set(java.util.Calendar.MINUTE, 0)
                                    set(java.util.Calendar.SECOND, 0)
                                    set(java.util.Calendar.MILLISECOND, 0)
                                }.time
                                
                                if (calendarHandover.time < calendarPlanned.time) {
                                    handoverDateError = "Handover date must be on or after Planned Start Date"
                                    return@DateFieldCard
                                }
                            }
                            handoverDateError = null
                            isEditingHandoverDate = false
                        },
                        minDate = startDate,
                        errorMessage = handoverDateError
                    )
                }
                
                // Maintenance Date Card
                item {
                    val maintenanceInfoText = remember(handoverDate, maintenanceDate) {
                        if (handoverDate != null && maintenanceDate != null) {
                            val calendar = java.util.Calendar.getInstance()
                            calendar.time = handoverDate!!
                            val handoverYear = calendar.get(java.util.Calendar.YEAR)
                            val handoverMonth = calendar.get(java.util.Calendar.MONTH)
                            
                            calendar.time = maintenanceDate!!
                            val maintenanceYear = calendar.get(java.util.Calendar.YEAR)
                            val maintenanceMonth = calendar.get(java.util.Calendar.MONTH)
                            
                            val monthsDiff = (maintenanceYear - handoverYear) * 12 + (maintenanceMonth - handoverMonth)
                            if (monthsDiff > 0) {
                                "$monthsDiff ${if (monthsDiff == 1) "month" else "months"} from handover"
                            } else null
                        } else null
                    }
                    
                    DateFieldCard(
                        icon = Icons.Default.Build,
                        iconColor = Color(0xFFFF9800),
                        title = "Maintenance Date",
                        date = maintenanceDate,
                        isEditing = isEditingMaintenanceDate,
                        onEditClick = { isEditingMaintenanceDate = !isEditingMaintenanceDate },
                        onDateClick = { showMaintenanceDatePicker = true },
                        onSave = {
                            // Validate maintenance date >= handover date (or planned start date if no handover)
                            val minDateForMaintenance = handoverDate ?: startDate
                            if (minDateForMaintenance != null && maintenanceDate != null) {
                                val calendarMaintenance = java.util.Calendar.getInstance().apply {
                                    time = maintenanceDate!!
                                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                                    set(java.util.Calendar.MINUTE, 0)
                                    set(java.util.Calendar.SECOND, 0)
                                    set(java.util.Calendar.MILLISECOND, 0)
                                }.time
                                
                                val calendarMin = java.util.Calendar.getInstance().apply {
                                    time = minDateForMaintenance
                                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                                    set(java.util.Calendar.MINUTE, 0)
                                    set(java.util.Calendar.SECOND, 0)
                                    set(java.util.Calendar.MILLISECOND, 0)
                                }.time
                                
                                if (calendarMaintenance.time < calendarMin.time) {
                                    val minDateName = if (handoverDate != null) "Handover Date" else "Planned Start Date"
                                    maintenanceDateError = "Maintenance date must be on or after $minDateName"
                                    return@DateFieldCard
                                }
                            }
                            maintenanceDateError = null
                            isEditingMaintenanceDate = false
                        },
                        minDate = handoverDate ?: startDate,
                        errorMessage = maintenanceDateError,
                        infoText = maintenanceInfoText
                    )
                }
                
                // Project Status Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Flag,
                                        contentDescription = null,
                                        tint = Color(0xFFFF9800),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Project Status",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (enableSuspension) {
                                                Modifier
                                            } else {
                                                Modifier.clickable { showStatusDropdown = true }
                                            }
                                        ),
                                    color = if (enableSuspension) Color(0xFFE0E0E0) else Color(0xFFF5F5F5),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = projectStatus,
                                            fontSize = 16.sp,
                                            color = if (enableSuspension) Color(0xFF9E9E9E) else Color(0xFF4285F4),
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = if (enableSuspension) Color(0xFFBDBDBD) else Color(0xFF8E8E93),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showStatusDropdown && !enableSuspension,
                                    onDismissRequest = { showStatusDropdown = false },
                                    modifier = Modifier.background(Color.White, RoundedCornerShape(8.dp))
                                ) {
                                    statusOptions.forEach { status ->
                                        DropdownMenuItem(
                                            text = {
                                                Box(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.Center,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = status,
                                                            fontSize = 16.sp,
                                                            color = Color.Black,
                                                            textAlign = TextAlign.Center
                                                        )
                                                        if (status == projectStatus) {
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Icon(
                                                                imageVector = Icons.Default.Check,
                                                                contentDescription = null,
                                                                tint = Color(0xFF4285F4),
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            },
                                            onClick = {
                                                projectStatus = status
                                                showStatusDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Project Suspension Card
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Stop,
                                        contentDescription = null,
                                        tint = Color(0xFFF44336),
                                        modifier = Modifier.size(24.dp)
                                    )
                                    Text(
                                        text = "Project Suspension",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFFC107),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            // Enable Suspension toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Enable Suspension",
                                    fontSize = 16.sp,
                                    color = Color.Black
                                )
                                Switch(
                                    checked = enableSuspension,
                                    onCheckedChange = { enableSuspension = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF4CAF50),
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFBDBDBD)
                                    )
                                )
                            }
                            
                            if (enableSuspension) {
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // Suspended Until date field
                                Column {
                                    Text(
                                        text = "Suspended Until",
                                        fontSize = 14.sp,
                                        color = Color(0xFF8E8E93),
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showSuspendedUntilDatePicker = true },
                                        color = Color(0xFFF5F5F5),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = suspendedUntil?.let {
                                                    SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(it)
                                                } ?: "Select date",
                                                fontSize = 16.sp,
                                                color = if (suspendedUntil != null) Color.Black else Color(0xFF8E8E93)
                                            )
                                            Icon(
                                                imageVector = Icons.Default.DateRange,
                                                contentDescription = null,
                                                tint = Color(0xFF8E8E93),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // Reason for Suspension dropdown
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Reason for Suspension",
                                            fontSize = 14.sp,
                                            color = Color(0xFF8E8E93),
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                        Text(
                                            text = " *",
                                            fontSize = 14.sp,
                                            color = Color(0xFFF44336),
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                    }
                                    Box {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showSuspensionReasonDropdown = true },
                                            color = Color(0xFFF5F5F5),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = selectedSuspensionReason ?: "Select reason",
                                                    fontSize = 16.sp,
                                                    color = if (selectedSuspensionReason != null) Color.Black else Color(0xFF8E8E93)
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = null,
                                                    tint = Color(0xFF8E8E93),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = showSuspensionReasonDropdown,
                                            onDismissRequest = { showSuspensionReasonDropdown = false },
                                            modifier = Modifier
                                                .background(Color.White, RoundedCornerShape(8.dp))
                                                .fillMaxWidth()
                                        ) {
                                            suspensionReasons.forEach { reason ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = reason,
                                                                fontSize = 16.sp,
                                                                color = Color.Black
                                                            )
                                                            if (reason == selectedSuspensionReason) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Check,
                                                                    contentDescription = null,
                                                                    tint = Color(0xFF4285F4),
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        selectedSuspensionReason = reason
                                                        showSuspensionReasonDropdown = false
                                                        suspensionReasonError = null
                                                        // Clear suspension notes if not "Other"
                                                        if (reason != "Other") {
                                                            suspensionNotes = ""
                                                            suspensionNotesError = null
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    if (suspensionReasonError != null) {
                                        Text(
                                            text = suspensionReasonError!!,
                                            fontSize = 12.sp,
                                            color = Color(0xFFF44336),
                                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                        )
                                    }
                                }
                                
                                // Suspension Notes field (only shown when "Other" is selected)
                                if (selectedSuspensionReason == "Other") {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Column {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Suspension Notes",
                                                fontSize = 14.sp,
                                                color = Color(0xFF8E8E93),
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            )
                                            Text(
                                                text = " *",
                                                fontSize = 14.sp,
                                                color = Color(0xFFF44336),
                                                modifier = Modifier.padding(bottom = 8.dp)
                                            )
                                        }
                                        OutlinedTextField(
                                            value = suspensionNotes,
                                            onValueChange = { 
                                                suspensionNotes = it
                                                if (it.isNotBlank()) {
                                                    suspensionNotesError = null
                                                } else if (enableSuspension && selectedSuspensionReason == "Other") {
                                                    suspensionNotesError = "Suspension notes are required"
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(100.dp),
                                            placeholder = {
                                                Text(
                                                    text = "Enter suspension notes (required)",
                                                    color = Color(0xFF8E8E93)
                                                )
                                            },
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedBorderColor = if (suspensionNotesError != null) Color(0xFFF44336) else Color(0xFF4285F4),
                                                unfocusedBorderColor = if (suspensionNotesError != null) Color(0xFFF44336) else Color(0xFFBDBDBD),
                                                errorBorderColor = Color(0xFFF44336)
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            maxLines = 4,
                                            isError = suspensionNotesError != null
                                        )
                                        if (suspensionNotesError != null) {
                                            Text(
                                                text = suspensionNotesError!!,
                                                fontSize = 12.sp,
                                                color = Color(0xFFF44336),
                                                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                            )
                                        }
                                        Text(
                                            text = "${suspensionNotes.length} characters",
                                            fontSize = 12.sp,
                                            color = Color(0xFF8E8E93),
                                            modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Team Management Card
                item {
                    TeamManagementCard(
                        isEditing = isEditingTeam,
                        onEditClick = { isEditingTeam = !isEditingTeam },
                        onClose = { isEditingTeam = false },
                        onSave = {
                            isEditingTeam = false
                        },
                        availableApprovers = availableApprovers,
                        availableUsers = availableUsers,
                        temporaryApprovers = temporaryApprovers,
                        selectedManagerId = selectedManagerId,
                        onManagerSelected = { selectedManagerId = it },
                        selectedTeamMembers = selectedTeamMembers,
                        onTeamMemberToggle = { phone ->
                            selectedTeamMembers = if (selectedTeamMembers.contains(phone)) {
                                selectedTeamMembers - phone
                            } else {
                                selectedTeamMembers + phone
                            }
                        },
                        onRemoveTeamMember = { phone ->
                            selectedTeamMembers = selectedTeamMembers - phone
                        },
                        onAddTempApprover = { approver ->
                            // Assign temp approver immediately with start now and no expiry
                            tempApproverViewModel.createTemporaryApprover(
                                projectId = projectId,
                                approverId = approver.phone,
                                approverName = approver.name,
                                approverPhone = approver.phone,
                                startDate = Timestamp.now(),
                                expiringDate = null
                            )
                        },
                        onViewAllTeamMembers = {
                            showViewAllTeamMembersSheet = true
                        }
                    )
                }

                // Save button at bottom
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            // Validate suspension reason if suspension is enabled
                            if (enableSuspension) {
                                if (suspendedUntil == null) {
                                    android.widget.Toast.makeText(
                                        context,
                                        "Please select a suspension date",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                    return@Button
                                }
                                
                                if (selectedSuspensionReason == null) {
                                    suspensionReasonError = "Reason is required"
                                    return@Button
                                } else {
                                    suspensionReasonError = null
                                }
                                
                                // Validate suspension notes if "Other" is selected
                                if (selectedSuspensionReason == "Other" && suspensionNotes.isBlank()) {
                                    suspensionNotesError = "Suspension notes are required"
                                    return@Button
                                } else {
                                    suspensionNotesError = null
                                }
                            }
                            
                            if (projectName.isNotBlank() && selectedManagerId.isNotBlank() && selectedTeamMembers.isNotEmpty()) {
                                val startTimestamp = startDate?.let { Timestamp(it) } ?: Timestamp.now()
                                val endTimestamp = endDate?.let { Timestamp(it) }
                                
                                // Format dates for storage (dd/MM/yyyy format)
                                val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                val handoverDateString = handoverDate?.let { dateFormat.format(it) }
                                val maintenanceDateString = maintenanceDate?.let { dateFormat.format(it) }
                                
                                // Format suspension date if suspension is enabled
                                val suspensionDateString = if (enableSuspension && suspendedUntil != null) {
                                    dateFormat.format(suspendedUntil)
                                } else {
                                    null
                                }
                                
                                // Get suspension reason (use notes if "Other" is selected)
                                val finalSuspensionReason = if (enableSuspension && selectedSuspensionReason != null) {
                                    if (selectedSuspensionReason == "Other") {
                                        suspensionNotes
                                    } else {
                                        selectedSuspensionReason
                                    }
                                } else {
                                    null
                                }
                                
                                // If project is REVIEW REJECTED, set status to IN REVIEW when resubmitting
                                // Otherwise, let ViewModel handle status based on suspension logic
                                val newStatus = if (editingProject?.status == "REVIEW REJECTED") {
                                    "IN REVIEW"
                                } else {
                                    projectStatus
                                }
                                
                                // Check if status has changed to ACTIVE, MAINTENANCE, or COMPLETED
                                // and show confirmation dialog if dates will be updated
                                val statusChanged = originalStatus != null && originalStatus != newStatus
                                val willUpdateDates = statusChanged && (newStatus == "ACTIVE" || newStatus == "MAINTENANCE" || newStatus == "COMPLETED")
                                
                                if (willUpdateDates) {
                                    // Show confirmation dialog before saving
                                    pendingStatusChange = newStatus
                                    showStatusChangeConfirmation = true
                                    return@Button
                                }
                                
                                // Proceed with save if no date updates needed
                                viewModel.updateProject(
                                    projectId = projectId,
                                    projectName = projectName,
                                    description = description,
                                    client = client,
                                    location = location,
                                    currency = currency,
                                    startDate = startTimestamp,
                                    endDate = endTimestamp,
                                    handoverDate = handoverDateString,
                                    maintenanceDate = maintenanceDateString,
                                    totalBudget = totalBudget,
                                    managerId = selectedManagerId,
                                    teamMemberIds = selectedTeamMembers.toList(),
                                    departmentBudgets = departmentBudgets,
                                    status = newStatus,
                                    isSuspended = enableSuspension,
                                    suspensionDate = suspensionDateString,
                                    suspensionReason = finalSuspensionReason
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                        enabled = projectName.isNotBlank() && selectedManagerId.isNotBlank() && selectedTeamMembers.isNotEmpty() && !isLoading,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (editingProject?.status == "REVIEW REJECTED") "Resubmit for Review" else "Save Changes",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        } else if (hasAttemptedLoad && !isLoading && editingProject == null) {
            // Only show "Project not found" if we've attempted to load and it's not loading
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Project not found")
            }
        } else {
            // Still waiting for preloaded data or initial load
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4285F4))
            }
        }
        
        // Status Change Confirmation Dialog
        if (showStatusChangeConfirmation && pendingStatusChange != null) {
            val dateChangeMessage = when (pendingStatusChange) {
                "ACTIVE" -> "Changing status to ACTIVE will automatically update the Planned Start Date to today's date. Do you want to continue?"
                "MAINTENANCE" -> "Changing status to MAINTENANCE will automatically update the Handover Date to today's date. Do you want to continue?"
                "COMPLETED" -> "Changing status to COMPLETED will automatically update the Maintenance Date to today's date. Do you want to continue?"
                else -> ""
            }
            
            AlertDialog(
                onDismissRequest = {
                    showStatusChangeConfirmation = false
                    pendingStatusChange = null
                },
                title = {
                    Text(
                        text = "Confirm Status Change",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = dateChangeMessage,
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val startTimestamp = startDate?.let { Timestamp(it) } ?: Timestamp.now()
                            val endTimestamp = endDate?.let { Timestamp(it) }
                            
                            // Format dates for storage (dd/MM/yyyy format)
                            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            val today = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            
                            // When status is MAINTENANCE, always set handoverDate to today's date
                            val finalHandoverDate = if (pendingStatusChange == "MAINTENANCE") {
                                // Update the state as well
                                handoverDate = today
                                handoverDatePickerState.selectedDateMillis = today.time
                                today
                            } else {
                                handoverDate
                            }
                            val handoverDateString = finalHandoverDate?.let { dateFormat.format(it) }
                            
                            // When status is COMPLETED, always set maintenanceDate to today's date
                            // When changing from COMPLETED to MAINTENANCE, set maintenance date to 1 month from now
                            val finalMaintenanceDate = when {
                                pendingStatusChange == "COMPLETED" -> {
                                    // Update the state as well
                                    maintenanceDate = today
                                    maintenanceDatePickerState.selectedDateMillis = today.time
                                    today
                                }
                                pendingStatusChange == "MAINTENANCE" && originalStatus == "COMPLETED" -> {
                                    // If changing from COMPLETED to MAINTENANCE, set to 1 month from now
                                    val calendar = java.util.Calendar.getInstance()
                                    calendar.time = today
                                    calendar.add(java.util.Calendar.MONTH, 1) // Add 1 month
                                    val oneMonthFromNow = calendar.time
                                    maintenanceDate = oneMonthFromNow
                                    maintenanceDatePickerState.selectedDateMillis = oneMonthFromNow.time
                                    oneMonthFromNow
                                }
                                else -> {
                                    maintenanceDate
                                }
                            }
                            val maintenanceDateString = finalMaintenanceDate?.let { dateFormat.format(it) }
                            
                            // Format suspension date if suspension is enabled
                            val suspensionDateString = if (enableSuspension && suspendedUntil != null) {
                                dateFormat.format(suspendedUntil)
                            } else {
                                null
                            }
                            
                            // Get suspension reason (use notes if "Other" is selected)
                            val finalSuspensionReason = if (enableSuspension && selectedSuspensionReason != null) {
                                if (selectedSuspensionReason == "Other") {
                                    suspensionNotes
                                } else {
                                    selectedSuspensionReason
                                }
                            } else {
                                null
                            }
                            
                            viewModel.updateProject(
                                projectId = projectId,
                                projectName = projectName,
                                description = description,
                                client = client,
                                location = location,
                                currency = currency,
                                startDate = startTimestamp,
                                endDate = endTimestamp,
                                handoverDate = handoverDateString,
                                maintenanceDate = maintenanceDateString,
                                totalBudget = totalBudget,
                                managerId = selectedManagerId,
                                teamMemberIds = selectedTeamMembers.toList(),
                                departmentBudgets = departmentBudgets,
                                status = pendingStatusChange!!,
                                isSuspended = enableSuspension,
                                suspensionDate = suspensionDateString,
                                suspensionReason = finalSuspensionReason
                            )
                            
                            // Update originalStatus to the new status so LaunchedEffect doesn't trigger again
                            originalStatus = pendingStatusChange
                            
                            showStatusChangeConfirmation = false
                            pendingStatusChange = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4285F4)
                        )
                    ) {
                        Text("Confirm", color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showStatusChangeConfirmation = false
                            pendingStatusChange = null
                        }
                    ) {
                        Text("Cancel", color = Color(0xFF4285F4))
                    }
                }
            )
        }
        
        // View All Team Members Sheet
        if (showViewAllTeamMembersSheet && editingProject != null) {
            val selectedTeamMembersList = availableUsers.filter { it.phone in selectedTeamMembers }
            ViewAllTeamMembersSheet(
                teamMembers = selectedTeamMembersList,
                onDismiss = { showViewAllTeamMembersSheet = false },
                onDeleteMember = { phone ->
                    // Calculate updated team members before removing
                    val updatedTeamMembers = selectedTeamMembers - phone
                    
                    // Remove from local state
                    selectedTeamMembers = updatedTeamMembers
                    
                    // Update backend
                    val startTimestamp = startDate?.let { Timestamp(it) } ?: Timestamp.now()
                    val endTimestamp = endDate?.let { Timestamp(it) }
                    
                    // Format dates for storage (dd/MM/yyyy format)
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val handoverDateString = handoverDate?.let { dateFormat.format(it) }
                    val maintenanceDateString = maintenanceDate?.let { dateFormat.format(it) }
                    
                    // Format suspension data
                    val suspensionDateString = if (enableSuspension && suspendedUntil != null) {
                        dateFormat.format(suspendedUntil)
                    } else {
                        null
                    }
                    val finalSuspensionReason = if (enableSuspension && selectedSuspensionReason != null) {
                        if (selectedSuspensionReason == "Other") {
                            suspensionNotes
                        } else {
                            selectedSuspensionReason
                        }
                    } else {
                        null
                    }
                    
                    viewModel.updateProject(
                        projectId = projectId,
                        projectName = projectName,
                        description = description,
                        client = client,
                        location = location,
                        currency = currency,
                        startDate = startTimestamp,
                        endDate = endTimestamp,
                        handoverDate = handoverDateString,
                        maintenanceDate = maintenanceDateString,
                        totalBudget = totalBudget,
                        managerId = selectedManagerId,
                        teamMemberIds = updatedTeamMembers.toList(),
                        departmentBudgets = departmentBudgets,
                        status = projectStatus,
                        isSuspended = enableSuspension,
                        suspensionDate = suspensionDateString,
                        suspensionReason = finalSuspensionReason
                    )
                    
                    // Reload project to get updated data
                    viewModel.loadProjectForEdit(projectId)
                },
                onAddMember = {
                    // Show Add Team Member sheet
                    showViewAllTeamMembersSheet = false
                    showAddTeamMemberSheet = true
                },
                onRefresh = {
                    // Refresh team members list
                    viewModel.loadProjectForEdit(projectId)
                }
            )
        }
        
        // Add Team Member Sheet
        if (showAddTeamMemberSheet && editingProject != null) {
            // Filter out already selected team members and current project manager
            val unselectedUsers = availableUsers.filter { 
                it.phone !in selectedTeamMembers && it.phone != selectedManagerId 
            }
            val unselectedApprovers = availableApprovers.filter { 
                it.phone !in selectedTeamMembers && it.phone != selectedManagerId 
            }
            
            AddTeamMemberSheet(
                availableUsers = unselectedUsers,
                availableApprovers = unselectedApprovers,
                onDismiss = { showAddTeamMemberSheet = false },
                onAddMember = { phone ->
                    // Add to local state
                    selectedTeamMembers = selectedTeamMembers + phone
                    
                    // Update backend
                    val updatedTeamMembers = selectedTeamMembers + phone
                    val startTimestamp = startDate?.let { Timestamp(it) } ?: Timestamp.now()
                    val endTimestamp = endDate?.let { Timestamp(it) }
                    
                    // Format suspension data
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    val suspensionDateString = if (enableSuspension && suspendedUntil != null) {
                        dateFormat.format(suspendedUntil)
                    } else {
                        null
                    }
                    val finalSuspensionReason = if (enableSuspension && selectedSuspensionReason != null) {
                        if (selectedSuspensionReason == "Other") {
                            suspensionNotes
                        } else {
                            selectedSuspensionReason
                        }
                    } else {
                        null
                    }
                    
                    viewModel.updateProject(
                        projectId = projectId,
                        projectName = projectName,
                        description = description,
                        client = client,
                        location = location,
                        currency = currency,
                        startDate = startTimestamp,
                        endDate = endTimestamp,
                        totalBudget = totalBudget,
                        managerId = selectedManagerId,
                        teamMemberIds = updatedTeamMembers.toList(),
                        departmentBudgets = departmentBudgets,
                        status = projectStatus,
                        isSuspended = enableSuspension,
                        suspensionDate = suspensionDateString,
                        suspensionReason = finalSuspensionReason
                    )
                    
                    // Reload project to get updated data
                    viewModel.loadProjectForEdit(projectId)
                }
            )
        }
        
        // Suspended Until Date Picker
        if (showSuspendedUntilDatePicker) {
            EditProjectDatePickerDialog(
                onDateSelected = { date ->
                    suspendedUntil = date
                    suspendedUntilDatePickerState.selectedDateMillis = date.time
                    showSuspendedUntilDatePicker = false
                },
                onDismiss = { showSuspendedUntilDatePicker = false },
                datePickerState = suspendedUntilDatePickerState,
                title = "Select Suspended Until Date"
            )
        }
        
        // Planned Start Date Picker
        if (showPlannedStartDatePicker) {
            EditProjectDatePickerDialog(
                onDateSelected = { selectedDate: Date ->
                    startDate = selectedDate
                    plannedStartDatePickerState.selectedDateMillis = selectedDate.time
                    showPlannedStartDatePicker = false
                },
                onDismiss = { showPlannedStartDatePicker = false },
                datePickerState = plannedStartDatePickerState,
                title = "Select Planned Start Date"
            )
        }
        
        // Handover Date Picker
        if (showHandoverDatePicker) {
            val minDateMillis = startDate?.time
            if (minDateMillis != null) {
                LaunchedEffect(showHandoverDatePicker) {
                    if (handoverDate != null) {
                        handoverDatePickerState.selectedDateMillis = maxOf(handoverDate!!.time, minDateMillis)
                    } else {
                        handoverDatePickerState.selectedDateMillis = minDateMillis
                    }
                }
            }
            
            EditProjectDatePickerDialog(
                onDateSelected = { selectedDate: Date ->
                    // Validate: Handover date must be >= Planned Start Date
                    val currentStartDate = startDate
                    if (currentStartDate != null) {
                        val calendarSelected = java.util.Calendar.getInstance().apply {
                            time = selectedDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        val calendarPlanned = java.util.Calendar.getInstance().apply {
                            time = currentStartDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        if (calendarSelected.time < calendarPlanned.time) {
                            android.widget.Toast.makeText(
                                context,
                                "Handover date must be on or after Planned Start Date",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            return@EditProjectDatePickerDialog
                        }
                    }
                    handoverDate = selectedDate
                    handoverDatePickerState.selectedDateMillis = selectedDate.time
                    handoverDateError = null
                    showHandoverDatePicker = false
                },
                onDismiss = { showHandoverDatePicker = false },
                datePickerState = handoverDatePickerState,
                title = "Select Handover Date",
                minimumDateMillis = minDateMillis
            )
        }
        
        // Maintenance Date Picker
        if (showMaintenanceDatePicker) {
            val minDateForMaintenance = handoverDate ?: startDate
            val minDateMillis = minDateForMaintenance?.time
            if (minDateMillis != null) {
                LaunchedEffect(showMaintenanceDatePicker) {
                    if (maintenanceDate != null) {
                        maintenanceDatePickerState.selectedDateMillis = maxOf(maintenanceDate!!.time, minDateMillis)
                    } else {
                        maintenanceDatePickerState.selectedDateMillis = minDateMillis
                    }
                }
            }
            
            EditProjectDatePickerDialog(
                onDateSelected = { selectedDate: Date ->
                    // Validate: Maintenance date must be >= Handover Date (or Planned Start Date)
                    if (minDateForMaintenance != null) {
                        val calendarSelected = java.util.Calendar.getInstance().apply {
                            time = selectedDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        val calendarMin = java.util.Calendar.getInstance().apply {
                            time = minDateForMaintenance
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        if (calendarSelected.time < calendarMin.time) {
                            val minDateName = if (handoverDate != null) "Handover Date" else "Planned Start Date"
                            android.widget.Toast.makeText(
                                context,
                                "Maintenance date must be on or after $minDateName",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                            return@EditProjectDatePickerDialog
                        }
                    }
                    maintenanceDate = selectedDate
                    maintenanceDatePickerState.selectedDateMillis = selectedDate.time
                    maintenanceDateError = null
                    showMaintenanceDatePicker = false
                },
                onDismiss = { showMaintenanceDatePicker = false },
                datePickerState = maintenanceDatePickerState,
                title = "Select Maintenance Date",
                minimumDateMillis = minDateMillis
            )
        }
    }
    
}

/**
 * Date Picker Dialog Component for Edit Project Screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditProjectDatePickerDialog(
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    datePickerState: DatePickerState,
    title: String,
    minimumDateMillis: Long? = null
) {
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        // Validate minimum date if set
                        if (minimumDateMillis != null && millis < minimumDateMillis) {
                            return@TextButton
                        }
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
        Column {
            // Show warning if minimum date is set
            if (minimumDateMillis != null) {
                val minimumDate = Date(minimumDateMillis)
                val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                Text(
                    text = "Please select a date on or after ${dateFormatter.format(minimumDate)}",
                    fontSize = 12.sp,
                    color = Color(0xFF007AFF),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            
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
}

/**
 * Reusable card component for project fields with edit functionality
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectFieldCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    content: String,
    isEditing: Boolean,
    onEditClick: () -> Unit,
    onSave: () -> Unit,
    editContent: @Composable () -> Unit,
    displayContent: @Composable () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                // Edit button - pencil icon
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (isEditing) {
                editContent()
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { onEditClick() }) {
                        Text("Cancel", color = Color.Gray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSave,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4))
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            } else {
                Surface(
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        displayContent()
                    }
                }
            }
        }
    }
}

/**
 * Date Field Card with date picker and "Past Date" badge
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateFieldCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    title: String,
    date: Date?,
    isEditing: Boolean,
    onEditClick: () -> Unit,
    onDateClick: () -> Unit,
    onSave: () -> Unit,
    minDate: Date? = null,
    errorMessage: String? = null,
    infoText: String? = null
) {
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val currentDate = remember {
        java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.time
    }
    
    val isPastDate = remember(date) {
        date?.let {
            val calendarDate = java.util.Calendar.getInstance().apply {
                time = it
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            calendarDate.time < currentDate.time
        } ?: false
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                // Edit button - pencil icon
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            if (isEditing) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onDateClick() },
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = date?.let { dateFormatter.format(it) } ?: "Select date",
                            fontSize = 16.sp,
                            color = if (date == null) Color(0xFF8E8E93) else Color.Black,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = "Select Date",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        fontSize = 12.sp,
                        color = Color(0xFFD32F2F),
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { onEditClick() }) {
                        Text("Cancel", color = Color.Gray)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onSave,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4))
                    ) {
                        Text("Save", color = Color.White)
                    }
                }
            } else {
                Surface(
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = date?.let { dateFormatter.format(it) } ?: "No date set",
                                    fontSize = 16.sp,
                                    color = Color.Black,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (infoText != null) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = infoText,
                                        fontSize = 12.sp,
                                        color = Color(0xFF8E8E93)
                                    )
                                }
                            }
                            if (isPastDate) {
                                Surface(
                                    color = Color(0xFFFF9800),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.padding(start = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DateRange,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Past Date",
                                            fontSize = 10.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Team Management Card with search functionality and chip-based selection
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamManagementCard(
    isEditing: Boolean,
    onEditClick: () -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    availableApprovers: List<User>,
    availableUsers: List<User>,
    temporaryApprovers: List<TemporaryApprover>,
    selectedManagerId: String,
    onManagerSelected: (String) -> Unit,
    selectedTeamMembers: Set<String>,
    onTeamMemberToggle: (String) -> Unit,
    onRemoveTeamMember: (String) -> Unit,
    onAddTempApprover: (User) -> Unit,
    onViewAllTeamMembers: () -> Unit = {}
) {
    var projectManagerSearch by remember { mutableStateOf("") }
    var teamMembersSearch by remember { mutableStateOf("") }
    var showProjectManagerDropdown by remember { mutableStateOf(false) }
    var showTeamMembersDropdown by remember { mutableStateOf(false) }
    var showTempApproverModal by remember { mutableStateOf(false) }
    
    val selectedManager = availableApprovers.find { it.phone == selectedManagerId }
    val selectedTeamMembersList = availableUsers.filter { it.phone in selectedTeamMembers }
    
    // Filter approvers based on search
    val filteredApprovers = if (projectManagerSearch.isBlank()) {
        availableApprovers
    } else {
        availableApprovers.filter {
            it.name.contains(projectManagerSearch, ignoreCase = true) ||
            it.phone.contains(projectManagerSearch, ignoreCase = true)
        }
    }
    
    // Filter users based on search
    val filteredUsers = if (teamMembersSearch.isBlank()) {
        availableUsers
    } else {
        availableUsers.filter {
            it.name.contains(teamMembersSearch, ignoreCase = true) ||
            it.phone.contains(teamMembersSearch, ignoreCase = true)
        }
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Team Management",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                // Close button - only show when editing
                if (isEditing) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            
            if (isEditing) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // Project Manager Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Project Manager",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
                Text(
                    text = "Select the project approver",
                    fontSize = 12.sp,
                    color = Color(0xFF8E8E93),
                    modifier = Modifier.padding(start = 26.dp, bottom = 8.dp)
                )
                Box {
                    OutlinedTextField(
                        value = projectManagerSearch,
                        onValueChange = {
                            projectManagerSearch = it
                            showProjectManagerDropdown = it.isNotBlank()
                        },
                        placeholder = {
                            Text(
                                text = "Search project manager...",
                                fontSize = 14.sp,
                                color = Color(0xFF8E8E93)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF4285F4),
                            unfocusedBorderColor = Color(0xFFE5E5E5)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color(0xFF8E8E93),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    // Dropdown for Project Manager
                    if (showProjectManagerDropdown && filteredApprovers.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = 56.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                            ) {
                                items(filteredApprovers.size) { index ->
                                    val approver = filteredApprovers[index]
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onManagerSelected(approver.phone)
                                                projectManagerSearch = approver.name
                                                showProjectManagerDropdown = false
                                            },
                                        color = if (selectedManagerId == approver.phone) Color(0xFFE3F2FD) else Color.White
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = approver.name,
                                                fontSize = 14.sp,
                                                color = Color.Black,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = approver.phone,
                                                fontSize = 12.sp,
                                                color = Color(0xFF8E8E93)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(20.dp))
                
                // Team Members Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Team Members",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
                Text(
                    text = "Add team members to the project",
                    fontSize = 12.sp,
                    color = Color(0xFF8E8E93),
                    modifier = Modifier.padding(start = 26.dp, bottom = 8.dp)
                )
                Box {
                    OutlinedTextField(
                        value = teamMembersSearch,
                        onValueChange = {
                            teamMembersSearch = it
                            showTeamMembersDropdown = it.isNotBlank()
                        },
                        placeholder = {
                            Text(
                                text = "Search team members...",
                                fontSize = 14.sp,
                                color = Color(0xFF8E8E93)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF4285F4),
                            unfocusedBorderColor = Color(0xFFE5E5E5)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = Color(0xFF8E8E93),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    )
                    // Dropdown for Team Members
                    if (showTeamMembersDropdown && filteredUsers.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = 56.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                            ) {
                                items(filteredUsers.size) { index ->
                                    val user = filteredUsers[index]
                                    val isSelected = selectedTeamMembers.contains(user.phone)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onTeamMemberToggle(user.phone)
                                                teamMembersSearch = ""
                                                showTeamMembersDropdown = false
                                            },
                                        color = if (isSelected) Color(0xFFE8F5E9) else Color.White
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = user.name,
                                                fontSize = 14.sp,
                                                color = Color.Black,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = user.phone,
                                                fontSize = 12.sp,
                                                color = Color(0xFF8E8E93)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Selected Team Members Section
                if (selectedTeamMembersList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = "Selected Team Members",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    // Use wrapContentHeight and wrapContentWidth for chips to wrap
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        selectedTeamMembersList.chunked(3).forEach { chunk ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                chunk.forEach { member ->
                                    Chip(
                                        text = member.name,
                                        initial = member.name.firstOrNull()?.uppercaseChar() ?: '?',
                                        onRemove = { onRemoveTeamMember(member.phone) }
                                    )
                                }
                            }
                        }
                    }
                }
                
                // Temporary Approvers Section
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Temporary Approvers",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (temporaryApprovers.isEmpty()) "No temporary approver assigned" else "${temporaryApprovers.size} temporary approver(s)",
                        fontSize = 12.sp,
                        color = Color(0xFF8E8E93)
                    )
                    TextButton(
                        onClick = { showTempApproverModal = true }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Add",
                            fontSize = 14.sp,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                // Show Temporary Approvers List if any exist
                if (temporaryApprovers.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    temporaryApprovers.forEach { tempApprover ->
                        Surface(
                            color = Color(0xFFFFF3E0),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = null,
                                        tint = Color(0xFFFF9800),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tempApprover.approverName,
                                        fontSize = 14.sp,
                                        color = Color.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(
                                    text = tempApprover.approverPhone,
                                    fontSize = 12.sp,
                                    color = Color(0xFF8E8E93),
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }

                // Save Team Button
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save Team",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            } else {
                // Display Mode
                Spacer(modifier = Modifier.height(12.dp))
                
                // Project Manager Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(18.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = null,
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Project Manager",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                }
                Text(
                    text = "Select project approver (single selection)",
                    fontSize = 12.sp,
                    color = Color(0xFF8E8E93),
                    modifier = Modifier.padding(start = 26.dp, bottom = 8.dp)
                )
                Box {
                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showProjectManagerDropdown = !showProjectManagerDropdown }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = selectedManager?.name ?: "No manager selected",
                                fontSize = 16.sp,
                                color = Color.Black
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF8E8E93),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    
                    // Dropdown for Project Manager
                    if (showProjectManagerDropdown && availableApprovers.isNotEmpty()) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = 56.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                            ) {
                                items(availableApprovers.size) { index ->
                                    val approver = availableApprovers[index]
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onManagerSelected(approver.phone)
                                                showProjectManagerDropdown = false
                                            },
                                        color = if (selectedManagerId == approver.phone) Color(0xFFE3F2FD) else Color.White
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = approver.name,
                                                fontSize = 14.sp,
                                                color = Color.Black,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(end = 8.dp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = approver.phone,
                                                fontSize = 12.sp,
                                                color = Color(0xFF8E8E93)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Team Members Section
                if (selectedTeamMembersList.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Team Members",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                    }
                    
                    // Show only the first team member
                    val firstMember = selectedTeamMembersList.first()
                    val memberInitial = firstMember.name.firstOrNull()?.uppercaseChar() ?: '?'
                    
                    Surface(
                        color = Color(0xFFF5F5F5),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Avatar circle with initial
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFFB3E5FC), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = memberInitial.toString(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = firstMember.name,
                                    fontSize = 16.sp,
                                    color = Color.Black,
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = Color(0xFF8E8E93),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = firstMember.phone,
                                        fontSize = 14.sp,
                                        color = Color(0xFF8E8E93)
                                    )
                                }
                            }
                        }
                    }
                    
                    // View All Team Members Button
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewAllTeamMembers() },
                        color = Color(0xFFE3F2FD),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Groups,
                                    contentDescription = null,
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "View All Team Members",
                                    fontSize = 16.sp,
                                    color = Color(0xFF4285F4),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color(0xFF4285F4),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
            
            // Temporary Approver Selection Modal
            if (showTempApproverModal) {
                AssignTempApproverModal(
                    availableApprovers = availableApprovers,
                    onDismiss = { showTempApproverModal = false },
                    onSelectApprover = { approver ->
                        onAddTempApprover(approver)
                        showTempApproverModal = false
                    }
                )
            }
        }
    }
}

/**
 * Modal Bottom Sheet for Assigning Temporary Approver
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignTempApproverModal(
    availableApprovers: List<User>,
    onDismiss: () -> Unit,
    onSelectApprover: (User) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedApproverPhone by remember { mutableStateOf<String?>(null) }
    
    val filteredApprovers = if (searchQuery.isBlank()) {
        availableApprovers
    } else {
        availableApprovers.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.phone.contains(searchQuery, ignoreCase = true)
        }
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header with Cancel button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancel",
                        fontSize = 16.sp,
                        color = Color(0xFF4285F4)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Title
            Text(
                text = "Assign Temp Approver",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = "Search by name or phone number",
                        fontSize = 14.sp,
                        color = Color(0xFF8E8E93)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF4285F4),
                    unfocusedBorderColor = Color(0xFFE5E5E5)
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Approvers List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApprovers.size) { index ->
                    val approver = filteredApprovers[index]
                    val isSelected = selectedApproverPhone == approver.phone
                    val initial = approver.name.firstOrNull()?.uppercaseChar() ?: '?'
                    
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedApproverPhone = approver.phone
                                onSelectApprover(approver)
                            },
                        color = if (isSelected) Color(0xFFE3F2FD) else Color.White,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Avatar with initial
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color(0xFFE3F2FD), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initial.toString(),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4285F4)
                                    )
                                }
                                
                                // Name and Phone
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = approver.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = approver.phone,
                                        fontSize = 14.sp,
                                        color = Color(0xFF8E8E93)
                                    )
                                }
                            }
                            
                            // Radio Button
                            RadioButton(
                                selected = isSelected,
                                onClick = {
                                    selectedApproverPhone = approver.phone
                                    onSelectApprover(approver)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Chip component for selected team members
 */
@Composable
fun Chip(
    text: String,
    initial: Char,
    onRemove: () -> Unit
) {
    Surface(
        color = Color(0xFFE8F5E9),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .background(Color(0xFF4CAF50), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial.toString(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Text(
                text = text,
                fontSize = 14.sp,
                color = Color(0xFF2E7D32),
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove",
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomDatePickerDialog(
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    datePickerState: DatePickerState,
    title: String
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

/**
 * View All Team Members Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ViewAllTeamMembersSheet(
    teamMembers: List<User>,
    onDismiss: () -> Unit,
    onDeleteMember: (String) -> Unit,
    onAddMember: () -> Unit = {},
    onRefresh: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredMembers = if (searchQuery.isBlank()) {
        teamMembers
    } else {
        teamMembers.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
            it.phone.contains(searchQuery, ignoreCase = true)
        }
    }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .background(Color.White)
                .padding(top = 24.dp)
        ) {
            // Blue Header
            Surface(
                color = Color(0xFF4285F4),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    // Back icon in top-left
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    
                    // Centered title and member count
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "TEAM MEMBERS",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${filteredMembers.size} members",
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                    
                    // Action icons in top-right
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onAddMember,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PersonAdd,
                                contentDescription = "Add Member",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Refresh",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
            
            // Search Bar
            Surface(
                color = Color(0xFFF5F5F5),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search members...",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFF5F5F5),
                        unfocusedContainerColor = Color(0xFFF5F5F5)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }
            
            // Spacing between search bar and team member list
            Spacer(modifier = Modifier.height(16.dp))
            
            // Team Members List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(top = 8.dp)
            ) {
                items(filteredMembers) { member ->
                    TeamMemberListItem(
                        member = member,
                        onDelete = { onDeleteMember(member.phone) }
                    )
                }
            }
        }
    }
}

/**
 * Team Member List Item
 */
@Composable
fun TeamMemberListItem(
    member: User,
    onDelete: () -> Unit
) {
    val memberInitial = member.name.firstOrNull()?.uppercaseChar() ?: '?'
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFFB3E5FC), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = memberInitial.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Name and Contact Info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = member.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = member.phone,
                        fontSize = 14.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF4285F4), CircleShape)
                    )
                    Text(
                        text = "User",
                        fontSize = 12.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
            }
            
            // Delete Button
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * Add Team Member Sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTeamMemberSheet(
    availableUsers: List<User>,
    availableApprovers: List<User>,
    onDismiss: () -> Unit,
    onAddMember: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    
    // Only show users (no approvers) - filter out approvers
    val allUsers = remember(availableUsers, availableApprovers) {
        // Only include users, exclude approvers
        availableUsers
            .distinctBy { it.phone }
            .map { user ->
                user to false // All shown users are regular users, not approvers
            }
    }
    
    val filteredUsers = if (searchQuery.isBlank()) {
        allUsers
    } else {
        allUsers.filter { (user, _) ->
            user.name.contains(searchQuery, ignoreCase = true) ||
            user.phone.contains(searchQuery, ignoreCase = true) ||
            (user.email?.contains(searchQuery, ignoreCase = true) == true)
        }
    }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
        ) {
            // Header
            Surface(
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Cancel",
                            fontSize = 16.sp,
                            color = Color(0xFF4285F4),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "Add Team Member",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.width(60.dp)) // Balance the layout
                }
            }
            
            // Search Bar
            Surface(
                color = Color(0xFFF5F5F5),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search by name, phone, or email...",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFF5F5F5),
                        unfocusedContainerColor = Color(0xFFF5F5F5)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                )
            }
            
            // Users List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredUsers.size) { index ->
                    val (user, isApprover) = filteredUsers[index]
                    AddTeamMemberListItem(
                        user = user,
                        isApprover = isApprover,
                        onAdd = { onAddMember(user.phone) }
                    )
                }
            }
        }
    }
}

/**
 * Add Team Member List Item
 */
@Composable
fun AddTeamMemberListItem(
    user: User,
    isApprover: Boolean,
    onAdd: () -> Unit
) {
    val userInitial = user.name.firstOrNull()?.uppercaseChar() ?: '?'
    val avatarColor = if (isApprover) Color(0xFFFF9800) else Color(0xFFB3E5FC)
    val roleColor = if (isApprover) Color(0xFFFF9800) else Color(0xFF4285F4)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Avatar
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(avatarColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = userInitial.toString(),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Name and Contact Info
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = user.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = Color(0xFF8E8E93),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = user.phone,
                        fontSize = 14.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(roleColor, CircleShape)
                    )
                    Text(
                        text = if (isApprover) "Approver" else "User",
                        fontSize = 12.sp,
                        color = Color(0xFF8E8E93)
                    )
                }
            }
            
            // Add Button
            IconButton(
                onClick = onAdd,
                modifier = Modifier.size(40.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color(0xFF4285F4), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Add",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
} 