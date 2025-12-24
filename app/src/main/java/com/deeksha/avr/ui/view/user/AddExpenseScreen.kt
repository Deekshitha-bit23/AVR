package com.deeksha.avr.ui.view.user

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import android.content.Intent
import kotlinx.coroutines.delay
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Project
import com.deeksha.avr.viewmodel.ExpenseViewModel
import com.deeksha.avr.viewmodel.NotificationViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.ui.common.NotificationBadgeComponent
import com.deeksha.avr.ui.common.NotificationPulseIndicator
import com.deeksha.avr.ui.components.BudgetWarningComponent
import com.deeksha.avr.ui.components.BudgetExceededDialog
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState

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
fun AddExpenseScreen(
    project: Project,
    userId: String,
    userName: String,
    expenseId: String? = null,
    onNavigateBack: () -> Unit,
    onExpenseAdded: () -> Unit,
    onNavigateToNotifications: (String) -> Unit = {},
    onNavigateToExpenseChat: (String) -> Unit = {},
    expenseViewModel: ExpenseViewModel = hiltViewModel(),
    notificationViewModel: NotificationViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    approvalViewModel: com.deeksha.avr.viewmodel.ApprovalViewModel = hiltViewModel()
) {
    val formData by expenseViewModel.formData.collectAsState()
    val error by expenseViewModel.error.collectAsState()
    val fieldError by expenseViewModel.fieldError.collectAsState()
    val isSubmitting by expenseViewModel.isSubmitting.collectAsState()
    val successMessage by expenseViewModel.successMessage.collectAsState()
    val budgetValidationResult by expenseViewModel.budgetValidationResult.collectAsState()
    val budgetWarning by expenseViewModel.budgetWarning.collectAsState()
    
    // Notification states
    val authState by authViewModel.authState.collectAsState()
    val notificationBadge by notificationViewModel.notificationBadge.collectAsState()
    val notifications by notificationViewModel.notifications.collectAsState()
    val isNotificationsLoading by notificationViewModel.isLoading.collectAsState()
    
    // Filter notifications for this project
    val projectNotifications = notifications.filter { it.projectId == project.id }
    val projectNotificationBadge = remember(projectNotifications) {
        val unreadCount = projectNotifications.count { !it.isRead }
        com.deeksha.avr.model.NotificationBadge(
            count = unreadCount,
            hasUnread = unreadCount > 0
        )
    }
    
    var showDatePicker by remember { mutableStateOf(false) }
    var showAttachmentDialog by remember { mutableStateOf(false) }
    var selectedAttachmentUri by remember { mutableStateOf<Uri?>(null) }
    var selectedAttachmentName by remember { mutableStateOf<String?>(null) }
    var showPaymentProofDialog by remember { mutableStateOf(false) }
    var selectedPaymentProofUri by remember { mutableStateOf<Uri?>(null) }
    var selectedPaymentProofName by remember { mutableStateOf<String?>(null) }
    var showPhaseDropdown by remember { mutableStateOf(false) }
    var showDepartmentDropdown by remember { mutableStateOf(false) }
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var isOtherCategorySelected by remember { mutableStateOf(false) }
    var showBudgetExceededDialog by remember { mutableStateOf(false) }
    var showItemTypeDropdown by remember { mutableStateOf(false) }
    var showItemDropdown by remember { mutableStateOf(false) }
    var showSpecDropdown by remember { mutableStateOf(false) }
    
    // Initialize thickness with default value
    LaunchedEffect(Unit) {
        if (formData.thickness.isEmpty()) {
            expenseViewModel.updateFormField("thickness", "16 mm")
        }
    }
    
    // LazyListState for auto-scrolling to error fields
    val listState = rememberLazyListState()
    
    // Track positions of form fields for auto-scroll (Y position relative to parent)
    val fieldPositions = remember { mutableStateMapOf<String, Float>() }
    
    // Get phases from viewmodel
    val phases by expenseViewModel.phases.collectAsState()
    
    val context = LocalContext.current
    
    // Helper function to format number with commas
    fun formatNumberWithCommas(value: String): String {
        if (value.isEmpty()) return ""
        // Remove all non-digit characters except decimal point
        val cleaned = value.replace(Regex("[^0-9.]"), "")
        if (cleaned.isEmpty()) return ""
        
        // Split by decimal point if exists
        val parts = cleaned.split(".")
        val integerPart = parts[0]
        val decimalPart = if (parts.size > 1) ".${parts[1]}" else ""
        
        // Format integer part with commas
        val formattedInteger = try {
            if (integerPart.isEmpty()) "" else {
                integerPart.reversed().chunked(3).joinToString(",").reversed()
            }
        } catch (e: Exception) {
            integerPart
        }
        
        return formattedInteger + decimalPart
    }
    
    // Helper function to remove commas from number string
    fun removeCommas(value: String): String {
        return value.replace(",", "")
    }
    
    // Helper function to check if phase is disabled
    fun isPhaseDisabled(phase: com.deeksha.avr.model.Phase): Boolean {
        // Check if project is disabled (INACTIVE, COMPLETED, HANDOVER, LOCKED, IN REVIEW, REVIEW REJECTED/DECLINED)
        // For user flow: also disable IN REVIEW and DECLINED projects (approvers can still access them)
        val projectStatus = project.status.uppercase()
        val isProjectDisabled = projectStatus in listOf("INACTIVE", "COMPLETED", "HANDOVER", "LOCKED", "IN REVIEW", "REVIEW REJECTED", "DECLINED")
        
        // Check if phase is not active
        if (!phase.isEnabled) return true
        
        // Check phase dates
        val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        val today = java.util.Calendar.getInstance()
        today.set(java.util.Calendar.HOUR_OF_DAY, 0)
        today.set(java.util.Calendar.MINUTE, 0)
        today.set(java.util.Calendar.SECOND, 0)
        today.set(java.util.Calendar.MILLISECOND, 0)
        
        // Check if end date has passed
        if (!phase.endDate.isNullOrEmpty()) {
            try {
                val endDate = dateFormat.parse(phase.endDate)
                endDate?.let {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = it
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    cal.set(java.util.Calendar.MINUTE, 0)
                    cal.set(java.util.Calendar.SECOND, 0)
                    cal.set(java.util.Calendar.MILLISECOND, 0)
                    if (cal.before(today)) {
                        return true // End date has passed
                    }
                }
            } catch (e: Exception) {
                // Invalid date format, skip date check
            }
        }
        
        // Check if start date is in the future
        if (!phase.startDate.isNullOrEmpty()) {
            try {
                val startDate = dateFormat.parse(phase.startDate)
                startDate?.let {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = it
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    cal.set(java.util.Calendar.MINUTE, 0)
                    cal.set(java.util.Calendar.SECOND, 0)
                    cal.set(java.util.Calendar.MILLISECOND, 0)
                    if (cal.after(today)) {
                        return true // Start date is in the future
                    }
                }
            } catch (e: Exception) {
                // Invalid date format, skip date check
            }
        }
        
        return isProjectDisabled
    }
    
    // Check if project is disabled (including LOCKED status - when planned date > current date)
    // For user flow: also disable IN REVIEW and DECLINED projects (approvers can still access them)
    val isProjectDisabled = project.status.uppercase() in listOf("INACTIVE", "COMPLETED", "HANDOVER", "LOCKED", "IN REVIEW", "REVIEW REJECTED", "DECLINED")
    
    // Predefined category options for USER role with an 'Other' option
    val predefinedCategories = remember {
        listOf(
            "Labour",
            "Raw Materials (cement/steel/sand/bricks)",
            "Ready-Mix / Precast (RMC, precast items)",
            "Equipment/Machinery Hire",
            "Tools & Consumables (bits, blades, smalls)",
            "Subcontractor Services",
            "Transport & Logistics (freight, loading)",
            "Site Utilities (power, water, fuel, internet)",
            "Safety & Compliance (PPE, audits)",
            "Permits & Regulatory Fees",
            "Testing & Quality (soil/cube tests, inspections)",
            "Waste & Disposal (debris, haulage)",
            "Temporary Works (scaffolding, shuttering/formwork)",
            "Finishes & Fixtures (tiles, paint, sanitary, lights)",
            "Repairs & Rework / Snag-fix",
            "Maintenance (post-handover window)",
            "Misc / Other (notes required)",
            "Other"
        )
    }
    
    // Set the selected project in the view model so departments can be loaded
    LaunchedEffect(project) {
        expenseViewModel.setSelectedProject(project)
    }
    
    // Load departments from subcollection when phase is selected
    LaunchedEffect(formData.phaseId) {
        if (formData.phaseId.isNotEmpty() && project.id != null) {
            expenseViewModel.loadDepartmentsForPhase(project.id!!, formData.phaseId)
        } else {
            // Clear itemTypes when phase is cleared
            expenseViewModel.updateFormField("department", "")
        }
    }
    
    // Observe departments from subcollection and update itemTypes when department is selected
    val departmentsFromSubcollection by expenseViewModel.departmentsFromSubcollection.collectAsState()
    LaunchedEffect(formData.department, departmentsFromSubcollection.size) {
        // When departments are loaded and a department is selected, ensure itemTypes are updated
        if (formData.department.isNotEmpty() && departmentsFromSubcollection.isNotEmpty()) {
            android.util.Log.d("AddExpenseScreen", "🔄 Department '${formData.department}' selected, departments loaded: ${departmentsFromSubcollection.size}, triggering itemTypes update")
            // Trigger updateItemTypes to ensure itemTypes are refreshed after departments load
            // This handles the case where department was selected before departments finished loading
            expenseViewModel.updateItemTypesForSelectedDepartment()
        } else if (formData.department.isEmpty()) {
            // Clear itemTypes when department is cleared
            android.util.Log.d("AddExpenseScreen", "🔄 Department cleared, clearing itemTypes")
        }
    }
    
    // Load expense data if editing
    LaunchedEffect(expenseId) {
        expenseId?.let { id ->
            if (id.isNotEmpty()) {
                approvalViewModel.fetchExpenseById(id)
            }
        }
    }
    
    // Populate form with expense data when editing
    val selectedExpense by approvalViewModel.selectedExpense.collectAsState()
    LaunchedEffect(selectedExpense) {
        selectedExpense?.let { expense ->
            if (expenseId != null && expenseId == expense.id) {
                // Populate form with expense data
                val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                expense.date?.toDate()?.let { date ->
                    expenseViewModel.updateFormField("date", dateFormat.format(date))
                }
                expenseViewModel.updateFormField("amount", expense.amount.toString())
                expenseViewModel.updateFormField("department", expense.department)
                expenseViewModel.updateFormField("category", expense.category)
                expenseViewModel.updateFormField("description", expense.description)
                expenseViewModel.updateFormField("modeOfPayment", expense.modeOfPayment)
                expenseViewModel.updateFormField("phaseId", expense.phaseId)
                expenseViewModel.updateFormField("tds", expense.tds.toString())
                expenseViewModel.updateFormField("gst", expense.gst.toString())
                expenseViewModel.updateFormField("receiptNumber", expense.receiptNumber)
                
                // Set attachment URLs if they exist
                if (expense.attachmentUrl.isNotEmpty()) {
                    expenseViewModel.updateFormField("attachmentUrl", expense.attachmentUrl)
                    expenseViewModel.updateFormField("attachmentFileName", expense.attachmentFileName)
                }
                if (expense.paymentProofUrl.isNotEmpty()) {
                    expenseViewModel.updateFormField("paymentProofUrl", expense.paymentProofUrl)
                    expenseViewModel.updateFormField("paymentProofFileName", expense.paymentProofFileName)
                }
            }
        }
    }
    
    // Sync payment proof URI from form data to local state
    LaunchedEffect(formData.paymentProofUri) {
        if (formData.paymentProofUri.isNotEmpty() && selectedPaymentProofUri == null) {
            try {
                val uri = Uri.parse(formData.paymentProofUri)
                selectedPaymentProofUri = uri
                selectedPaymentProofName = formData.paymentProofUri.substringAfterLast("/").substringBefore("?")
                    .takeIf { it.isNotEmpty() } ?: "payment_proof.jpg"
            } catch (e: Exception) {
                // Invalid URI, ignore
            }
        } else if (formData.paymentProofUri.isEmpty() && selectedPaymentProofUri != null) {
            selectedPaymentProofUri = null
            selectedPaymentProofName = null
        }
    }
    
    // Real-time budget validation when amount, department, or phase changes
    LaunchedEffect(formData.amount, formData.department, formData.phaseId) {
        // Skip validation if department name looks like a loading state or placeholder
        val isDepartmentLoading = formData.department.contains("Checking", ignoreCase = true) || 
                                  formData.department.contains("Loading", ignoreCase = true) ||
                                  formData.department.contains("..", ignoreCase = false)
        
        if (formData.amount.isNotEmpty() && formData.department.isNotEmpty() && formData.phaseId.isNotEmpty() && !isDepartmentLoading) {
            val amount = formData.amount.toDoubleOrNull()
            if (amount != null && amount > 0) {
                project.id?.let { expenseViewModel.validateBudget(it, formData.department, amount, formData.phaseId) }
            }
        }
    }
    
    // Auto-scroll to error field when field error occurs
    // Use both fieldError and error to ensure it triggers on each validation failure
    LaunchedEffect(fieldError, error) {
        fieldError?.let { fieldName ->
            // Small delay to ensure the error message and LazyColumn have rendered
            kotlinx.coroutines.delay(300)
            
            try {
                // Calculate the item index for EXPENSE DETAILS Card
                // Item structure: 0=Project Details, 1=Success (conditional), 2=Budget Warning, 3=EXPENSE DETAILS Card
                val expenseDetailsItemIndex = when {
                    successMessage != null -> 3 // Success message is shown
                    else -> 2 // No success message
                }
                
                // Scroll to the EXPENSE DETAILS section first
                listState.animateScrollToItem(
                    index = expenseDetailsItemIndex,
                    scrollOffset = 0
                )
                
                // Additional delay to ensure scroll completes, then scroll to specific field
                kotlinx.coroutines.delay(200)
                
                // Get the actual position of the field if available
                val fieldPosition = fieldPositions[fieldName]
                val datePosition = fieldPositions["date"] ?: 0f
                
                if (fieldPosition != null && fieldPosition > datePosition) {
                    // Calculate relative offset from the date field (first field)
                    // positionInParent() gives us pixels relative to the Column
                    val relativeOffset = fieldPosition - datePosition
                    
                    // Scroll by the relative offset to bring the field into view
                    // Add some padding (70 pixels ≈ 20dp) to show the field label clearly
                    val scrollOffset = (relativeOffset - 70f).coerceAtLeast(0f)
                    if (scrollOffset > 0) {
                        listState.animateScrollBy(scrollOffset)
                    }
                } else {
                    // Fallback to approximate offsets if positions not yet tracked
                    // These are approximate pixel values (assuming ~3.5 pixels per dp)
                    val fieldOffsets = mapOf(
                        "date" to 0f,
                        "amount" to 280f, // ~80dp for Amount field
                        "phase" to 630f, // ~180dp for Phase field
                        "department" to 980f, // ~280dp for Department field
                        "category" to 1330f, // ~380dp for Category field
                        "description" to 1680f, // ~480dp for Description field
                        "paymentProof" to 2100f, // ~600dp for Payment Proof field
                        "attachment" to 2450f // ~700dp for Attachment field
                    )
                    
                    val offset = fieldOffsets[fieldName] ?: 0f
                    if (offset > 0) {
                        listState.animateScrollBy(offset)
                    }
                }
            } catch (e: Exception) {
                // If scrolling fails, try to scroll to EXPENSE DETAILS section
                try {
                    val expenseDetailsItemIndex = when {
                        successMessage != null -> 3
                        else -> 2
                    }
                    listState.animateScrollToItem(expenseDetailsItemIndex)
                } catch (ex: Exception) {
                    // Ignore scroll errors
                }
            }
        }
    }
    
    // Load notifications when screen opens
    LaunchedEffect(Unit) {
        authState.user?.uid?.let { userId ->
            notificationViewModel.loadNotifications(userId)
        }
    }
    
    // Refresh notifications when expense is successfully submitted
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            // Refresh notifications after successful expense submission
            authState.user?.uid?.let { userId ->
                delay(1000) // Wait for notification to be created
                notificationViewModel.onScreenVisible(userId)
            }
        }
    }
    
    // Activity result launchers for attachment selection
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            selectedAttachmentUri?.let { uri ->
                selectedAttachmentName = "camera_${System.currentTimeMillis()}.jpg"
                expenseViewModel.updateFormField("attachmentUri", uri.toString())
            }
        }
    }
    
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedAttachmentUri = it
            selectedAttachmentName = "photo_${System.currentTimeMillis()}.jpg"
            expenseViewModel.updateFormField("attachmentUri", it.toString())
        }
    }
    
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedAttachmentUri = it
            selectedAttachmentName = "document_${System.currentTimeMillis()}.pdf"
            expenseViewModel.updateFormField("attachmentUri", it.toString())
        }
    }
    
    // Activity result launchers for payment proof selection
    val paymentProofCameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            selectedPaymentProofUri?.let { uri ->
                selectedPaymentProofName = "payment_proof_camera_${System.currentTimeMillis()}.jpg"
                expenseViewModel.updateFormField("paymentProofUri", uri.toString())
            }
        }
    }
    
    val paymentProofPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            selectedPaymentProofUri = it
            selectedPaymentProofName = "payment_proof_photo_${System.currentTimeMillis()}.jpg"
            expenseViewModel.updateFormField("paymentProofUri", it.toString())
        }
    }
    
    // Camera permission launcher
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Create a temporary URI for the camera to save the image
            val tempUri = context.contentResolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                android.content.ContentValues()
            )
            selectedAttachmentUri = tempUri
            tempUri?.let { cameraLauncher.launch(it) }
        }
    }
    
    // Camera permission launcher for payment proof
    val paymentProofCameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            // Create a temporary URI for the camera to save the image
            val tempUri = context.contentResolver.insert(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                android.content.ContentValues()
            )
            selectedPaymentProofUri = tempUri
            tempUri?.let { paymentProofCameraLauncher.launch(it) }
        }
    }
    
    LaunchedEffect(error) {
        if (error != null) {
            // Handle error display
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Top Bar - iOS style with Cancel button and New Expense title
        TopAppBar(
            title = { 
                Text(
                    "New Expense",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                ) 
            },
            navigationIcon = {
                TextButton(onClick = onNavigateBack) {
                    Text(
                        "Cancel",
                        color = Color(0xFF4285F4),
                        fontSize = 16.sp
                    )
                }
            },
            actions = {
                // No notification icon - removed as per requirement
                // Add empty box to balance the navigation icon for center alignment
                Spacer(modifier = Modifier.width(80.dp))
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.White
            )
        )
        
        // Helper function to get field-specific error - defined at composable level for access from all sections
        fun getFieldError(fieldName: String): String? {
            return error?.let { err ->
                when {
                    fieldName == "date" && (err.contains("date", ignoreCase = true) || err.contains("Please select a date", ignoreCase = true)) -> err
                    fieldName == "amount" && (err.contains("amount", ignoreCase = true) || err.contains("Please enter a valid amount", ignoreCase = true)) -> err
                    fieldName == "phase" && (err.contains("phase", ignoreCase = true) || err.contains("Please select a phase", ignoreCase = true)) -> err
                    fieldName == "department" && (err.contains("department", ignoreCase = true) || err.contains("Please select a department", ignoreCase = true)) -> err
                    fieldName == "category" && (err.contains("category", ignoreCase = true) || err.contains("Please select a category", ignoreCase = true)) -> err
                    fieldName == "description" && (err.contains("description", ignoreCase = true) || err.contains("Please enter a description", ignoreCase = true)) -> err
                    fieldName == "attachment" && (err.contains("attachment", ignoreCase = true) || err.contains("Please add an attachment", ignoreCase = true)) -> err
                    fieldName == "paymentProof" && (err.contains("payment proof", ignoreCase = true) || err.contains("Please upload payment proof", ignoreCase = true)) -> err
                    else -> null
                }
            }
        }
        
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Project Details Card (matching design)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                ProjectDetailsCard(project = project)
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Success Message
            successMessage?.let {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.Green.copy(alpha = 0.1f)
                        )
                    ) {
                        Text(
                            text = it,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.padding(16.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            
            // Error Message - Hidden (errors now show inline with fields)
            
            // Budget Warning Component
            item {
                BudgetWarningComponent(
                    budgetValidationResult = budgetValidationResult,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // EXPENSE DETAILS Section
            item {
                Text(
                    text = "EXPENSE DETAILS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF999999),
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Phase Field - First field as per screenshot
                        Column(
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                fieldPositions["phase"] = coordinates.positionInParent().y
                            }
                        ) {
                            Text(
                                text = "Phase",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            ExposedDropdownMenuBox(
                                expanded = showPhaseDropdown,
                                onExpandedChange = { showPhaseDropdown = !showPhaseDropdown }
                            ) {
                                val phaseError = getFieldError("phase")
                                var showPhasePopup by remember { mutableStateOf(false) }
                                val shouldTruncatePhase = formData.phaseName.length > 10
                                val displayPhase = if (shouldTruncatePhase) formData.phaseName.take(10) + "..." else formData.phaseName
                                
                                OutlinedTextField(
                                    value = displayPhase,
                                    onValueChange = { },
                                    readOnly = true,
                                    placeholder = { Text("Select Phase", color = Color(0xFF999999)) },
                                    trailingIcon = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (shouldTruncatePhase && formData.phaseName.isNotEmpty()) {
                                                Text(
                                                    text = "...",
                                                    fontSize = 14.sp,
                                                    color = Color(0xFF4285F4),
                                                    modifier = Modifier
                                                        .clickable { showPhasePopup = true }
                                                        .padding(4.dp)
                                                )
                                            }
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = Color(0xFF999999))
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    isError = phaseError != null,
                                    supportingText = phaseError?.let { 
                                        { Text(it, color = Color(0xFFD32F2F)) }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = if (phaseError != null) Color(0xFFD32F2F) else Color(0xFF4285F4),
                                        unfocusedBorderColor = if (phaseError != null) Color(0xFFD32F2F) else Color(0xFFE0E0E0),
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                
                                // Popup for full phase name
                                if (showPhasePopup && formData.phaseName.isNotEmpty()) {
                                    Dialog(
                                        onDismissRequest = { showPhasePopup = false },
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
                                                    text = formData.phaseName,
                                                    fontSize = 16.sp,
                                                    color = Color.Black,
                                                    modifier = Modifier.padding(bottom = 16.dp)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    TextButton(onClick = { showPhasePopup = false }) {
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
                                
                                ExposedDropdownMenu(
                                    expanded = showPhaseDropdown,
                                    onDismissRequest = { showPhaseDropdown = false }
                                ) {
                                    if (phases.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("No phases available") },
                                            onClick = { }
                                        )
                                    } else {
                                        phases.forEach { phase ->
                                            val isDisabled = isPhaseDisabled(phase)
                                            val phaseDisplayName = if (phase.phaseName.isNotEmpty()) phase.phaseName else "Phase ${phase.phaseNumber}"
                                            
                                            DropdownMenuItem(
                                                text = { 
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .background(
                                                                if (isDisabled) Color(0xFFF5F5F5) else Color.Transparent,
                                                                RoundedCornerShape(4.dp)
                                                            )
                                                            .padding(vertical = 4.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            TruncatedTextWithPopup(
                                                                text = phaseDisplayName,
                                                                maxLength = 10,
                                                                fontSize = 16.sp,
                                                                fontWeight = FontWeight.Normal,
                                                                color = if (isDisabled) Color(0xFF999999) else Color.Black
                                                            )
                                                        }
                                                        if (isDisabled) {
                                                            Icon(
                                                                imageVector = Icons.Default.Info,
                                                                contentDescription = "Disabled",
                                                                tint = Color(0xFF999999),
                                                                modifier = Modifier.size(18.dp)
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    if (!isDisabled) {
                                                        expenseViewModel.updateFormField("phaseId", phase.id)
                                                        showPhaseDropdown = false
                                                    }
                                                },
                                                enabled = !isDisabled
                                            )
                                        }
                                    }
                                }
                            }
                            
                            // Show message if phase is disabled
                            if (formData.phaseId.isNotEmpty()) {
                                val selectedPhase = phases.find { it.id == formData.phaseId }
                                if (selectedPhase != null && isPhaseDisabled(selectedPhase)) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val reason = when {
                                        !selectedPhase.isEnabled -> "This phase is disabled. Please enable it to add expenses."
                                        selectedPhase.endDate?.let { endDate ->
                                            try {
                                                val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                val parsedDate = dateFormat.parse(endDate)
                                                parsedDate?.let {
                                                    val cal = java.util.Calendar.getInstance()
                                                    cal.time = it
                                                    val today = java.util.Calendar.getInstance()
                                                    today.set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                    today.set(java.util.Calendar.MINUTE, 0)
                                                    today.set(java.util.Calendar.SECOND, 0)
                                                    today.set(java.util.Calendar.MILLISECOND, 0)
                                                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                    cal.set(java.util.Calendar.MINUTE, 0)
                                                    cal.set(java.util.Calendar.SECOND, 0)
                                                    cal.set(java.util.Calendar.MILLISECOND, 0)
                                                    cal.before(today)
                                                }
                                            } catch (e: Exception) {
                                                false
                                            }
                                        } == true -> "This phase has ended. Cannot add expenses."
                                        selectedPhase.startDate?.let { startDate ->
                                            try {
                                                val dateFormat = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                                                val parsedDate = dateFormat.parse(startDate)
                                                parsedDate?.let {
                                                    val cal = java.util.Calendar.getInstance()
                                                    cal.time = it
                                                    val today = java.util.Calendar.getInstance()
                                                    today.set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                    today.set(java.util.Calendar.MINUTE, 0)
                                                    today.set(java.util.Calendar.SECOND, 0)
                                                    today.set(java.util.Calendar.MILLISECOND, 0)
                                                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                                                    cal.set(java.util.Calendar.MINUTE, 0)
                                                    cal.set(java.util.Calendar.SECOND, 0)
                                                    cal.set(java.util.Calendar.MILLISECOND, 0)
                                                    cal.after(today)
                                                }
                                            } catch (e: Exception) {
                                                false
                                            }
                                        } == true -> "This phase has not started yet. Cannot add expenses."
                                        isProjectDisabled -> {
                                            if (project.status.uppercase() == "LOCKED") {
                                                "Project is locked until planned start date. Cannot add expenses."
                                            } else {
                                                "Project is disabled. Cannot add expenses."
                                            }
                                        }
                                        else -> "This phase is disabled. Please enable it to add expenses."
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            tint = Color(0xFFFF9800),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = reason,
                                            fontSize = 12.sp,
                                            color = Color(0xFFFF9800)
                                        )
                                    }
                                }
                            }
                        }
                        
                        // Department Field
                        Column(
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                fieldPositions["department"] = coordinates.positionInParent().y
                            }
                        ) {
                            Text(
                                text = "Department",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            val isPhaseSelected = formData.phaseId.isNotEmpty()
                            val selectedPhase = phases.find { it.id == formData.phaseId }
                            val isPhaseEnabled = selectedPhase != null && !isPhaseDisabled(selectedPhase) && !isProjectDisabled
                            
                            ExposedDropdownMenuBox(
                                expanded = showDepartmentDropdown,
                                onExpandedChange = { 
                                    if (isPhaseSelected && isPhaseEnabled) {
                                        showDepartmentDropdown = !showDepartmentDropdown
                                    }
                                }
                            ) {
                                val departmentError = getFieldError("department")
                                var showDepartmentPopup by remember { mutableStateOf(false) }
                                val shouldTruncateDept = formData.department.length > 10
                                val displayDepartment = if (shouldTruncateDept) formData.department.take(10) + "..." else formData.department
                                
                                OutlinedTextField(
                                    value = displayDepartment,
                                    onValueChange = { },
                                    readOnly = true,
                                    enabled = isPhaseSelected && isPhaseEnabled,
                                    placeholder = { 
                                        Text(
                                            if (!isPhaseSelected) "Select Phase first" else "Select Department", 
                                            color = if (isPhaseSelected && isPhaseEnabled) Color.Black else Color(0xFF999999)
                                        ) 
                                    },
                                    trailingIcon = {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (shouldTruncateDept && formData.department.isNotEmpty()) {
                                                Text(
                                                    text = "...",
                                                    fontSize = 14.sp,
                                                    color = if (isPhaseSelected && isPhaseEnabled) Color(0xFF4285F4) else Color(0xFFCCCCCC),
                                                    modifier = Modifier
                                                        .clickable(enabled = isPhaseSelected && isPhaseEnabled) { 
                                                            showDepartmentPopup = true 
                                                        }
                                                        .padding(4.dp)
                                                )
                                            }
                                            Icon(
                                                Icons.Default.ArrowDropDown, 
                                                contentDescription = null, 
                                                tint = if (isPhaseSelected && isPhaseEnabled) Color(0xFF999999) else Color(0xFFCCCCCC)
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    isError = departmentError != null,
                                    supportingText = departmentError?.let { 
                                        { Text(it, color = Color(0xFFD32F2F)) }
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = if (departmentError != null) Color(0xFFD32F2F) else Color(0xFF4285F4),
                                        unfocusedBorderColor = if (departmentError != null) Color(0xFFD32F2F) else if (isPhaseSelected && isPhaseEnabled) Color(0xFFE0E0E0) else Color(0xFFCCCCCC),
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = if (isPhaseSelected && isPhaseEnabled) Color.Black else Color(0xFF999999),
                                        disabledBorderColor = Color(0xFFCCCCCC),
                                        disabledTextColor = Color(0xFF999999)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                
                                // Popup for full department name
                                if (showDepartmentPopup && formData.department.isNotEmpty()) {
                                    Dialog(
                                        onDismissRequest = { showDepartmentPopup = false },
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
                                                    text = formData.department,
                                                    fontSize = 16.sp,
                                                    color = Color.Black,
                                                    modifier = Modifier.padding(bottom = 16.dp)
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    TextButton(onClick = { showDepartmentPopup = false }) {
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
                                
                                ExposedDropdownMenu(
                                    expanded = showDepartmentDropdown && isPhaseSelected && isPhaseEnabled,
                                    onDismissRequest = { showDepartmentDropdown = false }
                                ) {
                                    if (expenseViewModel.departments.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("No departments available") },
                                            onClick = { }
                                        )
                                    } else {
                                        expenseViewModel.departments.forEach { department ->
                                            DropdownMenuItem(
                                                text = { 
                                                    TruncatedTextWithPopup(
                                                        text = department,
                                                        maxLength = 10,
                                                        fontSize = 16.sp,
                                                        fontWeight = FontWeight.Normal,
                                                        color = Color.Black
                                                    )
                                                },
                                                onClick = {
                                                    expenseViewModel.updateFormField("department", department)
                                                    showDepartmentDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        
                        // Date Field - Third field as per screenshot
                        Column(
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                fieldPositions["date"] = coordinates.positionInParent().y
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                    text = "Date",
                                fontSize = 16.sp,
                                color = Color.Black,
                                    fontWeight = FontWeight.Normal
                                )
                                // Format date display
                                val displayDate = if (formData.date.isNotEmpty()) {
                                    try {
                                        val inputFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                                        val outputFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                                        val date = inputFormat.parse(formData.date)
                                        date?.let { outputFormat.format(it) } ?: formData.date
                                    } catch (e: Exception) {
                                        formData.date
                                    }
                                } else {
                                    SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())
                                }
                                
                                TextButton(
                                    onClick = { showDatePicker = true },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .background(
                                            Color(0xFFF5F5F5),
                                            shape = RoundedCornerShape(20.dp)
                                        )
                                ) {
                                    Text(
                                        text = displayDate,
                                        fontSize = 14.sp,
                                        color = Color.Black
                                    )
                                }
                            }
                            // Inline error for Date field
                            getFieldError("date")?.let { errorMsg ->
                                Text(
                                    text = errorMsg,
                                    color = Color(0xFFD32F2F),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                                )
                            }
                        }
                        
                        // Sub-category (ItemType) Field
                        Column(
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                fieldPositions["itemType"] = coordinates.positionInParent().y
                            }
                        ) {
                            Text(
                                text = "Sub-category (Global)",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            val isDepartmentSelected = formData.department.isNotEmpty()
                            val itemTypes by expenseViewModel.itemTypes.collectAsState()
                            
                            // Debug log
                            LaunchedEffect(itemTypes, formData.department) {
                                android.util.Log.d("AddExpenseScreen", "🔍 ItemTypes updated: ${itemTypes.size} items for department: ${formData.department}")
                                itemTypes.forEach { android.util.Log.d("AddExpenseScreen", "  - $it") }
                            }
                            
                                ExposedDropdownMenuBox(
                                expanded = showItemTypeDropdown,
                                    onExpandedChange = { 
                                    if (isDepartmentSelected) {
                                        showItemTypeDropdown = !showItemTypeDropdown
                                        }
                                }
                                ) {
                                    OutlinedTextField(
                                    value = formData.itemType,
                                    onValueChange = { },
                                    readOnly = true,
                                    enabled = isDepartmentSelected,
                                        placeholder = { 
                                            Text(
                                            if (!isDepartmentSelected) "Select Department first" else if (itemTypes.isEmpty()) "No item types available" else "Select Sub-category", 
                                            color = if (isDepartmentSelected) Color.Black else Color(0xFF999999)
                                            ) 
                                        },
                                        trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown, 
                                            contentDescription = null, 
                                            tint = if (isDepartmentSelected) Color(0xFF999999) else Color(0xFFCCCCCC)
                                        )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF4285F4),
                                        unfocusedBorderColor = if (isDepartmentSelected) Color(0xFFE0E0E0) else Color(0xFFCCCCCC),
                                            focusedTextColor = Color.Black,
                                        unfocusedTextColor = if (isDepartmentSelected) Color.Black else Color(0xFF999999),
                                            disabledBorderColor = Color(0xFFCCCCCC),
                                            disabledTextColor = Color(0xFF999999)
                                        ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                
                                ExposedDropdownMenu(
                                    expanded = showItemTypeDropdown && isDepartmentSelected,
                                    onDismissRequest = { showItemTypeDropdown = false }
                                ) {
                                    if (itemTypes.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { 
                                                Column {
                                                    Text("No item types available", color = Color(0xFFFF9800))
                                                    if (isDepartmentSelected) {
                                                        Text(
                                                            "Please ensure the department has line items with itemType",
                                                            fontSize = 12.sp,
                                                            color = Color(0xFF999999),
                                                            modifier = Modifier.padding(top = 4.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            onClick = { }
                                        )
                                    } else {
                                        itemTypes.forEach { itemType ->
                                            DropdownMenuItem(
                                                text = { Text(itemType) },
                                                onClick = {
                                                    expenseViewModel.updateFormField("itemType", itemType)
                                                    showItemTypeDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            
                            // Show error message if no item types available
                            if (isDepartmentSelected && itemTypes.isEmpty()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                            Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(
                                        containerColor = Color(0xFFFFF3E0)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = "No item types available",
                                        color = Color(0xFFFF9800),
                                        fontSize = 12.sp,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        
                        // Material (Item) Field - Shows "Gender name" for Labour
                                                Column(
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                fieldPositions["item"] = coordinates.positionInParent().y
                            }
                                                ) {
                                                    Text(
                                text = if (formData.itemType == "Labour") "Gender name" else "Material",
                                                        fontSize = 16.sp,
                                                        color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                                                    )
                            val isItemTypeSelected = formData.itemType.isNotEmpty()
                            val items = if (isItemTypeSelected) {
                                expenseViewModel.getItemsForItemType(formData.itemType)
                            } else {
                                emptyList()
                            }
                            
                            ExposedDropdownMenuBox(
                                expanded = showItemDropdown,
                                onExpandedChange = { 
                                    if (isItemTypeSelected) {
                                        showItemDropdown = !showItemDropdown
                                    }
                                }
                            ) {
                                OutlinedTextField(
                                    value = formData.item,
                                    onValueChange = { },
                                    readOnly = true,
                                    enabled = isItemTypeSelected,
                                    placeholder = { 
                                                            Text(
                                            if (!isItemTypeSelected) "Select Sub-category first" else "Select Material", 
                                            color = if (isItemTypeSelected) Color.Black else Color(0xFF999999)
                                        ) 
                                    },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.ArrowDropDown, 
                                            contentDescription = null, 
                                            tint = if (isItemTypeSelected) Color(0xFF999999) else Color(0xFFCCCCCC)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF4285F4),
                                        unfocusedBorderColor = if (isItemTypeSelected) Color(0xFFE0E0E0) else Color(0xFFCCCCCC),
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = if (isItemTypeSelected) Color.Black else Color(0xFF999999),
                                        disabledBorderColor = Color(0xFFCCCCCC),
                                        disabledTextColor = Color(0xFF999999)
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                
                                ExposedDropdownMenu(
                                    expanded = showItemDropdown && isItemTypeSelected,
                                    onDismissRequest = { showItemDropdown = false }
                                ) {
                                    if (items.isEmpty()) {
                                        DropdownMenuItem(
                                            text = { Text("No materials available") },
                                            onClick = { }
                                        )
                                    } else {
                                        items.forEach { item ->
                                            DropdownMenuItem(
                                                text = { Text(item) },
                                                onClick = {
                                                    expenseViewModel.updateFormField("item", item)
                                                    showItemDropdown = false
                                                }
                                            )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    
                        // Brand Field (Optional manual entry) - Hide for Labour
                        if (formData.itemType != "Labour") {
                            Column {
                                Text(
                                    text = "Brand",
                                    fontSize = 16.sp,
                                    color = Color.Black,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                OutlinedTextField(
                                    value = formData.brand,
                                    onValueChange = { expenseViewModel.updateFormField("brand", it) },
                                    placeholder = { Text("Enter brand (optional)", color = Color(0xFF999999)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF4285F4),
                                        unfocusedBorderColor = Color(0xFFE0E0E0),
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    singleLine = true
                                )
                            }
                        }
                        
                        // Grade (Spec) Field - Hide for Labour
                        if (formData.itemType != "Labour") {
                            Column(
                                modifier = Modifier.onGloballyPositioned { coordinates ->
                                    fieldPositions["spec"] = coordinates.positionInParent().y
                                }
                                        ) {
                                Text(
                                    text = "Grade",
                                    fontSize = 16.sp,
                                    color = Color.Black,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                val isItemSelected = formData.item.isNotEmpty() && formData.itemType.isNotEmpty()
                                val specs = if (isItemSelected) {
                                    expenseViewModel.getSpecsForItemType(formData.itemType)
                                } else {
                                    emptyList()
                                }
                                
                                ExposedDropdownMenuBox(
                                    expanded = showSpecDropdown,
                                    onExpandedChange = { 
                                        if (isItemSelected) {
                                            showSpecDropdown = !showSpecDropdown
                                        }
                                    }
                                ) {
                                    OutlinedTextField(
                                        value = formData.spec,
                                        onValueChange = { },
                                        readOnly = true,
                                        enabled = isItemSelected,
                                        placeholder = { 
                                            Text(
                                                if (!isItemSelected) "Select Material first" else "Select Grade", 
                                                color = if (isItemSelected) Color.Black else Color(0xFF999999)
                                            ) 
                                        },
                                        trailingIcon = {
                                            Icon(
                                                Icons.Default.ArrowDropDown, 
                                                contentDescription = null, 
                                                tint = if (isItemSelected) Color(0xFF999999) else Color(0xFFCCCCCC)
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = Color(0xFF4285F4),
                                            unfocusedBorderColor = if (isItemSelected) Color(0xFFE0E0E0) else Color(0xFFCCCCCC),
                                            focusedTextColor = Color.Black,
                                            unfocusedTextColor = if (isItemSelected) Color.Black else Color(0xFF999999),
                                            disabledBorderColor = Color(0xFFCCCCCC),
                                            disabledTextColor = Color(0xFF999999)
                                        ),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    
                                    ExposedDropdownMenu(
                                        expanded = showSpecDropdown && isItemSelected,
                                        onDismissRequest = { showSpecDropdown = false }
                                    ) {
                                        if (specs.isEmpty()) {
                                                DropdownMenuItem(
                                                text = { Text("No grades available") },
                                                    onClick = { }
                                                )
                                            } else {
                                            specs.forEach { spec ->
                                                    DropdownMenuItem(
                                                    text = { Text(spec) },
                                                        onClick = {
                                                        expenseViewModel.updateFormField("spec", spec)
                                                        showSpecDropdown = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        
                        // Thickness Field (Default value) - Hide for Labour
                        if (formData.itemType != "Labour") {
                            Column {
                                Text(
                                    text = "Thickness",
                                    fontSize = 16.sp,
                                    color = Color.Black,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                                OutlinedTextField(
                                    value = formData.thickness,
                                    onValueChange = { expenseViewModel.updateFormField("thickness", it) },
                                    placeholder = { Text("16 mm", color = Color(0xFF999999)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF4285F4),
                                        unfocusedBorderColor = Color(0xFFE0E0E0),
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    singleLine = true
                                )
                            }
                        }
                        
                        // Quantity Field (Number only) - Shows "Members" for Labour
                        Column {
                            Text(
                                text = if (formData.itemType == "Labour") "Members" else "Quantity",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                                OutlinedTextField(
                                value = formData.quantity,
                                onValueChange = { newValue ->
                                    // Only allow numbers and decimal point
                                    val filtered = newValue.filter { it.isDigit() || it == '.' }
                                    expenseViewModel.updateFormField("quantity", filtered)
                                },
                                placeholder = { Text("0", color = Color(0xFF999999)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE0E0E0),
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true
                            )
                        }
                        
                        // UoM (Unit of Measure) Field
                        Column {
                            Text(
                                text = "UoM",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = formData.uom,
                                onValueChange = { expenseViewModel.updateFormField("uom", it) },
                                placeholder = { Text("ton", color = Color(0xFF999999)) },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = false, // Auto-filled based on itemType and item
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = Color(0xFF4285F4),
                                        unfocusedBorderColor = Color(0xFFE0E0E0),
                                        focusedTextColor = Color.Black,
                                        unfocusedTextColor = Color.Black,
                                        disabledBorderColor = Color(0xFFCCCCCC),
                                        disabledTextColor = Color(0xFF999999)
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    singleLine = true
                                )
                            }
                        
                        // Unit Price Field - Shows "{UOM} Unit Price" for Labour
                        Column {
                            Text(
                                text = if (formData.itemType == "Labour") {
                                    if (formData.uom.isNotEmpty()) {
                                        "${formData.uom} Unit Price"
                                    } else {
                                        "UOM Unit Price"
                                    }
                                } else {
                                    "Unit Price"
                                },
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = formatNumberWithCommas(formData.unitPrice),
                                onValueChange = { newValue ->
                                    val cleanedValue = removeCommas(newValue)
                                    expenseViewModel.updateFormField("unitPrice", cleanedValue)
                                },
                                placeholder = { Text("0", color = Color(0xFF999999)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE0E0E0),
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true
                            )
                        }
                        
                        // Line Amount Field (Calculated, read-only)
                        Column {
                            Text(
                                text = "Line Amount",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = formatNumberWithCommas(formData.lineAmount),
                                onValueChange = { },
                                readOnly = true,
                                placeholder = { Text("0", color = Color(0xFF999999)) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF4285F4),
                                    unfocusedBorderColor = Color(0xFFE0E0E0),
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black,
                                    disabledBorderColor = Color(0xFFCCCCCC),
                                    disabledTextColor = Color(0xFF999999)
                                ),
                                shape = RoundedCornerShape(8.dp),
                                singleLine = true
                            )
                        }
                        
                        // Notes Field (Description)
                        Column(
                            modifier = Modifier.onGloballyPositioned { coordinates ->
                                fieldPositions["description"] = coordinates.positionInParent().y
                            }
                        ) {
                            Text(
                                text = "Notes",
                                fontSize = 16.sp,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            val descriptionError = getFieldError("description")
                            OutlinedTextField(
                                value = formData.description,
                                onValueChange = { expenseViewModel.updateFormField("description", it) },
                                placeholder = { Text("Enter notes", color = Color(0xFF999999)) },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                                isError = descriptionError != null,
                                supportingText = descriptionError?.let { 
                                    { Text(it, color = Color(0xFFD32F2F)) }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = if (descriptionError != null) Color(0xFFD32F2F) else Color(0xFF4285F4),
                                    unfocusedBorderColor = if (descriptionError != null) Color(0xFFD32F2F) else Color(0xFFE0E0E0),
                                    focusedTextColor = Color.Black,
                                    unfocusedTextColor = Color.Black
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // MODE OF PAYMENT Section
            item {
                Text(
                    text = "MODE OF PAYMENT",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF999999),
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        expenseViewModel.paymentModes.forEach { (value, label) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .selectable(
                                        selected = formData.modeOfPayment == value,
                                        onClick = { 
                                            expenseViewModel.updateFormField("modeOfPayment", value)
                                            // Clear payment proof if switching away from UPI/Cheque
                                            val requiresPaymentProof = value.lowercase() in listOf("upi", "check")
                                            if (!requiresPaymentProof) {
                                                selectedPaymentProofUri = null
                                                selectedPaymentProofName = null
                                                expenseViewModel.updateFormField("paymentProofUri", "")
                                            }
                                        }
                                    )
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = formData.modeOfPayment == value,
                                    onClick = { 
                                        expenseViewModel.updateFormField("modeOfPayment", value)
                                        // Clear payment proof if switching away from UPI/Cheque
                                        val requiresPaymentProof = value.lowercase() in listOf("upi", "check")
                                        if (!requiresPaymentProof) {
                                            selectedPaymentProofUri = null
                                            selectedPaymentProofName = null
                                            expenseViewModel.updateFormField("paymentProofUri", "")
                                        }
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = Color(0xFF4285F4)
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                // Simple icons - you can replace with custom icons if available
                                val iconText = when (value) {
                                    "cash" -> "💵"
                                    "upi" -> "📱"
                                    "check" -> "📄"
                                    else -> ""
                                }
                                Text(
                                    text = iconText,
                                    fontSize = 20.sp,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                                Text(
                                    text = label,
                                    fontSize = 16.sp,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // PAYMENT PROOF Section (only shown for UPI and Cheque)
            val requiresPaymentProof = formData.modeOfPayment.lowercase() in listOf("upi", "check")
            if (requiresPaymentProof) {
                item {
                    Column(
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            fieldPositions["paymentProof"] = coordinates.positionInParent().y
                        }
                    ) {
                        Text(
                            text = "PAYMENT PROOF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF999999),
                            letterSpacing = 0.5.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        val paymentProofError = getFieldError("paymentProof")
                        OutlinedButton(
                            onClick = { showPaymentProofDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .then(
                                    if (paymentProofError != null) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = Color(0xFFD32F2F),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (paymentProofError != null) Color(0xFFD32F2F) else Color(0xFF4285F4)
                            ),
                            border = ButtonDefaults.outlinedButtonBorder.copy(
                                width = if (paymentProofError != null) 2.dp else 1.dp
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                Icons.Default.AttachFile,
                                contentDescription = "Add Payment Proof",
                                tint = if (paymentProofError != null) Color(0xFFD32F2F) else Color(0xFF4285F4),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Add Payment Proof (Image)",
                                fontSize = 16.sp,
                                color = if (paymentProofError != null) Color(0xFFD32F2F) else Color(0xFF4285F4)
                            )
                        }
                        // Show error message for payment proof
                        paymentProofError?.let { errorMsg ->
                            Text(
                                text = errorMsg,
                                color = Color(0xFFD32F2F),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                            )
                        }
                    }
                    
                    // Show selected payment proof info
                    selectedPaymentProofName?.let { name ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    // View payment proof when clicked
                                    selectedPaymentProofUri?.let { uri ->
                                        try {
                                            val mimeType = context.contentResolver.getType(uri) ?: "*/*"
                                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, mimeType)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(viewIntent)
                                        } catch (e: Exception) {
                                            android.util.Log.e("AddExpenseScreen", "Error viewing payment proof: ${e.message}", e)
                                        }
                                    }
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = Color(0xFFE8F5E8)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF4CAF50),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Payment Proof: $name",
                                    fontSize = 14.sp,
                                    color = Color(0xFF2E7D32),
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        selectedPaymentProofUri = null
                                        selectedPaymentProofName = null
                                        expenseViewModel.updateFormField("paymentProofUri", "")
                                    }
                                ) {
                                    Text("Remove", color = Color(0xFFF44336))
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
            
            // ATTACHMENT Section
            item {
                Column(
                    modifier = Modifier.onGloballyPositioned { coordinates ->
                        fieldPositions["attachment"] = coordinates.positionInParent().y
                    }
                ) {
                    Text(
                        text = "ATTACHMENT",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF999999),
                        letterSpacing = 0.5.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    val attachmentError = getFieldError("attachment")
                    OutlinedButton(
                        onClick = { showAttachmentDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .then(
                                if (attachmentError != null) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = Color(0xFFD32F2F),
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                } else {
                                    Modifier
                                }
                            ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (attachmentError != null) Color(0xFFD32F2F) else Color(0xFF4285F4)
                        ),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            width = if (attachmentError != null) 2.dp else 1.dp
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            Icons.Default.AttachFile,
                            contentDescription = "Add Attachment",
                            tint = if (attachmentError != null) Color(0xFFD32F2F) else Color(0xFF4285F4),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Attachment",
                            fontSize = 16.sp,
                            color = if (attachmentError != null) Color(0xFFD32F2F) else Color(0xFF4285F4)
                        )
                    }
                    // Show error message for attachment
                    attachmentError?.let { errorMsg ->
                        Text(
                            text = errorMsg,
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                        )
                    }
                }
                
                // Show selected attachment info
                selectedAttachmentName?.let { name ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                // View attachment when clicked
                                selectedAttachmentUri?.let { uri ->
                                    try {
                                        val mimeType = context.contentResolver.getType(uri) ?: "*/*"
                                        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, mimeType)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(viewIntent)
                                    } catch (e: Exception) {
                                        android.util.Log.e("AddExpenseScreen", "Error viewing attachment: ${e.message}", e)
                                    }
                                }
                            },
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFE8F5E8)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.AccountCircle,
                                contentDescription = null,
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Attachment: $name",
                                fontSize = 14.sp,
                                color = Color(0xFF2E7D32),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    selectedAttachmentUri = null
                                    selectedAttachmentName = null
                                    expenseViewModel.updateFormField("attachmentUri", "")
                                }
                            ) {
                                Text("Remove", color = Color(0xFFF44336))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
            
            // Submit Button
            item {
                Button(
                    onClick = {
                        // Always allow clicking - validation will handle missing fields
                        // Check if budget validation failed
                        if (budgetValidationResult?.isValid == false) {
                            showBudgetExceededDialog = true
                        } else {
                            // Submit expense - validation will scroll to missing fields if any
                            // The validation will set fieldError which triggers auto-scroll
                            expenseViewModel.submitExpense(
                                projectId = project.id ?: "",
                                userId = userId,
                                userName = userName,
                                onSuccess = onExpenseAdded,
                                expenseId = expenseId
                            )
                        }
                    },
                    enabled = !isSubmitting && !isProjectDisabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(bottom = 16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSubmitting || isProjectDisabled) Color(0xFFCCCCCC) else Color(0xFF4285F4),
                        disabledContainerColor = Color(0xFFCCCCCC)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "Submit for Approval",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
    
    // Date Picker Dialog
    if (showDatePicker) {
        DatePickerDialog(
            onDateSelected = { dateString ->
                expenseViewModel.updateFormField("date", dateString)
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
    
    // Attachment Selection Dialog
    if (showAttachmentDialog) {
        AttachmentSelectionDialog(
            onCameraSelected = {
                showAttachmentDialog = false
                // Check camera permission
                when (PackageManager.PERMISSION_GRANTED) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) -> {
                        // Create a temporary URI for the camera to save the image
                        val tempUri = context.contentResolver.insert(
                            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            android.content.ContentValues()
                        )
                        selectedAttachmentUri = tempUri
                        tempUri?.let { cameraLauncher.launch(it) }
                    }
                    else -> {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            },
            onPhotoSelected = {
                showAttachmentDialog = false
                photoPickerLauncher.launch("image/*")
            },
            onPdfSelected = {
                showAttachmentDialog = false
                documentPickerLauncher.launch("application/pdf")
            },
            onDismiss = { showAttachmentDialog = false }
        )
    }
    
    // Payment Proof Selection Dialog (only images)
    if (showPaymentProofDialog) {
        AttachmentSelectionDialog(
            onCameraSelected = {
                showPaymentProofDialog = false
                // Check camera permission
                when (PackageManager.PERMISSION_GRANTED) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) -> {
                        // Create a temporary URI for the camera to save the image
                        val tempUri = context.contentResolver.insert(
                            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            android.content.ContentValues()
                        )
                        selectedPaymentProofUri = tempUri
                        tempUri?.let { paymentProofCameraLauncher.launch(it) }
                    }
                    else -> {
                        paymentProofCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                }
            },
            onPhotoSelected = {
                showPaymentProofDialog = false
                paymentProofPhotoPickerLauncher.launch("image/*")
            },
            onPdfSelected = {
                // PDF not allowed for payment proof, only images
                showPaymentProofDialog = false
            },
            onDismiss = { showPaymentProofDialog = false }
        )
    }
    
    // Budget Exceeded Dialog
    if (showBudgetExceededDialog && budgetValidationResult != null) {
        val result = budgetValidationResult!!
        BudgetExceededDialog(
            budgetValidationResult = result,
            onDismiss = { 
                showBudgetExceededDialog = false
                expenseViewModel.clearBudgetWarning()
            },
            onProceed = {
                showBudgetExceededDialog = false
                project.id?.let {
                    expenseViewModel.submitExpense(
                        projectId = it,
                        userId = userId,
                        userName = userName,
                        onSuccess = onExpenseAdded,
                        budgetExceeded = true, // Mark that budget is exceeded
                        expenseId = expenseId
                    )
                }
            }
        )
    }
}

@Composable
fun ProjectDetailsCard(project: Project) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            TruncatedTextWithPopup(
                text = project.name,
                maxLength = 10,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Business,
                    contentDescription = null,
                    tint = Color(0xFF999999),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Tracura",
                    fontSize = 14.sp,
                    color = Color(0xFF999999)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerDialog(
    onDateSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val calendar = Calendar.getInstance()
    val year = calendar.get(Calendar.YEAR)
    val month = calendar.get(Calendar.MONTH)
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = calendar.timeInMillis
    )
    
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                datePickerState.selectedDateMillis?.let { millis ->
                    val selectedCalendar = Calendar.getInstance()
                    selectedCalendar.timeInMillis = millis
                    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                    onDateSelected(dateFormat.format(selectedCalendar.time))
                }
            }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}



@Composable
fun AttachmentSelectionDialog(
    onCameraSelected: () -> Unit,
    onPhotoSelected: () -> Unit,
    onPdfSelected: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Attachment",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column {
                Text(
                    text = "Choose how you want to add an attachment:",
                    fontSize = 14.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                // Camera Option
                AttachmentOptionItem(
                    icon = Icons.Default.Add,
                    title = "Take Photo",
                    description = "Use camera to capture receipt",
                    onClick = onCameraSelected
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Photo Gallery Option
                AttachmentOptionItem(
                    icon = Icons.Default.AccountCircle,
                    title = "Choose Photo",
                    description = "Select from photo gallery",
                    onClick = onPhotoSelected
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // PDF Option
                AttachmentOptionItem(
                    icon = Icons.Default.Email,
                    title = "Add PDF",
                    description = "Select PDF document",
                    onClick = onPdfSelected
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun AttachmentOptionItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFF8F9FA)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color(0xFF4285F4),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
                Text(
                    text = description,
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }
    }
} 