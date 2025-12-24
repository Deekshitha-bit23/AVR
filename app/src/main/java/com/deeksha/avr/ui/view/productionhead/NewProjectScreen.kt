package com.deeksha.avr.ui.view.productionhead

import android.R.attr.onClick
import android.R.attr.shape
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.*
import androidx.compose.animation.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.DepartmentBudget
import com.deeksha.avr.model.DepartmentDraft
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.LineItem
import com.deeksha.avr.model.User
import com.deeksha.avr.model.PhaseDraft
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.utils.ProjectDraftManager
import com.deeksha.avr.model.ProjectDraft
import com.deeksha.avr.ui.common.DepartmentLineItemsSection
import com.deeksha.avr.ui.common.AddDepartmentModalSheet
import com.deeksha.avr.ui.common.AddLineItemModalSheet
import com.deeksha.avr.model.ProjectTemplate
import com.deeksha.avr.model.ProjectTemplates
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.res.painterResource
import com.deeksha.avr.R
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.style.TextAlign

/**
 * Returns the template description based on the project type name
 */
fun getTemplateDescription(projectType: String?): String {
    if (projectType == null) {
        return "Standard template for residential building construction with common phases and departments"
    }
    
    return when (projectType) {
        "Residential Building" -> "Standard template for residential building construction with common phases and departments"
        "Renovation" -> "Template for building renovation and remodeling projects with comprehensive phases and departments"
        "Commercial Office" -> "Template for commercial office space construction and fit-out with standard phases and departments"
        "Road Infrastructure" -> "Template for road construction and infrastructure projects with essential phases and departments"
        "Residential Interior Design" -> "Comprehensive interior design template for residential spaces including woodwork, false ceiling, and finishing"
        "Commercial Office Interior" -> "Complete interior design solution for modern commercial office spaces including workstations, meeting rooms, and common areas"
        "Restaurant Interior Design", "Restaurant & Cafe Interior" -> "Complete interior design for restaurant/cafe including dining area, kitchen layout, and ambiance creation"
        "Luxury Villa Interior" -> "Premium interior design for luxury villas including high-end finishes, custom furniture, and smart home integration"
        "Ad Film Production" -> "Template for TV Commercial/Digital Ad Film production including pre-production, shoot, and post-production"
        "Corporate Video Production" -> "Professional corporate video production including company profile, product showcase, and testimonial videos"
        "Event Photography & Videography" -> "Complete event coverage package including photography, videography, and live streaming for corporate events, weddings, and conferences"
        "Social Media Content Package" -> "Complete social media content creation package including photos, videos, reels, and stories for Instagram, Facebook, and YouTube"
        else -> "Standard template with common phases and departments"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewProjectScreen(
    onNavigateBack: () -> Unit,
    onProjectCreated: () -> Unit,
    onNavigateToReview: (String, String, String, String, String, Date?, Date?, Date?, List<PhaseDraft>, User?, List<User>) -> Unit = { _: String, _: String, _: String, _: String, _: String, _: Date?, _: Date?, _: Date?, _: List<PhaseDraft>, _: User?, _: List<User> -> },
    onNavigateToDraftProjects: () -> Unit = {},
    selectedDraftId: String? = null,
    projectIdForResubmission: String? = null, // For resubmitting REVIEW REJECTED projects
    selectedTemplate: ProjectTemplate? = null, // For loading from template
    viewModel: ProductionHeadViewModel = hiltViewModel()
) {
    var projectName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val descriptionWordCount = remember(description) {
        description.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }.size
    }
    val maxDescriptionWords = 150
    var client by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var currency by remember { mutableStateOf("INR") }
    var plannedStartDate by remember { mutableStateOf<Date?>(null) }
    var handoverDate by remember { mutableStateOf<Date?>(null) }
    var maintenanceDate by remember { mutableStateOf<Date?>(null) }
    var showPlannedStartDatePicker by remember { mutableStateOf(false) }
    var showHandoverDatePicker by remember { mutableStateOf(false) }
    var showMaintenanceDatePicker by remember { mutableStateOf(false) }
    var startDate by remember { mutableStateOf<Date?>(null) }
    var endDate by remember { mutableStateOf<Date?>(null) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    
    // Date picker states
    val plannedStartDatePickerState = rememberDatePickerState()
    val handoverDatePickerState = rememberDatePickerState()
    val maintenanceDatePickerState = rememberDatePickerState()
    val startDatePickerState = rememberDatePickerState()
    val endDatePickerState = rememberDatePickerState()
    var isFocused by remember { mutableStateOf(false) }
    
    // Date validation errors
    var handoverDateError by remember { mutableStateOf<String?>(null) }
    var maintenanceDateError by remember { mutableStateOf<String?>(null) }
    
    // Maintenance Date dropdown state
    var showMaintenanceDateDropdown by remember { mutableStateOf(false) }
    var selectedMaintenanceOption by remember { mutableStateOf<String?>(null) } // "1 Month", "2 Months", etc., or "Custom Date"
    
    // Toast context
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Autosave manager
    val draftManager = remember { ProjectDraftManager(context) }
    var isDraftLoaded by remember { mutableStateOf(false) }
    var selectedDraftIdState by remember { mutableStateOf<String?>(null) } // Start with null, will be set by LaunchedEffect
    // Track the last loaded draft ID to prevent reloading the same draft
    var lastLoadedDraftId by remember { mutableStateOf<String?>(null) }
    // Flag to prevent draft reloading after successful project creation
    var justSubmittedProject by remember { mutableStateOf(false) }
    
    // Update selectedDraftIdState when prop changes (from navigation) - this is critical for draft loading
    LaunchedEffect(selectedDraftId) {
        android.util.Log.d("NewProjectScreen", "🔄 LaunchedEffect(selectedDraftId) triggered - selectedDraftId: $selectedDraftId, current selectedDraftIdState: $selectedDraftIdState")
        if (selectedDraftId != null) {
            android.util.Log.d("NewProjectScreen", "📥 Draft ID received from navigation: $selectedDraftId")
            // Reset states to allow fresh loading
            isDraftLoaded = false
            lastLoadedDraftId = null
            // Set the draft ID state - this will trigger the loading LaunchedEffect
            selectedDraftIdState = selectedDraftId
            android.util.Log.d("NewProjectScreen", "✅ Set selectedDraftIdState to: $selectedDraftId")
        } else {
            // If selectedDraftId becomes null, reset states
            android.util.Log.d("NewProjectScreen", "ℹ️ selectedDraftId is null, resetting states")
            selectedDraftIdState = null
            lastLoadedDraftId = null
        }
    }
    
    // Team Assignment
    var selectedApprover by remember { mutableStateOf<User?>(null) }
    var selectedTeamMembers by remember { mutableStateOf<List<User>>(emptyList()) }
    var showApproverSearch by remember { mutableStateOf(false) }
    var showTeamMemberSearch by remember { mutableStateOf(false) }
    var approverSearchQuery by remember { mutableStateOf("") }
    var teamMemberSearchQuery by remember { mutableStateOf("") }
    
    // Debug logging for state changes
    LaunchedEffect(selectedTeamMembers) {
        android.util.Log.d("NewProjectScreen", "Selected team members updated: ${selectedTeamMembers.size}")
        selectedTeamMembers.forEach { user ->
            android.util.Log.d("NewProjectScreen", "Team member: ${user.name} (${user.uid})")
        }
    }
    
    LaunchedEffect(selectedApprover) {
        android.util.Log.d("NewProjectScreen", "Selected approver updated: ${selectedApprover?.name ?: "null"}")
    }
    
    // Safe team member operations
    fun addTeamMember(user: User) {
        try {
            android.util.Log.d("NewProjectScreen", "Adding team member: ${user.name} (${user.uid})")
            
            // Validate user object
            if (user.uid.isNullOrEmpty()) {
                android.util.Log.e("NewProjectScreen", "User UID is null or empty")
                Toast.makeText(context, "Invalid user data", Toast.LENGTH_SHORT).show()
                return
            }
            
            // Check if user is already selected
            val isAlreadySelected = selectedTeamMembers.any { selectedUser -> 
                selectedUser.uid == user.uid
            }
            
            if (!isAlreadySelected) {
                selectedTeamMembers = selectedTeamMembers + user
                android.util.Log.d("NewProjectScreen", "Successfully added team member. New count: ${selectedTeamMembers.size}")
            } else {
                android.util.Log.d("NewProjectScreen", "User already selected: ${user.name}")
                Toast.makeText(context, "${user.name} is already selected", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            android.util.Log.e("NewProjectScreen", "Error adding team member: ${e.message}", e)
            Toast.makeText(context, "Error adding team member: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    fun removeTeamMember(user: User) {
        try {
            android.util.Log.d("NewProjectScreen", "Removing team member: ${user.name} (${user.uid})")
            selectedTeamMembers = selectedTeamMembers.filter { it.uid != user.uid }
            android.util.Log.d("NewProjectScreen", "Successfully removed team member. New count: ${selectedTeamMembers.size}")
        } catch (e: Exception) {
            android.util.Log.e("NewProjectScreen", "Error removing team member: ${e.message}", e)
            Toast.makeText(context, "Error removing team member: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }
    
    // Department Budgets
    var departmentName by remember { mutableStateOf("") }
    var departmentBudgetAmount by remember { mutableStateOf("") }
    
    // Categories
    var categoryName by remember { mutableStateOf("") }
    var projectCategories by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // No predefined departments - users can type any department name
    
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val availableApprovers by viewModel.availableApprovers.collectAsState()
    val availableUsers by viewModel.availableUsers.collectAsState()
    val reviewData by viewModel.reviewData.collectAsState()
    val allExistingPhases by viewModel.allExistingPhases.collectAsState()
    val businessType by viewModel.businessType.collectAsState()
    val phases = remember { mutableStateListOf(PhaseDraft()) }
    var activePhaseIndexForStart by remember { mutableStateOf<Int?>(null) }
    var activePhaseIndexForEnd by remember { mutableStateOf<Int?>(null) }
    
    // Track which phases are expanded
    var expandedPhases by remember { mutableStateOf(setOf<Int>(0)) } // First phase expanded by default
    
    // Track if template has been loaded to prevent overwriting
    var isTemplateLoaded by remember { mutableStateOf(false) }
    
    // Internal template selection state (for dropdown)
    var selectedTemplateInternal by remember { mutableStateOf<ProjectTemplate?>(null) }
    var templateDropdownExpanded by remember { mutableStateOf(false) }
    
    // Load business type on screen initialization
    LaunchedEffect(Unit) {
        viewModel.loadBusinessType()
    }
    
    // Filter templates based on business type
    val availableTemplates = remember(ProjectTemplates.templates, businessType) {
        if (businessType != null) {
            val filtered = ProjectTemplates.templates.filter { 
                it.businessType == businessType 
            }
            android.util.Log.d("NewProjectScreen", "✅ Filtered ${filtered.size} templates for business type: $businessType")
            filtered.forEach { template ->
                android.util.Log.d("NewProjectScreen", "  - ${template.name} (${template.id})")
            }
            filtered
        } else {
            // If businessType is null, show all templates as fallback
            android.util.Log.d("NewProjectScreen", "⚠️ Business type is null, showing all templates")
            ProjectTemplates.templates
        }
    }
    
    // Use internal template if available, otherwise use parameter template
    val activeTemplate = selectedTemplateInternal ?: selectedTemplate
    
    // Load template data if provided (moved after phases declaration)
    // This LaunchedEffect should run FIRST and with highest priority
    LaunchedEffect(activeTemplate?.id) {
        if (activeTemplate != null && !isTemplateLoaded) {
            android.util.Log.d("NewProjectScreen", "📥 Loading template: ${activeTemplate.name}")
            android.util.Log.d("NewProjectScreen", "📥 Template has ${activeTemplate.phases.size} phases")
            
            // Description remains empty for user to fill (project name and client name also remain empty)
            // description = "" // Already empty, user can type their own description
            
            // Clear existing phases and pre-fill from template
            phases.clear()
            activeTemplate.phases.forEachIndexed { index, phase ->
                android.util.Log.d("NewProjectScreen", "  Phase ${index + 1}: ${phase.phaseName}, Departments: ${phase.departments.size}")
                phases.add(
                    PhaseDraft(
                        phaseName = phase.phaseName,
                        start = phase.start,
                        end = phase.end,
                        departments = phase.departments.map { dept ->
                            DepartmentDraft(
                                departmentName = dept.departmentName,
                                contractorMode = dept.contractorMode,
                                lineItems = dept.lineItems.toMutableList()
                            )
                        }.toMutableList(),
                        categories = phase.categories.toMutableList()
                    )
                )
            }
            
            // Expand first phase by default
            expandedPhases = setOf(0)
            
            // Mark template as loaded BEFORE other effects can interfere
            isTemplateLoaded = true
            android.util.Log.d("NewProjectScreen", "✅ Loaded template with ${phases.size} phases")
        } else if (activeTemplate == null) {
            // Reset flag when template is cleared
            isTemplateLoaded = false
        }
    }
    
    // For resubmitting REVIEW REJECTED projects
    val editingProject by viewModel.editingProject.collectAsState()
    var isProjectLoaded by remember { mutableStateOf(false) }
    
    // Update selectedDraftIdState when prop changes (from navigation) - this is critical for draft loading
    LaunchedEffect(selectedDraftId) {
        android.util.Log.d("NewProjectScreen", "🔄 LaunchedEffect(selectedDraftId) triggered - selectedDraftId: $selectedDraftId, current selectedDraftIdState: $selectedDraftIdState")
        if (selectedDraftId != null) {
            android.util.Log.d("NewProjectScreen", "📥 Draft ID received from navigation: $selectedDraftId")
            // Reset states to allow fresh loading
            isDraftLoaded = false
            lastLoadedDraftId = null
            // Set the draft ID state - this will trigger the loading LaunchedEffect
            selectedDraftIdState = selectedDraftId
            android.util.Log.d("NewProjectScreen", "✅ Set selectedDraftIdState to: $selectedDraftId")
        } else {
            // If selectedDraftId becomes null, reset states
            android.util.Log.d("NewProjectScreen", "ℹ️ selectedDraftId is null, resetting states")
            selectedDraftIdState = null
            lastLoadedDraftId = null
        }
    }
    
    // Load project data if projectIdForResubmission is provided
    LaunchedEffect(projectIdForResubmission) {
        if (projectIdForResubmission != null && projectIdForResubmission.isNotBlank() && !isProjectLoaded) {
            android.util.Log.d("NewProjectScreen", "🔄 Loading project for resubmission: $projectIdForResubmission")
            viewModel.loadProjectForEdit(projectIdForResubmission)
            isProjectLoaded = true
        }
    }
    
    // Track if project data has been loaded to prevent re-loading
    var isProjectDataLoaded by remember { mutableStateOf(false) }
    
    // Populate form fields when project is loaded
    LaunchedEffect(editingProject, projectIdForResubmission, availableApprovers, availableUsers) {
        editingProject?.let { project ->
            if (projectIdForResubmission != null && project.id == projectIdForResubmission && !isProjectDataLoaded) {
                android.util.Log.d("NewProjectScreen", "📥 Populating form with project data: ${project.name}")
                
                // Populate basic fields
                projectName = project.name
                description = project.description
                client = project.client
                location = project.location
                currency = project.currency.ifEmpty { "INR" }
                
                // Parse dates
                val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                
                project.startDate?.let { start ->
                    try {
                        plannedStartDate = inputFormat.parse(start)
                        plannedStartDate?.let {
                            plannedStartDatePickerState.selectedDateMillis = it.time
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("NewProjectScreen", "Error parsing start date: ${e.message}")
                    }
                }
                
                project.handoverDate?.let { handover ->
                    try {
                        handoverDate = inputFormat.parse(handover)
                        handoverDate?.let {
                            handoverDatePickerState.selectedDateMillis = it.time
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("NewProjectScreen", "Error parsing handover date: ${e.message}")
                    }
                }
                
                project.maintenanceDate?.let { maintenance ->
                    try {
                        maintenanceDate = inputFormat.parse(maintenance)
                        maintenanceDate?.let {
                            maintenanceDatePickerState.selectedDateMillis = it.time
                        }
                    } catch (e: Exception) {
                        android.util.Log.e("NewProjectScreen", "Error parsing maintenance date: ${e.message}")
                    }
                }
                
                // Load approver and team members (wait for available lists)
                val managerId = project.managerId ?: project.managerIds.firstOrNull()
                if (managerId != null && availableApprovers.isNotEmpty()) {
                    val approver = availableApprovers.find { it.phone == managerId }
                    if (approver != null) {
                        selectedApprover = approver
                    }
                }
                
                // Load team members (wait for available users)
                val teamMemberPhones = project.teamMembers
                if (availableUsers.isNotEmpty()) {
                    selectedTeamMembers = availableUsers.filter { it.phone in teamMemberPhones }
                }
                
                // Load phases from repository
                scope.launch {
                    try {
                        val projectPhases = viewModel.getPhasesForProject(projectIdForResubmission)
                        android.util.Log.d("NewProjectScreen", "📥 Loaded ${projectPhases.size} phases for resubmission")
                        
                        // Convert Phase to PhaseDraft
                        // Don't clear if template is loaded
                        if (!isTemplateLoaded) {
                            phases.clear()
                        }
                        if (projectPhases.isNotEmpty()) {
                            projectPhases.forEach { phase ->
                                val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                val startDate = phase.startDate?.let { dateFormat.parse(it) }
                                val endDate = phase.endDate?.let { dateFormat.parse(it) }
                                
                                val departments = phase.departments.map { (deptName, budget) ->
                                    val draft = DepartmentDraft(
                                        departmentName = deptName,
                                        contractorMode = ContractorMode.LABOUR_ONLY,
                                        lineItems = mutableListOf()
                                    )
                                    // Create a line item with the budget amount to maintain totalBudget
                                    if (budget > 0) {
                                        draft.lineItems.add(LineItem(quantity = 1.0, unitPrice = budget))
                                    }
                                    draft
                                }.toMutableList()
                                
                                phases.add(
                                    PhaseDraft(
                                        phaseName = phase.phaseName,
                                        start = startDate,
                                        end = endDate,
                                        departments = departments,
                                        categories = phase.categories.toMutableList()
                                    )
                                )
                            }
                            android.util.Log.d("NewProjectScreen", "✅ Converted ${phases.size} phases to PhaseDraft")
                        } else {
                            // If no phases, add at least one empty phase
                            phases.add(PhaseDraft())
                        }
                        
                        isProjectDataLoaded = true
                        android.util.Log.d("NewProjectScreen", "✅ Form populated with project data")
                    } catch (e: Exception) {
                        android.util.Log.e("NewProjectScreen", "❌ Error loading phases: ${e.message}", e)
                        // Add at least one empty phase if loading fails
                        if (phases.isEmpty()) {
                            phases.add(PhaseDraft())
                        }
                        isProjectDataLoaded = true
                    }
                }
            }
        }
    }
    
    // Field error tracking for auto-scroll
    var fieldError by remember { mutableStateOf<String?>(null) }
    var fieldErrorPhaseIndex by remember { mutableStateOf<Int?>(null) }
    
    // LazyListState for auto-scrolling to error fields
    val listState = rememberLazyListState()
    
    // Track scroll position to show/hide title in header
    val showTitleInHeader by remember {
        derivedStateOf {
            // Show title in header when scrolled past the title item or when title starts scrolling out
            listState.firstVisibleItemIndex > 0 || (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset > 50)
        }
    }
    
    // Track positions of form fields for auto-scroll
    val fieldPositions = remember { mutableStateMapOf<String, Float>() }
    
    // Track which reviewData we've loaded to prevent re-loading the same data
    var loadedReviewDataKey by remember { mutableStateOf<String?>(null) }
    val MintColor = Color(0xFF3EB489)
    
    // Load draft data on screen initialization (only if reviewData is empty)
    // Load draft by ID if selected from DraftProjectsScreen
    // This effect runs whenever selectedDraftIdState changes - loads draft data immediately
    LaunchedEffect(selectedDraftIdState) {
        android.util.Log.d("NewProjectScreen", "🔄 LaunchedEffect(selectedDraftIdState) triggered - selectedDraftIdState: $selectedDraftIdState, lastLoadedDraftId: $lastLoadedDraftId")
        if (selectedDraftIdState != null) {
            val draftId = selectedDraftIdState!!
            // Only load if this is a different draft than the one already loaded
            if (draftId != lastLoadedDraftId) {
                android.util.Log.d("NewProjectScreen", "🔄 Starting to load draft: $draftId (lastLoaded: $lastLoadedDraftId)")
                
                // Small delay to ensure UI is ready
                kotlinx.coroutines.delay(50)
                
                // Clear form first before loading new draft
                projectName = ""
                description = ""
                client = ""
                location = ""
                currency = "INR"
                plannedStartDate = null
                startDate = null
                endDate = null
                handoverDate = null
                maintenanceDate = null
                selectedApprover = null
                selectedTeamMembers = emptyList()
                // Don't clear phases if template is loaded
                if (!isTemplateLoaded) {
                    phases.clear()
                }
                projectCategories = emptyList()
                
                // Clear UI states
                showApproverSearch = false
                showTeamMemberSearch = false
                approverSearchQuery = ""
                teamMemberSearchQuery = ""
                showPlannedStartDatePicker = false
                showStartDatePicker = false
                showEndDatePicker = false
                showHandoverDatePicker = false
                showMaintenanceDatePicker = false
                showMaintenanceDateDropdown = false
                selectedMaintenanceOption = null
                
                // Reset date picker states
                plannedStartDatePickerState.selectedDateMillis = null
                startDatePickerState.selectedDateMillis = null
                endDatePickerState.selectedDateMillis = null
                handoverDatePickerState.selectedDateMillis = null
                maintenanceDatePickerState.selectedDateMillis = null
                
                // Clear autosave draft
                draftManager.clearDraft()
                
            val draft = draftManager.loadDraftById(draftId)
            if (draft != null) {
                android.util.Log.d("NewProjectScreen", "📥 Loading selected draft: $draftId")
                    android.util.Log.d("NewProjectScreen", "📋 Draft data - Name: ${draft.projectName}, Client: ${draft.client}, Location: ${draft.location}")
                    android.util.Log.d("NewProjectScreen", "📋 Draft phases: ${draft.phases.size}, Categories: ${draft.projectCategories.size}")
                
                // Immediately populate form fields from draft (don't wait for approvers/users)
                projectName = draft.projectName
                description = draft.description
                client = draft.client
                location = draft.location
                currency = draft.currency.ifEmpty { "INR" }
                plannedStartDate = draft.plannedStartDate?.let { Date(it) }
                startDate = draft.startDate?.let { Date(it) }
                endDate = draft.endDate?.let { Date(it) }
                    handoverDate = draft.handoverDate?.let { Date(it) }
                    maintenanceDate = draft.maintenanceDate?.let { Date(it) }
                    
                    android.util.Log.d("NewProjectScreen", "✅ Form fields populated - Name: $projectName, Client: $client")
                
                // Update date picker states
                plannedStartDate?.let {
                    plannedStartDatePickerState.selectedDateMillis = it.time
                }
                startDate?.let {
                    startDatePickerState.selectedDateMillis = it.time
                }
                endDate?.let {
                    endDatePickerState.selectedDateMillis = it.time
                }
                    handoverDate?.let {
                        handoverDatePickerState.selectedDateMillis = it.time
                    }
                    maintenanceDate?.let {
                        maintenanceDatePickerState.selectedDateMillis = it.time
                    }
                
                // Reconstruct phases immediately
                    // Don't clear if template is loaded
                    if (!isTemplateLoaded) {
                        phases.clear() // Clear any existing phases first
                    }
                if (draft.phases.isNotEmpty()) {
                    draft.phases.forEach { serializablePhase ->
                        phases.add(draftManager.fromSerializable(serializablePhase))
                    }
                    android.util.Log.d("NewProjectScreen", "✅ Phases loaded: ${draft.phases.size}")
                } else {
                    phases.add(PhaseDraft())
                }
                
                projectCategories = draft.projectCategories.toMutableList()
                
                    // Mark as loaded and track the loaded draft ID
                isDraftLoaded = true
                    lastLoadedDraftId = draftId
                android.util.Log.d("NewProjectScreen", "✅ Draft form fields loaded - waiting for approvers/users")
                    
                    // Show toast to user
                    Toast.makeText(context, "Draft loaded successfully", Toast.LENGTH_SHORT).show()
            } else {
                android.util.Log.e("NewProjectScreen", "❌ Draft not found: $draftId")
                selectedDraftIdState = null
                    lastLoadedDraftId = null
                    Toast.makeText(context, "Draft not found", Toast.LENGTH_SHORT).show()
            }
            }
        } else {
            // If selectedDraftIdState becomes null, reset the last loaded draft ID
            lastLoadedDraftId = null
        }
    }
    
    // Reconstruct approver and team members when they become available
    LaunchedEffect(selectedDraftIdState, availableApprovers, availableUsers) {
        // Don't load if we just submitted a project
        if (justSubmittedProject) return@LaunchedEffect
        selectedDraftIdState?.let { draftId ->
            val draft = draftManager.loadDraftById(draftId)
            if (draft != null) {
                // Reconstruct approver from UID (when approvers are loaded)
                if (draft.approverUid != null && availableApprovers.isNotEmpty() && selectedApprover == null) {
                    val approver = availableApprovers.find { it.uid == draft.approverUid }
                    if (approver != null) {
                        selectedApprover = approver
                        android.util.Log.d("NewProjectScreen", "✅ Approver loaded: ${approver.name}")
                    }
                }
                
                // Reconstruct team members from UIDs (when users are loaded)
                if (draft.teamMemberUids.isNotEmpty() && availableUsers.isNotEmpty() && selectedTeamMembers.isEmpty()) {
                    val teamMembers = draft.teamMemberUids.mapNotNull { uid ->
                        availableUsers.find { it.uid == uid }
                    }
                    if (teamMembers.isNotEmpty()) {
                        selectedTeamMembers = teamMembers
                        android.util.Log.d("NewProjectScreen", "✅ Team members loaded: ${teamMembers.size}")
                    }
                }
                
                // Clear the draft ID after everything is loaded (don't show duplicate toast)
                if (availableApprovers.isNotEmpty() && availableUsers.isNotEmpty()) {
                    selectedDraftIdState = null
                    android.util.Log.d("NewProjectScreen", "✅ Selected draft fully loaded - Form ready for editing")
                }
            }
        }
    }
    
    LaunchedEffect(Unit) {
        // Only load autosave draft if no selected draft is being loaded and form is empty
        // Wait a bit to ensure selectedDraftId is processed first
        kotlinx.coroutines.delay(300) // Increased delay to ensure draft loading happens first
        // Don't load autosave if we just submitted a project, have a selected draft ID to load, or if template is loaded
        android.util.Log.d("NewProjectScreen", "📥 [INIT DRAFT] Checking conditions - justSubmittedProject: $justSubmittedProject, reviewData.projectName: '${reviewData.projectName}', isDraftLoaded: $isDraftLoaded, projectName: '$projectName'")
        // Safeguard: If form is empty but reviewData exists, form was just cleared after submission - don't load draft
        if (projectName.isEmpty() && reviewData.projectName.isNotEmpty()) {
            android.util.Log.d("NewProjectScreen", "⏸️ [INIT DRAFT] Skipping - form empty but reviewData exists (form was just cleared)")
            isDraftLoaded = true // Mark as loaded to prevent further attempts
            return@LaunchedEffect
        }
        // Only load draft if form is empty (fresh form) and reviewData is also empty
        if (!justSubmittedProject && reviewData.projectName.isEmpty() && !isDraftLoaded && selectedDraftIdState == null && selectedDraftId == null && activeTemplate == null && projectName.isEmpty()) {
            android.util.Log.d("NewProjectScreen", "📥 [INIT DRAFT] Loading autosave draft (no selected draft ID)")
            val draft = draftManager.loadDraft()
            if (draft != null) {
                android.util.Log.d("NewProjectScreen", "📥 Loading draft data")
                
                // Populate form fields from draft
                projectName = draft.projectName
                description = draft.description
                client = draft.client
                location = draft.location
                currency = draft.currency.ifEmpty { "INR" }
                plannedStartDate = draft.plannedStartDate?.let { Date(it) }
                startDate = draft.startDate?.let { Date(it) }
                endDate = draft.endDate?.let { Date(it) }
                handoverDate = draft.handoverDate?.let { Date(it) }
                maintenanceDate = draft.maintenanceDate?.let { Date(it) }
                
                // Update date picker states
                handoverDate?.let {
                    handoverDatePickerState.selectedDateMillis = it.time
                }
                maintenanceDate?.let {
                    maintenanceDatePickerState.selectedDateMillis = it.time
                }
                
                // Reconstruct approver from UID
                if (draft.approverUid != null) {
                    val approver = availableApprovers.find { it.uid == draft.approverUid }
                    if (approver != null) {
                        selectedApprover = approver
                    }
                }
                
                // Reconstruct team members from UIDs
                if (draft.teamMemberUids.isNotEmpty()) {
                    val teamMembers = draft.teamMemberUids.mapNotNull { uid ->
                        availableUsers.find { it.uid == uid }
                    }
                    selectedTeamMembers = teamMembers
                }
                
                // Reconstruct phases
                // Don't clear if template is loaded
                if (!isTemplateLoaded) {
                    phases.clear()
                }
                if (draft.phases.isNotEmpty()) {
                    draft.phases.forEach { serializablePhase ->
                        phases.add(draftManager.fromSerializable(serializablePhase))
                    }
                } else {
                    phases.add(PhaseDraft())
                }
                
                projectCategories = draft.projectCategories
                isDraftLoaded = true
                android.util.Log.d("NewProjectScreen", "✅ Draft loaded successfully")
            } else {
                isDraftLoaded = true // Mark as loaded even if no draft exists
            }
        } else {
            isDraftLoaded = true
        }
    }
    
    // Reconstruct approver and team members when available users/approvers are loaded
    LaunchedEffect(availableApprovers, availableUsers, isDraftLoaded) {
        // Don't load draft if we just submitted a project
        if (!justSubmittedProject && isDraftLoaded) {
            val draft = draftManager.loadDraft()
            if (draft != null && reviewData.projectName.isEmpty()) {
                // Reconstruct approver if not already set
                if (selectedApprover == null && draft.approverUid != null) {
                    val approver = availableApprovers.find { it.uid == draft.approverUid }
                    if (approver != null) {
                        selectedApprover = approver
                    }
                }
                
                // Reconstruct team members if not already set
                if (selectedTeamMembers.isEmpty() && draft.teamMemberUids.isNotEmpty()) {
                    val teamMembers = draft.teamMemberUids.mapNotNull { uid ->
                        availableUsers.find { it.uid == uid }
                    }
                    if (teamMembers.isNotEmpty()) {
                        selectedTeamMembers = teamMembers
                    }
                }
            }
        }
    }
    
    // Load data from reviewData when available (e.g., when returning from Review screen via Edit button)
    // This happens when user clicks "Edit" on Review screen and navigates back
    LaunchedEffect(reviewData.projectName) {
        // Don't load reviewData if we just submitted a project (to prevent reloading after successful submission)
        if (justSubmittedProject) {
            android.util.Log.d("NewProjectScreen", "⏸️ [REVIEW DATA] Skipping load - just submitted project (flag: true)")
            return@LaunchedEffect
        }
        
        // Additional safeguard: Don't load if form is empty (indicating we just cleared it after submission)
        // This prevents reloading even if justSubmittedProject flag timing is off
        if (projectName.isEmpty() && reviewData.projectName.isNotEmpty()) {
            android.util.Log.d("NewProjectScreen", "⏸️ [REVIEW DATA] Skipping load - form is empty but reviewData exists (likely just cleared after submission)")
            android.util.Log.d("NewProjectScreen", "⏸️ [REVIEW DATA] projectName: '$projectName', reviewData.projectName: '${reviewData.projectName}'")
            return@LaunchedEffect
        }
        
        // Create a unique key from reviewData to detect changes
        val reviewDataKey = if (reviewData.projectName.isNotEmpty()) {
            "${reviewData.projectName}_${reviewData.phases.size}_${reviewData.teamMembers.size}"
        } else {
            null
        }
        
        // Load if we have reviewData and haven't loaded this specific data yet
        // Don't load if template is already loaded
        if (reviewData.projectName.isNotEmpty() && loadedReviewDataKey != reviewDataKey && activeTemplate == null) {
            android.util.Log.d("NewProjectScreen", "📥 [REVIEW DATA] Loading data from reviewData: ${reviewData.projectName}")
            android.util.Log.d("NewProjectScreen", "📥 [REVIEW DATA] justSubmittedProject: $justSubmittedProject, loadedReviewDataKey: $loadedReviewDataKey, reviewDataKey: $reviewDataKey")
            
            // Populate all form fields from reviewData
            projectName = reviewData.projectName
            description = reviewData.description
            client = reviewData.client
            location = reviewData.location
            currency = reviewData.currency.ifEmpty { "INR" }
            selectedApprover = reviewData.approver
            selectedTeamMembers = reviewData.teamMembers.toList()
            
            // Clear existing phases and populate from reviewData
            // Don't clear if template is loaded
            if (!isTemplateLoaded) {
                phases.clear()
            }
            reviewData.phases.forEach { phase ->
                phases.add(
                    PhaseDraft(
                        phaseName = phase.phaseName,
                        start = phase.start,
                        end = phase.end,
                        departments = phase.departments.toMutableList(),
                        categories = phase.categories.toMutableList()
                    )
                )
            }
            
            // If no phases in reviewData, ensure at least one empty phase exists
            if (phases.isEmpty()) {
                phases.add(PhaseDraft())
            }
            
            loadedReviewDataKey = reviewDataKey
            android.util.Log.d("NewProjectScreen", "Successfully loaded reviewData. Phases: ${phases.size}, Approver: ${reviewData.approver?.name}, Team Members: ${reviewData.teamMembers.size}")
        } else if (reviewData.projectName.isEmpty()) {
            // Reset key when reviewData is cleared
            loadedReviewDataKey = null
        }
    }
    
    // Debug logging for available data
    LaunchedEffect(availableUsers) {
        android.util.Log.d("NewProjectScreen", "Available users updated: ${availableUsers.size}")
        availableUsers.forEach { user ->
            android.util.Log.d("NewProjectScreen", "Available user: ${user.name} (${user.uid})")
        }
    }
    
    LaunchedEffect(availableApprovers) {
        android.util.Log.d("NewProjectScreen", "Available approvers updated: ${availableApprovers.size}")
        availableApprovers.forEach { approver ->
            android.util.Log.d("NewProjectScreen", "Available approver: ${approver.name} (${approver.uid})")
        }
    }
    
    // Handle success - Clear form fields but keep reviewData intact
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            android.util.Log.d("NewProjectScreen", "🔄 [SUCCESS HANDLER] Processing success message - clearing form fields only")
            android.util.Log.d("NewProjectScreen", "🔄 [SUCCESS HANDLER] Current projectName: '$projectName', reviewData.projectName: '${reviewData.projectName}'")
            
            // Set flag IMMEDIATELY to prevent any LaunchedEffects from reloading data
            justSubmittedProject = true
            android.util.Log.d("NewProjectScreen", "✅ [SUCCESS HANDLER] justSubmittedProject flag set to true (preventing reload)")
            
            // Clear draft data (but keep reviewData intact as requested)
            draftManager.clearDraft()
            android.util.Log.d("NewProjectScreen", "✅ [SUCCESS HANDLER] Draft cleared")
            
            // Clear all form fields to reset form to initial state (FAST - no delays)
            projectName = ""
            description = ""
            client = ""
            location = ""
            currency = "INR"
            plannedStartDate = null
            handoverDate = null
            maintenanceDate = null
            startDate = null
            endDate = null
            selectedApprover = null
            selectedTeamMembers = emptyList()
            
            // Clear phases and add one empty phase
            phases.clear()
            phases.add(PhaseDraft())
            
            // Clear categories
            projectCategories = emptyList()
            
            // Clear template selection
            selectedTemplateInternal = null
            isTemplateLoaded = false
            templateDropdownExpanded = false
            
            // Reset expanded phases to first phase
            expandedPhases = setOf(0)
            
            // Clear field errors
            fieldError = null
            fieldErrorPhaseIndex = null
            
            // Clear UI states
            showApproverSearch = false
            showTeamMemberSearch = false
            approverSearchQuery = ""
            teamMemberSearchQuery = ""
            showPlannedStartDatePicker = false
            showHandoverDatePicker = false
            showMaintenanceDatePicker = false
            showStartDatePicker = false
            showEndDatePicker = false
            showMaintenanceDateDropdown = false
            selectedMaintenanceOption = null
            handoverDateError = null
            maintenanceDateError = null
            
            // Reset date picker states
            plannedStartDatePickerState.selectedDateMillis = null
            handoverDatePickerState.selectedDateMillis = null
            maintenanceDatePickerState.selectedDateMillis = null
            startDatePickerState.selectedDateMillis = null
            endDatePickerState.selectedDateMillis = null
            
            // Reset draft loaded state - set to true to prevent autosave from reloading
            isDraftLoaded = true
            selectedDraftIdState = null
            lastLoadedDraftId = null
            
            // Reset loadedReviewDataKey to prevent reviewData from reloading
            loadedReviewDataKey = null
            
            android.util.Log.d("NewProjectScreen", "✅ [SUCCESS HANDLER] Form fields cleared - projectName: '$projectName', phases: ${phases.size}")
            android.util.Log.d("NewProjectScreen", "✅ [SUCCESS HANDLER] reviewData.projectName (kept intact): '${reviewData.projectName}'")
            
            // Clear success message and navigate immediately (FAST)
            viewModel.clearSuccessMessage()
            android.util.Log.d("NewProjectScreen", "✅ [SUCCESS HANDLER] Success message cleared, navigating back")
            
            // Navigate back immediately (no delay for speed)
            onProjectCreated()
            
            // Reset the flag after navigation completes (longer delay to ensure recomposition doesn't reload)
            kotlinx.coroutines.delay(3000) // Increased to 3 seconds to ensure all recompositions complete
            justSubmittedProject = false
            android.util.Log.d("NewProjectScreen", "✅ [SUCCESS HANDLER] justSubmittedProject flag reset - autosave can resume")
        }
    }
    
    // Reset justSubmittedProject flag when user starts entering data
    LaunchedEffect(projectName, description, client, location) {
        // If user starts typing in any field, reset the flag to allow autosave
        if (justSubmittedProject && (projectName.isNotEmpty() || description.isNotEmpty() || client.isNotEmpty() || location.isNotEmpty())) {
            justSubmittedProject = false
            android.util.Log.d("NewProjectScreen", "✅ User started entering data - justSubmittedProject flag reset")
        }
    }
    
    // Autosave: Save draft whenever form fields change
    LaunchedEffect(
        projectName, description, client, location, currency,
        plannedStartDate, startDate, endDate,
        selectedApprover?.uid, selectedTeamMembers.map { it.uid },
        phases.size, projectCategories
    ) {
        // Don't save if we just submitted a project (to prevent saving empty form)
        // Only save if draft has been loaded (to avoid saving empty initial state)
        // and if reviewData is empty (to avoid conflicts with edit flow)
        if (!justSubmittedProject && isDraftLoaded && reviewData.projectName.isEmpty()) {
            val draft = ProjectDraft(
                projectName = projectName,
                description = description,
                client = client,
                location = location,
                currency = currency,
                plannedStartDate = plannedStartDate?.time,
                startDate = startDate?.time,
                endDate = endDate?.time,
                handoverDate = handoverDate?.time,
                maintenanceDate = maintenanceDate?.time,
                approverUid = selectedApprover?.uid,
                teamMemberUids = selectedTeamMembers.map { it.uid },
                phases = phases.map { draftManager.toSerializable(it) },
                projectCategories = projectCategories
            )
            draftManager.saveDraft(draft)
        }
    }
    
    // Autosave: Save draft whenever phases change (content, not just size)
    LaunchedEffect(phases) {
        // Don't save if we just submitted a project (to prevent saving empty form)
        if (!justSubmittedProject && isDraftLoaded && reviewData.projectName.isEmpty()) {
            val draft = ProjectDraft(
                projectName = projectName,
                description = description,
                client = client,
                location = location,
                currency = currency,
                plannedStartDate = plannedStartDate?.time,
                startDate = startDate?.time,
                endDate = endDate?.time,
                handoverDate = handoverDate?.time,
                maintenanceDate = maintenanceDate?.time,
                approverUid = selectedApprover?.uid,
                teamMemberUids = selectedTeamMembers.map { it.uid },
                phases = phases.map { draftManager.toSerializable(it) },
                projectCategories = projectCategories
            )
            draftManager.saveDraft(draft)
        }
    }
    
    
    // Date formatters
    val dateFormatter = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    
    // Auto-scroll to error field when field error occurs
    LaunchedEffect(fieldError, fieldErrorPhaseIndex) {
        fieldError?.let { fieldName ->
            // Small delay to ensure the error message and LazyColumn have rendered
            kotlinx.coroutines.delay(300)
            
            try {
                // Calculate the item index based on field type
                // LazyColumn structure: 0=TopBar, 1=PROJECT DETAILS, then phases (2, 3, ...), then TEAM ASSIGNMENT
                val itemIndex = when {
                    fieldName == "projectName" || 
                    fieldName == "description" || 
                    fieldName == "client" || 
                    fieldName == "location" || 
                    fieldName == "currency" -> 1 // PROJECT DETAILS section
                    fieldName == "approver" || fieldName == "teamMembers" -> {
                        // TEAM ASSIGNMENT section comes after all phases
                        // Index = 1 (PROJECT DETAILS) + phases.size + 1 (TEAM ASSIGNMENT)
                        1 + phases.size + 1
                    }
                    fieldName.startsWith("phaseName_") || 
                    fieldName.startsWith("phaseNameDuplicate_") ||
                    fieldName.startsWith("startDate_") || 
                    fieldName.startsWith("endDate_") || 
                    fieldName.startsWith("departments_") ||
                    fieldName.startsWith("departmentsDuplicate_") -> {
                        // Phase field - find the phase index
                        val phaseIndex = fieldErrorPhaseIndex ?: 0
                        // Index = 1 (PROJECT DETAILS) + phaseIndex + 1 (the phase itself)
                        1 + phaseIndex + 1
                    }
                    else -> {
                        // Default to first phase or PROJECT DETAILS
                        val phaseIndex = fieldErrorPhaseIndex ?: 0
                        1 + phaseIndex + 1
                    }
                }
                
                // Scroll to the section containing the error field
                // Calculate scroll offset based on field position if available
                val fieldPosition = fieldPositions[fieldName]
                val scrollOffset = if (fieldPosition != null && fieldPosition > 0) {
                    // Convert pixel position to dp offset (approximately 3.5 pixels per dp)
                    // Add some padding (28dp ≈ 100 pixels) to show the field label clearly
                    ((fieldPosition - 100f) / 3.5f).coerceAtLeast(0f).toInt()
                } else {
                    0
                }
                
                listState.animateScrollToItem(
                    index = itemIndex.coerceAtMost(listState.layoutInfo.totalItemsCount - 1),
                    scrollOffset = scrollOffset
                )
            } catch (e: Exception) {
                // If scrolling fails, try to scroll to the first item
                try {
                    listState.animateScrollToItem(0)
                } catch (ex: Exception) {
                    // Ignore scroll errors
                }
            }
        }
    }
    
    // Bottom sheet state - expand to 95% of screen
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    
    // Expand sheet on launch
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
    
    ModalBottomSheet(
        onDismissRequest = onNavigateBack,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F5),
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // Fixed Top App Bar
                Surface(
                    color = Color(0xFFEEEEEE),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onNavigateBack) {
                            Text(
                                "Cancel",
                                color = Color(0xFF8E8E93),
                                fontSize = 22.sp
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        
                        // Show title in header when scrolled
                        AnimatedVisibility(
                            visible = showTitleInHeader,
                            enter = fadeIn() + slideInHorizontally(),
                            exit = fadeOut() + slideOutHorizontally()
                        ) {

                                Text(
                                    text = if (projectIdForResubmission != null) "Edit Project" else "New Project",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black,
                                    textAlign = TextAlign.Center
                                )

                        }


                        Spacer(modifier = Modifier.weight(1f))
                        
                        // Refresh/Clear icon
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    Color(0xFFFF9800).copy(alpha = 0.1f),
                                    CircleShape
                                )
                                .clickable { 
                                // Clear all fields
                                projectName = ""
                                description = ""
                                client = ""
                                location = ""
                                currency = "INR"
                                plannedStartDate = null
                                startDate = null
                                endDate = null
                                selectedApprover = null
                                selectedTeamMembers = emptyList()
                                phases.clear()
                                phases.add(PhaseDraft())
                                projectCategories = emptyList()
                                
                                // Clear UI states
                                showApproverSearch = false
                                showTeamMemberSearch = false
                                approverSearchQuery = ""
                                teamMemberSearchQuery = ""
                                showPlannedStartDatePicker = false
                                showStartDatePicker = false
                                showEndDatePicker = false
                                
                                // Clear draft
                                draftManager.clearDraft()
                                
                                // Reset date picker states
                                plannedStartDatePickerState.selectedDateMillis = null
                                startDatePickerState.selectedDateMillis = null
                                endDatePickerState.selectedDateMillis = null
                                
                                Toast.makeText(context, "All fields cleared", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "Clear All Fields",
                                tint = Color(0xFFFF9800),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        
                        // Download/Save icon - Save current form as draft
                        IconButton(
                            onClick = { 
                                // Save current form state as draft
                                // Preserve the draft ID and projectId if we're updating an existing draft
                                val existingDraftId = selectedDraftIdState
                                val existingDraft = existingDraftId?.let { draftManager.loadDraftById(it) }
                                val draft = ProjectDraft(
                                    id = existingDraftId ?: java.util.UUID.randomUUID().toString(), // Use existing ID if available, otherwise generate new
                                    projectId = projectIdForResubmission ?: existingDraft?.projectId, // Use projectIdForResubmission or existing draft's projectId
                                    projectName = projectName,
                                    description = description,
                                    client = client,
                                    location = location,
                                    currency = currency,
                                    plannedStartDate = plannedStartDate?.time,
                                    startDate = startDate?.time,
                                    endDate = endDate?.time,
                                    handoverDate = handoverDate?.time,
                                    maintenanceDate = maintenanceDate?.time,
                                    approverUid = selectedApprover?.uid,
                                    teamMemberUids = selectedTeamMembers.map { it.uid },
                                    phases = phases.map { draftManager.toSerializable(it) },
                                    projectCategories = projectCategories
                                )
                                draftManager.saveDraftToList(draft)
                                
                                // Clear all fields after saving draft
                                projectName = ""
                                description = ""
                                client = ""
                                location = ""
                                currency = "INR"
                                plannedStartDate = null
                                startDate = null
                                endDate = null
                                handoverDate = null
                                maintenanceDate = null
                                selectedApprover = null
                                selectedTeamMembers = emptyList()
                                phases.clear()
                                phases.add(PhaseDraft())
                                projectCategories = emptyList()
                                
                                // Clear UI states
                                showApproverSearch = false
                                showTeamMemberSearch = false
                                approverSearchQuery = ""
                                teamMemberSearchQuery = ""
                                showPlannedStartDatePicker = false
                                showStartDatePicker = false
                                showEndDatePicker = false
                                showHandoverDatePicker = false
                                showMaintenanceDatePicker = false
                                showMaintenanceDateDropdown = false
                                selectedMaintenanceOption = null
                                
                                // Clear autosave draft
                                draftManager.clearDraft()
                                
                                // Reset date picker states
                                plannedStartDatePickerState.selectedDateMillis = null
                                startDatePickerState.selectedDateMillis = null
                                endDatePickerState.selectedDateMillis = null
                                handoverDatePickerState.selectedDateMillis = null
                                maintenanceDatePickerState.selectedDateMillis = null
                                
                                // Reset draft loaded state
                                isDraftLoaded = false
                                selectedDraftIdState = null
                                
                                Toast.makeText(context, "Draft saved successfully. All fields cleared.", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(
                                Icons.Default.FileDownload,
                                contentDescription = "Save Draft",
                            tint = Color(0xFF007AFF)
                            )
                        }
                    }
                }
                
                // Scrollable Content
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    state = listState
                ) {
        // Rejection Reason Display (if project is REVIEW REJECTED)
        editingProject?.let { project ->
            if (project.status == "REVIEW REJECTED" && !project.rejectionReason.isNullOrBlank() && projectIdForResubmission != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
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
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFF44336),
                                    modifier = Modifier.size(24.dp)
                                )
                                Text(
                                    text = "Rejection Reason",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF44336)
                                )
                            }
                            Text(
                                text = project.rejectionReason ?: "",
                                fontSize = 14.sp,
                                color = Color.Black,
                                lineHeight = 20.sp
                            )
                            Text(
                                text = "Please review and update the project details, then resubmit for approval.",
                                fontSize = 13.sp,
                                color = Color(0xFF666666),
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    }
                }
            }
        }
        
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                // New Project Header - below top bar (hide when scrolled)
                AnimatedVisibility(
                    visible = !showTitleInHeader,
                    enter = fadeIn() + slideInVertically(),
                    exit = fadeOut() + slideOutVertically()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 24.dp)
                    ) {
                        Text(
                            text = if (projectIdForResubmission != null) "Edit Project" else "New Project",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        // Template Selection Dropdown
                        Spacer(modifier = Modifier.height(16.dp))
                        ExposedDropdownMenuBox(
                            expanded = templateDropdownExpanded,
                            onExpandedChange = { templateDropdownExpanded = it }
                        ) {
                            // Gradient background brush (blue to purple with 0.15 opacity)
                            val gradientBrush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Blue.copy(alpha = 0.15f),
                                    Color(0xFF9C27B0).copy(alpha = 0.15f) // Purple
                                ),
                                start = Offset(0f, 0f), // topLeading
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY) // bottomTrailing
                            )
                            
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start =100.dp)
                                    .background(
                                        brush = gradientBrush,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                OutlinedTextField(
                                    value = activeTemplate?.name ?: "",
                                    onValueChange = { },
                                    readOnly = true,
                                    placeholder = {
                                        Text(
                                            "Select a template",
                                            color = Color(0xFF8E8E93)
                                        )
                                    },
                                    leadingIcon = {
                                        if (activeTemplate != null) {
                                            Icon(
                                                activeTemplate.icon,
                                                contentDescription = null,
                                                tint = Color(0xFF007AFF),
                                                modifier = Modifier.size(20.dp)
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(id = R.drawable.template),
                                                contentDescription = null,
                                                tint = Color(0xFF007AFF),
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    },
                                    trailingIcon = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(end = 4.dp)
                                        ) {
                                            if (activeTemplate != null) {
                                                IconButton(
                                                    onClick = {
                                                        selectedTemplateInternal = null
                                                        templateDropdownExpanded = false
                                                        // Clear template loaded flag to allow re-selection
                                                        isTemplateLoaded = false
                                                        // Clear phases
                                                        phases.clear()
                                                        phases.add(PhaseDraft())
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    /*Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Clear Template",
                                                        tint = Color(0xFF8E8E93),
                                                        modifier = Modifier.size(16.dp)
                                                    )*/
                                                }
                                            }
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = null,
                                                tint = Color.Gray,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .rotate(if (templateDropdownExpanded) 180f else 0f)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                        /*.padding(start = 70.dp)*/
                                        .clickable { templateDropdownExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedBorderColor = Color.Transparent,
                                        unfocusedBorderColor = Color.Transparent,
                                        focusedTextColor = if (activeTemplate != null) Color.Black else Color(0xFF8E8E93),
                                        unfocusedTextColor = if (activeTemplate != null) Color.Black else Color(0xFF8E8E93)
                                    )
                                )
                            }
                            ExposedDropdownMenu(
                                expanded = templateDropdownExpanded,
                                onDismissRequest = { templateDropdownExpanded = false },
                                modifier = Modifier.background(Color.White)
                            ) {
                                if (availableTemplates.isEmpty()) {
                                    DropdownMenuItem(
                                        text = { Text("No templates available") },
                                        onClick = { }
                                    )
                                } else {
                                    availableTemplates.forEachIndexed { index, template ->
                                        val isSelected = activeTemplate?.id == template.id
                                        DropdownMenuItem(
                                            text = { 
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Icon(
                                                            template.icon,
                                                            contentDescription = null,
                                                            tint = Color(0xFF007AFF),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Text(
                                                            text = template.name,
                                                            color = if (isSelected) Color(0xFF007AFF) else Color.Black,
                                                            fontSize = 17.sp,
                                                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                                                        )
                                                    }
                                                    if (isSelected) {
                                                        Icon(
                                                            Icons.Default.Check,
                                                            contentDescription = "Selected",
                                                            tint = Color(0xFF007AFF),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = {
                                                selectedTemplateInternal = template
                                                templateDropdownExpanded = false
                                                // Reset template loaded flag to allow loading
                                                isTemplateLoaded = false
                                                android.util.Log.d("NewProjectScreen", "✅ Template selected: ${template.name}")
                                            },
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                            colors = MenuDefaults.itemColors(
                                                textColor = if (isSelected) Color(0xFF007AFF) else Color.Black
                                            )
                                        )
                                        if (index < availableTemplates.size - 1) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(horizontal = 0.dp),
                                                color = Color(0xFFE5E5EA),
                                                thickness = 1.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // View Draft Project Creations Banner
                if (draftManager.hasDrafts()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToDraftProjects() }
                            .padding(bottom = 16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)), // Light blue background
                        shape = RoundedCornerShape(12.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp), // Reduced vertical padding
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = Color(0xFF007AFF), // Blue icon to match text
                                    modifier = Modifier.size(20.dp) // Slightly smaller icon
                                )
                                Text(
                                    text = "View Draft Project Creations",
                                    fontSize = 15.sp, // Slightly smaller font
                                    fontWeight = FontWeight.Normal, // Regular weight instead of Medium
                                    color = Color(0xFF007AFF) // Blue text color
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.ArrowForward,
                                contentDescription = null,
                                tint = Color(0xFF007AFF), // Blue arrow to match
                                modifier = Modifier.size(18.dp) // Slightly smaller arrow
                            )
                        }
                    }
                }
                
                // PROJECT DETAILS Section - iOS White Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Project icon with blue circular background
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(
                                        Color(0xFF007AFF),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Business,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "PROJECT DETAILS",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        
                        // Template description (if template is selected)
                        activeTemplate?.let { template ->
                            val templateDescription = getTemplateDescription(template.name)
                            Text(
                                text = templateDescription,
                                fontSize = 14.sp,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                            )
                        }
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            fieldPositions["projectName"] = coordinates.positionInParent().y
                        }
                ) {
                    Text(
                        text = "Project Name",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                OutlinedTextField(
                    value = projectName,
                    onValueChange = { 
                        projectName = it
                        // Clear error when user starts typing
                        if (fieldError == "projectName") {
                            fieldError = null
                        }
                    },
                        placeholder = { Text("Enter project name", color = Color(0xFF8E8E93)) },
                        modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            isError = fieldError == "projectName",
                            supportingText = if (fieldError == "projectName") {
                                { Text("Project name is required", color = Color(0xFFD32F2F)) }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF2F2F7),
                            unfocusedContainerColor = Color(0xFFF2F2F7),
                                focusedBorderColor = if (fieldError == "projectName") Color(0xFFD32F2F) else Color(0xFF007AFF),
                                unfocusedBorderColor = if (fieldError == "projectName") Color(0xFFD32F2F) else Color(0xFFE0E0E0),
                                errorBorderColor = Color(0xFFD32F2F)
                            )
                )
                }
                
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Color(0xFFE5E5EA),
                    thickness = 1.dp
                )
                
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { coordinates ->
                            fieldPositions["description"] = coordinates.positionInParent().y
                        }
                ) {
                    Text(
                        text = "Description",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                OutlinedTextField(
                    value = description,
                    onValueChange = { newText ->
                        // Count words
                        val words = newText.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
                        val wordCount = words.size
                        
                        // Only update if within word limit
                        if (wordCount <= maxDescriptionWords) {
                            description = newText
                            // Clear error when user starts typing
                            if (fieldError == "description" || fieldError == "descriptionWordLimit") {
                                fieldError = null
                            }
                        } else {
                            // Show error but don't update text
                            fieldError = "descriptionWordLimit"
                        }
                    },
                    placeholder = { Text("Enter description (max 150 words)", color = Color(0xFF8E8E93)) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    minLines = 3,
                    isError = fieldError == "description" || fieldError == "descriptionWordLimit",
                    supportingText = {
                        when {
                            fieldError == "description" -> {
                                Text("Description is required", color = Color(0xFFD32F2F))
                            }
                            fieldError == "descriptionWordLimit" -> {
                                Text("Description must not exceed 150 words. Current: $descriptionWordCount/$maxDescriptionWords", color = Color(0xFFD32F2F))
                            }
                            else -> {
                                Text("$descriptionWordCount/$maxDescriptionWords words", color = Color(0xFF8E8E93))
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color(0xFFF2F2F7),
                        unfocusedContainerColor = Color(0xFFF2F2F7),
                        focusedBorderColor = when {
                            fieldError == "description" || fieldError == "descriptionWordLimit" -> Color(0xFFD32F2F)
                            else -> Color(0xFF007AFF)
                        },
                        unfocusedBorderColor = when {
                            fieldError == "description" || fieldError == "descriptionWordLimit" -> Color(0xFFD32F2F)
                            else -> Color(0xFFE0E0E0)
                        },
                        errorBorderColor = Color(0xFFD32F2F)
                    )
                )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Color(0xFFE5E5EA),
                    thickness = 1.dp
                )

                        // Client
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["client"] = coordinates.positionInParent().y
                                }
                        ) {
                            Text(
                                text = "Client",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        OutlinedTextField(
                            value = client,
                            onValueChange = { 
                                client = it
                                // Clear error when user starts typing
                                if (fieldError == "client") {
                                    fieldError = null
                                }
                            },
                                placeholder = { Text("Enter client name", color = Color(0xFF8E8E93)) },
                                modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            isError = fieldError == "client",
                            supportingText = if (fieldError == "client") {
                                { Text("Client is required", color = Color(0xFFD32F2F)) }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF5F5F5),
                                unfocusedContainerColor = Color(0xFFF5F5F5),
                                focusedBorderColor = if (fieldError == "client") Color(0xFFD32F2F) else Color(0xFF007AFF),
                                unfocusedBorderColor = if (fieldError == "client") Color(0xFFD32F2F) else Color(0xFFE0E0E0),
                                errorBorderColor = Color(0xFFD32F2F)
                            )
                            )
                        }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Color(0xFFE5E5EA),
                    thickness = 1.dp
                        )

                        // Location
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["location"] = coordinates.positionInParent().y
                                }
                        ) {
                            Text(
                                text = "Location",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        OutlinedTextField(
                            value = location,
                            onValueChange = { 
                                location = it
                                // Clear error when user starts typing
                                if (fieldError == "location") {
                                    fieldError = null
                                }
                            },
                                placeholder = { Text("Enter location", color = Color(0xFF8E8E93)) },
                                modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            isError = fieldError == "location",
                            supportingText = if (fieldError == "location") {
                                { Text("Location is required", color = Color(0xFFD32F2F)) }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF5F5F5),
                                unfocusedContainerColor = Color(0xFFF5F5F5),
                                focusedBorderColor = if (fieldError == "location") Color(0xFFD32F2F) else Color(0xFF007AFF),
                                unfocusedBorderColor = if (fieldError == "location") Color(0xFFD32F2F) else Color(0xFFE0E0E0),
                                errorBorderColor = Color(0xFFD32F2F)
                            )
                            )
                        }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Color(0xFFE5E5EA),
                    thickness = 1.dp
                        )
                        
                        // Planned Start Date
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["plannedStartDate"] = coordinates.positionInParent().y
                                }
                        ) {
                            Text(
                                text = "Planned Start Date",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = plannedStartDate?.let { 
                                    val displayFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                    displayFormatter.format(it)
                                } ?: "",
                                onValueChange = { },
                                readOnly = true,
                                placeholder = { Text("Select start date", color = Color(0xFF8E8E93)) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.DateRange,
                                        contentDescription = "Select Date",
                                        tint = Color(0xFF007AFF),
                                        modifier = Modifier.clickable { 
                                            showPlannedStartDatePicker = !showPlannedStartDatePicker
                                        }
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { 
                                        showPlannedStartDatePicker = !showPlannedStartDatePicker
                                    },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFFF5F5F5),
                                    unfocusedContainerColor = Color(0xFFF5F5F5),
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                )
                            )
                            
                            // Inline Date Picker
                            if (showPlannedStartDatePicker) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                    ) {
                                        DatePicker(
                                            state = plannedStartDatePickerState,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .wrapContentHeight(),
                                            title = null,
                                            headline = null,
                                            showModeToggle = false,
                                            colors = DatePickerDefaults.colors(
                                                containerColor = Color.White,
                                                selectedDayContainerColor = Color(0xFF007AFF),
                                                selectedDayContentColor = Color.White,
                                                todayDateBorderColor = Color(0xFF007AFF),
                                                dayContentColor = Color.Black,
                                                weekdayContentColor = Color(0xFF8E8E93),
                                                navigationContentColor = Color(0xFF007AFF),
                                                yearContentColor = Color(0xFF007AFF),
                                                currentYearContentColor = Color(0xFF007AFF)
                                            )
                                        )
                                        
                                        // Show selected date below calendar
                                        plannedStartDatePickerState.selectedDateMillis?.let { millis ->
                                            Spacer(modifier = Modifier.height(8.dp))
                                            val selectedDate = Date(millis)
                                            val displayFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        Color(0xFFF5F5F5),
                                                        RoundedCornerShape(20.dp)
                                                    )
                                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = displayFormatter.format(selectedDate),
                                                    fontSize = 15.sp,
                                                    color = Color(0xFF007AFF),
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                            
                                            // Auto-update plannedStartDate when date is selected
                                            LaunchedEffect(millis) {
                                                plannedStartDate = selectedDate
                                            }
                                        }
                                    }
                                }
                            }
                            
                            Text(
                                text = "Project will be in LOCKED status until this date, then automatically become ACTIVE.",
                                fontSize = 12.sp,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Color(0xFFE5E5EA),
                    thickness = 1.dp
                )

                        // Currency Picker
                        var currencyExpanded by remember { mutableStateOf(false) }
                        val currencyOptions = listOf(
                            "INR" to "₹ Indian Rupee",
                            "USD" to "$ US Dollar",
                            "EUR" to "€ Euro",
                            "GBP" to "£ British Pound"
                        )
                        val currencySymbol = when (currency) {
                            "INR" -> "₹"
                            "USD" -> "$"
                            "EUR" -> "€"
                            "GBP" -> "£"
                            else -> "₹"
                        }
                        val currencyDisplayName = currencyOptions.find { it.first == currency }?.second ?: "₹ Indian Rupee"
                        
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["currency"] = coordinates.positionInParent().y
                                }
                        ) {
                            Text(
                                text = "Currency",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        ExposedDropdownMenuBox(
                            expanded = currencyExpanded,
                            onExpandedChange = { currencyExpanded = it }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = currencyDisplayName,
                                    onValueChange = { },
                                    readOnly = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor()
                                        .clickable { 
                                            currencyExpanded = true
                                            // Clear error when user selects currency
                                            if (fieldError == "currency") {
                                                fieldError = null
                                            }
                                        },
                                    shape = RoundedCornerShape(8.dp),
                                    isError = fieldError == "currency",
                                    supportingText = if (fieldError == "currency") {
                                        { Text("Currency is required", color = Color(0xFFD32F2F)) }
                                    } else null,
                                    trailingIcon = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(end = 4.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = if (fieldError == "currency") Color(0xFFD32F2F) else Color(0xFF007AFF),
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .rotate(-90f)
                                            )
                                            Icon(
                                                Icons.Default.ChevronRight,
                                                contentDescription = null,
                                                tint = if (fieldError == "currency") Color(0xFFD32F2F) else Color(0xFF007AFF),
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .rotate(90f)
                                            )
                                        }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFFF5F5F5),
                                        unfocusedContainerColor = Color(0xFFF5F5F5),
                                        focusedBorderColor = if (fieldError == "currency") Color(0xFFD32F2F) else Color(0xFF007AFF),
                                        unfocusedBorderColor = if (fieldError == "currency") Color(0xFFD32F2F) else Color(0xFFE0E0E0),
                                        errorBorderColor = Color(0xFFD32F2F),
                                        focusedTextColor = Color(0xFF007AFF),
                                        unfocusedTextColor = if (currency.isNotEmpty()) Color(0xFF007AFF) else Color(0xFF8E8E93)
                                    )
                                )
                            }
                            ExposedDropdownMenu(
                                expanded = currencyExpanded,
                                onDismissRequest = { currencyExpanded = false },
                                modifier = Modifier.background(Color.White)
                            ) {
                                currencyOptions.forEachIndexed { index, (code, displayName) ->
                                    DropdownMenuItem(
                                        text = { 
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = displayName,
                                                    color = if (currency == code) Color(0xFF007AFF) else Color.Black,
                                                    fontSize = 17.sp
                                                )
                                                if (currency == code) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = Color(0xFF007AFF),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            currency = code
                                            currencyExpanded = false
                                            // Clear error when currency is selected
                                            if (fieldError == "currency") {
                                                fieldError = null
                                            }
                                        },
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                        colors = MenuDefaults.itemColors(
                                            textColor = if (currency == code) Color(0xFF007AFF) else Color.Black
                                        )
                                    )
                                    if (index < currencyOptions.size - 1) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 0.dp),
                                            color = Color(0xFFE5E5EA),
                                            thickness = 1.dp
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
                
                // PROJECT PHASES - List
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Phase icon with blue circular background
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                Color(0xFF007AFF),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Layers,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PROJECT PHASES",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF8E8E93)
                    )
                }

                phases.forEachIndexed { index, phaseDraft ->
                val isExpanded = expandedPhases.contains(index)
                val isComplete = phaseDraft.phaseName.isNotEmpty() &&
                        phaseDraft.start != null &&
                        phaseDraft.end != null &&
                        phaseDraft.departments.isNotEmpty() &&
                        phaseDraft.departments.any { it.departmentName.isNotEmpty() }
                val totalBudget = phaseDraft.departments.sumOf { it.totalBudget }
                
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section Header - Collapsible
                        Row(
                                modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isExpanded) {
                                        expandedPhases = expandedPhases - index
                                    } else {
                                        expandedPhases = expandedPhases + index
                                    }
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "Phase ${index + 1}/${phases.size}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Rupee icon with blue background
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(
                                                Color(0xFFE3F2FD),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "₹",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF007AFF)
                                        )
                                    }
                                    Text(
                                        text = "Budget:",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF8E8E93)
                                    )
                                    // Gradient brush for green to mint
                                    val budgetGradient = Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF4CAF50), // Green
                                            Color(0xFF00E5D6)  // Mint
                                        ),
                                        start = Offset(0f, 0f),
                                        end = Offset(Float.POSITIVE_INFINITY, 0f)
                                    )
                                    
                                    Text(
                                        text = FormatUtils.formatCurrencyWithoutDecimals(totalBudget),
                                        style = TextStyle(
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Medium,
                                            brush = budgetGradient
                                        )
                                    )
                                }
                            }
                            
                            // Checkmark for complete phase
                            if (isComplete) {
                                // Gradient background (green to mint)
                                val checkmarkGradient = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Green.copy(alpha=0.1f),
                                        MintColor.copy(alpha=0.1f)
                                    )
                                    //center = Offset(14f, 14f),
                                   // radius = 14f
                                )
                                
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .background(
                                            brush = checkmarkGradient,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = "Complete",
                                        tint = Color.Green,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .align(Alignment.Center)
                                    )
                                }
                            } else {
                                // Empty circle for incomplete
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .border(
                                            2.dp,
                                            Color(0xFF8E8E93),
                                            CircleShape
                                        )
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            // Expand/Collapse icon
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = Color(0xFF007AFF),
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(if (isExpanded) 180f else 0f)
                            )
                            
                            Spacer(modifier = Modifier.width(12.dp))
                            
                            // Delete button
                            if (phases.size > 1) {
                                val deleteGradient = Brush.radialGradient(
                                    colors = listOf(
                                        Color.Red,
                                        Color.Red.copy(alpha = 0.8f)
                                    ),
                                    center = Offset(14f, 14f),
                                    radius = 14f
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(
                                            brush = deleteGradient,
                                            shape = CircleShape
                                        )
                                        .clickable {
                                            phases.removeAt(index)
                                            // Adjust expanded indices
                                            val newExpanded = expandedPhases.mapNotNull { i ->
                                                when {
                                                    i < index -> i
                                                    i > index -> i - 1
                                                    else -> null
                                                }
                                            }.toSet()
                                            expandedPhases = newExpanded
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.trash),
                                        contentDescription = "Remove Phase",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        
                        // Divider below budget section
                        //Spacer(modifier = Modifier.height(4.dp))
                        Divider(
                            color = Color(0xFFE5E5EA),
                            thickness = 1.dp,
                            modifier = Modifier.padding(2.dp)
                        )

                        // Collapsible content
                        if (isExpanded) {
                            // Phase Name
                            // Check for duplicate phase names (case-insensitive, ignoring empty names)
                            // Check both within current project phases and all existing phases from other projects
                            val currentPhaseName = phaseDraft.phaseName.trim()
                            val isDuplicateInCurrentProject = currentPhaseName.isNotEmpty() && 
                                phases.mapIndexedNotNull { idx, phase ->
                                    if (idx != index) phase.phaseName.trim().lowercase() else null
                                }.contains(currentPhaseName.lowercase())
                            
                            val isDuplicateInExistingPhases = remember(currentPhaseName, allExistingPhases) {
                                currentPhaseName.isNotEmpty() && 
                                allExistingPhases.any { existingPhase ->
                                    existingPhase.phaseName.trim().lowercase() == currentPhaseName.lowercase()
                                }
                            }
                            
                            val isDuplicatePhaseName = isDuplicateInCurrentProject || isDuplicateInExistingPhases
                            val hasError = fieldError == "phaseName_$index" || fieldError == "phaseNameDuplicate_$index" || isDuplicatePhaseName
                            
                            // Gradient backgrounds based on error state
                            val backgroundGradient = if (hasError) {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFF0000).copy(alpha = 0.1f), // Red opacity 0.1
                                        Color(0xFFFF0000).copy(alpha = 0.05f) // Red opacity 0.05
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF4CAF50).copy(alpha = 0.15f), // Green opacity 0.15
                                        Color(0xFF2196F3).copy(alpha = 0.15f), // Blue opacity 0.15
                                        Color(0xFF9C27B0).copy(alpha = 0.15f)  // Purple opacity 0.15
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            }
                            
                            val borderGradient = if (hasError) {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFFFF0000), // Red
                                        Color(0xFFFF0000).copy(alpha = 0.6f) // Red opacity 0.6
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            } else {
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF4CAF50).copy(alpha = 0.4f), // Green opacity 0.4
                                        Color(0xFF2196F3).copy(alpha = 0.4f), // Blue opacity 0.4
                                        Color(0xFF9C27B0).copy(alpha = 0.4f)  // Purple opacity 0.4
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                )
                            }
                            
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coordinates ->
                                        fieldPositions["phaseName_$index"] = coordinates.positionInParent().y
                                    }
                            ) {
                                // Label
                                Text(
                                    text = "Phase Name",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF8E8E93),
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                                
                                // TextField with gradient background
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            brush = backgroundGradient,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .border(
                                            width = if (hasError) 2.dp else 1.5.dp,
                                            brush = borderGradient,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    OutlinedTextField(
                                        value = phaseDraft.phaseName,
                                        onValueChange = { newText ->
                                            phases[index] = phases[index].copy(phaseName = newText)
                                            // Clear error when user starts typing
                                            if (fieldError == "phaseName_$index" || fieldError == "phaseNameDuplicate_$index") {
                                                fieldError = null
                                            }
                                        },
                                        placeholder = { Text("Enter phase name", color = Color(0xFF8E8E93)) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        textStyle = androidx.compose.ui.text.TextStyle(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.Black
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            focusedBorderColor = Color.Transparent,
                                            unfocusedBorderColor = Color.Transparent,
                                            errorBorderColor = Color.Transparent,
                                            focusedTextColor = Color.Black,
                                            unfocusedTextColor = Color.Black
                                        )
                                    )
                                }
                                
                                // Error message
                                if (hasError) {
                                    Row(
                                        modifier = Modifier.padding(top = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = Color(0xFFD32F2F),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = when {
                                                fieldError == "phaseName_$index" -> "Phase name is required"
                                                fieldError == "phaseNameDuplicate_$index" || isDuplicatePhaseName -> {
                                                    val duplicateName = currentPhaseName.ifEmpty { phaseDraft.phaseName }
                                                    "$duplicateName already exists in this project. Enter a unique phase name."
                                                }
                                                else -> ""
                                            },
                                            fontSize = 11.sp,
                                            color = Color(0xFFD32F2F),
                                            fontWeight = FontWeight.Normal
                                        )
                                    }
                                }
                            }

                        // Timeline Section
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["startDate_$index"] = coordinates.positionInParent().y
                                },
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Timeline Label
                            Text(
                                text = "Timeline",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(bottom = 4.dp)
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "Start Date",
                                    modifier = Modifier.size(20.dp)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "Start date",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                            }


                            // Start Date Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                .clickable { 
                                    activePhaseIndexForStart = index
                                    showStartDatePicker = true
                                    // Clear error when user selects date
                                    if (fieldError == "startDate_$index") {
                                        fieldError = null
                                    }
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                /*Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Select Start Date",
                                    tint = if (fieldError == "startDate_$index") Color.Black else Color.Red,
                                    modifier = Modifier.size(20.dp)
                                )*/
                                Text(
                                    text = "Select start date",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                // Date Box
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Color(0xFFF5F5F5),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = phaseDraft.start?.let { 
                                            val displayFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                            displayFormatter.format(it)
                                        } ?: "",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (phaseDraft.start == null) Color(0xFF8E8E93) else Color.Black
                                    )
                                }
                            }
                            
                            // Error message for start date
                            if (fieldError == "startDate_$index") {
                                Text(
                                    text = if (plannedStartDate != null) {
                                        "Phase start date must be on or after Planned Start Date (${dateFormatter.format(plannedStartDate)})"
                                    } else {
                                        "Start date is required"
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFFD32F2F),
                                    modifier = Modifier.padding(start = 28.dp, top = 4.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DateRange,
                                    contentDescription = "End Date",
                                    modifier = Modifier.size(20.dp)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "End date",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                            }


                            // End Date Row
                            Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["endDate_$index"] = coordinates.positionInParent().y
                                }
                                .clickable { 
                                    activePhaseIndexForEnd = index
                                    showEndDatePicker = true
                                    // Clear error when user selects date
                                    if (fieldError == "endDate_$index" || fieldError == "endDateBeforeStart_$index") {
                                        fieldError = null
                                    }
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                /*Icon(
                                    Icons.Default.DateRange,
                                    contentDescription = "Select End Date",
                                    tint = if (fieldError == "endDate_$index" || fieldError == "endDateBeforeStart_$index") Color(0xFFD32F2F) else Color(0xFF8E8E93),
                                    modifier = Modifier.size(20.dp)
                                )*/
                                Text(
                                    text = "Select end date",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                // Date Box
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Color(0xFFF5F5F5),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = phaseDraft.end?.let { 
                                            val displayFormatter = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                            displayFormatter.format(it)
                                        } ?: "",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (phaseDraft.end == null) Color(0xFF8E8E93) else Color.Black
                                    )
                                }
                            }
                            
                            // Error message for end date
                            if (fieldError == "endDate_$index" || fieldError == "endDateBeforeStart_$index") {
                                Text(
                                    text = when {
                                        fieldError == "endDate_$index" -> "End date is required"
                                        fieldError == "endDateBeforeStart_$index" -> "End date must be on or after start date"
                                        else -> ""
                                    },
                                    fontSize = 12.sp,
                                    color = Color(0xFFD32F2F),
                                    modifier = Modifier.padding(start = 28.dp, top = 4.dp)
                        )
                            }
                        }

                        // Inline error if end date is before start date (handled by field error above)

                        // Departments for this phase
                        var showAddDeptDialog by remember(index) { mutableStateOf(false) }
                        var newDeptName by remember(index) { mutableStateOf("") }
                        var newDeptContractorMode by remember(index) { mutableStateOf(ContractorMode.LABOUR_ONLY) }
                        var newDeptLineItems by remember(index) { mutableStateOf(mutableListOf<LineItem>()) }
                        
                        // Check for duplicate department names within the same phase (case-insensitive)
                        val isDuplicateDepartmentName = remember(newDeptName, phaseDraft.departments) {
                            val currentDeptName = newDeptName.trim()
                            if (currentDeptName.isEmpty()) {
                                false
                            } else {
                                phaseDraft.departments.any { existingDept ->
                                    existingDept.departmentName.trim().lowercase() == currentDeptName.lowercase()
                                }
                            }
                        }
                            Row {
                                Text(
                                    text = "Manager & Team for this phase are inherited from Project Team section",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color(0xFF8E8E93)
                                )
                            }

                            // Departments Section Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Department icon with blue circular background
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(
                                        Color(0xFF007AFF),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.GridOn,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "DEPARTMENTS",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        
                        // Department list
                        if (phaseDraft.departments.isNotEmpty()) {
                            phaseDraft.departments.forEachIndexed { deptIndex, dept ->
                                DepartmentBudgetItem(
                                    department = dept,
                                    phaseIndex = index,
                                    departmentIndex = deptIndex,
                                    onDepartmentNameChange = { newName: String ->
                                        val updatedList = phases[index].departments.toMutableList()
                                        updatedList[deptIndex] = updatedList[deptIndex].copy(departmentName = newName)
                                        phases[index] = phases[index].copy(departments = updatedList)
                                    },
                                    onLineItemsChange = { updatedLineItems: List<LineItem> ->
                                        val updatedList = phases[index].departments.toMutableList()
                                        updatedList[deptIndex] = updatedList[deptIndex].copy(lineItems = updatedLineItems.toMutableList())
                                        phases[index] = phases[index].copy(departments = updatedList)
                                    },
                                    onContractorModeChange = { newMode: ContractorMode ->
                                        val updatedList = phases[index].departments.toMutableList()
                                        updatedList[deptIndex] = updatedList[deptIndex].copy(contractorMode = newMode)
                                        phases[index] = phases[index].copy(departments = updatedList)
                                    },
                                    onRemove = {
                                        // Prevent removing the last department from a phase
                                        if (phases[index].departments.size == 1) {
                                            Toast.makeText(
                                                context,
                                                "Cannot remove the last department. Each phase must have at least one department.",
                                                Toast.LENGTH_LONG
                                            ).show()
                                        } else {
                                            val newList = phases[index].departments.toMutableList()
                                            newList.removeAt(deptIndex)
                                            phases[index] = phases[index].copy(departments = newList)
                                        }
                                    },
                                    onAddDepartment = { showAddDeptDialog = true }
                                )
                                // Add divider between departments (except after the last one)
                                if (deptIndex < phaseDraft.departments.size - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        color = Color(0xFFE5E5EA),
                                        thickness = 1.dp
                                    )
                                }
                            }
                            
                            // Divider after departments (only if there are departments)
                            Divider(
                                color = Color(0xFFE5E5EA),
                                thickness = 1.dp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        
                        // Add Department Button (always visible, even when no departments)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAddDeptDialog = true }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(
                                        Color(0xFF007AFF),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add Department",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF007AFF)
                            )
                        }
                        
                        // Department Creation Bottom Sheet
                        if (showAddDeptDialog) {
                            AddDepartmentModalSheet(
                                phaseName = phaseDraft.phaseName,
                                departmentName = newDeptName,
                                onDepartmentNameChange = { newDeptName = it },
                                contractorMode = newDeptContractorMode,
                                onContractorModeChange = { newDeptContractorMode = it },
                                lineItems = newDeptLineItems,
                                onLineItemsChange = { newDeptLineItems = it.toMutableList() },
                                isDuplicateDepartmentName = isDuplicateDepartmentName,
                                onDismiss = {
                                    showAddDeptDialog = false
                                    newDeptName = ""
                                    newDeptContractorMode = ContractorMode.LABOUR_ONLY
                                    newDeptLineItems = mutableListOf()
                                },
                                onCreate = {
                                    if (!isDuplicateDepartmentName && newDeptName.isNotBlank()) {
                                        val newList = phases[index].departments.toMutableList()
                                        val newDept = DepartmentDraft(
                                            departmentName = newDeptName.trim(),
                                            contractorMode = newDeptContractorMode,
                                            lineItems = newDeptLineItems.toMutableList()
                                        )
                                        newList.add(newDept)
                                        phases[index] = phases[index].copy(departments = newList)
                                        newDeptName = ""
                                        newDeptContractorMode = ContractorMode.LABOUR_ONLY
                                        newDeptLineItems = mutableListOf()
                                        showAddDeptDialog = false
                                        }
                                    }
                                )
                            }
                        }
                        }
                    }
                }
                }
                
                // TEAM ASSIGNMENT Section - iOS White Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Section Header
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF007AFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                Text(
                                text = "TEAM ASSIGNMENT",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93)
                            )
                        }
                        
                        // Project Manager (Approver)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["approver"] = coordinates.positionInParent().y
                                }
                        ) {
                Text(
                                text = "Project Manager (Approver)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                                color = if (fieldError == "approver") Color(0xFFD32F2F) else Color.Black
                )
                            // Error message for approver
                            if (fieldError == "approver") {
                                Text(
                                    text = "Please select a project manager (approver)",
                                    color = Color(0xFFD32F2F),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                
                            // Show selected approver if exists
                selectedApprover?.let { approver ->
                    Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                    shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                            .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color(0xFF34A853),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = approver.name,
                                    fontWeight = FontWeight.Medium,
                                                color = Color.Black
                                )
                                Text(
                                                text = approver.phone,
                                    fontSize = 12.sp,
                                                color = Color(0xFF8E8E93)
                                )
                            }
                            IconButton(
                                onClick = { selectedApprover = null },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove",
                                                tint = Color(0xFF8E8E93),
                                                modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                                Spacer(modifier = Modifier.height(8.dp))
                }

                            // Search field (only show if no approver selected)
                if (selectedApprover == null) {
                            ExposedDropdownMenuBox(
                                expanded = showApproverSearch,
                                onExpandedChange = { 
                                    android.util.Log.d("ApproverSearch", "Dropdown expanded changed to: $it")
                                    showApproverSearch = it 
                                }
                            ) {
                                OutlinedTextField(
                                        value = approverSearchQuery,
                                        onValueChange = { 
                                            approverSearchQuery = it
                                            showApproverSearch = true  // Auto-open dropdown when typing
                                        },
                                        placeholder = { Text("Search name or phone number...") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Search, 
                                            contentDescription = "Search",
                                                tint = Color(0xFF007AFF),
                                                modifier = Modifier.clickable { 
                                                    showApproverSearch = !showApproverSearch 
                                                }
                                        )
                                    },
                                        trailingIcon = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (approverSearchQuery.isNotEmpty()) {
                                                    IconButton(
                                                        onClick = { 
                                                            approverSearchQuery = ""
                                                            showApproverSearch = false
                                                        },
                                                        modifier = Modifier.size(24.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Close,
                                                            contentDescription = "Clear",
                                                            tint = Color(0xFF8E8E93),
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Dropdown",
                                                    tint = Color(0xFF007AFF),
                                                    modifier = Modifier.clickable { 
                                                        showApproverSearch = !showApproverSearch 
                                                    }
                                                )
                                            }
                                        },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                            .menuAnchor()
                                            .clickable { showApproverSearch = true },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color(0xFFF5F5F5),
                                        unfocusedContainerColor = Color(0xFFF5F5F5),
                                            focusedBorderColor = Color(0xFF007AFF),
                                        unfocusedBorderColor = Color(0xFFE0E0E0)
                                    )
                                )
                                    
                                    val filteredApprovers = if (approverSearchQuery.isEmpty()) {
                                        availableApprovers.filter { it.isActive }
                                    } else {
                                        availableApprovers.filter { it.isActive }.filter { 
                                            it.name.contains(approverSearchQuery, ignoreCase = true) || 
                                            it.phone.contains(approverSearchQuery, ignoreCase = true)
                                        }
                                    }
                                
                                ExposedDropdownMenu(
                                    expanded = showApproverSearch,
                                    onDismissRequest = { 
                                        android.util.Log.d("ApproverSearch", "Dropdown dismissed")
                                        showApproverSearch = false 
                                            // Don't clear search query on dismiss - keep it for continued typing
                                    }
                                ) {
                                        android.util.Log.d("ApproverSearch", "Filtered approvers count: ${filteredApprovers.size}")
                                        if (filteredApprovers.isEmpty()) {
                                        DropdownMenuItem(
                                                text = { Text("No approvers found") },
                                            onClick = { }
                                        )
                                    } else {
                                            filteredApprovers.forEach { item ->
                                            android.util.Log.d("ApproverSearch", "Rendering approver: ${item.name} (${item.uid})")
                                            DropdownMenuItem(
                                                text = { 
                                                    Column {
                                                        Text(
                                                            text = item.name,
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = item.phone,
                                                            fontSize = 12.sp,
                                                            color = Color.Gray
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    try {
                                                        android.util.Log.d("ApproverSearch", "Approver clicked: ${item.name} (${item.uid})")
                                                        
                                                        // Validate user object
                                                        if (item.uid.isNullOrEmpty()) {
                                                            android.util.Log.e("ApproverSearch", "Approver UID is null or empty")
                                                            Toast.makeText(context, "Invalid approver data", Toast.LENGTH_SHORT).show()
                                                            return@DropdownMenuItem
                                                        }
                                                        
                                                            selectedApprover = item
                                                            showApproverSearch = false
                                                            approverSearchQuery = "" // Clear only on selection
                                                            // Clear error when approver is selected
                                                            if (fieldError == "approver") {
                                                                fieldError = null
                                                            }
                                                            android.util.Log.d("ApproverSearch", "Approver selected and dropdown closed")
                                                    } catch (e: Exception) {
                                                        android.util.Log.e("ApproverSearch", "Error selecting approver: ${e.message}", e)
                                                        Toast.makeText(context, "Error selecting approver: ${e.message}", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Default.Person,
                                                        contentDescription = "User",
                                                            tint = Color(0xFF007AFF)
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                }
                
                // Team Members
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coordinates ->
                                    fieldPositions["teamMembers"] = coordinates.positionInParent().y
                                }
                        ) {
                Text(
                                text = "Team Members (Users)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                                color = if (fieldError == "teamMembers") Color(0xFFD32F2F) else Color.Black
                            )
                            // Error message for team members
                            if (fieldError == "teamMembers") {
                                Text(
                                    text = "Please select at least one team member",
                                    color = Color(0xFFD32F2F),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            // Show selected team members if any
                            if (selectedTeamMembers.isNotEmpty()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    selectedTeamMembers.forEach { member ->
                                        Card(
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color(0xFF34A853),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                Text(
                                                        text = member.name,
                    fontWeight = FontWeight.Medium,
                                                        color = Color.Black
                )
                Text(
                                                        text = member.phone,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF8E8E93)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { removeTeamMember(member) },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Remove",
                                                        tint = Color(0xFF8E8E93),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                            
                            // Search field (always visible for adding multiple)
                        ExposedDropdownMenuBox(
                            expanded = showTeamMemberSearch,
                            onExpandedChange = { 
                                android.util.Log.d("TeamMemberSearch", "Dropdown expanded changed to: $it")
                                showTeamMemberSearch = it 
                            }
                        ) {
                            OutlinedTextField(
                                    value = teamMemberSearchQuery,
                                    onValueChange = { 
                                        teamMemberSearchQuery = it
                                        showTeamMemberSearch = true  // Auto-open dropdown when typing
                                    },
                                    placeholder = { Text("Search name or phone number...") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Search, 
                                        contentDescription = "Search",
                                            tint = Color(0xFF007AFF),
                                            modifier = Modifier.clickable { 
                                                showTeamMemberSearch = !showTeamMemberSearch 
                                            }
                                    )
                                },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (teamMemberSearchQuery.isNotEmpty()) {
                                                IconButton(
                                                    onClick = { 
                                                        teamMemberSearchQuery = ""
                                                        showTeamMemberSearch = false
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Default.Close,
                                                        contentDescription = "Clear",
                                                        tint = Color(0xFF8E8E93),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                            Icon(
                                                Icons.Default.KeyboardArrowDown,
                                                contentDescription = "Dropdown",
                                                tint = Color(0xFF007AFF),
                                                modifier = Modifier.clickable { 
                                                    showTeamMemberSearch = !showTeamMemberSearch 
                                                }
                                            )
                                        }
                                    },
                                modifier = Modifier
                                    .fillMaxWidth()
                                        .menuAnchor()
                                        .clickable { showTeamMemberSearch = true },
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFFF5F5F5),
                                    unfocusedContainerColor = Color(0xFFF5F5F5),
                                        focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                )
                            )
                                
                                val filteredUsers = if (teamMemberSearchQuery.isEmpty()) {
                                    availableUsers.filter { it.isActive }
                                } else {
                                    availableUsers.filter { it.isActive }.filter { 
                                        it.name.contains(teamMemberSearchQuery, ignoreCase = true) || 
                                        it.phone.contains(teamMemberSearchQuery, ignoreCase = true)
                                    }
                                }
                            
                            ExposedDropdownMenu(
                                expanded = showTeamMemberSearch,
                                onDismissRequest = { 
                                    android.util.Log.d("TeamMemberSearch", "Dropdown dismissed")
                                    showTeamMemberSearch = false 
                                        // Don't clear search query on dismiss - keep it for continued typing
                                }
                            ) {
                                    android.util.Log.d("TeamMemberSearch", "Filtered users count: ${filteredUsers.size}")
                                    if (filteredUsers.isEmpty()) {
                                    DropdownMenuItem(
                                            text = { Text("No users found") },
                                        onClick = { }
                                    )
                                } else {
                                        filteredUsers.forEach { item ->
                                        android.util.Log.d("TeamMemberSearch", "Rendering user: ${item.name} (${item.uid})")
                                        DropdownMenuItem(
                                            text = { 
                                                Column {
                                                    Text(
                                                        text = item.name.ifEmpty { "Unknown User" },
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                    Text(
                                                        text = item.phone.ifEmpty { "No phone" },
                                                        fontSize = 12.sp,
                                                        color = Color.Gray
                                                    )
                                                }
                                            },
                                            onClick = {
                                                android.util.Log.d("TeamMemberSearch", "User clicked: ${item.name} (${item.uid})")
                                                android.util.Log.d("TeamMemberSearch", "Current selected team members: ${selectedTeamMembers.size}")
                                                
                                                // Validate user object
                                                if (item.uid.isNullOrEmpty()) {
                                                    android.util.Log.e("TeamMemberSearch", "User UID is null or empty")
                                                    Toast.makeText(context, "Invalid user data", Toast.LENGTH_SHORT).show()
                                                    return@DropdownMenuItem
                                                }
                                                
                                                // Check if user is already selected
                                                val isAlreadySelected = selectedTeamMembers.any { selectedUser -> 
                                                    selectedUser.uid == item.uid
                                                }
                                                
                                                android.util.Log.d("TeamMemberSearch", "Is already selected: $isAlreadySelected")
                                                
                                                if (!isAlreadySelected) {
                                                    android.util.Log.d("TeamMemberSearch", "Adding user to team members")
                                                    addTeamMember(item)
                                                    android.util.Log.d("TeamMemberSearch", "Updated team members count: ${selectedTeamMembers.size}")
                                                    // Clear error when team member is added
                                                    if (fieldError == "teamMembers") {
                                                        fieldError = null
                                                    }
                                                } else {
                                                    android.util.Log.d("TeamMemberSearch", "User already selected, skipping")
                                                    Toast.makeText(context, "${item.name} is already selected", Toast.LENGTH_SHORT).show()
                                                }
                                                
                                                    showTeamMemberSearch = false
                                                    teamMemberSearchQuery = "" // Clear only on selection
                                                    android.util.Log.d("TeamMemberSearch", "Dropdown closed")
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Default.Person,
                                                    contentDescription = "User",
                                                        tint = Color(0xFF007AFF)
                                                )
                                            }
                                        )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Removed old shared departments section; departments are now managed per phase
                
                // Categories section removed as per user request
                
                // Review Button - iOS Style (matching search field padding)
                Button(
                    onClick = {
                        // Always allow clicking - validation will handle missing fields
                        // Clear previous field errors
                        fieldError = null
                        fieldErrorPhaseIndex = null
                        
                        // Validate and set field errors
                        val validationResult = validateFormAndSetErrors(
                            projectName = projectName,
                            description = description,
                            client = client,
                            location = location,
                            currency = currency,
                            selectedApprover = selectedApprover,
                            selectedTeamMembers = selectedTeamMembers,
                            phases = phases,
                            allExistingPhases = allExistingPhases,
                            plannedStartDate = plannedStartDate
                        )
                        
                        if (validationResult.isValid) {
                            // All fields are valid, navigate to Review screen
                            onNavigateToReview(
                                projectName,
                                description,
                                client,
                                location,
                                currency,
                                plannedStartDate,
                                null, // handoverDate - removed from UI
                                null, // maintenanceDate - removed from UI
                                phases,
                                selectedApprover,
                                selectedTeamMembers
                            )
                        } else {
                            // Set field error to trigger auto-scroll
                            fieldError = validationResult.fieldError
                            fieldErrorPhaseIndex = validationResult.phaseIndex
                        }
                    },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                    .padding(horizontal=16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isLoading) Color(0xFF8E8E93) else Color(0xFF007AFF),
                        disabledContainerColor = Color(0xFF8E8E93)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.reviewproject),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Review Project",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
                
                // Error Message
                error?.let { errorMessage ->
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF61E55B)),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = "Error",
                                tint = Color(0xFFD32F2F)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                color = Color(0xFFD32F2F)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
            }
        }
    }
    
    // Planned Start Date Picker is now inline/floating (no modal dialog)
    
    // Start Date Picker (per-phase)
    if (showStartDatePicker) {
        activePhaseIndexForStart?.let { idx ->
            // Get planned start date as minimum date
            val minDateMillis = plannedStartDate?.time ?: System.currentTimeMillis()
            
            // Update date picker state with minimum date
            LaunchedEffect(showStartDatePicker, plannedStartDate) {
                if (showStartDatePicker) {
                    // Set initial date to current phase start date or planned start date
                    val initialDate = phases[idx].start?.time ?: minDateMillis
                    startDatePickerState.selectedDateMillis = maxOf(initialDate, minDateMillis)
                }
            }
            
            DatePickerDialog(
                onDateSelected = { selectedDate ->
                    // Validate: Phase start date must be >= Planned start date
                    val currentPlannedStartDate = plannedStartDate
                    if (currentPlannedStartDate != null && selectedDate.time < currentPlannedStartDate.time) {
                        // Normalize dates to 12:00 AM for comparison
                        val calendarSelected = java.util.Calendar.getInstance().apply {
                            time = selectedDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        val calendarPlanned = java.util.Calendar.getInstance().apply {
                            time = currentPlannedStartDate
                            set(java.util.Calendar.HOUR_OF_DAY, 0)
                            set(java.util.Calendar.MINUTE, 0)
                            set(java.util.Calendar.SECOND, 0)
                            set(java.util.Calendar.MILLISECOND, 0)
                        }.time
                        
                        if (calendarSelected.time < calendarPlanned.time) {
                            Toast.makeText(
                                context,
                                "Phase start date must be on or after Planned Start Date (${dateFormatter.format(currentPlannedStartDate)})",
                                Toast.LENGTH_LONG
                            ).show()
                            // Set error for this phase
                            fieldError = "startDate_$idx"
                            fieldErrorPhaseIndex = idx
                            showStartDatePicker = false
                            return@DatePickerDialog
                        }
                    }
                    
                    // Date is valid, update phase
                    phases[idx] = phases[idx].copy(start = selectedDate)
                    // Clear error if it was set
                    if (fieldError == "startDate_$idx") {
                        fieldError = null
                        fieldErrorPhaseIndex = null
                    }
                    showStartDatePicker = false
                },
                onDismiss = { showStartDatePicker = false },
                datePickerState = startDatePickerState,
                title = "Select Start Date",
                minimumDateMillis = minDateMillis
            )
        }
    }
    
    // End Date Picker (per-phase)
    if (showEndDatePicker) {
        DatePickerDialog(
            onDateSelected = { selectedDate ->
                activePhaseIndexForEnd?.let { idx ->
                    val start = phases[idx].start
                    if (start != null && selectedDate.time < start.time) {
                        Toast.makeText(context, "End Planned date must be on or after Start Planned date", Toast.LENGTH_SHORT).show()
                    } else {
                        phases[idx] = phases[idx].copy(end = selectedDate)
                    }
                }
                showEndDatePicker = false
            },
            onDismiss = { showEndDatePicker = false },
            datePickerState = endDatePickerState,
            title = "Select End Date"
        )
    }
}


@Composable
fun SectionHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 16.dp)
    ) {
        Icon(
            icon,
            contentDescription = title,
            tint = Color(0xFF4285F4),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF4285F4)
        )
    }
}

@Composable
fun TeamMemberChip(
    user: User,
    onRemove: () -> Unit
) {
    val chipColors = listOf(
        Color(0xFFFFF3E0), // Light Orange
        Color(0xFFF3E5F5), // Light Purple
        Color(0xFFE8F5E8), // Light Green
        Color(0xFFE3F2FD), // Light Blue
        Color(0xFFFFF8E1), // Light Yellow
        Color(0xFFFCE4EC)  // Light Pink
    )
    
    val chipColor = chipColors[user.hashCode().let { if (it < 0) -it else it } % chipColors.size]
    
    Card(
        modifier = Modifier.padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = chipColor),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = user.name.ifEmpty { "Unknown User" },
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF424242)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Remove",
                    tint = Color(0xFF757575),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    onDateSelected: (Date) -> Unit,
    onDismiss: () -> Unit,
    datePickerState: DatePickerState,
    title: String,
    minimumDateMillis: Long? = null
) {
    androidx.compose.material3.DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        // Validate minimum date if set
                        if (minimumDateMillis != null && millis < minimumDateMillis) {
                            // Don't allow selection of date before minimum
                            return@TextButton
                        }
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
                    text = "Please select a date on or after ${dateFormatter.format(minimumDate)}",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableDropdown(
    label: String,
    items: List<User>,
    selectedItem: User?,
    onItemSelected: (User?) -> Unit,
    itemText: (User) -> String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    availableCount: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange
            ) {
                OutlinedTextField(
                    value = selectedItem?.let { itemText(it) } ?: "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text(label) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = "Search",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dropdown",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4285F4),
                        unfocusedBorderColor = Color(0xFFE0E0E0)
                    )
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = availableCount,
                        fontSize = 12.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                    
                    // Selected item is now displayed separately above
                }
                
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    items.forEach { item ->
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = item.phone,
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            },
                            onClick = {
                                onItemSelected(item)
                                onExpandedChange(false)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "User",
                                    tint = Color(0xFF4285F4)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MultiSelectDropdown(
    label: String,
    items: List<User>,
    selectedItems: List<User>,
    onItemsSelected: (List<User>) -> Unit,
    itemText: (User) -> String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    availableCount: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange
            ) {
                OutlinedTextField(
                    value = "",
                    onValueChange = { },
                    readOnly = true,
                    label = { Text(label) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = "Search",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "Dropdown",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF4285F4),
                        unfocusedBorderColor = Color(0xFFE0E0E0)
                    )
                )
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = availableCount,
                        fontSize = 12.sp,
                        color = Color(0xFF4285F4),
                        fontWeight = FontWeight.Medium
                    )
                    
                    // Selected items are now displayed separately above
                }
                
                // Note: Selected items are now displayed separately above the dropdown
                
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) }
                ) {
                    items.forEach { item ->
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text(
                                        text = item.name,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = item.phone,
                                        fontSize = 12.sp,
                                        color = Color.Gray
                                    )
                                }
                            },
                            onClick = {
                                // Add item to existing selectedItems if not already present
                                if (!selectedItems.contains(item)) {
                                    onItemsSelected(selectedItems + item)
                                }
                                onExpandedChange(false)
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "User",
                                    tint = Color(0xFF4285F4)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentBudgetItem(
    department: DepartmentDraft,
    phaseIndex: Int,
    departmentIndex: Int,
    onDepartmentNameChange: (String) -> Unit,
    onLineItemsChange: (List<LineItem>) -> Unit,
    onContractorModeChange: (ContractorMode) -> Unit,
    onRemove: () -> Unit,
    onAddDepartment: () -> Unit = {}
) {
    var isExpanded by remember { mutableStateOf(false) }
    var departmentName by remember { mutableStateOf(department.departmentName) }
    
    // Update local state when department changes
    LaunchedEffect(department.departmentName) {
        departmentName = department.departmentName
    }
    
    Card(
        modifier = Modifier
            .fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        //shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(0.dp)
        ) {
            // Department Name and Budget Row
        Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left side - Department Name Input
                Column(
                    modifier = Modifier.weight(1f).padding(end = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GridOn,
                            contentDescription = null,
                            tint = Color(0xFF007AFF),
                            modifier = Modifier.size(11.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = "DEPARTMENT",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8E8E93)
                        )

                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                /*.background(
                                    brush = deleteGradient,
                                    shape = CircleShape
                                )*/
                                .clickable { onRemove() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.trash1),
                                contentDescription = "Delete",
                                tint = Color.Red,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }

                    /*OutlinedTextField(
                        value = departmentName,
                        onValueChange = {
                            departmentName = it
                            onDepartmentNameChange(it)
                        },
                        // 1. Add this parameter to control internal spacing
                        //contentPadding = PaddingValues(vertical = 10.dp, horizontal = 12.dp),

                        // modifier = Modifier.fillMaxWidth().height(45.dp), // Optional: Force a specific height
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFF2F2F7),
                            unfocusedContainerColor = Color(0xFFF2F2F7),
                            focusedBorderColor = Color(0xFF007AFF),
                            unfocusedBorderColor = Color(0xFFE5E5EA)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.Black
                        )
                    )*/
                    var isFocused by remember { mutableStateOf(false) }
                    BasicTextField(
                        value = departmentName,
                        onValueChange = {
                            departmentName = it
                            onDepartmentNameChange(it)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal,
                            color = Color.Black
                        ),
                        // 2. Track focus state
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused },
                        decorationBox = { innerTextField ->
                            // 3. Create the container manually to control Padding & Borders
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .background(
                                        color = Color(0xFFF2F2F7), // Unfocused/Focused Container Color
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .border(
                                        width = 1.dp,
                                        // Change border color based on focus state
                                        color = if (isFocused) Color(0xFF007AFF) else Color(0xFFE5E5EA),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    // 4. HERE IS YOUR CUSTOM PADDING (Change these numbers freely)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                innerTextField()
                            }
                        }
                    )
                }
                
                // Right side - Budget, Delete, Expand
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
        ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(end = 1.dp)
                    ) {
                        // BUDGET label and Delete icon on same row
                        Row(
                            // 1. Important: The Row must fill the width for the spacer to work
                           // modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically

                        ) {
                            // 2. This pushes everything after it to the far right
                            //Spacer(modifier = Modifier.weight(1f))

                            Text(
                                text = "BUDGET",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF8E8E93)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = FormatUtils.formatCurrency(department.totalBudget),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF5AEA60), // Lighter green color
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                    
                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier
                            .size(40.dp)
                            .align(Alignment.CenterVertically)
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(if (isExpanded) 180f else 0f)
                        )
                    }
                }
            }
            
            // Expanded Content - Contractor Mode and Line Items
            if (isExpanded) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // Contractor Mode Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "CONTRACTOR MODE",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8E8E93),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ContractorModeCard(
                            title = "Labour-Only",
                            isSelected = department.contractorMode == ContractorMode.LABOUR_ONLY,
                            onClick = { onContractorModeChange(ContractorMode.LABOUR_ONLY) },
                            modifier = Modifier.weight(1f)
                        )
                        ContractorModeCard(
                            title = "Turnkey",
                            isSelected = department.contractorMode == ContractorMode.TURNKEY,
                            onClick = { onContractorModeChange(ContractorMode.TURNKEY) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Line Items Section
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Line Item icon with blue circular background
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .background(
                                        Color(0xFF007AFF),
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.ViewList,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = "ITEMS",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        Text(
                            text = "sum must equal Department Budget",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            fontStyle = FontStyle.Italic,
                            color = Color(0xFF8E8E93)
                        )
                    }
                    
                    // Line Items List
                    department.lineItems.forEachIndexed { itemIndex, lineItem ->
                        LineItemCard(
                            lineItem = lineItem,
                            contractorMode = department.contractorMode,
                            onLineItemChange = { updatedItem: LineItem ->
                                val updatedList = department.lineItems.toMutableList()
                                updatedList[itemIndex] = updatedItem
                                onLineItemsChange(updatedList)
                            },
                            onDelete = {
                                val updatedList = department.lineItems.toMutableList()
                                updatedList.removeAt(itemIndex)
                                onLineItemsChange(updatedList)
                            }
                        )
                    }
                    
                    // Add Department Button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAddDepartment() },
                        horizontalArrangement = Arrangement.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(
                                    Color(0xFF007AFF),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = Color.White
                        )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Department",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF007AFF)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ContractorModeCard(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFE3F2FD) else Color(0xFFF5F5F5)
        ),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 2.dp else 0.dp
        ),
        border = if (isSelected) BorderStroke(width = 1.dp, color = Color(0xFF5D9AC9)) else BorderStroke(width = 1.dp, color = Color(0x5D9AC9FF)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color(0xFF007AFF) else Color(0xFF8E8E93)
                )
            }
        }
}

