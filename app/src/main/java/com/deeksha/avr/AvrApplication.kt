package com.deeksha.avr

import android.app.Application
import android.util.Log
import com.deeksha.avr.service.TemporaryApproverExpirationManager
import com.deeksha.avr.service.DelegationScheduler
import com.deeksha.avr.service.AVRFirebaseMessagingService
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AvrApplication : Application() {
    
    @Inject
    lateinit var delegationScheduler: DelegationScheduler
    
    override fun onCreate() {
        super.onCreate()
        
        Log.d("AvrApplication", "🚀 Application starting...")
        
        // Initialize Firebase Cloud Messaging
        initializeFCM()
        
        // Initialize temporary approver expiration service
        try {
            TemporaryApproverExpirationManager.initialize(this)
            Log.d("AvrApplication", "✅ Temporary approver expiration service initialized")
        } catch (e: Exception) {
            Log.e("AvrApplication", "❌ Failed to initialize expiration service", e)
        }
        
        // Initialize delegation scheduler
        try {
            delegationScheduler.scheduleDelegationExpiryChecks()
            Log.d("AvrApplication", "✅ Delegation expiry scheduler initialized")
        } catch (e: Exception) {
            Log.e("AvrApplication", "❌ Failed to initialize delegation scheduler", e)
        }
        
        // Initialize notification channels
        try {
            AVRFirebaseMessagingService.createAllNotificationChannels(this)
            Log.d("AvrApplication", "✅ Notification channels initialized")
        } catch (e: Exception) {
            Log.e("AvrApplication", "❌ Failed to initialize notification channels", e)
        }
        
        Log.d("AvrApplication", "✅ Application initialization completed")
    }
    
    /**
     * Initialize Firebase Cloud Messaging
     * This ensures FCM is ready to receive push notifications from the server
     */
    private fun initializeFCM() {
        try {
            val messaging = FirebaseMessaging.getInstance()
            
            // Subscribe to default topic (optional - for broadcast notifications)
            // messaging.subscribeToTopic("all_users")
            
            // Get FCM token to verify initialization
            messaging.token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result
                    Log.d("AvrApplication", "✅ FCM initialized successfully")
                    Log.d("AvrApplication", "📱 FCM Token: ${token?.take(20)}...")
                } else {
                    Log.e("AvrApplication", "❌ Failed to get FCM token: ${task.exception?.message}")
                }
            }
            
            Log.d("AvrApplication", "✅ FCM initialization started")
        } catch (e: Exception) {
            Log.e("AvrApplication", "❌ Failed to initialize FCM: ${e.message}", e)
        }
    }
} 