package com.deeksha.avr.ui.view.productionhead.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.viewmodel.OverallReportsViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.utils.FormatUtils
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

/**
 * Formats numbers according to Indian numbering system:
 * 1-999: actual number
 * 1000-99999: X.XXk format
 * 100000-9999999: X.XX lakhs format
 * 10000000+: X.XX Cr format
 */
fun formatNumber(value: Double): String {
    return when {
        value < 1000 -> value.toInt().toString()
        value < 100000 -> String.format("%.2f", value / 1000) + "k"
        value < 10000000 -> String.format("%.2f", value / 100000) + " lakhs"
        else -> String.format("%.2f", value / 10000000) + " Cr"
    }
}

fun formatNumber(value: Int): String {
    return formatNumber(value.toDouble())
}

fun formatNumber(value: Float): String {
    return formatNumber(value.toDouble())
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TracuraDashboardReports(
    onNavigateBack: () -> Unit,
    overallReportsViewModel: OverallReportsViewModel = hiltViewModel(),
    projectViewModel: ProjectViewModel = hiltViewModel()
) {
    val projects by projectViewModel.projects.collectAsState()
    
    // Tab state
    var selectedTab by remember { mutableStateOf(0) } // 0 = Cost Insights, 1 = Project Insights
    
    // Filter states
    var selectedDateRange by remember { mutableStateOf("15 May - 15 Nov") }
    var selectedProjectStatus by remember { mutableStateOf(setOf("ALL Status", "ACTIVE", "COMPLETED", "MAINTENANCE", "ARCHIVE", "SUSPENDED")) }
    var selectedProject by remember { mutableStateOf("All Projects") }
    var selectedStage by remember { mutableStateOf("all") }
    var selectedDepartment by remember { mutableStateOf("all") }
    
    var showDateRangePicker by remember { mutableStateOf(false) }
    var showProjectStatusDropdown by remember { mutableStateOf(false) }
    var showProjectDropdown by remember { mutableStateOf(false) }
    
    // Date picker states
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    
    // Sample data
    val totalBudget = remember { 120.0 }
    val totalSpent = remember { 91.0 }
    
    LaunchedEffect(Unit) {
        projectViewModel.loadProjects()
        // Initialize dates
        val calendar = Calendar.getInstance()
        calendar.set(2025, Calendar.MAY, 15)
        startDate = calendar.time
        calendar.set(2025, Calendar.NOVEMBER, 15)
        endDate = calendar.time
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Tracura",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )
                        Text(
                            text = "Portfolio · Cost & Project Insights",
                            fontSize = 12.sp,
                            color = Color(0xFF6B7280),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF60A5FA), // Light blue
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF3F4F6))
                .padding(paddingValues)
        ) {
            // Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                TabButton(
                    text = "COST INSIGHTS",
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    text = "PROJECT INSIGHTS",
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp)
            ) {
                // Filters Row
                FilterRow(
                    selectedDateRange = selectedDateRange,
                    selectedProjectStatus = selectedProjectStatus,
                    selectedProject = selectedProject,
                    projects = listOf("All Projects") + projects.map { it.name },
                    onDateRangeClick = { showDateRangePicker = true },
                    onProjectStatusClick = { showProjectStatusDropdown = !showProjectStatusDropdown },
                    onProjectClick = { showProjectDropdown = !showProjectDropdown },
                    onProjectStatusToggle = { status ->
                        val newSet = selectedProjectStatus.toMutableSet()
                        if (status == "ALL Status") {
                            if (newSet.contains("ALL Status")) {
                                newSet.clear()
                            } else {
                                newSet.clear()
                                newSet.add("ALL Status")
                                newSet.addAll(listOf("ACTIVE", "COMPLETED", "MAINTENANCE", "ARCHIVE", "SUSPENDED"))
                            }
                        } else {
                            newSet.remove("ALL Status")
                            if (newSet.contains(status)) {
                                newSet.remove(status)
                            } else {
                                newSet.add(status)
                            }
                        }
                        selectedProjectStatus = newSet
                    },
                    onProjectSelected = { 
                        selectedProject = it
                        showProjectDropdown = false
                    },
                    showProjectStatusDropdown = showProjectStatusDropdown,
                    showProjectDropdown = showProjectDropdown,
                    onDismissProjectStatus = { showProjectStatusDropdown = false },
                    onDismissProject = { showProjectDropdown = false }
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // KPI Cards (only 2 visible)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KPICard(
                        label = "Total Budget",
                        value = "₹${formatNumber(totalBudget * 10000000)}",
                        modifier = Modifier.weight(1f)
                    )
                    KPICard(
                        label = "Total Spent",
                        value = "₹${formatNumber(totalSpent * 10000000)}",
                        modifier = Modifier.weight(1f)
                    )
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Content based on selected tab
                if (selectedTab == 0) {
                    CostInsightsContent(
                        selectedProject = selectedProject,
                        selectedStage = selectedStage,
                        selectedDepartment = selectedDepartment
                    )
                } else {
                    ProjectInsightsContent(
                        selectedProject = selectedProject,
                        selectedStage = selectedStage,
                        selectedDepartment = selectedDepartment
                    )
                }
            }
        }
    }
    
    // Date Range Picker Dialog
    if (showDateRangePicker) {
        DateRangePickerDialog(
            startDate = startDate,
            endDate = endDate,
            onStartDateSelected = { 
                startDate = it
                updateDateRangeString(startDate, endDate) { selectedDateRange = it }
            },
            onEndDateSelected = { 
                endDate = it
                updateDateRangeString(startDate, endDate) { selectedDateRange = it }
            },
            onDismiss = { showDateRangePicker = false }
        )
    }
}

