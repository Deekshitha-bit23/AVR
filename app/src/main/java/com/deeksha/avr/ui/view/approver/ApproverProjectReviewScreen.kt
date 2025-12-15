package com.deeksha.avr.ui.view.approver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.viewmodel.ApproverProjectViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import android.widget.Toast
import androidx.compose.material.icons.filled.Description
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.Clear
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Determines the project status when approved by approver based on planned start date
 * This is called AFTER approval - projects should start as "IN REVIEW" before approval
 * - If planned start date <= current date (today or in the past): ACTIVE
 * - If planned start date > current date (future): LOCKED
 */
private fun determineProjectStatusOnApproval(plannedStartDate: String?): String {
    if (plannedStartDate.isNullOrBlank()) {
        // No start date, default to ACTIVE
        return "ACTIVE"
    }
    
    return try {
        val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val plannedDate = dateFormatter.parse(plannedStartDate)
        
        if (plannedDate == null) {
            // Could not parse date, default to ACTIVE
            return "ACTIVE"
        }
        
        // Get current date at 12:00 AM (start of day)
        val currentDate = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.time
        
        // Get planned date at 12:00 AM (start of day)
        val plannedDateAtMidnight = java.util.Calendar.getInstance().apply {
            time = plannedDate
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }.time
        
        // If planned start date <= current date (today or past): ACTIVE
        // If planned start date > current date (future): LOCKED
        if (currentDate >= plannedDateAtMidnight) {
            "ACTIVE" // Planned date has arrived or passed
        } else {
            "LOCKED" // Planned date is in the future
        }
    } catch (e: Exception) {
        android.util.Log.e("ApproverProjectReviewScreen", "Error determining project status: ${e.message}", e)
        "ACTIVE" // Default to ACTIVE on error
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApproverProjectReviewScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    onProjectApproved: () -> Unit,
    viewModel: ApproverProjectViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    
    val projectBudgetSummary by viewModel.projectBudgetSummary.collectAsState()
    val allPhases by viewModel.allPhases.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    val currentUser = authState.user
    
    var isApproving by remember { mutableStateOf(false) }
    var isRejecting by remember { mutableStateOf(false) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectionReason by remember { mutableStateOf("") }
    
    val scope = rememberCoroutineScope()
    
    // Load project data
    LaunchedEffect(projectId) {
        viewModel.loadProjectBudgetSummary(projectId)
    }
    
    val project = projectBudgetSummary.project
    val phases = allPhases.filter { it.isEnabled } // Only show enabled phases
    
    // Format currency symbol
    val currencySymbol = when (project?.currency) {
        "INR" -> "₹"
        "USD" -> "$"
        else -> "₹"
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Top Bar
        CenterAlignedTopAppBar(
            title = {
                Text(
                    text = "Review Project",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            },
            navigationIcon = {
                TextButton(onClick = onNavigateBack) {
                    Text(
                        text = "Cancel",
                        color = Color(0xFF007AFF),
                        fontSize = 16.sp
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )
        
        if (isLoading || project == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Color(0xFF007AFF))
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Project Review Header with Icon
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Purple review icon
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = "Project Review",
                            tint = Color(0xFF9C27B0),
                            modifier = Modifier.size(64.dp)
                        )
                        
                        Text(
                            text = "Project Review",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        
                        Text(
                            text = "Please review all project details before approving or rejecting this project.",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                }
                
                // Project Basics
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF007AFF),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Project Basics",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            
                            // Key-Value pairs
                            KeyValueRow("Project Name", project.name)
                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                            KeyValueRow("Client", project.client?.ifEmpty { "Not specified" } ?: "Not specified")
                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                            KeyValueRow("Location", project.location?.ifEmpty { "Not specified" } ?: "Not specified")
                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                            KeyValueRow("Currency", "$currencySymbol ${project.currency}")
                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                            KeyValueRow("Total Budget", "$currencySymbol ${String.format("%.2f", project.budget)}")
                            if (project.startDate != null) {
                                HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                                KeyValueRow("Planned Date", project.startDate ?: "Not specified")
                            }
                        }
                    }
                }
                
                // Description
                if (!project.description.isNullOrEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = Color(0xFF007AFF),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Description",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                                Text(
                                    text = project.description,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
                
                // Project Team
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "PROJECT TEAM",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF9E9E9E),
                                letterSpacing = 0.5.sp
                            )
                            
                            // Managers
                            if (project.managerIds.isNotEmpty()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "MANAGER",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF9E9E9E),
                                        letterSpacing = 0.5.sp
                                    )
                                    project.managerIds.forEach { managerId ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(Color(0xFF007AFF), shape = RoundedCornerShape(4.dp))
                                            )
                                            Text(
                                                text = managerId,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                            
                            // Team Members
                            if (project.teamMembers.isNotEmpty()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "TEAM MEMBERS (${project.teamMembers.size})",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color(0xFF9E9E9E),
                                        letterSpacing = 0.5.sp
                                    )
                                    project.teamMembers.forEach { memberId ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .background(Color(0xFF007AFF), shape = RoundedCornerShape(4.dp))
                                            )
                                            Text(
                                                text = memberId,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = Color.Black
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Project Phases
                if (phases.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Header
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Layers,
                                        contentDescription = null,
                                        tint = Color(0xFF007AFF),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Project Phases",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                                
                                // Phases
                                phases.forEachIndexed { index, phase ->
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // Phase header
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "Phase ${index + 1}",
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.Black
                                                )
                                                if (phase.phaseName.isNotEmpty()) {
                                                    Text(
                                                        text = phase.phaseName,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        color = Color.Black
                                                    )
                                                }
                                                if (phase.startDate != null) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.DateRange,
                                                            contentDescription = null,
                                                            tint = Color(0xFF9E9E9E),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "Start: ${phase.startDate} • End: ${phase.endDate ?: "Not set"}",
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Normal,
                                                            color = Color(0xFF9E9E9E)
                                                        )
                                                    }
                                                }
                                            }
                                            val phaseBudget = phase.departments.values.sum()
                                            Text(
                                                text = "$currencySymbol ${String.format("%.0f", phaseBudget)}",
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF007AFF)
                                            )
                                        }
                                        
                                        // Departments
                                        if (phase.departments.isNotEmpty()) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "DEPARTMENTS",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = Color(0xFF9E9E9E),
                                                    letterSpacing = 0.5.sp
                                                )
                                                phase.departments.forEach { entry ->
                                                    val deptName = entry.key
                                                    val budget = entry.value
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = deptName,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Normal,
                                                            color = Color.Black
                                                        )
                                                        Text(
                                                            text = "$currencySymbol ${String.format("%.0f", budget)}",
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Normal,
                                                            color = Color.Black
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        
                                        if (index < phases.size - 1) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Approve Button
                item {
                    Button(
                        onClick = {
                            isApproving = true
                            scope.launch {
                                try {
                                    // Determine status based on planned start date
                                    val newStatus = determineProjectStatusOnApproval(project?.startDate)
                                    
                                    val result = viewModel.updateProjectStatus(projectId, newStatus)
                                    if (result.isSuccess) {
                                        val statusMessage = when (newStatus) {
                                            "ACTIVE" -> "Project approved and activated successfully"
                                            "LOCKED" -> "Project approved and locked until start date"
                                            else -> "Project approved successfully"
                                        }
                                        Toast.makeText(context, statusMessage, Toast.LENGTH_SHORT).show()
                                        onProjectApproved()
                                    } else {
                                        Toast.makeText(context, "Error approving project: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                        isApproving = false
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(context, "Error approving project: ${e.message}", Toast.LENGTH_LONG).show()
                                    isApproving = false
                                }
                            }
                        },
                        enabled = !isApproving && !isRejecting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF007AFF),
                            disabledContainerColor = Color(0xFF8E8E93)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isApproving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = Color.White
                            )
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Approve Project",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
                
                // Reject Button
                item {
                    Button(
                        onClick = {
                            showRejectDialog = true
                        },
                        enabled = !isApproving && !isRejecting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFE3F2FD),
                            disabledContainerColor = Color(0xFF8E8E93)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = Color(0xFFF44336),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Reject Project",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFF44336)
                            )
                        }
                    }
                }
                
                // Bottom padding
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
    
    // Reject Project Dialog
    if (showRejectDialog) {
        Dialog(
            onDismissRequest = {
                if (!isRejecting) {
                    showRejectDialog = false
                    rejectionReason = ""
                }
            },
            properties = DialogProperties(
                dismissOnBackPress = !isRejecting,
                dismissOnClickOutside = !isRejecting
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Header with Cancel button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reject Project",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        TextButton(onClick = {
                            if (!isRejecting) {
                                showRejectDialog = false
                                rejectionReason = ""
                            }
                        }) {
                            Text(
                                text = "Cancel",
                                color = Color(0xFF007AFF),
                                fontSize = 16.sp
                            )
                        }
                    }
                    
                    // Red X Icon
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .align(Alignment.CenterHorizontally)
                            .background(
                                Color(0xFFFFEBEE),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Reject",
                            tint = Color(0xFFF44336),
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    
                    // Title
                    Text(
                        text = "Reject Project",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    
                    // Instructional text
                    Text(
                        text = "Please provide a reason for rejecting this project. The admin will be able to edit and resubmit the project for review.",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth(),
                        lineHeight = 20.sp
                    )
                    
                    // Reason label
                    Text(
                        text = "Reason for Rejection",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    // Text input field
                    OutlinedTextField(
                        value = rejectionReason,
                        onValueChange = { rejectionReason = it },
                        placeholder = {
                            Text(
                                text = "Enter your reason...",
                                color = Color.Gray
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007AFF),
                            unfocusedBorderColor = Color(0xFFE0E0E0)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        maxLines = 5,
                        minLines = 3,
                        enabled = !isRejecting,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                    
                    // Action buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Cancel button
                        Button(
                            onClick = {
                                if (!isRejecting) {
                                    showRejectDialog = false
                                    rejectionReason = ""
                                }
                            },
                            enabled = !isRejecting,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFE3F2FD),
                                disabledContainerColor = Color(0xFF8E8E93)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF007AFF)
                            )
                        }
                        
                        // Confirm Rejection button
                        Button(
                            onClick = {
                                if (rejectionReason.isNotBlank()) {
                                    isRejecting = true
                                    scope.launch {
                                        try {
                                            // Get current user's document ID (phone or uid) for rejectedBy
                                            val rejectedBy = currentUser?.phone ?: currentUser?.uid ?: ""
                                            val result = viewModel.updateProjectStatus(projectId, "REVIEW REJECTED", rejectionReason, rejectedBy)
                                            if (result.isSuccess) {
                                                Toast.makeText(context, "Project rejected", Toast.LENGTH_SHORT).show()
                                                showRejectDialog = false
                                                rejectionReason = ""
                                                onProjectApproved() // Navigate back
                                            } else {
                                                Toast.makeText(context, "Error rejecting project: ${result.exceptionOrNull()?.message}", Toast.LENGTH_LONG).show()
                                                isRejecting = false
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error rejecting project: ${e.message}", Toast.LENGTH_LONG).show()
                                            isRejecting = false
                                        }
                                    }
                                } else {
                                    Toast.makeText(context, "Please provide a reason for rejection", Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !isRejecting && rejectionReason.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF007AFF),
                                disabledContainerColor = Color(0xFF8E8E93)
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            if (isRejecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = Color.White
                                )
                            } else {
                                Text(
                                    text = "Confirm Rejection",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyValueRow(key: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = key,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF9E9E9E)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = Color.Black
        )
    }
}
