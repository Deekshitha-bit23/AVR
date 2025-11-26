package com.deeksha.avr.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.deeksha.avr.R
import com.deeksha.avr.MainActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class AVRFirebaseMessagingService : FirebaseMessagingService() {
    
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        
        android.util.Log.d("AVRFirebaseMessagingService", "📬 ========== FCM MESSAGE RECEIVED ==========")
        android.util.Log.d("AVRFirebaseMessagingService", "📬 From: ${remoteMessage.from}")
        android.util.Log.d("AVRFirebaseMessagingService", "📬 Message ID: ${remoteMessage.messageId}")
        android.util.Log.d("AVRFirebaseMessagingService", "📬 Data: ${remoteMessage.data}")
        android.util.Log.d("AVRFirebaseMessagingService", "📬 Notification: ${remoteMessage.notification}")
        
        // Handle notification payload (when app is in foreground, this is null)
        remoteMessage.notification?.let { notification ->
            android.util.Log.d("AVRFirebaseMessagingService", "📬 Notification payload received")
            showNotification(
                title = notification.title ?: "New Notification",
                message = notification.body ?: "",
                data = remoteMessage.data
            )
            return
        }
        
        // Handle data payload (preferred method - works in all app states)
        val data = remoteMessage.data
        if (data.isNotEmpty()) {
            android.util.Log.d("AVRFirebaseMessagingService", "📬 Data payload received")
            val title = data["title"] ?: data["notificationTitle"] ?: "New Notification"
            val message = data["message"] ?: data["body"] ?: data["notificationBody"] ?: ""
            showNotification(title, message, data)
        } else {
            android.util.Log.w("AVRFirebaseMessagingService", "⚠️ Empty data payload")
        }
    }
    
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        android.util.Log.d("AVRFirebaseMessagingService", "🔄 New FCM token received: ${token.take(20)}...")
        
        // FCM token is automatically handled by FCMTokenManager
        // The token will be saved when user logs in or app starts
    }
    
    private fun showNotification(
        title: String,
        message: String,
        data: Map<String, String>
    ) {
        try {
            android.util.Log.d("AVRFirebaseMessagingService", "📱 Creating notification: title='$title', message='$message'")
            
            // Determine notification type and channel
            val notificationType = data["type"] ?: data["notificationType"] ?: "CHAT_MESSAGE"
            val channelId = getChannelIdForType(notificationType)
            createNotificationChannel(this, channelId, getChannelNameForType(notificationType))
            
            // Extract navigation data
            val projectId = data["projectId"] ?: ""
            val chatId = data["chatId"] ?: data["relatedId"] ?: ""
            val expenseId = data["expenseId"] ?: ""
            val navigationTarget = data["navigationTarget"] ?: ""
            
            // Create intent for notification tap
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                if (projectId.isNotEmpty()) putExtra("projectId", projectId)
                if (chatId.isNotEmpty()) putExtra("chatId", chatId)
                if (expenseId.isNotEmpty()) putExtra("expenseId", expenseId)
                if (navigationTarget.isNotEmpty()) putExtra("navigationTarget", navigationTarget)
                putExtra("notificationType", notificationType)
            }
            
            val pendingIntent = PendingIntent.getActivity(
                this,
                System.currentTimeMillis().toInt(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            
            // Build notification
            val notificationBuilder = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setVibrate(longArrayOf(0, 1000, 500, 1000))
                .setDefaults(NotificationCompat.DEFAULT_ALL)
            
            // Add action required indicator for important notifications
            if (data["actionRequired"] == "true" || 
                notificationType.contains("EXPENSE", ignoreCase = true) ||
                notificationType.contains("PENDING", ignoreCase = true)) {
                notificationBuilder.setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
            }
            
            val notification = notificationBuilder.build()
            
            // Show notification
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val notificationId = System.currentTimeMillis().toInt()
            notificationManager.notify(notificationId, notification)
            
            android.util.Log.d("AVRFirebaseMessagingService", "✅ Notification shown successfully (ID: $notificationId)")
            android.util.Log.d("AVRFirebaseMessagingService", "📬 ======================================")
            
        } catch (e: Exception) {
            android.util.Log.e("AVRFirebaseMessagingService", "❌ Error showing notification: ${e.message}", e)
            e.printStackTrace()
        }
    }
    
    private fun getChannelIdForType(type: String): String {
        return when {
            type.contains("CHAT", ignoreCase = true) -> CHANNEL_ID_MESSAGES
            type.contains("EXPENSE", ignoreCase = true) -> CHANNEL_ID_EXPENSES
            type.contains("PROJECT", ignoreCase = true) -> CHANNEL_ID_PROJECTS
            else -> CHANNEL_ID_GENERAL
        }
    }
    
    private fun getChannelNameForType(type: String): String {
        return when {
            type.contains("CHAT", ignoreCase = true) -> "Chat Messages"
            type.contains("EXPENSE", ignoreCase = true) -> "Expense Notifications"
            type.contains("PROJECT", ignoreCase = true) -> "Project Updates"
            else -> "General Notifications"
        }
    }
    
    companion object {
        // Notification Channel IDs
        private const val CHANNEL_ID_MESSAGES = "message_notifications"
        private const val CHANNEL_ID_EXPENSES = "expense_notifications"
        private const val CHANNEL_ID_PROJECTS = "project_notifications"
        private const val CHANNEL_ID_GENERAL = "general_notifications"
        
        // Legacy channel ID for backward compatibility
        const val CHANNEL_ID = CHANNEL_ID_MESSAGES
        
        fun createNotificationChannel(context: Context, channelId: String = CHANNEL_ID, channelName: String = "Message Notifications") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    channelId,
                    channelName,
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = when (channelId) {
                        CHANNEL_ID_MESSAGES -> "Notifications for new chat messages"
                        CHANNEL_ID_EXPENSES -> "Notifications for expense approvals and updates"
                        CHANNEL_ID_PROJECTS -> "Notifications for project updates and changes"
                        else -> "General app notifications"
                    }
                    enableVibration(true)
                    enableLights(true)
                    vibrationPattern = longArrayOf(0, 1000, 500, 1000)
                }
                
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.createNotificationChannel(channel)
                android.util.Log.d("AVRFirebaseMessagingService", "✅ Created notification channel: $channelId")
            }
        }
        
        fun createAllNotificationChannels(context: Context) {
            createNotificationChannel(context, CHANNEL_ID_MESSAGES, "Chat Messages")
            createNotificationChannel(context, CHANNEL_ID_EXPENSES, "Expense Notifications")
            createNotificationChannel(context, CHANNEL_ID_PROJECTS, "Project Updates")
            createNotificationChannel(context, CHANNEL_ID_GENERAL, "General Notifications")
        }
    }
}