fun updateDateRangeString(startDate: Date?, endDate: Date?, onUpdate: (String) -> Unit) {
    if (startDate != null && endDate != null) {
        val formatter = SimpleDateFormat("dd MMM", Locale.getDefault())
        val startStr = formatter.format(startDate)
        val endStr = formatter.format(endDate)
        onUpdate("$startStr - $endStr")
    }
}

@Composable
fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                fontSize = 13.sp,
                color = if (isSelected) Color(0xFF111827) else Color(0xFF6B7280),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
            if (isSelected) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(3.dp)
                        .background(Color(0xFF2563EB), RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

@Composable
fun FilterRow(
    selectedDateRange: String,
    selectedProjectStatus: Set<String>,
    selectedProject: String,
    projects: List<String>,
    onDateRangeClick: () -> Unit,
    onProjectStatusClick: () -> Unit,
    onProjectClick: () -> Unit,
    onProjectStatusToggle: (String) -> Unit,
    onProjectSelected: (String) -> Unit,
    showProjectStatusDropdown: Boolean,
    showProjectDropdown: Boolean,
    onDismissProjectStatus: () -> Unit,
    onDismissProject: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Date Range Filter
        FilterButton(
            label = "DATE RANGE",
            value = selectedDateRange,
            icon = Icons.Default.DateRange,
            onClick = onDateRangeClick,
            modifier = Modifier.weight(1f)
        )
        
        // Project Status Filter
        Box(modifier = Modifier.weight(1f)) {
            FilterButton(
                label = "PROJECT STATUS",
                value = if (selectedProjectStatus.contains("ALL Status")) "ALL Status" else "${selectedProjectStatus.size} selected",
                icon = Icons.Default.KeyboardArrowDown,
                onClick = onProjectStatusClick,
                modifier = Modifier.fillMaxWidth()
            )
            
            if (showProjectStatusDropdown) {
                ProjectStatusDropdown(
                    selectedStatuses = selectedProjectStatus,
                    onStatusToggle = onProjectStatusToggle,
                    onDismiss = onDismissProjectStatus,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 50.dp)
                )
            }
        }
        
        // Project Filter
        Box(modifier = Modifier.weight(1f)) {
            FilterButton(
                label = "PROJECT",
                value = selectedProject,
                icon = Icons.Default.KeyboardArrowDown,
                onClick = onProjectClick,
                modifier = Modifier.fillMaxWidth()
            )
            
            DropdownMenu(
                expanded = showProjectDropdown,
                onDismissRequest = onDismissProject,
                modifier = Modifier.background(Color.White, RoundedCornerShape(8.dp))
            ) {
                projects.forEach { project ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = project,
                                fontSize = 13.sp,
                                color = Color(0xFF111827)
                            )
                        },
                        onClick = {
                            onProjectSelected(project)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun FilterButton(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF6B7280),
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onClick() },
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color(0xFFE5E7EB)),
            color = Color.White
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon == Icons.Default.DateRange) {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = Color(0xFF6B7280)
                        )
                    }
                    Text(
                        text = value,
                        fontSize = 13.sp,
                        color = Color(0xFF111827),
                        maxLines = 1
                    )
                }
                Icon(
                    Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = Color(0xFF6B7280)
                )
            }
        }
    }
}

