package com.deeksha.avr.utils

import android.content.Context
import android.content.SharedPreferences
import com.deeksha.avr.model.Notification
import com.deeksha.avr.model.NotificationType
import com.google.firebase.Timestamp
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

/**
 * Utility class to manage local storage of notifications using SharedPreferences
 * Stores notifications received from FCM for offline access and display
 */
class NotificationLocalStorageManager(private val context: Context) {
    
    private val sharedPreferences: SharedPreferences = 
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    private val gson = Gson()
    
    companion object {
        private const val PREFS_NAME = "notification_local_storage"
        private const val KEY_NOTIFICATIONS = "notifications_list"
        private const val MAX_NOTIFICATIONS = 500 // Limit to prevent storage bloat
    }
    
    /**
     * Save a notification to local storage
     * If notification with same ID exists, it will be updated
     */
    fun saveNotification(notification: Notification) {
        try {
            val allNotifications = getAllNotifications().toMutableList()
            
            // Remove existing notification with same ID if present
            allNotifications.removeAll { it.id == notification.id }
            
            // Add new notification at the beginning (most recent first)
            allNotifications.add(0, notification)
            
            // Limit the number of stored notifications
            if (allNotifications.size > MAX_NOTIFICATIONS) {
                allNotifications.removeAt(allNotifications.size - 1)
            }
            
            // Save to SharedPreferences
            val json = gson.toJson(allNotifications)
            sharedPreferences.edit()
                .putString(KEY_NOTIFICATIONS, json)
                .apply()
            
            android.util.Log.d("NotificationLocalStorage", "✅ Saved notification: ${notification.title} (ID: ${notification.id})")
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error saving notification: ${e.message}", e)
        }
    }
    
    /**
     * Save multiple notifications to local storage
     */
    fun saveNotifications(notifications: List<Notification>) {
        try {
            val allNotifications = getAllNotifications().toMutableList()
            
            notifications.forEach { notification ->
                // Remove existing notification with same ID if present
                allNotifications.removeAll { it.id == notification.id }
                // Add new notification at the beginning
                allNotifications.add(0, notification)
            }
            
            // Sort by timestamp (most recent first)
            allNotifications.sortByDescending { it.createdAt.seconds }
            
            // Limit the number of stored notifications
            val limitedNotifications = if (allNotifications.size > MAX_NOTIFICATIONS) {
                allNotifications.take(MAX_NOTIFICATIONS)
            } else {
                allNotifications
            }
            
            // Save to SharedPreferences
            val json = gson.toJson(limitedNotifications)
            sharedPreferences.edit()
                .putString(KEY_NOTIFICATIONS, json)
                .apply()
            
            android.util.Log.d("NotificationLocalStorage", "✅ Saved ${notifications.size} notifications")
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error saving notifications: ${e.message}", e)
        }
    }
    
