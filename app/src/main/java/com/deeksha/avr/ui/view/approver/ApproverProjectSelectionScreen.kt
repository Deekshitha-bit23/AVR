package com.deeksha.avr.ui.view.approver

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.viewmodel.ApproverProjectViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.ui.common.ProjectNotificationSummaryCard
import com.deeksha.avr.ui.common.ApproverNotificationPopup
import com.deeksha.avr.ui.view.common.NewProjectCard
import com.deeksha.avr.utils.FormatUtils
import android.util.Log
import java.util.*
import com.deeksha.avr.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApproverProjectSelectionScreen(
    onProjectSelected: (String) -> Unit,
    onProjectReview: (String) -> Unit = {}, // Navigation for IN REVIEW projects
    onNavigateToOverallReports: () -> Unit = {},
    onNavigateToAllPendingApprovals: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onLogout: () -> Unit = {},
    currentUserId: String = "", // Make this optional with default empty string
    approverProjectViewModel: ApproverProjectViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel
) {
    val projects by approverProjectViewModel.projects.collectAsState()
    val isLoading by approverProjectViewModel.isLoading.collectAsState()
    val error by approverProjectViewModel.error.collectAsState()
    
    val notificationBadge by notificationViewModel.notificationBadge.collectAsState()
    val notifications by notificationViewModel.notifications.collectAsState()
    
    // Notification popup state
    var showNotificationPopup by remember { mutableStateOf(false) }
    
    // Search state
    var searchQuery by remember { mutableStateOf("") }
    
    // Sort projects by status priority: IN_REVIEW, Active, Locked, Maintenance, Completed, Suspended, Declined
    val statusPriority = mapOf(
        "IN REVIEW" to 0,
        "ACTIVE" to 1,
        "LOCKED" to 2,
        "MAINTENANCE" to 3,
        "COMPLETED" to 4,
        "SUSPENDED" to 5,
        "REVIEW REJECTED" to 6,
        "DRAFT" to 7
    )
    
    fun getProjectStatusPriority(project: Project): Int {
        // Check if project is IN REVIEW first (highest priority)
        if (project.status == "IN REVIEW") {
            return statusPriority["IN REVIEW"] ?: 99
        }
        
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
    
    // Filter projects based on search query and sort by status priority
    val filteredProjects = remember(projects, searchQuery) {
        val filtered = if (searchQuery.isBlank()) {
            projects
        } else {
            projects.filter { project ->
                project.name.contains(searchQuery, ignoreCase = true) ||
                project.code?.contains(searchQuery, ignoreCase = true) == true ||
                project.description?.contains(searchQuery, ignoreCase = true) == true
            }
        }
        // Sort by status priority
        filtered.sortedBy { getProjectStatusPriority(it) }
    }
    
    // Get current user from AuthViewModel
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user
    
    // Use currentUser.uid if available, otherwise fall back to passed currentUserId
    val effectiveUserId = currentUser?.phone ?: "1234567891"
    
    // Business name state
    var businessName by remember { mutableStateOf("Your Projects") } // Default fallback
    val scope = rememberCoroutineScope()
    
    // Fetch business name from customer data
    LaunchedEffect(currentUser) {
        scope.launch {
            try {
                // Get customerId from user document
                val customerId = currentUser?.customerId
                if (customerId != null && customerId.isNotBlank()) {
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
                Log.e("ApproverProjectSelection", "Error fetching business name: ${e.message}")
                // Keep default "Your Projects" on error
            }
        }
    }
    
    // Track if we've attempted to load projects
    var hasAttemptedProjectLoad by remember { mutableStateOf(false) }
    
    // Function to refresh projects
    fun refreshProjects() {
        hasAttemptedProjectLoad = false
        if (effectiveUserId.isNotEmpty() && effectiveUserId != "1234567891") {
            approverProjectViewModel.loadProjects(effectiveUserId)
        } else {
            approverProjectViewModel.loadProjects()
        }
        if (effectiveUserId.isNotEmpty()) {
            notificationViewModel.loadNotifications(effectiveUserId)
        }
    }
    
    // Refresh user data when screen opens to ensure current user is loaded
    LaunchedEffect(Unit) {
        println("🎬 ApproverProjectSelectionScreen: Refreshing user data...")
        authViewModel.refreshUserData()
    }
    
    // Load projects when user data is available and authenticated
    LaunchedEffect(currentUser, authState.isAuthenticated, effectiveUserId) {
        println("🎬 ApproverProjectSelectionScreen: Auth state changed - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}")
        println("🎬 ApproverProjectSelectionScreen: Effective User ID: $effectiveUserId")
        
        if (authState.isAuthenticated && currentUser != null && effectiveUserId.isNotEmpty() && !hasAttemptedProjectLoad) {
            println("✅ User authenticated, loading projects for: $effectiveUserId")
            println("✅ User: ${currentUser.name}, Role: ${currentUser.role}")
            
            hasAttemptedProjectLoad = true
            
            // Load projects for the approver
            approverProjectViewModel.loadProjects(effectiveUserId)
            
            // Load notifications
            notificationViewModel.loadNotifications(effectiveUserId)
        } else if (!authState.isAuthenticated || currentUser == null) {
            println("⚠️ User not authenticated or missing data - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}")
            hasAttemptedProjectLoad = false
        }
    }
    
    // Retry loading projects if user data becomes available later
    LaunchedEffect(effectiveUserId) {
        if (effectiveUserId.isNotEmpty() && effectiveUserId != "1234567891" && !hasAttemptedProjectLoad) {
            println("🔄 Retrying project load for user: $effectiveUserId")
            hasAttemptedProjectLoad = true
            approverProjectViewModel.loadProjects(effectiveUserId)
            notificationViewModel.loadNotifications(effectiveUserId)
        }
    }
    
    // Auto-retry on error with a delay
    LaunchedEffect(error) {
        if (error != null && effectiveUserId.isNotEmpty() && effectiveUserId != "1234567891") {
            println("🔄 Auto-retrying project load due to error: $error")
            delay(2000) // Wait 2 seconds before retry
            approverProjectViewModel.clearError()
            approverProjectViewModel.loadProjects(effectiveUserId)
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Top Bar - iOS style
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            // Notification icon and hamburger menu on the right
            var showMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Notification icon with badge
                Box {
                    IconButton(
                        onClick = { 
                            // Load all notifications before showing popup
                            if (effectiveUserId.isNotEmpty()) {
                                notificationViewModel.loadAllNotifications(effectiveUserId)
                            }
                            showNotificationPopup = true 
                        }
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = Color.Black
                        )
                    }
                    // Notification badge
                    if (notificationBadge.hasUnread && notificationBadge.count > 0) {
                        NotificationBadgeComponent(
                            badge = notificationBadge,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
                
                // Hamburger menu
                IconButton(
                    onClick = { showMenu = true }
                ) {
                    Icon(
                        Icons.Default.ExitToApp,
                        contentDescription = "Menu",
                        tint = Color.Black
                    )
                }
            }

            if (showMenu) {
                ModalBottomSheet(
                    onDismissRequest = { showMenu = false },
                containerColor = Color.White
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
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
                                    Icons.Default.Close,
                                    contentDescription = "Close",
                                    tint = Color.Gray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Sign Out
                        ApproverMenuItem(
                            icon = Icons.Default.ExitToApp,
                            iconColor = Color.White,
                            iconBackgroundColor = Color.Red,
                            title = "Sign Outs",
                            subtitle = "Logout from your account",
                            onClick = {
                                showMenu = false
                                scope.launch {
                                    authViewModel.performLogout()
                                    onLogout()
                                }
                            },
                            titleColor = Color.Red,
                            subtitleColor = Color.Red,
                            containerColor = Color(0xFFFFEBEE)
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
        
        when {
            isLoading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Color(0xFF4285F4))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading projects...",
                            color = Color.Gray
                        )
                    }
                }
            }
            !authState.isAuthenticated || currentUser == null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = Color(0xFF4285F4))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading user data...",
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Please wait while we verify your account",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            error != null -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Text(
                            text = "❌ Error Loading Projects",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = error ?: "Unknown error occurred",
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { 
                                approverProjectViewModel.clearError()
                                approverProjectViewModel.loadProjects(effectiveUserId) 
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            )
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
            projects.isEmpty() -> {
                // Check if user is a production head
                val isProductionHead = currentUser?.role == UserRole.PRODUCTION_HEAD
                
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        if (isProductionHead) {
                            // Production Head first login message
                            Text(
                                text = "🎯 Create Your First Project",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Get started by creating your first project to manage expenses and track your budget.",
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            // Approver message
                            Text(
                                text = "📋 No Projects Available",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "No projects found for review.",
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "User ID: $effectiveUserId",
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { 
                                    hasAttemptedProjectLoad = false
                                    if (effectiveUserId.isNotEmpty() && effectiveUserId != "1234567891") {
                                        approverProjectViewModel.loadProjects(effectiveUserId)
                                    } else {
                                        approverProjectViewModel.loadProjects()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4285F4)
                                )
                            ) {
                                Text("Retry Loading Projects")
                            }
                        }
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                ) {
                    // Title - iOS style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = businessName,
                            fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                            color = Color.Black
                    )
                    }
                    
                    Text(
                        text = "${projects.size} ${if (projects.size == 1) "project" else "projects"}",
                        fontSize = 15.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    // Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        placeholder = {
                            Text(
                                text = "Search projects",
                                color = Color.Gray
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = Color.Gray
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF4285F4),
                            unfocusedBorderColor = Color(0xFFE0E0E0)
                        )
                    )
                    
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredProjects) { project ->
                            NewProjectCard(
                                project = project,
                                onProjectClick = { 
                                    project.id?.let { projectId ->
                                        // Check if project is IN REVIEW status
                                        if (project.status == "IN REVIEW") {
                                            onProjectReview(projectId)
                                        } else {
                                            onProjectSelected(projectId)
                                        }
                                    }
                                },
                                onChatClick = {},
                                projectNotifications = notifications.filter { it.projectId == project.id },
                                showChatIcon = false,
                                disableInReview = false // Enable IN REVIEW projects for approvers
                            )
                        }
                    }
                }
            }
        }
        
        // Notification Popup Dialog
        if (showNotificationPopup) {
            ApproverNotificationPopup(
                notifications = notifications,
                onDismiss = { showNotificationPopup = false },
                onNotificationClick = { notification ->
                    showNotificationPopup = false
                    // Handle notification navigation
                    handleApproverNotificationNavigation(
                        notification = notification,
                        onNavigateToProject = { projectId ->
                            onProjectSelected(projectId)
                        },
                        onNavigateToProjectReview = { projectId ->
                            onProjectReview(projectId)
                        },
                        onNavigateToPendingApprovals = { projectId ->
                            onNavigateToAllPendingApprovals()
                        },
                        onNavigateToChat = { projectId, chatId, otherUserName ->
                            // For chat, navigate to project for now
                            onProjectSelected(projectId)
                        }
                    )
                },
                onMarkAsRead = { notificationId ->
                    notificationViewModel.markNotificationAsRead(notificationId)
                }
            )
        }
    }
}

