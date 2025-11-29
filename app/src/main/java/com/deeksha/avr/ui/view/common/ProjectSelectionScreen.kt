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
import androidx.compose.material.icons.filled.Edit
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
import com.deeksha.avr.ui.common.NotificationPopupDialog
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.FirebaseFirestore
import com.deeksha.avr.utils.FormatUtils
import java.text.NumberFormat
import java.util.*
import com.deeksha.avr.viewmodel.AuthViewModel
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.Search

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

    // Get current user from AuthViewModel (needed early for userRole)
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user

    // State for showing notification popup
    var showNotificationPopup by remember { mutableStateOf(false) }

    // Get user role
    val userRole = currentUser?.role?.name ?: ""

    // For Production Head: Get declined projects and phase requests
    val declinedProjects = remember(projects, userRole) {
        if (userRole == "PRODUCTION_HEAD") {
            projects.filter {
                val status = it.status?.trim() ?: ""
                status.equals("DECLINED", ignoreCase = true) ||
                        status.equals("REVIEW REJECTED", ignoreCase = true)
            }.sortedByDescending { it.updatedAt.seconds }
        } else {
            emptyList()
        }
    }

    val allPhaseRequests by projectViewModel.allPhaseRequests.collectAsState()
    val isLoadingPhaseRequests by projectViewModel.isLoadingPhaseRequests.collectAsState()

    // Map to store user names for rejectedBy
    val rejectedByNames = remember { mutableStateMapOf<String, String>() }
    val scope = rememberCoroutineScope()

    // Fetch user names for rejectedBy
    LaunchedEffect(declinedProjects) {
        declinedProjects.forEach { project ->
            val rejectedBy = project.rejectedBy
            if (!rejectedBy.isNullOrBlank() && !rejectedByNames.containsKey(rejectedBy)) {
                scope.launch {
                    try {
                        val firestore =
                            com.google.firebase.firestore.FirebaseFirestore.getInstance()
                        val userDoc =
                            firestore.collection("users").document(rejectedBy).get().await()
                        if (userDoc.exists()) {
                            val userName = userDoc.getString("name") ?: "Unknown User"
                            rejectedByNames[rejectedBy] = userName
                        } else {
                            rejectedByNames[rejectedBy] = "Unknown User"
                        }
                    } catch (e: Exception) {
                        rejectedByNames[rejectedBy] = "Unknown User"
                    }
                }
            }
        }
    }

    // Load phase requests for Production Head when popup is shown
    LaunchedEffect(showNotificationPopup, userRole) {
        if (showNotificationPopup && userRole == "PRODUCTION_HEAD") {
            projectViewModel.loadAllPhaseRequests()
        }
    }

    // Search state
    var searchQuery by remember { mutableStateOf("") }

    // Filter projects based on search query
    val filteredProjects = remember(projects, searchQuery) {
        if (searchQuery.isBlank()) {
            projects
        } else {
            projects.filter { project ->
                project.name.contains(searchQuery, ignoreCase = true) ||
                        project.code?.contains(searchQuery, ignoreCase = true) == true ||
                        project.description?.contains(searchQuery, ignoreCase = true) == true
            }
        }
    }

    // Use currentUser.uid if available, otherwise fall back to passed currentUserId
    val effectiveUserId = currentUser?.phone ?: "1234567891"

    // Track if we've attempted to refresh authentication
    var hasAttemptedAuthRefresh by remember { mutableStateOf(false) }

    // Load projects and notifications when user is authenticated
    LaunchedEffect(currentUser, authState.isAuthenticated) {
        android.util.Log.d(
            "ProjectSelectionScreen",
            "🔄 Auth state changed - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}"
        )

        if (authState.isAuthenticated && currentUser != null && effectiveUserId.isNotEmpty()) {
            android.util.Log.d(
                "ProjectSelectionScreen",
                "✅ User authenticated, loading data for: $effectiveUserId"
            )
            android.util.Log.d(
                "ProjectSelectionScreen",
                "✅ User: ${currentUser.name}, Role: ${currentUser.role}"
            )

            // Load notifications
            notificationViewModel.forceLoadNotifications(effectiveUserId)

            // Load projects
            projectViewModel.loadProjects(effectiveUserId)
        } else {
            android.util.Log.d(
                "ProjectSelectionScreen",
                "⚠️ User not authenticated or missing data - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}"
            )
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
                    android.util.Log.d(
                        "ProjectSelectionScreen",
                        "🔍 Authentication check triggered - isAuthenticated: ${authState.isAuthenticated}, user: ${currentUser?.name}"
                    )
                    android.util.Log.d(
                        "ProjectSelectionScreen",
                        "🔍 Auth state details - isLoading: ${authState.isLoading}, error: ${authState.error}"
                    )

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
                            android.util.Log.d(
                                "ProjectSelectionScreen",
                                "🔄 Manual authentication refresh triggered"
                            )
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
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
                        IconButton(onClick = {
                            android.util.Log.d(
                                "ProjectSelectionScreen",
                                "🔔 Notification bell clicked - showing popup"
                            )
                            showNotificationPopup = true
                        }) {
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
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(24.dp)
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
                        scope.launch {
                            authViewModel.performLogout()
                            onLogout()
                        }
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
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Search bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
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
                                    text = "Found ${filteredProjects.size} project${if (filteredProjects.size != 1) "s" else ""}:",
                                    fontSize = 14.sp,
                                    color = Color(0xFF4CAF50),
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            items(filteredProjects) { project ->
                                ProjectCard(
                                    project = project,
                                    onProjectClick = { project.id?.let { onProjectSelected(it) } },
                                    onChatClick = {
                                        project.id?.let {
                                            onNavigateToChat(
                                                it,
                                                project.name
                                            )
                                        }
                                    },
                                    projectNotifications = notifications.filter { it.projectId == project.id }
                                )
                            }
                        }
                    }
                }
            }

            // Notification Popup Dialog - placed at root level to ensure it displays above everything
            if (showNotificationPopup) {
                android.util.Log.d(
                    "ProjectSelectionScreen",
                    "🔔 Rendering notification popup - showNotificationPopup: $showNotificationPopup"
                )
                android.util.Log.d(
                    "ProjectSelectionScreen",
                    "🔔 Notifications: ${notifications.size}, Declined: ${declinedProjects.size}, PhaseRequests: ${allPhaseRequests.size}"
                )
                NotificationPopupDialog(
                    notifications = notifications,
                    declinedProjects = declinedProjects,
                    phaseRequests = allPhaseRequests,
                    rejectedByNames = rejectedByNames,
                    userRole = userRole,
                    isLoadingPhaseRequests = isLoadingPhaseRequests,
                    onDismiss = { showNotificationPopup = false },
                    onNotificationClick = { notification ->
                        // Navigate based on notification type
                        showNotificationPopup = false
                        when (notification.type) {
                            com.deeksha.avr.model.NotificationType.CHAT_MESSAGE -> {
                                if (notification.projectId.isNotEmpty()) {
                                    onNavigateToChat(
                                        notification.projectId,
                                        notification.projectName
                                    )
                                }
                            }

                            com.deeksha.avr.model.NotificationType.EXPENSE_SUBMITTED,
                            com.deeksha.avr.model.NotificationType.PENDING_APPROVAL -> {
                                // Navigate to project for pending approvals
                                if (notification.projectId.isNotEmpty()) {
                                    onProjectSelected(notification.projectId)
                                }
                            }

                            else -> {
                                if (notification.projectId.isNotEmpty()) {
                                    onProjectSelected(notification.projectId)
                                }
                            }
                        }
                        // Delete notification when clicked
                        notificationViewModel.deleteNotification(notification.id)
                    },
                    onDeclinedProjectClick = { projectId ->
                        showNotificationPopup = false
                        onProjectSelected(projectId)
                    },
                    onPhaseRequestClick = { projectId ->
                        showNotificationPopup = false
                        onProjectSelected(projectId)
                    },
                    onViewAllClick = {
                        showNotificationPopup = false
                        onNotificationClick(effectiveUserId)
                    },
                    onMarkAsRead = { notificationId ->
                        notificationViewModel.markNotificationAsRead(notificationId)
                    }
                )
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
                val dateFormatter =
                    java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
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

        val maintenanceStatus =
            remember(project.maintenanceDate, project.handoverDate, project.status) {
                // If project is IN REVIEW, don't check maintenance dates
                if (isProjectInReview) {
                    return@remember null
                }

                // Check if both handover and maintenance dates are set
                if (project.handoverDate.isNullOrBlank() || project.maintenanceDate.isNullOrBlank()) {
                    null // Missing dates, use project status
                } else {
                    try {
                        val dateFormatter =
                            java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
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
                            val isMaintenanceDatePassed =
                                today.time > maintenanceDateAtMidnight.time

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
        val suspensionDateDisplay =
            if (isSuspended && !isStandby && !project.suspensionDate.isNullOrBlank()) {
                try {
                    val inputFormatter =
                        java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    val outputFormatter =
                        java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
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
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (project.endDate != null && !project.endDate.isNullOrBlank()) {
                                    "${FormatUtils.formatDate(project.startDate)} - ${
                                        FormatUtils.formatDate(
                                            project.endDate
                                        )
                                    }"
                                } else {
                                    "${FormatUtils.formatDate(project.startDate)} -"
                                },
                                fontSize = 12.sp,
                                color = Color.Gray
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
                        }

                        // Chat button (styled like edit button in production head)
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