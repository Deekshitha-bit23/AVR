package com.deeksha.avr.ui.view.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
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
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.ui.common.ProjectNotificationSummaryCard
import com.deeksha.avr.utils.FormatUtils
import java.text.NumberFormat
import java.util.*
import com.deeksha.avr.viewmodel.AuthViewModel
import androidx.compose.material.icons.filled.ExitToApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSelectionScreen(
    onProjectSelected: (String) -> Unit,
    onNotificationClick: (String) -> Unit = {},
    onNavigateToChat: (String, String) -> Unit = { _, _ -> }, // projectId, projectName
    onLogout: () -> Unit = {},
    currentUserId: String = "", // Make this optional with default empty string
    projectViewModel: ProjectViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel
) {
    val projects by projectViewModel.projects.collectAsState()
    val isLoading by projectViewModel.isLoading.collectAsState()
    val error by projectViewModel.error.collectAsState()
    
    val notificationBadge by notificationViewModel.notificationBadge.collectAsState()
    val notifications by notificationViewModel.notifications.collectAsState()
    val isNotificationsLoading by notificationViewModel.isLoading.collectAsState()
    
    // Get current user from AuthViewModel
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user
    
    // Use currentUser.uid if available, otherwise fall back to passed currentUserId
    val effectiveUserId = currentUser?.phone ?: "1234567891"
    
    // Track if we've attempted to refresh authentication
    var hasAttemptedAuthRefresh by remember { mutableStateOf(false) }
    
    // Load projects and notifications when user is authenticated
    LaunchedEffect(currentUser, authState.isAuthenticated) {
        android.util.Log.d("ProjectSelectionScreen", "🔄 Auth state changed - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}")
        
        if (authState.isAuthenticated && currentUser != null && effectiveUserId.isNotEmpty()) {
            android.util.Log.d("ProjectSelectionScreen", "✅ User authenticated, loading data for: $effectiveUserId")
            android.util.Log.d("ProjectSelectionScreen", "✅ User: ${currentUser.name}, Role: ${currentUser.role}")
            
            // Load notifications
            notificationViewModel.forceLoadNotifications(effectiveUserId)
            
            // Load projects
            projectViewModel.loadProjects(effectiveUserId)
        } else {
            android.util.Log.d("ProjectSelectionScreen", "⚠️ User not authenticated or missing data - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}")
        }
    }
    
    
    // Show error if authentication failed
    if (authState.error != null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "❌ Authentication Error",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Red,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = authState.error ?: "Unknown error occurred",
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { 
                        authViewModel.clearError()
                        authViewModel.forceCheckAuthState()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4285F4)
                    )
                ) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry")
                }
            }
        }
        return
    }
    
    // Show message if user is not authenticated
    if (!authState.isAuthenticated || currentUser == null) {
        // Also check if the user is authenticated using the AuthViewModel method
        val isUserAuthenticated = authViewModel.isUserAuthenticated()
        
        if (!isUserAuthenticated) {
            // Force check authentication state when this screen loads (only once)
            LaunchedEffect(Unit) {
                if (!hasAttemptedAuthRefresh) {
                    android.util.Log.d("ProjectSelectionScreen", "🔍 Authentication check triggered - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}")
                    android.util.Log.d("ProjectSelectionScreen", "🔍 Auth state details - isLoading: ${authState.isLoading}, error: ${authState.error}")
                    
                    hasAttemptedAuthRefresh = true
                    
                    // Add a small delay to allow for state synchronization
                    kotlinx.coroutines.delay(500)
                    authViewModel.forceCheckAuthState()
                    
                    // Wait a bit more for the state to update
                    kotlinx.coroutines.delay(500)
                }
            }
            
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = "🔐 Authentication Required",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Please log in to access projects",
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Status: ${if (authState.isLoading) "Checking..." else "Not authenticated"}",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { 
                            android.util.Log.d("ProjectSelectionScreen", "🔄 Manual authentication refresh triggered")
                            authViewModel.forceCheckAuthState()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF4285F4)
                        )
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check Authentication")
                    }
                }
            }
            return
        } else {
            // User is authenticated, reset the refresh flag
            hasAttemptedAuthRefresh = false
        }
    } else {
        // User is authenticated, reset the refresh flag
        hasAttemptedAuthRefresh = false
    }
    

    
    LaunchedEffect(Unit) {
        println("🎬 ProjectSelectionScreen: Loading projects...")
        println("🎬 ProjectSelectionScreen: Current user ID: $effectiveUserId")
        println("🎬 ProjectSelectionScreen: Current user: ${currentUser?.name ?: "null"}")
        
        // Load projects for the current user
        if (effectiveUserId.isNotEmpty()) {
            projectViewModel.loadProjects(effectiveUserId)
        } else {
            println("⚠️ No valid user ID available for loading projects")
            projectViewModel.loadProjects() // Fallback to load all projects
        }
        
        // Force load notifications immediately if we have a valid user ID
        if (effectiveUserId.isNotEmpty()) {
            println("🔄 Force loading notifications for user: $effectiveUserId")
            notificationViewModel.forceLoadNotifications(effectiveUserId)
        } else {
            println("⚠️ No valid user ID available for loading notifications")
        }
    }
    
    // Auto-refresh notifications when user data changes
    LaunchedEffect(effectiveUserId) {
        if (effectiveUserId.isNotEmpty()) {
            println("🔄 Auto-refresh notifications for user: $effectiveUserId")
            notificationViewModel.forceLoadNotifications(effectiveUserId)
        }
    }
    
    // Set up periodic refresh for notifications (every 10 seconds for better responsiveness)
    LaunchedEffect(effectiveUserId) {
        while (true) {
            kotlinx.coroutines.delay(10000) // 10 seconds
            if (effectiveUserId.isNotEmpty()) {
                println("🔄 Periodic refresh notifications for user: $effectiveUserId")
                notificationViewModel.refreshNotifications(effectiveUserId)
            }
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Top Bar
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "TRACURA",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4285F4)
                    )
                    Text(
                        text = "Select Project",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            },
            actions = {
                // Refresh button
                IconButton(onClick = { 
                    println("🔄 Refresh button clicked")
                    if (effectiveUserId.isNotEmpty()) {
                        projectViewModel.loadProjects(effectiveUserId)
                    } else {
                        projectViewModel.loadProjects() 
                    }
                    notificationViewModel.forceLoadNotifications(effectiveUserId)
                    println("🔄 Refresh completed - projects and notifications updated")
                }) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = "Refresh Projects",
                        tint = Color(0xFF4285F4)
                    )
                }
                
                Box {
                    IconButton(onClick = { onNotificationClick(effectiveUserId) }) {
                        if (isNotificationsLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color(0xFF4285F4)
                            )
                        } else {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "View Notifications",
                                tint = Color(0xFF4285F4)
                            )
                        }
                    }
                    
                    // Notification badge - only show when not loading
                    if (!isNotificationsLoading) {
                        NotificationBadgeComponent(
                            badge = notificationBadge,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
                
                // Logout button
                IconButton(onClick = { 
                    println("🚪 Logout button clicked")
                    authViewModel.logout()
                    onLogout()
                }) {
                    Icon(
                        Icons.Default.ExitToApp,
                        contentDescription = "Logout",
                        tint = Color(0xFF4285F4)
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Choose a project to continue:",
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            

            
            when {
                isLoading && projects.isEmpty() -> {
                    // Show loading indicator only on first load
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF1976D2),
                            modifier = Modifier.size(48.dp)
                        )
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
                                color = Color.Red,
                                textAlign = TextAlign.Center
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
                                    projectViewModel.clearError()
                                    if (effectiveUserId.isNotEmpty()) {
                                        projectViewModel.loadProjects(effectiveUserId)
                                    } else {
                                    projectViewModel.loadProjects() 
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4285F4)
                                )
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry")
                            }
                        }
                    }
                }
                projects.isEmpty() && !isLoading -> {
                    // Only show "No Projects Found" when not loading
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                text = "📋 No Projects Found",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Make sure you have projects in your Firebase Firestore database in the 'projects' collection.",
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { 
                                    if (effectiveUserId.isNotEmpty()) {
                                        projectViewModel.loadProjects(effectiveUserId)
                                    } else {
                                        projectViewModel.loadProjects()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF4285F4)
                                )
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Refresh")
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "Found ${projects.size} project${if (projects.size != 1) "s" else ""}:",
                                fontSize = 14.sp,
                                color = Color(0xFF4CAF50),
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        items(projects) { project ->
                            ProjectCard(
                                project = project,
                                onProjectClick = { project.id?.let { onProjectSelected(it) } },
                                onChatClick = { project.id?.let { onNavigateToChat(it, project.name) } },
                                projectNotifications = notifications.filter { it.projectId == project.id }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProjectCard(
    project: Project,
    onProjectClick: () -> Unit,
    onChatClick: () -> Unit = {},
    projectNotifications: List<com.deeksha.avr.model.Notification> = emptyList()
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
            .clickable { onProjectClick() },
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
                
                // Date range if available
                if (project.startDate != null && !project.startDate.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (project.endDate != null && !project.endDate.isNullOrBlank()) {
                                "${FormatUtils.formatDate(project.startDate)} - ${FormatUtils.formatDate(project.endDate)}"
                            } else {
                                "${FormatUtils.formatDate(project.startDate)} -"
                            },
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
            
            // Right column: Status badge, chat icon, days left
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Status badge and chat icon row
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
                    
                    // Chat button
                    IconButton(
                        onClick = onChatClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Chat,
                            contentDescription = "Chat with ${project.name} team",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                
                // Days left
                if (project.endDate != null) {
                    val daysLeft = FormatUtils.calculateDaysLeft(project.endDate)
                    Text(
                        text = "$daysLeft days left",
                        fontSize = 12.sp,
                        color = if (daysLeft > 10) Color(0xFF4CAF50) else Color(0xFFF44336),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}



 