package com.deeksha.avr.utils

import android.util.Log
import com.deeksha.avr.model.Notification

/**
 * Handles navigation for notifications based on the screen type from index.js
 * Maps screen types to appropriate navigation actions
 */
object NotificationNavigationHandler {
    
    /**
     * Handles navigation when a notification is clicked
     * @param notification The notification that was clicked
     * @param onNavigateToChat Callback to navigate to chat screen (projectId, chatId, otherUserName)
     * @param onNavigateToExpense Callback to navigate to expense detail (expenseId)
     * @param onNavigateToPendingApprovals Callback to navigate to pending approvals (projectId)
     * @param onNavigateToProjectReview Callback to navigate to project review (projectId)
     * @param onNavigateToProjectDashboard Callback to navigate to project dashboard (projectId)
     * @param onDeleteNotification Callback to delete notification from local storage (notificationId)
     * @param onDismiss Callback to dismiss the notification popup
     */
    fun handleNotificationNavigation(
        notification: Notification,
        onNavigateToChat: (String, String, String) -> Unit = { _, _, _ -> },
        onNavigateToExpense: (String) -> Unit = { _ -> },
        onNavigateToPendingApprovals: (String) -> Unit = { _ -> },
        onNavigateToProjectReview: (String) -> Unit = { _ -> },
        onNavigateToProjectDashboard: (String) -> Unit = { _ -> },
        onDeleteNotification: (String) -> Unit = { _ -> },
        onDismiss: () -> Unit = {}
    ) {
        val screen = notification.navigationTarget.trim()
        val projectId = notification.projectId.trim()
        // For chat notifications, relatedId contains chatId
        // For expense notifications, relatedId contains expenseId
        val relatedId = notification.relatedId.trim()
        
        Log.d("NotificationNavigation", "🔔 Handling navigation for notification: ${notification.title}")
        Log.d("NotificationNavigation", "   Screen: '$screen', ProjectId: '$projectId', RelatedId: '${notification.relatedId}'")
        
        // Delete notification from local storage when clicked
        onDeleteNotification(notification.id)
        Log.d("NotificationNavigation", "   🗑️ Deleted notification from local storage: ${notification.id}")
        
        // Map screen types from index.js to navigation actions
        when {
            // Chat notifications
            screen == "chat_detail" || screen == "chat_screen" || 
            notification.type.name.contains("CHAT", ignoreCase = true) -> {
                if (projectId.isNotEmpty() && relatedId.isNotEmpty()) {
                    // relatedId contains chatId for chat notifications
                    val chatId = relatedId
                    // Extract otherUserName from notification message or use default
                    val otherUserName = extractUserNameFromMessage(notification.message) ?: "User"
                    Log.d("NotificationNavigation", "   → Navigating to Chat: projectId=$projectId, chatId=$chatId")
                    onNavigateToChat(projectId, chatId, otherUserName)
                    onDismiss()
                } else if (projectId.isNotEmpty()) {
                    // Navigate to chat list if chatId is not available
                    Log.d("NotificationNavigation", "   → Navigating to Project Dashboard (chat list): projectId=$projectId")
                    onNavigateToProjectDashboard(projectId)
                    onDismiss()
                }
            }
            
            // Expense notifications
            screen == "expense_detail" || screen == "expense_review" ||
            notification.type.name.contains("EXPENSE", ignoreCase = true) -> {
                if (relatedId.isNotEmpty()) {
                    // relatedId contains expenseId for expense notifications
                    val expenseId = relatedId
                    Log.d("NotificationNavigation", "   → Navigating to Expense: expenseId=$expenseId")
                    onNavigateToExpense(expenseId)
                    onDismiss()
                } else if (projectId.isNotEmpty()) {
                    // Navigate to pending approvals if expenseId is not available
                    Log.d("NotificationNavigation", "   → Navigating to Pending Approvals: projectId=$projectId")
                    onNavigateToPendingApprovals(projectId)
                    onDismiss()
                }
            }
            
            // Project review notifications
            screen == "project_review" -> {
                if (projectId.isNotEmpty()) {
                    Log.d("NotificationNavigation", "   → Navigating to Project Review: projectId=$projectId")
                    onNavigateToProjectReview(projectId)
                    onDismiss()
                }
            }
            
            // Project detail/dashboard notifications
            screen == "project_detail" || screen == "project_creation" ||
            screen.isEmpty() || screen == "project_detail" -> {
                if (projectId.isNotEmpty()) {
                    Log.d("NotificationNavigation", "   → Navigating to Project Dashboard: projectId=$projectId")
                    onNavigateToProjectDashboard(projectId)
                    onDismiss()
                }
            }
            
            // Pending approvals
            screen.contains("pending", ignoreCase = true) || 
            notification.type.name.contains("PENDING", ignoreCase = true) ||
            notification.type.name.contains("APPROVAL", ignoreCase = true) -> {
                if (projectId.isNotEmpty()) {
                    Log.d("NotificationNavigation", "   → Navigating to Pending Approvals: projectId=$projectId")
                    onNavigateToPendingApprovals(projectId)
                    onDismiss()
                }
            }
            
            // Default: navigate to project dashboard if projectId is available
            else -> {
                if (projectId.isNotEmpty()) {
                    Log.d("NotificationNavigation", "   → Default navigation to Project Dashboard: projectId=$projectId")
                    onNavigateToProjectDashboard(projectId)
                    onDismiss()
                } else {
                    Log.w("NotificationNavigation", "   ⚠️ No navigation available - missing projectId")
                }
            }
        }
    }
    
    /**
     * Extracts user name from notification message
     * Example: "Admin sent: Hi" -> "Admin"
     */
    private fun extractUserNameFromMessage(message: String): String? {
        return try {
            val parts = message.split(" sent:")
            if (parts.isNotEmpty()) {
                parts[0].trim()
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}

