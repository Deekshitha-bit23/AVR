package com.deeksha.avr.ui.view.approver

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.Expense
import com.deeksha.avr.model.ExpenseStatus
import com.deeksha.avr.viewmodel.ApprovalViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.viewmodel.ProjectViewModel
import com.deeksha.avr.utils.FormatUtils
import com.deeksha.avr.utils.ImageUriHelper
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewExpenseScreen(
    expenseId: String,
    onNavigateBack: () -> Unit,
    onNavigateToExpenseChat: (String) -> Unit = {},
    approvalViewModel: ApprovalViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val selectedExpense by approvalViewModel.selectedExpense.collectAsState()
    val isLoading by approvalViewModel.isLoading.collectAsState()
    val error by approvalViewModel.error.collectAsState()
    val isProcessing by approvalViewModel.isProcessing.collectAsState()
    val authState by authViewModel.authState.collectAsState()
    
    var reviewerNote by remember { mutableStateOf("") }
    
    // Track when processing was in progress to detect completion
    var wasProcessing by remember { mutableStateOf(false) }
    
    // Track edited amount for approval/rejection
    var editedAmount by remember { mutableStateOf(0.0) }
    
    // Update edited amount when expense changes
    LaunchedEffect(selectedExpense) {
        selectedExpense?.let { editedAmount = it.amount }
    }
    
    // Load the expense when screen opens
    LaunchedEffect(expenseId) {
        approvalViewModel.fetchExpenseById(expenseId)
    }
    
    // Navigate back automatically after successful approval/rejection
    LaunchedEffect(isProcessing) {
        if (wasProcessing && !isProcessing && error == null) {
            // Processing was ongoing and now completed without error
    
            kotlinx.coroutines.delay(250) // Reduced delay for faster navigation
            onNavigateBack()
        }
        wasProcessing = isProcessing
    }
    
    // No need to load project details separately for approval
    
    // Also add an alternative navigation trigger based on status change
    LaunchedEffect(selectedExpense?.status) {
        selectedExpense?.let { expense ->
            if (expense.status != com.deeksha.avr.model.ExpenseStatus.PENDING) {
        
                kotlinx.coroutines.delay(200) // Reduced delay for faster navigation
                onNavigateBack()
            }
        }
    }


    
    // Calculate budget summary for the department (simplified for approval view)
    val departmentBudget = 30000.0 // Default budget for demonstration
    val departmentSpent = 0.0 // Current spent amount
    val remaining = departmentBudget - departmentSpent
    val afterApproval = remaining - editedAmount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
    ) {
        // Header
        TopAppBar(
            title = {
                Text(
                    text = "Tracura",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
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
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color(0xFF1976D2)
            )
        )

        if (selectedExpense == null) {
            // Show loading or expense not found
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF1976D2)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Loading expense details...",
                            fontSize = 16.sp,
                            color = Color.Gray
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Expense not found",
                            color = Color.Red,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "This expense may have been already processed or removed.",
                            fontSize = 14.sp,
                            color = Color.Gray,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onNavigateBack,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1976D2))
                        ) {
                            Text("Go Back")
                        }
                    }
                }
            }
        } else {
            val scrollState = rememberScrollState()
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Approval Model Heading
                Text(
                    text = "Approval Model",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1976D2),
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                
                // Expense Details Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        ExpenseDetailRow(label = "Department", value = selectedExpense?.department ?: "")
                        ExpenseDetailRow(label = "Subcategory", value = selectedExpense?.category ?: "")
                        
                        // Editable Amount Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Amount",
                                fontSize = 16.sp,
                                color = Color.Gray,
                                modifier = Modifier.weight(1f)
                            )
                            
                            // Amount Input Field
                            OutlinedTextField(
                                value = editedAmount.toString(),
                                onValueChange = { newValue ->
                                    val amount = newValue.toDoubleOrNull() ?: 0.0
                                    editedAmount = amount
                                },
                                modifier = Modifier.width(120.dp),
                                textStyle = androidx.compose.ui.text.TextStyle(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF1976D2),
                                    unfocusedBorderColor = Color.Gray,
                                    focusedLabelColor = Color(0xFF1976D2)
                                ),
                                label = { Text("₹") },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                )
                            )
                        }
                        
                        // Show amount change indicator and reset button
                        if (editedAmount != selectedExpense?.amount) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Original: ₹${selectedExpense?.amount} → New: ₹$editedAmount",
                                    fontSize = 12.sp,
                                    color = Color(0xFF1976D2),
                                    fontWeight = FontWeight.Medium
                                )
                                
                                TextButton(
                                    onClick = { selectedExpense?.let { editedAmount = it.amount } },
                                    colors = ButtonDefaults.textButtonColors(
                                        contentColor = Color(0xFF1976D2)
                                    )
                                ) {
                                    Text(
                                        text = "Reset to Original",
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        
                        // Show validation errors
                        if (editedAmount < 0) {
                            Text(
                                text = "Amount cannot be negative",
                                fontSize = 12.sp,
                                color = Color.Red,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        // Show warning for very high amounts (more than 10x original)
                        if (selectedExpense?.let { editedAmount > it.amount * 10 } == true) {
                            Text(
                                text = "Warning: Amount is significantly higher than original",
                                fontSize = 12.sp,
                                color = Color(0xFFFF9800), // Orange warning color
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        ExpenseDetailRow(
                            label = "Date", 
                            value = selectedExpense?.date?.let { FormatUtils.formatDate(it) } ?: "N/A"
                        )
                        ExpenseDetailRow(
                            label = "Payment Mode",
                            value = when (selectedExpense?.modeOfPayment?.lowercase()) {
                                "cash" -> "By cash"
                                "upi" -> "By UPI"
                                "check" -> "By cheque"
                                else -> selectedExpense?.modeOfPayment?.ifEmpty { "Not specified" } ?: "Not specified"
                            }
                        )
                    }
                }

                // Notes from Submitter Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Create,
                            contentDescription = "Notes",
                            tint = Color.Gray,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Notes from Submitter:",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = selectedExpense?.description?.ifEmpty { "No notes provided" } ?: "No notes provided",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }

                // Payment Proof Card
                val context = LocalContext.current
                val hasPaymentProof = selectedExpense?.paymentProofUrl?.isNotEmpty() == true || selectedExpense?.paymentProofFileName?.isNotEmpty() == true
                var isLoadingPaymentProof by remember { mutableStateOf(false) }
                var paymentProofError by remember { mutableStateOf<String?>(null) }
                
                // Show error toast for payment proof
                LaunchedEffect(paymentProofError) {
                    paymentProofError?.let { error ->
                        android.widget.Toast.makeText(
                            context,
                            "Error: $error",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                        paymentProofError = null
                    }
                }
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (hasPaymentProof && !isLoadingPaymentProof) {
                                Modifier.clickable {
                                    selectedExpense?.paymentProofUrl?.let { url ->
                                        android.util.Log.d("ReviewExpenseScreen", "Opening payment proof - URL: $url")
                                        android.util.Log.d("ReviewExpenseScreen", "File name: ${selectedExpense?.paymentProofFileName}")
                                        
                                        isLoadingPaymentProof = true
                                        
                                        selectedExpense?.paymentProofFileName?.let { fileName ->
                                            android.util.Log.d("ReviewExpenseScreen", "Opening payment proof with fileName: $fileName")
                                            ImageUriHelper.openFirebaseStorageFile(
                                                context = context,
                                                storageUrl = url,
                                                fileName = fileName,
                                                onError = { error ->
                                                    android.util.Log.e("ReviewExpenseScreen", "Error opening payment proof: $error")
                                                    isLoadingPaymentProof = false
                                                    paymentProofError = error
                                                },
                                                onSuccess = {
                                                    android.util.Log.d("ReviewExpenseScreen", "Payment proof opened successfully")
                                                    isLoadingPaymentProof = false
                                                }
                                            )
                                        } ?: run {
                                            // If no fileName, try with URL only
                                            android.util.Log.d("ReviewExpenseScreen", "Opening payment proof without fileName")
                                            ImageUriHelper.openFirebaseStorageFile(
                                                context = context,
                                                storageUrl = url,
                                                onError = { error ->
                                                    android.util.Log.e("ReviewExpenseScreen", "Error opening payment proof: $error")
                                                    isLoadingPaymentProof = false
                                                    paymentProofError = error
                                                },
                                                onSuccess = {
                                                    android.util.Log.d("ReviewExpenseScreen", "Payment proof opened successfully")
                                                    isLoadingPaymentProof = false
                                                }
                                            )
                                        }
                                        
                                        // Reset loading state after a delay (in case onError isn't called)
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                            kotlinx.coroutines.delay(5000) // 5 seconds timeout
                                            if (isLoadingPaymentProof) {
                                                isLoadingPaymentProof = false
                                            }
                                        }
                                    } ?: run {
                                        android.util.Log.e("ReviewExpenseScreen", "No payment proof URL found")
                                        paymentProofError = "No payment proof URL found"
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasPaymentProof) Color(0xFFE3F2FD) else Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.AttachFile,
                                contentDescription = "Payment Proof",
                                tint = if (hasPaymentProof) Color(0xFF1976D2) else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Payment Proof",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (hasPaymentProof) {
                                        selectedExpense?.paymentProofFileName?.ifEmpty { "File attached" } ?: "File attached"
                                    } else {
                                        "No payment proof"
                                    },
                                    fontSize = 14.sp,
                                    color = if (hasPaymentProof) Color(0xFF1976D2) else Color.Gray
                                )
                            }
                        }
                        if (hasPaymentProof) {
                            if (isLoadingPaymentProof) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF1976D2)
                                )
                            } else {
                                Icon(
                                    Icons.Default.KeyboardArrowRight,
                                    contentDescription = "Tap to view",
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Attachment Card
                val hasAttachment = selectedExpense?.attachmentUrl?.isNotEmpty() == true || selectedExpense?.attachmentFileName?.isNotEmpty() == true
                var isLoadingAttachment by remember { mutableStateOf(false) }
                var attachmentError by remember { mutableStateOf<String?>(null) }
                
                // Show error toast
                LaunchedEffect(attachmentError) {
                    attachmentError?.let { error ->
                        android.widget.Toast.makeText(
                            context,
                            "Error: $error",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                        attachmentError = null
                    }
                }
                
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (hasAttachment && !isLoadingAttachment) {
                                Modifier.clickable {
                                    selectedExpense?.attachmentUrl?.let { url ->
                                        android.util.Log.d("ReviewExpenseScreen", "Opening attachment - URL: $url")
                                        android.util.Log.d("ReviewExpenseScreen", "File name: ${selectedExpense?.attachmentFileName}")
                                        
                                        isLoadingAttachment = true
                                        
                                        selectedExpense?.attachmentFileName?.let { fileName ->
                                            android.util.Log.d("ReviewExpenseScreen", "Opening with fileName: $fileName")
                                            ImageUriHelper.openFirebaseStorageFile(
                                                context = context,
                                                storageUrl = url,
                                                fileName = fileName,
                                                onError = { error ->
                                                    android.util.Log.e("ReviewExpenseScreen", "Error opening attachment: $error")
                                                    isLoadingAttachment = false
                                                    attachmentError = error
                                                },
                                                onSuccess = {
                                                    android.util.Log.d("ReviewExpenseScreen", "Attachment opened successfully")
                                                    isLoadingAttachment = false
                                                }
                                            )
                                        } ?: run {
                                            // If no fileName, try with URL only
                                            android.util.Log.d("ReviewExpenseScreen", "Opening without fileName")
                                            ImageUriHelper.openFirebaseStorageFile(
                                                context = context,
                                                storageUrl = url,
                                                onError = { error ->
                                                    android.util.Log.e("ReviewExpenseScreen", "Error opening attachment: $error")
                                                    isLoadingAttachment = false
                                                    attachmentError = error
                                                },
                                                onSuccess = {
                                                    android.util.Log.d("ReviewExpenseScreen", "Attachment opened successfully")
                                                    isLoadingAttachment = false
                                                }
                                            )
                                        }
                                        
                                        // Reset loading state after a delay (in case onError isn't called)
                                        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                                            kotlinx.coroutines.delay(5000) // 5 seconds timeout
                                            if (isLoadingAttachment) {
                                                isLoadingAttachment = false
                                            }
                                        }
                                    } ?: run {
                                        android.util.Log.e("ReviewExpenseScreen", "No attachment URL found")
                                        attachmentError = "No attachment URL found"
                                    }
                                }
                            } else {
                                Modifier
                            }
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasAttachment) Color(0xFFE3F2FD) else Color.White
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Default.AttachFile,
                                contentDescription = "Attachment",
                                tint = if (hasAttachment) Color(0xFF1976D2) else Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Attachment",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Black
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (hasAttachment) {
                                        selectedExpense?.attachmentFileName?.ifEmpty { "File attached" } ?: "File attached"
                                    } else {
                                        "No attachment"
                                    },
                                    fontSize = 14.sp,
                                    color = if (hasAttachment) Color(0xFF1976D2) else Color.Gray
                                )
                            }
                        }
                        if (hasAttachment) {
                            if (isLoadingAttachment) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color(0xFF1976D2)
                                )
                            } else {
                                Icon(
                                    Icons.Default.KeyboardArrowRight,
                                    contentDescription = "Tap to view",
                                    tint = Color(0xFF1976D2),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                // Budget Summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                Icons.Default.Create,
                                contentDescription = "Budget",
                                tint = Color.Gray,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Budget Summary:",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        BudgetSummaryRow("Budget", departmentBudget, Color.Black)
                        BudgetSummaryRow("Spent", departmentSpent, Color.Black)
                        BudgetSummaryRow("Remaining", remaining, Color.Black)
                        BudgetSummaryRow(
                            "After Approval:",
                            afterApproval,
                            if (afterApproval >= 0) Color(0xFF4CAF50) else Color(0xFFE53935)
                        )
                        
                        // Show amount change impact if amount was modified
                        if (editedAmount != selectedExpense?.amount) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider(color = Color.Gray.copy(alpha = 0.3f))
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            val originalAfterApproval = remaining - (selectedExpense?.amount ?: 0.0)
                            val amountDifference = (selectedExpense?.amount ?: 0.0) - editedAmount
                            val budgetImpact = if (amountDifference > 0) "Savings" else "Additional Cost"
                            
                            Text(
                                text = "Amount Change Impact:",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF1976D2)
                            )
                            
                            Spacer(modifier = Modifier.height(4.dp))
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Original After Approval:",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = FormatUtils.formatCurrency(originalAfterApproval),
                                    fontSize = 12.sp,
                                    color = if (originalAfterApproval >= 0) Color(0xFF4CAF50) else Color(0xFFE53935),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Budget Impact:",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                Text(
                                    text = "${if (amountDifference > 0) "+" else ""}${FormatUtils.formatCurrency(kotlin.math.abs(amountDifference))} $budgetImpact",
                                    fontSize = 12.sp,
                                    color = if (amountDifference > 0) Color(0xFF4CAF50) else Color(0xFFE53935),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // Reviewer Note Input with Chat Icon
                OutlinedTextField(
                    value = reviewerNote,
                    onValueChange = { reviewerNote = it },
                    label = { Text("Add Reviewer Note (optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1976D2),
                        unfocusedBorderColor = Color.Gray
                    ),
                    maxLines = 3,
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onNavigateToExpenseChat(expenseId)
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = "Chat with Submitter",
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                )

                // Action Buttons - No gap with text field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val currentUser = authState.user
                            val reviewerName = currentUser?.name?.takeIf { it.isNotEmpty() } ?: "System Approver"
                            
                            // Check if amount was changed
                            if (editedAmount != selectedExpense?.amount) {
                                // Amount was changed, use the new method
                                selectedExpense?.let { expense ->
                                    approvalViewModel.approveExpenseWithAmount(
                                        expense = expense,
                                        newAmount = editedAmount,
                                        reviewerName = reviewerName,
                                        comments = reviewerNote.ifEmpty { "Approved with amount change from ₹${expense.amount} to ₹$editedAmount by $reviewerName" }
                                    )
                                }
                            } else {
                                // No amount change, use the original method
                                selectedExpense?.let { expense ->
                                    approvalViewModel.approveExpense(
                                        expense = expense,
                                        reviewerName = reviewerName,
                                        comments = reviewerNote.ifEmpty { "Approved by $reviewerName" }
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(45.dp), // Slightly taller for better touch
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF2196F3), // Blue color matching design
                            disabledContainerColor = Color.Gray
                        ),
                        enabled = !isProcessing && editedAmount >= 0,
                        shape = RoundedCornerShape(25.dp), // More rounded corners
                        elevation = ButtonDefaults.buttonElevation(0.dp) // No elevation for flat look
                    ) {
                        if (isProcessing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 1.5.dp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Approving...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = if (editedAmount != selectedExpense?.amount) "Approve (₹$editedAmount)" else "Approve",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                    
                    Button(
                        onClick = {
                            val currentUser = authState.user
                            val reviewerName = currentUser?.name?.takeIf { it.isNotEmpty() } ?: "System Reviewer"
                            
                            // Check if amount was changed
                            if (editedAmount != selectedExpense?.amount) {
                                // Amount was changed, use the new method
                                selectedExpense?.let { expense ->
                                    approvalViewModel.rejectExpenseWithAmount(
                                        expense = expense,
                                        newAmount = editedAmount,
                                        reviewerName = reviewerName,
                                        comments = reviewerNote.ifEmpty { "Rejected with amount change from ₹${expense.amount} to ₹$editedAmount by $reviewerName" }
                                    )
                                }
                            } else {
                                // No amount change, use the original method
                                selectedExpense?.let { expense ->
                                    approvalViewModel.rejectExpense(
                                        expense = expense,
                                        reviewerName = reviewerName,
                                        comments = reviewerNote.ifEmpty { "Rejected by $reviewerName" }
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(45.dp), // Slightly taller for better touch
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF5722), // Orange color matching design
                            disabledContainerColor = Color.Gray
                        ),
                        enabled = !isProcessing && editedAmount >= 0,
                        shape = RoundedCornerShape(25.dp), // More rounded corners
                        elevation = ButtonDefaults.buttonElevation(0.dp) // No elevation for flat look
                    ) {
                        if (isProcessing) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color.White,
                                    strokeWidth = 1.5.dp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Rejecting...",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White
                                )
                            }
                        } else {
                            Text(
                                text = if (editedAmount != selectedExpense?.amount) "Reject (₹$editedAmount)" else "Reject",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
                
                // Minimal bottom spacing
                Spacer(modifier = Modifier.height(4.dp))

                // Show error if any
                error?.let {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = Color.Red.copy(alpha = 0.1f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = it,
                            color = Color.Red,
                            modifier = Modifier.padding(16.dp),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                
                // Minimal bottom spacing
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ExpenseDetailRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = Color.Gray,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Black,
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun BudgetSummaryRow(
    label: String,
    amount: Double,
    textColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "• $label",
            fontSize = 14.sp,
            color = Color.Black
        )
        Text(
            text = FormatUtils.formatCurrency(amount),
            fontSize = 14.sp,
            fontWeight = if (label.contains("After")) FontWeight.Bold else FontWeight.Normal,
            color = textColor
        )
    }
} 