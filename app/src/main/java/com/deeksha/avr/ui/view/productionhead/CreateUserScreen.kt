package com.deeksha.avr.ui.view.productionhead

import android.Manifest
import android.content.Intent
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.utils.ContactHelper
import com.deeksha.avr.viewmodel.ProductionHeadViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun CreateUserScreen(
    onNavigateBack: () -> Unit,
    onUserCreated: () -> Unit,
    viewModel: ProductionHeadViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    
    var phoneNumber by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(UserRole.USER) }
    var showRoleDropdown by remember { mutableStateOf(false) }
    var phoneNumberError by remember { mutableStateOf<String?>(null) }
    var isCheckingContacts by remember { mutableStateOf(false) }
    var contactName by remember { mutableStateOf<String?>(null) }
    var contactInfoText by remember { mutableStateOf<String?>(null) }
    
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    
    // Permission state for contacts
    val contactsPermissionState = rememberPermissionState(Manifest.permission.READ_CONTACTS)
    
    // Track if we should open picker after permission is granted
    var shouldOpenPickerAfterPermission by remember { mutableStateOf(false) }
    
    // Contact picker launcher
    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.data?.let { contactUri ->
            val cursor = context.contentResolver.query(
                contactUri,
                arrayOf(
                    ContactsContract.Contacts._ID,
                    ContactsContract.Contacts.DISPLAY_NAME
                ),
                null,
                null,
                null
            )
            
            cursor?.use { c ->
                if (c.moveToFirst()) {
                    val nameIndex = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME)
                    val idIndex = c.getColumnIndex(ContactsContract.Contacts._ID)
                    
                    if (nameIndex >= 0) {
                        val name = c.getString(nameIndex) ?: ""
                        fullName = name
                    }
                    
                    // Get phone number from the contact
                    if (idIndex >= 0) {
                        val contactId = c.getString(idIndex)
                        val phoneCursor = context.contentResolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                            arrayOf(contactId),
                            null
                        )
                        
                        phoneCursor?.use { pc ->
                            if (pc.moveToFirst()) {
                                val phoneIndex = pc.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                                if (phoneIndex >= 0) {
                                    val phone = pc.getString(phoneIndex) ?: ""
                                    // Extract only digits from phone number
                                    val digitsOnly = phone.filter { it.isDigit() }
                                    // Take last 10 digits if longer
                                    phoneNumber = if (digitsOnly.length > 10) {
                                        digitsOnly.takeLast(10)
                                    } else {
                                        digitsOnly
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    
    // Function to open contact picker
    fun openContactPicker() {
        // Request permission first if not granted
        if (contactsPermissionState.status !is PermissionStatus.Granted) {
            shouldOpenPickerAfterPermission = true
            contactsPermissionState.launchPermissionRequest()
        } else {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
        }
    }
    
    // Launch contact picker after permission is granted (if user clicked while permission was denied)
    LaunchedEffect(contactsPermissionState.status) {
        if (contactsPermissionState.status is PermissionStatus.Granted && shouldOpenPickerAfterPermission) {
            val intent = Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI)
            contactPickerLauncher.launch(intent)
            shouldOpenPickerAfterPermission = false
        }
    }
    
    // Handle success message
    LaunchedEffect(successMessage) {
        if (successMessage != null) {
            onUserCreated()
            viewModel.clearSuccessMessage()
        }
    }
    
    // Handle error
    LaunchedEffect(error) {
        if (error != null) {
            // You can show a snackbar here if needed
        }
    }
    
    // Validation functions
    fun validatePhoneNumber(phone: String): String? {
        // Remove non-digits for validation
        val digitsOnly = phone.filter { it.isDigit() }
        
        // Check if empty
        if (digitsOnly.isEmpty()) {
            return null
        }
        
        // Check if more than 10 digits
        if (digitsOnly.length > 10) {
            return "Phone number must be exactly 10 digits"
        }
        
        // Check if all digits are the same
        if (digitsOnly.length >= 2 && digitsOnly.all { it == digitsOnly[0] }) {
            return "Phone number cannot have all same digits"
        }
        
        // Check if exactly 10 digits
        if (digitsOnly.length < 10) {
            return "Phone number must be 10 digits"
        }
        
        return null
    }
    
    // Check contacts when phone number changes
    LaunchedEffect(phoneNumber, contactsPermissionState.status) {
        // Clear previous error and contact info
        phoneNumberError = null
        contactName = null
        contactInfoText = null
        
        // Validate phone number format
        val validationError = validatePhoneNumber(phoneNumber)
        if (validationError != null) {
            phoneNumberError = validationError
            return@LaunchedEffect
        }
        
        // Only check contacts if we have 10 digits
        val digitsOnly = phoneNumber.filter { it.isDigit() }
        if (digitsOnly.length == 10) {
            // Request permission if not granted
            if (contactsPermissionState.status !is PermissionStatus.Granted) {
                contactsPermissionState.launchPermissionRequest()
                delay(300) // Wait a bit for permission dialog
            }
            
            // Check contacts if permission is granted
            if (contactsPermissionState.status is PermissionStatus.Granted) {
                isCheckingContacts = true
                val exists = ContactHelper.isPhoneNumberInContacts(context, digitsOnly)
                if (exists) {
                    val name = ContactHelper.getContactName(context, digitsOnly)
                    contactName = name
                    // Show contact name as informational text (not error)
                    contactInfoText = if (name != null) "Found in contacts: $name" else "Found in contacts"
                } else {
                    contactName = null
                    contactInfoText = null
                }
                isCheckingContacts = false
            }
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Create User",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF4285F4)
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            val digitsOnly = phoneNumber.filter { it.isDigit() }
                            val validationError = validatePhoneNumber(phoneNumber)
                            if (validationError == null && digitsOnly.length == 10 && fullName.isNotEmpty() && phoneNumberError == null) {
                                viewModel.createUser(digitsOnly, fullName, selectedRole)
                            }
                        },
                        enabled = !isLoading && 
                                phoneNumber.filter { it.isDigit() }.length == 10 && 
                                fullName.isNotEmpty() && 
                                phoneNumberError == null
                    ) {
                        Text(
                            text = "Create",
                            color = if (phoneNumber.filter { it.isDigit() }.length == 10 && 
                                    fullName.isNotEmpty() && 
                                    phoneNumberError == null) {
                                Color(0xFF4285F4)
                            } else {
                                Color.Gray
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // Section Header
            Text(
                text = "USER INFORMATION",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Phone Number Field
            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { newValue ->
                    // Only allow digits and limit to 10 digits
                    val digitsOnly = newValue.filter { it.isDigit() }
                    if (digitsOnly.length <= 10) {
                        phoneNumber = digitsOnly
                    }
                },
                label = { Text("Phone Number") },
                leadingIcon = {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = "Phone",
                        tint = Color(0xFF4285F4)
                    )
                },
                trailingIcon = {
                    // Contact picker icon
                    IconButton(
                        onClick = { openContactPicker() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            Icons.Default.PersonAdd,
                            contentDescription = "Pick from contacts",
                            tint = Color(0xFF4285F4),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (phoneNumberError != null || contactInfoText != null) 4.dp else 16.dp),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = if (phoneNumberError != null) Color(0xFFD32F2F) else Color(0xFF4285F4),
                    unfocusedBorderColor = if (phoneNumberError != null) Color(0xFFD32F2F) else Color.Gray.copy(alpha = 0.3f),
                    errorBorderColor = Color(0xFFD32F2F),
                    errorLabelColor = Color(0xFFD32F2F),
                    errorSupportingTextColor = Color(0xFFD32F2F)
                ),
                singleLine = true,
                isError = phoneNumberError != null,
                supportingText = {
                    if (phoneNumberError != null) {
                        Text(
                            text = phoneNumberError!!,
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp
                        )
                    } else if (contactInfoText != null) {
                        Text(
                            text = contactInfoText!!,
                            color = Color(0xFF4285F4),
                            fontSize = 12.sp
                        )
                    }
                }
            )
            
            // Full Name Field
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                leadingIcon = {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Person",
                        tint = Color(0xFF4285F4)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF4285F4),
                    unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
                ),
                singleLine = true
            )
            
            // Role Selection
            Text(
                text = "Role",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            ExposedDropdownMenuBox(
                expanded = showRoleDropdown,
                onExpandedChange = { showRoleDropdown = !showRoleDropdown }
            ) {
                OutlinedTextField(
                    value = when (selectedRole) {
                        UserRole.USER -> "User"
                        UserRole.APPROVER -> "Approver"
                        UserRole.ADMIN -> "Admin"
                        UserRole.PRODUCTION_HEAD -> "Production Head"
                    },
                    onValueChange = { },
                    readOnly = true,
                    label = { Text("Select Role") },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Person,
                            contentDescription = "Role",
                            tint = Color(0xFF4285F4)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            if (showRoleDropdown) Icons.Default.KeyboardArrowUp else Icons.Default.ArrowDropDown,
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
                        unfocusedBorderColor = Color.Gray.copy(alpha = 0.3f)
                    )
                )
                
                ExposedDropdownMenu(
                    expanded = showRoleDropdown,
                    onDismissRequest = { showRoleDropdown = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    RoleOption(
                        role = UserRole.USER,
                        title = "User",
                        description = "Can submit expenses and view project details",
                        isSelected = selectedRole == UserRole.USER,
                        onClick = {
                            selectedRole = UserRole.USER
                            showRoleDropdown = false
                        }
                    )
                    
                    RoleOption(
                        role = UserRole.APPROVER,
                        title = "Approver",
                        description = "Can approve/reject expenses and manage budgets",
                        isSelected = selectedRole == UserRole.APPROVER,
                        onClick = {
                            selectedRole = UserRole.APPROVER
                            showRoleDropdown = false
                        }
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Role Permissions Section
            Text(
                text = "ROLE PERMISSIONS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            
            // Role Permissions Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Blue circular icon with white person silhouette
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                Color(0xFF4285F4),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Role Icon",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    
                    Spacer(modifier = Modifier.width(16.dp))
                    
                    // Role information
                    Column {
                        Text(
                            text = when (selectedRole) {
                                UserRole.USER -> "User"
                                UserRole.APPROVER -> "Approver"
                                UserRole.ADMIN -> "Admin"
                                UserRole.PRODUCTION_HEAD -> "Production Head"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        Text(
                            text = when (selectedRole) {
                                UserRole.USER -> "Can submit expenses and view project details"
                                UserRole.APPROVER -> "Can approve/reject expenses and manage budgets"
                                UserRole.ADMIN -> "Full system access and user management"
                                UserRole.PRODUCTION_HEAD -> "Can manage projects and oversee operations"
                            },
                            fontSize = 14.sp,
                            color = Color.Gray,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
            
            // Error Message
            error?.let { errorMessage ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = "Error",
                            tint = Color(0xFFD32F2F),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            color = Color(0xFFD32F2F),
                            fontSize = 14.sp
                        )
                    }
                }
            }
            
            // Loading Indicator
            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF4285F4),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RoleOption(
    role: UserRole,
    title: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Black
                )
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        onClick = onClick,
        leadingIcon = {
            Icon(
                Icons.Default.Person,
                contentDescription = title,
                tint = if (isSelected) Color(0xFF4285F4) else Color.Gray
            )
        },
        modifier = Modifier.background(
            if (isSelected) Color(0xFFE3F2FD) else Color.Transparent
        )
    )
} 