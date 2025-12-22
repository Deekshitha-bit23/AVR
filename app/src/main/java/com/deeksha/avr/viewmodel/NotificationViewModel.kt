package com.deeksha.avr.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deeksha.avr.model.Notification
import com.deeksha.avr.model.NotificationBadge
import com.deeksha.avr.model.NotificationType
import com.deeksha.avr.utils.NotificationLocalStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import javax.inject.Inject

@HiltViewModel
class NotificationViewModel @Inject constructor(
    @ApplicationContext private val context: Context
) : ViewModel() {
    
    private val localStorageManager = NotificationLocalStorageManager(context)

    private val _notifications = MutableStateFlow<List<Notification>>(emptyList())
    val notifications: StateFlow<List<Notification>> = _notifications.asStateFlow()

    private val _notificationBadge = MutableStateFlow(NotificationBadge())
    val notificationBadge: StateFlow<NotificationBadge> = _notificationBadge.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var currentUserId: String? = null
    private var notificationListener: kotlinx.coroutines.Job? = null

    fun loadNotifications(userId: String, alternateUserIds: List<String> = emptyList()) {
        // Cancel any existing listener
        notificationListener?.cancel()
        
        currentUserId = userId
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                Log.d("NotificationViewModel", "🔄 Loading notifications for user: $userId (LOCAL STORAGE ONLY)")
                if (alternateUserIds.isNotEmpty()) {
                    Log.d("NotificationViewModel", "🔄 Also checking alternate user IDs: $alternateUserIds")
                }
                
                // Load notifications from local storage only (no Firestore fetching)
                // For production heads, check both phone and UID to catch all notifications
                val localNotifications = if (alternateUserIds.isNotEmpty()) {
                    localStorageManager.getNotificationsForUser(userId, alternateUserIds)
                } else {
                    localStorageManager.getNotificationsForUser(userId)
                }
                Log.d("NotificationViewModel", "💾 Loaded ${localNotifications.size} total notifications from local storage")
                
                // Filter out read notifications - only show unread ones
                val unreadNotifications = localNotifications.filter { !it.isRead }
                Log.d("NotificationViewModel", "📋 Filtered to ${unreadNotifications.size} unread notifications (removed ${localNotifications.size - unreadNotifications.size} read notifications)")
                
                // Show only unread notifications, sorted by date
                val sortedNotifications = unreadNotifications.sortedByDescending { it.createdAt.seconds }
                _notifications.value = sortedNotifications
                
                // Log each notification for debugging
                sortedNotifications.forEach { notification ->
                    Log.d("NotificationViewModel", "📋 Notification: ${notification.title} - Recipient: ${notification.recipientId} - ProjectId: '${notification.projectId}' - ProjectName: ${notification.projectName} - Read: ${notification.isRead}")
                }
                
                // Update badge immediately
                updateNotificationBadge(userId)
                
                Log.d("NotificationViewModel", "✅ Loaded ${sortedNotifications.size} unread notifications from local storage only")
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error loading notifications: ${e.message}")
                _error.value = "Failed to load notifications: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Load all notifications (only unread) - for approver notification screen
    // Read notifications are filtered out so they don't display
    fun loadAllNotifications(userId: String, alternateUserIds: List<String> = emptyList()) {
        // Cancel any existing listener
        notificationListener?.cancel()
        
        currentUserId = userId
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                Log.d("NotificationViewModel", "🔄 Loading unread notifications for user: $userId (LOCAL STORAGE ONLY)")
                if (alternateUserIds.isNotEmpty()) {
                    Log.d("NotificationViewModel", "🔄 Also checking alternate user IDs: $alternateUserIds")
                }
                
                // Load notifications from local storage only (no Firestore fetching)
                // For production heads, check both phone and UID to catch all notifications
                val localNotifications = if (alternateUserIds.isNotEmpty()) {
                    localStorageManager.getNotificationsForUser(userId, alternateUserIds)
                } else {
                    localStorageManager.getNotificationsForUser(userId)
                }
                Log.d("NotificationViewModel", "💾 Loaded ${localNotifications.size} total notifications from local storage")
                
                // Filter out read notifications - only show unread ones
                val unreadNotifications = localNotifications.filter { !it.isRead }
                Log.d("NotificationViewModel", "📋 Filtered to ${unreadNotifications.size} unread notifications (removed ${localNotifications.size - unreadNotifications.size} read notifications)")
                
                // Show only unread notifications, sorted by date
                val sortedNotifications = unreadNotifications.sortedByDescending { it.createdAt.seconds }
                _notifications.value = sortedNotifications
                
                // Update badge immediately
                updateNotificationBadge(userId)
                
                Log.d("NotificationViewModel", "✅ Loaded ${sortedNotifications.size} unread notifications from local storage only")
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error loading notifications: ${e.message}")
                _error.value = "Failed to load notifications: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadProjectNotifications(userId: String, projectId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                Log.d("NotificationViewModel", "🔄 Loading project notifications for user: $userId, project: $projectId (LOCAL STORAGE ONLY)")
                
                // Load from local storage only (no Firestore fetching)
                val localNotifications = localStorageManager.getNotificationsForProject(projectId)
                    .filter { it.recipientId == userId || it.recipientId.isEmpty() }
                
                // Filter out read notifications - only show unread ones
                val unreadNotifications = localNotifications.filter { !it.isRead }
                Log.d("NotificationViewModel", "📋 Filtered to ${unreadNotifications.size} unread project notifications (removed ${localNotifications.size - unreadNotifications.size} read notifications)")
                
                val sortedNotifications = unreadNotifications.sortedByDescending { it.createdAt.seconds }
                _notifications.value = sortedNotifications
                
                Log.d("NotificationViewModel", "✅ Loaded ${sortedNotifications.size} unread project notifications from local storage only")
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error loading project notifications: ${e.message}")
                _error.value = "Failed to load project notifications: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            try {
                Log.d("NotificationViewModel", "🗑️ Deleting notification: $notificationId")
                localStorageManager.deleteNotification(notificationId)
                
                // Remove from current notifications list
                val updatedNotifications = _notifications.value.filter { it.id != notificationId }
                _notifications.value = updatedNotifications
                
                // Update badge
                currentUserId?.let { userId ->
                    updateNotificationBadge(userId)
                }
                
                Log.d("NotificationViewModel", "✅ Deleted notification: $notificationId")
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error deleting notification: ${e.message}")
            }
        }
    }
    
    fun markNotificationAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                Log.d("NotificationViewModel", "🔄 Marking notification as read: $notificationId (LOCAL STORAGE ONLY)")
                
                // Mark as read in local storage only (no Firestore)
                localStorageManager.markNotificationAsRead(notificationId)
                
                // Remove the read notification from the local list since it should disappear
                val updatedNotifications = _notifications.value.filter { notification ->
                    notification.id != notificationId
                }
                _notifications.value = updatedNotifications
                
                // Update badge
                currentUserId?.let { updateNotificationBadge(it) }
                
                Log.d("NotificationViewModel", "✅ Marked notification as read and removed from list")
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error marking notification as read: ${e.message}")
                _error.value = "Failed to mark notification as read: ${e.message}"
            }
        }
    }

    fun markAllNotificationsAsRead(userId: String) {
        viewModelScope.launch {
            try {
                Log.d("NotificationViewModel", "🔄 Marking all notifications as read for user: $userId (LOCAL STORAGE ONLY)")
                
                // Mark all as read in local storage only (no Firestore)
                localStorageManager.markAllNotificationsAsRead(userId)
                
                // Clear the entire list since all notifications are now read and should disappear
                _notifications.value = emptyList()
                
                // Update badge
                updateNotificationBadge(userId)
                
                Log.d("NotificationViewModel", "✅ Marked all notifications as read and cleared list")
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error marking all notifications as read: ${e.message}")
                _error.value = "Failed to mark all notifications as read: ${e.message}"
            }
        }
    }
    
    private suspend fun updateNotificationBadge(userId: String) {
        try {
            Log.d("NotificationViewModel", "🔄 Updating notification badge for user: $userId (LOCAL STORAGE ONLY)")
            
            // Calculate badge from current notifications (local storage only)
            val currentNotifications = _notifications.value
            val unreadCount = currentNotifications.count { !it.isRead }
            val hasUnread = unreadCount > 0
            
            Log.d("NotificationViewModel", "📊 Calculated from local notifications: unread=$unreadCount, hasUnread=$hasUnread")
            Log.d("NotificationViewModel", "📊 Total notifications in state: ${currentNotifications.size}")
            currentNotifications.forEach { notification ->
                Log.d("NotificationViewModel", "   - ${notification.title}: isRead=${notification.isRead}, recipientId=${notification.recipientId}")
            }
            
            val finalBadge = NotificationBadge(
                count = unreadCount,
                hasUnread = hasUnread
            )
            
            _notificationBadge.value = finalBadge
            
            Log.d("NotificationViewModel", "📊 Final notification badge: count=$unreadCount, hasUnread=$hasUnread")
            
        } catch (e: Exception) {
            Log.e("NotificationViewModel", "❌ Error updating notification badge: ${e.message}")
            e.printStackTrace()
        }
    }
    
    fun debugNotificationState(userId: String) {
        Log.d("NotificationViewModel", "🔍 === DEBUG NOTIFICATION STATE (LOCAL STORAGE ONLY) ===")
        Log.d("NotificationViewModel", "🔍 Current user ID: $userId")
        Log.d("NotificationViewModel", "🔍 Current notifications count: ${_notifications.value.size}")
        Log.d("NotificationViewModel", "🔍 Current badge: count=${_notificationBadge.value.count}, hasUnread=${_notificationBadge.value.hasUnread}")
        
        _notifications.value.forEach { notification ->
            Log.d("NotificationViewModel", "🔍 Notification: ${notification.title} - Read: ${notification.isRead} - Recipient: ${notification.recipientId}")
        }
        
        // Check local storage state
        viewModelScope.launch {
            try {
                val localNotifications = localStorageManager.getNotificationsForUser(userId)
                
                Log.d("NotificationViewModel", "🔍 Local storage notifications count: ${localNotifications.size}")
                
                localNotifications.forEach { notification ->
                    Log.d("NotificationViewModel", "🔍 Local storage notification: ${notification.title} - Read: ${notification.isRead} - Recipient: ${notification.recipientId}")
                }
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "🔍 Error in debug: ${e.message}")
            }
        }
    }

    fun forceLoadNotifications(userId: String) {
        Log.d("NotificationViewModel", "🔄 Force loading notifications for user: $userId")
        
        // Clear everything and reload
        _notifications.value = emptyList()
        _notificationBadge.value = NotificationBadge()
        currentUserId = null
        
        // Load notifications
        loadNotifications(userId)
    }

    fun refreshNotifications(userId: String) {
        Log.d("NotificationViewModel", "🔄 Force refreshing notifications for user: $userId")
        
        // Clear current notifications to force reload
        _notifications.value = emptyList()
        currentUserId = null
        
        // Force reload notifications
        loadNotifications(userId)
    }
    
    fun onScreenVisible(userId: String) {
        Log.d("NotificationViewModel", "👁️ Screen became visible, refreshing notifications for user: $userId")
        
        // Refresh notifications when screen becomes visible
        viewModelScope.launch {
            try {
                // Small delay to ensure smooth transition
                delay(100)
                refreshNotifications(userId)
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error refreshing on screen visible: ${e.message}")
            }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
    
    override fun onCleared() {
        super.onCleared()
        // Clean up the notification listener when ViewModel is cleared
        notificationListener?.cancel()
        Log.d("NotificationViewModel", "🧹 Cleaned up notification listener")
    }
    
    fun getUnreadCount(): Int = _notificationBadge.value.count
    
    fun hasUnreadNotifications(): Boolean = _notificationBadge.value.hasUnread
    
    // Update badge for Production Head based on declined projects count
    fun updateBadgeForProductionHead(declinedProjectsCount: Int) {
        Log.d("NotificationViewModel", "🔄 Updating badge for Production Head: declinedProjectsCount=$declinedProjectsCount")
        val badge = NotificationBadge(
            count = declinedProjectsCount,
            hasUnread = declinedProjectsCount > 0
        )
        _notificationBadge.value = badge
        Log.d("NotificationViewModel", "📊 Production Head badge updated: count=$declinedProjectsCount, hasUnread=${declinedProjectsCount > 0}")
    }
    
    fun getNotificationsByType(type: NotificationType): List<Notification> {
        return _notifications.value.filter { it.type == type }
    }
    
    fun getProjectNotifications(projectId: String): List<Notification> {
        return _notifications.value.filter { it.projectId == projectId }
    }
    
    fun getUnreadNotifications(): List<Notification> {
        return _notifications.value.filter { !it.isRead }
    }
    
    fun getActionRequiredNotifications(): List<Notification> {
        return _notifications.value.filter { it.actionRequired && !it.isRead }
    }

    fun loadAllNotificationsForDebug() {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            
            try {
                Log.d("NotificationViewModel", "🔄 Loading ALL notifications for debugging (LOCAL STORAGE ONLY)")
                
                val allNotifications = localStorageManager.getAllNotifications()
                Log.d("NotificationViewModel", "📋 Found ${allNotifications.size} total notifications in local storage")
                
                // Show notifications with empty recipientId
                val emptyRecipientNotifications = allNotifications.filter { it.recipientId.isEmpty() }
                if (emptyRecipientNotifications.isNotEmpty()) {
                    Log.w("NotificationViewModel", "⚠️ Found ${emptyRecipientNotifications.size} notifications with empty recipientId:")
                    emptyRecipientNotifications.forEach { notification ->
                        Log.w("NotificationViewModel", "⚠️ Empty recipient notification: ${notification.title} - Project: ${notification.projectName}")
                    }
                }
                
                _notifications.value = allNotifications
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error loading all notifications: ${e.message}")
                _error.value = "Failed to load all notifications: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fixEmptyRecipientNotifications(userId: String) {
        viewModelScope.launch {
            try {
                Log.d("NotificationViewModel", "🔄 Fixing notifications with empty recipientId for user: $userId (LOCAL STORAGE ONLY)")
                
                val allNotifications = localStorageManager.getAllNotifications()
                val emptyRecipientNotifications = allNotifications.filter { it.recipientId.isEmpty() }
                
                if (emptyRecipientNotifications.isNotEmpty()) {
                    Log.d("NotificationViewModel", "📋 Found ${emptyRecipientNotifications.size} notifications with empty recipientId, fixing...")
                    
                    // Update each notification to assign to current user in local storage
                    emptyRecipientNotifications.forEach { notification ->
                        try {
                            // Create updated notification with recipientId
                            val updatedNotification = notification.copy(recipientId = userId)
                            localStorageManager.saveNotification(updatedNotification)
                            // Delete the old one
                            localStorageManager.deleteNotification(notification.id)
                            Log.d("NotificationViewModel", "✅ Fixed notification: ${notification.title}")
                        } catch (e: Exception) {
                            Log.e("NotificationViewModel", "❌ Failed to fix notification ${notification.id}: ${e.message}")
                        }
                    }
                    
                    // Reload notifications
                    loadNotifications(userId)
                } else {
                    Log.d("NotificationViewModel", "📋 No notifications with empty recipientId found")
                }
                
            } catch (e: Exception) {
                Log.e("NotificationViewModel", "❌ Error fixing empty recipient notifications: ${e.message}")
                _error.value = "Failed to fix notifications: ${e.message}"
            }
        }
    }
} 