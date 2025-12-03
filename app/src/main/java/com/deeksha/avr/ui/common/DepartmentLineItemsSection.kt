package com.deeksha.avr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.LineItem
import com.deeksha.avr.utils.FormatUtils

// Data structure for items based on JSON
object ItemData {
    val rawMaterialItems = mapOf(
        "Steel" to listOf(
            "Fe500 • 6 mm",
            "Fe500 • 8 mm",
            "Fe500 • 10 mm",
            "Fe500 • 12 mm",
            "Fe500 • 16 mm",
            "Fe500 • 20 mm"
        ),
        "Cement" to listOf(
            "OPC 43",
            "OPC 53",
            "PPC"
        ),
        "Sand" to listOf(
            "M-Sand • Zone I",
            "M-Sand • Zone II",
            "River Sand (Coarse)",
            "River Sand (Fine)"
        )
    )
    
    val labourItems = mapOf(
        "Men" to listOf(
            "Unskilled",
            "Semi-skilled",
            "Skilled",
            "Mason",
            "Helper"
        ),
        "Women" to listOf(
            "Unskilled",
            "Semi-skilled",
            "Skilled",
            "Mason",
            "Helper"
        )
    )
    
    val machinesItems = mapOf(
        "JCB" to listOf(
            "Per-day hire",
            "Per-hour hire"
        ),
        "Tractor / Trolley" to listOf(
            "Per-trip",
            "Per-day"
        ),
        "Concrete Mixer" to listOf(
            "Per-day hire"
        ),
        "Vibrator" to listOf(
            "Per-day hire"
        )
    )
    
    val itemTypes = listOf("Raw material", "Labour", "Machines & eq")
    
    // Common construction Unit of Measure (UOM) options
    val uomOptions = listOf(
        "KG",
        "Ton",
        "Litre",
        "m³",
        "m²",
        "m",
        "Day",
        "Hour",
        "Piece",
        "Bag",
        "ft³",
        "ft²",
        "ft",
        "Trip",
        "Per-day hire",
        "Per-hour hire"
    )
    
    fun getItemsForType(itemType: String): List<String> {
        return when (itemType) {
            "Raw material" -> rawMaterialItems.keys.toList()
            "Labour" -> labourItems.keys.toList()
            "Machines & eq" -> machinesItems.keys.toList()
            else -> emptyList()
        }
    }
    
