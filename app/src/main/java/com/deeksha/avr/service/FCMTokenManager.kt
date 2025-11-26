package com.deeksha.avr.service

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.Timestamp
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FCMTokenManager @Inject constructor() {
    private val firestore = FirebaseFirestore.getInstance()
    private val messaging = FirebaseMessaging.getInstance()
    
    suspend fun getFCMToken(): String? {
        return try {
            val token = messaging.token.await()
            Log.d("FCMTokenManager", "FCM Token: $token")
            token
        } catch (e: Exception) {
            Log.e("FCMTokenManager", "Error getting FCM token: ${e.message}")
            null
        }
    }
    
    /**
     * Save FCM token to users collection with proper structure as shown in image
     * Document structure: fcmToken, createdAt, isActive, name, ownerID, phoneNumber, role
     */
    suspend fun saveFCMTokenToUser(phoneNumber: String) {
        try {
            val token = getFCMToken()
            if (token != null) {
                // Find user document by phone number
                val querySnapshot = firestore.collection("users")
                    .whereEqualTo("phoneNumber", phoneNumber)
                    .get()
                    .await()
                
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents.first()
                    val userDoc = firestore.collection("users").document(document.id)
                    val userData = document.data ?: return
                    
                    // Update with ONLY the fields shown in the image: fcmToken, isActive
                    val updates = mutableMapOf<String, Any>(
                        "fcmToken" to token,
                        "isActive" to true
                    )
                    
                    // Update createdAt if not exists (migrate from timestamp if needed)
                    if (!userData.containsKey("createdAt")) {
                        if (userData.containsKey("timestamp")) {
                            // Migrate timestamp to createdAt
                            updates["createdAt"] = userData["timestamp"] as? Timestamp ?: Timestamp.now()
                        } else {
                            updates["createdAt"] = Timestamp.now()
                        }
                    }
                    
                    // Ensure ownerID field is set (map from customerId if exists, for migration)
                    val customerId = userData["customerId"] as? String
                    if (customerId != null && !userData.containsKey("ownerID")) {
                        updates["ownerID"] = customerId
                    }
                    
                    userDoc.update(updates).await()
                    
                    Log.d("FCMTokenManager", "✅ FCM token saved to users collection for phone: $phoneNumber")
                } else {
                    Log.w("FCMTokenManager", "⚠️ User not found with phone number: $phoneNumber")
                }
            }
        } catch (e: Exception) {
            Log.e("FCMTokenManager", "❌ Error saving FCM token to user: ${e.message}", e)
        }
    }
    
    /**
     * Save FCM token to customers collection FCMlist array for production head
     * Document structure: FCMlist (array), businessName, createdAt, email
     */
    suspend fun saveFCMTokenToCustomer(customerId: String) {
        try {
            val token = getFCMToken()
            if (token != null) {
                val customerDoc = firestore.collection("customers").document(customerId)
                
                // Get current document to check if FCMlist exists
                val docSnapshot = customerDoc.get().await()
                
                if (docSnapshot.exists()) {
                    val data = docSnapshot.data ?: return
                    val currentFCMList = (data["FCMlist"] as? List<*>)?.mapNotNull { it as? String }?.toMutableList() 
                        ?: mutableListOf()
                    
                    // Add token if not already in list
                    if (!currentFCMList.contains(token)) {
                        currentFCMList.add(token)
                        customerDoc.update("FCMlist", currentFCMList).await()
                        Log.d("FCMTokenManager", "✅ FCM token added to customers FCMlist for customer: $customerId")
                    } else {
                        Log.d("FCMTokenManager", "ℹ️ FCM token already exists in FCMlist for customer: $customerId")
                    }
                } else {
                    // Create new document with FCMlist
                    customerDoc.set(mapOf(
                        "FCMlist" to listOf(token),
                        "createdAt" to Timestamp.now()
                    )).await()
                    Log.d("FCMTokenManager", "✅ Created customer document with FCMlist for customer: $customerId")
                }
            }
        } catch (e: Exception) {
            Log.e("FCMTokenManager", "❌ Error saving FCM token to customer: ${e.message}", e)
        }
    }
    
    suspend fun removeFCMTokenFromUser(userId: String) {
        try {
            val userDoc = firestore.collection("users").document(userId)
            val deviceInfo = mapOf(
                "fcmToken" to null,
                "isOnline" to false,
                "lastLoginAt" to System.currentTimeMillis()
            )
            
            userDoc.update("deviceInfo", deviceInfo).await()
            userDoc.update("fcmToken", null).await()
            userDoc.update("isActive", false).await()
            Log.d("FCMTokenManager", "FCM token removed for user: $userId")
        } catch (e: Exception) {
            Log.e("FCMTokenManager", "Error removing FCM token: ${e.message}")
        }
    }
}



























