/**
 * Handle notification navigation for ApproverNotificationPopup
 */
private fun handleApproverNotificationNavigation(
    notification: com.deeksha.avr.model.Notification,
    onNavigateToProject: (String) -> Unit,
    onNavigateToProjectReview: (String) -> Unit,
    onNavigateToPendingApprovals: (String) -> Unit,
    onNavigateToChat: (String, String, String) -> Unit
) {
    // For approvers, navigate based on notification type
    if (notification.projectId.isNotEmpty()) {
        when (notification.type) {
            com.deeksha.avr.model.NotificationType.DELEGATION_REMOVED -> {
                // For delegation removed notifications, just mark as read and don't navigate
                return
            }
            com.deeksha.avr.model.NotificationType.PROJECT_ASSIGNMENT -> {
                // For new project assignments, navigate to project review screen
                onNavigateToProjectReview(notification.projectId)
            }
            com.deeksha.avr.model.NotificationType.EXPENSE_SUBMITTED -> {
                // Navigate to pending approvals for new expense submissions
                onNavigateToPendingApprovals(notification.projectId)
            }
            com.deeksha.avr.model.NotificationType.CHAT_MESSAGE -> {
                // Navigate to specific chat
                if (notification.navigationTarget.startsWith("chat/")) {
                    val parts = notification.navigationTarget.split("/")
                    if (parts.size >= 4) {
                        val projectId = parts[1]
                        val chatId = parts[2]
                        val otherUserName = parts[3]
                        // Navigate to chat screen
                        onNavigateToChat(projectId, chatId, otherUserName)
                    }
                } else {
                    // Fallback to project dashboard if navigation target is invalid
                    onNavigateToProject(notification.projectId)
                }
            }
            else -> {
                // For other notification types, navigate to project dashboard
                onNavigateToProject(notification.projectId)
            }
        }
    }
}

