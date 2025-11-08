package com.deeksha.avr.service

import android.util.Log
import com.deeksha.avr.model.Notification
import com.deeksha.avr.model.NotificationType
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.User
import com.deeksha.avr.repository.NotificationRepository
import com.deeksha.avr.repository.ProjectRepository
import com.deeksha.avr.repository.AuthRepository
import com.deeksha.avr.repository.TemporaryApproverRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationService @Inject constructor(
    private val notificationRepository: NotificationRepository,
    private val authRepository: AuthRepository,
    private val projectRepository: ProjectRepository,
    private val firestore: FirebaseFirestore
) {
    
    /**
     * Send expense submission notification to project approvers and production heads
     */
    suspend fun sendExpenseSubmissionNotification(
        projectId: String,
        expenseId: String,
        submittedBy: String,
        amount: Double,
        category: String,
        budgetExceeded: Boolean = false
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending expense submission notification for project: $projectId, expense: $expenseId")
            
            // Get project details from correct path: customers/{customerId}/Projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("NotificationService", "❌ Project not found: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            val projectData = projectDoc.data ?: return Result.failure(Exception("Project data is null"))
            val projectName = projectData["name"] as? String ?: "Unknown Project"
            val approverIds = projectData["approverIds"] as? List<String> ?: emptyList()
            val productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList()
            val managerId = projectData["managerId"] as? String ?: ""
            val managerIds = projectData["managerIds"] as? List<String> ?: emptyList()
            
            Log.d("NotificationService", "📋 Project: $projectName")
            Log.d("NotificationService", "📋 Project approverIds: $approverIds")
            Log.d("NotificationService", "📋 Project productionHeadIds: $productionHeadIds")
            Log.d("NotificationService", "📋 Project managerId: $managerId")
            
            // Get all users to find approvers and production heads
            val allUsers = authRepository.getAllUsers()
            Log.d("NotificationService", "📋 Total users found: ${allUsers.size}")
            
            // Collect approver and production head IDs
            val approverIdsList = mutableListOf<String>()
            val productionHeadIdsList = mutableListOf<String>()

            // Add project-specific approvers
            // approverIds can be phone numbers or UIDs - need to check both
            approverIds.forEach { approverId ->
                Log.d("NotificationService", "🔍 Checking approver ID: $approverId")
                
                // First try to find by phone number (most common)
                var user = allUsers.find { it.phone == approverId }
                
                // If not found by phone, try by UID
                if (user == null) {
                    user = allUsers.find { it.uid == approverId }
                }
                
                if (user != null && user.role == com.deeksha.avr.model.UserRole.APPROVER) {
                    // Use phone number as recipientId for notifications
                    val phoneNumber = user.phone
                    if (!phoneNumber.isNullOrEmpty() && !approverIdsList.contains(phoneNumber)) {
                        approverIdsList.add(phoneNumber)
                        Log.d("NotificationService", "✅ Added approver: ${user.name} (Phone: $phoneNumber, UID: ${user.uid})")
                    } else {
                        Log.w("NotificationService", "⚠️ Approver ${user.name} has no phone number or already in list")
                    }
                } else {
                    Log.w("NotificationService", "⚠️ User not found or not approver: $approverId")
                }
            }
            
            // Add project-specific production heads
            // productionHeadIds can be phone numbers or UIDs - need to check both
            productionHeadIds.forEach { productionHeadId ->
                Log.d("NotificationService", "🔍 Checking production head ID: $productionHeadId")
                
                // First try to find by phone number
                var user = allUsers.find { it.phone == productionHeadId }
                
                // If not found by phone, try by UID
                if (user == null) {
                    user = allUsers.find { it.uid == productionHeadId }
                }
                
                if (user != null && user.role == com.deeksha.avr.model.UserRole.PRODUCTION_HEAD) {
                    // Use phone number as recipientId for notifications
                    val phoneNumber = user.phone
                    if (!phoneNumber.isNullOrEmpty() && !productionHeadIdsList.contains(phoneNumber)) {
                        productionHeadIdsList.add(phoneNumber)
                        Log.d("NotificationService", "✅ Added production head: ${user.name} (Phone: $phoneNumber, UID: ${user.uid})")
                    } else {
                        Log.w("NotificationService", "⚠️ Production head ${user.name} has no phone number or already in list")
                    }
                } else {
                    Log.w("NotificationService", "⚠️ User not found or not production head: $productionHeadId")
                }
            }
            
            // Add project manager as approver if not already included
            if (managerId.isNotEmpty()) {
                Log.d("NotificationService", "🔍 Checking manager ID: $managerId")
                
                // First try to find by phone number
                var manager = allUsers.find { it.phone == managerId }
                
                // If not found by phone, try by UID
                if (manager == null) {
                    manager = allUsers.find { it.uid == managerId }
                }
                
                if (manager != null && manager.role == com.deeksha.avr.model.UserRole.APPROVER) {
                    val phoneNumber = manager.phone
                    if (!phoneNumber.isNullOrEmpty() && !approverIdsList.contains(phoneNumber)) {
                        approverIdsList.add(phoneNumber)
                        Log.d("NotificationService", "✅ Added manager as approver: ${manager.name} (Phone: $phoneNumber, UID: ${manager.uid})")
                    }
                } else {
                    Log.w("NotificationService", "⚠️ Manager not found or not approver: $managerId")
                }
            }
            
            // Also check managerIds (plural) - list of managers
            managerIds.forEach { managerId ->
                if (managerId.isNotEmpty()) {
                    Log.d("NotificationService", "🔍 Checking manager ID from list: $managerId")
                    
                    // First try to find by phone number
                    var manager = allUsers.find { it.phone == managerId }
                    
                    // If not found by phone, try by UID
                    if (manager == null) {
                        manager = allUsers.find { it.uid == managerId }
                    }
                    
                    if (manager != null && manager.role == com.deeksha.avr.model.UserRole.APPROVER) {
                        val phoneNumber = manager.phone
                        if (!phoneNumber.isNullOrEmpty() && !approverIdsList.contains(phoneNumber)) {
                            approverIdsList.add(phoneNumber)
                            Log.d("NotificationService", "✅ Added manager from list as approver: ${manager.name} (Phone: $phoneNumber)")
                        }
                    }
                }
            }
            
            Log.d("NotificationService", "📋 Final: ${approverIdsList.size} approvers and ${productionHeadIdsList.size} production heads")
            
            // Check for temporary approver
            val temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String
            if (!temporaryApproverPhone.isNullOrEmpty()) {
                val tempApproverUser = allUsers.find { it.phone == temporaryApproverPhone }
                if (tempApproverUser?.role == com.deeksha.avr.model.UserRole.APPROVER && 
                    !approverIdsList.contains(temporaryApproverPhone)) {
                    approverIdsList.add(temporaryApproverPhone)
                    Log.d("NotificationService", "✅ Added temporary approver: ${tempApproverUser.name} ($temporaryApproverPhone)")
                }
            }
            
            // Check tempApproverID (legacy field)
            val tempApproverID = projectData["tempApproverID"] as? String
            if (!tempApproverID.isNullOrEmpty()) {
                val tempApproverUser = allUsers.find { it.uid == tempApproverID || it.phone == tempApproverID }
                if (tempApproverUser?.role == com.deeksha.avr.model.UserRole.APPROVER) {
                    val phoneNumber = tempApproverUser.phone
                    if (!phoneNumber.isNullOrEmpty() && !approverIdsList.contains(phoneNumber)) {
                        approverIdsList.add(phoneNumber)
                        Log.d("NotificationService", "✅ Added temporary approver (legacy): ${tempApproverUser.name} ($phoneNumber)")
                    }
                }
            }
            
            // If no approvers or production heads found, log a warning
            if (approverIdsList.isEmpty() && productionHeadIdsList.isEmpty()) {
                Log.w("NotificationService", "⚠️ No approvers or production heads found for project: $projectName")
                Log.w("NotificationService", "⚠️ This means notifications won't be sent to anyone!")
                
                // Fallback: Send to all approvers and production heads if project-specific ones are not set
                Log.d("NotificationService", "🔄 Using fallback: sending to all approvers and production heads")
                
                allUsers.forEach { user ->
                    when (user.role) {
                        com.deeksha.avr.model.UserRole.APPROVER -> {
                            val phoneNumber = user.phone
                            if (!phoneNumber.isNullOrEmpty() && !approverIdsList.contains(phoneNumber)) {
                                approverIdsList.add(phoneNumber)
                                Log.d("NotificationService", "✅ Added fallback approver: ${user.name} ($phoneNumber)")
                            }
                        }
                        com.deeksha.avr.model.UserRole.PRODUCTION_HEAD -> {
                            val phoneNumber = user.phone
                            if (!phoneNumber.isNullOrEmpty() && !productionHeadIdsList.contains(phoneNumber)) {
                                productionHeadIdsList.add(phoneNumber)
                                Log.d("NotificationService", "✅ Added fallback production head: ${user.name} ($phoneNumber)")
                            }
                        }
                        else -> {}
                    }
                }
                
                Log.d("NotificationService", "📋 After fallback: ${approverIdsList.size} approvers and ${productionHeadIdsList.size} production heads")
            }
            
            // Send notifications to approvers only if budget is NOT exceeded
            if (!budgetExceeded) {
                approverIdsList.forEach { approverId ->
                    if (approverId.isNotEmpty()) {


                        val notification = Notification(
                            recipientId = approverId,
                            recipientRole = "APPROVER",
                            title = "New Expense Submitted",
                            message = "New expense of ₹${String.format("%.2f", amount)} submitted by $submittedBy in ${projectName} (Category: $category)",
                            type = NotificationType.EXPENSE_SUBMITTED,
                            projectId = projectId,
                            projectName = projectName,
                            relatedId = expenseId,
                            actionRequired = true,
                            navigationTarget = "pending_approvals/$projectId"
                        )

                        notificationRepository.createNotification(notification).onSuccess { notificationId ->
                            Log.d("NotificationService", "✅ Sent notification to approver $approverId: $notificationId")
                        }.onFailure { error ->
                            Log.e("NotificationService", "❌ Failed to send notification to approver $approverId: ${error.message}")
                        }
                    } else {
                        Log.w("NotificationService", "⚠️ Skipping notification for empty approver ID")
                    }
                }
            } else {
                Log.d("NotificationService", "⚠️ Budget exceeded - skipping notifications to approvers, sending only to Production Head")
            }

            // Send notifications to production heads (always, but with special message if budget exceeded)
            productionHeadIdsList.forEach { productionHeadId ->
                if (productionHeadId.isNotEmpty()) {
                    val message = if (budgetExceeded) {
                        "Budget exceeded: New expense of ₹${String.format("%.2f", amount)} submitted by $submittedBy in ${projectName} (Category: $category) - Requires your approval"
                    } else {
                        "New expense of ₹${String.format("%.2f", amount)} submitted by $submittedBy in ${projectName} (Category: $category)"
                    }
                    
                    val notification = Notification(
                        recipientId = productionHeadId,
                        recipientRole = "PRODUCTION_HEAD",
                        title = if (budgetExceeded) "Budget Exceeded - Expense Requires Approval" else "New Expense Submitted",
                        message = message,
                        type = NotificationType.EXPENSE_SUBMITTED,
                        projectId = projectId,
                        projectName = projectName,
                        relatedId = expenseId,
                        actionRequired = true,
                        navigationTarget = "pending_approvals/$projectId"
                    )
                    
                    notificationRepository.createNotification(notification).onSuccess { notificationId ->
                        Log.d("NotificationService", "✅ Sent notification to production head $productionHeadId: $notificationId")
                    }.onFailure { error ->
                        Log.e("NotificationService", "❌ Failed to send notification to production head $productionHeadId: ${error.message}")
                    }
                } else {
                    Log.w("NotificationService", "⚠️ Skipping notification for empty production head ID")
                }
            }
            
            // This service focuses on storing notifications in Firestore
            
            Log.d("NotificationService", "✅ Successfully sent expense submission notifications")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending expense submission notification: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Send expense approval/rejection notification to the user who submitted the expense
     */
    suspend fun sendExpenseStatusNotification(
        expenseId: String,
        projectId: String,
        submittedByUserId: String,
        isApproved: Boolean,
        amount: Double,
        reviewerName: String,
        comments: String = ""
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending expense status notification for expense: $expenseId")
            Log.d("NotificationService", "📋 Submitted by user ID: $submittedByUserId")
            Log.d("NotificationService", "📋 Reviewer name: $reviewerName")
            Log.d("NotificationService", "📋 Amount: $amount")
            Log.d("NotificationService", "📋 Is approved: $isApproved")
            
            // Get project details from correct path: customers/{customerId}/Projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("NotificationService", "❌ Project not found: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            val projectData = projectDoc.data ?: return Result.failure(Exception("Project data is null"))
            val projectName = projectData["name"] as? String ?: "Unknown Project"
            
            // Get user details to include in notification
            val allUsers = authRepository.getAllUsers()
            val submittedByUser = allUsers.find { it.uid == submittedByUserId }
            val submittedByUserName = submittedByUser?.name ?: "User"
            
            // Get user's phoneNumber as recipientId (notifications use phoneNumber, not UID)
            val recipientId = submittedByUser?.phone ?: submittedByUserId
            Log.d("NotificationService", "📋 Found user: $submittedByUserName (UID: $submittedByUserId, Phone: $recipientId)")
            
            // Validate that recipient ID is not empty
            if (recipientId.isEmpty()) {
                Log.e("NotificationService", "❌ Cannot send notification: recipient phone number is empty")
                return Result.failure(Exception("Recipient phone number is empty"))
            }
            
            // Create more detailed notification message
            val notificationTitle = if (isApproved) "✅ Expense Approved" else "❌ Expense Rejected"
            val notificationMessage = if (isApproved) {
                "Your expense of ₹${String.format("%.2f", amount)} in ${projectName} has been approved by $reviewerName"
            } else {
                val baseMessage = "Your expense of ₹${String.format("%.2f", amount)} in ${projectName} has been rejected by $reviewerName"
                if (comments.isNotEmpty()) {
                    "$baseMessage - Reason: $comments"
                } else {
                    baseMessage
                }
            }
            
            Log.d("NotificationService", "📋 Notification title: $notificationTitle")
            Log.d("NotificationService", "📋 Notification message: $notificationMessage")
            
            val notification = Notification(
                recipientId = recipientId,
                recipientRole = "USER",
                title = notificationTitle,
                message = notificationMessage,
                type = if (isApproved) NotificationType.EXPENSE_APPROVED else NotificationType.EXPENSE_REJECTED,
                projectId = projectId,
                projectName = projectName,
                relatedId = expenseId,
                actionRequired = false, // User doesn't need to take action, just informational
                navigationTarget = "expense_list/$projectId" // Navigate to expense list for the specific project
            )
            
            notificationRepository.createNotification(notification).onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Successfully sent expense status notification to $submittedByUserName: $notificationId")
                Log.d("NotificationService", "✅ Notification details: title='$notificationTitle', message='$notificationMessage'")
                Log.d("NotificationService", "✅ Navigation target: ${notification.navigationTarget}")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send expense status notification to $submittedByUserId: ${error.message}")
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending expense status notification: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    /**
     * Send project assignment notification
     */
    suspend fun sendProjectAssignmentNotification(
        projectId: String,
        userId: String,
        assignedRole: String
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending project assignment notification for user: $userId")
            
            // Get project details from correct path: customers/{customerId}/Projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("NotificationService", "❌ Project not found: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            val projectData = projectDoc.data ?: return Result.failure(Exception("Project data is null"))
            val projectName = projectData["name"] as? String ?: "Unknown Project"
            
            // Get user details
            val user = authRepository.getAllUsers().find { it.uid == userId }
            if (user == null) {
                Log.e("NotificationService", "❌ User not found: $userId")
                return Result.failure(Exception("User not found"))
            }
            
            val notification = Notification(
                recipientId = userId,
                recipientRole = user.role.name,
                title = "New Project Assignment",
                message = "You have been assigned as $assignedRole to project: ${projectName}",
                type = NotificationType.PROJECT_ASSIGNMENT,
                projectId = projectId,
                projectName = projectName,
                actionRequired = true,
                navigationTarget = when (user.role) {
                    com.deeksha.avr.model.UserRole.USER -> "user_project_dashboard/$projectId"
                    com.deeksha.avr.model.UserRole.APPROVER -> "approver_project_dashboard/$projectId"
                    com.deeksha.avr.model.UserRole.PRODUCTION_HEAD -> "production_head_project_dashboard/$projectId"
                    else -> "project_selection"
                }
            )
            
            notificationRepository.createNotification(notification).onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Sent project assignment notification: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send project assignment notification: ${error.message}")
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending project assignment notification: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Send pending approval notification to production heads
     */
    suspend fun sendPendingApprovalNotification(
        projectId: String,
        pendingCount: Int
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending pending approval notification for project: $projectId")
            
            // Get project details from correct path: customers/{customerId}/Projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("NotificationService", "❌ Project not found: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            val projectData = projectDoc.data ?: return Result.failure(Exception("Project data is null"))
            val projectName = projectData["name"] as? String ?: "Unknown Project"
            val productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList()
            
            // Get all users to find production heads
            val allUsers = authRepository.getAllUsers()
            
            // Send to project-specific production heads
            productionHeadIds.forEach { productionHeadId ->
                val user = allUsers.find { it.uid == productionHeadId }
                if (user?.role == com.deeksha.avr.model.UserRole.PRODUCTION_HEAD) {
                    val notification = Notification(
                        recipientId = productionHeadId,
                        recipientRole = "PRODUCTION_HEAD",
                        title = "Pending Approvals",
                        message = "$pendingCount expenses awaiting approval in ${projectName}",
                        type = NotificationType.PENDING_APPROVAL,
                        projectId = projectId,
                        projectName = projectName,
                        actionRequired = true,
                        navigationTarget = "pending_approvals/$projectId"
                    )
                    
                    notificationRepository.createNotification(notification).onSuccess { notificationId ->
                        Log.d("NotificationService", "✅ Sent pending approval notification to production head $productionHeadId: $notificationId")
                    }.onFailure { error ->
                        Log.e("NotificationService", "❌ Failed to send pending approval notification to production head $productionHeadId: ${error.message}")
                    }
                }
            }
            
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending pending approval notification: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Send a generic notification
     */
    suspend fun sendNotification(notification: Notification): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending notification: ${notification.title}")
            Log.d("NotificationService", "📋 Notification details:")
            Log.d("NotificationService", "   - recipientId: ${notification.recipientId}")
            Log.d("NotificationService", "   - recipientRole: ${notification.recipientRole}")
            Log.d("NotificationService", "   - type: ${notification.type}")
            Log.d("NotificationService", "   - projectId: ${notification.projectId}")
            
            val result = notificationRepository.createNotification(notification)
            
            result.onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Notification created successfully: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to create notification: ${error.message}")
            }
            
            // Convert Result<String> to Result<Unit>
            if (result.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending notification: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Send delegation change notification to approver
     */
    suspend fun sendDelegationChangeNotification(
        approverId: String,
        approverPhone: String,
        projectId: String,
        projectName: String,
        changeDescription: String,
        changedBy: String
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending delegation change notification to: $approverPhone")
            
            val result = notificationRepository.createDelegationChangeNotification(
                approverId = approverId,
                approverPhone = approverPhone,
                projectId = projectId,
                projectName = projectName,
                changeDescription = changeDescription,
                changedBy = changedBy
            )
            
            result.onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Delegation change notification sent successfully: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send delegation change notification: ${error.message}")
            }
            
            // Convert Result<String> to Result<Unit>
            if (result.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending delegation change notification: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Send temporary approver assignment notification with accept/reject actions
     */
    suspend fun sendTemporaryApproverAssignmentNotification(
        projectId: String,
        approverId: String,
        approverName: String,
        approverPhone: String,
        assignedByName: String,
        startDate: Timestamp,
        expiringDate: Timestamp?
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending temporary approver assignment notification")
            Log.d("NotificationService", "📋 To: $approverName ($approverPhone)")
            Log.d("NotificationService", "📋 Project ID: $projectId")
            Log.d("NotificationService", "📋 Approver ID: $approverId")
            
            // Get project details
            val projectDoc = firestore.collection("projects").document(projectId).get().await()
            if (!projectDoc.exists()) {
                Log.e("NotificationService", "❌ Project not found: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            val projectData = projectDoc.data ?: return Result.failure(Exception("Project data is null"))
            val projectName = projectData["name"] as? String ?: "Unknown Project"
            
            // Format dates
            val dateFormat = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())
            val startDateStr = dateFormat.format(startDate.toDate())
            val expiryDateStr = expiringDate?.let { dateFormat.format(it.toDate()) } ?: "Ongoing"
            
            // Create notification as informational only (no accept/reject actions)
            val notification = Notification(
                recipientId = approverPhone, // Use phone number to match user's phone
                recipientRole = "APPROVER",
                title = "Temporary Approver Assignment",
                message = "$assignedByName has assigned you as a temporary approver for '$projectName' from $startDateStr to $expiryDateStr.",
                type = NotificationType.TEMPORARY_APPROVER_ASSIGNMENT,
                projectId = projectId,
                projectName = projectName,
                relatedId = approverId, // Store approver ID for reference
                actionRequired = false, // Changed to false - no accept/reject buttons
                navigationTarget = "approver_project_dashboard/$projectId"
            )
            
            Log.d("NotificationService", "📋 Creating notification:")
            Log.d("NotificationService", "   - Title: ${notification.title}")
            Log.d("NotificationService", "   - Message: ${notification.message}")
            Log.d("NotificationService", "   - Action Required: ${notification.actionRequired}")
            
            val result = notificationRepository.createNotification(notification)
            
            result.onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Temporary approver assignment notification sent successfully: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send temporary approver assignment notification: ${error.message}")
            }
            
            // Convert Result<String> to Result<Unit>
            if (result.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending temporary approver assignment notification: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    /**
     * Send notification about delegation expiry to the user
     */
    suspend fun sendDelegationExpiryNotification(
        projectId: String,
        projectName: String,
        approverId: String,
        approverName: String,
        approverPhone: String
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending delegation expiry notification")
            Log.d("NotificationService", "📋 To: $approverName ($approverPhone)")
            Log.d("NotificationService", "📋 Project: $projectName")
            
            // Create notification about delegation expiry
            val notification = Notification(
                recipientId = approverPhone, // Use phone number to match user's phone
                recipientRole = "APPROVER",
                title = "Delegation Expired",
                message = "Your temporary approver assignment for project '$projectName' has expired. You have been automatically removed from the project team.",
                type = NotificationType.DELEGATION_EXPIRED,
                projectId = projectId,
                projectName = projectName,
                relatedId = approverId,
                actionRequired = false, // No action required, just informational
                navigationTarget = "user_dashboard"
            )
            
            Log.d("NotificationService", "📋 Creating delegation expiry notification:")
            Log.d("NotificationService", "   - Title: ${notification.title}")
            Log.d("NotificationService", "   - Message: ${notification.message}")
            
            val result = notificationRepository.createNotification(notification)
            
            result.onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Delegation expiry notification sent successfully: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send delegation expiry notification: ${error.message}")
            }
            
            // Convert Result<String> to Result<Unit>
            if (result.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending delegation expiry notification: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    /**
     * Send notification about delegation removal to the approver
     */
    suspend fun sendDelegationRemovalNotification(
        approverId: String,
        approverPhone: String,
        projectId: String,
        projectName: String
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending delegation removal notification")
            Log.d("NotificationService", "📋 To: $approverPhone")
            Log.d("NotificationService", "📋 Project: $projectName")
            
            // Create notification about delegation removal
            val notification = Notification(
                recipientId = approverPhone, // Use phone number to match user's phone
                recipientRole = "APPROVER",
                title = "Delegation Removed",
                message = "Your temporary approver assignment for project '$projectName' has been removed by the production head.",
                type = NotificationType.DELEGATION_REMOVED,
                projectId = projectId,
                projectName = projectName,
                relatedId = approverId,
                actionRequired = false, // No action required, just informational
                navigationTarget = "user_dashboard"
            )
            
            Log.d("NotificationService", "📋 Creating delegation removal notification:")
            Log.d("NotificationService", "   - Title: ${notification.title}")
            Log.d("NotificationService", "   - Message: ${notification.message}")
            
            val result = notificationRepository.createNotification(notification)
            
            result.onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Delegation removal notification sent successfully: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send delegation removal notification: ${error.message}")
            }
            
            // Convert Result<String> to Result<Unit>
            if (result.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending delegation removal notification: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    /**
     * Send confirmation notification to approver about their response (accept/reject)
     */
    suspend fun sendDelegationResponseConfirmation(
        approverId: String,
        approverPhone: String,
        projectId: String,
        projectName: String,
        isAccepted: Boolean,
        responseMessage: String
    ): Result<Unit> {
        return try {
            Log.d("NotificationService", "🔄 Sending delegation response confirmation")
            Log.d("NotificationService", "📋 To: $approverPhone")
            Log.d("NotificationService", "📋 Project: $projectName")
            Log.d("NotificationService", "📋 Response: ${if (isAccepted) "Accepted" else "Rejected"}")
            
            val action = if (isAccepted) "accepted" else "rejected"
            val title = if (isAccepted) "Delegation Accepted" else "Delegation Rejected"
            val message = if (responseMessage.isNotEmpty()) {
                "You have $action the temporary approver assignment for project '$projectName'. Your response: \"$responseMessage\""
            } else {
                "You have $action the temporary approver assignment for project '$projectName'."
            }
            
            // Create notification about delegation response
            val notification = Notification(
                recipientId = approverPhone, // Use phone number to match user's phone
                recipientRole = "APPROVER",
                title = title,
                message = message,
                type = NotificationType.DELEGATION_RESPONSE,
                projectId = projectId,
                projectName = projectName,
                relatedId = approverId,
                actionRequired = false, // No action required, just confirmation
                navigationTarget = if (isAccepted) "approver_project_dashboard/$projectId" else "user_dashboard"
            )
            
            Log.d("NotificationService", "📋 Creating delegation response confirmation:")
            Log.d("NotificationService", "   - Title: ${notification.title}")
            Log.d("NotificationService", "   - Message: ${notification.message}")
            
            val result = notificationRepository.createNotification(notification)
            
            result.onSuccess { notificationId ->
                Log.d("NotificationService", "✅ Delegation response confirmation sent successfully: $notificationId")
            }.onFailure { error ->
                Log.e("NotificationService", "❌ Failed to send delegation response confirmation: ${error.message}")
            }
            
            // Convert Result<String> to Result<Unit>
            if (result.isSuccess) {
                Result.success(Unit)
            } else {
                Result.failure(result.exceptionOrNull() ?: Exception("Unknown error"))
            }
        } catch (e: Exception) {
            Log.e("NotificationService", "❌ Error sending delegation response confirmation: ${e.message}")
            e.printStackTrace()
            Result.failure(e)
        }
    }
} 