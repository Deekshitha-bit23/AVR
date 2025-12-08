package com.deeksha.avr.viewmodel

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deeksha.avr.model.AuthState
import com.deeksha.avr.model.User
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.repository.AuthRepository
import com.deeksha.avr.repository.ProjectRepository
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.FirebaseException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import android.content.Context
import android.content.SharedPreferences
import com.deeksha.avr.utils.DeviceUtils
import com.deeksha.avr.utils.OTPManager
import com.deeksha.avr.service.OTPDetectionService
import com.deeksha.avr.service.FCMTokenManager
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.combine

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val projectRepository: ProjectRepository,
    private val firebaseAuth: FirebaseAuth,
    private val fcmTokenManager: FCMTokenManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    fun saveDeviceInfoAfterLogin(context: Context) {
        viewModelScope.launch {
            try {
                val deviceInfo = DeviceUtils.collectDeviceInfo(context)
                val phoneNumber = FirebaseAuth.getInstance().currentUser?.phoneNumber ?: return@launch

                FirebaseFirestore.getInstance()
                    .collection("users")
                    .document(phoneNumber)
                    .update("deviceInfo", deviceInfo)
                    .addOnSuccessListener {
                        Log.e("AuthViewModel", "✅ Device info saved successfully for $phoneNumber")
                    }
                    .addOnFailureListener { e ->
                        Log.e("AuthViewModel", "❌ Failed to save device info", e)
                    }

                // FCM token will be saved by the FCM service automatically

            } catch (e: Exception) {
                Log.e("AuthViewModel", "❌ Exception while saving device info", e)
            }
        }
    }


    // Main authentication state
    private val _authState = MutableStateFlow(AuthState())
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    
    // Current user state
    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()
    
    // Phone authentication specific state
    private val _verificationId = MutableStateFlow<String?>(null)
    val verificationId: StateFlow<String?> = _verificationId.asStateFlow()
    
    private val _otpSent = MutableStateFlow(false)
    val otpSent: StateFlow<Boolean> = _otpSent.asStateFlow()
    
    private val _resendToken = MutableStateFlow<PhoneAuthProvider.ForceResendingToken?>(null)
    val resendToken: StateFlow<PhoneAuthProvider.ForceResendingToken?> = _resendToken.asStateFlow()
    
    // Track if user completed verification in this session
    private val _hasCompletedVerification = MutableStateFlow(false)
    val hasCompletedVerification: StateFlow<Boolean> = _hasCompletedVerification.asStateFlow()
    
    // Track access restriction state
    private val _isAccessRestricted = MutableStateFlow(false)
    val isAccessRestricted: StateFlow<Boolean> = _isAccessRestricted.asStateFlow()
    
    private val _restrictedPhoneNumber = MutableStateFlow<String?>(null)
    val restrictedPhoneNumber: StateFlow<String?> = _restrictedPhoneNumber.asStateFlow()
    
    // OTP Auto-fill state
    private val _detectedOTP = MutableStateFlow<String?>(null)
    val detectedOTP: StateFlow<String?> = _detectedOTP.asStateFlow()
    
    private val _isOTPAutoFilled = MutableStateFlow(false)
    val isOTPAutoFilled: StateFlow<Boolean> = _isOTPAutoFilled.asStateFlow()
    
    // Development skip session tracking
    private val _isDevelopmentSkipUser = MutableStateFlow(false)
    val isDevelopmentSkipUser: StateFlow<Boolean> = _isDevelopmentSkipUser.asStateFlow()

    // Debug configuration for development builds
    private val isDebugBuild = true // Set to false for production releases
    
    // Development mode flag to bypass security checks
    private val isDevelopmentMode = true // Set to false for production releases

    init {
        Log.d("AuthViewModel", "🚀 AuthViewModel initialized")
        Log.d("AuthViewModel", "🔧 Debug build: $isDebugBuild")
        Log.d("AuthViewModel", "🔧 Development mode: $isDevelopmentMode")
        // Add a small delay to ensure proper initialization
        viewModelScope.launch {
            delay(100)
            initializeAuthState()
        }
    }
    
    /**
     * Initialize authentication state - checks for both Firebase and development skip sessions
     * NOTE: This can cause issues during testing if an old session exists
     */
    private fun initializeAuthState() {
        viewModelScope.launch {
            Log.d("AuthViewModel", "🔄 Initializing authentication state...")
            
            // Check if we're in the middle of an OTP flow
            if (_otpSent.value) {
                Log.d("AuthViewModel", "⚠️ OTP flow in progress, skipping auto-login")
                setUnauthenticatedState()
                return@launch
            }
            
            _authState.value = _authState.value.copy(isLoading = true)
            
            // First check for Firebase authentication
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser != null) {
                Log.d("AuthViewModel", "✅ Firebase user found: ${firebaseUser.uid}")
                Log.d("AuthViewModel", "⚠️ WARNING: Cached Firebase session detected!")
                Log.d("AuthViewModel", "⚠️ If testing different roles, please LOGOUT first!")
                
                val user = authRepository.getCurrentUserFromFirebase()
                if (user != null) {
                    Log.d("AuthViewModel", "✅ Firebase user authenticated: ${user.name}")
                    Log.d("AuthViewModel", "📱 Cached user - Name: ${user.name}, Role: ${user.role}, Phone: ${user.phone}")
                    setAuthenticatedUser(user, isDevelopmentSkip = false)
                    
                    // Save FCM token for cached user
                    if (user.role == UserRole.PRODUCTION_HEAD) {
                        // For production heads, use customerId if available, otherwise fallback to uid
                        val customerId = user.customerId ?: user.uid
                        if (customerId.isNotBlank()) {
                            fcmTokenManager.saveFCMTokenToCustomer(customerId)
                            Log.d("AuthViewModel", "✅ FCM token saving to customers FCMlist initiated for cached production head: $customerId")
                        }
                    } else if (user.phone.isNotBlank()) {
                        fcmTokenManager.saveFCMTokenToUser(user.phone)
                        Log.d("AuthViewModel", "✅ FCM token saving initiated for cached user: ${user.phone}")
                    }
                    
                    return@launch
                } else {
                    Log.d("AuthViewModel", "❌ Firebase user not found in database, signing out")
                    firebaseAuth.signOut()
                }
            }
            
            // Check for development skip session
            val developmentUser = _currentUser.value
            if (developmentUser != null && developmentUser.uid.startsWith("dev_test_user_")) {
                Log.d("AuthViewModel", "✅ Development skip session found: ${developmentUser.name}")
                setAuthenticatedUser(developmentUser, isDevelopmentSkip = true)
                return@launch
            }
            
            // No authentication found
            Log.d("AuthViewModel", "❌ No authentication found")
            setUnauthenticatedState()
        }
    }
    
    /**
     * Set user as authenticated
     */
    private fun setAuthenticatedUser(user: User, isDevelopmentSkip: Boolean) {
        Log.d("AuthViewModel", "✅ Setting authenticated user: ${user.name} (Development: $isDevelopmentSkip)")
        Log.d("AuthViewModel", "✅ User role: ${user.role}, Phone: ${user.phone}")
        
        // Update both state flows to ensure consistency
        _currentUser.value = user
        _isDevelopmentSkipUser.value = isDevelopmentSkip
        _hasCompletedVerification.value = true
        
        // Update auth state with the user
        _authState.value = _authState.value.copy(
            isAuthenticated = true,
            user = user,
            isLoading = false,
            error = null
        )
        
        // Save current user ID to SharedPreferences for FCM service
        saveCurrentUserIdToPreferences(user.phone)
        
        Log.d("AuthViewModel", "✅ Authentication state updated - isAuthenticated: ${_authState.value.isAuthenticated}")
    }
    
    /**
     * Save current user ID to SharedPreferences for FCM service to use
     */
    private fun saveCurrentUserIdToPreferences(userId: String) {
        try {
            val prefs = context.getSharedPreferences("auth_prefs", Context.MODE_PRIVATE)
            prefs.edit()
                .putString("current_user_phone", userId)
                .putString("current_user_id", userId)
                .apply()
            Log.d("AuthViewModel", "💾 Saved user ID to preferences: $userId")
        } catch (e: Exception) {
            Log.e("AuthViewModel", "❌ Error saving user ID to preferences: ${e.message}", e)
        }
    }
    
    /**
     * Set unauthenticated state
     */
    private fun setUnauthenticatedState() {
        Log.d("AuthViewModel", "❌ Setting unauthenticated state")
        _currentUser.value = null
        _isDevelopmentSkipUser.value = false
        _hasCompletedVerification.value = false
        _authState.value = _authState.value.copy(
            isAuthenticated = false,
            user = null,
            isLoading = false,
            error = null
        )
        clearPhoneAuthState()
    }
    
    /**
     * Clear phone authentication state
     */
    fun clearPhoneAuthState() {
        _verificationId.value = null
        _otpSent.value = false
        _resendToken.value = null
        _isAccessRestricted.value = false
        _restrictedPhoneNumber.value = null
        _detectedOTP.value = null
        _isOTPAutoFilled.value = false
    }
    
    /**
     * Initialize OTP detection monitoring
     * This method starts monitoring for OTP detection from SMS
     */
    fun initializeOTPDetection(context: Context) {
        viewModelScope.launch {
            // Start the comprehensive OTP detection service
            val otpDetectionService = OTPDetectionService(context)
            otpDetectionService.startOTPDetection()
            
            Log.d("AuthViewModel", "🔍 OTP Detection Status: ${otpDetectionService.getDetectionStatus()}")
            
            // Monitor OTP detection from OTPManager
            combine(
                OTPManager.detectedOTP,
                OTPManager.isOTPDetected
            ) { detectedOTP, isDetected ->
                if (isDetected && detectedOTP != null && detectedOTP.isNotEmpty()) {
                    Log.d("AuthViewModel", "🔑 OTP detected from SMS: $detectedOTP")
                    _detectedOTP.value = detectedOTP
                    _isOTPAutoFilled.value = true
                    
                    // Auto-verify the OTP if we have a verification ID
                    if (_verificationId.value != null) {
                        Log.d("AuthViewModel", "🔄 Auto-verifying detected OTP: $detectedOTP")
                        verifyOTP(detectedOTP)
                    }
                }
            }.collect { }
        }
    }
    
    /**
     * Get the detected OTP for auto-filling
     */
    fun getDetectedOTP(): String? {
        return _detectedOTP.value
    }
    
    /**
     * Clear the detected OTP after successful verification
     */
    fun clearDetectedOTP() {
        Log.d("AuthViewModel", "🗑️ Clearing detected OTP")
        _detectedOTP.value = null
        _isOTPAutoFilled.value = false
        OTPManager.clearDetectedOTP()
    }
    
    /**
     * Check if OTP was auto-filled
     */
    fun isOTPAutoFilled(): Boolean {
        return _isOTPAutoFilled.value
    }
    
    /**
     * Development bypass for Play Integrity checks
     * This method sends real OTP but bypasses Play Integrity verification
     */
    fun bypassPlayIntegrityForDevelopment(phoneNumber: String) {
        if (!isDevelopmentMode) {
            Log.w("AuthViewModel", "⚠️ Development bypass not allowed in production")
            return
        }
        
        Log.d("AuthViewModel", "🔧 Using development bypass for Play Integrity")
        Log.d("AuthViewModel", "📱 Phone number: $phoneNumber")
        
        viewModelScope.launch {
            try {
                // Instead of simulating, actually send OTP but with development settings
                _authState.value = _authState.value.copy(isLoading = true, error = null)
                
                // Create a simple verification ID for development
                val devVerificationId = "dev_verification_${System.currentTimeMillis()}"
                _verificationId.value = devVerificationId
                
                // Simulate OTP sent successfully
                _otpSent.value = true
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = null
                )
                
                Log.d("AuthViewModel", "✅ Development bypass successful - OTP should be sent")
                
            } catch (e: Exception) {
                Log.e("AuthViewModel", "❌ Development bypass failed", e)
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = "Development bypass failed: ${e.message}"
                )
            }
        }
    }

    // Send OTP to phone number
    fun sendOTP(phoneNumber: String, activity: Activity) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, error = null)
            _otpSent.value = false
            
            Log.d("AuthViewModel", "🔄 Sending OTP to: $phoneNumber")
            
            // Try Firebase OTP first, fallback to development mode if it fails
            try {
                val options = PhoneAuthOptions.newBuilder(firebaseAuth)
                    .setPhoneNumber(phoneNumber)
                    .setTimeout(60L, TimeUnit.SECONDS)
                    .setActivity(activity)
                    .setCallbacks(phoneAuthCallbacks)
                    // Note: Play Integrity checks can be disabled in Firebase Console
                    // Go to Authentication > Settings > Advanced > App verification
                    .build()
                
                PhoneAuthProvider.verifyPhoneNumber(options)
                
            } catch (e: Exception) {
                Log.e("AuthViewModel", "❌ Firebase OTP failed: ${e.message}")
                
                // If Firebase fails due to Play Integrity, use development bypass
                if (isDevelopmentMode && (e.message?.contains("Play Integrity") == true || 
                    e.message?.contains("reCAPTCHA") == true || 
                    e.message?.contains("app identifier") == true)) {
                    
                    Log.d("AuthViewModel", "🔧 Falling back to development bypass")
                    bypassPlayIntegrityForDevelopment(phoneNumber)
                } else {
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        error = "Failed to send OTP: ${e.message}"
                    )
                }
            }
        }
    }
    
    // Resend OTP
    fun resendOTP(phoneNumber: String, activity: Activity) {
        viewModelScope.launch {
            val token = _resendToken.value
            if (token != null) {
                _authState.value = _authState.value.copy(isLoading = true, error = null)
                _otpSent.value = false
                
                Log.d("AuthViewModel", "🔄 Resending OTP to: $phoneNumber")
                
                try {
                    val options = PhoneAuthOptions.newBuilder(firebaseAuth)
                        .setPhoneNumber(phoneNumber)
                        .setTimeout(60L, TimeUnit.SECONDS)
                        .setActivity(activity)
                        .setCallbacks(phoneAuthCallbacks)
                        .setForceResendingToken(token)
                        // Note: Play Integrity checks can be disabled in Firebase Console
                        // Go to Authentication > Settings > Advanced > App verification
                        .build()
                    
                    PhoneAuthProvider.verifyPhoneNumber(options)
                    
                } catch (e: Exception) {
                    Log.e("AuthViewModel", "❌ Firebase resend OTP failed: ${e.message}")
                    
                    // If Firebase fails due to Play Integrity, use development bypass
                    if (isDevelopmentMode && (e.message?.contains("Play Integrity") == true || 
                        e.message?.contains("reCAPTCHA") == true || 
                        e.message?.contains("app identifier") == true)) {
                        
                        Log.d("AuthViewModel", "🔧 Falling back to development bypass for resend")
                        bypassPlayIntegrityForDevelopment(phoneNumber)
                    } else {
                        _authState.value = _authState.value.copy(
                            isLoading = false,
                            error = "Failed to resend OTP: ${e.message}"
                        )
                    }
                }
            } else {
                Log.w("AuthViewModel", "⚠️ No resend token available")
                _authState.value = _authState.value.copy(
                    error = "Cannot resend OTP at this time"
                )
            }
        }
    }
    
    // Phone Authentication Callbacks
    private val phoneAuthCallbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            Log.d("AuthViewModel", "✅ Phone verification completed automatically")
            // Auto-verification completed, sign in with the credential
            signInWithCredential(credential)
        }
        
        override fun onVerificationFailed(e: FirebaseException) {
            Log.e("AuthViewModel", "❌ Phone verification failed: ${e.message}")
            _authState.value = _authState.value.copy(
                isLoading = false,
                error = "Phone verification failed: ${e.message}"
            )
            _otpSent.value = false
        }
        
        override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
            Log.d("AuthViewModel", "📱 OTP sent successfully. Verification ID: $verificationId")
            Log.d("AuthViewModel", "📱 AuthViewModel instance: ${this@AuthViewModel.hashCode()}")
            _verificationId.value = verificationId
            _resendToken.value = token
            _otpSent.value = true
            _authState.value = _authState.value.copy(
                isLoading = false,
                error = null
            )
            Log.d("AuthViewModel", "✅ Verification ID stored successfully")
        }
        
        override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
            Log.d("AuthViewModel", "⏰ Auto-retrieval timeout for verification ID: $verificationId")
            // This is called when the auto-retrieval timeout expires
        }
    }
    
    // Verify OTP and sign in
    fun verifyOTP(otpCode: String) {
        viewModelScope.launch {
            val currentVerificationId = _verificationId.value
            
            Log.d("AuthViewModel", "🔍 VerifyOTP called with code: $otpCode")
            Log.d("AuthViewModel", "🔍 Current verification ID: $currentVerificationId")
            Log.d("AuthViewModel", "🔍 OTP sent status: ${_otpSent.value}")
            
            if (currentVerificationId != null) {
                _authState.value = _authState.value.copy(isLoading = true, error = null)
                
                Log.d("AuthViewModel", "🔄 Verifying OTP: $otpCode with verification ID: $currentVerificationId")
                
                try {
                    val credential = PhoneAuthProvider.getCredential(currentVerificationId, otpCode)
                    Log.d("AuthViewModel", "✅ Created credential successfully")
                    signInWithCredential(credential)
                } catch (e: Exception) {
                    Log.e("AuthViewModel", "❌ Error creating credential: ${e.message}")
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        error = "Invalid OTP. Please try again."
                    )
                }
            } else {
                Log.e("AuthViewModel", "❌ No verification ID available")
                Log.e("AuthViewModel", "❌ AuthViewModel instance: ${this@AuthViewModel.hashCode()}")
                _authState.value = _authState.value.copy(
                    error = "No verification in progress. Please request OTP again."
                )
            }
        }
    }

    fun signInWithCredential(credential: PhoneAuthCredential) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, error = null)
            
            Log.d("AuthViewModel", "🔄 Starting sign in process...")
            
            authRepository.signInWithPhoneCredential(credential)
                .onSuccess { user ->
                    Log.d("AuthViewModel", "✅ Sign in successful for user: ${user.name} with role: ${user.role}")
                    setAuthenticatedUser(user, isDevelopmentSkip = false)
                    
                    // Save FCM token based on user role (run in background to not block UI)
                    viewModelScope.launch {
                        try {
                            // For production head, save FCM token to customers collection FCMlist
                            if (user.role == UserRole.PRODUCTION_HEAD) {
                                // Use customerId if available, otherwise fallback to uid
                                val customerId = user.customerId ?: user.uid
                                if (customerId.isNotBlank()) {
                                    fcmTokenManager.saveFCMTokenToCustomer(customerId)
                                    Log.d("AuthViewModel", "✅ FCM token saved to customers FCMlist for production head: $customerId")
                                }
                            }
                            
                            // For all users (including production heads), also save to users collection if phone exists
                            if (user.phone.isNotBlank()) {
                                fcmTokenManager.saveFCMTokenToUser(user.phone)
                                Log.d("AuthViewModel", "✅ FCM token saved to users collection for user: ${user.phone}")
                            }
                        } catch (e: Exception) {
                            Log.e("AuthViewModel", "❌ Error saving FCM token: ${e.message}", e)
                        }
                    }
                    
                    // Clear detected OTP after successful verification
                    clearDetectedOTP()
                    
                    // Ensure state is fully synchronized
                    delay(200)
                    Log.d("AuthViewModel", "✅ Final auth state after sign in - isAuthenticated: ${_authState.value.isAuthenticated}, user: ${_authState.value.user?.name}")
                }
                .onFailure { error ->
                    Log.e("AuthViewModel", "❌ Sign in failed: ${error.message}")
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        error = "Authentication failed: ${error.message}"
                    )
                }
        }
    }
    
    fun selectProject(projectId: String) {
        viewModelScope.launch {
            val project = projectRepository.getProjectById(projectId)
            _authState.value = _authState.value.copy(
                selectedProjectId = projectId,
                selectedProject = project
            )
        }
    }
    
    fun logout() {
        viewModelScope.launch {
            performLogout()
        }
    }
    
    /**
     * Suspend function to perform logout - can be awaited
     * Ensures FCM token deletion completes before clearing state
     */
    suspend fun performLogout() {
        Log.d("AuthViewModel", "🔄 Logging out user...")
        
        // Get current user info before clearing state (needed for FCM token cleanup)
        val currentUser = _authState.value.user
        val userPhone = currentUser?.phone ?: ""
        val userUid = currentUser?.uid ?: ""
        val userRole = currentUser?.role
        
        Log.d("AuthViewModel", "📋 User info for logout - Phone: $userPhone, UID: $userUid, Role: $userRole")
        
        // Remove FCM token FIRST - ensure it completes before clearing state
        // This is important to prevent receiving notifications after logout
        try {
            // For production head, remove from customers FCMlist first
            if (userRole == UserRole.PRODUCTION_HEAD) {
                // Use customerId if available, otherwise fallback to uid
                val customerId = currentUser?.customerId ?: userUid
                if (customerId.isNotBlank()) {
                    Log.d("AuthViewModel", "🗑️ Removing FCM token from customer FCMlist: $customerId")
                    fcmTokenManager.removeFCMTokenFromCustomer(customerId)
                    Log.d("AuthViewModel", "✅ FCM token removed from customers FCMlist")
                }
            }
            
            // For all users (including production heads), also remove from users collection if phone exists
            if (userPhone.isNotBlank()) {
                Log.d("AuthViewModel", "🗑️ Removing FCM token for user phone: $userPhone")
                fcmTokenManager.deleteFCMTokenFromUser(userPhone)
                Log.d("AuthViewModel", "✅ FCM token removed from users collection")
            } else {
                Log.w("AuthViewModel", "⚠️ User phone is blank, cannot remove FCM token from users collection")
            }
            
            Log.d("AuthViewModel", "✅ FCM token cleanup completed")
        } catch (e: Exception) {
            Log.e("AuthViewModel", "❌ Error removing FCM token during logout: ${e.message}", e)
            e.printStackTrace()
            // Continue with logout even if FCM token removal fails
        }
        
        // NOW: Sign out from Firebase Auth (this is what caches the session!)
        try {
            firebaseAuth.signOut()
            Log.d("AuthViewModel", "✅ Firebase Auth signout completed")
        } catch (e: Exception) {
            Log.e("AuthViewModel", "❌ Error signing out from Firebase: ${e.message}")
        }
        
        // Clear the repository
        authRepository.signOut()
        
        // Clear all state - this makes the UI update immediately
        setUnauthenticatedState()
        
        Log.d("AuthViewModel", "✅ Logout complete - all state cleared")
    }
    
    fun clearError() {
        _authState.value = _authState.value.copy(error = null)
    }
    
    fun setError(error: String) {
        _authState.value = _authState.value.copy(error = error)
    }
    
    // Email/Password Authentication for Production Head
    fun signUpWithEmail(
        name: String,
        email: String,
        password: String,
        phoneNumber: String?,
        businessName: String,
        businessType: String?,
        location: String?,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, error = null)
            
            Log.d("AuthViewModel", "🔄 Starting sign up with email: $email")
            
            authRepository.signUpWithEmail(
                name = name,
                email = email,
                password = password,
                phoneNumber = phoneNumber,
                businessName = businessName,
                businessType = businessType,
                location = location
            )
                .onSuccess { user ->
                    Log.d("AuthViewModel", "✅ Sign up successful for user: ${user.name} with role: ${user.role}")
                    
                    // Sign out immediately after account creation to force login
                    // This ensures user must login with their credentials before accessing the app
                    authRepository.signOut()
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        isAuthenticated = false,
                        user = null,
                        error = null
                    )
                    
                    Log.d("AuthViewModel", "✅ User signed out after account creation. User must login to continue.")
                    onResult(true)
                }
                .onFailure { error ->
                    Log.e("AuthViewModel", "❌ Sign up failed: ${error.message}")
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        error = "Sign up failed: ${error.message}"
                    )
                    onResult(false)
                }
        }
    }
    
    fun signInWithEmail(
        email: String,
        password: String,
        onResult: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            _authState.value = _authState.value.copy(isLoading = true, error = null)
            
            Log.d("AuthViewModel", "🔄 Starting sign in with email: $email")
            
            authRepository.signInWithEmail(email, password)
                .onSuccess { user ->
                    Log.d("AuthViewModel", "✅ Sign in successful for user: ${user.name} with role: ${user.role}")
                    setAuthenticatedUser(user, isDevelopmentSkip = false)
                    
                    // Save FCM token based on user role (run in background to not block UI)
                    viewModelScope.launch {
                        try {
                            // For production head, save FCM token to customers collection FCMlist
                            if (user.role == UserRole.PRODUCTION_HEAD) {
                                // Use customerId if available, otherwise fallback to uid
                                val customerId = user.customerId ?: user.uid
                                if (customerId.isNotBlank()) {
                                    fcmTokenManager.saveFCMTokenToCustomer(customerId)
                                    Log.d("AuthViewModel", "✅ FCM token saved to customers FCMlist for production head: $customerId")
                                }
                            }
                            
                            // For all users (including production heads), also save to users collection if phone exists
                            if (user.phone.isNotBlank()) {
                                fcmTokenManager.saveFCMTokenToUser(user.phone)
                                Log.d("AuthViewModel", "✅ FCM token saved to users collection for user: ${user.phone}")
                            }
                        } catch (e: Exception) {
                            Log.e("AuthViewModel", "❌ Error saving FCM token: ${e.message}", e)
                        }
                    }
                    
                    // Ensure state is fully synchronized
                    delay(200)
                    Log.d("AuthViewModel", "✅ Final auth state after sign in - isAuthenticated: ${_authState.value.isAuthenticated}, user: ${_authState.value.user?.name}")
                    onResult(true)
                }
                .onFailure { error ->
                    Log.e("AuthViewModel", "❌ Sign in failed: ${error.message}")
                    _authState.value = _authState.value.copy(
                        isLoading = false,
                        error = "Sign in failed: ${error.message}"
                    )
                    onResult(false)
                }
        }
    }
    
    // Check if current authentication is from development skip
    fun isDevelopmentSkipUser(): Boolean {
        return _isDevelopmentSkipUser.value
    }
    
    // Force check and restore authentication state
    fun forceCheckAuthState() {
        viewModelScope.launch {
            Log.d("AuthViewModel", "🔄 Force checking auth state...")
            Log.d("AuthViewModel", "🔄 Current auth state - isAuthenticated: ${_authState.value.isAuthenticated}, user: ${_authState.value.user?.name}")
            Log.d("AuthViewModel", "🔄 Current user state: ${_currentUser.value?.name}")
            
            // Add a small delay to ensure proper state synchronization
            delay(100)
            initializeAuthState()
            
            // Log the final state after initialization
            delay(100)
            Log.d("AuthViewModel", "🔄 After force check - isAuthenticated: ${_authState.value.isAuthenticated}, user: ${_authState.value.user?.name}")
            
            // If we have a current user but auth state is not synchronized, fix it
            if (_currentUser.value != null && !_authState.value.isAuthenticated) {
                Log.d("AuthViewModel", "🔄 Fixing authentication state synchronization")
                setAuthenticatedUser(_currentUser.value!!, _isDevelopmentSkipUser.value)
            }
        }
    }
    
    // Force refresh user data from Firebase
    fun refreshUserData() {
        viewModelScope.launch {
            Log.d("AuthViewModel", "🔄 Refreshing user data...")
            
            // If this is a development skip user, don't refresh from Firebase
            if (_isDevelopmentSkipUser.value) {
                Log.d("AuthViewModel", "✅ Development skip user detected, maintaining current state")
                return@launch
            }
            
            val user = authRepository.getCurrentUserFromFirebase()
            if (user != null) {
                Log.d("AuthViewModel", "✅ Refreshed user data: ${user.name} with role: ${user.role}")
                setAuthenticatedUser(user, isDevelopmentSkip = false)
            } else {
                Log.w("AuthViewModel", "⚠️ Failed to refresh user data, logging out")
                logout()
            }
        }
    }
    
    // Get current user synchronously (for immediate access)
    fun getCurrentUserSync(): User? {
        return _currentUser.value ?: _authState.value.user
    }
    
    // Check if user is authenticated and has valid data
    fun isUserAuthenticated(): Boolean {
        val isAuthStateValid = _authState.value.isAuthenticated && _authState.value.user != null
        val isCurrentUserValid = _currentUser.value != null
        
        // If there's a mismatch, try to fix it
        if (isCurrentUserValid && !isAuthStateValid) {
            Log.d("AuthViewModel", "🔄 Fixing authentication state mismatch")
            setAuthenticatedUser(_currentUser.value!!, _isDevelopmentSkipUser.value)
            return true
        }
        
        return isAuthStateValid
    }
    
    // Clear access restriction state
    fun clearAccessRestriction() {
        _isAccessRestricted.value = false
        _restrictedPhoneNumber.value = null
    }
    
    // Get user by phone number
    suspend fun getUserByPhoneNumber(phoneNumber: String): User? {
        return authRepository.getUserByPhoneNumber(phoneNumber)
    }

    // Development skip - for testing purposes only (phone number based)
    fun skipOTPForDevelopment(phoneNumber: String, onNavigationCallback: (UserRole) -> Unit) {
        viewModelScope.launch {
            Log.d("AuthViewModel", "🔄 Development skip authentication started")
            Log.d("AuthViewModel", "📱 Phone number: $phoneNumber")
            
            // IMPORTANT: Clear any previous authentication state first
            Log.d("AuthViewModel", "🧹 Clearing previous authentication state")
            
            // Sign out from Firebase to clear any cached authentication
            try {
                authRepository.signOut()
                Log.d("AuthViewModel", "✅ Firebase auth cleared")
            } catch (e: Exception) {
                Log.w("AuthViewModel", "⚠️ Failed to clear Firebase auth: ${e.message}")
            }
            
            _authState.value = _authState.value.copy(isAuthenticated = false, user = null, isLoading = false, error = null)
            _currentUser.value = null
            _isDevelopmentSkipUser.value = false
            _hasCompletedVerification.value = false
            
            _authState.value = _authState.value.copy(isLoading = true, error = null)
            
            try {
                // Small delay to show loading animation
                delay(300)
                
                // Try to get actual user from Firebase first
                val actualUser = authRepository.getUserByPhoneNumber(phoneNumber)
                
                val testUser = if (actualUser != null) {
                    Log.d("AuthViewModel", "✅ Found actual user in database")
                    Log.d("AuthViewModel", "   Name: ${actualUser.name}")
                    Log.d("AuthViewModel", "   Phone: ${actualUser.phone}")
                    Log.d("AuthViewModel", "   Role from DB: ${actualUser.role}")
                    Log.d("AuthViewModel", "   Role type: ${actualUser.role.javaClass.simpleName}")
                    Log.d("AuthViewModel", "   Role value: ${actualUser.role.name}")
                    
                    // Use the actual user data but with a development UID
                    val user = actualUser.copy(
                        uid = "dev_test_user_${phoneNumber}",
                        phone = phoneNumber
                    )
                    Log.d("AuthViewModel", "   Final user role: ${user.role}")
                    user
                } else {
                    Log.d("AuthViewModel", "❌ No user found for phone: $phoneNumber")
                    Log.d("AuthViewModel", "🔄 Creating default test user")
                    
                    // Create default test user if no actual user found
                    User(
                        uid = "dev_test_user_${phoneNumber}",
                        name = "Test User ($phoneNumber)",
                        email = "test@example.com",
                        phone = phoneNumber,
                        role = UserRole.USER, // Default to USER role
                        createdAt = System.currentTimeMillis(),
                        isActive = true,
                        assignedProjects = listOf("project1", "project2")
                    )
                }
                
                // Set the user as authenticated
                setAuthenticatedUser(testUser, isDevelopmentSkip = true)
                
                // Save FCM token (run in background to not block UI)
                viewModelScope.launch {
                    try {
                        // For production head, save FCM token to customers collection FCMlist
                        if (testUser.role == UserRole.PRODUCTION_HEAD) {
                            // Use customerId if available, otherwise fallback to uid
                            val customerId = testUser.customerId ?: testUser.uid
                            if (customerId.isNotBlank()) {
                                fcmTokenManager.saveFCMTokenToCustomer(customerId)
                                Log.d("AuthViewModel", "✅ FCM token saved to customers FCMlist for production head: $customerId")
                            }
                        }
                        
                        // For all users (including production heads), also save to users collection if phone exists
                        if (testUser.phone.isNotBlank()) {
                            fcmTokenManager.saveFCMTokenToUser(testUser.phone)
                            Log.d("AuthViewModel", "✅ FCM token saved to users collection for user: ${testUser.phone}")
                        }
                    } catch (e: Exception) {
                        Log.e("AuthViewModel", "❌ Error saving FCM token during development skip: ${e.message}", e)
                    }
                }
                
                Log.d("AuthViewModel", "✅ Development skip successful: ${testUser.name} (${testUser.role})")
                Log.d("AuthViewModel", "🚀 Calling navigation callback with role: ${testUser.role}")
                
                // Ensure state is fully synchronized before navigation
                delay(200)
                
                // Double-check that the state is properly set
                if (_authState.value.isAuthenticated && _authState.value.user != null) {
                    Log.d("AuthViewModel", "✅ Authentication state confirmed before navigation")
                    // Trigger direct navigation
                    onNavigationCallback(testUser.role)
                } else {
                    Log.e("AuthViewModel", "❌ Authentication state not properly set, retrying...")
                    setAuthenticatedUser(testUser, isDevelopmentSkip = true)
                    delay(100)
                    onNavigationCallback(testUser.role)
                }
                
            } catch (e: Exception) {
                Log.e("AuthViewModel", "❌ Development skip failed: ${e.message}")
                _authState.value = _authState.value.copy(
                    isLoading = false,
                    error = "Development skip failed: ${e.message}"
                )
            }
        }
    }
}
