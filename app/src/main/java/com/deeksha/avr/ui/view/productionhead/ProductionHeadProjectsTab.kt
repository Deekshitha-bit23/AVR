package com.deeksha.avr.ui.view.productionhead

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Project
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.model.NotificationBadge
import com.deeksha.avr.utils.FormatUtils
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.deeksha.avr.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductionHeadProjectsTab(
    onNavigateToProject: (String) -> Unit,
    onNavigateToNewProject: () -> Unit,
    onNavigateToEditProject: (String) -> Unit,
    onNavigateToNewProjectForResubmission: (String) -> Unit,
    onNavigateToOverallReports: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onLogout: () -> Unit,
    projectViewModel: ProjectViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    productionHeadViewModel: ProductionHeadViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel()
) {
    val projects by projectViewModel.projects.collectAsState()
    val isLoading by projectViewModel.isLoading.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user
    val IosStyleFamily = FontFamily(
        Font(R.font.inter_extralight, FontWeight.Light),
        Font(R.font.inter_bold, FontWeight.Bold) // Use Bold file for iOS SemiBold/Bold look
    )
    
    // State for sign out confirmation dialog
    var showSignOutDialog by remember { mutableStateOf(false) }
    
    // Calculate declined projects count for Production Head
    // Include both "DECLINED" and "REVIEW REJECTED" statuses to match the notifications screen
    val declinedProjectsCount = remember(projects) {
        val declinedProjects = projects.filter { 
            val status = it.status?.trim() ?: ""
            status.equals("DECLINED", ignoreCase = true) || 
            status.equals("REVIEW REJECTED", ignoreCase = true)
        }
        val count = declinedProjects.size
        Log.d("ProductionHeadProjectsTab", "📊 Declined projects count: $count (out of ${projects.size} total projects)")
        declinedProjects.forEach { project ->
            Log.d("ProductionHeadProjectsTab", "   - Declined project: ${project.name} (${project.id}) - status: ${project.status}")
        }
        count
    }
    
    // Get unread notifications count
    val notifications by notificationViewModel.notifications.collectAsState()
    val unreadNotificationsCount = remember(notifications) {
        val unreadCount = notifications.count { !it.isRead }
        Log.d("ProductionHeadProjectsTab", "📊 Unread notifications count: $unreadCount (out of ${notifications.size} total notifications)")
        unreadCount
    }
    
    // Get phase requests count
    val allPhaseRequests by projectViewModel.allPhaseRequests.collectAsState()
    val phaseRequestsCount = remember(allPhaseRequests) {
        val count = allPhaseRequests.size
        Log.d("ProductionHeadProjectsTab", "📊 Phase requests count: $count")
        count
    }
    
    // For Production Head, badge shows declined projects + unread notifications + phase requests count
    val notificationBadge = remember(declinedProjectsCount, unreadNotificationsCount, phaseRequestsCount) {
        val totalCount = declinedProjectsCount + unreadNotificationsCount + phaseRequestsCount
        val badge = com.deeksha.avr.model.NotificationBadge(
            count = totalCount,
            hasUnread = totalCount > 0
        )
        Log.d("ProductionHeadProjectsTab", "📊 Notification badge updated: declined=$declinedProjectsCount, unread=$unreadNotificationsCount, phaseRequests=$phaseRequestsCount, total=$totalCount")
        badge
    }
    
    // Business name state
    var businessName by remember { mutableStateOf("Business") } // Default fallback
    val scope = rememberCoroutineScope()
    
    // Fetch business name from customer data
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                val firebaseUser = FirebaseAuth.getInstance().currentUser
                if (firebaseUser != null) {
                    // For Production Head, their UID is the customerId
                    val customerId = firebaseUser.uid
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
                Log.e("ProductionHeadProjectsTab", "Error fetching business name: ${e.message}")
            }
        }
    }
    
    // Filter state
    var selectedFilter by remember { mutableStateOf("All PROJECTS") }
    var showFilterDropdown by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showBusinessNameDialog by remember { mutableStateOf(false) }
    
    // Search state
    var searchQuery by remember { mutableStateOf("") }
    
    val filterOptions = listOf("All PROJECTS", "IN REVIEW", "STANDBY", "LOCKED", "ACTIVE", "MAINTENANCE", "COMPLETED", "DECLINED", "ARCHIVE")
    
    LaunchedEffect(Unit) {
        projectViewModel.loadProjects()
        projectViewModel.loadAllPhaseRequests() // Load phase requests for notification badge
        authViewModel.refreshUserData()
    }
    
    // Load notifications when screen opens
    LaunchedEffect(currentUser?.phone) {
        currentUser?.phone?.let { userId ->
            notificationViewModel.loadNotifications(userId)
        }
    }
    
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
    
    // Filter projects based on selected filter and search query
    val filteredProjects = remember(projects, selectedFilter, searchQuery) {
        // First apply status filter
        val statusFiltered = when (selectedFilter) {
            "All PROJECTS" -> projects
            "IN REVIEW" -> projects.filter { it.status == "IN REVIEW" }
            "STANDBY" -> projects.filter { 
                it.isSuspended == true && 
                it.suspensionDate.isNullOrBlank() && 
                it.suspensionReason.isNullOrBlank()
            }
            "ACTIVE" -> projects.filter { 
                val suspensionStatus = if (it.isSuspended == true && !it.suspensionDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val suspensionDate = dateFormatter.parse(it.suspensionDate)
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
                            today.time <= suspensionDateAtMidnight.time
                        } else false
                    } catch (e: Exception) { false }
                } else false
                val maintenanceStatus = if (!it.maintenanceDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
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
                            today.time <= maintenanceDateAtMidnight.time
                        } else false
                    } catch (e: Exception) { false }
                } else false
                !suspensionStatus && !maintenanceStatus && (it.status == "ACTIVE" || it.status == "DRAFT")
            }
            "COMPLETED" -> projects.filter { 
                val maintenanceStatus = if (!it.maintenanceDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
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
                            today.time > maintenanceDateAtMidnight.time
                        } else false
                    } catch (e: Exception) { false }
                } else false
                it.status == "COMPLETED" || maintenanceStatus
            }
            "SUSPENDED" -> projects.filter { 
                it.isSuspended == true && !it.suspensionDate.isNullOrBlank() && try {
                    val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    dateFormatter.isLenient = false
                    val suspensionDate = dateFormatter.parse(it.suspensionDate)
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
                        today.time <= suspensionDateAtMidnight.time
                    } else false
                } catch (e: Exception) { false }
            }
            "MAINTENANCE" -> projects.filter { 
                !it.maintenanceDate.isNullOrBlank() && try {
                    val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    dateFormatter.isLenient = false
                    val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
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
                        today.time <= maintenanceDateAtMidnight.time
                    } else false
                } catch (e: Exception) { false }
            }
            "LOCKED" -> projects.filter { it.status == "LOCKED" }
            "DECLINED" -> projects.filter { it.status == "REVIEW REJECTED" }
            "ARCHIVE" -> projects.filter {
                if (!it.maintenanceDate.isNullOrBlank() && !it.handoverDate.isNullOrBlank()) {
                    try {
                        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        dateFormatter.isLenient = false
                        val maintenanceDate = dateFormatter.parse(it.maintenanceDate)
                        val handoverDate = dateFormatter.parse(it.handoverDate)
                        
                        if (maintenanceDate != null && handoverDate != null) {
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
                            
                            val isHandoverDatePassed = today.time >= handoverDateAtMidnight.time
                            val isMaintenanceDatePassed = today.time > maintenanceDateAtMidnight.time
                            
                            if (isHandoverDatePassed && isMaintenanceDatePassed) {
                                val diffInMillis = today.time - maintenanceDateAtMidnight.time
                                val diffInDays = diffInMillis / (1000 * 60 * 60 * 24)
                                diffInDays >= 30
                            } else {
                                false
                            }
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
            else -> projects
        }
        
        // Then apply search filter if query is not empty
        val searchFiltered = if (searchQuery.isNotBlank()) {
            statusFiltered.filter { project ->
                project.name.contains(searchQuery, ignoreCase = true) ||
                project.description.contains(searchQuery, ignoreCase = true) ||
                project.client.contains(searchQuery, ignoreCase = true) ||
                project.location.contains(searchQuery, ignoreCase = true) ||
                (project.categories?.any { it.contains(searchQuery, ignoreCase = true) } == true)
            }
        } else {
            statusFiltered
        }
        
        // Sort by status priority
        searchFiltered.sortedBy { getProjectStatusPriority(it) }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
    ) {
        // Top Header Bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF5F5F5))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            // Left: Business Name
            /*Text(
                text = businessName,
                fontSize = 24.sp,
                fontFamily=IosStyleFamily,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                modifier = Modifier.align(Alignment.CenterStart)
            )
            */

            /*Text(
                text = businessName,
                fontSize = 24.sp,
                fontFamily = IosStyleFamily,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                maxLines = 2,                 // 👈 break into 2 lines if needed
                softWrap = true,              // 👈 allows word wrapping
                overflow = TextOverflow.Ellipsis, // optional (remove if you want full text)
                modifier = Modifier
                    //.fillMaxWidth()           // 👈 important for proper wrapping
                    .align(Alignment.CenterStart)
            )*/

            // Right: Filter dropdown and Menu
            Row(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (businessName.length > 21) businessName.take(21) + "..." else businessName,
                    fontSize = 24.sp,
                    fontFamily = IosStyleFamily,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                   // maxLines = 2,                 // 👈 break into 2 lines if needed
                    softWrap = true,              // 👈 allows word wrapping
                    //overflow = TextOverflow.Ellipsis, // optional (remove if you want full text)
                    modifier = Modifier
                        .fillMaxWidth(0.5f)           // 👈 important for proper wrapping
                        .then(
                            if (businessName.length > 21) {
                                Modifier.clickable { showBusinessNameDialog = true }
                            } else {
                                Modifier
                            }
                        )
                       // .align(Alignment.CenterStart)
                )
                // Notification Icon with Badge
                Box {
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.notification),
                            contentDescription = "Notifications",
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Notification badge
                    NotificationBadgeComponent(
                        badge = notificationBadge,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }
                // Filter Dropdown
                Box {
                    Surface(
                        modifier = Modifier
                            .clickable { showFilterDropdown = true },
                        color = Color.White,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (selectedFilter == "All PROJECTS") "All" else selectedFilter,
                                fontSize = 14.sp,
                                color = Color(0xFF007AFF),
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(1.dp))
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF007AFF),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    
                    DropdownMenu(
                        expanded = showFilterDropdown,
                        onDismissRequest = { showFilterDropdown = false },
                        // Use containerColor instead of Modifier.background
                        containerColor = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        shadowElevation = 0.dp, // This removes the "extra border" shadow
                        modifier = Modifier.border(1.dp, Color(0xFFF5F5F5), RoundedCornerShape(14.dp)) // Optional subtle border
                    //) {
                    ) {
                        filterOptions.forEachIndexed { index, option ->
                            DropdownMenuItem(
                                modifier = Modifier
                                    .height(38.dp) // Force it much smaller than the default 48dp
                                    .fillMaxWidth(),
                                text = {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                            //.offset(y=(-20).dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = option,
                                            modifier = Modifier.padding(end=85.dp),
                                            fontSize = 18.sp,
                                            color = Color.Black
                                        )
                                       // Spacer(modifier = Modifier.height(40.dp))
                                        /*if (option == selectedFilter) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color(0xFF4285F4),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }*/
                                    }
                                },
                                onClick = {
                                    selectedFilter = option
                                    showFilterDropdown = false
                                },
                                contentPadding=PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            )
                            // Add divider after each item except the last one
                            if (index < filterOptions.size - 1) {
                               if (index == 0){
                                   HorizontalDivider(
                                       modifier = Modifier.fillMaxWidth(),
                                       color = Color(0xFFF5F5F5),
                                       thickness = 8.dp
                                   )
                               }else{
                                   HorizontalDivider(
                                       modifier = Modifier.fillMaxWidth(),
                                       color = Color(0xFFF5F5F5),
                                       thickness = 2.dp
                                   )
                               }
                            }
                        }
                    }
                }
                
                /*// Notification Icon with Badge
                Box {
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.notification),
                            contentDescription = "Notifications",
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    
                    // Notification badge
                    NotificationBadgeComponent(
                        badge = notificationBadge,
                        modifier = Modifier.align(Alignment.TopEnd)
                    )
                }*/
                
                // Hamburger Menu (Three lines)
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

            // Project Count
            Text(
                text = "${filteredProjects.size} projects",
                fontSize = 18.sp,
                fontWeight= FontWeight.Light,
                color = Color.DarkGray,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                textAlign = TextAlign.Center
            )
        
        /*// Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            placeholder = {
                Text(
                    text = "Search projects...",
                    color = Color.Gray,
                    fontSize = 16.sp
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { searchQuery = "" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color(0xFF1976D2),
                unfocusedBorderColor = Color(0xFFE0E0E0),
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            )
        )
        */
            // Define your reduced padding here
            val reducedPaddingValues = PaddingValues(horizontal = 1.dp, vertical = 1.dp)

            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp) // External padding
                    .height(35.dp),
                singleLine = true,
                decorationBox = { innerTextField ->
                    OutlinedTextFieldDefaults.DecorationBox(
                        value = searchQuery,
                        innerTextField = innerTextField,
                        enabled = true,
                        singleLine = true,
                        visualTransformation = VisualTransformation.None,
                        interactionSource = remember { MutableInteractionSource() },
                        placeholder = {
                            Text(
                                text = "Search projects...",
                                color = Color.Gray.copy(alpha=0.4f),
                                fontSize = 18.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = Color.Gray,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        },
                        // REDUCE PADDING HERE
                        contentPadding = reducedPaddingValues,
                        container = {
                            OutlinedTextFieldDefaults.ContainerBox(
                                enabled = true,
                                isError = false,
                                interactionSource = remember { MutableInteractionSource() },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    disabledBorderColor = Color.Transparent,
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                focusedBorderThickness = 2.dp,
                                unfocusedBorderThickness = 1.dp
                            )
                        }
                    )
                }
            )

        
        // Projects List
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (filteredProjects.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No projects found",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { projectViewModel.loadProjects() }) {
                        Text("Retry")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredProjects) { project ->
                    ProductionHeadProjectCardWithStatus(
                        project = project,
                        onClick = {
                            project.id?.let { projectId ->
                                if (project.status == "REVIEW REJECTED") {
                                    onNavigateToNewProjectForResubmission(projectId)
                                } else {
                                    onNavigateToProject(projectId)
                                }
                            }
                        },
                        onEditClick = { 
                            project.id?.let { projectId ->
                                // Preload project data instantly for smooth navigation
                                productionHeadViewModel.preloadProjectForEdit(project)
                                // Navigate immediately - state will propagate during navigation
                                onNavigateToEditProject(projectId)
                            }
                        }
                    )
                }
            }
        }
        }
        
        // Report FAB - Left aligned
        FloatingActionButton(
            onClick = onNavigateToOverallReports,
            containerColor = Color(0xFF007AFF),
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
                .size(56.dp),
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 8.dp,
                pressedElevation = 12.dp
            )
        ) {
            Icon(
                Icons.Default.Description,
                contentDescription = "Reports",
                modifier = Modifier.size(24.dp)
            )
        }
    }
    
    // Menu Bottom Sheet
    if (showMenu) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = Color(0xFFF6F6F8),
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.padding(horizontal=14.dp)
                        .fillMaxWidth()
                        .offset(y = (-30).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Menu",
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Settings & Account",
                            fontSize = 18.sp,
                            fontWeight=FontWeight.Medium,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = { showMenu = false }) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDDDDDD)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color(0xFF6C6969)
                            )
                            /*Text(

                                text = "✕",

                                style = TextStyle(

                                    fontSize = 22.sp,

                                    fontWeight = FontWeight.ExtraBold,

                                    color = Color(0xFF6C6969)

                                ),

                                )*/
                        }

                        /*Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.Black
                        )*/
                    }
                }
               // Spacer(modifier = Modifier.height(16.dp))

                // About card
                Surface(
                    modifier = Modifier
                        .padding(horizontal=14.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { /* About action can be wired later */ }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE3F2FD)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF1E88E5),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "About",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black
                            )
                            Text(
                                text = "App information & version",
                                fontSize = 15.sp,
                                color = Color(0xFF6B6B6B)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFFBDBDBD)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Settings card
                Surface(
                    modifier = Modifier
                        .padding(horizontal=14.dp)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp)),
                    color = Color.White,
                    shadowElevation = 2.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { /* Settings action can be wired later */ }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE3F2FD)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = Color(0xFF1E88E5),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Settings",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black
                            )
                            Text(
                                text = "Preferences & configuration",
                                fontSize = 15.sp,
                                color = Color(0xFF6B6B6B)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFFBDBDBD)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Divider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    color = Color(0xFFE5E5EA),
                    thickness = 1.dp
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Sign Out
                Surface(
                    modifier = Modifier
                        .padding(horizontal=14.dp)
                        .fillMaxWidth()
                        .clickable {
                            showSignOutDialog = true
                            showMenu = false
                        },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(width = 0.5.dp, color = Color(0xFFEE716F)),
                    color = Color(0xFFFFEFEF)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        /*Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935)),
                            contentAlignment = Alignment.Center
                        ){*/
                        Icon(
                            painter = painterResource(id = R.drawable.signout),
                            contentDescription = "Logout",
                            tint = Color(0xFFEC5350),
                            modifier = Modifier.size(32.dp)
                        )

                    //}
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sign Out",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                //color = Color.Red,
                                color = Color(0xFFEC5350)
                            )
                            Text(
                                text = "Logout from your account",
                                fontSize = 15.sp,
                                color = Color(0xFF7E7C7C)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color(0xFFE57373)
                        )
                    }
                }
            }
        }
    }
    
    // Sign Out Confirmation Dialog
    if (showSignOutDialog) {
        Dialog(onDismissRequest = { showSignOutDialog = false }) {
            // Use a Surface to define the background, shape, and "look" of the dialog
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth(0.85f) // Adjust width to 85% of screen
                    .wrapContentHeight() // This is key: it makes the height shrink to fit
            ) {
                Column(
                    modifier = Modifier.padding(0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Sign Out",
                        modifier = Modifier.padding(top=14.dp),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Are you sure you want to sign out of your account?",
                        modifier = Modifier.padding(horizontal=14.dp),
                        fontSize = 18.sp,
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFE5E5EA),
                        thickness = 1.dp
                    )

                    // Buttons row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp), // Fixed height for button row
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Cancel button
                        TextButton(
                            onClick = { showSignOutDialog = false },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "Cancel",
                                color = Color(0xFF007AFF),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        // Vertical divider between buttons - extends full height
                        VerticalDivider(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(1.dp),
                            color = Color(0xFFE5E5EA),
                            thickness = 1.dp
                        )
                        
                        // Sign Out button
                        TextButton(
                            onClick = {
                                showSignOutDialog = false
                                scope.launch {
                                    authViewModel.performLogout()
                                    onLogout()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "Sign Out",
                                color = Color(0xFFEC5350),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
    
    // Business Name Dialog
    if (showBusinessNameDialog) {
        Dialog(onDismissRequest = { showBusinessNameDialog = false }) {
            // Use a Surface to define the background, shape, and "look" of the dialog
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                modifier = Modifier
                    .fillMaxWidth(0.85f) // Adjust width to 85% of screen
                    .wrapContentHeight() // This is key: it makes the height shrink to fit
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Business Name",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = businessName,
                        fontSize = 18.sp,
                        color = Color.Black,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    HorizontalDivider(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFE5E5EA),
                        thickness = 1.dp
                    )

                    TextButton(
                        onClick = { showBusinessNameDialog = false },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "OK",
                            color = Color(0xFF007AFF),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProductionHeadProjectCardWithStatus(
    project: Project,
    onClick: () -> Unit,
    onEditClick: () -> Unit = {}
) {
    // State for project name dialog
    var showProjectNameDialog by remember { mutableStateOf(false) }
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
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) /*{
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
                // Project name (bold) - truncate if > 14 characters
                val truncatedName = if (project.name.length > 14) {
                    project.name.take(14) + "..."
                } else {
                    project.name
                }
                val isTruncated = project.name.length > 14
                
                Text(
                    text = truncatedName,
                    maxLines = 1,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = if (isTruncated) {
                        Modifier.clickable { showProjectNameDialog = true }
                    } else {
                        Modifier
                    }
                )

                // Description
                    if (project.description.isNotEmpty()) {
                        Text(
                            text = project.description,
                            fontSize = 14.sp,
                            color = Color.Gray,
                            maxLines = 1,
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
            }

            // Right column: Status badge, edit icon, date range
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Status badge and edit icon row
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
                                // For suspended projects, show status and date vertically inside badge (Standby for no reason, SUSPENDED for with reason)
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

                        // Date range below client/location
                        // Format date in "MMM dd, yyyy" format (e.g., "Apr 12, 2024 - Dec 30, 2026")
                        val formattedDateRange = remember(project.startDate, project.endDate) {
                            if (project.startDate != null && !project.startDate.isNullOrBlank()) {
                                val inputFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                val outputFormatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                                try {
                                    val startDate = inputFormatter.parse(project.startDate)
                                    if (project.endDate != null && !project.endDate.isNullOrBlank()) {
                                        val endDate = inputFormatter.parse(project.endDate)
                                        if (startDate != null && endDate != null) {
                                            "${outputFormatter.format(startDate)} - ${outputFormatter.format(endDate)}"
                                        } else {
                                            "${FormatUtils.formatDate(project.startDate)} - ${FormatUtils.formatDate(project.endDate)}"
                                        }
                                    } else {
                                        if (startDate != null) {
                                            outputFormatter.format(startDate)
                                        } else {
                                            FormatUtils.formatDate(project.startDate)
                                        }
                                    }
                                } catch (e: Exception) {
                                    if (project.endDate != null && !project.endDate.isNullOrBlank()) {
                                        "${FormatUtils.formatDate(project.startDate)} - ${FormatUtils.formatDate(project.endDate)}"
                                    } else {
                                        FormatUtils.formatDate(project.startDate)
                                    }
                                }
                            } else {
                                null
                            }
                        }

                        if (formattedDateRange != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = formattedDateRange,
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }
                    }

                    // Edit button
                    IconButton(
                        onClick = { onEditClick() },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Project",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }*/{
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Row 1: Project name and Status badge with Edit icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Project name (bold) - truncate if > 14 characters
                val truncatedName = if (project.name.length > 14) {
                    project.name.take(14) + "..."
                } else {
                    project.name
                }
                val isTruncated = project.name.length > 14

                Text(
                    text = truncatedName,
                    maxLines = 1,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (isTruncated) {
                                Modifier.clickable { showProjectNameDialog = true }
                            } else {
                                Modifier
                            }
                        )
                )

                // Status badge and edit icon
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    //verticalAlignment = Alignment.Top
                ) {
                    // Status badge
                    Surface(
                        color = statusBgColor,
                        modifier = Modifier.height(25.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.1f))
                    ) {
                        if (isSuspended && suspensionDateDisplay != null) {
                            // For suspended projects, show status and date vertically inside badge
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = statusText,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = statusColor,
                                        modifier = Modifier.offset(y = (-1).dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = suspensionDateDisplay,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFFFFC107),
                                    modifier = Modifier.padding(start = 14.dp)
                                )
                            }
                        } else {
                            // For non-suspended projects, show status horizontally
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(statusColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = statusText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = statusColor,
                                    modifier = Modifier.offset(y = (-1).dp)
                                )
                            }
                        }
                    }

                    // Edit button
                    /*IconButton(
                        onClick = { onEditClick() },
                        modifier = Modifier.size(20.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit Project",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(12.dp)
                        )
                    }*/
                    IconButton(
                        onClick = { onEditClick() },
                        modifier = Modifier
                            .background(
                                // This is a common Light Blue hex that matches your image
                                color = Color(0xFFD3E4FF),
                                shape = CircleShape
                            )
                            .size(24.dp) // Total size of the circular button
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Project",
                            // The icon color is a deeper blue
                            tint = Color(0xFF005FAF),
                            modifier = Modifier.size(12.dp) // The pencil icon size
                        )
                    }
                }
            }

            // Row 2: Description (if exists)
            if (project.description.isNotEmpty()) {
                Text(
                    text = project.description,
                    fontSize = 16.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Row 3: Budget and Team members
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Budget
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp) // Total size of the circular background
                            .background(
                                color = Color(0xFFCEFFD0), // Very light green background
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center // Centers the icon inside the circle
                    ) {
                        Icon(
                            imageVector = Icons.Default.CurrencyRupee,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50), // Darker green for the icon
                            modifier = Modifier.size(10.dp) // Icon size inside the circle
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = FormatUtils.formatCurrency(project.budget),
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
                Spacer(modifier = Modifier.weight(1f))

                /*// Team members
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
                }*/
                // Location
                if (!project.location.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.client),
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = project.location,
                            fontSize = 14.sp,
                            color = Color.Gray
                        )
                    }
                }
                /*// Client name
                if (!project.client.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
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
                }*/
            }

            // Row 4: Suspension reason (if exists)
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

            // Row 5: Location and Client (if exists)
            if (!project.location.isNullOrBlank() || !project.client.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    /*// Location
                    if (!project.location.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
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
                    }*/
                    // Team members
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp) // background size
                                .background(
                                    color = Color(0xFFE1C3E7), // light purple background
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.People,
                                contentDescription = null,
                                tint = Color(0xFF9C27B0), // icon color
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${project.teamMembers.size} member${if (project.teamMembers.size != 1) "s" else ""}",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))

                    /* // Client name
                    if (!project.client.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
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
                    }*/
// Client name
                    if (!project.client.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.client1),
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = project.client,
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }


            // Row 6: Date range
            val formattedDateRange = remember(project.startDate, project.endDate) {
                if (!project.startDate.isNullOrBlank()) {

                    val formatter = java.text.SimpleDateFormat(
                        "dd/MM/yyyy",
                        java.util.Locale.getDefault()
                    )

                    try {
                        val startDate = formatter.parse(project.startDate)

                        if (!project.endDate.isNullOrBlank()) {
                            val endDate = formatter.parse(project.endDate)

                            if (startDate != null && endDate != null) {
                                "${formatter.format(startDate)} - ${formatter.format(endDate)}"
                            } else {
                                "${project.startDate} - ${project.endDate}"
                            }
                        } else {
                            startDate?.let { formatter.format(it) } ?: project.startDate
                        }

                    } catch (e: Exception) {
                        if (!project.endDate.isNullOrBlank()) {
                            "${project.startDate} - ${project.endDate}"
                        } else {
                            project.startDate
                        }
                    }
                } else {
                    null
                }
            }

            if (formattedDateRange != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        Icons.Default.DateRange,
                        contentDescription = null,
                        tint = Color(0xFF007AFF),
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formattedDateRange,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }
        }

        // Project Name Dialog
        /*if (showProjectNameDialog) {
            Dialog(onDismissRequest = { showProjectNameDialog = false }) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .wrapContentHeight()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        // Status with dot (e.g., MAINTENANCE with purple dot)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusText.uppercase(),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        HorizontalDivider(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color(0xFFE5E5EA),
                            thickness = 1.dp
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Project Name label
                        Text(
                            text = "Project Name",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            fontWeight = FontWeight.Normal
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        // Full project name
                        Text(
                            text = project.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
        }*/
        if (showProjectNameDialog) {
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, 120), // Adjust Y to move it above or below
                onDismissRequest = { showProjectNameDialog = false },
                properties = PopupProperties(focusable = true)
            ) {
                // The actual Popover UI (ProjectNamePopoverView equivalent)
                Box(
                    modifier = Modifier
                        .width(IntrinsicSize.Max) // Ensures children define the width
                        .shadow(8.dp, RoundedCornerShape(12.dp))
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                                    //.padding(bottom=8.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = statusText.uppercase(),
                                color = Color.Black,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                /*modifier = Modifier.padding(bottom = 4.dp)*/
                            )
                        }

                        // REMOVED .fillMaxWidth() here
                        HorizontalDivider(
                            color = Color(0xFFE5E5EA),
                            thickness = 1.dp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Project Name",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.Gray,
                                    modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = project.name,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

