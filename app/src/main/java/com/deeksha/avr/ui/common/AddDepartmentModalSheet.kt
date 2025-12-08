package com.deeksha.avr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.LineItem
import com.deeksha.avr.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDepartmentModalSheet(
    phaseName: String,
    departmentName: String,
    onDepartmentNameChange: (String) -> Unit,
    contractorMode: ContractorMode,
    onContractorModeChange: (ContractorMode) -> Unit,
    lineItems: List<LineItem>,
    onLineItemsChange: (List<LineItem>) -> Unit,
    isDuplicateDepartmentName: Boolean,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    isEditMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    // Expand sheet to full height on launch
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
    
    var showAddLineItemSheet by remember { mutableStateOf(false) }
    var editingLineItemIndex by remember { mutableStateOf<Int?>(null) }
    
    val isCreateEnabled = departmentName.isNotBlank() && !isDuplicateDepartmentName
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFFF5F5F5), // Light grey background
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
            modifier = modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Header with Cancel, Title, and Create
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
                
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    // Vertical blue line on the left
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(24.dp)
                                .background(Color(0xFF007AFF), RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = if (isEditMode) "Edit Department" else "Add Department",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    
                    // Subtitle with calendar icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = Color(0xFF8E8E93),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "to $phaseName",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93)
                        )
                    }
                }
                
                TextButton(
                    onClick = onCreate,
                    enabled = isCreateEnabled
                ) {
                    Text(
                        if (isEditMode) "Save" else "Create",
                        color = if (isCreateEnabled) Color(0xFF007AFF) else Color(0xFFC7C7CC)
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
                // Department Name Section (Light Blue Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFE3F2FD).copy(alpha = 0.5f) // Light blue tint
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Building/Grid icon
                            Icon(
                                imageVector = Icons.Default.Business,
                                contentDescription = null,
                                tint = Color(0xFF007AFF),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Department Name",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        
                        OutlinedTextField(
                            value = departmentName,
                            onValueChange = onDepartmentNameChange,
                            placeholder = { Text("Enter department name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            isError = isDuplicateDepartmentName,
                            supportingText = if (isDuplicateDepartmentName) {
                                { Text("Department name must be unique", color = Color(0xFFD32F2F), fontSize = 11.sp) }
                            } else null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFBBDEFB),
                                errorBorderColor = Color(0xFFD32F2F),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
                
                // Contractor Mode Section (Light Purple Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFF3E5F5).copy(alpha = 0.5f) // Light purple tint
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Two people icon (using Person icon)
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF9C27B0),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Contractor Mode",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Labour-Only Button
                            Button(
                                onClick = {
                                    // When switching to LABOUR_ONLY, filter out non-Labour items
                                    val filteredItems = if (contractorMode != ContractorMode.LABOUR_ONLY) {
                                        lineItems.filter { it.itemType == "Labour" }
                                    } else {
                                        lineItems
                                    }
                                    onLineItemsChange(filteredItems)
                                    onContractorModeChange(ContractorMode.LABOUR_ONLY)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (contractorMode == ContractorMode.LABOUR_ONLY) Color.Black else Color.White,
                                    contentColor = if (contractorMode == ContractorMode.LABOUR_ONLY) Color.White else Color.Black
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "Labour-Only",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            
                            // Turnkey Button
                            Button(
                                onClick = { onContractorModeChange(ContractorMode.TURNKEY) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (contractorMode == ContractorMode.TURNKEY) Color.Black else Color.White,
                                    contentColor = if (contractorMode == ContractorMode.TURNKEY) Color.White else Color.Black
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    "Turnkey",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
                
                // Line Items Section (Light Yellow Card)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFF9C4).copy(alpha = 0.5f) // Light yellow tint
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // List icon
                                Icon(
                                    imageVector = Icons.Default.List,
                                    contentDescription = null,
                                    tint = Color(0xFFF57F17),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Line Items",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                            
                            // Info icon with "sum equals budget" text
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF8E8E93),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "sum equals budget",
                                    fontSize = 12.sp,
                                    color = Color(0xFF8E8E93)
                                )
                            }
                        }
                        
                        // Existing Line Items
                        lineItems.forEachIndexed { index, lineItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            editingLineItemIndex = index
                                            showAddLineItemSheet = true
                                        }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = Color(0xFF8E8E93),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Line Item",
                                        fontSize = 14.sp,
                                        color = Color.Black
                                    )
                                }
                                
                                // Green pill with amount
                                Box(
                                    modifier = Modifier
                                        .background(
                                            Color(0xFF4CAF50).copy(alpha = 0.1f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = FormatUtils.formatCurrencyWithoutDecimals(lineItem.total),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF4CAF50)
                                    )
                                }
                            }
                        }
                        
                        // Add Line Item Button (Orange)
                        Button(
                            onClick = {
                                editingLineItemIndex = null
                                showAddLineItemSheet = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFF9800).copy(alpha = 0.1f), // Light orange background
                                contentColor = Color(0xFFFF9800) // Orange text
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Add Line Item",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        
                        // Total Section
                        if (lineItems.isNotEmpty()) {
                            Divider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = Color(0xFFE5E5EA)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    // Sigma symbol (Σ)
                                    Text(
                                        text = "Σ",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                    Text(
                                        text = "Total",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatCurrencyWithoutDecimals(lineItems.sumOf { it.total }),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    
    // Add Line Item Sheet
    if (showAddLineItemSheet) {
        AddLineItemModalSheet(
            lineItem = editingLineItemIndex?.let { lineItems.getOrNull(it) } ?: LineItem(),
            contractorMode = contractorMode,
            onDismiss = {
                showAddLineItemSheet = false
                editingLineItemIndex = null
            },
            onAdd = { newLineItem ->
                val updatedList = lineItems.toMutableList()
                if (editingLineItemIndex != null && editingLineItemIndex!! < updatedList.size) {
                    updatedList[editingLineItemIndex!!] = newLineItem
                } else {
                    updatedList.add(newLineItem)
                }
                onLineItemsChange(updatedList)
                showAddLineItemSheet = false
                editingLineItemIndex = null
            },
            isEditMode = editingLineItemIndex != null
        )
    }
}

