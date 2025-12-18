package com.deeksha.avr.ui.view.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSignUpScreen(
    onNavigateBack: () -> Unit,
    onSignUpSuccess: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var phoneNumber by remember { mutableStateOf("") }
    var businessName by remember { mutableStateOf("") }
    var businessType by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }

    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    var businessTypeExpanded by remember { mutableStateOf(false) }

    val businessTypeOptions = listOf("Construction", "Interior Design", "Media")

    val authState by authViewModel.authState.collectAsState()
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Show error message if any
    LaunchedEffect(authState.error) {
        authState.error?.let {
            errorMessage = it
        }
    }

    val passwordMismatch = remember(password, confirmPassword) {
        password.isNotBlank() && confirmPassword.isNotBlank() && password != confirmPassword
    }

    val emailInvalid = remember(email) {
        email.isNotBlank() && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    // Form validity for enabling "Create Account"
    val isCreateEnabled = remember(
        name,
        email,
        password,
        confirmPassword,
        businessName,
        businessType
    ) {
        name.isNotBlank() &&
                email.isNotBlank() &&
                password.isNotBlank() &&
                confirmPassword.isNotBlank() &&
                password == confirmPassword &&
                businessName.isNotBlank() &&
                businessType.isNotBlank()
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        sheetState.expand()
    }

    ModalBottomSheet(
        onDismissRequest = onNavigateBack,
        sheetState = sheetState,
        containerColor = Color.White,
        //dragHandle = null
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
            ) {
                // Navigation Bar (pinned)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
                        .offset(y = (-15).dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onNavigateBack) {
                        Text(
                            text = "Cancel",
                            color = Color(0xFF4285F4),
                            fontSize = 22.sp
                        )
                    }
                    Text(
                        text = "Sign Up",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Spacer(modifier = Modifier.width(62.dp)) // Balance the layout
                }

                // Scrollable content below header
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = true)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    // Title
                    Text(
                        text = "Create Account",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Sign up to get started",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(32.dp))

                    // Padding of Form Fields
                    Column(
                        modifier = Modifier.fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Name Field
                        Column {
                            Text(
                                text = "Name",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = {
                                    // Only allow alphabetic characters and spaces
                                    name =
                                        it.filter { char -> char.isLetter() || char.isWhitespace() }
                                },
                                placeholder = {
                                    Text(

                                        text = "Enter your full name",

                                        color = Color(0xFFA0A0A0),

                                        fontWeight = FontWeight.Medium

                                    ) },

                                leadingIcon = {
                                    Icon(Icons.Default.Person, contentDescription = "Name",tint=Color(0xFFA0A0A0))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                        }

                        // Email Field
                        Column {
                            Text(
                                text = "Email Address",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                placeholder = { Text(

                                    text = "your@email.com",

                                    color = Color(0xFFA0A0A0),

                                    fontWeight = FontWeight.Medium

                                ) },
                                leadingIcon = {
                                    Icon(painter = painterResource(id = R.drawable.email), contentDescription = "Email",tint=Color(0xFFA0A0A0),modifier = Modifier.size(24.dp))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(8.dp),
                            isError = emailInvalid,
                                supportingText = if (emailInvalid) {
                                    {
                                        Text(
                                            text = "Email Inavlid",
                                            color = Color(0xFFD32F2F),
                                            fontSize = 12.sp
                                        )
                                    }
                                } else null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                            if (!emailInvalid) {
                                Spacer(modifier = Modifier.height((-16).dp))
                            }
                        }

                        // Password Field
                        Column {
                            Text(
                                text = "Password",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = password,
                                onValueChange = { password = it },
                                placeholder = {Text(

                                    text = "Enter password (min 6 characters)",

                                    color = Color(0xFFA0A0A0),

                                    fontWeight = FontWeight.Medium

                                ) },
                                leadingIcon = {
                                    Icon(painter = painterResource(id = R.drawable.lock), contentDescription = "Password", tint =Color(0xFFA0A0A0),modifier = Modifier.size(24.dp) )
                                },
                                /*trailingIcon = {
                                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                        Icon(
                                            if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                        )
                                    }
                                },*/
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                        }

                        // Confirm Password Field
                        Column {
                            Text(
                                text = "Confirm Password",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = { confirmPassword = it },
                                placeholder = { Text(

                                    text = "Re-enter password",

                                    color = Color(0xFFA0A0A0),

                                    fontWeight = FontWeight.Medium

                                ) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(id = R.drawable.lock1),
                                        contentDescription = "Confirm Password", tint =Color(0xFFA0A0A0),modifier = Modifier.size(24.dp)
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = {
                                        confirmPasswordVisible = !confirmPasswordVisible
                                    }) {
                                        Icon(
                                            if (confirmPasswordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = if (confirmPasswordVisible) "Hide password" else "Show password",tint =Color(0xFFA0A0A0)
                                        )
                                    }
                                },
                                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                isError = passwordMismatch,
                                supportingText = if (passwordMismatch) {
                                    {
                                        Text(
                                            text = "Passwords do not match",
                                            color = Color(0xFFD32F2F),
                                            fontSize = 12.sp
                                        )
                                    }
                                } else null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                           /* if (!passwordMismatch) {
                                Spacer(modifier = Modifier.height((-16).dp))
                            }*/
                        }

                        // Business Name Field
                        Column {
                            Text(
                                text = "Business Name",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = businessName,
                                onValueChange = { businessName = it },
                                placeholder = { Text(

                                    text = "Enter your business name",

                                    color = Color(0xFFA0A0A0),

                                    fontWeight = FontWeight.Medium

                                ) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Business,
                                        contentDescription = "Business Name", tint =Color(0xFFA0A0A0)
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                        }

                        // Business Type Field
                        Column {
                            Text(
                                text = "Business Type",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            ExposedDropdownMenuBox(
                                expanded = businessTypeExpanded,
                                onExpandedChange = { businessTypeExpanded = !businessTypeExpanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = businessType.ifEmpty { "" },
                                    onValueChange = { },
                                    readOnly = true,
                                    placeholder = { Text(

                                        text = "Select business type",

                                        color = Color(0xFFA0A0A0),

                                        fontWeight = FontWeight.Medium

                                    ) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Work,
                                            contentDescription = "Business Type", tint =Color(0xFFA0A0A0)
                                        )
                                    },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = Color(0xFFA0A0A0)
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .menuAnchor(),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    )
                                )
                                ExposedDropdownMenu(
                                    expanded = businessTypeExpanded,
                                    onDismissRequest = { businessTypeExpanded = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    businessTypeOptions.forEachIndexed { index, type ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = type,
                                                    fontSize = 16.sp,
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                )
                                            },
                                            onClick = {
                                                businessType = type
                                                businessTypeExpanded = false
                                            },
                                            modifier = Modifier.height(56.dp)
                                        )
                                        if (index < businessTypeOptions.size - 1) {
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

                        // Phone Number Field (Optional)
                        Column {
                            Text(
                                text = "Phone Number (Optional)",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = {
                                    if (it.length <= 10) {
                                        phoneNumber = it
                                    }
                                },
                                placeholder = { Text(

                                    text = "Enter Phone number",

                                    color = Color(0xFFA0A0A0),

                                    fontWeight = FontWeight.Medium

                                ) },
                                leadingIcon = {
                                    Icon(Icons.Default.Phone, contentDescription = "Phone Number", tint =Color(0xFFA0A0A0))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                        }

                        // Location Field (Optional)
                        Column {
                            Text(
                                text = "Location (Optional)",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            OutlinedTextField(
                                value = location,
                                onValueChange = { location = it },
                                placeholder = { Text(

                                    text = "Enter Location",

                                    color = Color(0xFFA0A0A0),

                                    fontWeight = FontWeight.Medium

                                ) },
                                leadingIcon = {
                                    Icon(painter = painterResource(id = R.drawable.location), contentDescription = "Location", tint =Color(0xFFA0A0A0) ,modifier = Modifier.size(24.dp))
                                },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                )
                            )
                        }

                        // Error Message
                        errorMessage?.let {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 12.sp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Create Account Button
                        Button(
                            onClick = {
                                // Validate form
                                when {
                                    name.isBlank() -> errorMessage = "Please enter your name"
                                    email.isBlank() -> errorMessage = "Please enter your email"
                                    password.length < 6 -> errorMessage =
                                        "Password must be at least 6 characters"

                                    password != confirmPassword -> errorMessage =
                                        "Passwords do not match"

                                    businessName.isBlank() -> errorMessage =
                                        "Please enter your business name"

                                    else -> {
                                        errorMessage = null
                                        authViewModel.signUpWithEmail(
                                            name = name,
                                            email = email,
                                            password = password,
                                            phoneNumber = phoneNumber.takeIf { it.isNotEmpty() },
                                            businessName = businessName,
                                            businessType = businessType.takeIf { it.isNotEmpty() },
                                            location = location.takeIf { it.isNotEmpty() }
                                        ) { success ->
                                            if (success) {
                                                // Navigate back to login screen after successful account creation
                                                // User must login with their credentials to access the app
                                                onNavigateBack()
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                enabled = isCreateEnabled && !authState.isLoading,
                            colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCreateEnabled && !authState.isLoading) Color.Black else Color(
                        0xFFBBBBBB
                    ),
                    disabledContainerColor = Color(0xFFBBBBBB)
                            ),
                shape = RoundedCornerShape(20.dp)
                        ) {
                            if (authState.isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        Icons.Default.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Create Account",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Login Link
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Already have an account? ",
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                            TextButton(onClick = onNavigateBack) {
                                Text(
                                    text = "Login",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