@Composable
fun ProjectStatusDropdown(
    selectedStatuses: Set<String>,
    onStatusToggle: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            val statuses = listOf("ALL Status", "ACTIVE", "COMPLETED", "MAINTENANCE", "ARCHIVE", "SUSPENDED")
            statuses.forEach { status ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStatusToggle(status) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status,
                        fontSize = 14.sp,
                        color = Color(0xFF111827)
                    )
                    if (selectedStatuses.contains(status)) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = Color(0xFF2563EB)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KPICard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, Color(0xFF94A3B8).copy(alpha = 0.25f)),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                color = Color(0xFF6B7280)
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
        }
    }
}

@Composable
fun CostInsightsContent(
    selectedProject: String = "all",
    selectedStage: String = "all",
    selectedDepartment: String = "all"
) {
    val months = listOf("Apr", "May", "Jun", "Jul", "Aug", "Sep")
    val costTrendData = listOf(12.4, 14.2, 13.8, 15.6, 17.1, 18.9)
    
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cost Trend Chart
        ChartCard(
            title = "Cost Trend (MoM)",
            subtitle = "Monthly total cost · ₹ Cr",
            totalValue = "₹${formatNumber(costTrendData.sum() * 10000000)}"
        ) {
            LineChartWithGradient(
                data = costTrendData,
                labels = months,
                modifier = Modifier.height(130.dp)
            )
        }
        
        // Stage Budget vs Actual
        ChartCard(
            title = "Stage Budget vs Actual",
            subtitle = "₹ Cr · Budget vs Actuals"
        ) {
            BarChart(
                labels = listOf("Excavation", "Sub-structure", "Super-structure", "Finishing", "External Works"),
                budgetData = listOf(6.0, 18.0, 40.0, 22.0, 10.0),
                actualData = listOf(5.4, 19.2, 38.5, 23.1, 11.4),
                modifier = Modifier.height(150.dp)
            )
        }
        
        // Project-wise Budget vs Actual
        ChartCard(
            title = "Project-wise Budget vs Actual",
            subtitle = "Total project budget vs total spend"
        ) {
            BarChart(
                labels = listOf("Aurum Heights", "Tracura Residency", "Lotus Enclave"),
                budgetData = listOf(42.0, 36.0, 32.0),
                actualData = listOf(38.5, 33.2, 30.1),
                modifier = Modifier.height(150.dp)
            )
        }
        
        // Projects at Selected Stage
        ChartCard(
            title = "Projects at Selected Stage",
            subtitle = "Budget vs Actual at this stage across projects"
        ) {
            if (selectedStage == "all") {
                Text(
                    text = "Select a Stage above to compare projects.",
                    fontSize = 11.sp,
                    color = Color(0xFF6B7280),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                BarChart(
                    labels = listOf("Aurum", "Tracura", "Lotus"),
                    budgetData = listOf(6.0, 5.0, 7.0),
                    actualData = listOf(6.2, 5.4, 7.6),
                    modifier = Modifier.height(150.dp)
                )
            }
        }
        
        // Two Column Layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sub-Category Spend
            ChartCard(
                title = "Sub-Category Spend",
                subtitle = "Filtered by Project · Department",
                modifier = Modifier.weight(1.1f)
            ) {
                HorizontalBarChart(
                    labels = listOf("Civil Works", "Labour", "Steel", "Cement", "MEP", "Formwork", "Safety", "Transport"),
                    values = listOf(58.0, 34.0, 28.0, 24.0, 19.0, 12.0, 6.0, 8.0),
                    modifier = Modifier.height(160.dp)
                )
            }
            
            // Cost by Project Status
            ChartCard(
                title = "Cost by Project Status",
                subtitle = "₹ Cr · Portfolio split",
                modifier = Modifier.weight(0.9f)
            ) {
                HorizontalBarChart(
                    labels = listOf("Active", "On Hold", "Delayed", "Completed"),
                    values = listOf(72.0, 18.0, 26.0, 40.0),
                    modifier = Modifier.height(160.dp)
                )
            }
        }
        
        // Cost Overrun vs Stage Progress
        ChartCard(
            title = "Cost Overrun vs Stage Progress",
            subtitle = "Variance % vs Progress %"
        ) {
            ScatterChart(
                data = listOf(
                    ScatterPoint(25f, -5f, "Excavation"),
                    ScatterPoint(55f, 8f, "Sub-structure"),
                    ScatterPoint(70f, 12f, "Super-structure"),
                    ScatterPoint(40f, 3f, "Finishing"),
                    ScatterPoint(15f, 15f, "External Works")
                ),
                modifier = Modifier.height(160.dp)
            )
        }
        
        // Burn Rate by Project
        ChartCard(
            title = "Burn Rate by Project",
            subtitle = "₹ Cr/day · last 30 days"
        ) {
            HorizontalBarChart(
                labels = listOf("Aurum Heights", "Tracura Residency", "Lotus Enclave"),
                values = listOf(0.58, 0.42, 0.37),
                modifier = Modifier.height(160.dp)
            )
        }
    }
}