    fun getSpecsForItem(itemType: String, item: String): List<String> {
        return when (itemType) {
            "Raw material" -> rawMaterialItems[item] ?: emptyList()
            "Labour" -> labourItems[item] ?: emptyList()
            "Machines & eq" -> machinesItems[item] ?: emptyList()
            else -> emptyList()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DepartmentLineItemsSection(
    contractorMode: ContractorMode,
    onContractorModeChange: (ContractorMode) -> Unit,
    lineItems: List<LineItem>,
    onLineItemsChange: (List<LineItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Contractor Mode Section
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF2F2F7)),
            shape = RoundedCornerShape(12.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Contractor Mode",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Labour-Only Option
                    ContractorModeCard(
                        title = "Labour-Only",
                        isSelected = contractorMode == ContractorMode.LABOUR_ONLY,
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
                        modifier = Modifier.weight(1f)
                    )
                    
                    // Turnkey Option
                    ContractorModeCard(
                        title = "Turnkey",
                        isSelected = contractorMode == ContractorMode.TURNKEY,
                        onClick = { onContractorModeChange(ContractorMode.TURNKEY) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        
        // Line Items Section
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Line Items (sum must equal Department Budget)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
            
            // Line Items List
            lineItems.forEachIndexed { index, lineItem ->
                LineItemRow(
                    lineItem = lineItem,
                    contractorMode = contractorMode,
                    onLineItemChange = { updatedItem ->
                        val updatedList = lineItems.toMutableList()
                        updatedList[index] = updatedItem
                        onLineItemsChange(updatedList)
                    },
                    onDelete = {
                        val updatedList = lineItems.toMutableList()
                        updatedList.removeAt(index)
                        onLineItemsChange(updatedList)
                    }
                )
            }
            
            // Add Row Button
            Button(
                onClick = {
                    val newItem = LineItem()
                    onLineItemsChange(lineItems + newItem)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF007AFF),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add row")
            }
            
            // Total Budget Display
            if (lineItems.isNotEmpty()) {
                val totalBudget = lineItems.sumOf { it.total }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = FormatUtils.formatCurrencyWithoutDecimals(totalBudget),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContractorModeCard(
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
            containerColor = if (isSelected) Color(0xFFE3F2FD) else Color.White
        ),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 2.dp else 0.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = if (isSelected) Color(0xFF007AFF) else Color(0xFF8E8E93)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LineItemRow(
    lineItem: LineItem,
    contractorMode: ContractorMode,
    onLineItemChange: (LineItem) -> Unit,
    onDelete: () -> Unit
) {
    var expandedItemType by remember { mutableStateOf(false) }
    var expandedItem by remember { mutableStateOf(false) }
    var expandedSpec by remember { mutableStateOf(false) }
    var expandedUom by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Item Type and Item + Spec Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Item Type Dropdown
                ExposedDropdownMenuBox(
                    expanded = expandedItemType,
                    onExpandedChange = { expandedItemType = !expandedItemType },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = lineItem.itemType.ifEmpty { "Item Type" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Item Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedItemType) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(8.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007AFF),
                            unfocusedBorderColor = Color(0xFFC7C7CC)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedItemType,
                        onDismissRequest = { expandedItemType = false }
                    ) {
                        // Filter item types based on contractor mode
                        val availableItemTypes = when (contractorMode) {
                            ContractorMode.LABOUR_ONLY -> listOf("Labour")
                            ContractorMode.TURNKEY -> ItemData.itemTypes
                        }
                        
                        availableItemTypes.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type) },
                                onClick = {
                                    // Clear spec when switching item types, especially when selecting Labour
                                    onLineItemChange(
                                        lineItem.copy(
                                            itemType = type,
                                            item = "",
                                            spec = if (type == "Labour") "" else lineItem.spec
                                        )
                                    )
                                    expandedItemType = false
                                }
                            )
                        }
                    }
                }
                
                // Item Dropdown
                val availableItems = if (lineItem.itemType.isNotEmpty()) {
                    ItemData.getItemsForType(lineItem.itemType)
                } else {
                    emptyList()
                }
                
                ExposedDropdownMenuBox(
                    expanded = expandedItem,
                    onExpandedChange = { expandedItem = !expandedItem },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = lineItem.item.ifEmpty { "Item" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Item") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedItem) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(8.dp),
                        enabled = lineItem.itemType.isNotEmpty(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007AFF),
                            unfocusedBorderColor = Color(0xFFC7C7CC)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedItem,
                        onDismissRequest = { expandedItem = false }
                    ) {
                        availableItems.forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                onClick = {
                                    onLineItemChange(
                                        lineItem.copy(
                                            item = item,
                                            spec = ""
                                        )
                                    )
                                    expandedItem = false
                                }
                            )
                        }
                    }
                }
            }
            
            // Spec Dropdown - Only show if NOT Labour
            if (lineItem.itemType != "Labour") {
                val availableSpecs = if (lineItem.itemType.isNotEmpty() && lineItem.item.isNotEmpty()) {
                    ItemData.getSpecsForItem(lineItem.itemType, lineItem.item)
                } else {
                    emptyList()
                }
                
                ExposedDropdownMenuBox(
                    expanded = expandedSpec,
                    onExpandedChange = { expandedSpec = !expandedSpec },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = lineItem.spec.ifEmpty { "Spec" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Spec") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSpec) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(8.dp),
                        enabled = lineItem.item.isNotEmpty(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007AFF),
                            unfocusedBorderColor = Color(0xFFC7C7CC)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedSpec,
                        onDismissRequest = { expandedSpec = false }
                    ) {
                        availableSpecs.forEach { spec ->
                            DropdownMenuItem(
                                text = { Text(spec) },
                                onClick = {
                                    onLineItemChange(lineItem.copy(spec = spec))
                                    expandedSpec = false
                                }
                            )
                        }
                    }
                }
            }
            
            // UOM Dropdown
            ExposedDropdownMenuBox(
                expanded = expandedUom,
                onExpandedChange = { expandedUom = !expandedUom },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = lineItem.uom.ifEmpty { "UOM" },
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Unit of Measure") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedUom) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                ExposedDropdownMenu(
                    expanded = expandedUom,
                    onDismissRequest = { expandedUom = false }
                ) {
                    ItemData.uomOptions.forEach { uom ->
                        DropdownMenuItem(
                            text = { Text(uom) },
                            onClick = {
                                onLineItemChange(lineItem.copy(uom = uom))
                                expandedUom = false
                            }
                        )
                    }
                }
            }
            
            // Quantity, Unit Price, Total, and Delete Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Quantity (or Members for Labour)
                OutlinedTextField(
                    value = if (lineItem.quantity > 0) lineItem.quantity.toString() else "",
                    onValueChange = { value ->
                        val qty = value.toDoubleOrNull() ?: 0.0
                        onLineItemChange(lineItem.copy(quantity = qty))
                    },
                    label = { Text(if (lineItem.itemType == "Labour") "Members" else "Quantity") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // Unit Price (or UOM + Price for Labour)
                OutlinedTextField(
                    value = if (lineItem.unitPrice > 0) lineItem.unitPrice.toString() else "",
                    onValueChange = { value ->
                        val price = value.toDoubleOrNull() ?: 0.0
                        onLineItemChange(lineItem.copy(unitPrice = price))
                    },
                    label = { 
                        Text(
                            if (lineItem.itemType == "Labour") {
                                if (lineItem.uom.isNotEmpty()) {
                                    "${lineItem.uom} Price"
                                } else {
                                    "UOM Price"
                                }
                            } else {
                                "Unit Price"
                            }
                        )
                    },
                    prefix = { Text("₹") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // Total
                Text(
                    text = FormatUtils.formatCurrencyWithoutDecimals(lineItem.total),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.weight(1f)
                )
                
                // Delete Button
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

