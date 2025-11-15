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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Visibility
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
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.utils.FormatUtils
import java.text.NumberFormat
import java.util.*
import com.deeksha.avr.viewmodel.AuthViewModel
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.vector.ImageVector


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectSelectionScreen(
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
            
            // Add a small delay to ensure state is synchronized
            delay(300)
            
            // Load notifications
            notificationViewModel.forceLoadNotifications(effectiveUserId)
            
            // Load projects with retry mechanism
            projectViewModel.loadProjects(effectiveUserId)
        } else {
            android.util.Log.d("ProjectSelectionScreen", "⚠️ User not authenticated or missing data - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}")
        }
    }
    
    
    // Auto-check authentication if needed (silently in background)
    if (!authState.isAuthenticated || currentUser == null) {
        LaunchedEffect(Unit) {
            if (!hasAttemptedAuthRefresh) {
                hasAttemptedAuthRefresh = true
                delay(500)
                authViewModel.forceCheckAuthState()
                delay(500)
            }
        }
    } else {
        hasAttemptedAuthRefresh = false
    }
    
    // Retry mechanism for loading projects
    var retryCount by remember { mutableStateOf(0) }
    val maxRetries = 3
    
    LaunchedEffect(currentUser, authState.isAuthenticated, retryCount) {
        if (authState.isAuthenticated && currentUser != null && effectiveUserId.isNotEmpty()) {
            android.util.Log.d("ProjectSelectionScreen", "🎬 Loading projects...")
            android.util.Log.d("ProjectSelectionScreen", "🎬 Current user ID: $effectiveUserId")
            android.util.Log.d("ProjectSelectionScreen", "🎬 Current user: ${currentUser.name}")
            android.util.Log.d("ProjectSelectionScreen", "🎬 Retry count: $retryCount")
            
            // Add a small delay to ensure everything is ready
            delay(500)
            
            // Load projects for the current user
            projectViewModel.loadProjects(effectiveUserId)
            
            // Force load notifications immediately if we have a valid user ID
            notificationViewModel.forceLoadNotifications(effectiveUserId)
        }
    }
    
    // Auto-retry if projects are empty after a delay
    LaunchedEffect(projects.isEmpty(), isLoading, authState.isAuthenticated) {
        if (authState.isAuthenticated && currentUser != null && effectiveUserId.isNotEmpty() && 
            !isLoading && projects.isEmpty() && retryCount < maxRetries) {
            delay(2000) // Wait 2 seconds before retrying
            if (projects.isEmpty() && !isLoading) {
                android.util.Log.d("ProjectSelectionScreen", "🔄 Projects still empty, retrying... (${retryCount + 1}/$maxRetries)")
                retryCount++
            }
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
            delay(10000) // 10 seconds
            if (effectiveUserId.isNotEmpty()) {
                println("🔄 Periodic refresh notifications for user: $effectiveUserId")
                notificationViewModel.refreshNotifications(effectiveUserId)
            }
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF8F8F8))
    ) {
        // Top Bar - iOS style
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            // Notifications icon and hamburger menu on the right
            var showMenu by remember { mutableStateOf(false) }
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Notification icon with badge
                Box {
                    IconButton(
                        onClick = { onNotificationClick(effectiveUserId) }
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = Color.Black
                        )
                    }
                    // Notification badge
                    if (notificationBadge.hasUnread && notificationBadge.count > 0) {
                        Badge(
                            modifier = Modifier.align(Alignment.TopEnd)
                        ) {
                            Text(
                                text = if (notificationBadge.count > 99) "99+" else notificationBadge.count.toString(),
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                
                // Hamburger menu
                IconButton(
                    onClick = { showMenu = true }
                ) {
                    Icon(
                        Icons.Default.Menu,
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

                        // About
                        UserMenuItem(
                            icon = Icons.Default.Info,
                            iconColor = Color(0xFF42A5F5),
                            iconBackgroundColor = Color(0xFFE3F2FD),
                            title = "About",
                            subtitle = "App information & version",
                            onClick = { /* reserved for About navigation */ }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Settings
                        UserMenuItem(
                            icon = Icons.Default.Settings,
                            iconColor = Color(0xFF42A5F5),
                            iconBackgroundColor = Color(0xFFE3F2FD),
                            title = "Settings",
                            subtitle = "Preferences & configuration",
                            onClick = { /* reserved for Settings navigation */ }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Sign Out
                        UserMenuItem(
                            icon = Icons.Default.ExitToApp,
                            iconColor = Color.White,
                            iconBackgroundColor = Color.Red,
                            title = "Sign Out",
                            subtitle = "Logout from your account",
                            onClick = {
                                showMenu = false
                                authViewModel.logout()
                                onLogout()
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
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            // Title - iOS style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Your Projects",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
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
                                text = "You don't have any projects assigned to you.",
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
                    Text(
                        text = "${projects.size} ${if (projects.size == 1) "project" else "projects"}",
                        fontSize = 15.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                    
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(projects) { project ->
                            NewProjectCard(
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
fun NewProjectCard(
    project: Project,
    onProjectClick: () -> Unit,
    onChatClick: () -> Unit = {},
    projectNotifications: List<com.deeksha.avr.model.Notification> = emptyList(),
    showChatIcon: Boolean = true
) {
    // Calculate days left
    val daysLeft = if (project.endDate != null) {
        FormatUtils.calculateDaysLeft(project.endDate)
    } else 0
    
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
            // Title row with project name and category
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = project.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    if (project.description.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = project.description,
                            fontSize = 14.sp,
                            color = Color.Gray,
                            maxLines = 1
                        )
                    }
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Check if planned start date has passed
                    val hasPlannedStartDatePassed = remember(project.startDate) {
                        if (project.startDate.isNullOrBlank()) {
                            false
                        } else {
                            try {
                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                val plannedStartDate = dateFormatter.parse(project.startDate)
                                if (plannedStartDate != null) {
                                    val today = java.util.Calendar.getInstance().apply {
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    val plannedStartDateAtMidnight = java.util.Calendar.getInstance().apply {
                                        time = plannedStartDate
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    today.time >= plannedStartDateAtMidnight.time
                                } else {
                                    false
                                }
                            } catch (e: Exception) {
                                false
                            }
                        }
                    }
                    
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
                                    
                                    // If suspension date hasn't passed, show SUSPENDED
                                    if (today.time <= suspensionDateAtMidnight.time) {
                                        "SUSPENDED"
                                    } else {
                                        null // Suspension date has passed, use project status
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
                    
                    // Check maintenance date to determine badge status
                    val maintenanceStatus = remember(project.maintenanceDate) {
                        // Check if maintenance date is set
                        if (project.maintenanceDate.isNullOrBlank()) {
                            null // No maintenance date, use project status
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
                                    
                                    // Compare dates: if today > maintenance date, it has passed
                                    val isMaintenanceDatePassed = today.time > maintenanceDateAtMidnight.time
                                    
                                    // If maintenance date has passed (today > maintenance date), show COMPLETED
                                    // If maintenance date is today or future (today <= maintenance date), show MAINTENANCE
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
                    
                    // Status badge (green for ACTIVE, orange for DRAFT, purple for LOCKED/IN REVIEW, red-orange for SUSPENDED, red for REVIEW REJECTED, amber for MAINTENANCE, gray for COMPLETED)
                    val isDraft = displayStatus == "DRAFT"
                    val isLocked = displayStatus == "LOCKED"
                    val isInReview = displayStatus == "IN REVIEW"
                    val isReviewRejected = displayStatus == "REVIEW REJECTED"
                    val isCompleted = displayStatus == "COMPLETED"
                    // Suspended: check backend suspension fields
                    val isSuspended = displayStatus == "SUSPENDED" && project.isSuspended == true
                    // Maintenance: maintenance date is set and hasn't passed yet
                    val isMaintenance = displayStatus == "MAINTENANCE"
                    val statusColor = when {
                        isDraft -> Color(0xFFFF9800)
                        isLocked -> Color(0xFF9C27B0)
                        isInReview -> Color(0xFF9C27B0) // Purple for IN REVIEW
                        isReviewRejected -> Color(0xFFF44336) // Red for REVIEW REJECTED
                        isSuspended -> Color(0xFFFF5722)
                        isCompleted -> Color(0xFF9E9E9E) // Gray for Completed
                        isMaintenance -> Color(0xFFFFC107) // Amber for Maintenance
                        else -> Color(0xFF4CAF50)
                    }
                    val statusBgColor = when {
                        isDraft -> Color(0xFFFFF3E0)
                        isLocked -> Color(0xFFF3E5F5)
                        isInReview -> Color(0xFFF3E5F5) // Purple background for IN REVIEW
                        isReviewRejected -> Color(0xFFFFEBEE) // Red background for REVIEW REJECTED
                        isSuspended -> Color(0xFFFFEBEE)
                        isCompleted -> Color(0xFFF5F5F5) // Light gray background for Completed
                        isMaintenance -> Color(0xFFFFF8E1) // Light amber background for Maintenance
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
                        isSuspended -> if (suspensionDateDisplay != null) "SUSPENDED $suspensionDateDisplay" else "SUSPENDED"
                        isCompleted -> "Completed"
                        isMaintenance -> "Maintenance"
                        else -> "Active"
                    }
                    
                    Column {
                        Surface(
                            color = statusBgColor,
                            shape = RoundedCornerShape(20.dp)
                        ) {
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
                        
                        // Show suspension reason with warning icon below status badge if suspended
                        if (isSuspended && !project.suspensionReason.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = Color(0xFFFFC107),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = project.suspensionReason,
                                    fontSize = 12.sp,
                                    color = Color(0xFF424242),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    
                    // Eye icon for IN REVIEW status
                    if (isInReview) {
                        Icon(
                            Icons.Default.Visibility,
                            contentDescription = "View",
                            tint = Color(0xFF9C27B0),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    // Optional Chat button - circular with chat icon
                    if (showChatIcon) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onChatClick)
                                .background(Color(0xFFE3F2FD)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Chat,
                                contentDescription = "Chat",
                                tint = Color(0xFF1976D2),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Bottom details row - Amount and Members in left column, Date and days in right column
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Amount
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "₹",
                            fontSize = 14.sp,
                            color = Color(0xFF4CAF50),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = FormatUtils.formatCurrency(project.budget),
                            fontSize = 14.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    
                    // Members
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFF9C27B0),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${project.teamMembers.size} member${if (project.teamMembers.size != 1) "s" else ""}",
                            fontSize = 14.sp,
                            color = Color.Black
                        )
                    }
                }
                
                // Right column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    // Date range
                    if (project.startDate != null && project.endDate != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.DateRange,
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
                        
                        // Days left
                        Text(
                            text = if (daysLeft >= 0) "$daysLeft days left" else "Overdue by ${-daysLeft} days",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (daysLeft >= 0) Color(0xFF4CAF50) else Color.Red
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMenuItem(
    icon: ImageVector,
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