@Composable
fun ProjectInsightsContent(
    selectedProject: String = "all",
    selectedStage: String = "all",
    selectedDepartment: String = "all"
) {
    val months = listOf("Apr", "May", "Jun", "Jul", "Aug", "Sep")
    val activeProjectsData = listOf(4, 6, 7, 9, 10, 12)
    
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Active Projects (MoM)
        ChartCard(
            title = "Active Projects (MoM)",
            subtitle = "Count of active projects"
        ) {
            LineChartWithGradient(
                data = activeProjectsData.map { it.toDouble() },
                labels = months,
                modifier = Modifier.height(130.dp)
            )
        }
        
        // Stage Progress Status
        ChartCard(
            title = "Stage Progress Status",
            subtitle = "% share of stages"
        ) {
            StackedBarChart(
                labels = listOf("In Progress", "HandOver", "Planned", "Complete"),
                inProgress = listOf(60, 40, 10, 0),
                handover = listOf(10, 20, 0, 0),
                delayed = listOf(10, 10, 0, 0),
                complete = listOf(20, 30, 90, 100),
                modifier = Modifier.height(150.dp)
            )
        }
        
        // Sub-Category Activity
        ChartCard(
            title = "Sub-Category Activity",
            subtitle = "# of expenses · last 30 days"
        ) {
            HorizontalBarChart(
                labels = listOf("Labour", "MEP Works", "Equipment", "Finishes"),
                values = listOf(84.0, 52.0, 31.0, 40.0),
                modifier = Modifier.height(150.dp)
            )
        }
        
        // Delay Days vs Extra Cost
        ChartCard(
            title = "Delay Days vs Extra Cost",
            subtitle = "Project-level correlation"
        ) {
            ScatterChart(
                data = listOf(
                    ScatterPoint(18f, 1.8f, "Aurum Heights"),
                    ScatterPoint(24f, 2.2f, "Tracura Residency"),
                    ScatterPoint(10f, 0.7f, "Lotus Enclave")
                ),
                modifier = Modifier.height(160.dp)
            )
        }
        
        // Suspended Projects by Reason
        ChartCard(
            title = "Suspended Projects by Reason",
            subtitle = "Current FY"
        ) {
            HorizontalBarChart(
                labels = listOf("Payment Milestone Delay", "Design Change", "Material Shortage", "Approval Pending"),
                values = listOf(5.0, 3.0, 4.0, 2.0),
                modifier = Modifier.height(160.dp)
            )
        }
    }
}

