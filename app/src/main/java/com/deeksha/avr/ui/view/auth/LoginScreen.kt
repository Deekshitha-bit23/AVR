package com.deeksha.avr.ui.view.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.navigation.Screen
import kotlinx.coroutines.delay
import com.deeksha.avr.R

enum class LoginType {
    ADMIN_LOGIN,
    PHONE_LOGIN
}

@Composable
fun LoginScreen(
    onNavigateToOtp: (String) -> Unit,
    onSkipForDevelopment: () -> Unit,
    onNavigateToRole: (com.deeksha.avr.model.UserRole) -> Unit = {},
    onNavigateToSignUp: () -> Unit = {},
    authViewModel: AuthViewModel = hiltViewModel()
) {
    var selectedLoginType by remember { mutableStateOf(LoginType.PHONE_LOGIN) }
    var phoneNumber by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    
    val context = LocalContext.current
    val authState by authViewModel.authState.collectAsState()
    val otpSent by authViewModel.otpSent.collectAsState()
    val isAccessRestricted by authViewModel.isAccessRestricted.collectAsState()
    val currentUser by authViewModel.currentUser.collectAsState()
    val IosStyleFamily = FontFamily(
        Font(R.font.inter_extralight, FontWeight.Light),
        Font(R.font.inter_bold, FontWeight.Bold) // Use Bold file for iOS SemiBold/Bold look
    )
    
    // Development skip now uses phone number lookup
    
    // Navigate to OTP screen when OTP is sent
    LaunchedEffect(otpSent) {
        if (otpSent) {
            android.util.Log.d("LoginScreen", "🔍 OTP sent, navigating to verification screen")
            android.util.Log.d("LoginScreen", "🔍 AuthViewModel instance: ${authViewModel.hashCode()}")
            android.util.Log.d("LoginScreen", "🔍 AuthViewModel instance: ${currentUser}")
            onNavigateToOtp("+91$phoneNumber")
        }
    }
    
    // Handle access restriction navigation
    LaunchedEffect(isAccessRestricted) {
        if (isAccessRestricted) {
            android.util.Log.d("LoginScreen", "🚫 Access restricted, navigating to access restricted screen")
            authViewModel.clearAccessRestriction() // Clear the state to prevent re-triggering
            // Handle access restriction in navigation
        }
    }

    LaunchedEffect(currentUser) {
        currentUser?.let {
            authViewModel.saveDeviceInfoAfterLogin(context)
        }
    }
    
    // Development skip now uses direct navigation callback
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5)),
            //.padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Handle authenticated user navigation via callback
        LaunchedEffect(authState.isAuthenticated, authState.user) {
            if (authState.isAuthenticated && authState.user != null) {
                val user = authState.user!!
                android.util.Log.d("LoginScreen", "🎯 Authenticated user detected - User: ${user.name}, Phone: ${user.phone}, Role: ${user.role}")
                
                // Add a small delay to ensure authentication state is fully synchronized
                delay(200)
                
                // Navigate based on user role via callback
                val role = user.role
                android.util.Log.d("LoginScreen", "🎯 Processing role navigation for role: $role")
                onNavigateToRole(role)
            }
        }
        
