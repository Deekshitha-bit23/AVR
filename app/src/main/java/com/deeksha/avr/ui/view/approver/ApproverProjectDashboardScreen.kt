package com.deeksha.avr.ui.view.approver

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.deeksha.avr.ui.common.ProjectNotificationPopup
import com.deeksha.avr.ui.common.DepartmentLineItemsSection
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowRight
import com.google.accompanist.swiperefresh.SwipeRefresh
import com.google.accompanist.swiperefresh.rememberSwipeRefreshState
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.viewmodel.ApproverProjectViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.TemporaryApproverViewModel
import com.deeksha.avr.viewmodel.ExpenseViewModel
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.model.CategoryBudget
import com.deeksha.avr.model.DepartmentBudgetBreakdown
import com.deeksha.avr.model.ProjectBudgetSummary
import com.deeksha.avr.model.User
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.model.TemporaryApprover
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.LineItem
import com.deeksha.avr.model.DepartmentDraft
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import dagger.Lazy
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.compose.runtime.remember
import java.text.NumberFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material.icons.filled.Add
import androidx.compose.ui.text.input.KeyboardType
import com.deeksha.avr.model.PhaseBreakdown
import com.deeksha.avr.repository.ExpenseRepository
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.ui.platform.LocalContext
import java.util.Date
import androidx.compose.foundation.rememberScrollState
import com.deeksha.avr.model.ExpenseStatus
import com.deeksha.avr.model.Expense
import com.deeksha.avr.ui.view.productionhead.ViewAllTeamMembersSheet
import com.deeksha.avr.ui.view.productionhead.AddTeamMemberSheet
import com.google.firebase.Timestamp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties


