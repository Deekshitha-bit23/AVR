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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
    onViewAllNotifications: () -> Unit = {}, // New parameter for viewing all notifications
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
    
    // Get role from authState as fallback if userRole parameter is empty
    // Use both string and enum comparison for robustness
    val effectiveUserRole = remember(userRole, authState.user?.role) {
        if (userRole.isNotEmpty()) {
            userRole
        } else {
            authState.user?.role?.name ?: ""
        }
    }
    
    // Determine if user is Production Head - use multiple checks for robustness
    val isProductionHead = remember(effectiveUserRole, authState.user?.role) {
        effectiveUserRole == "PRODUCTION_HEAD" || 
        authState.user?.role == com.deeksha.avr.model.UserRole.PRODUCTION_HEAD
    }
    
    // State for showing bottom sheet with all notifications
    var showAllNotificationsSheet by remember { mutableStateOf(false) }
    
    // For Production Head: Show DECLINED projects (check both DECLINED and REVIEW REJECTED status)
    val declinedProjects = remember(projects, isProductionHead) {
        if (isProductionHead) {
            val filtered = projects.filter { 
                val status = it.status?.trim() ?: ""
                val isDeclined = status.equals("DECLINED", ignoreCase = true) || 
                                status.equals("REVIEW REJECTED", ignoreCase = true)
                isDeclined
            }.sortedByDescending { it.updatedAt.seconds }
            filtered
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
    // Use both effectiveUserRole and authState.user?.role for robustness
    LaunchedEffect(isProductionHead, currentUserId, authState.user) {
        if (isProductionHead) {
            Log.d("ProjectNotificationListScreen", "🔄 Loading data for Production Head")
            // Force reload projects to ensure we have the latest data including declined projects
            // For Production Head, load all projects (pass null or empty to get all projects)
            projectViewModel.loadProjects(null) // Load all projects for Production Head
            projectViewModel.loadAllPhaseRequests() // Load all phase requests across all projects
            // Also load notifications for Production Head
            if (currentUserId.isNotEmpty()) {
                // For production heads, check both phone and UID to catch all notifications
                // Notifications might be saved with either phone number or UID as recipientId
                val alternateUserIds = mutableListOf<String>()
                val currentUser = authState.user
                if (currentUser != null) {
                    // If currentUserId is phone, also check UID
                    if (currentUserId == currentUser.phone && currentUser.uid.isNotEmpty()) {
                        alternateUserIds.add(currentUser.uid)
                    }
                    // If currentUserId is UID, also check phone
                    if (currentUserId == currentUser.uid && currentUser.phone.isNotEmpty()) {
                        alternateUserIds.add(currentUser.phone)
                    }
                }
                Log.d("ProjectNotificationListScreen", "🔄 Loading notifications for Production Head - userId: $currentUserId, alternateIds: $alternateUserIds")
                // Load all notifications (read and unread) for Production Head to show chat messages
                notificationViewModel.loadAllNotifications(currentUserId, alternateUserIds)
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
    
    // Ensure role is refreshed from authState if not set initially (handles login timing issues)
    LaunchedEffect(authState.user?.role, authState.user) {
        if (authState.user?.role == com.deeksha.avr.model.UserRole.PRODUCTION_HEAD && isProductionHead) {
            // Force reload data when role is confirmed
            projectViewModel.loadProjects(null)
            projectViewModel.loadAllPhaseRequests()
            if (currentUserId.isNotEmpty()) {
                // For production heads, check both phone and UID to catch all notifications
                val alternateUserIds = mutableListOf<String>()
                val currentUser = authState.user
                if (currentUser != null) {
                    // If currentUserId is phone, also check UID
                    if (currentUserId == currentUser.phone && currentUser.uid.isNotEmpty()) {
                        alternateUserIds.add(currentUser.uid)
                    }
                    // If currentUserId is UID, also check phone
                    if (currentUserId == currentUser.uid && currentUser.phone.isNotEmpty()) {
                        alternateUserIds.add(currentUser.phone)
                    }
                }
                notificationViewModel.loadAllNotifications(currentUserId, alternateUserIds)
            }
        }
    }
    
    // Convert to Dialog popup - Always show as popup, not full screen
    Dialog(
        onDismissRequest = onNavigateBack,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(0.8f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Header - "Notifications" title centered with close button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Close button on the right
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .size(24.dp)
                    ) {
                       /* Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )*/
                    }
                    
                    // Centered title
                    Text(
                        text = "Notifications",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                
                Divider(color = Color.LightGray.copy(alpha = 0.3f))
                
                // Scrollable content
                // For Production Head, ALWAYS show the three sections (Phase Requests, Declined Projects, Notifications)
                // regardless of loading state, error, or empty data
                if (isProductionHead) {
                        // Calculate latest notifications outside LazyColumn
                        val sortedNotifications = remember(notifications) {
                            notifications.sortedByDescending { it.createdAt.seconds }
                        }
                        val latestNotifications = remember(sortedNotifications) {
                            sortedNotifications.take(3) // Only show latest 3
                        }
                        
                        // Show three sections: Phase Requests, Declined Projects, and Notifications
                        // Always show all three sections for Production Head, even if empty
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Section 1: PHASE REQUESTS - Always show header
                            item {
                                SectionHeader(
                                    title = "PHASE REQUESTS",
                                    badgeCount = allPhaseRequests.size,
                                    badgeColor = Color(0xFFF44336) // Red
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
                            } else if (allPhaseRequests.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No phase requests",
                                            color = Color.Gray,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
                                items(allPhaseRequests) { request ->
                                    var showAcceptRejectDialog by remember { mutableStateOf(false) }
                                    
                                    PhaseRequestCard(
                                        request = request,
                                        onProjectClick = { 
                                            // Open Accept/Reject dialog instead of navigating
                                            showAcceptRejectDialog = true
                                        }
                                    )
                                    
                                    // Accept/Reject Dialog
                                    if (showAcceptRejectDialog) {
                                        PhaseRequestAcceptRejectDialog(
                                            request = request,
                                            onDismiss = { showAcceptRejectDialog = false },
                                            onAccept = { extendedDate, reason ->
                                                showAcceptRejectDialog = false
                                                val projectId = (request["projectId"] as? String) ?: ""
                                                val phaseId = (request["phaseId"] as? String) ?: ""
                                                val requestId = (request["id"] as? String) ?: ""
                                                projectViewModel.approvePhaseRequest(
                                                    projectId = projectId,
                                                    phaseId = phaseId,
                                                    requestId = requestId,
                                                    extendedDate = extendedDate,
                                                    reason = reason,
                                                    onComplete = { success ->
                                                        if (success) {
                                                            // Request approved successfully
                                                        }
                                                    }
                                                )
                                            },
                                            onReject = { reason ->
                                                showAcceptRejectDialog = false
                                                val projectId = (request["projectId"] as? String) ?: ""
                                                val phaseId = (request["phaseId"] as? String) ?: ""
                                                val requestId = (request["id"] as? String) ?: ""
                                                projectViewModel.rejectPhaseRequest(
                                                    projectId = projectId,
                                                    phaseId = phaseId,
                                                    requestId = requestId,
                                                    reason = reason,
                                                    onComplete = { success ->
                                                        if (success) {
                                                            // Request rejected successfully
                                                        }
                                                    }
                                                )
                                            },
                                            projectViewModel = projectViewModel
                                        )
                                    }
                                }
                            }
                            
                            // Section 2: DECLINED PROJECTS - Always show header
                            item {
                                SectionHeader(
                                    title = "DECLINED PROJECTS",
                                    badgeCount = declinedProjects.size,
                                    badgeColor = Color(0xFFF44336) // Red
                                )
                            }
                            
                            if (declinedProjects.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No declined projects",
                                            color = Color.Gray,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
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
                            
                            // Section 3: NOTIFICATIONS - Always show header
                            item {
                                SectionHeader(
                                    title = "NOTIFICATIONS",
                                    badgeCount = notifications.count { !it.isRead },
                                    badgeColor = Color(0xFF4285F4) // Blue
                                )
                            }
                            
                            if (notifications.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "No notifications",
                                            color = Color.Gray,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            } else {
                                items(latestNotifications) { notification ->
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
                        }
                } else {
                    // For non-Production Head users, use when statement
                    when {
                        // Error state for non-Production Head users
                        error != null -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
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
                        // Empty state for non-Production Head users
                        notifications.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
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
                                        modifier = Modifier.size(48.dp)
                                    )
                                    
                                    Spacer(modifier = Modifier.height(16.dp))
                                    
                                    Text(
                                        text = "No Notifications",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                        else -> {
                            // Notifications list for other roles
                            LazyColumn(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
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
                
                // Bottom buttons - View All and Close (only for Production Head)
                if (isProductionHead) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // View All button (if there are more than 3 notifications)
                        if (notifications.size > 3) {
                            TextButton(
                                onClick = {
                                    showAllNotificationsSheet = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "View All (${notifications.size})",
                                    color = Color(0xFF4285F4),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        
                        // Close button
                        Button(
                            onClick = onNavigateBack,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4285F4)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Close",
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
        
        // Bottom Sheet for All Notifications
        if (showAllNotificationsSheet) {
            AllNotificationsBottomSheet(
                notifications = notifications.sortedByDescending { it.createdAt.seconds },
                onDismiss = { showAllNotificationsSheet = false },
                onNotificationClick = { clickedNotification ->
                    // Navigate based on notification type
                    when (clickedNotification.type) {
                        NotificationType.CHAT_MESSAGE -> {
                            showAllNotificationsSheet = false
                            onNavigateToProject(clickedNotification.projectId)
                        }
                        NotificationType.DELEGATION_REMOVED -> {
                            // Just mark as read, no navigation
                        }
                        NotificationType.EXPENSE_SUBMITTED,
                        NotificationType.PENDING_APPROVAL -> {
                            showAllNotificationsSheet = false
                            onNavigateToPendingApprovals(clickedNotification.projectId)
                        }
                        NotificationType.EXPENSE_APPROVED,
                        NotificationType.EXPENSE_REJECTED,
                        NotificationType.PROJECT_ASSIGNMENT,
                        NotificationType.PROJECT_CHANGED -> {
                            showAllNotificationsSheet = false
                            onNavigateToProject(clickedNotification.projectId)
                        }
                        else -> {
                            // Default navigation
                            if (clickedNotification.projectId.isNotEmpty()) {
                                showAllNotificationsSheet = false
                                onNavigateToProject(clickedNotification.projectId)
                            }
                        }
                    }
                    
                    // Mark notification as read
                    notificationViewModel.markNotificationAsRead(clickedNotification.id)
                }
            )
        }
    }
}

/**
 * Bottom Sheet Modal for showing all notifications
 * Matches the second screenshot design exactly
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllNotificationsBottomSheet(
    notifications: List<Notification>,
    onDismiss: () -> Unit,
    onNotificationClick: (Notification) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    // Expand sheet to full height on launch
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F5), // Light grey background matching screenshot
        dragHandle = null, // No drag handle for full-screen appearance
        modifier = Modifier.fillMaxHeight() // Full height matching screenshot
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F5))
        ) {
            // Header - matching second screenshot
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF5F5F5))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Notifications",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                // Done button - matching second screenshot
                TextButton(
                    onClick = onDismiss
                ) {
                    Text(
                        text = "Done",
                        color = Color(0xFF4285F4), // Blue color matching screenshot
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            // Notifications List
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Notifications,
                            contentDescription = "No notifications",
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No Notifications",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    items(notifications) { notification ->
                        AllNotificationItem(
                            notification = notification,
                            onClick = { onNotificationClick(notification) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Notification item for the bottom sheet - matching second screenshot exactly
 */
@Composable
private fun AllNotificationItem(
    notification: Notification,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color.White // White background matching screenshot
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        shape = RoundedCornerShape(0.dp) // No rounded corners matching screenshot
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Gray bell icon on left - matching second screenshot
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
            }
            
            // Timestamp on right - matching second screenshot
            Text(
                text = FormatUtils.formatTimeAgo(notification.createdAt),
                fontSize = 12.sp,
                color = Color.Gray
            )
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
            containerColor = Color.White // Always white background matching screenshot
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Notification icon - gray bell icon matching screenshot
            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                tint = Color.Gray, // Gray color matching screenshot
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Notification content
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Title - matching screenshot style
                Text(
                    text = notification.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = notification.message,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Time on right - removed badge, only show time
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
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
            
            // Rejection Reason (in red) - matching screenshot "Checking rejection reason"
            Text(
                text = if (!project.rejectionReason.isNullOrBlank()) {
                    project.rejectionReason ?: "Checking rejection reason"
                } else {
                    "Checking rejection reason"
                },
                fontSize = 14.sp,
                color = Color(0xFFF44336), // Red color matching screenshot
                lineHeight = 20.sp
            )
            
            // Date Rejected and Rejected By - matching screenshot layout
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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
                
                // Rejected By - matching screenshot with person icon (always show)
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
                        text = "Rejected by: ${if (rejectedByName != "Loading..." && rejectedByName != "Unknown User") rejectedByName else "Unknown"}",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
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
        // Title on the left
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray // Gray color matching reference image
        )
        
        // Badge on the extreme right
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
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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

/**
 * Dialog for Accept/Reject Phase Request
 */
@Composable
private fun PhaseRequestAcceptRejectDialog(
    request: Map<String, Any>,
    onDismiss: () -> Unit,
    onAccept: (String, String) -> Unit,
    onReject: (String) -> Unit,
    projectViewModel: ProjectViewModel
) {
    val phaseName = (request["phaseName"] as? String) ?: "Phase"
    val projectName = (request["projectName"] as? String) ?: "Project"
    val userID = (request["userID"] as? String) ?: ""
    val extendedDate = (request["extendedDate"] as? String) ?: ""
    
    var showRejectReason by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }
    var acceptReason by remember { mutableStateOf("") }
    val isLoading by projectViewModel.isLoadingPhaseRequests.collectAsState()
    
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .fillMaxHeight(if (showRejectReason) 0.7f else 0.5f),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showRejectReason) "Reject Phase Request" else "Phase Request",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.Gray
                        )
                    }
                }
                
                Divider(
                    modifier = Modifier.padding(vertical = 16.dp),
                    color = Color.LightGray.copy(alpha = 0.3f)
                )
                
                // Request Details
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Phase Name
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Phase:",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.width(100.dp)
                        )
                        Text(
                            text = phaseName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    
                    // Project Name
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Project:",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.width(100.dp)
                        )
                        Text(
                            text = projectName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black
                        )
                    }
                    
                    // User ID
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Requested by:",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.width(100.dp)
                        )
                        Text(
                            text = userID,
                            fontSize = 14.sp,
                            color = Color.Black
                        )
                    }
                    
                    // Extended Date
                    if (extendedDate.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Extend to:",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                modifier = Modifier.width(100.dp)
                            )
                            Text(
                                text = extendedDate,
                                fontSize = 14.sp,
                                color = Color(0xFF4285F4),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Reason Input
                    if (showRejectReason) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Reason for Rejection *",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                            OutlinedTextField(
                                value = rejectReason,
                                onValueChange = { rejectReason = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text(
                                        text = "Enter reason for rejection...",
                                        color = Color.Gray
                                    )
                                },
                                minLines = 3,
                                maxLines = 5,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFF44336),
                                    unfocusedBorderColor = Color.LightGray
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    } else {
                        // Optional reason for acceptance
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Reason (Optional)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                            OutlinedTextField(
                                value = acceptReason,
                                onValueChange = { acceptReason = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = {
                                    Text(
                                        text = "Enter reason for acceptance...",
                                        color = Color.Gray
                                    )
                                },
                                minLines = 2,
                                maxLines = 3,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4CAF50),
                                    unfocusedBorderColor = Color.LightGray
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Action Buttons
                if (showRejectReason) {
                    // Reject confirmation buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Cancel button
                        OutlinedButton(
                            onClick = { showRejectReason = false },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.Gray
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        // Confirm Reject button
                        Button(
                            onClick = {
                                if (rejectReason.isNotBlank()) {
                                    onReject(rejectReason)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = rejectReason.isNotBlank() && !isLoading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFF44336),
                                disabledContainerColor = Color.LightGray
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Default.Cancel,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Reject",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    // Accept/Reject buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Reject button
                        OutlinedButton(
                            onClick = { showRejectReason = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color(0xFFF44336)
                            ),
                            border = BorderStroke(1.5.dp, Color(0xFFF44336)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Cancel,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Reject",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        // Accept button
                        Button(
                            onClick = {
                                if (extendedDate.isNotEmpty()) {
                                    onAccept(extendedDate, acceptReason.ifBlank { "Approved" })
                                }
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !isLoading && extendedDate.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF4CAF50),
                                disabledContainerColor = Color.LightGray
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Accept",
                                    fontSize = 16.sp,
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