@Composable
fun ChartCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    totalValue: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Color(0xFF94A3B8).copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827)
                    )
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (totalValue != null) {
                    Text(
                        text = totalValue,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            content()
        }
    }
}

@Composable
fun LineChartWithGradient(
    data: List<Double>,
    labels: List<String>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (data.isEmpty()) return@Canvas
            
            val padding = 20.dp.toPx()
            val chartWidth = size.width - (padding * 2)
            val chartHeight = size.height - (padding * 2)
            val maxValue = data.maxOrNull() ?: 1.0
            val minValue = data.minOrNull() ?: 0.0
            val valueRange = maxValue - minValue
            
            // Draw grid lines
            val gridColor = Color(0xFF94A3B8).copy(alpha = 0.25f)
            for (i in 0..4) {
                val y = padding + (chartHeight / 4) * i
                drawLine(
                    color = gridColor,
                    start = Offset(padding, y),
                    end = Offset(padding + chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            // Draw line and points
            val path = Path()
            val points = mutableListOf<Offset>()
            
            data.forEachIndexed { index, value ->
                val x = padding + (chartWidth / (data.size - 1)) * index
                val y = padding + chartHeight - ((value - minValue) / valueRange * chartHeight)
                val point = Offset(x, y.toFloat())
                points.add(point)
                
                if (index == 0) {
                    path.moveTo(point.x, point.y)
                } else {
                    path.lineTo(point.x, point.y)
                }
            }
            
            // Draw gradient fill
            val fillPath = Path().apply {
                if (points.isNotEmpty()) {
                    moveTo(points.first().x, points.first().y)
                    points.drop(1).forEach { point ->
                        lineTo(point.x, point.y)
                    }
                }
                lineTo(padding + chartWidth, padding + chartHeight)
                lineTo(padding, padding + chartHeight)
                close()
            }
            
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2563EB).copy(alpha = 0.12f),
                        Color(0xFF2563EB).copy(alpha = 0.0f)
                    ),
                    startY = padding,
                    endY = padding + chartHeight
                )
            )
            
            // Draw line
            drawPath(
                path = path,
                color = Color(0xFF2563EB),
                style = Stroke(width = 2.dp.toPx())
            )
            
            // Draw points
            points.forEach { point ->
                drawCircle(
                    color = Color(0xFF2563EB),
                    radius = 3.dp.toPx(),
                    center = point
                )
            }
        }
        
        // Y-axis labels
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(start = 4.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val maxValue = data.maxOrNull() ?: 1.0
            for (i in 4 downTo 0) {
                val value = (maxValue / 4) * i
                Text(
                    text = formatNumber(value),
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
        
        // X-axis labels
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
    }
}

@Composable
fun BarChart(
    labels: List<String>,
    budgetData: List<Double>,
    actualData: List<Double>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (labels.isEmpty()) return@Canvas
            
            val padding = 20.dp.toPx()
            val chartWidth = size.width - (padding * 2)
            val chartHeight = size.height - (padding * 2)
            val maxValue = max(budgetData.maxOrNull() ?: 0.0, actualData.maxOrNull() ?: 0.0)
            
            val barWidth = (chartWidth / labels.size) * 0.35f
            val spacing = (chartWidth / labels.size) * 0.15f
            
            // Draw grid lines
            val gridColor = Color(0xFF94A3B8).copy(alpha = 0.25f)
            for (i in 0..4) {
                val y = padding + (chartHeight / 4) * i
                drawLine(
                    color = gridColor,
                    start = Offset(padding, y),
                    end = Offset(padding + chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            labels.forEachIndexed { index, _ ->
                val x = padding + (chartWidth / labels.size) * index + spacing
                
                // Budget bar (blue)
                val budgetHeight = (budgetData[index] / maxValue * chartHeight).toFloat()
                drawRect(
                    color = Color(0xFF1D4ED8),
                    topLeft = Offset(x, padding + chartHeight - budgetHeight),
                    size = Size(barWidth, budgetHeight)
                )
                
                // Actual bar (green)
                val actualHeight = (actualData[index] / maxValue * chartHeight).toFloat()
                drawRect(
                    color = Color(0xFF10B981),
                    topLeft = Offset(x + barWidth + spacing, padding + chartHeight - actualHeight),
                    size = Size(barWidth, actualHeight)
                )
            }
        }
        
        // Y-axis labels
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(start = 4.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val maxValue = max(budgetData.maxOrNull() ?: 0.0, actualData.maxOrNull() ?: 0.0)
            for (i in 4 downTo 0) {
                val value = (maxValue / 4) * i
                Text(
                    text = formatNumber(value),
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
        
        // X-axis labels
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 9.sp,
                    color = Color(0xFF6B7280),
                    maxLines = 1
                )
            }
        }
        
        // Legend
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LegendItem(Color(0xFF1D4ED8), "Budget")
            LegendItem(Color(0xFF10B981), "Actual")
        }
    }
}

@Composable
fun HorizontalBarChart(
    labels: List<String>,
    values: List<Double>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (labels.isEmpty()) return@Canvas
            
            val padding = 20.dp.toPx()
            val chartWidth = size.width - (padding * 2)
            val chartHeight = size.height - (padding * 2)
            val maxValue = values.maxOrNull() ?: 1.0
            val barHeight = (chartHeight / labels.size) * 0.6f
            val spacing = (chartHeight / labels.size) * 0.4f
            
            // Draw grid lines
            val gridColor = Color(0xFF94A3B8).copy(alpha = 0.25f)
            for (i in 0..4) {
                val x = padding + (chartWidth / 4) * i
                drawLine(
                    color = gridColor,
                    start = Offset(x, padding),
                    end = Offset(x, padding + chartHeight),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            labels.forEachIndexed { index, _ ->
                val y = padding + (chartHeight / labels.size) * index + spacing / 2
                val barWidth = (values[index] / maxValue * chartWidth).toFloat()
                
                drawRect(
                    color = Color(0xFF0EA5E9),
                    topLeft = Offset(padding, y),
                    size = Size(barWidth, barHeight)
                )
            }
        }
        
        // Y-axis labels (on left)
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(start = 4.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280),
                    maxLines = 1
                )
            }
        }
        
        // X-axis labels (at bottom)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val maxValue = values.maxOrNull() ?: 1.0
            for (i in 0..4) {
                val value = (maxValue / 4) * i
                Text(
                    text = formatNumber(value),
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
    }
}