@Composable
fun LineItemCard(
    lineItem: LineItem,
    contractorMode: ContractorMode,
    onLineItemChange: (LineItem) -> Unit,
    onDelete: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }

   /* Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.5.dp,
                color = Color(0xFFEEEEEE))
            .clickable { onClick },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        )*/

    Card(
        modifier = Modifier.fillMaxWidth()
        .border(
            width = 0.5.dp,
    //color = Color.LightGray,
            color = Color(0xFFEEEEEE),
    shape = RoundedCornerShape(8.dp)
    ),
        colors = CardDefaults.cardColors(containerColor = Color.White),
       // shape = RoundedCornerShape(0.dp),
        //elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // First row: Edit icon, Item Type and Item Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            Color(0xFFFFF7E6), // Light orange background
                            CircleShape
                        )
                        .clickable { showEditDialog = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Create,
                        contentDescription = "Edit",
                        tint = Color(0xFFE08D3C), // Dark orange/brown pencil icon
                        modifier = Modifier.size(16.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                // Item Type and Item Name on same line
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Text(
                        text = lineItem.itemType.ifEmpty { "Line Item" },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                )
                    Text(
                        text = "·",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8E8E93)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = lineItem.item.ifEmpty { "Item" },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF8E8E93),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (lineItem.spec.isNotEmpty()) {
                            Text(
                                text = "·",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8E8E93)
                            )
                            Text(
                                text = lineItem.spec,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color(0xFF8E8E93),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            
            // Second row: Qty/Unit, Total Price, and Delete Icon on same line
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Format quantity and unit price with middle dot and space after ₹
                    val quantityText = if (lineItem.quantity % 1.0 == 0.0) {
                        lineItem.quantity.toInt().toString()
                    } else {
                        String.format("%.1f", lineItem.quantity)
                    }
                    val unitPriceFormatted = String.format("%.2f", lineItem.unitPrice)
                
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.Start,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Spacer(modifier = Modifier.width(12.dp)) // Space for edit icon
                    Text(
                        text = "Qty: $quantityText · Unit: ₹ $unitPriceFormatted",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF8E8E93),
                        maxLines = 1,
                        overflow = TextOverflow.Visible
                    )
            }
            
            // Right side - Total and Delete
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Green Total Box
                Box(
                    modifier = Modifier
                        .background(
                            Color(0xFF5AEA60),
                            RoundedCornerShape(6.dp)
                        )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                            text = FormatUtils.formatCurrency(lineItem.total),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Visible
                )
            }
            
            val deleteGradient = Brush.radialGradient(
                colors = listOf(
                    Color.Red,
                    Color.Red.copy(alpha = 0.8f)
                ),
                center = Offset(14f, 14f),
                radius = 14f
            )
            Box(
                modifier = Modifier
                            .size(24.dp)
                    .background(
                        brush = deleteGradient,
                        shape = CircleShape
                    )
                    .clickable { onDelete() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.trash),
                    contentDescription = "Delete",
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                )
                    }
            }
        }
        }
    }
    
    // Edit Dialog
    if (showEditDialog) {
        AddLineItemModalSheet(
            lineItem = lineItem,
            contractorMode = contractorMode,
            isEditMode = true,
            onDismiss = { showEditDialog = false },
            onAdd = { updatedItem ->
                onLineItemChange(updatedItem)
                showEditDialog = false
            }
        )
    }
}

