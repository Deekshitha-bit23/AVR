package com.deeksha.avr.ui.view.productionhead

import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.User
import com.deeksha.avr.model.PhaseDraft
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewProjectScreen(
    projectName: String,
    description: String,
    client: String,
    location: String,
    currency: String,
    plannedStartDate: Date?,
    handoverDate: Date?,
    maintenanceDate: Date?,
    phases: List<PhaseDraft>,
    selectedApprover: User?,
    selectedTeamMembers: List<User>,
    onNavigateBack: () -> Unit,
    onProjectCreated: () -> Unit,
    projectIdForResubmission: String? = null, // For resubmitting REVIEW REJECTED projects
    viewModel: ProductionHeadViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    
    // State for showing success dialog
    var showSuccessDialog by remember { mutableStateOf(false) }
    
    // Debug logging for phases
    LaunchedEffect(phases) {
        Log.d("ReviewProjectScreen", "📊 Phases received: ${phases.size}")
        phases.forEachIndexed { idx, phase ->
            val phaseBudget = phase.departments.sumOf { it.totalBudget }
            Log.d("ReviewProjectScreen", "  Phase ${idx + 1}: ${phase.phaseName}, Departments: ${phase.departments.size}, Budget: $phaseBudget")
            phase.departments.forEach { dept ->
                Log.d("ReviewProjectScreen", "    - ${dept.departmentName}: ${dept.totalBudget}")
            }
        }
    }
    
    // Calculate total budget - ensure we're using the actual phases passed
    val totalBudget = remember(phases) {
        val calculated = phases.sumOf { draft -> 
            val phaseBudget = draft.departments.sumOf { it.totalBudget }
            Log.d("ReviewProjectScreen", "Phase '${draft.phaseName}' budget: $phaseBudget (${draft.departments.size} departments)")
            phaseBudget
        }
        Log.d("ReviewProjectScreen", "💰 Total budget calculated: $calculated from ${phases.size} phases")
        calculated
    }
    
    // Format currency symbol
    val currencySymbol = when (currency) {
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
                        text = "Edit",
                        color = Color(0xFF007AFF),
                        fontSize = 16.sp
                    )
                }
            },
            actions = {
                TextButton(
                    onClick = {
                        try {
                            // Build phases list and total budget
                            val df = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            
                            // Recalculate total budget from department drafts to ensure accuracy
                            val calculatedBudget = phases.sumOf { phase ->
                                phase.departments.sumOf { it.totalBudget }
                            }
                            
                            Log.d("ReviewProjectScreen", "💰 Total budget calculated: $calculatedBudget from ${phases.size} phases")
                            phases.forEachIndexed { idx, phase ->
                                val phaseBudget = phase.departments.sumOf { it.totalBudget }
                                Log.d("ReviewProjectScreen", "  Phase ${idx + 1}: ${phase.phaseName} = $phaseBudget")
                                phase.departments.forEach { dept ->
                                    Log.d("ReviewProjectScreen", "    - ${dept.departmentName}: ${dept.totalBudget}")
                                }
                            }
                            
                            // Format dates for storage
                            val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            val handoverDateString = handoverDate?.let { dateFormatter.format(it) }
                            val maintenanceDateString = maintenanceDate?.let { dateFormatter.format(it) }
                            
                            // Calculate project endDate from the last phase's end date
                            val projectEndDate = phases.lastOrNull()?.end?.let { endDate ->
                                com.google.firebase.Timestamp(endDate)
                            }
                            
                            if (projectIdForResubmission != null) {
                                // Update existing project for resubmission
                                // Convert PhaseDraft to Phase for updateProject
                                val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                val phasesForUpdate = phases.mapIndexed { index, phaseDraft ->
                                    com.deeksha.avr.model.Phase(
                                        phaseName = phaseDraft.phaseName,
                                        phaseNumber = index + 1,
                                        startDate = phaseDraft.start?.let { dateFormatter.format(it) },
                                        endDate = phaseDraft.end?.let { dateFormatter.format(it) },
                                        departments = phaseDraft.departments.associate { deptDraft ->
                                            deptDraft.departmentName to deptDraft.totalBudget
                                        },
                                        categories = phaseDraft.categories,
                                        isEnabled = true
                                    )
                                }
                                
                                viewModel.updateProject(
                                    projectId = projectIdForResubmission,
                                    projectName = projectName,
                                    description = description,
                                    client = client,
                                    location = location,
                                    currency = currency,
                                    startDate = plannedStartDate?.let { com.google.firebase.Timestamp(it) } ?: com.google.firebase.Timestamp.now(),
                                    endDate = projectEndDate,
                                    handoverDate = handoverDateString,
                                    maintenanceDate = maintenanceDateString,
                                    totalBudget = calculatedBudget,
                                    managerId = selectedApprover!!.phone,
                                    teamMemberIds = selectedTeamMembers.map { it.phone },
                                    departmentBudgets = emptyList(),
                                    categories = emptyList(),
                                    phases = phasesForUpdate,
                                    status = "IN REVIEW" // Set status to IN REVIEW when resubmitting
                                )
                            } else {
                                // Create new project with PhaseDrafts (includes full department details)
                                viewModel.createProjectWithPhaseDrafts(
                                    projectName = projectName,
                                    description = description,
                                    client = client,
                                    location = location,
                                    currency = currency,
                                    startDate = plannedStartDate?.let { com.google.firebase.Timestamp(it) } ?: com.google.firebase.Timestamp.now(),
                                    endDate = projectEndDate,
                                    handoverDate = handoverDateString,
                                    maintenanceDate = maintenanceDateString,
                                    totalBudget = calculatedBudget, // Use calculated budget from phases
                                    managerId = selectedApprover!!.phone,
                                    teamMemberIds = selectedTeamMembers.map { it.phone },
                                    categories = emptyList(),
                                    phaseDrafts = phases // Pass PhaseDraft directly
                                )
                            }
                        } catch (e: Exception) {
                            Log.e("ReviewProjectScreen", "❌ Error creating project: ${e.message}", e)
                            Toast.makeText(context, "Error creating project: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    },
                    enabled = !isLoading && selectedApprover != null && selectedTeamMembers.isNotEmpty()
                ) {
                    Text(
                        text = "Confirm",
                        color = Color(0xFF007AFF),
                        fontSize = 16.sp
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )
        
        // Content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                        KeyValueRow("Project Name", projectName)
                        HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                        KeyValueRow("Client", client.ifEmpty { "Not specified" })
                        HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                        KeyValueRow("Location", location.ifEmpty { "Not specified" })
                        HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                        KeyValueRow("Currency", "$currencySymbol $currency")
                        HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                        KeyValueRow("Planned Start Date", plannedStartDate?.let { 
                            val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                            dateFormatter.format(it)
                        } ?: "Not specified")
                        if (handoverDate != null) {
                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                            KeyValueRow("Handover Date", {
                                val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                dateFormatter.format(handoverDate)
                            }())
                        }
                        if (maintenanceDate != null) {
                            HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                            KeyValueRow("Maintenance Date", {
                                val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                dateFormatter.format(maintenanceDate)
                            }())
                        }
                        HorizontalDivider(color = Color(0xFFE5E5E5), thickness = 1.dp)
                        KeyValueRow("Total Budget", "$currencySymbol ${String.format("%.0f", totalBudget)}")
                    }
                }
            }
            
            // Description
            if (description.isNotEmpty()) {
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
                            Text(
                                text = "Description",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF9E9E9E)
                            )
                            Text(
                                text = description,
                                fontSize = 16.sp,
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
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Project Team",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color(0xFF9E9E9E)
                        )
                        
                        // Managers
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = Color(0xFF9E9E9E),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Managers (${if (selectedApprover != null) 1 else 0})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                            }
                            if (selectedApprover != null) {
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
                                        text = selectedApprover.name,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = Color.Black
                                    )
                                }
                            }
                        }
                        
                        // Team Members
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.People,
                                    contentDescription = null,
                                    tint = Color(0xFF9E9E9E),
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Team Members (${selectedTeamMembers.size})",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                            }
                            selectedTeamMembers.forEach { member ->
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
                                        text = member.name,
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
            
            // Project Phases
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
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF9E9E9E)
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
                                            text = "Phase ${index + 1}${if (phase.phaseName.isNotEmpty()) ": ${phase.phaseName}" else ""}",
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
                                        if (phase.start != null) {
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
                                                    text = "Start: ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(phase.start)}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = Color(0xFF9E9E9E)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "$currencySymbol ${String.format("%.0f", phase.departments.sumOf { it.totalBudget })}",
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
                                        phase.departments.forEach { dept ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = dept.departmentName,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    color = Color.Black
                                                )
                                                Text(
                                                    text = "$currencySymbol ${String.format("%.0f", dept.totalBudget)}",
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
    }
    
    // Show success dialog when project is created
    LaunchedEffect(successMessage) {
        if (successMessage?.isNotEmpty() == true) {
            showSuccessDialog = true
        }
    }
    
    // Handle error messages
    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
        }
    }
    
    // Success Dialog - Project Status Pop-up
    if (showSuccessDialog) {
        Dialog(
            onDismissRequest = {
                // Don't allow dismissing by clicking outside
            },
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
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
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Title
                    Text(
                        text = "Project Status",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    
                    // Message
                    Text(
                        text = "Project created successfully! The project is now IN REVIEW and will be sent to the approver for approval.",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color.Black,
                        lineHeight = 22.sp
                    )
                    
                    // OK Button
                    Button(
                        onClick = {
                            showSuccessDialog = false
                            viewModel.clearSuccessMessage()
                            onProjectCreated()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF007AFF)
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "OK",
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

