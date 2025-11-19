package com.deeksha.avr.ui.view.productionhead

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Project
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.deeksha.avr.utils.FormatUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.util.Log

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionHeadProjectsTab(
    onNavigateToProject: (String) -> Unit,
    onNavigateToNewProject: () -> Unit,
    onNavigateToEditProject: (String) -> Unit,
    onNavigateToNewProjectForResubmission: (String) -> Unit,
    onNavigateToOverallReports: () -> Unit = {},
    onLogout: () -> Unit,
    projectViewModel: ProjectViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    productionHeadViewModel: ProductionHeadViewModel = hiltViewModel()
) {
    val projects by projectViewModel.projects.collectAsState()
    val isLoading by projectViewModel.isLoading.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user
    
    // Business name state
    var businessName by remember { mutableStateOf("Business") } // Default fallback
    val scope = rememberCoroutineScope()
    
    // Fetch business name from customer data
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val firebaseUser = FirebaseAuth.getInstance().currentUser
                if (firebaseUser != null) {
                    // For Production Head, their UID is the customerId
                    val customerId = firebaseUser.uid
                    val firestore = FirebaseFirestore.getInstance()
                    val customerDoc = firestore.collection("customers")
                        .document(customerId)
                        .get()
                        .await()
                    
                    if (customerDoc.exists()) {
                        val fetchedBusinessName = customerDoc.getString("businessName")
                        if (!fetchedBusinessName.isNullOrBlank()) {
                            businessName = fetchedBusinessName
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("ProductionHeadProjectsTab", "Error fetching business name: ${e.message}")
            }
        }
    }
    
    // Filter state
    var selectedFilter by remember { mutableStateOf("All") }
    var showFilterDropdown by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    
    // Search state
    var searchQuery by remember { mutableStateOf("") }
    
    val filterOptions = listOf("All", "Active", "Completed", "Suspended", "Maintenance", "Draft", "Locked")
    
    LaunchedEffect(Unit) {
        projectViewModel.loadProjects()
        authViewModel.refreshUserData()
    }
    
    // Sort projects by status priority: In-review, Active, Locked, Completed, Maintenance, Suspended
    val statusPriority = mapOf(
        "IN REVIEW" to 0,
        "ACTIVE" to 1,
        "LOCKED" to 2,
        "COMPLETED" to 3,
        "MAINTENANCE" to 4,
        "SUSPENDED" to 5,
        "DRAFT" to 6,
        "REVIEW REJECTED" to 7
    )
    
    fun getProjectStatusPriority(project: Project): Int {
        // Check suspension status
        val suspensionStatus = if (project.isSuspended == true && !project.suspensionDate.isNullOrBlank()) {
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                dateFormatter.isLenient = false
                val suspensionDate = dateFormatter.parse(project.suspensionDate)
                if (suspensionDate != null) {
                    val today = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    val suspensionDateAtMidnight = java.util.Calendar.getInstance().apply {
                        time = suspensionDate
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    if (today.time <= suspensionDateAtMidnight.time) "SUSPENDED" else null
                } else null
            } catch (e: Exception) { null }
        } else null
        
        // Check maintenance status
        val maintenanceStatus = if (!project.maintenanceDate.isNullOrBlank()) {
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                dateFormatter.isLenient = false
                val maintenanceDate = dateFormatter.parse(project.maintenanceDate)
                if (maintenanceDate != null) {
                    val today = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    val maintenanceDateAtMidnight = java.util.Calendar.getInstance().apply {
                        time = maintenanceDate
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    if (today.time > maintenanceDateAtMidnight.time) "COMPLETED" else "MAINTENANCE"
                } else null
            } catch (e: Exception) { null }
        } else null
        
        val displayStatus = suspensionStatus ?: maintenanceStatus ?: project.status
        return statusPriority[displayStatus] ?: 99
    }
    
    // Filter projects based on selected filter and search query
    val filteredProjects = remember(projects, selectedFilter, searchQuery) {
        // First apply status filter
        val statusFiltered = when (selectedFilter) {
            "Active" -> projects.filter { 
                val suspensionStatus = if (it.isSuspended == true && !it.suspensionDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val suspensionDate = dateFormatter.parse(it.suspensionDate)
                        if (suspensionDate != null) {
                            val today = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            val suspensionDateAtMidnight = java.util.Calendar.getInstance().apply {
                                time = suspensionDate
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            today.time <= suspensionDateAtMidnight.time
                        } else false
                    } catch (e: Exception) { false }
                } else false
                val maintenanceStatus = if (!it.maintenanceDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
                        if (maintenanceDate != null) {
                            val today = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            val maintenanceDateAtMidnight = java.util.Calendar.getInstance().apply {
                                time = maintenanceDate
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            today.time <= maintenanceDateAtMidnight.time
                        } else false
                    } catch (e: Exception) { false }
                } else false
                !suspensionStatus && !maintenanceStatus && (it.status == "ACTIVE" || it.status == "DRAFT")
            }
            "Completed" -> projects.filter { 
                val maintenanceStatus = if (!it.maintenanceDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
                        if (maintenanceDate != null) {
                            val today = java.util.Calendar.getInstance().apply {
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            val maintenanceDateAtMidnight = java.util.Calendar.getInstance().apply {
                                time = maintenanceDate
                                set(java.util.Calendar.HOUR_OF_DAY, 0)
                                set(java.util.Calendar.MINUTE, 0)
                                set(java.util.Calendar.SECOND, 0)
                                set(java.util.Calendar.MILLISECOND, 0)
                            }.time
                            today.time > maintenanceDateAtMidnight.time
                        } else false
                    } catch (e: Exception) { false }
                } else false
                it.status == "COMPLETED" || maintenanceStatus
            }
            "Suspended" -> projects.filter { 
                it.isSuspended == true && !it.suspensionDate.isNullOrBlank() && try {
                    val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    dateFormatter.isLenient = false
                    val suspensionDate = dateFormatter.parse(it.suspensionDate)
                    if (suspensionDate != null) {
                        val today = java.util.Calendar.getInstance().apply {
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        val suspensionDateAtMidnight = java.util.Calendar.getInstance().apply {
                            time = suspensionDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        today.time <= suspensionDateAtMidnight.time
                    } else false
                } catch (e: Exception) { false }
            }
            "Maintenance" -> projects.filter { 
                !it.maintenanceDate.isNullOrBlank() && try {
                    val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    dateFormatter.isLenient = false
                    val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
                    if (maintenanceDate != null) {
                        val today = java.util.Calendar.getInstance().apply {
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        val maintenanceDateAtMidnight = java.util.Calendar.getInstance().apply {
                            time = maintenanceDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        today.time <= maintenanceDateAtMidnight.time
                    } else false
                } catch (e: Exception) { false }
            }
            "Draft" -> projects.filter { it.status == "DRAFT" }
            "Locked" -> projects.filter { it.status == "LOCKED" }
            else -> projects
        }
        
        // Then apply search filter if query is not empty
        val searchFiltered = if (searchQuery.isNotBlank()) {
            statusFiltered.filter { project ->
                project.name.contains(searchQuery, ignoreCase = true) ||
                project.description.contains(searchQuery, ignoreCase = true) ||
                project.client.contains(searchQuery, ignoreCase = true) ||
                project.location.contains(searchQuery, ignoreCase = true) ||
                (project.categories?.any { it.contains(searchQuery, ignoreCase = true) } == true)
            }
        } else {
            statusFiltered
        }
        
        // Sort by status priority
        searchFiltered.sortedBy { getProjectStatusPriority(it) }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
    ) {
        // Top Header Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Left: Business Name
            Text(
                text = businessName,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            
            // Right: Filter dropdown and Menu
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Filter Dropdown
                Box {
                    Surface(
                        modifier = Modifier
                            .clickable { showFilterDropdown = true },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = selectedFilter,
                                fontSize = 14.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    
                    DropdownMenu(
                        expanded = showFilterDropdown,
                        onDismissRequest = { showFilterDropdown = false },
                        modifier = Modifier.background(Color.White, RoundedCornerShape(8.dp))
                    ) {
                        filterOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = option,
                                            fontSize = 14.sp,
                                            color = Color.Black
                                        )
                                        if (option == selectedFilter) {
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
                                    selectedFilter = option
                                    showFilterDropdown = false
                                }
                            )
                        }
                    }
                }
                
                // Hamburger Menu (Three lines)
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
        
        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = {
                Text(
                    text = "Search projects...",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1976D2),
                unfocusedBorderColor = Color(0xFFE0E0E0),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )
        
        // Project Count
        Text(
            text = "${filteredProjects.size} projects",
            fontSize = 16.sp,
            color = Color.Gray,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            textAlign = TextAlign.Center
        )
        
        // Projects List
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (filteredProjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No projects found",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { projectViewModel.loadProjects() }) {
                        Text("Retry")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredProjects) { project ->
                    ProductionHeadProjectCardWithStatus(
                        project = project,
                        onClick = {
                            project.id?.let { projectId ->
                                if (project.status == "REVIEW REJECTED") {
                                    onNavigateToNewProjectForResubmission(projectId)
                                } else {
                                    onNavigateToProject(projectId)
                                }
                            }
                        },
                        onEditClick = { 
                            project.id?.let { projectId ->
                                // Preload project data instantly for smooth navigation
                                productionHeadViewModel.preloadProjectForEdit(project)
                                // Navigate immediately - state will propagate during navigation
                                onNavigateToEditProject(projectId)
                            }
                        }
                    )
                }
            }
        }
        }
        
        // Report FAB - Left aligned
        FloatingActionButton(
            onClick = onNavigateToOverallReports,
            containerColor = Color(0xFF007AFF),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
                .size(56.dp),
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 12.dp
            )
        ) {
            Icon(
                Icons.Default.Description,
                contentDescription = "Reports",
                modifier = Modifier.size(24.dp)
            )
        }
    }
    
    // Menu Bottom Sheet
    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Menu",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = "Settings & Account",
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = { showMenu = false }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.Black
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Sign Out
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            authViewModel.logout()
                            onLogout()
                            showMenu = false
                        },
                    color = Color(0xFFFFEBEE),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF44336)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ExitToApp,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sign Out",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFF44336)
                            )
                            Text(
                                text = "Logout from your account",
                                fontSize = 12.sp,
                                color = Color(0xFFF44336)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProductionHeadProjectCardWithStatus(
    project: Project,
    onClick: () -> Unit,
    onEditClick: () -> Unit = {}
) {
    // Check suspension status from backend
    val suspensionStatus = remember(project.isSuspended, project.suspensionDate) {
        if (project.isSuspended == true && !project.suspensionDate.isNullOrBlank()) {
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                dateFormatter.isLenient = false
                val suspensionDate = dateFormatter.parse(project.suspensionDate)
                
                if (suspensionDate != null) {
                    val today = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    
                    val suspensionDateAtMidnight = java.util.Calendar.getInstance().apply {
                        time = suspensionDate
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    
                    if (today.time <= suspensionDateAtMidnight.time) {
                        "SUSPENDED"
                    } else {
                        null
                    }
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    // Check maintenance date
    val maintenanceStatus = remember(project.maintenanceDate) {
        if (project.maintenanceDate.isNullOrBlank()) {
            null
        } else {
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                dateFormatter.isLenient = false
                val maintenanceDate = dateFormatter.parse(project.maintenanceDate)
                
                if (maintenanceDate != null) {
                    val today = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    
                    val maintenanceDateAtMidnight = java.util.Calendar.getInstance().apply {
                        time = maintenanceDate
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    
                    val isMaintenanceDatePassed = today.time > maintenanceDateAtMidnight.time
                    
                    if (isMaintenanceDatePassed) {
                        "COMPLETED"
                    } else {
                        "MAINTENANCE"
                    }
                } else {
                    null
                }
            } catch (e: Exception) {
                null
            }
        }
    }
    
    // Priority: Suspension > Maintenance > Project Status
    val displayStatus = suspensionStatus ?: maintenanceStatus ?: project.status
    
    val isDraft = displayStatus == "DRAFT"
    val isLocked = displayStatus == "LOCKED"
    val isInReview = displayStatus == "IN REVIEW"
    val isReviewRejected = displayStatus == "REVIEW REJECTED"
    val isCompleted = displayStatus == "COMPLETED"
    val isSuspended = displayStatus == "SUSPENDED" && project.isSuspended == true
    val isMaintenance = displayStatus == "MAINTENANCE"
    
    val statusColor = when {
        isDraft -> Color(0xFFFF9800)
        isLocked -> Color(0xFF9C27B0)
        isInReview -> Color(0xFF9C27B0)
        isReviewRejected -> Color(0xFFF44336)
        isSuspended -> Color(0xFFD32F2F)
        isCompleted -> Color(0xFF9E9E9E)
        isMaintenance -> Color(0xFFFFC107)
        else -> Color(0xFF4CAF50)
    }
    
    val statusBgColor = when {
        isDraft -> Color(0xFFFFF3E0)
        isLocked -> Color(0xFFF3E5F5)
        isInReview -> Color(0xFFF3E5F5)
        isReviewRejected -> Color(0xFFFFEBEE)
        isSuspended -> Color(0xFFFFEBEE)
        isCompleted -> Color(0xFFF5F5F5)
        isMaintenance -> Color(0xFFFFF8E1)
        else -> Color(0xFFE8F5E9)
    }
    
    // Format suspension date for display
    val suspensionDateDisplay = if (isSuspended && !project.suspensionDate.isNullOrBlank()) {
        try {
            val inputFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val outputFormatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            val date = inputFormatter.parse(project.suspensionDate)
            date?.let { outputFormatter.format(it) }
        } catch (e: Exception) {
            project.suspensionDate
        }
    } else {
        null
    }
    
    val statusText = when {
        isDraft -> "Draft"
        isLocked -> "Locked"
        isInReview -> "IN REVIEW"
        isReviewRejected -> "REVIEW REJECTED"
        isSuspended -> "SUSPENDED"
        isCompleted -> "Completed"
        isMaintenance -> "Maintenance"
        else -> "Active"
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
            // Left column: Project name, description, budget, members, suspension reason
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Project name (bold)
                    Text(
                        text = project.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                
                // Description
                    if (project.description.isNotEmpty()) {
                        Text(
                            text = project.description,
                            fontSize = 14.sp,
                            color = Color.Gray,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                
                // Budget
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.AttachMoney,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(project.budget),
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                
                // Team members
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.People,
                        contentDescription = null,
                        tint = Color(0xFF9C27B0),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${project.teamMembers.size} member${if (project.teamMembers.size != 1) "s" else ""}",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
                
                // Suspension reason (on left side below team members) - single line
                if (isSuspended && !project.suspensionReason.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = project.suspensionReason,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            
            // Right column: Status badge, edit icon, date range
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Date range if available - moved to right side
                // Format date in "MMM dd, yyyy" format (e.g., "Apr 12, 2024 - Dec 30, 2026")
                val formattedDateRange = remember(project.startDate, project.endDate) {
                    if (project.startDate != null && !project.startDate.isNullOrBlank()) {
                        val inputFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        val outputFormatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                        try {
                            val startDate = inputFormatter.parse(project.startDate)
                            if (project.endDate != null && !project.endDate.isNullOrBlank()) {
                                val endDate = inputFormatter.parse(project.endDate)
                                if (startDate != null && endDate != null) {
                                    "${outputFormatter.format(startDate)} - ${outputFormatter.format(endDate)}"
                                } else {
                                    "${FormatUtils.formatDate(project.startDate)} - ${FormatUtils.formatDate(project.endDate)}"
                                }
                            } else {
                                if (startDate != null) {
                                    outputFormatter.format(startDate)
                                } else {
                                    FormatUtils.formatDate(project.startDate)
                                }
                            }
                        } catch (e: Exception) {
                            if (project.endDate != null && !project.endDate.isNullOrBlank()) {
                                "${FormatUtils.formatDate(project.startDate)} - ${FormatUtils.formatDate(project.endDate)}"
                            } else {
                                FormatUtils.formatDate(project.startDate)
                            }
                        }
                    } else {
                        null
                    }
                }
                
                if (formattedDateRange != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = formattedDateRange,
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
                // Status badge and edit icon row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        // Status badge
                        Surface(
                            color = statusBgColor,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (isSuspended && suspensionDateDisplay != null) {
                                // For suspended projects, show "SUSPENDED" and date vertically inside badge
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.Start
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(statusColor)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = statusText,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = statusColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = suspensionDateDisplay,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFFFC107),
                                        modifier = Modifier.padding(start = 14.dp) // Align with text above (8dp dot + 6dp spacing)
                                    )
                                }
                            } else {
                                // For non-suspended projects, show status horizontally
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = statusText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = statusColor
                                )
                            }
                        }
                        }
                    }
                    
                    // Edit button
                    IconButton(
                        onClick = { onEditClick() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Project",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

