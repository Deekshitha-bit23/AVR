package com.deeksha.avr.ui.view.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.DpOffset
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.Expense
import com.deeksha.avr.model.ExpenseStatus
import com.deeksha.avr.viewmodel.ExpenseViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.model.AuthState
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.model.ExpenseNotificationSummary
import com.deeksha.avr.navigation.Screen
import java.text.NumberFormat
import java.util.*
import com.deeksha.avr.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.Calendar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DatePickerState
import androidx.compose.ui.platform.LocalContext
import java.util.Date
import com.deeksha.avr.ui.view.user.RequestStatusBottomSheet
import com.deeksha.avr.model.User
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.util.Log
import androidx.compose.ui.text.style.TextOverflow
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
    modifier: Modifier = Modifier
) {
    var showPopup by remember { mutableStateOf(false) }
    val shouldTruncate = text.length > maxLength
    val displayText = if (shouldTruncate) text.take(maxLength) else text
    
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = displayText,
            fontSize = fontSize,
            fontWeight = fontWeight,
            color = color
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
fun ExpenseListScreen(
    project: Project,
    onNavigateBack: () -> Unit,
    onAddExpense: () -> Unit,
    onTrackSubmissions: () -> Unit = {},
    onNavigateToNotifications: (String) -> Unit = {},
    onShowAllExpenses: () -> Unit = {},
    expenseViewModel: ExpenseViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    navController: NavController
) {
    val expenseSummary by expenseViewModel.expenseSummary.collectAsState()
    val expenses by expenseViewModel.expenses.collectAsState()
    val isLoading by expenseViewModel.isLoading.collectAsState()
    val error by expenseViewModel.error.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val phases by expenseViewModel.phases.collectAsState()
    
    // Project-specific notifications
    val notifications by notificationViewModel.notifications.collectAsState()
    val notificationBadge by notificationViewModel.notificationBadge.collectAsState()
    
    // Filter notifications for this project
    val projectNotifications = notifications.filter { it.projectId == project.id }
    val projectNotificationBadge = remember(projectNotifications) {
        val unreadCount = projectNotifications.count { !it.isRead }
        com.deeksha.avr.model.NotificationBadge(
            count = unreadCount,
            hasUnread = unreadCount > 0
        )
    }
    
    val projectExpenseStatusSummary = remember(projectNotifications) {
        val approvedCount = projectNotifications.count { 
            it.type == com.deeksha.avr.model.NotificationType.EXPENSE_APPROVED && !it.isRead 
        }
        val rejectedCount = projectNotifications.count { 
            it.type == com.deeksha.avr.model.NotificationType.EXPENSE_REJECTED && !it.isRead 
        }
        val submittedCount = projectNotifications.count { 
            it.type == com.deeksha.avr.model.NotificationType.EXPENSE_SUBMITTED && !it.isRead 
        }
        
        ExpenseNotificationSummary(
            approvedCount = approvedCount,
            rejectedCount = rejectedCount,
            submittedCount = submittedCount,
            totalUnread = projectNotifications.count { !it.isRead },
            hasUpdates = projectNotifications.any { !it.isRead }
        )
    }
    
    LaunchedEffect(project.id) {
        val projectId = project.id ?: return@LaunchedEffect
        expenseViewModel.loadProjectExpenses(projectId)
        expenseViewModel.setSelectedProject(project)
        // Initialize notifications for this user
        authState.user?.uid?.let { userId ->
            notificationViewModel.loadNotifications(userId)
        }
    }
    
    // Check if project is suspended
    val isProjectSuspended = remember(project.isSuspended, project.suspensionDate) {
        if (project.isSuspended == true && !project.suspensionDate.isNullOrBlank()) {
            try {
                val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                dateFormatter.isLenient = false
                val suspensionDate = dateFormatter.parse(project.suspensionDate)
                
                if (suspensionDate != null) {
                    val today = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.time
                    
                    val suspensionDateAtMidnight = Calendar.getInstance().apply {
                        time = suspensionDate
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.time
                    
                    // If suspension date hasn't passed, project is suspended
                    today.time <= suspensionDateAtMidnight.time
                } else {
                    false
                }
            } catch (e: Exception) {
                false
            }
        } else {
            false
        }
    }
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF8F8F8))
        ) {
            // Top Bar - iOS style
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.Black
                        )
                    }
                    Text(
                        text = "Project Details",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                IconButton(onClick = { 
                    authState.user?.uid?.let { userId ->
                        project.id?.let { onNavigateToNotifications(it) }
                    }
                }) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = Color.Black
                    )
                }
            }
            
            // Project Suspended Banner (blue bar with pause icon)
            if (isProjectSuspended) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color(0xFF007AFF)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Pause,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Project Suspended",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
            }
            
            // Recent Expenses - Show all expenses sorted by submittedAt (most recent first)
            val recentExpenses = remember(expenses) {
                expenses.sortedByDescending { 
                    it.submittedAt?.toDate()?.time ?: it.date?.toDate()?.time ?: 0L 
                }
            }
            
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
            // Project Header Card
            item {
                ProjectHeaderCard(project = project, expenses = expenses)
            }
            
            // Key Information Section
            item {
                KeyInformationCard(project = project, expenseSummary = expenseSummary)
            }
            
            // Project Manager and Team Size Card
            item {
                ManagerTeamCard(project = project)
            }
            
            // Phase Budget Breakdown
            item {
                PhaseBudgetBreakdownCard(
                    project = project,
                    phases = phases,
                    expenses = expenses,
                    authState = authState,
                    expenseViewModel = expenseViewModel,
                    navController = navController
                )
            }
            
            // Recent Expenses
            item {
                RecentExpensesCard(
                    expenses = recentExpenses.take(4),
                    totalExpensesCount = recentExpenses.size,
                    phases = phases,
                    onShowAll = onShowAllExpenses,
                    onNavigateToExpenseChat = { expenseId ->
                        navController.navigate(Screen.UserExpenseChat.createRoute(expenseId))
                    },
                    onEditExpense = { expenseId ->
                        navController.currentBackStackEntry?.savedStateHandle?.set("expenseId", expenseId)
                        navController.navigate(Screen.AddExpense.createRoute(project.id ?: ""))
                    }
                )
            }
            
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
        }
        
        // Floating Action Button - Full width (disabled if project is suspended)
        Surface(
            onClick = { if (!isProjectSuspended) onAddExpense() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            color = if (isProjectSuspended) Color(0xFFCCCCCC) else Color(0xFF007AFF),
            shape = RoundedCornerShape(16.dp),
            shadowElevation = if (isProjectSuspended) 0.dp else 8.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(vertical = 18.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = null,
                    tint = if (isProjectSuspended) Color(0xFF999999) else Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Add New Expense",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isProjectSuspended) Color(0xFF999999) else Color.White
                )
            }
        }
    }
}