@Composable
fun CategoryItem(
    category: String,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
        shape = RoundedCornerShape(0.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.List,
                contentDescription = "Category",
                tint = Color(0xFF9C27B0),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = category,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF424242)
            )
            Spacer(modifier = Modifier.weight(1f))
            val deleteGradient = Brush.radialGradient(
                colors = listOf(
                    Color.Red,
                    Color.Red.copy(alpha = 0.8f)
                ),
                center = Offset(14f, 14f),
                radius = 14f
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(
                        brush = deleteGradient,
                        shape = CircleShape
                    )
                    .clickable { onRemove() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.trash),
                    contentDescription = "Remove",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun BudgetSummaryCard(
    totalBudget: Double,
    totalAllocated: Double
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Budget Summary",
                fontWeight = FontWeight.Bold,
                color = Color(0xFF4285F4),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
            val remainingBudget = totalBudget - totalAllocated
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Allocated:")
                Text(
                    text = formatter.format(totalAllocated),
                    fontWeight = FontWeight.Medium
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Budget:")
                Text(
                    text = formatter.format(totalBudget),
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Remaining Budget:",
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatter.format(remainingBudget),
                    fontWeight = FontWeight.Bold,
                    color = if (remainingBudget >= 0) Color(0xFF4CAF50) else Color(0xFFD32F2F)
                )
            }
            
            // Show warning if allocated exceeds budget
            if (totalAllocated > totalBudget) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Allocated amount exceeds total budget!",
                        color = Color(0xFFD32F2F),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else if (remainingBudget > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = "Info",
                        tint = Color(0xFF2196F3),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "₹${formatter.format(remainingBudget)} available for allocation",
                        color = Color(0xFF2196F3),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

fun isFormValidForPhases(
    projectName: String,
    selectedApprover: User?,
    selectedTeamMembers: List<User>,
    phases: List<PhaseDraft>
): Boolean {
    if (projectName.isEmpty()) return false
    if (selectedApprover == null) return false
    if (selectedTeamMembers.isEmpty()) return false
    if (phases.isEmpty()) return false
    // validate phase dates (both start and end are required; end must be >= start)
    phases.forEach { p ->
        val start = p.start ?: return false
        val end = p.end ?: return false // End date is now required
        if (end.time < start.time) return false
        // Each phase must have at least one department
        if (p.departments.isEmpty()) return false
    }
    return true
}

fun getPhaseFormValidationError(
    projectName: String,
    selectedApprover: User?,
    selectedTeamMembers: List<User>,
    phases: List<PhaseDraft>
): String {
    if (projectName.isEmpty()) return "Project name is required"
    if (selectedApprover == null) return "Please select a project manager (approver)"
    if (selectedTeamMembers.isEmpty()) return "Please select at least one team member"
    if (phases.isEmpty()) return "Please add at least one phase"
    // Ensure every phase has both start and end dates, and end >= start
    phases.forEachIndexed { idx, p ->
        val phaseNumber = idx + 1
        if (p.start == null) {
            return "Phase $phaseNumber requires a Start Date"
        }
        if (p.end == null) {
            return "Phase $phaseNumber requires an End Date"
        }
        // End date must be >= start date
        val startMillis = p.start!!.time
        val endMillis = p.end!!.time
        if (endMillis < startMillis) {
            return "Phase $phaseNumber: End Date must be on or after Start Date"
        }
        // Each phase must have at least one department
        if (p.departments.isEmpty()) {
            return "Phase $phaseNumber must have at least one department"
        }
    }
    return ""
}

// Validation result data class
data class ValidationResult(
    val isValid: Boolean,
    val fieldError: String? = null,
    val phaseIndex: Int? = null
)

// Validate form and set field errors for auto-scroll
fun validateFormAndSetErrors(
    projectName: String,
    description: String,
    client: String,
    location: String,
    currency: String,
    selectedApprover: User?,
    selectedTeamMembers: List<User>,
    phases: List<PhaseDraft>,
    allExistingPhases: List<com.deeksha.avr.model.Phase> = emptyList(),
    plannedStartDate: Date? = null
): ValidationResult {
    // Check project name
    if (projectName.isEmpty()) {
        return ValidationResult(false, "projectName", null)
    }
    
    // Check description
    if (description.isEmpty()) {
        return ValidationResult(false, "description", null)
    }
    
    // Check description word count (max 150 words)
    val descriptionWords = description.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
    if (descriptionWords.size > 150) {
        return ValidationResult(false, "descriptionWordLimit", null)
    }
    
    // Check client
    if (client.isEmpty()) {
        return ValidationResult(false, "client", null)
    }
    
    // Check location
    if (location.isEmpty()) {
        return ValidationResult(false, "location", null)
    }
    
    // Check currency
    if (currency.isEmpty()) {
        return ValidationResult(false, "currency", null)
    }
    
    // Check approver
    if (selectedApprover == null) {
        return ValidationResult(false, "approver", null)
    }
    
    // Check team members
    if (selectedTeamMembers.isEmpty()) {
        return ValidationResult(false, "teamMembers", null)
    }
    
    // Check phases
    if (phases.isEmpty()) {
        return ValidationResult(false, "phases", null)
    }
    
    // Validate each phase
    phases.forEachIndexed { idx, phase ->
        // Check phase name
        if (phase.phaseName.isEmpty()) {
            return ValidationResult(false, "phaseName_$idx", idx)
        }
        
        // Check for duplicate phase names (case-insensitive)
        // Check both within current project phases and all existing phases from other projects
        val currentPhaseName = phase.phaseName.trim().lowercase()
        
        // Check duplicates within current project
        val duplicateIndex = phases.mapIndexedNotNull { index, p ->
            if (index != idx && p.phaseName.trim().lowercase() == currentPhaseName) index else null
        }.firstOrNull()
        
        if (duplicateIndex != null) {
            return ValidationResult(false, "phaseNameDuplicate_$idx", idx)
        }
        
        // Check duplicates against all existing phases from other projects
        val isDuplicateInExistingPhases = allExistingPhases.any { existingPhase ->
            existingPhase.phaseName.trim().lowercase() == currentPhaseName
        }
        
        if (isDuplicateInExistingPhases) {
            return ValidationResult(false, "phaseNameDuplicate_$idx", idx)
        }
        
        // Check start date
        if (phase.start == null) {
            return ValidationResult(false, "startDate_$idx", idx)
        }
        
        // Check phase start date is >= planned start date
        if (plannedStartDate != null) {
            // Normalize dates to 12:00 AM for comparison
            val calendarPhaseStart = java.util.Calendar.getInstance().apply {
                time = phase.start!!
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            val calendarPlanned = java.util.Calendar.getInstance().apply {
                time = plannedStartDate
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            if (calendarPhaseStart.time < calendarPlanned.time) {
                return ValidationResult(false, "startDate_$idx", idx)
            }
        }
        
        // Check end date
        if (phase.end == null) {
            return ValidationResult(false, "endDate_$idx", idx)
        }
        
        // Check end date is after start date
        if (phase.end!!.time < phase.start!!.time) {
            return ValidationResult(false, "endDateBeforeStart_$idx", idx)
        }
        
        // Check departments
        if (phase.departments.isEmpty()) {
            return ValidationResult(false, "departments_$idx", idx)
        }
        
        // Check for duplicate department names within the same phase (case-insensitive)
        val departmentNames = phase.departments.map { it.departmentName.trim().lowercase() }
        val uniqueDepartmentNames = departmentNames.toSet()
        if (departmentNames.size != uniqueDepartmentNames.size) {
            return ValidationResult(false, "departmentsDuplicate_$idx", idx)
        }
    }
    
    // All validations passed
    return ValidationResult(true)
}