package com.deeksha.avr.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.TextStyle
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
    isEditMode: Boolean = false,
    modifier: Modifier = Modifier
) {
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

    // Use ModalBottomSheet; constrain to ~95% height to keep a small peek above
    // Set skipPartiallyExpanded = true so it opens to its max (our 95% constraint)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Expand immediately on launch
    LaunchedEffect(Unit) {
        sheetState.expand()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        //dragHandle = null // Remove drag handle for full screen
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.97f)
        ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    modifier = Modifier.offset(y = (-30).dp),
                    title = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (isEditMode) "Edit Line Item" else "Add Line Item",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    },
                    navigationIcon = {
                        TextButton(onClick = onDismiss) {
                            Text(
                                "Close",
                                color = Color(0xFF007AFF),
                                fontSize = 22.sp,
                                fontWeight= FontWeight.Medium
                            )
                        }
                    },
                    actions = {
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
                                text = if (isEditMode) "Save" else "Add",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Medium,
                                style = TextStyle(
                                    brush = Brush.horizontalGradient(
                                        colors = if (isAddEnabled) {
                                            listOf(
                                                Color(0xFF14E071),
                                                Color(0xFF69E0A0)
                                            )
                                        } else {
                                            listOf(
                                                Color(0xFFBDBDBD),
                                                Color(0xFFBDBDBD)
                                            )
                                        }
                                    )
                                )
                            )

                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White
                    )
                )
            },
            containerColor = Color.White
        ) { paddingValues ->
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(paddingValues)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {

                // Item Type
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Item Type",
                        fontSize = 14.sp,
                        color = Color(0xFF8E8E93),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    ExposedDropdownMenuBox(
                        expanded = expandedItemType,
                        onExpandedChange = { expandedItemType = !expandedItemType },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = itemType.ifEmpty { "" },
                            onValueChange = { },
                            readOnly = true,
                            textStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 18.sp),
                            placeholder = { Text("Select Item Type") },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = Color(0xFF8E8E93)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFC7C7CC)
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = expandedItemType,
                            onDismissRequest = { expandedItemType = false },
                            modifier = Modifier.background(Color.White)
                        ) {
                            // Filter item types based on contractor mode
                            val availableItemTypes = when (contractorMode) {
                                ContractorMode.LABOUR_ONLY -> listOf("Labour")
                                ContractorMode.TURNKEY -> ItemData.itemTypes
                            }

                            availableItemTypes.forEachIndexed { index, type ->
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = type,
                                                color = if (itemType == type) Color(0xFF007AFF) else Color.Black,
                                                fontSize = 17.sp
                                            )
                                            if (itemType == type) {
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
                                        itemType = type
                                        item = ""
                                        spec = if (type == "Labour") "" else spec
                                        expandedItemType = false
                                    },
                                    contentPadding = PaddingValues(
                                        horizontal = 16.dp,
                                        vertical = 12.dp
                                    ),
                                    colors = MenuDefaults.itemColors(
                                        textColor = if (itemType == type) Color(0xFF007AFF) else Color.Black
                                    )
                                )
                                if (index < availableItemTypes.size - 1) {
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

                // Item + Spec stacked to match reference
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Item Dropdown
                    val availableItems = if (itemType.isNotEmpty()) {
                        ItemData.getItemsForType(itemType)
                    } else {
                        emptyList()
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Item",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        ExposedDropdownMenuBox(
                            expanded = expandedItem,
                            onExpandedChange = { expandedItem = !expandedItem },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = item.ifEmpty { "" },
                                onValueChange = { },
                                readOnly = true,
                                textStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 18.sp),
                                placeholder = { Text("Select Item") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = Color(0xFF8E8E93)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(),
                                enabled = itemType.isNotEmpty(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFC7C7CC)
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = expandedItem,
                                onDismissRequest = { expandedItem = false },
                                modifier = Modifier.background(Color.White)
                            ) {
                                availableItems.forEachIndexed { index, itemValue ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = itemValue,
                                                    color = if (item == itemValue) Color(0xFF007AFF) else Color.Black,
                                                    fontSize = 17.sp
                                                )
                                                if (item == itemValue) {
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
                                            item = itemValue
                                            spec = ""
                                            expandedItem = false
                                        },
                                        contentPadding = PaddingValues(
                                            horizontal = 16.dp,
                                            vertical = 12.dp
                                        ),
                                        colors = MenuDefaults.itemColors(
                                            textColor = if (item == itemValue) Color(0xFF007AFF) else Color.Black
                                        )
                                    )
                                    if (index < availableItems.size - 1) {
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

                    // Spec Dropdown - Only show if NOT Labour
                    if (itemType != "Labour") {
                        val availableSpecs = if (itemType.isNotEmpty() && item.isNotEmpty()) {
                            ItemData.getSpecsForItem(itemType, item)
                        } else {
                            emptyList()
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Spec",
                                fontSize = 14.sp,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            ExposedDropdownMenuBox(
                                expanded = expandedSpec,
                                onExpandedChange = { expandedSpec = !expandedSpec },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = spec.ifEmpty { "" },
                                    onValueChange = { },
                                    readOnly = true,
                                    textStyle = TextStyle(fontWeight = FontWeight.Medium, fontSize = 18.sp),
                                    placeholder = { Text("Select Spec") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = Color(0xFF8E8E93)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    enabled = item.isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = Color(0xFF007AFF),
                                        unfocusedBorderColor = Color(0xFFC7C7CC)
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedSpec,
                                    onDismissRequest = { expandedSpec = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    availableSpecs.forEachIndexed { index, specValue ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = specValue,
                                                        color = if (spec == specValue) Color(
                                                            0xFF007AFF
                                                        ) else Color.Black,
                                                        fontSize = 17.sp
                                                    )
                                                    if (spec == specValue) {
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
                                                spec = specValue
                                                expandedSpec = false
                                            },
                                            contentPadding = PaddingValues(
                                                horizontal = 16.dp,
                                                vertical = 12.dp
                                            ),
                                            colors = MenuDefaults.itemColors(
                                                textColor = if (spec == specValue) Color(0xFF007AFF) else Color.Black
                                            )
                                        )
                                        if (index < availableSpecs.size - 1) {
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

                    // Quantity + UOM (Two fields side by side)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Quantity
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "Quantity",
                                fontSize = 14.sp,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = quantity,
                                onValueChange = { newValue ->
                                    quantity = newValue
                                },
                                placeholder = { Text("0") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .onFocusChanged { focusState ->
                                        quantityFocused = focusState.isFocused
                                        // Clear "0" when field is focused so user can type immediately
                                        if (focusState.isFocused && quantity == "0") {
                                            quantity = ""
                                        }
                                    },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.merge(
                                    TextStyle(fontSize = 15.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
                                ),
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFF007AFF),
                                    unfocusedBorderColor = Color(0xFFC7C7CC)
                                )
                            )
                        }

                        // UOM (Unit of Measure)
                        val availableUomOptions = if (itemType.isNotEmpty()) {
                            ItemData.uomOptions(itemType)
                        } else {
                            ItemData.uomOptions("")
                        }

                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "UOM",
                                fontSize = 14.sp,
                                color = Color(0xFF8E8E93),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            ExposedDropdownMenuBox(
                                expanded = expandedUom,
                                onExpandedChange = { expandedUom = !expandedUom },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = uom.ifEmpty { "" },
                                    onValueChange = { },
                                    readOnly = true,
                                    placeholder = { Text("Select UOM") },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = Color(0xFF8E8E93)
                                    )
                                },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                    .height(52.dp)
                                        .menuAnchor(),
                                singleLine = true,
                                textStyle = LocalTextStyle.current.merge(
                                    TextStyle(fontSize = 15.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
                                ),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White,
                                        focusedBorderColor = Color(0xFF007AFF),
                                        unfocusedBorderColor = Color(0xFFC7C7CC)
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = expandedUom,
                                    onDismissRequest = { expandedUom = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    availableUomOptions.forEachIndexed { index, uomValue ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = uomValue,
                                                        color = if (uom == uomValue) Color(
                                                            0xFF007AFF
                                                        ) else Color.Black,
                                                        fontSize = 17.sp
                                                    )
                                                    if (uom == uomValue) {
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
                                                uom = uomValue
                                                expandedUom = false
                                            },
                                            contentPadding = PaddingValues(
                                                horizontal = 16.dp,
                                                vertical = 12.dp
                                            ),
                                            colors = MenuDefaults.itemColors(
                                                textColor = if (uom == uomValue) Color(0xFF007AFF) else Color.Black
                                            )
                                        )
                                        if (index < availableUomOptions.size - 1) {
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

                    // Unit Price
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Unit Price",
                            fontSize = 14.sp,
                            color = Color(0xFF8E8E93),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        OutlinedTextField(
                            value = unitPrice,
                            onValueChange = { newValue ->
                                unitPrice = newValue
                            },
                            placeholder = { Text("0") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .onFocusChanged { focusState ->
                                    unitPriceFocused = focusState.isFocused
                                    // Clear "0" when field is focused so user can type immediately
                                    if (focusState.isFocused && unitPrice == "0") {
                                        unitPrice = ""
                                    }
                                },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                            textStyle = LocalTextStyle.current.merge(
                                TextStyle(fontSize = 15.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
                            ),
                            shape = RoundedCornerShape(24.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = Color(0xFF007AFF),
                                unfocusedBorderColor = Color(0xFFC7C7CC)
                            )
                        )
                    }

                    // Total Section at bottom
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Green.copy(alpha = 0.1f),
                                    Color(0xFF3EB489).copy(alpha = 0.1f) // Mint tone to match checkmark gradient
                                )
                            ),
                            shape = RoundedCornerShape(12.dp)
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
                                style = TextStyle(
                                    //Total color
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF0EE576),
                                            Color(0xFFA6E7CF)
                                        )
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