@Composable
private fun ApproverProjectCard(
    project: Project,
    onProjectClick: () -> Unit,
    projectNotifications: List<com.deeksha.avr.model.Notification> = emptyList()
) {
    // Get project initials for badge
    val projectInitials = (project.code ?: "").ifEmpty { project.name.split(" ").take(2).map { it.firstOrNull()?.uppercaseChar() ?: "" }.joinToString("").ifEmpty { project.name.take(2).uppercase() } }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onProjectClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Title row with project name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
                    // Project Initial Badge
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                                    .clip(CircleShape)
                            .background(Color(0xFF42A5F5).copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = projectInitials,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF42A5F5)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(12.dp))
                    
                    Column {
                    Text(
                        text = project.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹" + FormatUtils.formatCurrency(project.budget),
                        fontSize = 14.sp,
                            color = Color(0xFF4CAF50),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Right column - Date, Members
            if (project.startDate != null && project.endDate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left column - Date range
                    Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF42A5F5),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        Text(
                                text = "${FormatUtils.formatDateShort(project.startDate)} - ${FormatUtils.formatDateShort(project.endDate)}",
                                fontSize = 14.sp,
                                color = Color.Black
                            )
                        }
                    }
                    
                    // Right column
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        // Members
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF42A5F5),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${project.teamMembers.size} members",
                                fontSize = 14.sp,
                                color = Color.Black
                            )
                        }
                    }
                }
            }
            
            // Temporary approver indicator
                if (!project.temporaryApproverPhone.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                    Row(
                    verticalAlignment = Alignment.CenterVertically
                    ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = Color(0xFFFF9800),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Temporary Assignment",
                        fontSize = 13.sp,
                            color = Color(0xFFFF9800),
                            fontWeight = FontWeight.Medium
                        )
                }
            }
        }
    }
}

@Composable
private fun ApproverMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    iconBackgroundColor: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    titleColor: Color = Color.Black,
    subtitleColor: Color = Color.Gray,
    containerColor: Color = Color.White
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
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
                    .background(iconBackgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = subtitleColor
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.Gray
            )
        }
    }
} 