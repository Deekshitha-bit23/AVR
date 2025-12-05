package com.deeksha.avr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.LineItem
import com.deeksha.avr.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLineItemModalSheet(
    lineItem: LineItem,
    contractorMode: ContractorMode,
    onDismiss: () -> Unit,
    onAdd: (LineItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    
    // Expand sheet to full height on launch
    LaunchedEffect(Unit) {
        sheetState.expand()
    }
    
    var itemType by remember { mutableStateOf(lineItem.itemType) }
    var item by remember { mutableStateOf(lineItem.item) }
    var spec by remember { mutableStateOf(lineItem.spec) }
    // Initialize with empty string instead of "0" so placeholder shows
    var quantity by remember { mutableStateOf(if (lineItem.quantity > 0) lineItem.quantity.toString() else "") }
    var uom by remember { mutableStateOf(lineItem.uom) }
    // Initialize with empty string instead of "0" so placeholder shows
    var unitPrice by remember { mutableStateOf(if (lineItem.unitPrice > 0) lineItem.unitPrice.toString() else "") }
    
    var expandedItemType by remember { mutableStateOf(false) }
    var expandedItem by remember { mutableStateOf(false) }
    var expandedSpec by remember { mutableStateOf(false) }
    var expandedUom by remember { mutableStateOf(false) }
    
    // Focus states for quantity and unit price
    var quantityFocused by remember { mutableStateOf(false) }
    var unitPriceFocused by remember { mutableStateOf(false) }
    
    // Calculate total
    val total = remember(quantity, unitPrice) {
        val qty = quantity.toDoubleOrNull() ?: 0.0
        val price = unitPrice.toDoubleOrNull() ?: 0.0
        qty * price
    }
    
    // Check if form is valid
    val isAddEnabled = itemType.isNotBlank() && 
                      item.isNotBlank() && 
                      (itemType == "Labour" || spec.isNotBlank()) &&
                      quantity.toDoubleOrNull() ?: 0.0 > 0 &&
                      unitPrice.toDoubleOrNull() ?: 0.0 > 0 &&
                      uom.isNotBlank()
    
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
            // Header with Close, Title, and Add
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color(0xFF007AFF))
                }
                
                Text(
                    text = "Add Line Item",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
                
                TextButton(
                    onClick = {
                        val newLineItem = LineItem(
                            itemType = itemType,
                            item = item,
                            spec = spec,
                            quantity = quantity.toDoubleOrNull() ?: 0.0,
                            unitPrice = unitPrice.toDoubleOrNull() ?: 0.0,
                            uom = uom
                        )
                        onAdd(newLineItem)
                    },
                    enabled = isAddEnabled
                ) {
                    Text(
                        "Add",
                        color = if (isAddEnabled) Color(0xFF007AFF) else Color(0xFFC7C7CC)
                    )
                }
            }
            
            // Two horizontal grey lines (drag handle indicator)
            Divider(color = Color(0xFFE5E5EA), thickness = 1.dp)
            Divider(
                color = Color(0xFFE5E5EA),
                thickness = 1.dp,
                modifier = Modifier.padding(top = 1.dp)
            )
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Item Type
                ExposedDropdownMenuBox(
                    expanded = expandedItemType,
                    onExpandedChange = { expandedItemType = !expandedItemType },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = itemType.ifEmpty { "Select Item Type" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("Item Type") },
                        placeholder = { Text("Select Item Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedItemType) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp),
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
                                    itemType = type
                                    item = ""
                                    spec = if (type == "Labour") "" else spec
                                    expandedItemType = false
                                }
                            )
                        }
                    }
                }
                
                // Item + Spec (Two fields side by side)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Item Dropdown
                    val availableItems = if (itemType.isNotEmpty()) {
                        ItemData.getItemsForType(itemType)
                    } else {
                        emptyList()
                    }
                    
                    ExposedDropdownMenuBox(
                        expanded = expandedItem,
                        onExpandedChange = { expandedItem = !expandedItem },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = item.ifEmpty { "Select Item" },
                            onValueChange = { },
                            readOnly = true,
                            label = { Text("Item") },
                            placeholder = { Text("Select Item") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedItem) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            enabled = itemType.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFC7C7CC)
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expandedItem,
                            onDismissRequest = { expandedItem = false }
                        ) {
                            availableItems.forEach { itemValue ->
                                DropdownMenuItem(
                                    text = { Text(itemValue) },
                                    onClick = {
                                        item = itemValue
                                        spec = ""
                                        expandedItem = false
                                    }
                                )
                            }
                        }
                    }
                    
                    // Spec Dropdown - Only show if NOT Labour
                    if (itemType != "Labour") {
                        val availableSpecs = if (itemType.isNotEmpty() && item.isNotEmpty()) {
                            ItemData.getSpecsForItem(itemType, item)
                        } else {
                            emptyList()
                        }
                        
                        ExposedDropdownMenuBox(
                            expanded = expandedSpec,
                            onExpandedChange = { expandedSpec = !expandedSpec },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = spec.ifEmpty { "Select Spec" },
                                onValueChange = { },
                                readOnly = true,
                                label = { Text("Spec") },
                                placeholder = { Text("Select Spec") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSpec) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                enabled = item.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFC7C7CC)
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = expandedSpec,
                                onDismissRequest = { expandedSpec = false }
                            ) {
                                availableSpecs.forEach { specValue ->
                                    DropdownMenuItem(
                                        text = { Text(specValue) },
                                        onClick = {
                                            spec = specValue
                                            expandedSpec = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                
                // Quantity
                OutlinedTextField(
                    value = quantity,
                    onValueChange = { newValue ->
                        quantity = newValue
                    },
                    label = { Text("Quantity") },
                    placeholder = { Text("0") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            quantityFocused = focusState.isFocused
                            // Clear "0" when field is focused so user can type immediately
                            if (focusState.isFocused && quantity == "0") {
                                quantity = ""
                            }
                        },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
                
                // UOM (Unit of Measure)
                val availableUomOptions = if (itemType.isNotEmpty()) {
                    ItemData.uomOptions(itemType)
                } else {
                    ItemData.uomOptions("")
                }
                
                ExposedDropdownMenuBox(
                    expanded = expandedUom,
                    onExpandedChange = { expandedUom = !expandedUom },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = uom.ifEmpty { "Item Type" },
                        onValueChange = { },
                        readOnly = true,
                        label = { Text("UOM") },
                        placeholder = { Text("Item Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedUom) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF007AFF),
                            unfocusedBorderColor = Color(0xFFC7C7CC)
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedUom,
                        onDismissRequest = { expandedUom = false }
                    ) {
                        availableUomOptions.forEach { uomValue ->
                            DropdownMenuItem(
                                text = { Text(uomValue) },
                                onClick = {
                                    uom = uomValue
                                    expandedUom = false
                                }
                            )
                        }
                    }
                }
                
                // Unit Price
                OutlinedTextField(
                    value = unitPrice,
                    onValueChange = { newValue ->
                        unitPrice = newValue
                    },
                    label = { Text("Unit Price") },
                    placeholder = { Text("0") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { focusState ->
                            unitPriceFocused = focusState.isFocused
                            // Clear "0" when field is focused so user can type immediately
                            if (focusState.isFocused && unitPrice == "0") {
                                unitPrice = ""
                            }
                        },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF007AFF),
                        unfocusedBorderColor = Color(0xFFC7C7CC)
                    )
                )
            }
            
            // Total Section at bottom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .background(
                        Color(0xFFC8E6C9).copy(alpha = 0.3f), // Light green background
                        RoundedCornerShape(12.dp)
                    )
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Yellow sigma symbol (Σ)
                        Text(
                            text = "Σ",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF57F17) // Yellow color
                        )
                        Text(
                            text = "Total",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                    Text(
                        text = FormatUtils.formatCurrencyWithoutDecimals(total),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50) // Vibrant green
                    )
                }
            }
        }
    }
}

