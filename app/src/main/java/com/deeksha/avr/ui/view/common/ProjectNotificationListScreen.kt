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
    
    // For Production Head: Show DECLINED projects (REVIEW REJECTED status)
    val declinedProjects = remember(projects, userRole) {
        if (userRole == "PRODUCTION_HEAD") {
            projects.filter { it.status == "REVIEW REJECTED" }
                .sortedByDescending { it.updatedAt.seconds } // Sort by updatedAt descending
        } else {
            emptyList()
        }
    }
    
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
    
    // Filter notifications for Production Head - show chat messages and other important notifications
    val filteredNotifications = remember(notifications, userRole) {
        if (userRole == "PRODUCTION_HEAD") {
            // For Production Head, show chat messages and other important notifications
            Log.d("ProjectNotificationListScreen", "🔍 ========== FILTERING NOTIFICATIONS FOR PRODUCTION HEAD ==========")
            Log.d("ProjectNotificationListScreen", "🔍 Total notifications received: ${notifications.size}")
            
            // Log ALL notifications with full details
            notifications.forEachIndexed { index, notification ->
                Log.d("ProjectNotificationListScreen", "🔍 [$index] Notification Details:")
                Log.d("ProjectNotificationListScreen", "   - ID: ${notification.id}")
                Log.d("ProjectNotificationListScreen", "   - Title: '${notification.title}'")
                Log.d("ProjectNotificationListScreen", "   - Message: '${notification.message}'")
                Log.d("ProjectNotificationListScreen", "   - Type: ${notification.type} (enum value)")
                Log.d("ProjectNotificationListScreen", "   - Type name: ${notification.type.name}")
                Log.d("ProjectNotificationListScreen", "   - RecipientId: '${notification.recipientId}'")
                Log.d("ProjectNotificationListScreen", "   - RecipientRole: '${notification.recipientRole}'")
                Log.d("ProjectNotificationListScreen", "   - ProjectId: '${notification.projectId}'")
                Log.d("ProjectNotificationListScreen", "   - ProjectName: '${notification.projectName}'")
                Log.d("ProjectNotificationListScreen", "   - IsRead: ${notification.isRead}")
                Log.d("ProjectNotificationListScreen", "   - ActionRequired: ${notification.actionRequired}")
                
                // Check each filter condition
                val isChatMessage = notification.type == NotificationType.CHAT_MESSAGE
                val isExpenseSubmitted = notification.type == NotificationType.EXPENSE_SUBMITTED
                val isPendingApproval = notification.type == NotificationType.PENDING_APPROVAL
                val isProjectAssignment = notification.type == NotificationType.PROJECT_ASSIGNMENT
                val isProjectChanged = notification.type == NotificationType.PROJECT_CHANGED
                val isUnread = !notification.isRead
                
                Log.d("ProjectNotificationListScreen", "   - Filter checks:")
                Log.d("ProjectNotificationListScreen", "     * CHAT_MESSAGE: $isChatMessage")
                Log.d("ProjectNotificationListScreen", "     * EXPENSE_SUBMITTED: $isExpenseSubmitted")
                Log.d("ProjectNotificationListScreen", "     * PENDING_APPROVAL: $isPendingApproval")
                Log.d("ProjectNotificationListScreen", "     * PROJECT_ASSIGNMENT: $isProjectAssignment")
                Log.d("ProjectNotificationListScreen", "     * PROJECT_CHANGED: $isProjectChanged")
                Log.d("ProjectNotificationListScreen", "     * IsUnread: $isUnread")
                
                val typeMatches = isChatMessage || isExpenseSubmitted || isPendingApproval || isProjectAssignment || isProjectChanged
                val passesFilter = typeMatches && isUnread
                
                Log.d("ProjectNotificationListScreen", "   - Type matches: $typeMatches")
                Log.d("ProjectNotificationListScreen", "   - Passes filter: $passesFilter")
                Log.d("ProjectNotificationListScreen", "   - Will be shown: $passesFilter")
                Log.d("ProjectNotificationListScreen", "")
            }
            
            // Filter notifications
            val filtered = notifications.filter { notification ->
                val typeMatches = notification.type == NotificationType.CHAT_MESSAGE ||
                        notification.type == NotificationType.EXPENSE_SUBMITTED ||
                        notification.type == NotificationType.PENDING_APPROVAL ||
                        notification.type == NotificationType.PROJECT_ASSIGNMENT ||
                        notification.type == NotificationType.PROJECT_CHANGED
                
                val isUnread = !notification.isRead
                val passes = typeMatches && isUnread
                
                if (!passes) {
                    Log.d("ProjectNotificationListScreen", "❌ Filtered out: '${notification.title}' - type=${notification.type.name}, isRead=${notification.isRead}")
                }
                
                passes
            }
            
            Log.d("ProjectNotificationListScreen", "🔍 ========== FILTERING RESULT ==========")
            Log.d("ProjectNotificationListScreen", "🔍 Total: ${notifications.size}, Filtered: ${filtered.size}")
            Log.d("ProjectNotificationListScreen", "🔍 ======================================")
            
            filtered
        } else {
            notifications.filter { notification ->
                when (userRole) {
                    "APPROVER" -> {
                        notification.type == NotificationType.EXPENSE_SUBMITTED ||
                        notification.type == NotificationType.PENDING_APPROVAL ||
                        notification.type == NotificationType.PROJECT_ASSIGNMENT
                    }
                    else -> true
                }
            }
        }
    }
    
    // Load projects and notifications for Production Head
    LaunchedEffect(Unit) {
        if (userRole == "PRODUCTION_HEAD") {
            projectViewModel.loadProjects()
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
            userRole == "PRODUCTION_HEAD" && declinedProjects.isEmpty() && filteredNotifications.isEmpty() -> {
                // Empty state for Production Head (no declined projects and no notifications)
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
            filteredNotifications.isEmpty() && userRole != "PRODUCTION_HEAD" -> {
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
                // Show both DECLINED projects and notifications for Production Head
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // First, show declined projects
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
                    
                    // Then, show notifications (chat messages, expense notifications, etc.)
                    if (filteredNotifications.isNotEmpty()) {
                        Log.d("ProjectNotificationListScreen", "📋 Displaying ${filteredNotifications.size} notifications for Production Head")
                    } else {
                        Log.d("ProjectNotificationListScreen", "📋 No filtered notifications to display (total notifications: ${notifications.size})")
                    }
                    
                    items(filteredNotifications) { notification ->
                        Log.d("ProjectNotificationListScreen", "📋 Rendering notification: ${notification.title}, type=${notification.type}")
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
            else -> {
                // Notifications list for other roles
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredNotifications) { notification ->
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
            containerColor = if (!notification.isRead) Color(0xFFF3E5F5) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Notification icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = getNotificationIconColor(notification.type),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = getNotificationIcon(notification.type),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Notification content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = notification.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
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
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = FormatUtils.formatTimeAgo(notification.createdAt),
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
            
            // Mark as read button (if unread)
            if (!notification.isRead) {
                IconButton(
                    onClick = { onMarkAsRead(notification.id) }
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = "Mark as read",
                        tint = Color(0xFF4CAF50)
                    )
                }
            }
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