data class ScatterPoint(
    val x: Float,
    val y: Float,
    val label: String
)

@Composable
fun ScatterChart(
    data: List<ScatterPoint>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (data.isEmpty()) return@Canvas
            
            val padding = 30.dp.toPx()
            val chartWidth = size.width - (padding * 2)
            val chartHeight = size.height - (padding * 2)
            
            val maxX = data.maxOfOrNull { it.x } ?: 100f
            val maxY = data.maxOfOrNull { it.y } ?: 20f
            val minY = data.minOfOrNull { it.y } ?: -5f
            val yRange = maxY - minY
            
            // Draw grid
            val gridColor = Color(0xFF94A3B8).copy(alpha = 0.25f)
            for (i in 0..4) {
                val y = padding + (chartHeight / 4) * i
                drawLine(
                    color = gridColor,
                    start = Offset(padding, y),
                    end = Offset(padding + chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            // Draw points
            data.forEach { point ->
                val x = padding + (point.x / maxX * chartWidth)
                val y = padding + chartHeight - ((point.y - minY) / yRange * chartHeight)
                
                drawCircle(
                    color = Color(0xFFEF4444),
                    radius = 5.dp.toPx(),
                    center = Offset(x, y)
                )
            }
        }
        
        // Y-axis labels
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(start = 4.dp, top = 30.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            val maxY = data.maxOfOrNull { it.y } ?: 20f
            val minY = data.minOfOrNull { it.y } ?: -5f
            val yRange = maxY - minY
            for (i in 4 downTo 0) {
                val value = minY + (yRange / 4) * i
                Text(
                    text = formatNumber(value),
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
        
        // X-axis labels
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 30.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val maxX = data.maxOfOrNull { it.x } ?: 100f
            for (i in 0..4) {
                val value = (maxX / 4) * i
                Text(
                    text = formatNumber(value),
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
    }
}

@Composable
fun StackedBarChart(
    labels: List<String>,
    inProgress: List<Int>,
    handover: List<Int>,
    delayed: List<Int>,
    complete: List<Int>,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (labels.isEmpty()) return@Canvas
            
            val padding = 20.dp.toPx()
            val chartWidth = size.width - (padding * 2)
            val chartHeight = size.height - (padding * 2)
            val maxValue = 100f
            
            val barWidth = (chartWidth / labels.size) * 0.6f
            val spacing = (chartWidth / labels.size) * 0.4f
            
            // Draw grid lines
            val gridColor = Color(0xFF94A3B8).copy(alpha = 0.25f)
            for (i in 0..4) {
                val y = padding + (chartHeight / 4) * i
                drawLine(
                    color = gridColor,
                    start = Offset(padding, y),
                    end = Offset(padding + chartWidth, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            
            labels.forEachIndexed { index, _ ->
                val x = padding + (chartWidth / labels.size) * index + spacing / 2
                var currentY = padding + chartHeight
                
                // Draw stacked segments
                val segments = listOf(
                    inProgress[index] to Color(0xFF3B82F6),
                    handover[index] to Color(0xFFFACC15),
                    delayed[index] to Color(0xFFF97316),
                    complete[index] to Color(0xFF9CA3AF)
                )
                
                segments.forEach { (value, color) ->
                    val height = (value / maxValue * chartHeight).toFloat()
                    currentY -= height
                    drawRect(
                        color = color,
                        topLeft = Offset(x, currentY),
                        size = Size(barWidth, height)
                    )
                }
            }
        }
        
        // Y-axis labels
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .padding(start = 4.dp, top = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            for (i in 4 downTo 0) {
                val value = (100 / 4) * i
                Text(
                    text = value.toString(),
                    fontSize = 10.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
        
        // X-axis labels
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            labels.forEach { label ->
                Text(
                    text = label,
                    fontSize = 9.sp,
                    color = Color(0xFF6B7280),
                    maxLines = 1
                )
            }
        }
        
        // Legend
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 20.dp, bottom = 30.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendItem(Color(0xFF3B82F6), "In Progress")
            LegendItem(Color(0xFFFACC15), "Handover")
            LegendItem(Color(0xFFF97316), "Delayed")
            LegendItem(Color(0xFF9CA3AF), "Complete")
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = Color(0xFF6B7280)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateRangePickerDialog(
    startDate: Date?,
    endDate: Date?,
    onStartDateSelected: (Date) -> Unit,
    onEndDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit
) {
    var showStartPicker by remember { mutableStateOf(true) }
    val startDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = startDate?.time
    )
    val endDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = endDate?.time
    )
    
    if (showStartPicker) {
        DatePickerDialog(
            title = "Select Start Date",
            datePickerState = startDatePickerState,
            onDateSelected = {
                onStartDateSelected(it)
                showStartPicker = false
            },
            onDismiss = onDismiss
        )
    } else {
        DatePickerDialog(
            title = "Select End Date",
            datePickerState = endDatePickerState,
            onDateSelected = {
                onEndDateSelected(it)
                onDismiss()
            },
            onDismiss = { showStartPicker = true }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    title: String,
    datePickerState: DatePickerState,
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit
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
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = title,
                    modifier = Modifier.padding(16.dp)
                )
            }
        )
    }
}
