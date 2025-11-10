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
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var newDepartmentName by remember { mutableStateOf("") }
    var newDepartmentBudget by remember { mutableStateOf("") }
    
    // Delete dialog state
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteMenu by remember { mutableStateOf(false) }
    val canDeleteProject by viewModel.canDeleteProject.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Project status
    var projectStatus by remember { mutableStateOf("DRAFT") }
    var showStatusDropdown by remember { mutableStateOf(false) }
    val statusOptions = listOf("DRAFT", "ACTIVE", "INACTIVE", "COMPLETED", "HANDOVER")
    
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
    
    // Load project for editing when screen opens
    LaunchedEffect(projectId) {
        viewModel.loadProjectForEdit(projectId)
        tempApproverViewModel.loadTemporaryApprovers(projectId)
    }
    
    // Update form when project is loaded
    LaunchedEffect(editingProject) {
        editingProject?.let { project ->
            projectName = project.name
            description = project.description
            client = project.client
            location = project.location
            currency = project.currency.ifEmpty { "INR" }
            selectedManagerId = project.managerId ?: project.managerIds.firstOrNull() ?: ""
            selectedTeamMembers = project.teamMembers.toSet()
            projectStatus = project.status
            
            project.startDate?.let { start ->
                val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                startDate = inputFormat.parse(start)
            }
            
            project.endDate?.let { end ->
                val inputFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                endDate = inputFormat.parse(end)
            }
        }
    }
    
    // Handle success message
    LaunchedEffect(successMessage) {
        successMessage?.let { message ->
            if (message.contains("deleted", ignoreCase = true)) {
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
                onNavigateBack()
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
        
        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF4285F4))
            }
        } else if (editingProject != null) {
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
                                        .clickable { showStatusDropdown = true },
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
                                            text = projectStatus,
                                            fontSize = 16.sp,
                                            color = Color(0xFF4285F4),
                                            fontWeight = FontWeight.Medium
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
                                    expanded = showStatusDropdown,
                                    onDismissRequest = { showStatusDropdown = false },
                                    modifier = Modifier.background(Color.White, RoundedCornerShape(8.dp))
                                ) {
                                    statusOptions.forEach { status ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = status,
                                                        fontSize = 16.sp,
                                                        color = Color.Black
                                                    )
                                                    if (status == projectStatus) {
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
                            if (projectName.isNotBlank() && selectedManagerId.isNotBlank() && selectedTeamMembers.isNotEmpty()) {
                                val startTimestamp = startDate?.let { Timestamp(it) } ?: Timestamp.now()
                                val endTimestamp = endDate?.let { Timestamp(it) }
                                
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
                                    teamMemberIds = selectedTeamMembers.toList(),
                                    departmentBudgets = departmentBudgets,
                                    status = projectStatus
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
                                text = "Save Changes",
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
        } else {
            // Project not found
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Project not found")
            }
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
                        status = projectStatus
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
                        status = projectStatus
                    )
                    
                    // Reload project to get updated data
                    viewModel.loadProjectForEdit(projectId)
                }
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
                Surface(
                    color = Color(0xFFF5F5F5),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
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
                
                // Save Project Manager Button
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        // Save project manager logic can be added here
                        // For now, it's just a placeholder
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4285F4)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Save Project Manager",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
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
    
    // Combine all users and approvers, mark approvers, and ensure no duplicates
    val allUsers = remember(availableUsers, availableApprovers) {
        val approverPhones = availableApprovers.map { it.phone }.toSet()
        val allPeople = (availableUsers + availableApprovers)
            .distinctBy { it.phone }
            .map { user ->
                user to approverPhones.contains(user.phone)
            }
        allPeople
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