@Composable
fun ProjectHeaderCard(project: Project, expenses: List<Expense> = emptyList()) {
    val scope = rememberCoroutineScope()
    var approverUser by remember { mutableStateOf<User?>(null) }
    val authViewModel: AuthViewModel = hiltViewModel()
    
    // Fetch approver user details
    LaunchedEffect(project.managerId, project.managerIds) {
        val managerId = project.managerId ?: project.managerIds.firstOrNull()
        if (managerId != null && managerId.isNotEmpty()) {
            scope.launch {
                try {
                    approverUser = authViewModel.getUserByPhoneNumber(managerId)
                } catch (e: Exception) {
                    Log.e("ProjectHeaderCard", "Error loading approver: ${e.message}")
                }
            }
        }
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Check if project is suspended (using same logic as ExpenseListScreen)
            val isProjectSuspended = remember(project.isSuspended, project.suspensionDate) {
                if (project.isSuspended == true && !project.suspensionDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        dateFormatter.isLenient = false
                        val suspensionDate = dateFormatter.parse(project.suspensionDate)
                        
                        if (suspensionDate != null) {
                            val today = Calendar.getInstance().apply {
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.time
                            
                            val suspensionDateAtMidnight = Calendar.getInstance().apply {
                                time = suspensionDate
                                set(Calendar.HOUR_OF_DAY, 0)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.time
                            
                            // If suspension date hasn't passed, project is suspended
                            today.time <= suspensionDateAtMidnight.time
                        } else {
                            false
                        }
                    } catch (e: Exception) {
                        false
                    }
                } else {
                    false
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = project.name,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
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
                
                // Status badge: Show Draft if no expenses have been added, otherwise use project status
                val hasNoExpenses = expenses.isEmpty()
                val baseStatus = if (hasNoExpenses) "DRAFT" else (maintenanceStatus ?: project.status)
                val isDraft = baseStatus == "DRAFT"
                val isLocked = baseStatus == "LOCKED"
                val isInReview = baseStatus == "IN REVIEW"
                val isReviewRejected = baseStatus == "REVIEW REJECTED"
                val isCompleted = baseStatus == "COMPLETED"
                // Use isProjectSuspended for suspended status
                val isSuspended = isProjectSuspended
                // Maintenance: maintenance date is set and hasn't passed yet
                val isMaintenance = baseStatus == "MAINTENANCE"
                
                // For suspended projects, show light red chip with white text
                if (isSuspended) {
                    Column(
                        horizontalAlignment = Alignment.End
                    ) {
                        Surface(
                            color = Color(0xFFEF5350), // Light red background
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = "SUSPENDED",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                } else {
                    val statusColor = when {
                        isDraft -> Color(0xFFFF9800)
                        isLocked -> Color(0xFF9C27B0)
                        isInReview -> Color(0xFF9C27B0) // Purple for IN REVIEW
                        isReviewRejected -> Color(0xFFF44336) // Red for REVIEW REJECTED
                        isCompleted -> Color(0xFF9E9E9E) // Gray for Completed
                        isMaintenance -> Color(0xFFFFC107) // Amber for Maintenance
                        else -> Color(0xFF34C759)
                    }
                    val statusBgColor = when {
                        isDraft -> Color(0xFFFFF3E0)
                        isLocked -> Color(0xFFF3E5F5)
                        isInReview -> Color(0xFFF3E5F5) // Purple background for IN REVIEW
                        isReviewRejected -> Color(0xFFFFEBEE) // Red background for REVIEW REJECTED
                        isCompleted -> Color(0xFFF5F5F5) // Light gray background for Completed
                        isMaintenance -> Color(0xFFFFF8E1) // Light amber background for Maintenance
                        else -> Color(0xFFE8F5E9)
                    }
                    val statusText = when {
                        isDraft -> "Draft"
                        isLocked -> "Locked"
                        isInReview -> "IN REVIEW"
                        isReviewRejected -> "REVIEW REJECTED"
                        isCompleted -> "Completed"
                        isMaintenance -> "Maintenance"
                        else -> "Active"
                    }
                    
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
                                    .background(statusColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusText,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = statusColor
                            )
                        }
                    }
                }
            }
            
            // Show suspension reason with yellow warning icon below the chip if suspended (right aligned)
            if (isProjectSuspended && !project.suspensionReason.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFFFC107), // Yellow color
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = project.suspensionReason,
                        fontSize = 12.sp,
                        color = Color(0xFF424242),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // First row: PROJECT MANAGER label on right
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(0.dp))
                
                // PROJECT MANAGER label on the right
                Text(
                    text = "PROJECT MANAGER",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.weight(1f),
                    textAlign = androidx.compose.ui.text.style.TextAlign.End
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Second row: Location icon + name on left, Project Manager name on right (aligned horizontally)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Location icon + name on the left
                if (project.location.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(16.dp)
                        )
                    Text(
                        text = project.location,
                        fontSize = 15.sp,
                            color = Color.Gray
                    )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                
                // Project Manager name on the right
                if (approverUser != null) {
                    Text(
                        text = approverUser!!.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                } else {
                    val managerId = project.managerId ?: project.managerIds.firstOrNull()
                    if (managerId != null && managerId.isNotEmpty()) {
                        Text(
                            text = managerId,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    } else {
                        Text(
                            text = "Not assigned",
                            fontSize = 15.sp,
                            color = Color.Gray,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Third row: Client icon + name on left, Project Manager phone on right (aligned horizontally)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Client icon + name on the left
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Business,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                Text(
                    text = project.client.ifEmpty { "Not specified" },
                    fontSize = 15.sp,
                        color = Color.Gray
                )
                }
                
                // Project Manager phone on the right
                if (approverUser != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = approverUser!!.phone,
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun KeyInformationCard(
    project: Project,
    expenseSummary: com.deeksha.avr.model.ExpenseSummary
) {
    val approvedExpenses = expenseSummary.totalExpenses
    val remainingBudget = project.budget - approvedExpenses
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "KEY INFORMATION",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                letterSpacing = 0.5.sp
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Total Budget
            InfoRow(
                icon = Icons.Default.CheckCircle,
                iconColor = Color(0xFF34C759),
                iconBgColor = Color(0xFF34C759).copy(alpha = 0.15f),
                label = "TOTAL BUDGET",
                value = FormatUtils.formatCurrency(project.budget)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Approved Expenses
            InfoRow(
                icon = Icons.Default.CheckCircle,
                iconColor = Color(0xFF007AFF),
                iconBgColor = Color(0xFF007AFF).copy(alpha = 0.15f),
                label = "APPROVED EXPENSES",
                value = FormatUtils.formatCurrency(approvedExpenses)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Remaining Budget
            InfoRow(
                icon = Icons.Default.Remove,
                iconColor = Color(0xFFFF9500),
                iconBgColor = Color(0xFFFF9500).copy(alpha = 0.15f),
                label = "REMAINING BUDGET",
                value = FormatUtils.formatCurrency(remainingBudget)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Project Timeline
            if (project.startDate != null && project.endDate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFFAF52DE).copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color(0xFFAF52DE),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = "PROJECT TIMELINE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${project.startDate ?: "N/A"} - ${project.endDate ?: "N/A"}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconColor: Color,
    iconBgColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(iconBgColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}

@Composable
fun ManagerTeamCard(project: Project) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Project Manager
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFFAF52DE).copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFFAF52DE),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "PROJECT MANAGER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = project.managerId ?: project.managerIds.firstOrNull() ?: "N/A",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Team Size
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(0xFF007AFF).copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = Color(0xFF007AFF),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "TEAM SIZE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${project.teamMembers.size} members",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
fun DepartmentBudgetCard(
    project: Project,
    expenseSummary: com.deeksha.avr.model.ExpenseSummary,
    expenses: List<Expense>
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "DEPARTMENT BUDGET BREAKDOWN",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Gray,
                letterSpacing = 0.5.sp
            )
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Show department budgets
            project.departmentBudgets?.forEach { (deptName, budget) ->
                // Calculate total approved expenses for this department
                val spent = expenses
                    .filter { it.department == deptName && it.status == ExpenseStatus.APPROVED }
                    .sumOf { it.amount }
                
                val remaining = budget - spent
                val utilization = if (budget > 0) (spent / budget * 100) else 0.0
                
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = deptName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "ALLOCATED",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = FormatUtils.formatCurrency(budget),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "APPROVED",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = FormatUtils.formatCurrency(spent),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF007AFF)
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "REMAINING",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = FormatUtils.formatCurrency(remaining),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF34C759)
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Text(
                        text = "${String.format("%.2f", utilization)}% utilized",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    // Utilization bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFFE0E0E0))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(((utilization.coerceIn(0.0, 100.0)) / 100.0).toFloat())
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF2196F3))
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
            
            // If no department budgets, show general budget
            if (project.departmentBudgets?.isEmpty() != false) {
                val budget = project.budget
                // Calculate total approved expenses
                val spent = expenses
                    .filter { it.status == ExpenseStatus.APPROVED }
                    .sumOf { it.amount }
                val remaining = budget - spent
                val utilization = if (budget > 0) (spent / budget * 100) else 0.0
                
                Text(
                    text = "General",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ALLOCATED",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrency(budget),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "APPROVED",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrency(spent),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF007AFF)
                        )
                    }
                    
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "REMAINING",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = FormatUtils.formatCurrency(remaining),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF34C759)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "${String.format("%.2f", utilization)}% utilized",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                // Utilization bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFE0E0E0))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(((utilization.coerceIn(0.0, 100.0)) / 100.0).toFloat())
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF2196F3))
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhaseBudgetBreakdownCard(
    project: Project,
    phases: List<com.deeksha.avr.model.Phase>,
    expenses: List<Expense>,
    authState: AuthState,
    expenseViewModel: ExpenseViewModel,
    navController: NavController
) {
    var showAllPhases by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    // Filter to show only current and expired phases
    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
    val today = java.util.Calendar.getInstance()
    today.set(java.util.Calendar.HOUR_OF_DAY, 0)
    today.set(java.util.Calendar.MINUTE, 0)
    today.set(java.util.Calendar.SECOND, 0)
    today.set(java.util.Calendar.MILLISECOND, 0)
    val todayDate = today.time
    
    // Filter phases for overview: only show enabled phases that are active (current, not expired)
    val filteredPhases = remember(phases, todayDate) {
        phases.filter { phase ->
            // Only show enabled phases in overview
            if (!phase.isEnabled) return@filter false
            
            try {
                val end = phase.endDate?.let { sdf.parse(it) }
                val start = phase.startDate?.let { sdf.parse(it) }
                
                when {
                    end != null -> {
                        val endCal = java.util.Calendar.getInstance()
                        endCal.time = end
                        endCal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                        endCal.set(java.util.Calendar.MINUTE, 0)
                        endCal.set(java.util.Calendar.SECOND, 0)
                        endCal.set(java.util.Calendar.MILLISECOND, 0)
                        val isExpired = endCal.time.before(todayDate)
                        
                        if (isExpired) {
                            false // Don't show expired phases in overview
                        } else {
                            // Current: endDate >= today and startDate <= today
                            val isCurrent = if (start != null) {
                                val startCal = java.util.Calendar.getInstance()
                                startCal.time = start
                                startCal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                                startCal.set(java.util.Calendar.MINUTE, 0)
                                startCal.set(java.util.Calendar.SECOND, 0)
                                startCal.set(java.util.Calendar.MILLISECOND, 0)
                                !startCal.time.after(todayDate)
                            } else {
                                true // No start date, consider current
                            }
                            isCurrent
                        }
                    }
                    start != null -> {
                        // No end date, check if started (current, not future)
                        val startCal = java.util.Calendar.getInstance()
                        startCal.time = start
                        startCal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                        startCal.set(java.util.Calendar.MINUTE, 0)
                        startCal.set(java.util.Calendar.SECOND, 0)
                        startCal.set(java.util.Calendar.MILLISECOND, 0)
                        !startCal.time.after(todayDate) // Started or current
                    }
                    else -> true // No dates, show it
                }
            } catch (_: Exception) { true }
        }
    }
    
    // Show only first 3 enabled phases in the card
    val phasesToShow = filteredPhases.take(3)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PHASE BUDGET BREAKDOWN",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray,
                    letterSpacing = 0.5.sp
                )
                
                // Always show "View All Phases" button if there are any phases (enabled or disabled)
                if (phases.isNotEmpty()) {
                    TextButton(onClick = { showAllPhases = true }) {
                        Text(
                            text = "View All Phases",
                            fontSize = 13.sp,
                            color = Color(0xFF007AFF),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            if (phasesToShow.isEmpty()) {
                Text(
                    text = "No phases available",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                phasesToShow.forEachIndexed { index, phase ->
                    PhaseBudgetItem(
                        phase = phase,
                        expenses = expenses,
                        project = project,
                        authState = authState,
                        expenseViewModel = expenseViewModel,
                        navController = navController
                    )
                    if (index < phasesToShow.size - 1) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }
    
    // View All Phases Modal
    if (showAllPhases) {
        // Separate current and expired phases
        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        val today = java.util.Calendar.getInstance()
        today.set(java.util.Calendar.HOUR_OF_DAY, 0)
        today.set(java.util.Calendar.MINUTE, 0)
        today.set(java.util.Calendar.SECOND, 0)
        today.set(java.util.Calendar.MILLISECOND, 0)
        val todayDate = today.time
        
        // For "View All Phases", show only active and expired phases (exclude disabled phases)
        val (currentPhases, expiredPhases) = remember(phases, todayDate) {
            // Filter out disabled phases first
            val enabledPhases = phases.filter { phase -> phase.isEnabled }
            
            enabledPhases.partition { phase ->
                try {
                    val end = phase.endDate?.let { sdf.parse(it) }
                    if (end != null) {
                        val endCal = java.util.Calendar.getInstance()
                        endCal.time = end
                        endCal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                        endCal.set(java.util.Calendar.MINUTE, 0)
                        endCal.set(java.util.Calendar.SECOND, 0)
                        endCal.set(java.util.Calendar.MILLISECOND, 0)
                        !endCal.time.before(todayDate) // Not expired
                    } else {
                        true // No end date, consider current
                    }
                } catch (_: Exception) { true }
            }
        }
        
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
                // Header with Done button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(48.dp))
                    Text(
                        text = "All Phases",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111111),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center
                    )
                    TextButton(onClick = { showAllPhases = false }) {
                        Text(
                            text = "Done",
                            fontSize = 17.sp,
                            color = Color(0xFF007AFF),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Current Phases Section
                if (currentPhases.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "CURRENT PHASES",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111111),
                            letterSpacing = 0.5.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    currentPhases.forEachIndexed { idx, phase ->
                        PhaseBudgetItemForModal(
                            phase = phase,
                            expenses = expenses,
                            isCurrent = true
                        )
                        if (idx < currentPhases.size - 1) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                    
                    if (expiredPhases.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
                
                // Expired Phases Section
                if (expiredPhases.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "EXPIRED PHASES",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111111),
                            letterSpacing = 0.5.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    expiredPhases.forEachIndexed { idx, phase ->
                        PhaseBudgetItemForModal(
                            phase = phase,
                            expenses = expenses,
                            isCurrent = false
                        )
                        if (idx < expiredPhases.size - 1) {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }
                
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun PhaseBudgetItem(
    phase: com.deeksha.avr.model.Phase,
    expenses: List<Expense>,
    project: Project,
    authState: AuthState,
    expenseViewModel: ExpenseViewModel,
    navController: NavController
) {
    var isExpanded by remember { mutableStateOf(false) }
    var showDepartments by remember { mutableStateOf(false) } // Departments closed by default
    var showMenu by remember { mutableStateOf(false) }
    var showRequestOverrideSheet by remember { mutableStateOf(false) }
    var showRequestStatusSheet by remember { mutableStateOf(false) }
    
    // Filter out deleted departments (marked as anonymous)
    val validDepartments = remember(phase.departments, phase.isanonymous) {
        phase.departments.filter { (deptName, _) ->
            // Only include departments that are NOT marked as anonymous (deleted)
            phase.isanonymous[deptName] != true
        }
    }
    
    // Calculate phase budget and spending (only from valid departments)
    val phaseBudget = validDepartments.values.sum()
    val phaseExpenses = expenses.filter { 
        it.phaseId == phase.id && it.status == ExpenseStatus.APPROVED 
    }
    val phaseSpent = phaseExpenses.sumOf { it.amount }
    val phaseRemaining = phaseBudget - phaseSpent
    val phaseUtilization = if (phaseBudget > 0) (phaseSpent / phaseBudget * 100) else 0.0
    
    // Check if phase is current
    val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
    val today = java.util.Calendar.getInstance()
    today.set(java.util.Calendar.HOUR_OF_DAY, 0)
    today.set(java.util.Calendar.MINUTE, 0)
    today.set(java.util.Calendar.SECOND, 0)
    today.set(java.util.Calendar.MILLISECOND, 0)
    val todayDate = today.time
    
    val isCurrent = try {
        val end = phase.endDate?.let { sdf.parse(it) }
        if (end != null) {
            val endCal = java.util.Calendar.getInstance()
            endCal.time = end
            endCal.set(java.util.Calendar.HOUR_OF_DAY, 0)
            endCal.set(java.util.Calendar.MINUTE, 0)
            endCal.set(java.util.Calendar.SECOND, 0)
            endCal.set(java.util.Calendar.MILLISECOND, 0)
            !endCal.time.before(todayDate)
        } else {
            true
        }
    } catch (_: Exception) { true }
    
    // Format dates
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val formattedStartDate = phase.startDate?.let {
        try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = sdf.parse(it)
            date?.let { dateFormatter.format(it) } ?: it
        } catch (e: Exception) { it }
    } ?: "N/A"
    
    val formattedEndDate = phase.endDate?.let {
        try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val date = sdf.parse(it)
            date?.let { dateFormatter.format(it) } ?: it
        } catch (e: Exception) { it }
    } ?: "N/A"
    
    // Check if over budget
    val isOverBudget = phaseRemaining < 0
    val displayUtilization = if (phaseBudget > 0) {
        if (isOverBudget) {
            (phaseSpent / phaseBudget) * 100
        } else {
            phaseUtilization
        }
    } else 0.0
    
    // Check for Extended status
    var hasApprovedRequest by remember { mutableStateOf(false) }
    LaunchedEffect(phase.id, project.id) {
        if (project.id != null && phase.id.isNotEmpty()) {
            try {
                hasApprovedRequest = expenseViewModel.hasApprovedPhaseRequest(project.id!!, phase.id)
            } catch (e: Exception) {
                hasApprovedRequest = false
            }
        }
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Phase Name and Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TruncatedTextWithPopup(
                        text = phase.phaseName.ifEmpty { "Phase ${phase.phaseNumber}" },
                        maxLength = 10,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    // Active chip if phase is enabled and current
                    if (phase.isEnabled && isCurrent) {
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
                    
                    // Extended chip if phase has approved request
                    if (hasApprovedRequest) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFE0B2)),
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFFFF9800),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Extended",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFFFF9800)
                                )
                            }
                        }
                    }
                }
                
                // Three dots menu
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "More options",
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        offset = DpOffset(x = (-120).dp, y = 8.dp),
                        modifier = Modifier.background(Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color(0xFF007AFF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "See Request Status",
                                        fontSize = 16.sp,
                                        color = Color.Black
                                    )
                                }
                            },
                            onClick = {
                                showMenu = false
                                showRequestStatusSheet = true
                            }
                        )
                        
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color(0xFFD32F2F),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Request Override",
                                        fontSize = 16.sp,
                                        color = Color(0xFFD32F2F)
                                    )
                                }
                            },
                            onClick = {
                                showMenu = false
                                showRequestOverrideSheet = true
                            }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Dates
            Text(
                text = "Start: $formattedStartDate • End: $formattedEndDate",
                fontSize = 13.sp,
                color = Color.Gray
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // TOTAL BUDGET (Centered)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "TOTAL BUDGET",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = FormatUtils.formatCurrency(phaseBudget),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // APPROVED and REMAINING (Side by side)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // APPROVED
                Column {
                    Text(
                        text = "APPROVED",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(phaseSpent),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007AFF)
                    )
                }
                
                // REMAINING
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "REMAINING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(phaseRemaining),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverBudget) Color(0xFFFF3B30) else Color(0xFF34C759)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            // Budget Utilization Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (isOverBudget) Color(0xFFFF3B30) else Color(0xFFE0E0E0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(((displayUtilization.coerceIn(0.0, 200.0) / 200.0).coerceAtMost(1.0)).toFloat())
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (isOverBudget) Color(0xFFFF3B30) else Color(0xFF2196F3))
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Utilization text and Over budget warning
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${String.format("%.2f", displayUtilization)}% utilized",
                    fontSize = 13.sp,
                    color = Color.Gray
                )
                
                if (isOverBudget) {
                    Text(
                        text = "Over budget!",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFFF3B30)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            // Departments Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Departments (${validDepartments.size})",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                IconButton(
                    onClick = { showDepartments = !showDepartments },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = if (showDepartments) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showDepartments) "Collapse departments" else "Expand departments",
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            
            // Departments - Horizontal Scrolling (only show if expanded)
            if (showDepartments && validDepartments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(validDepartments.toList()) { (deptName, budget) ->
                    val deptExpenses = expenses.filter { 
                        it.department == deptName && 
                        it.phaseId == phase.id && 
                        it.status == ExpenseStatus.APPROVED 
                    }
                    val deptSpent = deptExpenses.sumOf { it.amount }
                    val deptRemaining = budget - deptSpent
                    val deptUtilization = if (budget > 0) (deptSpent / budget * 100) else 0.0
                    
                    Card(
                        modifier = Modifier
                            .width(230.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F8F8)),
                        shape = RoundedCornerShape(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            // Department name with blue dot
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = deptName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF007AFF))
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Total Budget row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Total Budget",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = FormatUtils.formatCurrency(budget),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                                
                                Spacer(modifier = Modifier.height(6.dp))
                                
                            // Approved row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Approved",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = FormatUtils.formatCurrency(deptSpent),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF007AFF)
                                )
                            }
                                
                                Spacer(modifier = Modifier.height(6.dp))
                                
                            // Remaining row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Remaining",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = FormatUtils.formatCurrency(deptRemaining),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF34C759)
                                )
                            }
                            
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Text(
                                text = "${String.format("%.2f", deptUtilization)}% utilized",
                                fontSize = 10.sp,
                                color = Color.Gray
                            )
                            
                            Spacer(modifier = Modifier.height(3.dp))
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(0xFFE0E0E0))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(((deptUtilization.coerceIn(0.0, 100.0)) / 100.0).toFloat())
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFF34C759))
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
    
    // Request Override Bottom Sheet
    if (showRequestOverrideSheet) {
        RequestOverrideBottomSheet(
            phase = phase,
            projectId = project.id ?: "",
            userPhoneNumber = authState.user?.phone ?: "",
            expenseViewModel = expenseViewModel,
            onDismiss = { showRequestOverrideSheet = false },
            onSendRequest = { description, extensionDate ->
                if (extensionDate != null && description.isNotBlank()) {
                    expenseViewModel.submitPhaseOverrideRequest(
                        projectId = project.id ?: "",
                        phaseId = phase.id,
                        reason = description,
                        extendedDate = extensionDate,
                        userPhoneNumber = authState.user?.phone ?: "",
                        phase = phase
                    )
                    // Don't close immediately - wait for success/error
                } else {
                    showRequestOverrideSheet = false
                }
            }
        )
    }
    
    // Request Status Bottom Sheet
    if (showRequestStatusSheet) {
        RequestStatusBottomSheet(
            phase = phase,
            projectId = project.id ?: "",
            userPhoneNumber = authState.user?.phone ?: "",
            expenseViewModel = expenseViewModel,
            onDismiss = { showRequestStatusSheet = false }
        )
    }
}