    /**
     * Get all notifications from local storage
     */
    fun getAllNotifications(): List<Notification> {
        return try {
            val json = sharedPreferences.getString(KEY_NOTIFICATIONS, null)
            if (json != null) {
                val type = object : TypeToken<List<NotificationData>>() {}.type
                val notificationDataList = gson.fromJson<List<NotificationData>>(json, type)
                
                // Convert NotificationData to Notification
                notificationDataList.map { data ->
                    Notification(
                        id = data.id,
                        recipientId = data.recipientId,
                        recipientRole = data.recipientRole,
                        title = data.title,
                        message = data.message,
                        type = try {
                            NotificationType.valueOf(data.type)
                        } catch (e: Exception) {
                            NotificationType.INFO
                        },
                        projectId = data.projectId,
                        projectName = data.projectName,
                        relatedId = data.relatedId,
                        isRead = data.isRead,
                        createdAt = if (data.createdAtSeconds > 0) {
                            Timestamp(data.createdAtSeconds, 0)
                        } else {
                            Timestamp.now()
                        },
                        actionRequired = data.actionRequired,
                        navigationTarget = data.navigationTarget
                    )
                }.sortedByDescending { it.createdAt.seconds }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error loading notifications: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Get notifications for a specific user
     * Includes notifications with empty recipientId (FCM notifications received when user wasn't logged in)
     * For production heads, can check multiple ID formats (phone, UID, etc.)
     */
    fun getNotificationsForUser(userId: String, alternateUserIds: List<String> = emptyList()): List<Notification> {
        val allUserIds = listOf(userId) + alternateUserIds
        return getAllNotifications().filter { notification ->
            // Match any of the provided user IDs
            allUserIds.contains(notification.recipientId) ||
            // Include notifications with empty/blank recipientId (FCM notifications received when user wasn't logged in)
            notification.recipientId.isEmpty() ||
            notification.recipientId.isBlank()
        }
    }
    
    /**
     * Get notifications for a specific project
     * Handles case-insensitive matching and trims whitespace
     */
    fun getNotificationsForProject(projectId: String): List<Notification> {
        val trimmedProjectId = projectId.trim()
        if (trimmedProjectId.isEmpty()) {
            return emptyList()
        }
        return getAllNotifications().filter { 
            val notifProjectId = it.projectId.trim()
            notifProjectId.equals(trimmedProjectId, ignoreCase = true) || 
            notifProjectId == trimmedProjectId
        }
    }
    
    /**
     * Get unread notifications for a user
     * Includes notifications with empty recipientId (FCM notifications received when user wasn't logged in)
     */
    fun getUnreadNotificationsForUser(userId: String): List<Notification> {
        return getAllNotifications().filter { 
            !it.isRead && (
                it.recipientId == userId || 
                it.recipientId.isEmpty() || 
                it.recipientId.isBlank()
            )
        }
    }
    
    /**
     * Mark a notification as read
     */
    fun markNotificationAsRead(notificationId: String) {
        try {
            val allNotifications = getAllNotifications().toMutableList()
            val notification = allNotifications.find { it.id == notificationId }
            
            if (notification != null) {
                val updatedNotification = notification.copy(isRead = true)
                allNotifications.removeAll { it.id == notificationId }
                allNotifications.add(0, updatedNotification)
                
                val json = gson.toJson(allNotifications.map { it.toNotificationData() })
                sharedPreferences.edit()
                    .putString(KEY_NOTIFICATIONS, json)
                    .apply()
                
                android.util.Log.d("NotificationLocalStorage", "✅ Marked notification as read: $notificationId")
            }
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error marking notification as read: ${e.message}", e)
        }
    }
    
    /**
     * Mark all notifications as read for a user
     */
    fun markAllNotificationsAsRead(userId: String) {
        try {
            val allNotifications = getAllNotifications().toMutableList()
            val updatedNotifications = allNotifications.map { notification ->
                if (notification.recipientId == userId && !notification.isRead) {
                    notification.copy(isRead = true)
                } else {
                    notification
                }
            }
            
            val json = gson.toJson(updatedNotifications.map { it.toNotificationData() })
            sharedPreferences.edit()
                .putString(KEY_NOTIFICATIONS, json)
                .apply()
            
            android.util.Log.d("NotificationLocalStorage", "✅ Marked all notifications as read for user: $userId")
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error marking all notifications as read: ${e.message}", e)
        }
    }
    
    /**
     * Delete a notification
     */
    fun deleteNotification(notificationId: String) {
        try {
            val allNotifications = getAllNotifications().toMutableList()
            allNotifications.removeAll { it.id == notificationId }
            
            val json = gson.toJson(allNotifications.map { it.toNotificationData() })
            sharedPreferences.edit()
                .putString(KEY_NOTIFICATIONS, json)
                .apply()
            
            android.util.Log.d("NotificationLocalStorage", "✅ Deleted notification: $notificationId")
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error deleting notification: ${e.message}", e)
        }
    }
    
    /**
     * Clear all notifications
     */
    fun clearAllNotifications() {
        try {
            sharedPreferences.edit()
                .remove(KEY_NOTIFICATIONS)
                .apply()
            
            android.util.Log.d("NotificationLocalStorage", "✅ Cleared all notifications")
        } catch (e: Exception) {
            android.util.Log.e("NotificationLocalStorage", "❌ Error clearing notifications: ${e.message}", e)
        }
    }
    
    /**
     * Get notification count for a user
     */
    fun getUnreadCountForUser(userId: String): Int {
        return getUnreadNotificationsForUser(userId).size
    }
    
    /**
     * Data class for JSON serialization (since Timestamp is not directly serializable)
     */
    private data class NotificationData(
        val id: String = "",
        val recipientId: String = "",
        val recipientRole: String = "",
        val title: String = "",
        val message: String = "",
        val type: String = "INFO",
        val projectId: String = "",
        val projectName: String = "",
        val relatedId: String = "",
        val isRead: Boolean = false,
        val createdAtSeconds: Long = 0,
        val actionRequired: Boolean = false,
        val navigationTarget: String = ""
    )
    
    /**
     * Extension function to convert Notification to NotificationData
     */
    private fun Notification.toNotificationData(): NotificationData {
        return NotificationData(
            id = this.id,
            recipientId = this.recipientId,
            recipientRole = this.recipientRole,
            title = this.title,
            message = this.message,
            type = this.type.name,
            projectId = this.projectId,
            projectName = this.projectName,
            relatedId = this.relatedId,
            isRead = this.isRead,
            createdAtSeconds = this.createdAt.seconds,
            actionRequired = this.actionRequired,
            navigationTarget = this.navigationTarget
        )
    }
}

