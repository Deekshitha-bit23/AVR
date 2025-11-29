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
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Business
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
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch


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
    
    // Coroutine scope for logout
    val scope = rememberCoroutineScope()
    
    // Get current user from AuthViewModel
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user
    
    // Use currentUser.uid if available, otherwise fall back to passed currentUserId
    val effectiveUserId = currentUser?.phone ?: "1234567891"
    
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
    
    // Sort projects by status priority
    val sortedProjects = remember(projects) {
        projects.sortedBy { getProjectStatusPriority(it) }
    }
    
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
                        text = "${sortedProjects.size} ${if (sortedProjects.size == 1) "project" else "projects"}",
                        fontSize = 15.sp,
                        color = Color(0xFF666666),
                        modifier = Modifier.padding(bottom = 20.dp)
                    )
                    
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(sortedProjects) { project ->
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
    showChatIcon: Boolean = true,
    disableInReview: Boolean = true // Default true for user flow, false for approver flow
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
                    // If project is IN REVIEW, skip maintenance check
                    val isProjectInReview = project.status == "IN REVIEW"
                    
                    val maintenanceStatus = remember(project.maintenanceDate, project.handoverDate, project.status) {
                        // If project is IN REVIEW, don't check maintenance dates
                        if (isProjectInReview) {
                            return@remember null
                        }
                        
                        // Check if both handover and maintenance dates are set
                        if (project.handoverDate.isNullOrBlank() || project.maintenanceDate.isNullOrBlank()) {
                            null // Missing dates, use project status
                        } else {
                            try {
                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                dateFormatter.isLenient = false
                                val handoverDate = dateFormatter.parse(project.handoverDate)
                                val maintenanceDate = dateFormatter.parse(project.maintenanceDate)
                                
                                if (handoverDate != null && maintenanceDate != null) {
                                    val today = java.util.Calendar.getInstance().apply {
                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                        set(java.util.Calendar.MINUTE, 0)
                                        set(java.util.Calendar.SECOND, 0)
                                        set(java.util.Calendar.MILLISECOND, 0)
                                    }.time
                                    
                                    val handoverDateAtMidnight = java.util.Calendar.getInstance().apply {
                                        time = handoverDate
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
                                    
                                    // Check if handover date has passed
                                    val isHandoverDatePassed = today.time >= handoverDateAtMidnight.time
                                    // Check if maintenance date has passed
                                    val isMaintenanceDatePassed = today.time > maintenanceDateAtMidnight.time
                                    
                                    // Calculate days since maintenance date passed
                                    val daysSinceMaintenance = if (isMaintenanceDatePassed) {
                                        val diffInMillis = today.time - maintenanceDateAtMidnight.time
                                        val diffInDays = diffInMillis / (1000 * 60 * 60 * 24)
                                        diffInDays
                                    } else {
                                        0L
                                    }
                                    
                                    // Show MAINTENANCE only if handover date has passed AND maintenance date hasn't passed
                                    if (isHandoverDatePassed && !isMaintenanceDatePassed) {
                                        "MAINTENANCE"
                                    } else if (isMaintenanceDatePassed && daysSinceMaintenance >= 30) {
                                        // If 30 days have passed since maintenance date, show ARCHIVED
                                        "ARCHIVED"
                                    } else if (isMaintenanceDatePassed) {
                                        // Maintenance date has passed but less than 30 days, show COMPLETED
                                        "COMPLETED"
                                    } else {
                                        null // Use project status
                                    }
                                } else {
                                    null
                                }
                            } catch (e: Exception) {
                                null
                            }
                        }
                    }
                    
                    // Priority: IN REVIEW (always show) > Suspension > Maintenance > Project Status
                    val displayStatus = if (isProjectInReview) {
                        "IN REVIEW"
                    } else {
                        suspensionStatus ?: maintenanceStatus ?: project.status
                    }
                    
                    val isDraft = displayStatus == "DRAFT"
                    val isLocked = displayStatus == "LOCKED"
                    val isInReview = displayStatus == "IN REVIEW"
                    val isReviewRejected = displayStatus == "REVIEW REJECTED"
                    val isCompleted = displayStatus == "COMPLETED"
                    val isArchived = displayStatus == "ARCHIVED"
                    // Check if project is suspended (check both displayStatus and project.status)
                    val isSuspended = displayStatus == "SUSPENDED" || project.status == "SUSPENDED"
                    val isMaintenance = displayStatus == "MAINTENANCE"
                    
                    // Check if it's standby (suspended without reason and without suspension date - no active phases)
                    // Standby = project is SUSPENDED but has no suspensionDate and no suspensionReason (auto-suspended due to no active phases)
                    val isStandby = isSuspended && 
                                   project.suspensionDate.isNullOrBlank() && 
                                   project.suspensionReason.isNullOrBlank()
    
                    val statusColor = when {
                        isDraft -> Color(0xFFFF9800) // Orange for Draft (keeping existing)
                        isLocked -> Color(0xFF3F51B5) // Indigo for LOCKED
        isInReview -> Color(0xFF00BCD4) // Cyan for IN_REVIEW
        isReviewRejected -> Color(0xFFF44336) // Red for REVIEW_REJECTED
        isStandby -> Color(0xFFFF9800) // Orange for STANDBY
        isSuspended -> Color(0xFFF44336) // Red for SUSPENDED (with reason)
        isCompleted -> Color(0xFF2196F3) // Blue for COMPLETED
        isArchived -> Color(0xFF9E9E9E) // Gray for ARCHIVE
        isMaintenance -> Color(0xFF9C27B0) // Purple for MAINTENANCE
                        else -> Color(0xFF4CAF50) // Green for ACTIVE
                    }
    
                    val statusBgColor = when {
                        isDraft -> Color(0xFFFFF3E0) // Light orange background
                        isLocked -> Color(0xFFE8EAF6) // Light indigo background
        isInReview -> Color(0xFFE0F7FA) // Light cyan background
        isReviewRejected -> Color(0xFFFFEBEE) // Light red background
        isStandby -> Color(0xFFFFF3E0) // Light orange background for STANDBY
        isSuspended -> Color(0xFFFFEBEE) // Light red background for SUSPENDED
        isCompleted -> Color(0xFFE3F2FD) // Light blue background
        isArchived -> Color(0xFFEEEEEE) // Light gray background
        isMaintenance -> Color(0xFFF3E5F5) // Light purple background
                        else -> Color(0xFFE8F5E9) // Light green background
                    }
                    
                    // Format suspension date for display (only for actual suspensions with reason, not standby)
                    val suspensionDateDisplay = if (isSuspended && !isStandby && !project.suspensionDate.isNullOrBlank()) {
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
        isReviewRejected -> "DECLINED"
        isStandby -> "STANDBY"
        isSuspended -> "SUSPENDED"
        isCompleted -> "Completed"
        isArchived -> "Archived"
        isMaintenance -> "Maintenance"
        else -> "Active"
    }
    
    // Check if project is IN REVIEW - disable based on disableInReview parameter
    // For user flow: disableInReview = true (default), so IN REVIEW projects are disabled
    // For approver flow: disableInReview = false, so IN REVIEW projects are enabled
    val isInReviewDisabled = isInReview && disableInReview
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isInReviewDisabled) {
                    Modifier // No clickable modifier for IN REVIEW projects
                } else {
                    Modifier.clickable { onProjectClick() }
                }
            ),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isInReviewDisabled) Color(0xFFF5F5F5) else Color.White
        ),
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
                    color = if (isInReviewDisabled) Color(0xFF9E9E9E) else Color.Black
                                )
                        
                // Description
                if (project.description.isNotEmpty()) {
                            Text(
                        text = project.description,
                        fontSize = 14.sp,
                        color = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color.Gray,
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
                        tint = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color(0xFF4CAF50),
                                modifier = Modifier.size(16.dp)
                            )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(project.budget),
                        fontSize = 14.sp,
                        color = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color.Gray
                    )
                }
                
                // Team members
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                    Icon(
                        Icons.Default.People,
                        contentDescription = null,
                        tint = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color(0xFF9C27B0),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                        Text(
                        text = "${project.teamMembers.size} member${if (project.teamMembers.size != 1) "s" else ""}",
                            fontSize = 14.sp,
                        color = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color.Gray
                        )
                    }
                    
                // Suspension reason (on left side below team members) - single line
                if (isSuspended && !project.suspensionReason.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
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
                            overflow = TextOverflow.Ellipsis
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
                            tint = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color.Gray,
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
                            color = if (isInReviewDisabled) Color(0xFFBDBDBD) else Color.Gray
                        )
                    }
                }
            }
            
            // Right column: Status badge, suspension date, edit/chat icon, days left
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Status badge and edit/chat icon row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Status badge column (badge + suspension date below)
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        // Status badge
                        Surface(
                            color = statusBgColor,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            // For all projects, show status horizontally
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
                                // Show Eye icon beside IN REVIEW status
                                if (isInReview) {
                                    Icon(
                                        imageVector = Icons.Default.Visibility,
                                        contentDescription = "In Review",
                                        tint = Color(0xFF9C27B0), // Purple color
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                        Text(
                                    text = statusText,
                                    fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                                    color = statusColor
                                )
                            }
                        }
                        
                        // Suspension date below badge (yellow color) - only for suspended projects
                        if (isSuspended && suspensionDateDisplay != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = suspensionDateDisplay,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFFFC107), // Yellow color
                                modifier = Modifier.padding(end = 0.dp)
                            )
                        }
                        
                        // Client name and Location below status badge (right-aligned)
                        if (!project.client.isNullOrBlank() || !project.location.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // Location
                                if (!project.location.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = Color.Gray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = project.location,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                                
                                // Client name
                                if (!project.client.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        Icon(
                                            Icons.Default.Business,
                                            contentDescription = null,
                                            tint = Color.Gray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = project.client,
                                            fontSize = 12.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                        }
                    }
                    
                    // Chat button (styled like edit button in production head) - disabled for IN REVIEW
                    if (showChatIcon && !isInReviewDisabled) {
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