// Reusable composable for truncated text with popup
@Composable
private fun TruncatedTextWithPopup(
    text: String,
    maxLength: Int = 10,
    fontSize: androidx.compose.ui.unit.TextUnit = 16.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.Black,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Start
) {
    var showPopup by remember { mutableStateOf(false) }
    val shouldTruncate = text.length > maxLength
    val displayText = if (shouldTruncate) text.take(maxLength) else text
    
    if (textAlign == TextAlign.Center) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = displayText,
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    color = color,
                    textAlign = textAlign
                )
                if (shouldTruncate) {
                    Text(
                        text = "...",
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        color = color,
                        modifier = Modifier
                            .clickable { showPopup = true }
                            .padding(start = 2.dp)
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Text(
                text = displayText,
                fontSize = fontSize,
                fontWeight = fontWeight,
                color = color,
                textAlign = textAlign
            )
            if (shouldTruncate) {
                Text(
                    text = "...",
                    fontSize = fontSize,
                    fontWeight = fontWeight,
                    color = color,
                    modifier = Modifier
                        .clickable { showPopup = true }
                        .padding(start = 2.dp)
                )
            }
        }
    }
    
    // Popup dialog to show full text
    if (showPopup) {
        Dialog(
            onDismissRequest = { showPopup = false },
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp)
                ) {
                    Text(
                        text = text,
                        fontSize = 16.sp,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showPopup = false }) {
                            Text(
                                text = "Close",
                                color = Color(0xFF007AFF),
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApproverProjectDashboardScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    onNavigateToPendingApprovals: (String) -> Unit,
    onNavigateToAddExpense: () -> Unit = {},
    onNavigateToReports: (String) -> Unit = {},
    onNavigateToAnalytics: (String) -> Unit = {},
    onNavigateToDepartmentDetail: (String, String) -> Unit = { _, _ -> },
    onNavigateToProjectNotifications: (String) -> Unit = {},
    onNavigateToDelegation: () -> Unit = {},
    onNavigateToChat: (String, String) -> Unit = { _, _ -> },
    onNavigateToChatDetail: (String, String, String) -> Unit = { _, _, _ -> }, // projectId, chatId, otherUserName
    onNavigateToExpenseReview: (String) -> Unit = { _ -> }, // expenseId
    onNavigateToProjectReview: (String) -> Unit = { _ -> }, // projectId
    onNavigateToEditProject: (String) -> Unit = {},
    approverProjectViewModel: ApproverProjectViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    temporaryApproverViewModel: TemporaryApproverViewModel = hiltViewModel(),
) {
    val projectBudgetSummary by approverProjectViewModel.projectBudgetSummary.collectAsState()
    val isLoading by approverProjectViewModel.isLoading.collectAsState()
    val error by approverProjectViewModel.error.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val selectedProject by approverProjectViewModel.selectedProject.collectAsState()
    
    // State for temporary approver user data
    var temporaryApproverUser by remember { mutableStateOf<User?>(null) }
    var isLoadingTemporaryApprover by remember { mutableStateOf(false) }
    
    // State for temporary approver data
    val temporaryApprovers by temporaryApproverViewModel.temporaryApprovers.collectAsState()
    val currentTemporaryApprover = temporaryApprovers.firstOrNull()
    
    // State for phase requests modal
    var showPhaseRequestsModal by remember { mutableStateOf(false) }
    
    // State for notification popup
    var showNotificationPopup by remember { mutableStateOf(false) }
    
    // Project-specific notifications
    val notifications by notificationViewModel.notifications.collectAsState()
    val notificationBadge by notificationViewModel.notificationBadge.collectAsState()

    // Filter notifications for this project (only unread)
    val projectNotifications = remember(notifications, projectId) {
        val trimmedProjectId = projectId.trim()
        val filtered = notifications.filter { 
            // Only show unread notifications
            !it.isRead &&
            // Match projectId (case-insensitive, trim whitespace)
            (it.projectId.trim().equals(trimmedProjectId, ignoreCase = true) || 
             it.projectId.trim() == trimmedProjectId)
        }.sortedByDescending { it.createdAt.seconds }
        
        // Debug logging
        Log.d("ApproverProjectDashboard", "🔔 Filtering notifications - Total: ${notifications.size}, ProjectId: '$trimmedProjectId', Filtered: ${filtered.size}")
        if (notifications.isNotEmpty()) {
            notifications.take(10).forEach { notif ->
                val notifProjectId = notif.projectId.trim()
                val matches = notifProjectId.equals(trimmedProjectId, ignoreCase = true)
                Log.d("ApproverProjectDashboard", "  📋 Notification: '${notif.title}' - ProjectId: '$notifProjectId' (matches: $matches)")
            }
            if (notifications.size > 10) {
                Log.d("ApproverProjectDashboard", "  ... and ${notifications.size - 10} more notifications")
            }
        }
        
        filtered
    }
    
    val projectNotificationBadge = remember(projectNotifications) {
        val unreadCount = projectNotifications.count { !it.isRead }
        com.deeksha.avr.model.NotificationBadge(
            count = unreadCount,
            hasUnread = unreadCount > 0
        )
    }

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    // Pull-to-refresh state
    var isRefreshing by remember { mutableStateOf(false) }
    
    // Load project data when screen starts
    LaunchedEffect(projectId) {
        approverProjectViewModel.loadProjectBudgetSummary(projectId)
        temporaryApproverViewModel.loadTemporaryApprovers(projectId)
        if (authState.user?.role == UserRole.PRODUCTION_HEAD) {
            approverProjectViewModel.loadPhaseRequestCount(projectId)
        }
    }
    
    // Load notifications when user phone is available
    LaunchedEffect(authState.user?.phone, projectId) {
        // Use phone number for notifications (matching NotificationService which uses phone as recipientId)
        authState.user?.phone?.let { userId ->
            Log.d("ApproverProjectDashboard", "📱 Loading notifications for approver with phone: $userId, projectId: '$projectId'")
            // Load all notifications from local storage only - we'll filter by projectId in the UI
            notificationViewModel.loadNotifications(userId)
        } ?: run {
            Log.w("ApproverProjectDashboard", "⚠️ No phone number found for user, cannot load notifications")
        }
    }
    
    // Debug: Log when notifications change
    LaunchedEffect(notifications.size, projectId) {
        Log.d("ApproverProjectDashboard", "🔔 Notifications changed - Total: ${notifications.size}, ProjectId: '$projectId'")
        notifications.forEach { notif ->
            Log.d("ApproverProjectDashboard", "  📋 Notification: '${notif.title}' - ProjectId: '${notif.projectId}' (matches: ${notif.projectId.trim().equals(projectId.trim(), ignoreCase = true)})")
        }
    }
    
    // Load temporary approver user data when temporary approver data is loaded (non-blocking)
    LaunchedEffect(currentTemporaryApprover) {
        if (currentTemporaryApprover != null) {
            isLoadingTemporaryApprover = true
            scope.launch {
                try {
                    val user = authViewModel.getUserByPhoneNumber(currentTemporaryApprover.approverPhone)
                    temporaryApproverUser = user
                } catch (e: Exception) {
                    Log.e("ApproverProjectDashboard", "Error loading temporary approver user: ${e.message}")
                } finally {
                    isLoadingTemporaryApprover = false
                }
            }
        } else {
            temporaryApproverUser = null
        }
    }
    
    // Refresh function for pull-to-refresh
    fun refreshData() {
        scope.launch {
            isRefreshing = true
            approverProjectViewModel.refreshProjectData()
            temporaryApproverViewModel.loadTemporaryApprovers(projectId)
            // Use phone number for notifications (matching NotificationService which uses phone as recipientId)
            authState.user?.phone?.let { userId ->
                Log.d("ApproverProjectDashboard", "📱 Refreshing notifications for approver with phone: $userId")
                notificationViewModel.loadNotifications(userId)
            }
            kotlinx.coroutines.delay(500) // Small delay for smooth UX
            isRefreshing = false
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ApproverNavigationDrawer(
                projectId = projectId,
                project = selectedProject,
                onNavigateToDashboard = {
                    scope.launch { drawerState.close() }
                    // Already on dashboard
                },
                onNavigateToPendingApprovals = {
                    scope.launch { drawerState.close() }
                    onNavigateToPendingApprovals(projectId)
                },
                onNavigateToAddExpense = {
                    scope.launch { drawerState.close() }
                    onNavigateToAddExpense()
                },
                onNavigateToAnalytics = {
                    scope.launch { drawerState.close() }
                    onNavigateToAnalytics(projectId)
                },
                onNavigateToDelegation = {
                    scope.launch { drawerState.close() }
                    onNavigateToDelegation()
                },
                onNavigateToChat = { projectId, projectName ->
                    scope.launch { drawerState.close() }
                    onNavigateToChat(projectId, projectName)
                },
                projectName = projectBudgetSummary.project?.name ?: "Project",
                userRole = authState.user?.role?.name ?: "APPROVER"
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
        ) {
            // Top Bar - Center aligned
            CenterAlignedTopAppBar(
                title = {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (projectBudgetSummary.project != null) {
                            Text(
                                text = projectBudgetSummary.project?.name ?: "",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            
                            // Check maintenance date to determine badge status
                            val project = projectBudgetSummary.project
                            android.util.Log.d("ApproverDashboard", "🔍 TopBar - Project: ${project?.name}, Status: ${project?.status}, MaintenanceDate: ${project?.maintenanceDate}, StartDate: ${project?.startDate}, HandoverDate: ${project?.handoverDate}")
                            
                            // If project is IN REVIEW, always show IN REVIEW regardless of dates
                            val isInReview = project?.status == "IN REVIEW"
                            
                            val maintenanceStatus = remember(project?.maintenanceDate, project?.handoverDate, project?.status) {
                                // If project is IN REVIEW, don't check maintenance dates
                                if (isInReview) {
                                    android.util.Log.d("ApproverDashboard", "✅ TopBar - Project is IN REVIEW, skipping maintenance check")
                                    return@remember null
                                }
                                
                                android.util.Log.d("ApproverDashboard", "🔍 TopBar - Remember block triggered, maintenanceDate: ${project?.maintenanceDate}, handoverDate: ${project?.handoverDate}")
                                
                                // Check if both handover and maintenance dates are set
                                if (project?.handoverDate.isNullOrBlank() || project?.maintenanceDate.isNullOrBlank()) {
                                    android.util.Log.d("ApproverDashboard", "❌ TopBar - Maintenance check: Missing dates (handoverDate: ${project?.handoverDate}, maintenanceDate: ${project?.maintenanceDate})")
                                    null // Missing dates, use project status
                                } else {
                                    try {
                                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                        dateFormatter.isLenient = false
                                        val handoverDate = dateFormatter.parse(project?.handoverDate)
                                        val maintenanceDate = dateFormatter.parse(project?.maintenanceDate)
                                        
                                        android.util.Log.d("ApproverDashboard", "Maintenance check - handoverDate: ${project?.handoverDate}, maintenanceDate: ${project?.maintenanceDate}")
                                        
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
                                            
                                            android.util.Log.d("ApproverDashboard", "Maintenance check - Today: ${dateFormatter.format(today)}, HandoverDate: ${dateFormatter.format(handoverDateAtMidnight)}, MaintenanceDate: ${dateFormatter.format(maintenanceDateAtMidnight)}")
                                            android.util.Log.d("ApproverDashboard", "Maintenance check - IsHandoverDatePassed: $isHandoverDatePassed, IsMaintenanceDatePassed: $isMaintenanceDatePassed, DaysSinceMaintenance: $daysSinceMaintenance")
                                            
                                            // Show MAINTENANCE only if handover date has passed AND maintenance date hasn't passed
                                            if (isHandoverDatePassed && !isMaintenanceDatePassed) {
                                                android.util.Log.d("ApproverDashboard", "✅ Showing MAINTENANCE (handover passed, maintenance not passed)")
                                                "MAINTENANCE"
                                            } else if (isMaintenanceDatePassed && daysSinceMaintenance >= 30) {
                                                // If 30 days have passed since maintenance date, show ARCHIVED
                                                android.util.Log.d("ApproverDashboard", "✅ Showing ARCHIVED (30+ days since maintenance date)")
                                                "ARCHIVED"
                                            } else if (isMaintenanceDatePassed) {
                                                // Maintenance date has passed but less than 30 days, show COMPLETED
                                                android.util.Log.d("ApproverDashboard", "✅ Showing COMPLETED (maintenance date has passed, less than 30 days)")
                                                "COMPLETED"
                                            } else {
                                                android.util.Log.d("ApproverDashboard", "✅ Not in maintenance period (handover not passed yet)")
                                                null // Use project status
                                            }
                                        } else {
                                            android.util.Log.d("ApproverDashboard", "Maintenance check: Failed to parse dates")
                                            null
                                        }
                                    } catch (e: Exception) {
                                        android.util.Log.e("ApproverDashboard", "Maintenance check error: ${e.message}", e)
                                        null
                                    }
                                }
                            }
                            
                            val displayStatus = if (isInReview) {
                                "IN REVIEW"
                            } else {
                                maintenanceStatus ?: (project?.status ?: "ACTIVE")
                            }
                            // Transform display status text - show "DECLINED" instead of "REVIEW REJECTED"
                            val displayStatusText = if (displayStatus == "REVIEW REJECTED") "DECLINED" else displayStatus
                            android.util.Log.d("ApproverDashboard", "Display status: $displayStatus (project status: ${project?.status}, maintenanceStatus: $maintenanceStatus)")
                            Text(
                                text = displayStatusText,
                                fontSize = 12.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                },
                navigationIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Project notification bell icon (for all users)
                        Box {
                            IconButton(onClick = { showNotificationPopup = true }) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Project Notifications",
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            // Badge counter for project notifications - positioned exactly above the icon
                            if (projectNotificationBadge.hasUnread && projectNotificationBadge.count > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 6.dp, y = (-2).dp)
                                        .size(20.dp)
                                        .background(Color.Red, androidx.compose.foundation.shape.CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (projectNotificationBadge.count > 99) "99+" else projectNotificationBadge.count.toString(),
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 14.sp
                                    )
                                }
                            }
                        }
                        
                        // Edit project button only for Production Head role
                        if (authState.user?.role == UserRole.PRODUCTION_HEAD) {
                            IconButton(onClick = { onNavigateToEditProject(projectId) }) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Project",
                                    tint = Color(0xFF4285F4),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
            
            when {
                // Only show loading if we don't have project data yet
                isLoading && selectedProject?.id != projectId -> {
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
                                text = "Loading project dashboard...",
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
                                text = "❌ Error Loading Dashboard",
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
                                    approverProjectViewModel.loadProjectBudgetSummary(projectId)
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
                else -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        // Notification Popup
                        if (showNotificationPopup) {
                            // Debug logging when popup is shown
                            Log.d("ApproverProjectDashboard", "🔔 Showing notification popup - ProjectId: '$projectId'")
                            Log.d("ApproverProjectDashboard", "🔔 Total notifications: ${notifications.size}, Project notifications: ${projectNotifications.size}")
                            projectNotifications.forEach { notif ->
                                Log.d("ApproverProjectDashboard", "  📋 Popup notification: '${notif.title}' - ProjectId: '${notif.projectId}'")
                            }
                            
                            ProjectNotificationPopup(
                                notifications = projectNotifications,
                                onDismiss = { showNotificationPopup = false },
                                onNotificationClick = { notification ->
                                    // Handle navigation using NotificationNavigationHandler
                                    com.deeksha.avr.utils.NotificationNavigationHandler.handleNotificationNavigation(
                                        notification = notification,
                                        onNavigateToChat = { chatProjectId, chatId, otherUserName ->
                                            // Navigate to specific chat if chatId is available, otherwise to chat list
                                            if (chatId.isNotEmpty()) {
                                                onNavigateToChatDetail(chatProjectId, chatId, otherUserName)
                                            } else {
                                                // Get project name from notification or use default
                                                val projectName = notification.projectName.ifEmpty { "Project" }
                                                onNavigateToChat(chatProjectId, projectName)
                                            }
                                        },
                                        onNavigateToExpense = { expenseId ->
                                            onNavigateToExpenseReview(expenseId)
                                        },
                                        onNavigateToPendingApprovals = { pendingProjectId ->
                                            onNavigateToPendingApprovals(pendingProjectId)
                                        },
                                        onNavigateToProjectReview = { reviewProjectId ->
                                            onNavigateToProjectReview(reviewProjectId)
                                        },
                                        onNavigateToProjectDashboard = { dashboardProjectId ->
                                            // If already on this project's dashboard, just dismiss
                                            if (dashboardProjectId == projectId) {
                                                showNotificationPopup = false
                                            } else {
                                                // Could navigate to different project dashboard if needed
                                                // For now, just dismiss
                                                showNotificationPopup = false
                                            }
                                        },
                                        onDeleteNotification = { notificationId ->
                                            // Delete notification from local storage using ViewModel
                                            // The ViewModel has access to NotificationLocalStorageManager
                                            notificationViewModel.deleteNotification(notificationId)
                                            Log.d("ApproverProjectDashboard", "🗑️ Deleted notification from local storage: $notificationId")
                                            // Reload notifications to update the UI
                                            authState.user?.phone?.let { userId ->
                                                notificationViewModel.loadNotifications(userId)
                                            }
                                        },
                                        onDismiss = { showNotificationPopup = false }
                                    )
                                },
                                onMarkAsRead = { notificationId ->
                                    notificationViewModel.markNotificationAsRead(notificationId)
                                }
                            )
                        }
                        
                        SwipeRefresh(
                            state = rememberSwipeRefreshState(isRefreshing),
                            onRefresh = { refreshData() }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                            ) {
                            // Department Budgets Section
                            val phaseBreakdowns by approverProjectViewModel.phaseBreakdowns.collectAsState()
                            val allPhases by approverProjectViewModel.allPhases.collectAsState()
                            
                            // Project Overview Section - show only enabled phases here (already filtered in ViewModel)
                            ProjectOverviewSection(
                                projectBudgetSummary = projectBudgetSummary,
                                temporaryApproverUser = temporaryApproverUser,
                                isLoadingTemporaryApprover = isLoadingTemporaryApprover,
                                currentTemporaryApprover = currentTemporaryApprover,
                                phaseBreakdowns = phaseBreakdowns,
                                projectId = projectId,
                                approverProjectViewModel = approverProjectViewModel
                            )
                            
                            Spacer(modifier = Modifier.height(24.dp))
                            
                            // Always show enabled phases in overview (if any)
                            if (phaseBreakdowns.isNotEmpty()) {
                                // Filter ongoing phases: today within [start, end] (end can be null)
                                val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                val today = java.util.Calendar.getInstance().time
                                val ongoing = phaseBreakdowns.filter { pb ->
                                    try {
                                        val start = pb.startDate?.let { sdf.parse(it) }
                                        val end = pb.endDate?.let { sdf.parse(it) }
                                        val startsOk = start == null || !today.before(start)
                                        val endsOk = end == null || !today.after(end)
                                        startsOk && endsOk
                                    } catch (_: Exception) { true }
                                }

                                // Use ViewModel's expense data instead of creating repository
                                val projectExpenses by approverProjectViewModel.projectExpenses.collectAsState()
                                
                                if (ongoing.isNotEmpty()) {
                                    ongoing.forEachIndexed { idx, pb ->
                                        PhaseBudgetsSection(
                                            title = pb.phaseTitle.ifEmpty { "Phase ${idx + 1}" },
                                            departments = pb.departments,
                                            onNavigateToDepartmentDetail = { dept -> 
                                                // Check if dept is already in full format (phaseId_departmentName)
                                                // The department name from breakdown might be:
                                                // 1. Display name (if departmentNameMap had values) - e.g., "Stage 1"
                                                // 2. Full format (if departmentNameMap was empty) - e.g., "phaseId_Stage 1"
                                                val fullDeptName = if (dept.contains("_") && !dept.startsWith("Others_")) {
                                                    // Check if it starts with the current phaseId
                                                    if (dept.startsWith("${pb.phaseId}_")) {
                                                        dept // Already in correct full format
                                                    } else {
                                                        // It's in full format but for a different phase, reconstruct for current phase
                                                        // Extract the display name and reconstruct
                                                        val displayName = dept.substringAfter("_")
                                                        "${pb.phaseId}_$displayName"
                                                    }
                                                } else {
                                                    // It's a display name, construct full format
                                                    "${pb.phaseId}_$dept"
                                                }
                                                onNavigateToDepartmentDetail(projectId, fullDeptName)
                                            },
                                            onAddDepartment = { departmentDraft ->
                                                // Delegate to ViewModel to update Firestore with full department details
                                                android.util.Log.d("ApproverProjectDashboard", "📝 Adding department via callback: name='${departmentDraft.departmentName}', contractorMode=${departmentDraft.contractorMode}, lineItems=${departmentDraft.lineItems.size}")
                                                approverProjectViewModel.addDepartmentWithDetailsToPhase(
                                                    projectId = projectId,
                                                    phaseId = pb.phaseId,
                                                    departmentDraft = departmentDraft
                                                )
                                            },
                                            startDate = pb.startDate,
                                            endDate = pb.endDate,
                                            isOngoing = true,
                                            phaseId = pb.phaseId,
                                            isActive = pb.isActive,
                                            onToggleActive = { active ->
                                                approverProjectViewModel.updatePhaseEnabled(projectId, pb.phaseId, active)
                                            },
                                            userRole = authState.user?.role,
                                            projectId = projectId,
                                            expenseRepository = null, // Using ViewModel's expense data instead
                                            showEditButton = authState.user?.role == UserRole.PRODUCTION_HEAD,
                                            onEditClick = { /* Not used in Project Overview, but required parameter */ },
                                            approverProjectViewModel = approverProjectViewModel,
                                            plannedStartDate = selectedProject?.startDate // Pass project's planned start date
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                } else if (allPhases.isNotEmpty()) {
                                    // Show message when all phases are disabled
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(32.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "NO ACTIVE PROJECTS TO SHOW",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color(0xFF8E8E93),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                }
                            } else if (allPhases.isNotEmpty()) {
                                // Show message when all phases are disabled
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "NO ACTIVE PROJECTS TO SHOW",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color(0xFF8E8E93),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                            
                            // View All Phases button - ALWAYS visible if there are any phases (enabled or disabled)
                            var showAllPhases by remember { mutableStateOf(false) }
                            if (allPhases.isNotEmpty()) {
                                Button(
                                    onClick = { showAllPhases = true },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFE3F2FD),
                                        contentColor = Color(0xFF1976D2)
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                                ) { 
                                    Text(
                                        "View All Phases",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Normal
                                    ) 
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }

                            if (showAllPhases) {
                                var showAddPhaseSheet by remember { mutableStateOf(false) }
                                val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                                ModalBottomSheet(
                                    onDismissRequest = { showAllPhases = false },
                                    containerColor = Color(0xFFF5F5F7),
                                    sheetState = sheetState
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight()
                                            .padding(16.dp)
                                            .verticalScroll(rememberScrollState()),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Header with Back button (left) and Add Phase button (right)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            // Back button - improved styling
                                            IconButton(
                                                onClick = { showAllPhases = false },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.ArrowBack,
                                                    contentDescription = "Back",
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            
                                            // Title
                                            Text(
                                                text = "All Phases",
                                                fontSize = 28.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF111111),
                                                modifier = Modifier.weight(1f),
                                                textAlign = TextAlign.Center
                                            )
                                            
                                            // Add Phase button (only for Production Head) - improved styling
                                            if (authState.user?.role == UserRole.PRODUCTION_HEAD) {
                                                IconButton(
                                                    onClick = { showAddPhaseSheet = true },
                                                    modifier = Modifier.size(48.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Add,
                                                        contentDescription = "Add Phase",
                                                        tint = Color(0xFF007AFF),
                                                        modifier = Modifier.size(28.dp)
                                                    )
                                                }
                                            } else {
                                                // Spacer to maintain layout when button is not shown
                                                Spacer(modifier = Modifier.size(48.dp))
                                            }
                                        }
                                        val projectExpenses by approverProjectViewModel.projectExpenses.collectAsState()
                                        
                                        // Use allPhases for "View All Phases" - show ALL phases regardless of isEnabled
                                        // Convert allPhases to PhaseBreakdown format for display with proper department breakdowns
                                        val coroutineScope = rememberCoroutineScope()
                                        var departmentNameMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
                                        
                                        // Fetch department names for all department IDs
                                        LaunchedEffect(allPhases) {
                                            val allDepartmentIds = allPhases.flatMap { it.departments.keys }.distinct()
                                            if (allDepartmentIds.isNotEmpty()) {
                                                coroutineScope.launch {
                                                    val names = approverProjectViewModel.getDepartmentNamesByIds(allDepartmentIds)
                                                    departmentNameMap = names
                                                }
                                            }
                                        }
                                        
                                        val allPhaseBreakdowns = remember(allPhases, projectExpenses, departmentNameMap) {
                                            allPhases.map { phase ->
                                                // Calculate department breakdown for this phase
                                                val approvedExpenses = projectExpenses.filter { it.status.name == "APPROVED" && it.phaseId == phase.id }
                                                val spendByDepartment: Map<String, Double> = approvedExpenses
                                                    .groupBy { it.department.trim() }
                                                    .filter { it.key.isNotEmpty() }
                                                    .mapValues { entry -> entry.value.sumOf { it.amount } }
                                                
                                                val breakdown = phase.departments.entries.map { (departmentId, allocatedBudget) ->
                                                    // Get department name from map, or use ID if name not found
                                                    val departmentName = departmentNameMap[departmentId] ?: departmentId
                                                    val spent = spendByDepartment[departmentId] ?: spendByDepartment[departmentName] ?: 0.0
                                                    val remaining = maxOf(0.0, allocatedBudget - spent)
                                                    val usedPercentage = if (allocatedBudget > 0) (spent / allocatedBudget) * 100 else 0.0
                                                    com.deeksha.avr.model.DepartmentBudgetBreakdown(
                                                        department = departmentName, // Use name instead of ID
                                                        budgetAllocated = allocatedBudget,
                                                        spent = spent,
                                                        remaining = remaining,
                                                        percentage = usedPercentage
                                                    )
                                                }.sortedByDescending { it.spent }
                                                
                                                com.deeksha.avr.model.PhaseBreakdown(
                                                    phaseId = phase.id,
                                                    phaseTitle = if (phase.phaseName.isNotEmpty()) phase.phaseName else "Phase ${phase.phaseNumber}",
                                                    startDate = phase.startDate,
                                                    endDate = phase.endDate,
                                                    departments = breakdown,
                                                    isActive = phase.isEnabled
                                                )
                                            }
                                        }
                                        
                                        allPhaseBreakdowns.forEachIndexed { idx2, pbAll ->
                                            // Check if this phase is ongoing
                                            val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                            val today = java.util.Calendar.getInstance().time
                                            val isPhaseOngoing = try {
                                                val start = pbAll.startDate?.let { sdf.parse(it) }
                                                val end = pbAll.endDate?.let { sdf.parse(it) }
                                                val startsOk = start == null || !today.before(start)
                                                val endsOk = end == null || !today.after(end)
                                                startsOk && endsOk
                                            } catch (_: Exception) { false }
                                            
                                            var showEditPhaseSheet by remember(idx2) { mutableStateOf(false) }
                                            PhaseBudgetsSection(
                                                title = pbAll.phaseTitle.ifEmpty { "Phase ${idx2 + 1}" },
                                                departments = pbAll.departments,
                                                onNavigateToDepartmentDetail = { dept -> 
                                                // Check if dept is already in full format (phaseId_departmentName)
                                                // The department name from breakdown might be:
                                                // 1. Display name (if departmentNameMap had values) - e.g., "Stage 1"
                                                // 2. Full format (if departmentNameMap was empty) - e.g., "phaseId_Stage 1"
                                                val fullDeptName = if (dept.contains("_") && !dept.startsWith("Others_")) {
                                                    // Check if it starts with the current phaseId
                                                    if (dept.startsWith("${pbAll.phaseId}_")) {
                                                        dept // Already in correct full format
                                                    } else {
                                                        // It's in full format but for a different phase, reconstruct for current phase
                                                        // Extract the display name and reconstruct
                                                        val displayName = dept.substringAfter("_")
                                                        "${pbAll.phaseId}_$displayName"
                                                    }
                                                } else {
                                                    // It's a display name, construct full format
                                                    "${pbAll.phaseId}_$dept"
                                                }
                                                onNavigateToDepartmentDetail(projectId, fullDeptName)
                                            },
                                                onAddDepartment = { departmentDraft ->
                                                    // Delegate to ViewModel to update Firestore with full department details
                                                    android.util.Log.d("ApproverProjectDashboard", "📝 Adding department via callback: name='${departmentDraft.departmentName}', contractorMode=${departmentDraft.contractorMode}, lineItems=${departmentDraft.lineItems.size}")
                                                    approverProjectViewModel.addDepartmentWithDetailsToPhase(
                                                        projectId = projectId,
                                                        phaseId = pbAll.phaseId,
                                                        departmentDraft = departmentDraft
                                                    )
                                                },
                                                showAddButton = false,
                                                startDate = pbAll.startDate,
                                                endDate = pbAll.endDate,
                                                isOngoing = isPhaseOngoing,
                                                phaseId = pbAll.phaseId,
                                                isActive = pbAll.isActive,
                                                onToggleActive = { active ->
                                                    approverProjectViewModel.updatePhaseEnabled(projectId, pbAll.phaseId, active)
                                                },
                                                userRole = authState.user?.role,
                                                projectId = projectId,
                                                expenseRepository = null, // Using ViewModel's expense data instead
                                                showEditButton = authState.user?.role == UserRole.PRODUCTION_HEAD,
                                                onEditClick = { showEditPhaseSheet = true },
                                                showDaysRemaining = false,
                                                approverProjectViewModel = approverProjectViewModel,
                                                plannedStartDate = selectedProject?.startDate // Pass project's planned start date
                                            )
                                            
                                            // Edit Phase Bottom Sheet
                                            if (showEditPhaseSheet) {
                                                EditPhaseBottomSheet(
                                                    projectId = projectId,
                                                    phaseId = pbAll.phaseId,
                                                    currentPhaseName = pbAll.phaseTitle.ifEmpty { "Phase ${idx2 + 1}" },
                                                    currentStartDate = pbAll.startDate,
                                                    currentEndDate = pbAll.endDate,
                                                    onDismiss = { showEditPhaseSheet = false },
                                                    onPhaseUpdated = {
                                                        showEditPhaseSheet = false
                                                        // Data will refresh automatically via loadProjectBudgetSummary
                                                    },
                                                    approverProjectViewModel = approverProjectViewModel
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(16.dp))
                                    }
                                }
                                
                                // Add Phase Bottom Sheet
                                if (showAddPhaseSheet) {
                                    AddPhaseBottomSheet(
                                        projectId = projectId,
                                        onDismiss = { showAddPhaseSheet = false },
                                        onPhaseAdded = {
                                            showAddPhaseSheet = false
                                            // Data will refresh automatically via loadProjectBudgetSummary
                                        },
                                        approverProjectViewModel = approverProjectViewModel
                                    )
                                }
                            }
                            
                            // Department Budgets Section - REMOVED per user request
                            // DepartmentBudgetsSection(
                            //     departmentBreakdown = projectBudgetSummary.departmentBreakdown,
                            //     onNavigateToDepartmentDetail = onNavigateToDepartmentDetail,
                            //     projectId = projectId
                            // )
                            
                            // Spacer(modifier = Modifier.height(24.dp))
                            
                            // Department Distribution Section
                            DepartmentDistributionSection(
                                departmentBreakdown = projectBudgetSummary.departmentBreakdown,
                                totalBudget = projectBudgetSummary.totalBudget,
                                onNavigateToReports = { onNavigateToReports(projectId) },
                                scope = scope,
                                drawerState = drawerState
                            )
                            
                            Spacer(modifier = Modifier.height(32.dp))
                        }
                        }
                        
                        // Floating Action Buttons - Left and Right corners
                        // Left FAB - Open Navigation Drawer
                        FloatingActionButton(
                            onClick = { 
                                scope.launch { drawerState.open() }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 16.dp, bottom = 16.dp)
                                .size(56.dp),
                            containerColor = Color(0xFF4285F4),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(28.dp),
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 12.dp
                            )
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                contentDescription = "Open Menu",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        
                        // Right FAB - Project Report
                        FloatingActionButton(
                            onClick = { onNavigateToReports(projectId) },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 16.dp, bottom = 16.dp)
                                .size(56.dp),
                            containerColor = Color(0xFF4285F4),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(28.dp),
                            elevation = FloatingActionButtonDefaults.elevation(
                                defaultElevation = 8.dp,
                                pressedElevation = 12.dp
                            )
                        ) {
                            Icon(
                                Icons.Default.Description,
                                contentDescription = "Project Report",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    
    // Phase Requests Modal
    if (showPhaseRequestsModal) {
        PhaseRequestsModal(
            projectId = projectId,
            onDismiss = { 
                showPhaseRequestsModal = false
                // Refresh count when modal closes
                if (authState.user?.role == UserRole.PRODUCTION_HEAD) {
                    approverProjectViewModel.loadPhaseRequestCount(projectId)
                }
            },
            onRequestClick = { request ->
                // Handle request click - could navigate to request details
                showPhaseRequestsModal = false
            },
            viewModel = approverProjectViewModel,
            authViewModel = authViewModel,
            onRequestProcessed = {
                // Refresh count when request is processed
                if (authState.user?.role == UserRole.PRODUCTION_HEAD) {
                    approverProjectViewModel.loadPhaseRequestCount(projectId)
                }
            }
        )
    }
}

@Composable
private fun ApproverNavigationDrawer(
    projectId: String,
    project: com.deeksha.avr.model.Project?,
    onNavigateToDashboard: () -> Unit,
    onNavigateToPendingApprovals: () -> Unit,
    onNavigateToAddExpense: () -> Unit,
    onNavigateToAnalytics: () -> Unit = {},
    onNavigateToDelegation: () -> Unit = {},
    onNavigateToChat: (String, String) -> Unit = { _, _ -> },
    projectName: String = "Project",
    userRole: String = "APPROVER"
) {
    // Check if project is suspended - disable Add Expense if project is suspended
    val isProjectSuspended = remember(project?.isSuspended) {
        project?.isSuspended == true
    }
    
    // Check if project is locked - disable Add Expense if project is locked
    val isProjectLocked = remember(project?.status) {
        project?.status?.uppercase() == "LOCKED"
    }
    
    // Check if project is IN REVIEW
    val isProjectInReview = remember(project?.status) {
        project?.status?.uppercase() == "IN REVIEW"
    }
    
    // Combined check: disable Add Expense if project is suspended, locked, or IN REVIEW
    val isAddExpenseDisabled = isProjectSuspended || isProjectLocked || isProjectInReview
    // Disable Pending Approvals for suspended or IN REVIEW projects
    val isPendingApprovalsDisabled = isProjectSuspended || isProjectInReview
    // Disable Dashboard and Chats for locked or IN REVIEW projects
    val isDashboardAndChatsDisabled = isProjectLocked || isProjectInReview
    ModalDrawerSheet(
        modifier = Modifier.width(300.dp),
        drawerContainerColor = Color(0xFFFCE4EC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Text(
                text = "TRACURA",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4285F4),
                modifier = Modifier.padding(bottom = 24.dp)
            )
            
            // Menu Items with colorful circular backgrounds
            if (userRole == "PRODUCTION_HEAD") {
                ColorfulDrawerMenuItem(
                    icon = Icons.Default.Person,
                    iconColor = Color.White,
                    backgroundColor = Color(0xFF9C27B0),
                    title = "Delegate",
                    onClick = onNavigateToDelegation
                )
            }
            
            ColorfulDrawerMenuItem(
                icon = Icons.Default.CheckCircle,
                iconColor = if (isDashboardAndChatsDisabled) Color(0xFF999999) else Color.White,
                backgroundColor = if (isDashboardAndChatsDisabled) Color(0xFFCCCCCC) else Color(0xFF4285F4),
                title = "Dashboard",
                onClick = { if (!isDashboardAndChatsDisabled) onNavigateToDashboard() },
                enabled = !isDashboardAndChatsDisabled
            )
            
            ColorfulDrawerMenuItem(
                icon = Icons.Default.Notifications,
                iconColor = if (isPendingApprovalsDisabled) Color(0xFF999999) else Color.White,
                backgroundColor = if (isPendingApprovalsDisabled) Color(0xFFCCCCCC) else Color(0xFFFF9800),
                title = "Pending Approvals",
                onClick = { if (!isPendingApprovalsDisabled) onNavigateToPendingApprovals() },
                enabled = !isPendingApprovalsDisabled
            )
            
            ColorfulDrawerMenuItem(
                icon = Icons.Default.Add,
                iconColor = if (isAddExpenseDisabled) Color(0xFF999999) else Color.White,
                backgroundColor = if (isAddExpenseDisabled) Color(0xFFCCCCCC) else Color(0xFF4CAF50),
                title = "Add Expenses",
                onClick = { if (!isAddExpenseDisabled) onNavigateToAddExpense() },
                enabled = !isAddExpenseDisabled
            )
            
            // Analytics - Only show for Production Head users
            if (userRole == "PRODUCTION_HEAD") {
                ColorfulDrawerMenuItem(
                    icon = Icons.Default.CheckCircle,
                    iconColor = Color.White,
                    backgroundColor = Color(0xFF9C27B0),
                    title = "Analytics",
                    onClick = onNavigateToAnalytics
                )
            }
            
            ColorfulDrawerMenuItem(
                icon = Icons.Default.Person,
                iconColor = if (isDashboardAndChatsDisabled) Color(0xFF999999) else Color.White,
                backgroundColor = if (isDashboardAndChatsDisabled) Color(0xFFCCCCCC) else Color(0xFF00BCD4),
                title = "Chats",
                onClick = { if (!isDashboardAndChatsDisabled) onNavigateToChat(projectId, projectName) },
                enabled = !isDashboardAndChatsDisabled
            )
        }
    }
}

@Composable
private fun ColorfulDrawerMenuItem(
    icon: ImageVector,
    iconColor: Color,
    backgroundColor: Color,
    title: String,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { if (enabled) onClick() }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(backgroundColor, RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) Color.Black else Color(0xFF999999)
        )
    }
}

@Composable
private fun DrawerMenuItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Color.Gray,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 16.sp,
            color = Color.Black
        )
    }
}

@Composable
private fun DepartmentCard(
    department: DepartmentBudgetBreakdown,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .height(120.dp)
            .clickable { onClick() }, // Fixed height, reduced width via modifier
        colors = CardDefaults.cardColors(
            containerColor = getAttractiveDepartmentColor(department.department)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            TruncatedTextWithPopup(
                text = FormatUtils.getDepartmentDisplayName(department.department),
                maxLength = 10,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            
            Column {
                Text(
                    text = "Total: ${FormatUtils.formatCurrency(department.budgetAllocated)}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Spent: ${FormatUtils.formatCurrency(department.spent)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White
                )
                
                Text(
                    text = "Remaining: ${FormatUtils.formatCurrency(department.remaining)}",
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun LegendItem(
    color: Color,
    department: String,
    amount: Double
) {
    Row(
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            TruncatedTextWithPopup(
                text = FormatUtils.getDepartmentDisplayName(department),
                maxLength = 10,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = FormatUtils.formatCurrency(amount),
                fontSize = 10.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun PieChart(
    data: List<DepartmentBudgetBreakdown>,
    modifier: Modifier = Modifier
) {
    val total = data.sumOf { it.spent }
    
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (total > 0) {
                drawPieChart(data, total)
            } else {
                // Draw empty circle
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.3f),
                    radius = size.minDimension / 2
                )
            }
        }
        
        // Show "No Data" text when there are no expenses
        if (total == 0.0) {
            Text(
                text = "No Data",
                fontSize = 12.sp,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

private fun DrawScope.drawPieChart(data: List<DepartmentBudgetBreakdown>, total: Double) {
    var startAngle = -90f
    val radius = size.minDimension / 2
    
    data.forEachIndexed { index, department ->
        val sweepAngle = ((department.spent / total) * 360).toFloat()
        if (sweepAngle > 0) {
            drawArc(
                color = getDepartmentColor(department.department),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true
            )
            startAngle += sweepAngle
        }
    }
    
    // Draw inner circle to make it a donut chart
    drawCircle(
        color = Color.White,
        radius = radius * 0.6f
    )
}

// Dynamic color assignment for categories
private fun getCategoryColor(categoryName: String): Color {
    val colors = listOf(
        Color(0xFF4285F4), // Blue
        Color(0xFF4CAF50), // Green
        Color(0xFFFF9800), // Orange
        Color(0xFF9C27B0), // Purple
        Color(0xFFFF5722), // Red-Orange
        Color(0xFF607D8B), // Blue-Grey
        Color(0xFF795548), // Brown
        Color(0xFF3F51B5), // Indigo
        Color(0xFF009688), // Teal
        Color(0xFFE91E63)  // Pink
    )
    
    // Use category name hash to consistently assign the same color to the same category
    val colorIndex = kotlin.math.abs(categoryName.hashCode()) % colors.size
    return colors[colorIndex]
}

// More attractive gradient-like colors for category cards
private fun getAttractiveCategoryColor(categoryName: String): Color {
    val attractiveColors = listOf(
        Color(0xFF6366F1), // Modern Indigo
        Color(0xFF10B981), // Emerald Green
        Color(0xFFF59E0B), // Amber
        Color(0xFFEF4444), // Red
        Color(0xFF8B5CF6), // Violet
        Color(0xFF06B6D4), // Cyan
        Color(0xFFEC4899), // Pink
        Color(0xFF84CC16), // Lime
        Color(0xFFF97316), // Orange
        Color(0xFF3B82F6), // Blue
        Color(0xFF14B8A6), // Teal
        Color(0xFFA855F7)  // Purple
    )
    
    // Use category name hash to consistently assign the same color to the same category
    val colorIndex = kotlin.math.abs(categoryName.hashCode()) % attractiveColors.size
    return attractiveColors[colorIndex]
}

// Dynamic color assignment for departments with distinct colors
private fun getDepartmentColor(departmentName: String): Color {
    return when (departmentName.lowercase()) {
        "food" -> Color(0xFF2196F3) // Blue
        "marketing" -> Color(0xFFE91E63) // Pink/Magenta
        "art" -> Color(0xFFFF9800) // Orange  
        "location" -> Color(0xFF9C27B0) // Purple
        "production" -> Color(0xFF4CAF50) // Green
        "technology" -> Color(0xFF00BCD4) // Cyan
        "logistics" -> Color(0xFFFF5722) // Red-Orange
        "finance" -> Color(0xFF8BC34A) // Light Green
        "hr" -> Color(0xFF3F51B5) // Indigo
        "legal" -> Color(0xFFFFEB3B) // Yellow
        else -> {
            // Fallback to hash-based assignment for any other departments
    val colors = listOf(
                Color(0xFF2196F3), Color(0xFFE91E63), Color(0xFFFF9800), 
                Color(0xFF9C27B0), Color(0xFF4CAF50), Color(0xFF00BCD4),
                Color(0xFFFF5722), Color(0xFF8BC34A), Color(0xFF3F51B5), Color(0xFFFFEB3B)
            )
    val colorIndex = kotlin.math.abs(departmentName.hashCode()) % colors.size
            colors[colorIndex]
        }
    }
}

// More attractive gradient-like colors for department cards
private fun getAttractiveDepartmentColor(departmentName: String): Color {
    val attractiveColors = listOf(
        Color(0xFF6366F1), // Modern Indigo
        Color(0xFF10B981), // Emerald Green
        Color(0xFFF59E0B), // Amber
        Color(0xFFEF4444), // Red
        Color(0xFF8B5CF6), // Violet
        Color(0xFF06B6D4), // Cyan
        Color(0xFFEC4899), // Pink
        Color(0xFF84CC16), // Lime
        Color(0xFFF97316), // Orange
        Color(0xFF3B82F6), // Blue
        Color(0xFF14B8A6), // Teal
        Color(0xFFA855F7)  // Purple
    )
    
    // Use department name hash to consistently assign the same color to the same department
    val colorIndex = kotlin.math.abs(departmentName.hashCode()) % attractiveColors.size
    return attractiveColors[colorIndex]
}

@Composable
private fun ProjectOverviewSection(
    projectBudgetSummary: ProjectBudgetSummary,
    temporaryApproverUser: User?,
    isLoadingTemporaryApprover: Boolean,
    currentTemporaryApprover: TemporaryApprover?,
    phaseBreakdowns: List<PhaseBreakdown> = emptyList(),
    projectId: String,
    approverProjectViewModel: ApproverProjectViewModel
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Project Overview",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Project Details",
                fontSize = 14.sp,
                color = Color(0xFF1976D2),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    // Project Dates Card - Planned, Handover, Maintenance
    val project = projectBudgetSummary.project
    val allPhases = approverProjectViewModel.allPhases.collectAsState().value
    
    // Load approver user details
    val authViewModel: AuthViewModel = hiltViewModel()
    var approverUser by remember { mutableStateOf<com.deeksha.avr.model.User?>(null) }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(project?.managerId, project?.managerIds) {
        val managerId = project?.managerId ?: project?.managerIds?.firstOrNull()
        if (managerId != null && managerId.isNotEmpty()) {
            scope.launch {
                try {
                    approverUser = authViewModel.getUserByPhoneNumber(managerId)
                } catch (e: Exception) {
                    Log.e("ProjectOverviewSection", "Error loading approver: ${e.message}")
                }
            }
        } else {
            approverUser = null
        }
    }
    
    // Calculate dates
    val plannedDate = project?.startDate
    // Prioritize project's handoverDate (manually set in backend), fall back to last phase's end date
    val handoverDate = remember(project?.id, project?.handoverDate, allPhases) {
        // First check if project has a manually set handoverDate
        if (!project?.handoverDate.isNullOrBlank()) {
            project?.handoverDate
        } else {
            // Fall back to last created phase's end date
            allPhases
                .sortedByDescending { it.createdAt } // Last created phase
                .firstOrNull()
                ?.endDate
        }
    }
    // Prioritize project's maintenanceDate (manually set in backend), otherwise calculate from handoverDate
    val maintenanceDate = remember(project?.id, project?.maintenanceDate, handoverDate) {
        // First check if project has a manually set maintenanceDate
        if (!project?.maintenanceDate.isNullOrBlank()) {
            project?.maintenanceDate
        } else if (handoverDate != null) {
            // Fall back to calculating from handoverDate (add 30 days)
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                val handoverDateObj = dateFormatter.parse(handoverDate)
                if (handoverDateObj != null) {
                    val calendar = java.util.Calendar.getInstance()
                    calendar.time = handoverDateObj
                    calendar.add(java.util.Calendar.DAY_OF_MONTH, 30) // Add 30 days
                    dateFormatter.format(calendar.time)
                } else null
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }
    
    
    if (plannedDate != null || handoverDate != null || maintenanceDate != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Planned Date
                if (plannedDate != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Planned",
                                tint = Color(0xFF4285F4),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Planned:",
                                fontSize = 15.sp,
                                color = Color(0xFF666666),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = plannedDate,
                            fontSize = 15.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                
                // Handover Date
                if (handoverDate != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Handover",
                                tint = Color(0xFF4285F4),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Handover:",
                                fontSize = 15.sp,
                                color = Color(0xFF666666),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = handoverDate,
                            fontSize = 15.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                
                // Maintenance Date
                if (maintenanceDate != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Maintenance",
                                tint = Color(0xFFFF9800),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Maintenance:",
                                fontSize = 15.sp,
                                color = Color(0xFF666666),
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = maintenanceDate,
                            fontSize = 15.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                
                // Approver name and phone number
                if (approverUser != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Approver",
                            tint = Color(0xFF666666),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${approverUser?.name ?: ""} • ${approverUser?.phone ?: ""}",
                            fontSize = 15.sp,
                            color = Color(0xFF666666),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
    }
    
    // Dynamic Overview Cards in 2x2 Grid
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Temp Approver Card
        if (currentTemporaryApprover != null || temporaryApproverUser != null) {
            // Show temp approver details when assigned
            DynamicOverviewCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Default.Person,
                iconColor = Color(0xFFFF9800),
                value = temporaryApproverUser?.name ?: "N/A",
                label = "Temp Approver",
                subtitle = if (currentTemporaryApprover?.expiringDate != null) {
                    "Until: ${FormatUtils.formatDate(currentTemporaryApprover.expiringDate)}"
                } else if (temporaryApproverUser != null) {
                    "Ongoing"
                } else null
            )
        } else {
            // Show ACTIVE status card when no temp approver assigned
            Card(
                modifier = Modifier
                    .weight(1f)
                    .height(110.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Check if planned start date has passed
                    val project = projectBudgetSummary.project
                    val hasPlannedStartDatePassed = remember(project?.startDate) {
                        if (project?.startDate.isNullOrBlank()) {
                            false
                        } else {
                            try {
                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                val plannedStartDate = dateFormatter.parse(project?.startDate)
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
                    
                    // Check maintenance date to determine badge status
                    android.util.Log.d("ApproverDashboard", "🔍 StatusCard - Project: ${project?.name}, Status: ${project?.status}, MaintenanceDate: ${project?.maintenanceDate}, StartDate: ${project?.startDate}, HandoverDate: ${project?.handoverDate}")
                    
                    // If project is IN REVIEW, always show IN REVIEW regardless of dates
                    val isProjectInReview = project?.status == "IN REVIEW"
                    
                    val maintenanceStatus = remember(project?.maintenanceDate, project?.handoverDate, project?.status) {
                        // If project is IN REVIEW, don't check maintenance dates
                        if (isProjectInReview) {
                            android.util.Log.d("ApproverDashboard", "✅ StatusCard - Project is IN REVIEW, skipping maintenance check")
                            return@remember null
                        }
                        
                        android.util.Log.d("ApproverDashboard", "🔍 StatusCard - Remember block triggered, maintenanceDate: ${project?.maintenanceDate}, handoverDate: ${project?.handoverDate}")
                        
                        // Check if both handover and maintenance dates are set
                        if (project?.handoverDate.isNullOrBlank() || project?.maintenanceDate.isNullOrBlank()) {
                            android.util.Log.d("ApproverDashboard", "❌ StatusCard - Maintenance check: Missing dates (handoverDate: ${project?.handoverDate}, maintenanceDate: ${project?.maintenanceDate})")
                            null // Missing dates, use project status
                        } else {
                            try {
                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                dateFormatter.isLenient = false
                                val handoverDate = dateFormatter.parse(project?.handoverDate)
                                val maintenanceDate = dateFormatter.parse(project?.maintenanceDate)
                                
                                android.util.Log.d("ApproverDashboard", "StatusCard Maintenance check - handoverDate: ${project?.handoverDate}, maintenanceDate: ${project?.maintenanceDate}")
                                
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
                                    
                                    android.util.Log.d("ApproverDashboard", "StatusCard Maintenance check - Today: ${dateFormatter.format(today)}, HandoverDate: ${dateFormatter.format(handoverDateAtMidnight)}, MaintenanceDate: ${dateFormatter.format(maintenanceDateAtMidnight)}")
                                    android.util.Log.d("ApproverDashboard", "StatusCard Maintenance check - IsHandoverDatePassed: $isHandoverDatePassed, IsMaintenanceDatePassed: $isMaintenanceDatePassed, DaysSinceMaintenance: $daysSinceMaintenance")
                                    
                                    // Show MAINTENANCE only if handover date has passed AND maintenance date hasn't passed
                                    if (isHandoverDatePassed && !isMaintenanceDatePassed) {
                                        android.util.Log.d("ApproverDashboard", "✅ StatusCard Showing MAINTENANCE (handover passed, maintenance not passed)")
                                        "MAINTENANCE"
                                    } else if (isMaintenanceDatePassed && daysSinceMaintenance >= 30) {
                                        // If 30 days have passed since maintenance date, show ARCHIVED
                                        android.util.Log.d("ApproverDashboard", "✅ StatusCard Showing ARCHIVED (30+ days since maintenance date)")
                                        "ARCHIVED"
                                    } else if (isMaintenanceDatePassed) {
                                        // Maintenance date has passed but less than 30 days, show COMPLETED
                                        android.util.Log.d("ApproverDashboard", "✅ StatusCard Showing COMPLETED (maintenance date has passed, less than 30 days)")
                                        "COMPLETED"
                                    } else {
                                        android.util.Log.d("ApproverDashboard", "✅ StatusCard Not in maintenance period (handover not passed yet)")
                                        null // Use project status
                                    }
                                } else {
                                    android.util.Log.d("ApproverDashboard", "StatusCard Maintenance check: Failed to parse dates")
                                    null
                                }
                            } catch (e: Exception) {
                                android.util.Log.e("ApproverDashboard", "StatusCard Maintenance check error: ${e.message}", e)
                                null
                            }
                        }
                    }
                    
                    // Check suspension status from backend
                    val suspensionStatus = remember(project?.isSuspended, project?.suspensionDate) {
                        if (project?.isSuspended == true && !project?.suspensionDate.isNullOrBlank()) {
                            try {
                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                dateFormatter.isLenient = false
                                val suspensionDate = dateFormatter.parse(project?.suspensionDate)
                                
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
                    
                    // Status circle indicator (green for ACTIVE, orange for DRAFT, red-orange for SUSPENDED, purple for LOCKED/IN REVIEW, red for REVIEW REJECTED, amber for MAINTENANCE, gray for COMPLETED)
                    val status = project?.status ?: "ACTIVE"
                    // Priority: IN REVIEW (always show) > Suspension > Maintenance > Project Status
                    val displayStatus = if (status == "IN REVIEW") {
                        "IN REVIEW"
                    } else {
                        suspensionStatus ?: maintenanceStatus ?: status
                    }
                    val isDraft = displayStatus == "DRAFT"
                    val isLocked = displayStatus == "LOCKED"
                    val isInReview = displayStatus == "IN REVIEW"
                    val isReviewRejected = displayStatus == "REVIEW REJECTED"
                    val isCompleted = displayStatus == "COMPLETED"
                    val isArchived = displayStatus == "ARCHIVED"
                    // Check if project is suspended (check both displayStatus and project.status)
                    val isSuspended = displayStatus == "SUSPENDED" || project?.status == "SUSPENDED"
                    // Maintenance: maintenance date is set and hasn't passed yet
                    val isMaintenance = displayStatus == "MAINTENANCE"
                    
                    // Check if it's standby (suspended without reason and without suspension date - no active phases)
                    // Standby = project is SUSPENDED but has no suspensionDate and no suspensionReason (auto-suspended due to no active phases)
                    val isStandby = isSuspended && 
                                   (project?.suspensionDate.isNullOrBlank()) && 
                                   (project?.suspensionReason.isNullOrBlank())
                    
                    // Transform display status text - show "DECLINED" instead of "REVIEW REJECTED", "STANDBY" instead of "SUSPENDED" when no reason
                    val displayStatusText = when {
                        displayStatus == "REVIEW REJECTED" -> "DECLINED"
                        isStandby -> "STANDBY"
                        else -> displayStatus
                    }
                    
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
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(
                                statusColor,
                                CircleShape
                            )
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // Status text - matching other cards' main value size
                    // Show Eye icon beside IN REVIEW status
                    // Use smaller font for IN REVIEW and MAINTENANCE (longer text)
                    if (isInReview) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Visibility,
                                contentDescription = "In Review",
                                tint = Color(0xFF9C27B0), // Purple color
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = displayStatusText,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else if (isMaintenance) {
                        Text(
                            text = displayStatusText,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = displayStatusText,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Project Status text - matching other cards' label size
                    Text(
                        text = "Project Status",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            }
        }
        
        // Total Budget Card  
        DynamicOverviewCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Home,
            iconColor = Color(0xFFFF9800),
            value = FormatUtils.formatCurrencyWithoutDecimals(projectBudgetSummary.totalBudget),
            label = "Total Budget",
            subtitle = "Remaining: ${FormatUtils.formatCurrencyWithoutDecimals(projectBudgetSummary.totalRemaining)}",
            subtitleColor = Color(0xFF66BB6A)
        )
    }
    
    Spacer(modifier = Modifier.height(12.dp))
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        
        // Team Members Card - Dynamic count
        var showTeamMembersDialog by remember { mutableStateOf(false) }
        var showAddTeamMemberSheet by remember { mutableStateOf(false) }
        var selectedUser by remember { mutableStateOf<User?>(null) }
        var showUserExpensesSheet by remember { mutableStateOf(false) }
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        var activeTeamMembersCount by remember { mutableStateOf(0) }
        var teamMembersList by remember { mutableStateOf<List<User>>(emptyList()) }
        var isLoadingTeamMembers by remember { mutableStateOf(false) }
        
        // Load available users and approvers for adding team members
        var availableUsers by remember { mutableStateOf<List<User>>(emptyList()) }
        var availableApprovers by remember { mutableStateOf<List<User>>(emptyList()) }
        
        LaunchedEffect(showAddTeamMemberSheet) {
            if (showAddTeamMemberSheet) {
                try {
                    // Get current user's customer ID
                    val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                    val currentCustomerId = firebaseUser?.uid
                    
                    if (currentCustomerId != null) {
                        val authRepository = com.deeksha.avr.repository.AuthRepository(com.google.firebase.firestore.FirebaseFirestore.getInstance())
                        val allUsers = authRepository.getAllUsers()
                        
                        // Filter users by current customer ID (check both customerId and ownerID mapping)
                        val customerUsers = allUsers.filter { user ->
                            user.customerId == currentCustomerId || (user.customerId == null && user.uid == currentCustomerId)
                        }
                        
                        // Filter active users ONLY (no approvers should be shown)
                        val regularUsers = customerUsers.filter { 
                            it.role == com.deeksha.avr.model.UserRole.USER && (it.isActive == true || it.isActive) 
                        }
                        
                        availableUsers = regularUsers
                        availableApprovers = emptyList() // No approvers should be shown
                    }
                } catch (e: Exception) {
                    Log.e("ApproverProjectDashboard", "Error loading users: ${e.message}")
                }
            }
        }
        
        // Load team members when dialog opens
        LaunchedEffect(showTeamMembersDialog, projectBudgetSummary.project?.teamMembers) {
            if (showTeamMembersDialog) {
                isLoadingTeamMembers = true
                val phoneNumbers = projectBudgetSummary.project?.teamMembers ?: emptyList()
                val members = mutableListOf<User>()
                
                phoneNumbers.forEach { phoneNumber ->
                    try {
                        val user = authViewModel.getUserByPhoneNumber(phoneNumber)
                        if (user != null && user.isActive) {
                            members.add(user)
                        }
                    } catch (e: Exception) {
                        // Ignore errors
                    }
                }
                
                teamMembersList = members
                activeTeamMembersCount = members.size
                isLoadingTeamMembers = false
            }
        }
        
        // Update active team members count when team members change
        LaunchedEffect(projectBudgetSummary.project?.teamMembers) {
            activeTeamMembersCount = 0
            val phoneNumbers = projectBudgetSummary.project?.teamMembers ?: emptyList()
            
            phoneNumbers.forEach { phoneNumber ->
                try {
                    val user = authViewModel.getUserByPhoneNumber(phoneNumber)
                    if (user != null && user.isActive) {
                        activeTeamMembersCount++
                    }
                } catch (e: Exception) {
                    // Ignore errors
                }
            }
        }
        
        Card(
            modifier = Modifier
                .weight(1f)
                .height(110.dp)
                .clickable { showTeamMembersDialog = true },
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Navigation arrow in top-right - improved styling
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "View Team Members",
                    tint = Color(0xFF9E9E9E),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(20.dp)
                )
                
                Column(
modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Icon at the top - improved styling
                    Icon(
                        imageVector = Icons.Default.Group,
                        contentDescription = "Team Members",
                        tint = Color(0xFF4285F4),
                        modifier = Modifier.size(28.dp)
                    )
                    
                    // Bottom section - Number and Label
                    Column {
                        // Number
                        Text(
                            text = activeTeamMembersCount.toString(),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        
                        // Label
                        Text(
                            text = "Team Members",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        
        // Team Members Dialog
        if (showTeamMembersDialog) {
            ViewAllTeamMembersSheet(
                teamMembers = teamMembersList,
                onDismiss = { showTeamMembersDialog = false },
                onDeleteMember = { phone ->
                    // Check if current user is Production Head
                    // Get current auth state value from viewModel
                    val currentUserRole = authViewModel.authState.value.user?.role
                    if (currentUserRole == UserRole.PRODUCTION_HEAD) {
                        // Production Head can delete members - handle deletion
                        coroutineScope.launch {
                            try {
                                // Get current project
                                val project = projectBudgetSummary.project ?: return@launch
                                
                                // Get current team members
                                val currentTeamMembers = project.teamMembers.toMutableList()
                                
                                // Remove member if present
                                if (currentTeamMembers.contains(phone)) {
                                    currentTeamMembers.remove(phone)
                                    
                                    // Update project using ProjectRepository
                                    val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                    val tempApproverRepo = com.deeksha.avr.repository.TemporaryApproverRepository(firestore, dagger.Lazy { throw IllegalStateException("Not needed") })
                                    val authRepo = com.deeksha.avr.repository.AuthRepository(firestore)
                                    val projectRepo = com.deeksha.avr.repository.ProjectRepository(firestore, tempApproverRepo, authRepo)
                                    
                                    // Find customer ID for project
                                    val customerId = projectRepo.findCustomerIdForProject(projectId)
                                    if (customerId != null) {
                                        val projectRef = firestore.collection("customers")
                                            .document(customerId)
                                            .collection("projects")
                                            .document(projectId)
                                        
                                        projectRef.update("teamMembers", currentTeamMembers).await()
                                        
                                        // Reload project data
                                        approverProjectViewModel.loadProjectBudgetSummary(projectId)
                                        
                                        // Refresh team members list
                                        val phoneNumbers = projectBudgetSummary.project?.teamMembers ?: emptyList()
                                        val members = mutableListOf<User>()
                                        
                                        phoneNumbers.forEach { phoneNumber ->
                                            try {
                                                val user = authViewModel.getUserByPhoneNumber(phoneNumber)
                                                if (user != null && user.isActive) {
                                                    members.add(user)
                                                }
                                            } catch (e: Exception) {
                                                // Ignore errors
                                            }
                                        }
                                        
                                        teamMembersList = members
                                        activeTeamMembersCount = members.size
                                    }
                                }
                            } catch (e: Exception) {
                                Log.e("ApproverProjectDashboard", "Error deleting team member: ${e.message}")
                                android.widget.Toast.makeText(
                                    context,
                                    "Error deleting team member: ${e.message}",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    } else {
                        // For non-Production Head users, show message
                        android.widget.Toast.makeText(
                            context,
                            "Only Production Head can manage team members",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onAddMember = {
                    // Show Add Team Member sheet
                    showTeamMembersDialog = false
                    showAddTeamMemberSheet = true
                },
                onRefresh = {
                    // Refresh team members list
                    coroutineScope.launch {
                        val phoneNumbers = projectBudgetSummary.project?.teamMembers ?: emptyList()
                        val members = mutableListOf<User>()
                        
                        phoneNumbers.forEach { phoneNumber ->
                            try {
                                val user = authViewModel.getUserByPhoneNumber(phoneNumber)
                                if (user != null && user.isActive) {
                                    members.add(user)
                                }
                            } catch (e: Exception) {
                                // Ignore errors
                            }
                        }
                        
                        teamMembersList = members
                        activeTeamMembersCount = members.size
                    }
                }
            )
        }
        
        // Add Team Member Sheet
        if (showAddTeamMemberSheet && projectBudgetSummary.project != null) {
            val currentTeamMemberPhones = projectBudgetSummary.project?.teamMembers?.toSet() ?: emptySet()
            val managerPhone = projectBudgetSummary.project?.managerId ?: ""
            
            // Filter out already selected team members and current project manager
            val unselectedUsers = availableUsers.filter { 
                it.phone !in currentTeamMemberPhones && it.phone != managerPhone 
            }
            val unselectedApprovers = availableApprovers.filter { 
                it.phone !in currentTeamMemberPhones && it.phone != managerPhone 
            }
            
            AddTeamMemberSheet(
                availableUsers = unselectedUsers,
                availableApprovers = unselectedApprovers,
                onDismiss = { showAddTeamMemberSheet = false },
                onAddMember = { phone ->
                    coroutineScope.launch {
                        try {
                            // Get current project
                            val project = projectBudgetSummary.project ?: return@launch
                            
                            // Get current team members
                            val currentTeamMembers = project.teamMembers.toMutableList()
                            
                            // Add new member if not already present
                            if (!currentTeamMembers.contains(phone)) {
                                currentTeamMembers.add(phone)
                                
                                // Update project using ProjectRepository
                                val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                                val tempApproverRepo = com.deeksha.avr.repository.TemporaryApproverRepository(firestore, dagger.Lazy { throw IllegalStateException("Not needed") })
                                val authRepo = com.deeksha.avr.repository.AuthRepository(firestore)
                                val projectRepo = com.deeksha.avr.repository.ProjectRepository(firestore, tempApproverRepo, authRepo)
                                
                                // Find customer ID for project
                                val customerId = projectRepo.findCustomerIdForProject(projectId)
                                if (customerId != null) {
                                    val projectRef = firestore.collection("customers")
                                        .document(customerId)
                                        .collection("projects")
                                        .document(projectId)
                                    
                                    projectRef.update("teamMembers", currentTeamMembers).await()
                                    
                                    // Reload project data
                                    approverProjectViewModel.loadProjectBudgetSummary(projectId)
                                    
                                    // Close the add member sheet
                                    showAddTeamMemberSheet = false
                                    
                                    // Show success message
                                    android.widget.Toast.makeText(
                                        context,
                                        "Team member added successfully",
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("ApproverProjectDashboard", "Error adding team member: ${e.message}")
                            android.widget.Toast.makeText(
                                context,
                                "Error adding team member: ${e.message}",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            )
        }
        
        // User Expenses Bottom Sheet
        selectedUser?.let { user ->
            if (showUserExpensesSheet) {
                UserExpensesBottomSheet(
                    user = user,
                    projectId = projectBudgetSummary.project?.id ?: "",
                    onDismiss = {
                        showUserExpensesSheet = false
                        selectedUser = null
                    }
                )
            }
        }
        
        // Phases Card - Dynamic count (showing number of phases)
        Card(
            modifier = Modifier
                .weight(1f)
                .height(110.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Icon at the top - improved styling
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = "Phases",
                    tint = Color(0xFF9C27B0),
                    modifier = Modifier.size(28.dp)
                )
                
                // Bottom section - Number and Label
                Column {
                    // Number - showing phases count
                    Text(
                        text = phaseBreakdowns.size.toString(),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    // Label
                    Text(
                        text = "Phases",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DynamicOverviewCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconColor: Color,
    value: String,
    label: String,
    subtitle: String?,
    onClick: (() -> Unit)? = null,
    subtitleColor: Color = Color.Gray
) {
    Card(
        modifier = modifier
            .height(110.dp)
            .clickable(enabled = onClick != null) { onClick?.invoke() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center
        ) {
            // Main amount at the top
            TruncatedTextWithPopup(
                text = value,
                maxLength = 10,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Label in the middle
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
                color = Color.Gray,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            
            // Remaining amount at the bottom
            if (subtitle != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun OverviewCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String,
    bottomText: String?
) {
    Card(
        modifier = modifier.height(100.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            iconColor.copy(alpha = 0.15f),
                            RoundedCornerShape(6.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color.Gray
                )
            }
            
            Column {
                Text(
                    text = subtitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                if (bottomText != null) {
                    Text(
                        text = bottomText,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}

@Composable
private fun DepartmentBudgetsSection(
    departmentBreakdown: List<DepartmentBudgetBreakdown>,
    onNavigateToDepartmentDetail: (String, String) -> Unit,
    projectId: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Department Budgets",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0E0E0)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = "Across All Projects",
                fontSize = 14.sp,
                color = Color(0xFF757575),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    // Filter out "Others" from regular departments - "Others" should only appear in PhaseBudgetsSection
    val departmentsWithBudgets = departmentBreakdown.filter { 
        it.budgetAllocated > 0 && it.department != "Others" 
    }
    
    if (departmentsWithBudgets.isNotEmpty()) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Show regular departments only
            items(departmentsWithBudgets) { department ->
                DepartmentBudgetCard(
                    department = department,
                    onClick = { onNavigateToDepartmentDetail(projectId, department.department) }
                )
            }
        }
    } else {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "No department budgets allocated",
                    fontSize = 16.sp,
                    color = Color.Gray,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PhaseBudgetsSection(
    title: String,
    departments: List<DepartmentBudgetBreakdown>,
    onNavigateToDepartmentDetail: (String) -> Unit,
    onAddDepartment: (DepartmentDraft) -> Unit,
    showAddButton: Boolean = true,
    verticalList: Boolean = false,
    startDate: String? = null,
    endDate: String? = null,
    isOngoing: Boolean = false,
    phaseId: String,
    isActive: Boolean = true,
    onToggleActive: (Boolean) -> Unit = {},
    userRole: UserRole? = null,
    projectId: String = "",
    expenseRepository: ExpenseRepository? = null,
    showEditButton: Boolean = false,
    onEditClick: () -> Unit = {},
    showDaysRemaining: Boolean = true,
    approverProjectViewModel: ApproverProjectViewModel? = null,
    plannedStartDate: String? = null // Project's planned start date
) {
    val context = LocalContext.current
    var showAddDeptSheet by remember { mutableStateOf(false) }
    var newDeptName by remember { mutableStateOf("") }
    var newDeptContractorMode by remember { mutableStateOf(ContractorMode.LABOUR_ONLY) }
    var newDeptLineItems by remember { mutableStateOf(mutableListOf<LineItem>()) }
    
    // Dialog states for Start Phase and Complete Phase
    var showStartPhaseDialog by remember { mutableStateOf(false) }
    var showCompletePhaseDialog by remember { mutableStateOf(false) }
    var phaseIdForDialog by remember { mutableStateOf("") }
    
    // Get today's date formatted
    val dateFormatter = remember { java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()) }
    val todayFormatted = remember {
        val calendar = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        dateFormatter.format(calendar.time)
    }
    
    // Check if phase has an approved override request
    var hasApprovedRequest by remember { mutableStateOf(false) }
    
    LaunchedEffect(phaseId, projectId) {
        if (projectId.isNotEmpty() && phaseId.isNotEmpty() && approverProjectViewModel != null) {
            try {
                hasApprovedRequest = approverProjectViewModel.hasApprovedPhaseRequest(projectId, phaseId)
                android.util.Log.d("PhaseBudgetsSection", "Phase $phaseId has approved request: $hasApprovedRequest")
            } catch (e: Exception) {
                android.util.Log.e("PhaseBudgetsSection", "Error checking approved request: ${e.message}")
                hasApprovedRequest = false
            }
        }
    }
    
    // Calculate total budget for this phase
    val totalPhaseBudget = departments.sumOf { it.budgetAllocated }
    
    // Get expenses for this phase to calculate "Others" spent
    val phaseExpenses = if (approverProjectViewModel != null && projectId.isNotEmpty() && phaseId.isNotEmpty()) {
        approverProjectViewModel.projectExpenses.collectAsState().value
    } else {
        emptyList()
    }
    
    // Get phase data to find anonymous departments for this specific phase
    val allPhases = if (approverProjectViewModel != null) {
        approverProjectViewModel.allPhases.collectAsState().value
    } else {
        emptyList()
    }
    
    // Get the current phase to find its anonymous departments
    val currentPhase = allPhases.firstOrNull { it.id == phaseId }
    val phaseAnonymousDepartments = remember(currentPhase) {
        currentPhase?.isanonymous?.filter { it.value == true }?.keys?.toList() ?: emptyList()
    }
    
    // Calculate expenses from anonymous departments for this phase only
    val othersExpenses = remember(phaseExpenses, phaseAnonymousDepartments, phaseId) {
        phaseExpenses.filter { expense ->
            expense.phaseId == phaseId &&
            phaseAnonymousDepartments.any { anonymousDept ->
                expense.department.trim().equals(anonymousDept.trim(), ignoreCase = true)
            }
        }
    }
    
    // Calculate total spent from only APPROVED expenses (for "Others" spent)
    val othersSpent = othersExpenses
        .filter { it.status == ExpenseStatus.APPROVED }
        .sumOf { it.amount }
    
    // Calculate approved amount as sum of all spent amounts from departments in this phase
    // This includes regular departments' spent + othersSpent
    val phaseExpensesTotal = remember(departments, othersSpent) {
        val departmentsSpent = departments.sumOf { it.spent }
        departmentsSpent + othersSpent
    }
    
    val remainingAmount = totalPhaseBudget - phaseExpensesTotal
    
    // Check if phase should be in completed state
    // Phase is completed if:
    // 1. isEnabled is false (manually completed via "Complete Phase" action), OR
    // 2. today >= end date (end date is today or has passed)
    // Include allPhases in remember key to ensure recalculation when phases are updated
    // Use currentPhase?.endDate instead of endDate prop to get the latest value from allPhases
    val isPhaseCompleted = remember(allPhases, currentPhase?.isEnabled, currentPhase?.endDate) {
        // First check if phase is disabled (manually completed)
        if (currentPhase?.isEnabled == false) {
            return@remember true
        }
        
        // Then check if end date has passed - use currentPhase?.endDate to get latest value
        val phaseEndDate = currentPhase?.endDate ?: endDate
        if (phaseEndDate.isNullOrBlank()) {
            false // No end date means not completed
        } else {
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                val endDateObj = dateFormatter.parse(phaseEndDate)
                val today = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.time
                
                // Phase is completed if today >= end date (today equals or after end date)
                // This handles the case where "Complete Phase" sets end date to today
                // Compare using timeInMillis since both dates are normalized to midnight
                endDateObj != null && today.time >= endDateObj.time
            } catch (e: Exception) {
                android.util.Log.e("PhaseBudgetsSection", "Error parsing end date: ${e.message}")
                false
            }
        }
    }
    
    // Toggle should be disabled if phase is completed (today > end date)
    val isToggleEnabled = !isPhaseCompleted
    
    // Check if phase start date is in the future (greater than current date)
    // Show three dots menu with "Start Now" option if phase start date is in the future
    val showStartNowOption = remember(startDate) {
        if (startDate == null) {
            false
        } else {
            try {
                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                val phaseStartDateObj = dateFormatter.parse(startDate)
                val today = java.util.Calendar.getInstance().apply {
                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                    set(java.util.Calendar.MINUTE, 0)
                    set(java.util.Calendar.SECOND, 0)
                    set(java.util.Calendar.MILLISECOND, 0)
                }.time
                
                // Phase start date must be in the future (after today)
                phaseStartDateObj != null && today.before(phaseStartDateObj)
            } catch (e: Exception) {
                android.util.Log.e("PhaseBudgetsSection", "Error parsing dates for Start Now option: ${e.message}")
                false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        // Start Phase Now Dialog
        if (showStartPhaseDialog) {
            AlertDialog(
                onDismissRequest = { showStartPhaseDialog = false },
                title = {
                    Text(
                        text = "Start Phase Now",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                },
                text = {
                    Text(
                        text = "The phase start date will be set to today ($todayFormatted).",
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showStartPhaseDialog = false
                            // Execute start phase action
                            if (approverProjectViewModel != null && projectId.isNotEmpty() && phaseIdForDialog.isNotEmpty()) {
                                // Get phase from ViewModel
                                val allPhasesList = approverProjectViewModel.allPhases.value
                                val currentPhase = allPhasesList.firstOrNull { it.id == phaseIdForDialog }
                                if (currentPhase != null) {
                                    approverProjectViewModel.updatePhaseDetails(
                                        projectId = projectId,
                                        phaseId = phaseIdForDialog,
                                        phaseName = currentPhase.phaseName,
                                        startDate = todayFormatted,
                                        endDate = currentPhase.endDate
                                    )
                                } else {
                                    // If phase not found in allPhases, just update the start date
                                    approverProjectViewModel.updatePhaseDetails(
                                        projectId = projectId,
                                        phaseId = phaseIdForDialog,
                                        phaseName = title,
                                        startDate = todayFormatted,
                                        endDate = endDate
                                    )
                                }
                                
                                android.widget.Toast.makeText(
                                    context,
                                    "Phase started. Start date set to today.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Text(
                            text = "Confirm",
                            color = Color(0xFF007AFF),
                            fontSize = 16.sp
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showStartPhaseDialog = false }
                    ) {
                        Text(
                            text = "Cancel",
                            color = Color(0xFF007AFF),
                            fontSize = 16.sp
                        )
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
        
        // Complete Phase Dialog
        if (showCompletePhaseDialog) {
            AlertDialog(
                onDismissRequest = { showCompletePhaseDialog = false },
                title = {
                    Text(
                        text = "Complete Phase",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                },
                text = {
                    Text(
                        text = "The phase End date will be set to today.",
                        fontSize = 16.sp,
                        color = Color.Black
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showCompletePhaseDialog = false
                            // Execute complete phase action
                            if (approverProjectViewModel != null && projectId.isNotEmpty() && phaseIdForDialog.isNotEmpty()) {
                                android.util.Log.d("PhaseBudgetsSection", "🔄 Completing phase: $phaseIdForDialog")
                                android.util.Log.d("PhaseBudgetsSection", "  - projectId: $projectId")
                                android.util.Log.d("PhaseBudgetsSection", "  - phaseId: $phaseIdForDialog")
                                android.util.Log.d("PhaseBudgetsSection", "  - endDate (today): $todayFormatted")
                                
                                // Complete phase: update both endDate and isEnabled in a single operation
                                approverProjectViewModel.completePhase(
                                    projectId = projectId,
                                    phaseId = phaseIdForDialog,
                                    endDate = todayFormatted
                                )
                                
                                android.widget.Toast.makeText(
                                    context,
                                    "Phase completed. End date set to today.",
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    ) {
                        Text(
                            text = "Confirm",
                            color = Color(0xFF007AFF),
                            fontSize = 16.sp
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { showCompletePhaseDialog = false }
                    ) {
                        Text(
                            text = "Cancel",
                            color = Color(0xFF007AFF),
                            fontSize = 16.sp
                        )
                    }
                },
                containerColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            )
        }
        
        // Single horizontal row: Phase name, days remaining chip, Active/Extended chips, toggle, plus button
        if (showDaysRemaining && endDate != null) {
            // Show days remaining in a chip
            val daysRemaining = FormatUtils.calculateDaysLeft(endDate)
            val daysText = when {
                daysRemaining < 0 -> "Expired"
                daysRemaining == 0L -> "Ends today"
                daysRemaining == 1L -> "1 day remaining"
                else -> "$daysRemaining days remaining"
            }
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left side: Phase name and days remaining stacked vertically
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Phase name - improved styling
                    TruncatedTextWithPopup(
                        text = title,
                        maxLength = 10,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    // Days remaining with clock icon - color coded by urgency
                    val daysRemainingColor = when {
                        daysRemaining <= 10 -> Color(0xFFF44336) // Red for 10 days or less
                        daysRemaining > 10 && daysRemaining <= 15 -> Color(0xFFFFC107) // Yellow for 11-15 days
                        else -> Color(0xFF4CAF50) // Green for more than 15 days
                    }
                    
                    // State to store the width of days remaining row
                    var daysRemainingWidth by remember { mutableStateOf(0.dp) }
                    val density = LocalDensity.current
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            daysRemainingWidth = with(density) { coordinates.size.width.toDp() }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = daysRemainingColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = daysText,
                            fontSize = 14.sp,
                            color = daysRemainingColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    
                    // Total Budget below days remaining with purple chip label
                    if (totalPhaseBudget > 0 || phaseExpensesTotal > 0) {
                        // Purple background container matching iOS design - width at least matches days remaining, can expand
                        if (daysRemainingWidth > 0.dp) {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = daysRemainingWidth)
                                    .background(
                                        color = Color(0xFF9C27B0).copy(alpha = 0.08f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                            Row(
                                modifier = Modifier.wrapContentWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // "Total" text with its own background
                                Text(
                                    text = "Total",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF9C27B0),
                                    modifier = Modifier
                                        .background(
                                            color = Color(0xFF9C27B0).copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                
                                // Budget amount - no truncation, full amount displayed
                                Text(
                                    text = FormatUtils.formatCurrencyWithoutDecimals(totalPhaseBudget),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9C27B0)
                                )
                            }
                            }
                        }
                    }
                    
                }
                
                // Right side: Active chip, then vertically aligned three dots, plus icon, and toggle
                if (isOngoing) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Active, Extended, and Completed chips stacked vertically
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            // Completed chip - show if phase is completed (end date is today or passed)
                            if (isPhaseCompleted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)), // Soft red background
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        text = "Completed",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFD32F2F), // Soft red text
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            
                            // Active chip - show only if phase is not completed
                            if (!isPhaseCompleted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        text = "Active",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF4CAF50),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            
                            // Extended chip - show if phase has approved request and is not completed
                            if (hasApprovedRequest && !isPhaseCompleted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        text = "Extended",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFFF9800),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        
                        // Row: Toggle on left, Column (Three dots above Plus icon) on right
                        if (userRole == UserRole.PRODUCTION_HEAD) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Toggle switch
                                var activeState by remember(phaseId) { mutableStateOf(isActive) }
                                Switch(
                                    checked = activeState,
                                    onCheckedChange = { newVal ->
                                        if (isToggleEnabled) {
                                            activeState = newVal
                                            onToggleActive(newVal)
                                        }
                                    },
                                    enabled = isToggleEnabled,
                                    modifier = Modifier.scale(0.9f),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF007AFF),
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFBDBDBD),
                                        disabledCheckedThumbColor = Color(0xFFCCCCCC),
                                        disabledCheckedTrackColor = Color(0xFFE0E0E0),
                                        disabledUncheckedThumbColor = Color(0xFFCCCCCC),
                                        disabledUncheckedTrackColor = Color(0xFFE0E0E0)
                                    )
                                )
                                
                                // Column: Three dots above Plus icon (vertically aligned)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Three dots menu - show if phase start date is in the future OR for Production Head
                                    // Hide three dots menu if phase is completed
                                    if ((showStartNowOption || (userRole == UserRole.PRODUCTION_HEAD && showEditButton)) && !isPhaseCompleted) {
                                        var showMenu by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(
                                                onClick = { showMenu = true },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreHoriz,
                                                    contentDescription = "More options",
                                                    tint = Color(0xFF666666),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            
                                            DropdownMenu(
                                                expanded = showMenu,
                                                onDismissRequest = { showMenu = false }
                                            ) {
                                                // Start Now option - show if phase start date is in the future
                                                if (showStartNowOption) {
                                                    DropdownMenuItem(
                                                        text = { Text("Start Now") },
                                                        onClick = {
                                                            showMenu = false
                                                            phaseIdForDialog = phaseId
                                                            showStartPhaseDialog = true
                                                        }
                                                    )
                                                }
                                                
                                                // Complete Phase option - only for Production Head
                                                // Don't show "Complete Phase" if phase start date is in the future (only show "Start Now")
                                                if (userRole == UserRole.PRODUCTION_HEAD && showEditButton && !showStartNowOption) {
                                                    DropdownMenuItem(
                                                        text = { Text("Complete Phase") },
                                                        onClick = {
                                                            showMenu = false
                                                            phaseIdForDialog = phaseId
                                                            showCompletePhaseDialog = true
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    
                                    // Plus icon
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(Color(0xFF007AFF), CircleShape)
                                            .clickable { showAddDeptSheet = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add Department",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else if (showStartNowOption && !isPhaseCompleted) {
                            // For non-Production Head users, show only three dots if Start Now option is available
                            // Hide three dots menu if phase is completed
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreHoriz,
                                        contentDescription = "More options",
                                        tint = Color(0xFF666666),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Start Now") },
                                        onClick = {
                                            showMenu = false
                                            phaseIdForDialog = phaseId
                                            showStartPhaseDialog = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            
            // Edit icon row below (only for Production Head in All Phases view - not in main Project Overview)
            // Only show edit icon in "View All Phases" (when showDaysRemaining = false), not in main Project Overview
            if (showEditButton && !showDaysRemaining) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Phase",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else if (startDate != null || endDate != null) {
            // Show original start/end dates when showDaysRemaining is false - same layout as days remaining
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left side: Phase name and dates stacked vertically
                Column(
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Phase name with edit icon beside it
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        TruncatedTextWithPopup(
                            text = title,
                            maxLength = 10,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        // Edit icon - only for Production Head in All Phases view - placed right beside phase name
                        if (showEditButton) {
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier
                                    .size(24.dp)
                                    .offset(x = (-4).dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Phase",
                                    tint = Color(0xFF007AFF),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    
                    // Start Date and End Date - stacked vertically
                    Column(
                        verticalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        // Start Date
                        if (startDate != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Start:",
                                    fontSize = 14.sp,
                                    color = Color(0xFF8E8E93),
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = startDate,
                                    fontSize = 14.sp,
                                    color = Color(0xFF8E8E93),
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                        
                        // End Date
                        if (endDate != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "End:",
                                    fontSize = 14.sp,
                                    color = Color(0xFF8E8E93),
                                    fontWeight = FontWeight.Normal
                                )
                                Text(
                                    text = endDate,
                                    fontSize = 14.sp,
                                    color = Color(0xFF8E8E93),
                                    fontWeight = FontWeight.Normal
                                )
                            }
                        }
                    }
                    
                    // Total Budget below dates with purple chip label (same as when showDaysRemaining is true)
                    if (totalPhaseBudget > 0 || phaseExpensesTotal > 0) {
                        // Purple background container matching iOS design
                        Box(
                            modifier = Modifier
                                .wrapContentWidth()
                                .background(
                                    color = Color(0xFFA78BFA).copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.wrapContentWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // "Total" text with its own background
                                Text(
                                    text = "Total",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF9C27B0),
                                    modifier = Modifier
                                        .background(
                                            color = Color(0xFF9C27B0).copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                                
                                // Budget amount - no truncation, full amount displayed
                                Text(
                                    text = FormatUtils.formatCurrencyWithoutDecimals(totalPhaseBudget),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF9C27B0)
                                )
                            }
                        }
                    }
                    
                }
                
                // Right side: Active and Extended chips (vertical), toggle, and plus button
                // Match the exact structure from main view (showDaysRemaining = true)
                if (isOngoing) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Active, Extended, and Completed chips stacked vertically
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            // Completed chip - show if phase is completed (end date is today or passed)
                            if (isPhaseCompleted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)), // Soft red background
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        text = "Completed",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFD32F2F), // Soft red text
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            
                            // Active chip - show only if phase is not completed
                            if (!isPhaseCompleted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        text = "Active",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF4CAF50),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            
                            // Extended chip - show if phase has approved request and is not completed
                            if (hasApprovedRequest && !isPhaseCompleted) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                                    shape = RoundedCornerShape(16.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                                ) {
                                    Text(
                                        text = "Extended",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFFFF9800),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        
                        // Row: Toggle on left, Column (Three dots above Plus icon) on right
                        if (userRole == UserRole.PRODUCTION_HEAD) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Toggle switch
                                var activeState by remember(phaseId) { mutableStateOf(isActive) }
                                Switch(
                                    checked = activeState,
                                    onCheckedChange = { newVal ->
                                        if (isToggleEnabled) {
                                            activeState = newVal
                                            onToggleActive(newVal)
                                        }
                                    },
                                    enabled = isToggleEnabled,
                                    modifier = Modifier.scale(0.9f),
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF007AFF),
                                        uncheckedThumbColor = Color.White,
                                        uncheckedTrackColor = Color(0xFFBDBDBD),
                                        disabledCheckedThumbColor = Color(0xFFCCCCCC),
                                        disabledCheckedTrackColor = Color(0xFFE0E0E0),
                                        disabledUncheckedThumbColor = Color(0xFFCCCCCC),
                                        disabledUncheckedTrackColor = Color(0xFFE0E0E0)
                                    )
                                )
                                
                                // Column: Three dots above Plus icon (vertically aligned)
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    // Three dots menu - show if phase start date is in the future OR for Production Head
                                    // Hide three dots menu if phase is completed
                                    if ((showStartNowOption || (userRole == UserRole.PRODUCTION_HEAD && showEditButton)) && !isPhaseCompleted) {
                                        var showMenu by remember { mutableStateOf(false) }
                                        Box {
                                            IconButton(
                                                onClick = { showMenu = true },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreHoriz,
                                                    contentDescription = "More options",
                                                    tint = Color(0xFF666666),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            
                                            DropdownMenu(
                                                expanded = showMenu,
                                                onDismissRequest = { showMenu = false }
                                            ) {
                                                // Start Now option - show if phase start date is in the future
                                                if (showStartNowOption) {
                                                    DropdownMenuItem(
                                                        text = { Text("Start Now") },
                                                        onClick = {
                                                            showMenu = false
                                                            // Update phase start date to today
                                                            if (approverProjectViewModel != null && projectId.isNotEmpty() && phaseId.isNotEmpty()) {
                                                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                                val today = java.util.Calendar.getInstance().apply {
                                                                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                                    set(java.util.Calendar.MINUTE, 0)
                                                                    set(java.util.Calendar.SECOND, 0)
                                                                    set(java.util.Calendar.MILLISECOND, 0)
                                                                }.time
                                                                val todayFormatted = dateFormatter.format(today)
                                                                
                                                                // Get phase from ViewModel
                                                                val allPhasesList = approverProjectViewModel.allPhases.value
                                                                val currentPhase = allPhasesList.firstOrNull { it.id == phaseId }
                                                                if (currentPhase != null) {
                                                                    approverProjectViewModel.updatePhaseDetails(
                                                                        projectId = projectId,
                                                                        phaseId = phaseId,
                                                                        phaseName = currentPhase.phaseName,
                                                                        startDate = todayFormatted,
                                                                        endDate = currentPhase.endDate
                                                                    )
                                                                } else {
                                                                    // If phase not found in allPhases, just update the start date
                                                                    approverProjectViewModel.updatePhaseDetails(
                                                                        projectId = projectId,
                                                                        phaseId = phaseId,
                                                                        phaseName = title, // Use the title parameter
                                                                        startDate = todayFormatted,
                                                                        endDate = endDate
                                                                    )
                                                                }
                                                                
                                                                android.widget.Toast.makeText(
                                                                    context,
                                                                    "Phase started. Start date set to today.",
                                                                    android.widget.Toast.LENGTH_SHORT
                                                                ).show()
                                                            }
                                                        }
                                                    )
                                                }
                                                
                                                // Complete Phase option - only for Production Head
                                                // Don't show "Complete Phase" if phase start date is in the future (only show "Start Now")
                                                if (userRole == UserRole.PRODUCTION_HEAD && showEditButton && !showStartNowOption) {
                                                    DropdownMenuItem(
                                                        text = { Text("Complete Phase") },
                                                        onClick = {
                                                            showMenu = false
                                                            phaseIdForDialog = phaseId
                                                            showCompletePhaseDialog = true
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    
                                    // Plus icon
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .background(Color(0xFF007AFF), CircleShape)
                                            .clickable { showAddDeptSheet = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Add Department",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        } else if (showStartNowOption && !isPhaseCompleted) {
                            // For non-Production Head users, show only three dots if Start Now option is available
                            // Hide three dots menu if phase is completed
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreHoriz,
                                        contentDescription = "More options",
                                        tint = Color(0xFF666666),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Start Now") },
                                        onClick = {
                                            showMenu = false
                                            // Update phase start date to today
                                            if (approverProjectViewModel != null && projectId.isNotEmpty() && phaseId.isNotEmpty()) {
                                                val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                val today = java.util.Calendar.getInstance().apply {
                                                    set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                    set(java.util.Calendar.MINUTE, 0)
                                                    set(java.util.Calendar.SECOND, 0)
                                                    set(java.util.Calendar.MILLISECOND, 0)
                                                }.time
                                                val todayFormatted = dateFormatter.format(today)
                                                
                                                // Get phase from ViewModel
                                                val allPhasesList = approverProjectViewModel.allPhases.value
                                                val currentPhase = allPhasesList.firstOrNull { it.id == phaseId }
                                                if (currentPhase != null) {
                                                    approverProjectViewModel.updatePhaseDetails(
                                                        projectId = projectId,
                                                        phaseId = phaseId,
                                                        phaseName = currentPhase.phaseName,
                                                        startDate = todayFormatted,
                                                        endDate = currentPhase.endDate
                                                    )
                                                } else {
                                                    // If phase not found in allPhases, just update the start date
                                                    approverProjectViewModel.updatePhaseDetails(
                                                        projectId = projectId,
                                                        phaseId = phaseId,
                                                        phaseName = title, // Use the title parameter
                                                        startDate = todayFormatted,
                                                        endDate = endDate
                                                    )
                                                }
                                                
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "Phase started. Start date set to today.",
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (isOngoing) {
            // If no date but is ongoing, show Active badge, toggle and plus icon on the right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Chips column (Active, Extended, and Completed)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // Completed chip - show if phase is completed (end date is today or passed)
                        if (isPhaseCompleted) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)), // Soft red background
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Text(
                                    text = "Completed",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFFD32F2F), // Soft red text
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        
                        // Active chip - show only if phase is not completed
                        if (!isPhaseCompleted) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFC8E6C9)),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Text(
                                    text = "Active",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        
                        // Extended chip - show if phase has approved request and is not completed
                        if (hasApprovedRequest && !isPhaseCompleted) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE0B2)),
                                shape = RoundedCornerShape(16.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Text(
                                    text = "Extended",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    // Toggle and Plus icon row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Toggle switch - only for Production Head
                        if (userRole == UserRole.PRODUCTION_HEAD) {
                            var activeState by remember(phaseId) { mutableStateOf(isActive) }
                            Switch(
                                checked = activeState,
                                onCheckedChange = { newVal ->
                                    if (isToggleEnabled) {
                                        activeState = newVal
                                        onToggleActive(newVal)
                                    }
                                },
                                enabled = isToggleEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = Color(0xFF007AFF),
                                    uncheckedThumbColor = Color.White,
                                    uncheckedTrackColor = Color(0xFFBDBDBD),
                                    disabledCheckedThumbColor = Color(0xFFCCCCCC),
                                    disabledCheckedTrackColor = Color(0xFFE0E0E0),
                                    disabledUncheckedThumbColor = Color(0xFFCCCCCC),
                                    disabledUncheckedTrackColor = Color(0xFFE0E0E0)
                                )
                            )
                        }
                        
                        // Three dots menu - show if phase start date is in the future OR for Production Head in All Phases view
                        // Hide three dots menu if phase is completed
                        if ((showStartNowOption || (userRole == UserRole.PRODUCTION_HEAD && showEditButton)) && !isPhaseCompleted) {
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreHoriz,
                                        contentDescription = "More options",
                                        tint = Color(0xFF666666),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false }
                                ) {
                                    // Start Now option - show if phase start date is in the future
                                    if (showStartNowOption) {
                                        DropdownMenuItem(
                                            text = { Text("Start Now") },
                                            onClick = {
                                                showMenu = false
                                                // Update phase start date to today
                                                if (approverProjectViewModel != null && projectId.isNotEmpty() && phaseId.isNotEmpty()) {
                                                    val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                    val today = java.util.Calendar.getInstance().apply {
                                                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                        set(java.util.Calendar.MINUTE, 0)
                                                        set(java.util.Calendar.SECOND, 0)
                                                        set(java.util.Calendar.MILLISECOND, 0)
                                                    }.time
                                                    val todayFormatted = dateFormatter.format(today)
                                                    
                                                    // Get phase from ViewModel
                                                    val allPhasesList = approverProjectViewModel.allPhases.value
                                                    val currentPhase = allPhasesList.firstOrNull { it.id == phaseId }
                                                    if (currentPhase != null) {
                                                        approverProjectViewModel.updatePhaseDetails(
                                                            projectId = projectId,
                                                            phaseId = phaseId,
                                                            phaseName = currentPhase.phaseName,
                                                            startDate = todayFormatted,
                                                            endDate = currentPhase.endDate
                                                        )
                                                    } else {
                                                        // If phase not found in allPhases, just update the start date
                                                        approverProjectViewModel.updatePhaseDetails(
                                                            projectId = projectId,
                                                            phaseId = phaseId,
                                                            phaseName = title, // Use the title parameter
                                                            startDate = todayFormatted,
                                                            endDate = endDate
                                                        )
                                                    }
                                                    
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        "Phase started. Start date set to today.",
                                                        android.widget.Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        )
                                    }
                                    
                                    // Complete Phase option - only for Production Head in All Phases view
                                    // Don't show "Complete Phase" if phase start date is in the future (only show "Start Now")
                                    if (userRole == UserRole.PRODUCTION_HEAD && showEditButton && !showStartNowOption) {
                                        DropdownMenuItem(
                                            text = { Text("Complete Phase") },
                                            onClick = {
                                                showMenu = false
                                                phaseIdForDialog = phaseId
                                                showCompletePhaseDialog = true
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        
                        // Plus icon - only for Production Head - improved styling
                        if (userRole == UserRole.PRODUCTION_HEAD) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(Color(0xFF007AFF), CircleShape)
                                    .clickable { showAddDeptSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Add Department",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        
        if (!isOngoing && showAddButton && userRole == UserRole.PRODUCTION_HEAD) {
            IconButton(onClick = { showAddDeptSheet = true }) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Department",
                    tint = Color(0xFF007AFF)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Approved and Remaining Amount Card - Below Total Budget
        if (totalPhaseBudget > 0 || phaseExpensesTotal > 0) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Approved - Left, Blue
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "Approved",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrencyWithoutDecimals(phaseExpensesTotal),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4285F4)
                        )
                    }
                    
                    // Remaining - Right, Green or Red
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Remaining",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF666666)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrencyWithoutDecimals(remainingAmount.coerceAtLeast(0.0)),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (remainingAmount < 0) Color(0xFFFF3B30) else Color(0xFF4CAF50)
                        )
                    }
                }
            }
        }
        
        // Create "Others" department breakdown for this phase
        // Show "Others" card only if there are deleted departments (regardless of expenses)
        val othersDepartment = remember(othersSpent, phaseAnonymousDepartments) {
            if (phaseAnonymousDepartments.isNotEmpty()) {
                DepartmentBudgetBreakdown(
                    department = "Others",
                    budgetAllocated = 0.0,
                    spent = othersSpent,
                    remaining = 0.0,
                    percentage = 0.0
                )
            } else null
        }
        
        // Filter out "Others" and departments with same name as phase from regular departments
        val regularDepartments = departments.filter { dept ->
            dept.department != "Others" && 
            !dept.department.trim().equals(title.trim(), ignoreCase = true) // Filter out departments with same name as phase
        }
        
        if (regularDepartments.isNotEmpty() || othersDepartment != null) {
            // Deduplicate departments by department name to avoid showing duplicates
            val uniqueDepartments = regularDepartments
                .groupBy { it.department }
                .map { (_, deptList) ->
                    // If there are duplicates, merge them by summing budgets and expenses
                    if (deptList.size > 1) {
                        deptList.reduce { acc, dept ->
                            DepartmentBudgetBreakdown(
                                department = acc.department,
                                budgetAllocated = acc.budgetAllocated + dept.budgetAllocated,
                                spent = acc.spent + dept.spent,
                                remaining = (acc.budgetAllocated + dept.budgetAllocated) - (acc.spent + dept.spent),
                                percentage = if ((acc.budgetAllocated + dept.budgetAllocated) > 0) {
                                    ((acc.spent + dept.spent) / (acc.budgetAllocated + dept.budgetAllocated)) * 100
                                } else 0.0
                            )
                        }
                    } else {
                        deptList.first()
                    }
                }
            
            // Always show departments horizontally (side-by-side)
            val lazyListState = rememberLazyListState()
            Column {
                LazyRow(
                    state = lazyListState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                // Show regular departments first
                items(uniqueDepartments) { department ->
                    DepartmentBudgetCard(
                        department = department,
                        onClick = { 
                            // Pass full format: phaseId_departmentName so DepartmentDetailScreen can filter by phase
                            val fullDepartmentName = "${phaseId}_${department.department}"
                            onNavigateToDepartmentDetail(fullDepartmentName)
                        }
                    )
                }
                
                // Show "Others" card at the end if there are deleted departments
                if (othersDepartment != null) {
                    item {
                        DepartmentBudgetCard(
                            department = othersDepartment,
                            onClick = { 
                                // Navigate to "Others" with phaseId to show only this phase's deleted departments
                                onNavigateToDepartmentDetail("Others_${phaseId}")
                            }
                        )
                        }
                    }
                }
                
                // Horizontal scrollbar indicator
                if (lazyListState.layoutInfo.totalItemsCount > 0) {
                    val viewportSize = lazyListState.layoutInfo.viewportSize.width
                    val visibleItemsInfo = lazyListState.layoutInfo.visibleItemsInfo
                    
                    // Calculate total content size from visible items
                    val totalContentSize = if (visibleItemsInfo.isNotEmpty()) {
                        val lastItem = visibleItemsInfo.last()
                        lastItem.offset + lastItem.size
                    } else {
                        viewportSize
                    }
                    
                    if (totalContentSize > viewportSize && totalContentSize > 0) {
                        val firstVisibleIndex = lazyListState.firstVisibleItemIndex
                        val scrollOffset = lazyListState.firstVisibleItemScrollOffset
                        
                        // Calculate scroll position based on visible items
                        val startOffset = if (visibleItemsInfo.isNotEmpty()) {
                            visibleItemsInfo.first().offset
                        } else 0
                        
                        val scrollableRange = (totalContentSize - viewportSize).toFloat()
                        val currentScroll = (-startOffset.toFloat()).coerceIn(0f, scrollableRange)
                        val scrollRatio = if (scrollableRange > 0f) (currentScroll / scrollableRange).coerceIn(0f, 1f) else 0f
                        
                        val scrollbarWidth = (viewportSize.toFloat() / totalContentSize.toFloat()).coerceIn(0.1f, 1f)
                        val maxScrollbarPosition = 1f - scrollbarWidth
                        val scrollbarPosition = scrollRatio * maxScrollbarPosition
                        
                        Spacer(modifier = Modifier.height(4.dp))
                        val density = LocalDensity.current
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(scrollbarWidth)
                                    .fillMaxHeight()
                                    .align(Alignment.CenterStart)
                                    .offset(x = with(density) { (scrollbarPosition * viewportSize).toDp() })
                                    .background(Color(0xFF9E9E9E), RoundedCornerShape(2.dp))
                            )
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No department budgets allocated",
                        fontSize = 16.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }

    if (showAddDeptSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddDeptSheet = false },
            containerColor = Color.White,
        ) {
            // Check for duplicate department names within the same phase (case-insensitive)
            val isDuplicateDepartmentName = remember(newDeptName, departments) {
                val currentDeptName = newDeptName.trim()
                if (currentDeptName.isEmpty()) {
                    false
                } else {
                    departments.any { existingDept ->
                        existingDept.department.trim().lowercase() == currentDeptName.lowercase()
                    }
                }
            }
            
            val isSaveEnabled = newDeptName.isNotBlank() && !isDuplicateDepartmentName
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Header with Cancel, Title, and Save
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { 
                        showAddDeptSheet = false
                        newDeptName = ""
                        newDeptContractorMode = ContractorMode.LABOUR_ONLY
                        newDeptLineItems = mutableListOf()
                    }) {
                        Text("Cancel", color = Color(0xFF007AFF))
                    }
                    Text(
                        text = "Add Department",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    TextButton(
                        onClick = {
                            if (isSaveEnabled) {
                                // Filter out empty/invalid lineItems before saving
                                val validLineItems = newDeptLineItems.filter { lineItem ->
                                    lineItem.itemType.isNotBlank() &&
                                    lineItem.item.isNotBlank() &&
                                    lineItem.spec.isNotBlank() &&
                                    lineItem.quantity > 0 &&
                                    lineItem.unitPrice > 0
                                }
                                
                                android.util.Log.d("ApproverProjectDashboard", "💾 Saving department from UI:")
                                android.util.Log.d("ApproverProjectDashboard", "  📝 Name: ${newDeptName.trim()}")
                                android.util.Log.d("ApproverProjectDashboard", "  🔧 ContractorMode enum: $newDeptContractorMode (${newDeptContractorMode.name})")
                                android.util.Log.d("ApproverProjectDashboard", "  📋 Total LineItems before filter: ${newDeptLineItems.size}")
                                android.util.Log.d("ApproverProjectDashboard", "  ✅ Valid LineItems after filter: ${validLineItems.size}")
                                
                                // Log all lineItems before filtering
                                newDeptLineItems.forEachIndexed { index, item ->
                                    val isValid = item.itemType.isNotBlank() && item.item.isNotBlank() && 
                                                 item.spec.isNotBlank() && item.quantity > 0 && item.unitPrice > 0
                                    android.util.Log.d("ApproverProjectDashboard", "    [$index] ${if (isValid) "✅" else "❌ EMPTY"} itemType='${item.itemType}', item='${item.item}', spec='${item.spec}', qty=${item.quantity}, price=${item.unitPrice}")
                                }
                                
                                // Create DepartmentDraft with filtered lineItems
                                val departmentDraft = DepartmentDraft(
                                    departmentName = newDeptName.trim(),
                                    contractorMode = newDeptContractorMode,
                                    lineItems = validLineItems.toMutableList()
                                )
                                
                                android.util.Log.d("ApproverProjectDashboard", "  📋 Final LineItems count in DepartmentDraft: ${departmentDraft.lineItems.size}")
                                
                                onAddDepartment(departmentDraft)
                                newDeptName = ""
                                newDeptContractorMode = ContractorMode.LABOUR_ONLY
                                newDeptLineItems = mutableListOf()
                                showAddDeptSheet = false
                            }
                        },
                        enabled = isSaveEnabled
                    ) {
                        Text(
                            "Save",
                            color = if (isSaveEnabled) Color(0xFF007AFF) else Color(0xFFC7C7CC)
                        )
                    }
                }
                
                Divider(color = Color(0xFFE5E5EA), thickness = 1.dp)
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Light grey field with project name
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F2F7)),
                        shape = RoundedCornerShape(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = "Add a department to $title",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 16.sp,
                            color = Color(0xFF000000)
                        )
                    }
                    
                    // DEPARTMENT DETAILS label
                    Text(
                        text = "DEPARTMENT DETAILS",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF8E8E93),
                        letterSpacing = 0.5.sp
                    )
                    
                    // Department name field
                    OutlinedTextField(
                        value = newDeptName,
                        onValueChange = { newDeptName = it },
                        label = { Text("Department name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        isError = isDuplicateDepartmentName,
                        supportingText = if (isDuplicateDepartmentName) {
                            { 
                                val duplicateName = newDeptName.trim().ifEmpty { "This department name" }
                                Text("$duplicateName already exists in this phase. Enter a unique department name.", color = Color(0xFFD32F2F), fontSize = 11.sp) 
                            }
                        } else null,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isDuplicateDepartmentName) Color(0xFFD32F2F) else Color(0xFF007AFF),
                            unfocusedBorderColor = if (isDuplicateDepartmentName) Color(0xFFD32F2F) else Color(0xFFC7C7CC),
                            errorBorderColor = Color(0xFFD32F2F)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    )
                    
                    // Contractor Mode and Line Items Section
                    DepartmentLineItemsSection(
                        contractorMode = newDeptContractorMode,
                        onContractorModeChange = { newDeptContractorMode = it },
                        lineItems = newDeptLineItems,
                        onLineItemsChange = { newDeptLineItems = it.toMutableList() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DepartmentBudgetCard(
    department: DepartmentBudgetBreakdown,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier
            .width(230.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header with title and info icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TruncatedTextWithPopup(
                    text = FormatUtils.getDepartmentDisplayName(department.department),
                    maxLength = 10,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Info",
                    tint = Color(0xFF9E9E9E),
                    modifier = Modifier.size(18.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Budget row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Budget:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = FormatUtils.formatCurrencyWithoutDecimals(department.budgetAllocated),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Approved row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Approved:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = FormatUtils.formatCurrencyWithoutDecimals(department.spent),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4285F4)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Remaining row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Remaining:",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Text(
                    text = FormatUtils.formatCurrencyWithoutDecimals(department.remaining),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAF50)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Progress bar showing approved vs budget
            val progress = if (department.budgetAllocated > 0) {
                (department.spent / department.budgetAllocated).coerceIn(0.0, 1.0)
            } else {
                0.0
            }
            LinearProgressIndicator(
                progress = { progress.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = Color(0xFF4285F4),
                trackColor = Color(0xFFE0E0E0)
            )
        }
    }
}

@Composable
private fun DepartmentDistributionSection(
    departmentBreakdown: List<DepartmentBudgetBreakdown>,
    totalBudget: Double,
    onNavigateToReports: () -> Unit,
    scope: kotlinx.coroutines.CoroutineScope,
    drawerState: DrawerState
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Department Distribution",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE0E0E0)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Budget Allocation",
                            fontSize = 14.sp,
                            color = Color(0xFF757575),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
    }
    
    Spacer(modifier = Modifier.height(16.dp))
    
    Box(modifier = Modifier.fillMaxWidth()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Chart area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Donut Chart
                    Box(
                        modifier = Modifier
                            .size(200.dp)
                            .align(Alignment.Center)
                    ) {
                        DonutChart(
                            data = departmentBreakdown.filter { it.spent > 0 },
                            totalSpent = departmentBreakdown.sumOf { it.spent },
                            modifier = Modifier.fillMaxSize()
                        )
                        
                        // Center content - iOS-style pill card with Total Budget
                        val totalBudget = departmentBreakdown.sumOf { it.budgetAllocated }
                        Card(
                            modifier = Modifier
                                .align(Alignment.Center),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Total Budget",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = FormatUtils.formatCurrency(totalBudget),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
                
                // Legend
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val departmentsWithSpending = departmentBreakdown.filter { it.spent > 0 }
                    val totalSpent = departmentsWithSpending.sumOf { it.spent }
                    departmentsWithSpending.forEach { department ->
                        LegendItem(
                            color = getDepartmentColor(department.department),
                            department = department.department,
                            amount = department.spent,
                            percentage = if (totalSpent > 0) ((department.spent / totalSpent) * 100).toInt() else 0
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutChart(
    data: List<DepartmentBudgetBreakdown>,
    totalSpent: Double,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (totalSpent > 0) {
                drawDonutChart(data, totalSpent)
            } else {
                // Draw empty circle
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.3f),
                    radius = size.minDimension / 2
                )
            }
        }
    }
}

private fun DrawScope.drawDonutChart(data: List<DepartmentBudgetBreakdown>, totalSpent: Double) {
    var startAngle = -90f
    val radius = size.minDimension / 2
    val innerRadius = radius * 0.6f
    
    data.forEachIndexed { index, department ->
        val sweepAngle = ((department.spent / totalSpent) * 360).toFloat()
        if (sweepAngle > 0) {
            val departmentColor = getDepartmentColor(department.department)
            drawArc(
                color = departmentColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(
                    (size.width - radius * 2) / 2,
                    (size.height - radius * 2) / 2
                ),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
            )
            startAngle += sweepAngle
        }
    }
    
    // Draw inner circle to make it a donut chart
    drawCircle(
        color = Color.White,
        radius = innerRadius,
        center = androidx.compose.ui.geometry.Offset(
            size.width / 2,
            size.height / 2
        )
    )
}

@Composable
private fun LegendItem(
    color: Color,
    department: String,
    amount: Double,
    percentage: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color, RoundedCornerShape(6.dp))
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    TruncatedTextWithPopup(
                        text = department,
                        maxLength = 10,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "${FormatUtils.formatCurrency(amount)} · $percentage%",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
            
            Card(
                colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "$percentage%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

// Team Members Dialog
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamMembersDialog(
    teamMemberIds: List<String>,
    onDismiss: () -> Unit,
    onUserClick: (User) -> Unit = {}
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    var teamMembers by remember { mutableStateOf<List<User>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    LaunchedEffect(teamMemberIds) {
        isLoading = true
        val members = mutableListOf<User>()
        
        teamMemberIds.forEach { phoneNumber ->
            try {
                val user = authViewModel.getUserByPhoneNumber(phoneNumber)
                // Only add if user exists and is active
                if (user != null && user.isActive) {
                    members.add(user)
                }
            } catch (e: Exception) {
                // Ignore disabled or not found users
            }
        }
        
        teamMembers = members
        isLoading = false
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F7),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .background(
                        color = Color(0xFFC6C6C8),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Team Members",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111111)
                )
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Done",
                        fontSize = 17.sp,
                        color = Color(0xFF8B5FBF),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Content
            if (teamMemberIds.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp)
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No team members assigned to this project.",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            } else if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 100.dp)
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF8B5FBF),
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(teamMembers) { member ->
                        TeamMemberItem(
                            user = member,
                            onClick = { onUserClick(member) }
                        )
                    }
                }
            }
        }
    }
}

// Team Member Item Component
@Composable
private fun TeamMemberItem(
    user: User,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Color(0xFF4285F4)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        
        Spacer(modifier = Modifier.width(12.dp))
        
        // Member Info
        Column(modifier = Modifier.weight(1f)) {
            TruncatedTextWithPopup(
                text = user.name.ifEmpty { "Unknown User" },
                maxLength = 10,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )
            Text(
                text = user.role.name.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                fontSize = 14.sp,
                color = Color(0xFF4285F4)
            )
        }
        
        // Status indicator
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (user.isActive) Color(0xFF4CAF50) else Color(0xFF9E9E9E))
        )
    }
}

// Date Picker Dialog Composable
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DatePickerDialog(
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    datePickerState: DatePickerState,
    title: String
) {
    DatePickerDialog(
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

// Add Phase Bottom Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPhaseBottomSheet(
    projectId: String,
    onDismiss: () -> Unit,
    onPhaseAdded: () -> Unit,
    approverProjectViewModel: ApproverProjectViewModel
) {
    val context = LocalContext.current
    var phaseName by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    val startDatePickerState = rememberDatePickerState()
    val endDatePickerState = rememberDatePickerState()
    
    // Departments
    var deptName by remember { mutableStateOf("") }
    var deptAmt by remember { mutableStateOf("") }
    var departments by remember { mutableStateOf<List<Pair<String, Double>>>(emptyList()) }
    
    // Department creation dialog state
    var showAddDeptDialog by remember { mutableStateOf(false) }
    var newDeptName by remember { mutableStateOf("") }
    var newDeptContractorMode by remember { mutableStateOf(ContractorMode.LABOUR_ONLY) }
    var newDeptLineItems by remember { mutableStateOf(mutableListOf<LineItem>()) }
    
    val dateFormatter = remember { java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()) }
    
    // Get existing phases to check for duplicates
    val existingPhases by approverProjectViewModel.allPhases.collectAsState()
    
    // Check for duplicate phase names (case-insensitive)
    val isDuplicatePhaseName = remember(phaseName, existingPhases) {
        val currentPhaseName = phaseName.trim()
        if (currentPhaseName.isEmpty()) {
            false
        } else {
            existingPhases.any { phase ->
                phase.phaseName.trim().lowercase() == currentPhaseName.lowercase()
            }
        }
    }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header with Cancel, Title, and Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color(0xFF007AFF))
                }
                Text(
                    text = "Add Phase",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                val isSaveEnabled = phaseName.isNotBlank() && 
                    !isDuplicatePhaseName &&
                    startDate != null && 
                    endDate != null && 
                    endDate!!.time >= startDate!!.time &&
                    departments.isNotEmpty()
                
                // Get current user UID as customerId
                val currentUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
                val customerId = currentUser?.uid ?: ""
                
                TextButton(
                    onClick = {
                        if (isSaveEnabled && customerId.isNotBlank()) {
                            val departmentsMap = departments.associate { it.first to it.second }
                            approverProjectViewModel.addPhase(
                                customerId = customerId,
                                projectId = projectId,
                                phaseName = phaseName.trim(),
                                startDate = dateFormatter.format(startDate!!),
                                endDate = dateFormatter.format(endDate!!),
                                departments = departmentsMap
                            )
                            android.widget.Toast.makeText(context, "Phase added successfully", android.widget.Toast.LENGTH_SHORT).show()
                            onPhaseAdded()
                        } else if (customerId.isBlank()) {
                            android.widget.Toast.makeText(context, "User not authenticated", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = isSaveEnabled
                ) {
                    Text(
                        "Save",
                        color = if (isSaveEnabled) Color(0xFF007AFF) else Color(0xFFC7C7CC)
                    )
                }
            }
            
            Divider(color = Color(0xFFE5E5EA), thickness = 1.dp)
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Phase Name
                OutlinedTextField(
                    value = phaseName,
                    onValueChange = { phaseName = it },
                    label = { Text("Phase Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    isError = isDuplicatePhaseName,
                    supportingText = if (isDuplicatePhaseName) {
                        { 
                            val duplicateName = phaseName.trim().ifEmpty { "This phase name" }
                            Text("$duplicateName already exists in this project. Enter a unique phase name.", color = Color(0xFFD32F2F)) 
                        }
                    } else null,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (isDuplicatePhaseName) Color(0xFFD32F2F) else Color(0xFF007AFF),
                        unfocusedBorderColor = if (isDuplicatePhaseName) Color(0xFFD32F2F) else Color(0xFFC7C7CC),
                        errorBorderColor = Color(0xFFD32F2F)
                    )
                )
                
                // Start Date
                OutlinedTextField(
                    value = startDate?.let { dateFormatter.format(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Start Date *") },
                    trailingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = "Select Date",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.clickable { showStartDatePicker = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStartDatePicker = true },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // End Date
                OutlinedTextField(
                    value = endDate?.let { dateFormatter.format(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("End Date *") },
                    trailingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = "Select Date",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.clickable { showEndDatePicker = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEndDatePicker = true },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // Error if end date is before start date
                if (endDate != null && startDate != null && endDate!!.time < startDate!!.time) {
                    Text(
                        text = "End Date must be on or after Start Date",
                        color = Color(0xFFD32F2F),
                        fontSize = 12.sp
                    )
                }
                
                Divider(color = Color(0xFFE5E5EA), thickness = 1.dp)
                
                // Department Section
                Text(
                    text = "DEPARTMENTS",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF8E8E93),
                    letterSpacing = 0.5.sp
                )
                
                Button(
                    onClick = { showAddDeptDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF007AFF), contentColor = Color.White),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Department")
                }
                
                // Department Creation Dialog
                if (showAddDeptDialog) {
                    AlertDialog(
                        onDismissRequest = { 
                            showAddDeptDialog = false
                            newDeptName = ""
                            newDeptContractorMode = ContractorMode.LABOUR_ONLY
                            newDeptLineItems = mutableListOf()
                        },
                        title = { Text("Create Department") },
                        text = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Department Name
                                OutlinedTextField(
                                    value = newDeptName,
                                    onValueChange = { newDeptName = it },
                                    label = { Text("Department Name") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF007AFF),
                                        unfocusedBorderColor = Color(0xFFE0E0E0)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                
                                // Contractor Mode and Line Items Section
                                DepartmentLineItemsSection(
                                    contractorMode = newDeptContractorMode,
                                    onContractorModeChange = { newDeptContractorMode = it },
                                    lineItems = newDeptLineItems,
                                    onLineItemsChange = { newDeptLineItems = it.toMutableList() },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val trimmedDeptName = newDeptName.trim()
                                    
                                    // Prevent department name from being the same as phase name
                                    if (trimmedDeptName.equals(phaseName.trim(), ignoreCase = true)) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Department name cannot be the same as phase name",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        return@TextButton
                                    }
                                    
                                    // Check if department already exists
                                    if (departments.any { it.first.equals(trimmedDeptName, ignoreCase = true) }) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "Department already exists",
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                        return@TextButton
                                    }
                                    
                                    if (trimmedDeptName.isNotEmpty()) {
                                        // Calculate total budget from line items
                                        val amt = newDeptLineItems.sumOf { it.total }
                                        departments = departments + Pair(trimmedDeptName, amt)
                                        newDeptName = ""
                                        newDeptContractorMode = ContractorMode.LABOUR_ONLY
                                        newDeptLineItems = mutableListOf()
                                        showAddDeptDialog = false
                                    }
                                },
                                enabled = newDeptName.isNotBlank()
                            ) {
                                Text("Create", color = if (newDeptName.isNotBlank()) Color(0xFF007AFF) else Color(0xFFC7C7CC))
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = {
                                    showAddDeptDialog = false
                                    newDeptName = ""
                                    newDeptContractorMode = ContractorMode.LABOUR_ONLY
                                    newDeptLineItems = mutableListOf()
                                }
                            ) {
                                Text("Cancel", color = Color(0xFF007AFF))
                            }
                        }
                    )
                }
                
                // Department list
                if (departments.isNotEmpty()) {
                    departments.forEachIndexed { index, dept ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = dept.first,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = FormatUtils.formatCurrencyWithoutDecimals(dept.second),
                                        color = Color.Gray,
                                        fontSize = 14.sp
                                    )
                                }
                                IconButton(onClick = {
                                    departments = departments.filterIndexed { idx, _ -> idx != index }
                                }) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Remove",
                                        tint = Color(0xFFD32F2F)
                                    )
                                }
                            }
                        }
                    }
                    
                    // Total Budget Display
                    val totalBudget = departments.sumOf { it.second }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                        shape = RoundedCornerShape(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Total Phase Budget",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                            Text(
                                text = FormatUtils.formatCurrencyWithoutDecimals(totalBudget),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1976D2)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
    
    // Start Date Picker
    if (showStartDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                startDate = selectedDate
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
            datePickerState = startDatePickerState,
            title = "Select Start Date"
        )
    }
    
    // End Date Picker
    if (showEndDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                if (startDate == null || selectedDate.time >= startDate!!.time) {
                    endDate = selectedDate
                } else {
                    android.widget.Toast.makeText(context, "End Date must be on or after Start Date", android.widget.Toast.LENGTH_SHORT).show()
                }
                showEndDatePicker = false
            },
            onDismiss = { showEndDatePicker = false },
            datePickerState = endDatePickerState,
            title = "Select End Date"
        )
    }
}

// Edit Phase Bottom Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditPhaseBottomSheet(
    projectId: String,
    phaseId: String,
    currentPhaseName: String,
    currentStartDate: String?,
    currentEndDate: String?,
    onDismiss: () -> Unit,
    onPhaseUpdated: () -> Unit,
    approverProjectViewModel: ApproverProjectViewModel
) {
    val context = LocalContext.current
    var phaseName by remember { mutableStateOf(currentPhaseName) }
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    val startDatePickerState = rememberDatePickerState()
    val endDatePickerState = rememberDatePickerState()
    
    val dateFormatter = remember { java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()) }
    
    // Initialize dates from current values
    LaunchedEffect(currentStartDate, currentEndDate) {
        if (currentStartDate != null) {
            try {
                startDate = dateFormatter.parse(currentStartDate)
            } catch (e: Exception) {
                // Ignore parse errors
            }
        }
        if (currentEndDate != null) {
            try {
                endDate = dateFormatter.parse(currentEndDate)
            } catch (e: Exception) {
                // Ignore parse errors
            }
        }
    }
    
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header with Cancel, Title, and Save
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = Color(0xFF007AFF))
                }
                Text(
                    text = "Edit Phase",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                val isSaveEnabled = phaseName.isNotBlank() && 
                    startDate != null && 
                    endDate != null && 
                    endDate!!.time >= startDate!!.time
                TextButton(
                    onClick = {
                        if (isSaveEnabled) {
                            approverProjectViewModel.updatePhaseDetails(
                                projectId = projectId,
                                phaseId = phaseId,
                                phaseName = phaseName.trim(),
                                startDate = dateFormatter.format(startDate!!),
                                endDate = dateFormatter.format(endDate!!)
                            )
                            android.widget.Toast.makeText(context, "Phase updated successfully", android.widget.Toast.LENGTH_SHORT).show()
                            onPhaseUpdated()
                        }
                    },
                    enabled = isSaveEnabled
                ) {
                    Text(
                        "Save",
                        color = if (isSaveEnabled) Color(0xFF007AFF) else Color(0xFFC7C7CC)
                    )
                }
            }
            
            Divider(color = Color(0xFFE5E5EA), thickness = 1.dp)
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Phase Name
                OutlinedTextField(
                    value = phaseName,
                    onValueChange = { phaseName = it },
                    label = { Text("Phase Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // Start Date
                OutlinedTextField(
                    value = startDate?.let { dateFormatter.format(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Start Date *") },
                    trailingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = "Select Date",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.clickable { showStartDatePicker = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStartDatePicker = true },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // End Date
                OutlinedTextField(
                    value = endDate?.let { dateFormatter.format(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("End Date *") },
                    trailingIcon = {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = "Select Date",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.clickable { showEndDatePicker = true }
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEndDatePicker = true },
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // Error if end date is before start date
                if (endDate != null && startDate != null && endDate!!.time < startDate!!.time) {
                    Text(
                        text = "End Date must be on or after Start Date",
                        color = Color(0xFFD32F2F),
                        fontSize = 12.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
    
    // Start Date Picker
    if (showStartDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                startDate = selectedDate
                showStartDatePicker = false
            },
            onDismiss = { showStartDatePicker = false },
            datePickerState = startDatePickerState,
            title = "Select Start Date"
        )
    }
    
    // End Date Picker
    if (showEndDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                if (startDate == null || selectedDate.time >= startDate!!.time) {
                    endDate = selectedDate
                } else {
                    android.widget.Toast.makeText(context, "End Date must be on or after Start Date", android.widget.Toast.LENGTH_SHORT).show()
                }
                showEndDatePicker = false
            },
            onDismiss = { showEndDatePicker = false },
            datePickerState = endDatePickerState,
            title = "Select End Date"
        )
    }
}

// User Expenses Bottom Sheet
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserExpensesBottomSheet(
    user: User,
    projectId: String,
    onDismiss: () -> Unit
) {
    val expenseViewModel: ExpenseViewModel = hiltViewModel()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf<ExpenseStatus?>(null) }
    
    var expenses by remember { mutableStateOf<List<Expense>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    
    // Collect expenses from viewmodel
    val allExpenses by expenseViewModel.expenses.collectAsState()
    
    // Load user expenses for the project
    LaunchedEffect(user.phone, projectId) {
        isLoading = true
        scope.launch {
            try {
                expenseViewModel.loadUserExpensesForProjectDirect(projectId, user.phone)
                // Wait a bit for the state to update
                kotlinx.coroutines.delay(500)
            } catch (e: Exception) {
                // Error handled
            }
        }
    }
    
    // Update expenses when allExpenses changes
    LaunchedEffect(allExpenses, user.phone) {
        expenses = allExpenses.filter { it.userId == user.phone || it.userName == user.name }
        isLoading = false
    }
    
    // Calculate summary
    val totalExpenses = expenses.size
    val totalAmount = expenses.sumOf { it.amount }
    val approvedAmount = expenses.filter { it.status == ExpenseStatus.APPROVED }.sumOf { it.amount }
    val pendingAmount = expenses.filter { it.status == ExpenseStatus.PENDING }.sumOf { it.amount }
    val rejectedAmount = expenses.filter { it.status == ExpenseStatus.REJECTED }.sumOf { it.amount }
    
    // Filter expenses
    val filteredExpenses = remember(expenses, searchQuery, selectedStatus) {
        expenses.filter { expense ->
            val statusMatch = selectedStatus == null || expense.status == selectedStatus
            val searchMatch = searchQuery.isEmpty() ||
                expense.description.contains(searchQuery, ignoreCase = true) ||
                expense.amount.toString().contains(searchQuery, ignoreCase = true) ||
                expense.category.contains(searchQuery, ignoreCase = true)
            statusMatch && searchMatch
        }
    }
    
    // Get user initial for avatar
    val userInitial = user.name.take(1).uppercase().ifEmpty { "U" }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F7),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .background(
                        color = Color(0xFFC6C6C8),
                        shape = RoundedCornerShape(2.dp)
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(horizontal = 16.dp)
                .padding(top = 8.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header with Done button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Done",
                        fontSize = 17.sp,
                        color = Color(0xFF007AFF),
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search expenses by amount, description, de...", fontSize = 14.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = Color(0xFF999999)
                    )
                },
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF007AFF),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                singleLine = true
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // User Avatar and Name
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar - Light blue background with dark blue letter
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE3F2FD)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = userInitial,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1976D2)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // User Name
                TruncatedTextWithPopup(
                    text = user.name.ifEmpty { "Unknown User" },
                    maxLength = 10,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Summary Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Total Expenses Count
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = totalExpenses.toString(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Total",
                        fontSize = 14.sp,
                        color = Color(0xFF999999)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Total Amount
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = FormatUtils.formatCurrency(totalAmount),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Total Amount",
                        fontSize = 14.sp,
                        color = Color(0xFF999999)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Status Breakdown Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Approved Chip
                StatusChip(
                    modifier = Modifier.weight(1f),
                    status = "Approved",
                    amount = approvedAmount,
                    color = Color(0xFF4CAF50),
                    backgroundColor = Color(0xFFE8F5E9),
                    isSelected = selectedStatus == ExpenseStatus.APPROVED,
                    onClick = {
                        selectedStatus = if (selectedStatus == ExpenseStatus.APPROVED) null else ExpenseStatus.APPROVED
                    }
                )
                
                // Pending Chip
                StatusChip(
                    modifier = Modifier.weight(1f),
                    status = "Pending",
                    amount = pendingAmount,
                    color = Color(0xFFFF9800),
                    backgroundColor = Color(0xFFFFF3E0),
                    isSelected = selectedStatus == ExpenseStatus.PENDING,
                    onClick = {
                        selectedStatus = if (selectedStatus == ExpenseStatus.PENDING) null else ExpenseStatus.PENDING
                    }
                )
                
                // Rejected Chip
                StatusChip(
                    modifier = Modifier.weight(1f),
                    status = "Rejected",
                    amount = rejectedAmount,
                    color = Color(0xFFF44336),
                    backgroundColor = Color(0xFFFFEBEE),
                    isSelected = selectedStatus == ExpenseStatus.REJECTED,
                    onClick = {
                        selectedStatus = if (selectedStatus == ExpenseStatus.REJECTED) null else ExpenseStatus.REJECTED
                    }
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Expense List
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF4285F4))
                }
            } else if (filteredExpenses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No expenses found",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredExpenses) { expense ->
                        UserExpenseCard(expense = expense)
                    }
                }
            }
        }
    }
}

// Status Chip Component
@Composable
private fun StatusChip(
    modifier: Modifier = Modifier,
    status: String,
    amount: Double,
    color: Color,
    backgroundColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = backgroundColor
        ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = status,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = FormatUtils.formatCurrency(amount),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

// User Expense Card Component
@Composable
private fun UserExpenseCard(expense: Expense) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            // Top Row - Status and Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Status Chip
                StatusBadge(status = expense.status)
                
                // Amount
                Text(
                    text = FormatUtils.formatCurrency(expense.amount),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            // Description
            TruncatedTextWithPopup(
                text = expense.description.ifEmpty { expense.category },
                maxLength = 10,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Department
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = Color(0xFF999999),
                    modifier = Modifier.size(14.dp)
                )
                TruncatedTextWithPopup(
                    text = expense.department.ifEmpty { "No Department" },
                    maxLength = 10,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF999999)
                )
            }
            
            Spacer(modifier = Modifier.height(6.dp))
            
            // Sub Category
            if (expense.category.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        tint = Color(0xFF999999),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Sub Category: ${expense.category}",
                        fontSize = 13.sp,
                        color = Color(0xFF999999)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            
            // Submitted By
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color(0xFF999999),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Submitted by: ${expense.userName.ifEmpty { "Unknown" }}",
                    fontSize = 13.sp,
                    color = Color(0xFF999999)
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Date & Time
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DateRange,
                    contentDescription = null,
                    tint = Color(0xFF999999),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = formatExpenseDate(expense.date),
                    fontSize = 13.sp,
                    color = Color(0xFF999999)
                )
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            // Payment Method with Icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Icons for payment proof and attachment
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val context = LocalContext.current
                    
                    // Payment Proof Icon (if exists)
                    if (expense.paymentProofUrl.isNotEmpty()) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = "Payment Proof",
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    com.deeksha.avr.utils.ImageUriHelper.openFirebaseStorageFile(
                                        context = context,
                                        storageUrl = expense.paymentProofUrl,
                                        fileName = expense.paymentProofFileName,
                                        onError = { error ->
                                            android.widget.Toast.makeText(
                                                context,
                                                "Error: $error",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                        )
                    }
                    
                    // Attachment Icon (if exists)
                    if (expense.attachmentUrl.isNotEmpty()) {
                        val attachmentIcon = if (expense.attachmentFileName.contains(".jpg", ignoreCase = true) ||
                            expense.attachmentFileName.contains(".jpeg", ignoreCase = true) ||
                            expense.attachmentFileName.contains(".png", ignoreCase = true) ||
                            expense.attachmentFileName.contains("image", ignoreCase = true)) {
                            Icons.Default.Image
                        } else {
                            Icons.Default.Description
                        }
                        
                        val attachmentColor = if (attachmentIcon == Icons.Default.Image) {
                            Color(0xFF4CAF50)
                        } else {
                            Color(0xFF2196F3)
                        }
                        
                        Icon(
                            attachmentIcon,
                            contentDescription = "Attachment",
                            tint = attachmentColor,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable {
                                    com.deeksha.avr.utils.ImageUriHelper.openFirebaseStorageFile(
                                        context = context,
                                        storageUrl = expense.attachmentUrl,
                                        fileName = expense.attachmentFileName,
                                        onError = { error ->
                                            android.widget.Toast.makeText(
                                                context,
                                                "Error: $error",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    )
                                }
                        )
                    }
                }
                
                PaymentMethodChip(modeOfPayment = expense.modeOfPayment)
            }
        }
    }
}

// Status Badge Component
@Composable
private fun StatusBadge(status: ExpenseStatus) {
    val (text, color, backgroundColor) = when (status) {
        ExpenseStatus.APPROVED -> Triple("Approved", Color(0xFF4CAF50), Color(0xFFE8F5E9))
        ExpenseStatus.PENDING -> Triple("Pending", Color(0xFFFF9800), Color(0xFFFFF3E0))
        ExpenseStatus.REJECTED -> Triple("Rejected", Color(0xFFF44336), Color(0xFFFFEBEE))
        else -> Triple("Draft", Color.Gray, Color(0xFFF5F5F5))
    }
    
    Card(
        colors = CardDefaults.cardColors(containerColor = backgroundColor),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = color
            )
        }
    }
}

// Payment Method Chip Component
@Composable
private fun PaymentMethodChip(modeOfPayment: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = when (modeOfPayment.lowercase()) {
                    "cash" -> "By cash"
                    "upi" -> "By UPI"
                    "check" -> "By Cheque"
                    else -> "By ${modeOfPayment}"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF1976D2)
            )
        }
    }
}

// Helper function to format expense date
private fun formatExpenseDate(timestamp: com.google.firebase.Timestamp?): String {
    if (timestamp == null) return "No date"
    val date = timestamp.toDate()
    val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy 'at' h:mm a", java.util.Locale.US)
    return dateFormat.format(date)
}
