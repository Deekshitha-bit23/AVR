package com.deeksha.avr.ui.view.auth

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.deeksha.avr.viewmodel.AuthViewModel
import com.deeksha.avr.utils.PermissionUtils
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.deeksha.avr.ui.view.auth.LoginType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtpVerificationScreen(
    phoneNumber: String,
    onVerificationSuccess: () -> Unit,
    onNavigateBack: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    var otpCode by remember { mutableStateOf("") }
    var selectedLoginType by remember { mutableStateOf(LoginType.PHONE_LOGIN) }
    val authState by authViewModel.authState.collectAsState()
    val verificationId by authViewModel.verificationId.collectAsState()
    val otpSent by authViewModel.otpSent.collectAsState()
    val detectedOTP by authViewModel.detectedOTP.collectAsState()
    val isOTPAutoFilled by authViewModel.isOTPAutoFilled.collectAsState()
    val context = LocalContext.current
    var isVerifying by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var resendCountdown by remember { mutableStateOf(60) }
    
    // SMS Permission launcher
    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            android.util.Log.d("OTPScreen", "✅ SMS permissions granted")
        } else {
            android.util.Log.d("OTPScreen", "❌ SMS permissions denied")
        }
    }
    
    // Debug logging and fallback mechanism
    LaunchedEffect(Unit) {
        android.util.Log.d("OTPScreen", "🔍 AuthViewModel instance: ${authViewModel.hashCode()}")
        android.util.Log.d("OTPScreen", "🔍 Initial verification ID: $verificationId")
        android.util.Log.d("OTPScreen", "🔍 Initial OTP sent status: $otpSent")
        
        // Request SMS permissions for OTP auto-fill
        if (!PermissionUtils.hasSMSPermissions(context)) {
            android.util.Log.d("OTPScreen", "🔐 Requesting SMS permissions for OTP auto-fill")
            smsPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.RECEIVE_SMS,
                    Manifest.permission.READ_SMS
                )
            )
        }
        
        // Initialize OTP detection monitoring
        authViewModel.initializeOTPDetection(context)
        
        // Fallback: If no verification ID is available, try to resend OTP
        if (verificationId == null && !otpSent) {
            android.util.Log.d("OTPScreen", "🔄 No verification ID found, triggering OTP resend")
            authViewModel.sendOTP(phoneNumber, context as Activity)
        }
    }
    
    // Auto-fill OTP when detected
    LaunchedEffect(detectedOTP, isOTPAutoFilled) {
        if (detectedOTP != null && isOTPAutoFilled && otpCode.isEmpty()) {
            android.util.Log.d("OTPScreen", "🔑 Auto-filling OTP: $detectedOTP")
            otpCode = detectedOTP!!
            showError = false
            authViewModel.clearError()
        }
    }
    
    // Navigate when authentication is complete AND user data is loaded
    LaunchedEffect(authState.isAuthenticated, authState.user) {
        if (authState.isAuthenticated && authState.user != null) {
            android.util.Log.d("OTPScreen", "✅ Authentication complete, user loaded: ${authState.user?.name} with role: ${authState.user?.role}")
            isVerifying = false
            onVerificationSuccess()
        }
    }
    
    // Handle authentication errors
    LaunchedEffect(authState.error) {
        if (authState.error != null) {
            isVerifying = false
            showError = true
            errorMessage = authState.error ?: "Authentication failed"
        }
    }
    
    // Resend countdown timer
    LaunchedEffect(otpSent) {
        if (otpSent) {
            resendCountdown = 60
            while (resendCountdown > 0) {
                kotlinx.coroutines.delay(1000)
                resendCountdown--
            }
        }
    }
    
    // Clear phone auth state when navigating back
    DisposableEffect(Unit) {
        onDispose {
            authViewModel.clearPhoneAuthState()
        }
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(60.dp))
        
        // Welcome Back Title
        Text(
            text = "Welcome Back",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Black
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        // Login Type Selection Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Admin Login Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .background(
                        color = if (selectedLoginType == LoginType.ADMIN_LOGIN) Color.Black else Color(0xFFE0E0E0),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedLoginType = LoginType.ADMIN_LOGIN },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Admin Login",
                        tint = if (selectedLoginType == LoginType.ADMIN_LOGIN) Color.White else Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Admin Login",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedLoginType == LoginType.ADMIN_LOGIN) Color.White else Color.Black
                    )
                }
            }
            
            // Phone Login Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .background(
                        color = if (selectedLoginType == LoginType.PHONE_LOGIN) Color.Black else Color(0xFFE0E0E0),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { selectedLoginType = LoginType.PHONE_LOGIN },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = "Phone Login",
                        tint = if (selectedLoginType == LoginType.PHONE_LOGIN) Color.White else Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Phone Login",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selectedLoginType == LoginType.PHONE_LOGIN) Color.White else Color.Black
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // Enter Code Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0E0E0)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = "Enter Code",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "Code sent to",
                    fontSize = 14.sp,
                    color = Color(0xFF757575),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                
                Text(
                    text = phoneNumber,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                // Verification Code Label with Counter
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Verification Code",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                    )
                    Text(
                        text = "${otpCode.length}/6",
                        fontSize = 12.sp,
                        color = Color(0xFF757575)
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // OTP Input
                OutlinedTextField(
                    value = otpCode,
                    onValueChange = { 
                        if (it.length <= 6) {
                            otpCode = it
                            showError = false
                            authViewModel.clearError()
                        }
                    },
                    leadingIcon = {
                        Text(
                            text = "#",
                            fontSize = 16.sp,
                            color = Color(0xFF757575)
                        )
                    },
                    placeholder = { Text("Enter 6-digit code", color = Color(0xFF757575)) },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    isError = showError || authState.error != null,
                    enabled = !isVerifying && !authState.isLoading,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = Color(0xFFE0E0E0),
                        unfocusedBorderColor = Color(0xFFE0E0E0)
                    )
                )
            
                // Error message
                if (showError || authState.error != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage.ifEmpty { authState.error ?: "An error occurred" },
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Verify Button
                Button(
                    onClick = {
                        if (otpCode.length == 6) {
                            isVerifying = true
                            showError = false
                            android.util.Log.d("OTPScreen", "🔄 Verifying OTP: $otpCode")
                            authViewModel.verifyOTP(otpCode)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    enabled = otpCode.length == 6 && !isVerifying && !authState.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF9E9E9E)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isVerifying || authState.isLoading) {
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
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Verify",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.White
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Change Phone Number Link
                TextButton(
                    onClick = {
                        authViewModel.clearPhoneAuthState()
                        onNavigateBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Change Phone Number",
                        fontSize = 14.sp,
                        color = Color.Black
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.weight(1f))
    }
} 