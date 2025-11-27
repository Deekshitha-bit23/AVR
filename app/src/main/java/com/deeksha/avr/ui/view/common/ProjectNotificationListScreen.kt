package com.deeksha.avr.ui.view.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Notification
import com.deeksha.avr.model.NotificationType
import com.deeksha.avr.model.Project
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.ui.common.ProminentNotificationBadge
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Locale
import android.util.Log

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectNotificationListScreen(
    onNavigateBack: () -> Unit,
    onNavigateToProject: (String) -> Unit,
    onNavigateToPendingApprovals: (String) -> Unit,
    onNavigateToNewProjectForResubmission: (String) -> Unit, // New parameter for resubmission
    currentUserId: String,
    userRole: String,
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel()
) {
    val notifications by notificationViewModel.notifications.collectAsState()
    val isLoading by notificationViewModel.isLoading.collectAsState()
    val error by notificationViewModel.error.collectAsState()
    val notificationBadge by notificationViewModel.notificationBadge.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val projects by projectViewModel.projects.collectAsState()
    val isLoadingProjects by projectViewModel.isLoading.collectAsState()
    
    // Debug logging for notifications
    LaunchedEffect(notifications.size, userRole) {
        if (userRole == "PRODUCTION_HEAD") {
            Log.d("ProjectNotificationListScreen", "📊 Production Head - Total notifications loaded: ${notifications.size}")
            Log.d("ProjectNotificationListScreen", "📊 Current user ID: $currentUserId")
            notifications.forEachIndexed { index, notification ->
                Log.d("ProjectNotificationListScreen", "   [$index] ${notification.title} - type=${notification.type}, recipientId='${notification.recipientId}', isRead=${notification.isRead}")
            }
        }
    }
    
    // For Production Head: Show DECLINED projects (check both DECLINED and REVIEW REJECTED status)
    val declinedProjects = remember(projects, userRole) {
        if (userRole == "PRODUCTION_HEAD") {
            val declined = projects.filter { 
                val status = it.status?.trim() ?: ""
                status.equals("DECLINED", ignoreCase = true) || 
                status.equals("REVIEW REJECTED", ignoreCase = true)
            }.sortedByDescending { it.updatedAt.seconds } // Sort by updatedAt descending
            
            Log.d("ProjectNotificationListScreen", "🔍 Declined projects: ${declined.size} out of ${projects.size} total projects")
            declined.forEach { project ->
                Log.d("ProjectNotificationListScreen", "   📋 Declined: ${project.name} - Status: '${project.status}'")
            }
            
            declined
        } else {
            emptyList()
        }
    }
    
    // Phase requests from ProjectViewModel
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
                        val firestore = FirebaseFirestore.getInstance()
                        // Try to get user by document ID first
                        val userDoc = firestore.collection("users").document(rejectedBy).get().await()
                        if (userDoc.exists()) {
                            val userName = userDoc.getString("name") ?: "Unknown User"
                            rejectedByNames[rejectedBy] = userName
                        } else {
                            // Try by phone number
                            val phoneQuery = firestore.collection("users")
                                .whereEqualTo("phoneNumber", rejectedBy)
                                .limit(1)
                                .get()
                                .await()
                            if (!phoneQuery.isEmpty) {
                                val userName = phoneQuery.documents.first().getString("name") ?: "Unknown User"
                                rejectedByNames[rejectedBy] = userName
                            } else {
                                // Try by uid
                                val uidQuery = firestore.collection("users")
                                    .whereEqualTo("uid", rejectedBy)
                                    .limit(1)
                                    .get()
                                    .await()
                                if (!uidQuery.isEmpty) {
                                    val userName = uidQuery.documents.first().getString("name") ?: "Unknown User"
                                    rejectedByNames[rejectedBy] = userName
                                } else {
                                    rejectedByNames[rejectedBy] = "Unknown User"
                                }
                            }
                        }
                    } catch (e: Exception) {
                        rejectedByNames[rejectedBy] = "Unknown User"
                    }
                }
            }
        }
    }
    
    // For Production Head: Show ALL local saved notifications (no filtering)
    // The notifications section will show all notifications from local storage
    
    // Load projects, phase requests, and notifications for Production Head
    LaunchedEffect(Unit) {
        if (userRole == "PRODUCTION_HEAD") {
            projectViewModel.loadProjects()
            projectViewModel.loadAllPhaseRequests() // Load all phase requests across all projects
            // Also load notifications for Production Head
            // For Production Head, try both phone number and UID
            if (currentUserId.isNotEmpty()) {
                Log.d("ProjectNotificationListScreen", "🔄 Loading notifications for Production Head with userId: $currentUserId")
                // Load all notifications (read and unread) for Production Head to show chat messages
                notificationViewModel.loadAllNotifications(currentUserId)
            } else {
                Log.w("ProjectNotificationListScreen", "⚠️ currentUserId is empty for Production Head")
            }
        } else if (currentUserId.isNotEmpty()) {
            notificationViewModel.loadNotifications(currentUserId)
        }
    }
    
    // Refresh notifications when screen becomes visible (for better UX)
    LaunchedEffect(Unit) {
        if (currentUserId.isNotEmpty()) {
            delay(500)
            notificationViewModel.onScreenVisible(currentUserId)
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
                        text = "Project Notifications",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = if (userRole == "APPROVER") "Approver View" else "Production Head View",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }
            },
            actions = {
                // Show notification badge if there are unread notifications
                if (notificationBadge.count > 0) {
                    Box {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "Notifications",
                            tint = Color.White
                        )
                        ProminentNotificationBadge(
                            badge = notificationBadge,
                            modifier = Modifier.align(Alignment.TopEnd)
                        )
                    }
                }
                
                // Refresh button
                IconButton(onClick = {
                    if (currentUserId.isNotEmpty()) {
                        notificationViewModel.forceLoadNotifications(currentUserId)
                    }
                }) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh Notifications",
                        tint = Color.White
                    )
                }
                
                // Debug button
                IconButton(onClick = {
                    if (currentUserId.isNotEmpty()) {
                        notificationViewModel.debugNotificationState(currentUserId)
                    }
                }) {
                    Text(
                        text = "🔍",
                        fontSize = 12.sp,
                        color = Color.Red
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF4285F4)
            )
        )
        
        // Main Content
        when {
            (isLoading || isLoadingProjects) && userRole == "PRODUCTION_HEAD" -> {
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
                            text = "Loading notifications...",
                            color = Color.Gray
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
                            text = "❌ Error Loading Notifications",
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
                                notificationViewModel.clearError()
                                if (currentUserId.isNotEmpty()) {
                                    notificationViewModel.forceLoadNotifications(currentUserId)
                                }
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
            userRole == "PRODUCTION_HEAD" && declinedProjects.isEmpty() && allPhaseRequests.isEmpty() && notifications.isEmpty() && !isLoadingPhaseRequests -> {
                // Empty state for Production Head (no declined projects, phase requests, and no notifications)
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "No notifications",
                            tint = Color.Gray,
                            modifier = Modifier.size(64.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "No Notifications",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "You're all caught up! No rejected projects or new notifications.",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            notifications.isEmpty() && userRole != "PRODUCTION_HEAD" -> {
                // Empty state for other roles
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "No notifications",
                            tint = Color.Gray,
                            modifier = Modifier.size(64.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "No Project Notifications",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        Text(
                            text = "You're all caught up! No pending notifications for your projects.",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        Text(
                            text = "Notifications will appear here when:\n• New expenses are submitted for approval\n• Projects require your attention\n• Important updates are available",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            userRole == "PRODUCTION_HEAD" -> {
                // Show three sections: Phase Requests, Declined Projects, and Notifications
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Section 1: PHASE REQUESTS
                    if (allPhaseRequests.isNotEmpty() || isLoadingPhaseRequests) {
                        item {
                            SectionHeader(
                                title = "PHASE REQUESTS",
                                badgeCount = allPhaseRequests.size,
                                badgeColor = Color(0xFFFF9800) // Orange
                            )
                        }
                        
                        if (isLoadingPhaseRequests) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = Color(0xFFFF9800)
                                    )
                                }
                            }
                        } else {
                            items(allPhaseRequests) { request ->
                                PhaseRequestCard(
                                    request = request,
                                    onProjectClick = { projectId ->
                                        onNavigateToProject(projectId)
                                    }
                                )
                            }
                        }
                    }
                    
                    // Section 2: DECLINED PROJECTS
                    if (declinedProjects.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "DECLINED PROJECTS",
                                badgeCount = declinedProjects.size,
                                badgeColor = Color(0xFFF44336) // Red
                            )
                        }
                        
                        items(declinedProjects) { project ->
                            DeclinedProjectCard(
                                project = project,
                                rejectedByName = rejectedByNames[project.rejectedBy] ?: "Loading...",
                                onProjectClick = {
                                    // Navigate to NewProjectScreen for resubmission
                                    onNavigateToNewProjectForResubmission(project.id ?: "")
                                }
                            )
                        }
                    }
                    
                    // Section 3: NOTIFICATIONS (local saved notifications)
                    if (notifications.isNotEmpty()) {
                        item {
                            SectionHeader(
                                title = "NOTIFICATIONS",
                                badgeCount = notifications.count { !it.isRead },
                                badgeColor = Color(0xFF4285F4) // Blue
                            )
                        }
                        
                        items(notifications.sortedByDescending { it.createdAt.seconds }) { notification ->
                            NotificationCard(
                                notification = notification,
                                onNotificationClick = { clickedNotification ->
                                    // Navigate based on notification type
                                    when (clickedNotification.type) {
                                        NotificationType.CHAT_MESSAGE -> {
                                            // Navigate to project dashboard - chat navigation can be handled there
                                            onNavigateToProject(clickedNotification.projectId)
                                        }
                                        NotificationType.DELEGATION_REMOVED -> {
                                            // Just mark as read, no navigation
                                        }
                                        NotificationType.EXPENSE_SUBMITTED,
                                        NotificationType.PENDING_APPROVAL -> {
                                            onNavigateToPendingApprovals(clickedNotification.projectId)
                                        }
                                        NotificationType.EXPENSE_APPROVED,
                                        NotificationType.EXPENSE_REJECTED,
                                        NotificationType.PROJECT_ASSIGNMENT,
                                        NotificationType.PROJECT_CHANGED -> {
                                            onNavigateToProject(clickedNotification.projectId)
                                        }
                                        else -> {
                                            // Default navigation
                                            if (clickedNotification.projectId.isNotEmpty()) {
                                                onNavigateToProject(clickedNotification.projectId)
                                            }
                                        }
                                    }
                                    
                                    // Mark notification as read and delete from local storage
                                    notificationViewModel.markNotificationAsRead(clickedNotification.id)
                                    notificationViewModel.deleteNotification(clickedNotification.id)
                                },
                                onMarkAsRead = { notificationId ->
                                    notificationViewModel.markNotificationAsRead(notificationId)
                                }
                            )
                        }
                    }
                    
                    // Empty state if all sections are empty
                    if (allPhaseRequests.isEmpty() && declinedProjects.isEmpty() && notifications.isEmpty() && !isLoadingPhaseRequests) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.Notifications,
                                        contentDescription = "No notifications",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(64.dp)
                                    )
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = "No Notifications",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Gray
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "You're all caught up! No phase requests, declined projects, or notifications.",
                                        fontSize = 14.sp,
                                        color = Color.Gray,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                // Notifications list for other roles
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(notifications) { notification ->
                        NotificationCard(
                            notification = notification,
                            onNotificationClick = { clickedNotification ->
                                // Navigate based on notification type
                                when (clickedNotification.type) {
                                    NotificationType.DELEGATION_REMOVED -> {
                                        // For delegation removed notifications, just mark as read and don't navigate
                                        // The notification will disappear from the list
                                        // No navigation needed - just mark as read
                                    }
                                    NotificationType.EXPENSE_SUBMITTED,
                                    NotificationType.PENDING_APPROVAL -> {
                                        onNavigateToPendingApprovals(clickedNotification.projectId)
                                    }
                                    NotificationType.EXPENSE_APPROVED,
                                    NotificationType.EXPENSE_REJECTED,
                                    NotificationType.PROJECT_ASSIGNMENT -> {
                                        onNavigateToProject(clickedNotification.projectId)
                                    }
                                    else -> {
                                        onNavigateToProject(clickedNotification.projectId)
                                    }
                                }
                                
                                // Mark notification as read
                                notificationViewModel.markNotificationAsRead(clickedNotification.id)
                            },
                            onMarkAsRead = { notificationId ->
                                notificationViewModel.markNotificationAsRead(notificationId)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    notification: Notification,
    onNotificationClick: (Notification) -> Unit,
    onMarkAsRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onNotificationClick(notification) },
        colors = CardDefaults.cardColors(
            containerColor = if (!notification.isRead) Color(0xFFF0F8FF) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Notification icon - gray bell icon for notifications section
            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Notification content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = notification.title,
                    fontSize = 16.sp,
                    fontWeight = if (!notification.isRead) FontWeight.Bold else FontWeight.Normal,
                    color = Color.Black
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = notification.message,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Timestamp on right
            Text(
                text = FormatUtils.formatTimeAgo(notification.createdAt),
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun getNotificationIcon(notificationType: NotificationType): androidx.compose.ui.graphics.vector.ImageVector {
    return when (notificationType) {
        NotificationType.EXPENSE_APPROVED -> Icons.Default.CheckCircle
        NotificationType.EXPENSE_REJECTED -> Icons.Default.CheckCircle
        NotificationType.EXPENSE_SUBMITTED -> Icons.Default.Notifications
        NotificationType.PENDING_APPROVAL -> Icons.Default.Notifications
        NotificationType.PROJECT_ASSIGNMENT -> Icons.Default.Notifications
        else -> Icons.Default.Notifications
    }
}

@Composable
private fun getNotificationIconColor(notificationType: NotificationType): Color {
    return when (notificationType) {
        NotificationType.EXPENSE_APPROVED -> Color(0xFF4CAF50) // Green
        NotificationType.EXPENSE_REJECTED -> Color(0xFFF44336) // Red
        NotificationType.EXPENSE_SUBMITTED -> Color(0xFF2196F3) // Blue
        NotificationType.PENDING_APPROVAL -> Color(0xFFFF9800) // Orange
        NotificationType.PROJECT_ASSIGNMENT -> Color(0xFF9C27B0) // Purple
        else -> Color(0xFF9E9E9E) // Gray
    }
}

@Composable
private fun DeclinedProjectCard(
    project: Project,
    rejectedByName: String,
    onProjectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
    val rejectedDate = dateFormatter.format(project.updatedAt.toDate())
    
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onProjectClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Project Name
            Text(
                text = project.name,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            // Rejection Reason (in red)
            if (!project.rejectionReason.isNullOrBlank()) {
                Text(
                    text = project.rejectionReason ?: "",
                    fontSize = 14.sp,
                    color = Color(0xFFF44336), // Red color
                    lineHeight = 20.sp
                )
            }
            
            // Date Rejected and Rejected By
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Date Rejected
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = rejectedDate,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                
                // Rejected By
                if (!project.rejectedBy.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Rejected by: $rejectedByName",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

/**
 * Section header with title and badge count
 */
@Composable
private fun SectionHeader(
    title: String,
    badgeCount: Int,
    badgeColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            if (badgeCount > 0) {
                Badge(
                    containerColor = badgeColor,
                    contentColor = Color.White
                ) {
                    Text(
                        text = badgeCount.toString(),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Phase Request Card - matches screenshot design
 */
@Composable
private fun PhaseRequestCard(
    request: Map<String, Any>,
    onProjectClick: (String) -> Unit
) {
    val phaseName = (request["phaseName"] as? String) ?: "Phase"
    val projectName = (request["projectName"] as? String) ?: "Project"
    val projectId = (request["projectId"] as? String) ?: ""
    val userID = (request["userID"] as? String) ?: ""
    val extendedDate = (request["extendedDate"] as? String) ?: ""
    val createdAt = request["createdAt"] as? com.google.firebase.Timestamp
    
    // Format date - show extendedDate as-is if available, otherwise show created date
    val dateText = if (extendedDate.isNotEmpty()) {
        // Try to format DD/MM/YYYY to MMM dd, yyyy
        try {
            val dateParts = extendedDate.split("/")
            if (dateParts.size == 3) {
                val day = dateParts[0].toInt()
                val month = dateParts[1].toInt()
                val year = dateParts[2].toInt()
                val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                val date = java.util.Calendar.getInstance().apply {
                    set(year, month - 1, day)
                }.time
                dateFormatter.format(date)
            } else {
                extendedDate
            }
        } catch (e: Exception) {
            extendedDate
        }
    } else {
        createdAt?.let { 
            val dateFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            dateFormatter.format(it.toDate())
        } ?: "Recently"
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { if (projectId.isNotEmpty()) onProjectClick(projectId) },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Orange clock icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = Color(0xFFFF9800).copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.AccessTime,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = phaseName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = userID,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (extendedDate.isNotEmpty()) {
                    Text(
                        text = "Extend to: $extendedDate",
                        fontSize = 14.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            // Date on right
            Text(
                text = dateText,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
} 