//        if (authState.isAuthenticated && authState.user == null) {
//            Card(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .padding(top = 16.dp, bottom = 8.dp),
//                colors = CardDefaults.cardColors(
//                    containerColor = Color(0xFFFFF3E0)  // Light orange warning background
//                ),
//                shape = RoundedCornerShape(12.dp)
//            ) {
//                Column(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(16.dp)
//                ) {
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.SpaceBetween,
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Text(
//                            text = "⚠️ Existing Session",
//                            fontSize = 14.sp,
//                            fontWeight = FontWeight.Bold,
//                            color = Color(0xFFE65100)
//                        )
//                        Text(
//                            text = "Click LOGOUT to test different roles",
//                            fontSize = 10.sp,
//                            color = Color(0xFF757575)
//                        )
//                    }
//                    Spacer(modifier = Modifier.height(4.dp))
//                    Text(
//                        text = "${authState.user?.name} • ${authState.user?.role}",
//                        fontSize = 13.sp,
//                        fontWeight = FontWeight.Medium,
//                        color = Color.Black
//                    )
//                    Text(
//                        text = "Phone: ${authState.user?.phone}",
//                        fontSize = 12.sp,
//                        color = Color.Gray
//                    )
//
//                    Spacer(modifier = Modifier.height(12.dp))
//
//                    Row(
//                        modifier = Modifier.fillMaxWidth(),
//                        horizontalArrangement = Arrangement.spacedBy(8.dp)
//                    ) {
//                        // Continue button - navigates with cached role
//                        Button(
//                            onClick = {
//                                android.util.Log.d("LoginScreen", "➡️ Continuing with cached session: ${authState.user?.name} (${authState.user?.role})")
//                                android.util.Log.d("LoginScreen", "⚠️ NOTE: Use LOGOUT to login as a different user!")
//                                when (authState.user?.role) {
//                                    com.deeksha.avr.model.UserRole.USER -> onNavigateToRole(com.deeksha.avr.model.UserRole.USER)
//                                    com.deeksha.avr.model.UserRole.APPROVER -> onNavigateToRole(com.deeksha.avr.model.UserRole.APPROVER)
//                                    com.deeksha.avr.model.UserRole.PRODUCTION_HEAD -> onNavigateToRole(com.deeksha.avr.model.UserRole.PRODUCTION_HEAD)
//                                    com.deeksha.avr.model.UserRole.ADMIN -> onNavigateToRole(com.deeksha.avr.model.UserRole.ADMIN)
//                                    else -> {}
//                                }
//                            },
//                            colors = ButtonDefaults.buttonColors(
//                                containerColor = Color(0xFF4285F4)
//                            ),
//                            modifier = Modifier.weight(1f)
//                        ) {
//                            Text("CONTINUE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
//                        }
//
//                        // Logout button
//                        OutlinedButton(
//                            onClick = {
//                                android.util.Log.d("LoginScreen", "🔄 Logging out cached session")
//                                android.util.Log.d("LoginScreen", "💡 After logout, you can login as any role")
//                                authViewModel.logout()
//                            },
//                            colors = ButtonDefaults.outlinedButtonColors(
//                                contentColor = Color(0xFFD32F2F)
//                            ),
//                            modifier = Modifier.weight(1f)
//                        ) {
//                            Text("LOGOUT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
//                        }
//                    }
//                }
//            }
//        }
        
        Spacer(modifier = Modifier.height(120.dp))
        
        // Welcome Message
        Text(
            text = "Welcome Back",
            fontFamily = IosStyleFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            color = Color.Black
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Login Type Selection Tabs
        Row(
            modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Admin Login Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(70.dp)
                    .background(
                        color = if (selectedLoginType == LoginType.ADMIN_LOGIN) Color.Black else Color(0xFFE0E0E0),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedLoginType = LoginType.ADMIN_LOGIN },
                contentAlignment = Alignment.Center
            ) {
                Column(

                    horizontalAlignment = Alignment.CenterHorizontally,

                    verticalArrangement = Arrangement.Center,

                    modifier = Modifier

                        .fillMaxWidth() // Added this to ensure centering works across the screen

                        .padding(horizontal = 12.dp)

                ){
                    Icon(
                        painter = painterResource(id = R.drawable.person),
                        contentDescription = "Admin Login",
                        tint = if (selectedLoginType == LoginType.ADMIN_LOGIN) Color.White else Color.Black,
                        modifier = Modifier.size(25.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Admin Login",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedLoginType == LoginType.ADMIN_LOGIN) Color.White else Color.Black
                    )
                }
            }
            
            // Phone Login Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(70.dp)
                    .background(
                        color = if (selectedLoginType == LoginType.PHONE_LOGIN) Color.Black else Color(0xFFE0E0E0),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedLoginType = LoginType.PHONE_LOGIN },
                contentAlignment = Alignment.Center
            ) {
                Column(

                    horizontalAlignment = Alignment.CenterHorizontally,

                    verticalArrangement = Arrangement.Center,

                    modifier = Modifier

                        .fillMaxWidth() // Added this to ensure centering works across the screen

                        .padding(horizontal = 12.dp)

                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.phone),
                        contentDescription = "Phone Login",
                        tint = if (selectedLoginType == LoginType.PHONE_LOGIN) Color.White else Color.Black,
                        modifier = Modifier.size(25.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Phone Login",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedLoginType == LoginType.PHONE_LOGIN) Color.White else Color.Black
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(60.dp))
        
        // Login Card
        Card(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(36.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0E0E0)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(30.dp)
            ) {
                if (selectedLoginType == LoginType.ADMIN_LOGIN) {
                    // Admin Login Section
                    Text(
                        text = "Administrator Access",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )
                    
                    Text(
                        text = "Enter your admin credentials to continue",
                        fontSize = 18.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp)
                    )
                    
                    // Email Field
                    Column(modifier = Modifier.padding(bottom = 16.dp)) {
                        Text(
                            text = "Email Address",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        OutlinedTextField(
                            value = email,
                            onValueChange = { 
                                email = it
                                authViewModel.clearError()
                            },
                            placeholder = { Text(

                                text = "your@email.com",

                                color = Color(0xFFA0A0A0),

                                fontWeight = FontWeight.Medium

                            ) },
                            leadingIcon = {
                                Icon(painter = painterResource(id = R.drawable.email), contentDescription = "Email",tint=Color(0xFFA0A0A0),modifier = Modifier.size(24.dp))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            enabled = !authState.isLoading,
                            isError = authState.error != null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                    }
                    
                    // Password Field
                    Column(modifier = Modifier.padding(bottom = 8.dp)) {
                        Text(
                            text = "Password",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { 
                                password = it
                                authViewModel.clearError()
                            },
                            placeholder = { Text(

                                text = "Enter your password",

                                color = Color(0xFFA0A0A0),

                                fontWeight = FontWeight.Medium

                            ) },
                            leadingIcon = {
                                Icon(painter = painterResource(id = R.drawable.lock), contentDescription = "Password", tint =Color(0xFFA0A0A0),modifier = Modifier.size(24.dp) )
                            },
                            trailingIcon = {
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(
                                        if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            enabled = !authState.isLoading,
                            isError = authState.error != null,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            )
                        )
                    }
                    
                    // Error message
                    if (authState.error != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = authState.error!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Sign In Button
                    Button(
                        onClick = {
                            if (email.isBlank() || password.isBlank()) {
                                authViewModel.setError("Please enter email and password")
                            } else {
                                authViewModel.signInWithEmail(email, password) { success ->
                                    if (success) {
                                        // Navigation handled by LaunchedEffect
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = email.isNotBlank() && password.isNotBlank() && !authState.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (email.isNotBlank() && password.isNotBlank() && !authState.isLoading) Color.Black else Color.Gray
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (authState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White
                            )
                        } else {
                            Row(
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
                                    text = "Sign In",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Create Account Link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Don't have an account?",
                            fontSize = 18.sp,
                            color = Color.Gray
                        )
                        TextButton(onClick = onNavigateToSignUp) {
                            Text(
                                text = "Create Account",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }
                } else {
                    // Phone Login Section
                    Column(
                        modifier = Modifier.fillMaxWidth(), // Ensures the column takes the full width to allow centering
                        horizontalAlignment = Alignment.CenterHorizontally // Aligns children in the center horizontally
                    ) {
                        Text(
                            text = "Phone Verification",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )

                        Text(
                            text = "We'll send a verification code to your phone",
                            fontSize = 18.sp,
                            color = Color(0xFF757575),
                            textAlign = TextAlign.Center, // Optional: centers the text lines inside the text box itself
                            modifier = Modifier.padding(bottom = 24.dp)
                        )
                    }
                    
                    // Phone Number Label
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .padding(bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, // Pushes elements to opposite ends
                        verticalAlignment = Alignment.Bottom // Aligns the text baselines or bottoms
                    ) {
                        Text(
                            text = "Phone Number",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )

                        Text(
                            text = "${phoneNumber.length}/10",
                            fontSize = 12.sp,
                            color = Color(0xFF757575)
                        )
                    }

                    // Phone Number Input with Counter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Country Code Selector
                            //Color(0xFFE0E0E0)
                            Box(
                                modifier = Modifier
                                    .background(Color(0xFFDBDCDC), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 16.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "🇮🇳",
                                        fontSize = 16.sp
                                    )
                                    Text(
                                        text = "+91",
                                        fontSize = 16.sp,
                                        color = Color.Black,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                            
                            // Phone Number Input
                            OutlinedTextField(
                                value = phoneNumber,
                                onValueChange = { 
                                    if (it.length <= 10) {
                                        phoneNumber = it
                                        authViewModel.clearError()
                                    }
                                },
                                placeholder = { Text("10-digit number", color = Color(0xFF757575)) },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                enabled = !authState.isLoading,
                                isError = authState.error != null,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White,
                                    focusedBorderColor = Color(0xFFE0E0E0),
                                    unfocusedBorderColor = Color(0xFFE0E0E0)
                                )
                            )
                        }
                    }
                    
                    // Character Counter
                    /*Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = "${phoneNumber.length}/10",
                            fontSize = 12.sp,
                            color = Color(0xFF757575),
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    */
                    // Error message
                    if (authState.error != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = authState.error!!,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    
                    // Send Code Button
                    Button(
                        onClick = {
                            if (phoneNumber.length == 10) {
                                val fullPhoneNumber = "+91$phoneNumber"
                                authViewModel.sendOTP(fullPhoneNumber, context as android.app.Activity)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        enabled = phoneNumber.length == 10 && !authState.isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (phoneNumber.length == 10 && !authState.isLoading) Color.Black else Color.Gray
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (authState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White
                            )
                        } else {
                            Row(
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
                                    text = "Send Code",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
    }
}

// Preview function removed due to KAPT processing issues with hiltViewModel() default parameter
// @Preview(showBackground = true)
// @Composable
// fun LoginScreenPreview() {
//     MaterialTheme {
//         LoginScreen(
//             onNavigateToOtp = {},
//             onSkipForDevelopment = {},
//             onNavigateToRole = {},
//             onNavigateToSignUp = {}
//         )
//     }
// } 