@Composable
private fun PhaseBudgetItemForModal(
    phase: com.deeksha.avr.model.Phase,
    expenses: List<Expense>,
    isCurrent: Boolean
) {
    var isExpanded by remember { mutableStateOf(false) }
    
    // Filter out deleted departments (marked as anonymous)
    val validDepartments = remember(phase.departments, phase.isanonymous) {
        phase.departments.filter { (deptName, _) ->
            // Only include departments that are NOT marked as anonymous (deleted)
            phase.isanonymous[deptName] != true
        }
    }
    
    // Calculate phase budget and spending (only from valid departments)
    val phaseBudget = validDepartments.values.sum()
    val phaseExpenses = expenses.filter { 
        it.phaseId == phase.id && it.status == ExpenseStatus.APPROVED 
    }
    val phaseSpent = phaseExpenses.sumOf { it.amount }
    val phaseRemaining = phaseBudget - phaseSpent
    val phaseUtilization = if (phaseBudget > 0) (phaseSpent / phaseBudget * 100) else 0.0
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Phase Header with In Progress chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TruncatedTextWithPopup(
                        text = phase.phaseName.ifEmpty { "Phase ${phase.phaseNumber}" },
                        maxLength = 10,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    // Active chip if phase is enabled and current
                    if (isCurrent && phase.isEnabled) {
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
                }
                
                // Small blue dot indicator
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF007AFF))
                )
            }
            
            // Phase Dates - Start Date and End Date
            if (phase.startDate != null || phase.endDate != null) {
                Spacer(modifier = Modifier.height(12.dp))
                
                // Format dates
                val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
                val formattedStartDate = phase.startDate?.let {
                    try {
                        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        val date = sdf.parse(it)
                        date?.let { dateFormatter.format(it) } ?: it
                    } catch (e: Exception) { it }
                } ?: "N/A"
                
                val formattedEndDate = phase.endDate?.let {
                    try {
                        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        val date = sdf.parse(it)
                        date?.let { dateFormatter.format(it) } ?: it
                    } catch (e: Exception) { it }
                } ?: "N/A"
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Start Date
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Start: $formattedStartDate",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                    
                    // End Date
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "End: $formattedEndDate",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Budget Information - TOTAL BUDGET, APPROVED, REMAINING
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "TOTAL BUDGET",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(phaseBudget),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "APPROVED",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(phaseSpent),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF007AFF)
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "REMAINING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(phaseRemaining),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF34C759)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Divider(color = Color(0xFFE5E5EA), thickness = 1.dp)
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "${String.format("%.2f", phaseUtilization)}% utilized",
                fontSize = 13.sp,
                color = Color.Gray
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Utilization bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFFE0E0E0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((phaseUtilization.coerceIn(0.0, 100.0) / 100.0).toFloat())
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFF2196F3))
                )
            }
            
            // Departments Section
            if (validDepartments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isExpanded = !isExpanded },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Departments (${validDepartments.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black
                    )
                    
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = Color(0xFF007AFF),
                        modifier = Modifier.size(20.dp)
                    )
                }
                
                // Expandable Department Details
                if (isExpanded) {
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        items(validDepartments.toList()) { (deptName, budget) ->
                            val deptExpenses = expenses.filter { 
                                it.department == deptName && 
                                it.phaseId == phase.id && 
                                it.status == ExpenseStatus.APPROVED 
                            }
                            val deptSpent = deptExpenses.sumOf { it.amount }
                            val deptRemaining = budget - deptSpent
                            val deptUtilization = if (budget > 0) (deptSpent / budget * 100) else 0.0
                            
                            Card(
                                modifier = Modifier
                                    .width(230.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F8F8)),
                                shape = RoundedCornerShape(8.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp)
                                ) {
                                    // Department name with blue dot
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = deptName,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF007AFF))
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    // Total Budget row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Total Budget",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = FormatUtils.formatCurrency(budget),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }
                                        
                                        Spacer(modifier = Modifier.height(6.dp))
                                        
                                    // Approved row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Approved",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = FormatUtils.formatCurrency(deptSpent),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF007AFF)
                                        )
                                    }
                                        
                                        Spacer(modifier = Modifier.height(6.dp))
                                        
                                    // Remaining row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Remaining",
                                            fontSize = 11.sp,
                                            color = Color.Gray
                                        )
                                        Text(
                                            text = FormatUtils.formatCurrency(deptRemaining),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF34C759)
                                        )
                                    }
                                    
                                    Spacer(modifier = Modifier.height(8.dp))
                                    
                                    Text(
                                        text = "${String.format("%.2f", deptUtilization)}% utilized",
                                        fontSize = 10.sp,
                                        color = Color.Gray
                                    )
                                    
                                    Spacer(modifier = Modifier.height(3.dp))
                                    
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(Color(0xFFE0E0E0))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(((deptUtilization.coerceIn(0.0, 100.0)) / 100.0).toFloat())
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(Color(0xFF34C759))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentExpensesCard(
    expenses: List<Expense>,
    totalExpensesCount: Int,
    phases: List<com.deeksha.avr.model.Phase> = emptyList(),
    onShowAll: () -> Unit,
    onNavigateToExpenseChat: (String) -> Unit = {},
    onEditExpense: (String) -> Unit = {}
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
            ) {
                Text(
                    text = "Recent Expenses",
                fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                color = Color(0xFF333333),
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            if (expenses.isEmpty()) {
                Text(
                    text = "No expenses yet",
                    fontSize = 15.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                expenses.forEach { expense ->
                    ExpenseRow(
                        expense = expense,
                        phases = phases,
                        onNavigateToChat = { onNavigateToExpenseChat(expense.id) },
                        onEditExpense = { expenseId ->
                            onEditExpense(expenseId)
                        }
                    )
                    if (expense != expenses.last()) {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                
                // View All Expenses link
                if (totalExpensesCount > expenses.size) {
                        Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "View All Expenses ($totalExpensesCount)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF007AFF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onShowAll() },
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseRow(
    expense: Expense,
    phases: List<com.deeksha.avr.model.Phase> = emptyList(),
    onNavigateToChat: () -> Unit = {},
    onEditExpense: (String) -> Unit = {}
) {
    val statusColor = when (expense.status) {
        ExpenseStatus.APPROVED -> Color(0xFF34C759) // Green
        ExpenseStatus.PENDING -> Color(0xFFFF9800) // Orange
        ExpenseStatus.REJECTED -> Color(0xFFFF3B30) // Red
        else -> Color(0xFF999999) // Gray
    }
    
    val formattedDate = FormatUtils.formatDateLong(expense.date)
    val paymentMethod = when (expense.modeOfPayment.lowercase()) {
        "cash" -> "By cash"
        "upi" -> "By UPI"
        "check" -> "By check"
        else -> if (expense.modeOfPayment.isNotEmpty()) "By ${expense.modeOfPayment}" else ""
    }
    
    // Get phase name from phases list using phaseId
    val phaseName = remember(expense.phaseId, phases) {
        if (expense.phaseId.isNotEmpty() && phases.isNotEmpty()) {
            val foundPhase = phases.find { 
                it.id.trim() == expense.phaseId.trim() 
            } ?: phases.find { 
                it.id.trim().equals(expense.phaseId.trim(), ignoreCase = true)
            }
            foundPhase?.phaseName?.takeIf { it.isNotEmpty() } ?: "Phase"
        } else {
            "Phase"
        }
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
    ) {
            // Left side: Status dot + Phase (blue) + Department + Payment + Category (all left-aligned)
        Row(
            modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top
        ) {
            // Status dot
            Box(
                modifier = Modifier
                        .size(10.dp)
                    .background(statusColor, CircleShape)
                        .padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start
                ) {
                    // Phase name in blue color
                Text(
                        text = phaseName,
                        fontSize = 13.sp,
                        color = Color(0xFF007AFF),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    
                    // Department name
                    Text(
                        text = expense.department.ifEmpty { "Department..." },
                        fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                )
                    
                    // Payment method
                    if (paymentMethod.isNotEmpty()) {
                    Text(
                            text = paymentMethod,
                            fontSize = 12.sp,
                            color = Color(0xFF999999),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    
                    // Category
                    Text(
                        text = expense.category.ifEmpty { "Category..." },
                        fontSize = 12.sp,
                        color = Color(0xFF999999),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
            }
        }
        
            Spacer(modifier = Modifier.width(16.dp))
            
            // Right side: Amount + Attachment/Proof icons + Edit/Chat icons + Date (all right-aligned)
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.width(100.dp)
            ) {
                // Amount at top
            Text(
                text = FormatUtils.formatCurrency(expense.amount),
                    fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.End
            )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Attachment and proof icons (below amount)
            Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                    // Attachment icon (blue if exists)
                    if (expense.attachmentUrl.isNotEmpty()) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = "Attachment",
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFF007AFF)
                        )
                    }
                    
                    // Payment proof icon (green if exists)
                    if (expense.paymentProofUrl.isNotEmpty()) {
                        Icon(
                            Icons.Default.Image,
                            contentDescription = "Payment Proof",
                            modifier = Modifier.size(18.dp),
                            tint = Color(0xFF34C759)
                        )
                    }
                }
                
                // Edit and Chat icons (below attachments, only for pending)
                if (expense.status == ExpenseStatus.PENDING) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Edit icon
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { onEditExpense(expense.id) },
                            tint = Color(0xFFFF9800)
                        )
                        
                        // Chat icon
                    Icon(
                        Icons.Default.Chat,
                        contentDescription = "Chat",
                        modifier = Modifier
                                .size(18.dp)
                            .clickable { onNavigateToChat() },
                        tint = Color(0xFF007AFF)
                    )
                }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Date at bottom right
                Text(
                    text = formattedDate,
                    fontSize = 12.sp,
                    color = Color(0xFF999999),
                    textAlign = TextAlign.End
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestOverrideBottomSheet(
    phase: com.deeksha.avr.model.Phase,
    projectId: String,
    userPhoneNumber: String,
    expenseViewModel: ExpenseViewModel,
    onDismiss: () -> Unit,
    onSendRequest: (String, Date?) -> Unit
) {
    val requestSubmissionSuccess by expenseViewModel.requestSubmissionSuccess.collectAsState()
    val isLoading by expenseViewModel.isLoading.collectAsState()
    val error by expenseViewModel.error.collectAsState()
    
    LaunchedEffect(requestSubmissionSuccess) {
        if (requestSubmissionSuccess) {
            // Show success message and close after a delay
            kotlinx.coroutines.delay(1500)
            onDismiss()
        }
    }
    var description by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<Date?>(null) }
    
    val dateFormatter = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
    val phaseDateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    
    // Calculate minimum date (day after phase end date)
    val minimumDateMillis = remember(phase.endDate) {
        if (!phase.endDate.isNullOrEmpty()) {
            try {
                val endDate = phaseDateFormatter.parse(phase.endDate)
                if (endDate != null) {
                    val calendar = Calendar.getInstance()
                    calendar.time = endDate
                    calendar.set(Calendar.HOUR_OF_DAY, 0)
                    calendar.set(Calendar.MINUTE, 0)
                    calendar.set(Calendar.SECOND, 0)
                    calendar.set(Calendar.MILLISECOND, 0)
                    // Add one day to get the day after end date
                    calendar.add(Calendar.DAY_OF_MONTH, 1)
                    calendar.timeInMillis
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
    
    // Error state for invalid date selection
    var dateError by remember { mutableStateOf<String?>(null) }
    
    // Initialize date picker state with minimum date if available
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = minimumDateMillis
    )
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White, // White background
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            // Header with Cancel and Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Cancel",
                        color = Color(0xFF007AFF), // Blue color
                        fontSize = 16.sp
                    )
                }
                
                Text(
                    text = "Request Override",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black, // Changed to black
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                
                Spacer(modifier = Modifier.width(80.dp)) // Balance the Cancel button
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Phase Information Section
            Text(
                text = "Phase Information",
                fontSize = 13.sp,
                color = Color.Gray, // Changed to gray for better contrast
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // Phase field (read-only)
            OutlinedTextField(
                value = phase.phaseName.ifEmpty { "Phase ${phase.phaseNumber}" },
                onValueChange = { },
                readOnly = true,
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Phase", color = Color.Black) }, // Changed to black
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = Color.Black, // Changed to black
                    disabledLabelColor = Color.Black, // Changed to black
                    disabledBorderColor = Color(0xFFC7C7CC), // Light gray border
                    disabledContainerColor = Color(0xFFF2F2F7) // Light gray background
                ),
                shape = RoundedCornerShape(12.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Request Details Section
            Text(
                text = "Request Details",
                fontSize = 13.sp,
                color = Color.Gray, // Changed to gray for better contrast
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // Description text area
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                label = { Text("Description", color = Color.Black) }, // Changed to black
                placeholder = { Text("", color = Color.Gray) }, // Changed to gray
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.Black, // Changed to black
                    unfocusedTextColor = Color.Black, // Changed to black
                    focusedLabelColor = Color.Black, // Changed to black
                    unfocusedLabelColor = Color.Black, // Changed to black
                    focusedBorderColor = Color(0xFFC7C7CC), // Light gray border
                    unfocusedBorderColor = Color(0xFFC7C7CC), // Light gray border
                    focusedContainerColor = Color(0xFFF2F2F7), // Light gray background
                    unfocusedContainerColor = Color(0xFFF2F2F7) // Light gray background
                ),
                shape = RoundedCornerShape(12.dp),
                maxLines = 5
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            // Helper text
            Text(
                text = "Please provide a detailed reason for requesting a phase extension.",
                fontSize = 12.sp,
                color = Color.Gray, // Changed to gray for better contrast
                modifier = Modifier.padding(start = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Extension Date Section
            Text(
                text = "Extension Date",
                fontSize = 13.sp,
                color = Color.Gray, // Changed to gray for better contrast
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // Date picker field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true }
            ) {
                OutlinedTextField(
                    value = selectedDate?.let { dateFormatter.format(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Extend Phase To", color = Color.Black) }, // Changed to black
                    placeholder = { Text("Select extension date", color = Color.Gray) }, // Changed to gray
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = Color.Black, // Changed to black
                        disabledLabelColor = Color.Black, // Changed to black
                        disabledBorderColor = Color(0xFFC7C7CC), // Light gray border
                        disabledContainerColor = Color(0xFFF2F2F7) // Light gray background
                    ),
                    shape = RoundedCornerShape(12.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Date error message
            if (dateError != null) {
                Text(
                    text = dateError ?: "",
                    fontSize = 12.sp,
                    color = Color(0xFFFF3B30), // Red color
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
            
            // Info message
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = Color(0xFF007AFF), // Blue color
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "The phase will be extended to this date if approved. Please select a date after ${phase.endDate ?: "the phase end date"}.",
                    fontSize = 12.sp,
                    color = Color.Gray // Changed to gray for better contrast
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            // Error message
            if (error != null) {
                Text(
                    text = error ?: "",
                    fontSize = 14.sp,
                    color = Color(0xFFFF3B30), // Red color
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
            
            // Success message
            if (requestSubmissionSuccess) {
                Text(
                    text = "Request submitted successfully!",
                    fontSize = 14.sp,
                    color = Color(0xFF34C759), // Green color
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                )
            }
            
            // Send Request Button
            Button(
                onClick = {
                    onSendRequest(description, selectedDate)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF007AFF), // Blue color
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFE0E0E0), // Light gray when disabled
                    disabledContentColor = Color.Gray // Gray text when disabled
                ),
                shape = RoundedCornerShape(12.dp),
                enabled = !isLoading && description.isNotBlank() && selectedDate != null
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = "Send Request",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    
    // Date Picker Dialog
    if (showDatePicker) {
        RequestOverrideDatePickerDialog(
            onDateSelected = { date ->
                // Validate that the selected date is after the end date
                if (minimumDateMillis != null && date.time < minimumDateMillis) {
                    dateError = "Please select a date after the phase end date"
                    showDatePicker = false
                } else {
                    selectedDate = date
                    dateError = null
                    showDatePicker = false
                }
            },
            onDismiss = { 
                showDatePicker = false
                dateError = null
            },
            datePickerState = datePickerState,
            title = "Select Extension Date",
            minimumDateMillis = minimumDateMillis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestOverrideDatePickerDialog(
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    datePickerState: DatePickerState,
    title: String,
    minimumDateMillis: Long?
) {
    androidx.compose.material3.DatePickerDialog(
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
        Column {
            // Show warning if minimum date is set
            if (minimumDateMillis != null) {
                val minimumDate = Date(minimumDateMillis)
                val dateFormatter = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                Text(
                    text = "Please select a date after ${dateFormatter.format(minimumDate)}",
                    fontSize = 12.sp,
                    color = Color(0xFF007AFF),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            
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
} 