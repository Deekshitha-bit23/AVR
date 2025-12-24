package com.deeksha.avr.repository

import android.util.Log
import com.deeksha.avr.model.Chat
import com.deeksha.avr.model.ChatMember
import com.deeksha.avr.model.Message
import com.deeksha.avr.model.ExpenseChat
import com.deeksha.avr.model.Notification
import com.deeksha.avr.model.NotificationType
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.User
import com.deeksha.avr.model.UserRole
import com.deeksha.avr.repository.NotificationRepository
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject
import javax.inject.Singleton
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.deeksha.avr.utils.NotificationLocalStorageManager

@Singleton
class ChatRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val notificationRepository: NotificationRepository,
    private val projectRepository: ProjectRepository,
    @ApplicationContext private val context: Context
) {
    private val usersCollection = firestore.collection("users")
    // Note: projectsCollection is deprecated - use projectRepository.getProjectDocument() instead
    private val projectsCollection = firestore.collection("projects")
    
    // Helper functions to get subcollections
    // These now work with the new structure: customers/{customerId}/Projects/{projectId}/chats
    private suspend fun getChatsCollection(projectId: String): com.google.firebase.firestore.CollectionReference {
        // Find customer ID for this project
        val customerId = projectRepository.findCustomerIdForProject(projectId)
        if (customerId != null) {
            return firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("chats")
        } else {
            // Fallback to old structure for backward compatibility
            Log.w("ChatRepository", "⚠️ Could not find customer for project: $projectId, using fallback path")
            return projectsCollection.document(projectId).collection("chats")
        }
    }
    
    private suspend fun getMessagesCollection(projectId: String, chatId: String): com.google.firebase.firestore.CollectionReference {
        // Find customer ID for this project
        val customerId = projectRepository.findCustomerIdForProject(projectId)
        if (customerId != null) {
            return firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("chats")
                .document(chatId)
                .collection("messages")
        } else {
            // Fallback to old structure for backward compatibility
            Log.w("ChatRepository", "⚠️ Could not find customer for project: $projectId, using fallback path")
            return projectsCollection.document(projectId).collection("chats").document(chatId).collection("messages")
        }
    }
    
    // Get expenseChats collection reference for expenses/{expenseId}/expenseChats
    private suspend fun getExpenseChatsCollection(projectId: String, expenseId: String): com.google.firebase.firestore.CollectionReference {
        // Find customer ID for this project
        val customerId = projectRepository.findCustomerIdForProject(projectId)
        if (customerId != null) {
            return firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("expenses")
                .document(expenseId)
                .collection("expenseChats")
        } else {
            // Fallback to old structure for backward compatibility
            Log.w("ChatRepository", "⚠️ Could not find customer for project: $projectId, using fallback path")
            return projectsCollection.document(projectId).collection("expenses").document(expenseId).collection("expenseChats")
        }
    }

    // Get all team members for a specific project
    suspend fun getProjectTeamMembers(projectId: String, currentUserId: String): List<ChatMember> {
        return try {
            Log.d("ChatRepository", "Fetching team members for project: $projectId, currentUserId: $currentUserId")
            
            // Get project from correct path: customers/{customerId}/Projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("ChatRepository", "Project document does not exist: $projectId")
                return emptyList()
            }
            
            val projectData = projectDoc.toObject(Project::class.java)
            if (projectData == null) {
                Log.e("ChatRepository", "Failed to parse project data")
                return emptyList()
            }
            
            // Get raw document data to see all fields
            val rawProjectData = projectDoc.data
            Log.d("ChatRepository", "📋 Raw project document keys: ${rawProjectData?.keys}")
            Log.d("ChatRepository", "📋 Raw project data - managerIds: ${rawProjectData?.get("managerIds")}")
            Log.d("ChatRepository", "📋 Raw project data - approverIds: ${rawProjectData?.get("approverIds")}")
            Log.d("ChatRepository", "📋 Raw project data - managerId: ${rawProjectData?.get("managerId")}")
            Log.d("ChatRepository", "📋 Raw project data - BusinessHeadIds: ${rawProjectData?.get("BusinessHeadIds")}")
            
            // Check both managerIds (new field) and approverIds (legacy field)
            val managerIds = projectData.managerIds ?: emptyList()
            val approverIds = projectData.approverIds ?: emptyList()
            val BusinessHeadIds = projectData.BusinessHeadIds ?: emptyList()
            val managerId = projectData.managerId ?: ""
            
            // Combine managerIds and approverIds (approvers/managers are the same)
            val allApproverIds = (managerIds + approverIds).distinct()
            
            Log.d("ChatRepository", "Project data - ManagerIds: ${managerIds.size} ($managerIds), " +
                    "ApproverIds (legacy): ${approverIds.size} ($approverIds), " +
                    "Combined Approvers: ${allApproverIds.size} ($allApproverIds), " +
                    "Production Heads: ${BusinessHeadIds.size} ($BusinessHeadIds), " +
                    "Team Members: ${projectData.teamMembers.size} (${projectData.teamMembers.take(3)}...), " +
                    "Manager (singular): $managerId")
            
            // Get current user's role and phone number to determine what to exclude
            var currentUserRole: UserRole? = null
            var currentUserPhone: String = currentUserId // Default to currentUserId (might be phone)
            var currentUserUid: String = currentUserId // Default to currentUserId (might be UID)
            
            try {
                // Try to get user by document ID first (UID)
                var currentUserDoc = usersCollection.document(currentUserId).get().await()
                var currentUserData = currentUserDoc.data
                
                // If not found by UID, try by phone number
                if (currentUserData == null || !currentUserDoc.exists()) {
                    val phoneQuery = usersCollection
                        .whereEqualTo("phoneNumber", currentUserId)
                        .limit(1)
                        .get()
                        .await()
                    
                    if (!phoneQuery.isEmpty) {
                        currentUserDoc = phoneQuery.documents.first()
                        currentUserData = currentUserDoc.data
                        currentUserUid = currentUserDoc.id
                        Log.d("ChatRepository", "Found current user by phone number: $currentUserId -> $currentUserUid")
                    } else {
                        // Try phone field
                        val phoneFieldQuery = usersCollection
                            .whereEqualTo("phone", currentUserId)
                            .limit(1)
                            .get()
                            .await()
                        
                        if (!phoneFieldQuery.isEmpty) {
                            currentUserDoc = phoneFieldQuery.documents.first()
                            currentUserData = currentUserDoc.data
                            currentUserUid = currentUserDoc.id
                            Log.d("ChatRepository", "Found current user by phone field: $currentUserId -> $currentUserUid")
                        }
                    }
                } else {
                    currentUserUid = currentUserDoc.id
                }
                
                if (currentUserData != null) {
                    val roleString = currentUserData["role"] as? String
                    currentUserRole = when (roleString?.uppercase()?.replace(" ", "_")) {
                        "APPROVER" -> UserRole.APPROVER
                        "BUSINESS_HEAD" -> UserRole.BUSINESS_HEAD
                        "ADMIN" -> UserRole.ADMIN
                        else -> UserRole.USER
                    }
                    currentUserPhone = currentUserData["phoneNumber"] as? String ?: currentUserData["phone"] as? String ?: currentUserId
                    Log.d("ChatRepository", "Current user - Role: $currentUserRole, Phone: $currentUserPhone, UID: $currentUserUid (from role string: $roleString)")
                }
            } catch (e: Exception) {
                Log.w("ChatRepository", "Could not check current user role: ${e.message}")
            }
            
            val allMemberIds = mutableSetOf<String>()
            
            // Add approvers/managers ONLY if current user is NOT an Approver
            // Approvers should see Production Head and Users, but NOT other Approvers
            if (currentUserRole != UserRole.APPROVER) {
                allMemberIds.addAll(allApproverIds)
                Log.d("ChatRepository", "Added ${allApproverIds.size} approvers/managers to member list (from managerIds + approverIds)")
            } else {
                Log.d("ChatRepository", "Current user is Approver - excluding approvers from list")
            }
            
            // Add production heads from project data ONLY if current user is NOT a Production Head
            // Production Heads should see Approvers and Users, but NOT other Production Heads
            if (currentUserRole != UserRole.BUSINESS_HEAD) {
                allMemberIds.addAll(BusinessHeadIds)
                Log.d("ChatRepository", "Added ${BusinessHeadIds.size} production heads to member list")
            } else {
                Log.d("ChatRepository", "Current user is Production Head - excluding production heads from list")
            }
            
            // Add team members (users) ONLY if current user is NOT a User
            // Users should see Production Head and Approvers, but NOT other Users
            if (currentUserRole != UserRole.USER) {
                allMemberIds.addAll(projectData.teamMembers)
                Log.d("ChatRepository", "Added ${projectData.teamMembers.size} team members (users) to member list")
            } else {
                Log.d("ChatRepository", "Current user is User - excluding users from list")
            }
            
            // Add manager (singular) if exists and not already in approver list
            // Managers are typically approvers, so handle based on role
            if (managerId.isNotEmpty() && managerId != currentUserId && !allApproverIds.contains(managerId)) {
                // Only add manager if current user is not an Approver (since manager is usually an approver)
                if (currentUserRole != UserRole.APPROVER) {
                    allMemberIds.add(managerId)
                    Log.d("ChatRepository", "Added manager (singular) to member list: $managerId")
                } else {
                    Log.d("ChatRepository", "Current user is Approver - excluding manager from list")
                }
            } else if (managerId.isNotEmpty() && allApproverIds.contains(managerId)) {
                Log.d("ChatRepository", "Manager $managerId already in approver list, skipping duplicate")
            }
            
            Log.d("ChatRepository", "Total unique member IDs before filtering: ${allMemberIds.size}")
            Log.d("ChatRepository", "Member IDs: $allMemberIds")
            Log.d("ChatRepository", "Current user ID to remove: $currentUserId")
            
            // Remove current user from the list (safety check)
            val removed = allMemberIds.remove(currentUserId)
            
            Log.d("ChatRepository", "Was current user removed? $removed")
            Log.d("ChatRepository", "Member IDs after removing current user: ${allMemberIds.size}")
            Log.d("ChatRepository", "Remaining member IDs: $allMemberIds")
            
            // Fetch user details and filter by role
            val members = mutableListOf<ChatMember>()
            for (userId in allMemberIds) {
                try {
                    Log.d("ChatRepository", "Fetching user details for: $userId (currentUserId=$currentUserId, match=${userId == currentUserId})")
                    
                    // Try to get user by document ID first (UID)
                    var userDoc = usersCollection.document(userId).get().await()
                    var userData = userDoc.data
                    var actualUserId = userId
                    
                    // If not found by UID, try to find by phone number
                    if (userData == null || !userDoc.exists()) {
                        Log.d("ChatRepository", "User not found by UID, trying phone number lookup: $userId")
                        val phoneQuery = usersCollection
                            .whereEqualTo("phoneNumber", userId)
                            .limit(1)
                            .get()
                            .await()
                        
                        if (!phoneQuery.isEmpty) {
                            userDoc = phoneQuery.documents.first()
                            userData = userDoc.data
                            actualUserId = userDoc.id
                            Log.d("ChatRepository", "Found user by phone number: $userId -> $actualUserId")
                        } else {
                            // Try phone field as well
                            val phoneFieldQuery = usersCollection
                                .whereEqualTo("phone", userId)
                                .limit(1)
                                .get()
                                .await()
                            
                            if (!phoneFieldQuery.isEmpty) {
                                userDoc = phoneFieldQuery.documents.first()
                                userData = userDoc.data
                                actualUserId = userDoc.id
                                Log.d("ChatRepository", "Found user by phone field: $userId -> $actualUserId")
                            }
                        }
                    }
                    
                    if (userData != null && userDoc.exists()) {
                        val deviceInfoData = userData["deviceInfo"] as? Map<*, *>
                        val isOnline = deviceInfoData?.get("isOnline") as? Boolean ?: false
                        val lastLoginAt = deviceInfoData?.get("lastLoginAt") as? Long ?: 0L
                        
                        val roleString = userData["role"] as? String
                        val userRole = when (roleString?.uppercase()?.replace(" ", "_")) {
                            "APPROVER" -> UserRole.APPROVER
                            "BUSINESS_HEAD" -> UserRole.BUSINESS_HEAD
                            "ADMIN" -> UserRole.ADMIN
                            else -> UserRole.USER
                        }
                        
                        // Get user's phone number for proper ID matching
                        val userPhone = userData["phoneNumber"] as? String ?: userData["phone"] as? String ?: ""
                        
                        // Exclude users with the same role as current user
                        if (currentUserRole != null && userRole == currentUserRole) {
                            Log.d("ChatRepository", "Skipping ${userData["name"]} - same role as current user ($currentUserRole)")
                            continue
                        }
                        
                        // Check if this is the current user by comparing both UID and phone
                        val isCurrentUser = (actualUserId == currentUserId) || 
                                          (userPhone == currentUserId) ||
                                          (userId == currentUserId)
                        
                        if (isCurrentUser) {
                            Log.w("ChatRepository", "Skipping current user: ${userData["name"]} (actualUserId=$actualUserId, phone=$userPhone, userId=$userId)")
                            continue
                        }
                        
                        // Use phone number as userId for chat operations (consistent with how chats are created)
                        val member = ChatMember(
                            userId = userPhone.ifEmpty { actualUserId }, // Prefer phone number for chat ID
                            name = userData["name"] as? String ?: "Unknown",
                            phone = userPhone,
                            role = userRole,
                            isOnline = isOnline,
                            lastSeen = lastLoginAt
                        )
                        
                        members.add(member)
                        Log.d("ChatRepository", "Added member: ${member.name} (${member.role}) with ID: ${member.userId}, phone: ${member.phone}")
                    } else {
                        Log.w("ChatRepository", "User data is null or document doesn't exist for userId: $userId")
                    }
                } catch (e: Exception) {
                    Log.e("ChatRepository", "Error fetching user $userId: ${e.message}", e)
                }
            }
            
            // Add Production Head by role if not already in the list AND current user is NOT a Production Head
            if (currentUserRole != UserRole.BUSINESS_HEAD) {
                val BusinessHead = getBusinessHeadByRole()
                if (BusinessHead != null) {
                    val BusinessHeadPhone = BusinessHead.phone
                    val BusinessHeadUserId = BusinessHead.userId
                    
                    // Check if this Production Head is the current user by comparing both phone and UID
                    val isCurrentUser = (BusinessHeadPhone == currentUserPhone) || 
                                      (BusinessHeadPhone == currentUserId) ||
                                      (BusinessHeadUserId == currentUserUid) ||
                                      (BusinessHeadUserId == currentUserId)
                    
                    // Also check if already in the member list
                    val alreadyInList = allMemberIds.contains(BusinessHeadPhone) || 
                                      allMemberIds.contains(BusinessHeadUserId) ||
                                      members.any { it.phone == BusinessHeadPhone || it.userId == BusinessHeadUserId }
                    
                    if (!isCurrentUser && !alreadyInList) {
                        // Use phone number as userId for chat operations (consistent with how chats are created)
                        val BusinessHeadMember = BusinessHead.copy(
                            userId = BusinessHeadPhone.ifEmpty { BusinessHeadUserId }
                        )
                        members.add(BusinessHeadMember)
                        Log.d("ChatRepository", "Added Production Head by role: ${BusinessHead.name} (${BusinessHead.role}) with phone: $BusinessHeadPhone, userId: $BusinessHeadUserId")
                    } else {
                        if (isCurrentUser) {
                            Log.d("ChatRepository", "Skipping Production Head - it's the current user (prodHeadPhone: $BusinessHeadPhone, prodHeadUID: $BusinessHeadUserId, currentUserPhone: $currentUserPhone, currentUserUID: $currentUserUid, currentUserId: $currentUserId)")
                        } else {
                            Log.d("ChatRepository", "Skipping Production Head - already in member list")
                        }
                    }
                }
            } else {
                Log.d("ChatRepository", "Current user is Production Head - not adding Production Head to list")
            }
            
            Log.d("ChatRepository", "Total members fetched: ${members.size}")
            members.sortedBy { it.name }
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error getting project team members: ${e.message}", e)
            emptyList()
        }
    }

    // Helper function to get the correct user ID for chat operations
    private suspend fun getChatUserId(userId: String): String {
        return try {
            // First try to get user by phone number
            val userByPhone = usersCollection.document(userId).get().await()
            if (userByPhone.exists()) {
                Log.d("ChatRepository", "Found user by phone number: $userId -> ${userByPhone.id}")
                return userByPhone.id
            }
            
            // If not found, try to find by phone number in the document
            val usersByPhone = usersCollection
                .whereEqualTo("phoneNumber", userId)
                .get()
                .await()
            
            if (!usersByPhone.isEmpty) {
                val docId = usersByPhone.documents.first().id
                Log.d("ChatRepository", "Found user by phoneNumber field: $userId -> $docId")
                return docId
            }
            
            // If still not found, try the phone field
            val usersByPhoneField = usersCollection
                .whereEqualTo("phone", userId)
                .get()
                .await()
            
            if (!usersByPhoneField.isEmpty) {
                val docId = usersByPhoneField.documents.first().id
                Log.d("ChatRepository", "Found user by phone field: $userId -> $docId")
                return docId
            }
            
            Log.w("ChatRepository", "Could not find user ID for: $userId")
            userId // Return original if not found
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error getting chat user ID: ${e.message}")
            userId
        }
    }
    
    /**
     * Get user phone number and role for chat document ID generation
     */
    private suspend fun getUserPhoneAndRole(userId: String): Pair<String, String> {
        return try {
            // Try to get user by document ID first
            var userDoc = usersCollection.document(userId).get().await()
            var userData = userDoc.data
            
            // If not found, try by phone number
            if (userData == null || !userDoc.exists()) {
                val phoneQuery = usersCollection
                    .whereEqualTo("phoneNumber", userId)
                    .limit(1)
                    .get()
                    .await()
                
                if (!phoneQuery.isEmpty) {
                    userDoc = phoneQuery.documents.first()
                    userData = userDoc.data
                } else {
                    // Try phone field
                    val phoneFieldQuery = usersCollection
                        .whereEqualTo("phone", userId)
                        .limit(1)
                        .get()
                        .await()
                    
                    if (!phoneFieldQuery.isEmpty) {
                        userDoc = phoneFieldQuery.documents.first()
                        userData = userDoc.data
                    }
                }
            }
            
            if (userData != null && userDoc.exists()) {
                val phoneNumber = (userData["phoneNumber"] as? String ?: userData["phone"] as? String ?: userId).replace("+91", "").trim()
                val role = (userData["role"] as? String ?: "USER").uppercase()
                return Pair(phoneNumber, role)
            }
            
            // Fallback: assume userId is phone number
            Pair(userId.replace("+91", "").trim(), "USER")
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error getting user phone and role: ${e.message}")
            // Fallback: assume userId is phone number
            Pair(userId.replace("+91", "").trim(), "USER")
        }
    }
    
    /**
     * Generate chat document ID based on user roles and phone numbers
     * Format (as per screenshot):
     * - phoneNumber_BusinessHead - for chats between user and production head
     * - phoneNumber_Admin - for chats between user and admin
     * - phoneNumber_phoneNumber - for chats between two users
     * - group_<uniqueId> - for group chats
     */
    private suspend fun generateChatDocumentId(
        currentUserId: String,
        otherUserId: String,
        isGroupChat: Boolean = false
    ): String {
        return try {
            if (isGroupChat) {
                // For group chats, use format: group_<uniqueId>
                // Generate unique alphanumeric ID (similar to screenshot: group_dc95v6I4SIDiuGTU2veh)
                val chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                val uniqueId = (1..20).map { chars.random() }.joinToString("")
                return "group_$uniqueId"
            }
            
            // Get phone numbers and roles for both users
            val (currentPhone, currentRole) = getUserPhoneAndRole(currentUserId)
            val (otherPhone, otherRole) = getUserPhoneAndRole(otherUserId)
            
            Log.d("ChatRepository", "Generating chat ID - Current: $currentPhone ($currentRole), Other: $otherPhone ($otherRole)")
            
            // Determine which user is the regular user and which is production head/admin
            val isCurrentUserPH = currentRole == "BUSINESS_HEAD"
            val isCurrentUserAdmin = currentRole == "ADMIN"
            val isOtherUserPH = otherRole == "BUSINESS_HEAD"
            val isOtherUserAdmin = otherRole == "ADMIN"
            
            // Check if either user is Production Head or Admin
            if (isCurrentUserPH || isCurrentUserAdmin || isOtherUserPH || isOtherUserAdmin) {
                // Format: phoneNumber_BusinessHead or phoneNumber_Admin
                // Always put the regular user's phone first, then the role suffix
                val (userPhone, roleSuffix) = when {
                    isCurrentUserPH -> Pair(otherPhone, "BusinessHead")
                    isOtherUserPH -> Pair(currentPhone, "BusinessHead")
                    isCurrentUserAdmin -> Pair(otherPhone, "Admin")
                    isOtherUserAdmin -> Pair(currentPhone, "Admin")
                    else -> {
                        // Fallback (shouldn't happen)
                        val sortedPhones = listOf(currentPhone, otherPhone).sorted()
                        Pair(sortedPhones[0], "BusinessHead")
                    }
                }
                
                val chatId = "${userPhone}_$roleSuffix"
                Log.d("ChatRepository", "Generated chat ID (user with PH/Admin): $chatId")
                return chatId
            } else {
                // Format: phoneNumber_phoneNumber (for two regular users)
                // Sort phone numbers to ensure consistent chat ID regardless of who initiates
                val sortedPhones = listOf(currentPhone, otherPhone).sorted()
                val chatId = "${sortedPhones[0]}_${sortedPhones[1]}"
                Log.d("ChatRepository", "Generated chat ID (user to user): $chatId")
                return chatId
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error generating chat document ID: ${e.message}", e)
            // Fallback: use sorted phone numbers
            val sortedPhones = listOf(currentUserId, otherUserId).sorted()
            "${sortedPhones[0]}_${sortedPhones[1]}"
        }
    }

    // Get expense details from chat ID (for expense approval chats)
    private suspend fun getExpenseFromChatId(projectId: String, chatId: String): com.deeksha.avr.model.Expense? {
        return try {
            // Extract expense ID from chat ID (format: "expense_approval_{expenseId}")
            if (!chatId.startsWith("expense_approval_")) {
                Log.d("ChatRepository", "⚠️ Not an expense approval chat: $chatId")
                return null
            }
            
            val expenseId = chatId.removePrefix("expense_approval_")
            Log.d("ChatRepository", "🔍 Extracted expense ID: $expenseId from chat ID: $chatId")
            
            // Get expense from Firestore - try new structure first
            // Find customer ID for this project
            val customerId = projectRepository.findCustomerIdForProject(projectId)
            val expenseDoc = if (customerId != null) {
                // Try new structure: customers/{customerId}/Projects/{projectId}/expenses
                firestore.collection("customers")
                    .document(customerId)
                    .collection("projects")
                    .document(projectId)
                    .collection("expenses")
                    .document(expenseId)
                    .get()
                    .await()
            } else {
                // Fallback to old structure
                Log.w("ChatRepository", "⚠️ Could not find customer for project: $projectId, trying old structure")
                firestore.collection("projects")
                    .document(projectId)
                    .collection("expenses")
                    .document(expenseId)
                    .get()
                    .await()
            }
                
            if (!expenseDoc.exists()) {
                Log.e("ChatRepository", "❌ Expense not found: $expenseId in project: $projectId")
                return null
            }
            
            // Map document to Expense object
            val expenseData = expenseDoc.data
            if (expenseData == null) {
                Log.e("ChatRepository", "❌ Expense data is null for ID: $expenseId")
                return null
            }
            
            val expense = com.deeksha.avr.model.Expense(
                id = expenseDoc.id,
                projectId = projectId,
                userId = expenseData["userId"] as? String ?: "",
                userName = expenseData["userName"] as? String ?: "",
                date = expenseData["date"] as? com.google.firebase.Timestamp,
                amount = (expenseData["amount"] as? Number)?.toDouble() ?: 0.0,
                department = expenseData["department"] as? String ?: "",
                category = expenseData["category"] as? String ?: "",
                description = expenseData["description"] as? String ?: "",
                modeOfPayment = expenseData["modeOfPayment"] as? String ?: "",
                tds = (expenseData["tds"] as? Number)?.toDouble() ?: 0.0,
                gst = (expenseData["gst"] as? Number)?.toDouble() ?: 0.0,
                netAmount = (expenseData["netAmount"] as? Number)?.toDouble() ?: 0.0,
                attachmentUrl = expenseData["attachmentUrl"] as? String ?: "",
                attachmentFileName = expenseData["attachmentFileName"] as? String ?: "",
                status = when (expenseData["status"] as? String) {
                    "APPROVED" -> com.deeksha.avr.model.ExpenseStatus.APPROVED
                    "REJECTED" -> com.deeksha.avr.model.ExpenseStatus.REJECTED
                    "DRAFT" -> com.deeksha.avr.model.ExpenseStatus.DRAFT
                    else -> com.deeksha.avr.model.ExpenseStatus.PENDING
                },
                submittedAt = expenseData["submittedAt"] as? com.google.firebase.Timestamp,
                reviewedAt = expenseData["reviewedAt"] as? com.google.firebase.Timestamp,
                reviewedBy = expenseData["reviewedBy"] as? String ?: "",
                reviewComments = expenseData["reviewComments"] as? String ?: "",
                receiptNumber = expenseData["receiptNumber"] as? String ?: ""
            )
            
            Log.d("ChatRepository", "✅ Found expense: ${expense.id}, submitted by: ${expense.userId}")
            expense
            
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error getting expense from chat ID: ${e.message}")
            e.printStackTrace()
            null
        }
    }

    // Get all approvers for a project (for expense approval chats)
    private suspend fun getApproversForExpenseChat(projectId: String, chatId: String): List<String> {
        return try {
            Log.d("ChatRepository", "📋 Getting approvers for project: $projectId, chatId: $chatId")
            
            val chatsCollection = getChatsCollection(projectId)
            val messagesCollection = getMessagesCollection(projectId, chatId)
            
            // First check if chat already exists and has messages from approvers
            val existingChatDoc = chatsCollection.document(chatId).get().await()
            if (existingChatDoc.exists()) {
                Log.d("ChatRepository", "📋 Chat exists, checking for approvers who have sent messages")
                
                // Get all messages in this chat
                val messages = messagesCollection.get().await()
                
                // Find unique sender IDs who are approvers (have sent messages in this chat)
                val approverSenders = mutableSetOf<String>()
                for (messageDoc in messages.documents) {
                    val senderId = messageDoc.get("senderId") as? String
                    if (senderId != null) {
                        try {
                            // Check if this sender is an approver
                            val userDoc = usersCollection.document(senderId).get().await()
                            val role = userDoc.get("role") as? String
                            if (role != null && (role.uppercase().contains("APPROVER") || role.uppercase().contains("PRODUCTION"))) {
                                approverSenders.add(senderId)
                                Log.d("ChatRepository", "📋 Found approver who has sent messages: $senderId (role: $role)")
                            }
                        } catch (e: Exception) {
                            Log.e("ChatRepository", "Error checking sender role: ${e.message}")
                        }
                    }
                }
                
                // If there are approvers who have actively participated, only notify them
                if (approverSenders.isNotEmpty()) {
                    Log.d("ChatRepository", "📋 Using ${approverSenders.size} approvers who have participated in chat")
                    return approverSenders.toList()
                }
                
                Log.d("ChatRepository", "📋 No approvers have sent messages yet, will notify all project approvers")
            }
            
            // If chat doesn't exist or no approvers have participated yet, get all project approvers
            Log.d("ChatRepository", "📋 Getting all approvers for project: $projectId")
            
            // Get project details from correct path: customers/{customerId}/Projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("ChatRepository", "❌ Project not found: $projectId")
                return emptyList()
            }
            
            val approvers = mutableSetOf<String>()
            
            // Get regular approvers
            val approverIds = projectDoc.get("approverIds") as? List<*>
            approverIds?.filterIsInstance<String>()?.forEach { approverId ->
                approvers.add(approverId)
                Log.d("ChatRepository", "📋 Added regular approver: $approverId")
            }
            
            // Get managers (managers are also approvers)
            val managerIds = projectDoc.get("managerIds") as? List<*>
            managerIds?.filterIsInstance<String>()?.forEach { managerId ->
                approvers.add(managerId)
                Log.d("ChatRepository", "📋 Added manager as approver: $managerId")
            }
            
            // Get manager (singular)
            val managerId = projectDoc.get("managerId") as? String
            if (!managerId.isNullOrEmpty()) {
                approvers.add(managerId)
                Log.d("ChatRepository", "📋 Added manager (singular) as approver: $managerId")
            }
            
            // Get production heads
            val BusinessHeadIds = projectDoc.get("BusinessHeadIds") as? List<*>
            BusinessHeadIds?.filterIsInstance<String>()?.forEach { prodHeadId ->
                approvers.add(prodHeadId)
                Log.d("ChatRepository", "📋 Added production head: $prodHeadId")
            }
            
            // Get temporary approver
            val temporaryApproverPhone = projectDoc.get("temporaryApproverPhone") as? String
            if (!temporaryApproverPhone.isNullOrEmpty()) {
                approvers.add(temporaryApproverPhone)
                Log.d("ChatRepository", "📋 Added temporary approver: $temporaryApproverPhone")
            }
            
            // Get tempApproverID (legacy field)
            val tempApproverID = projectDoc.get("tempApproverID") as? String
            if (!tempApproverID.isNullOrEmpty()) {
                approvers.add(tempApproverID)
                Log.d("ChatRepository", "📋 Added temporary approver (legacy): $tempApproverID")
            }
            
            Log.d("ChatRepository", "📋 Total approvers found: ${approvers.size}")
            Log.d("ChatRepository", "📋 Approver IDs: $approvers")
            approvers.toList()
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error getting approvers for expense chat: ${e.message}")
            emptyList()
        }
    }

    // Get all project members for group chat (includes ALL members regardless of current user role)
    private suspend fun getAllProjectMembersForGroupChat(projectId: String, currentUserId: String): List<String> {
        return try {
            Log.d("ChatRepository", "🔷 Getting ALL project members for group chat: $projectId")
            
            // Get project from correct path: customers/{customerId}/projects/{projectId}
            val projectDoc = projectRepository.getProjectDocument(projectId)
            if (projectDoc == null || !projectDoc.exists()) {
                Log.e("ChatRepository", "Project document does not exist: $projectId")
                return emptyList()
            }
            
            val projectData = projectDoc.toObject(Project::class.java)
            if (projectData == null) {
                Log.e("ChatRepository", "Failed to parse project data")
                return emptyList()
            }
            
            // Get raw document data
            val rawProjectData = projectDoc.data
            
            // Get all member IDs (don't filter by current user role for group chat)
            val managerIds = projectData.managerIds ?: emptyList()
            val approverIds = projectData.approverIds ?: emptyList()
            val BusinessHeadIds = projectData.BusinessHeadIds ?: emptyList()
            val teamMembers = projectData.teamMembers
            val managerId = projectData.managerId ?: ""
            
            // Combine all approvers/managers
            val allApproverIds = (managerIds + approverIds).distinct()
            
            val allMemberIds = mutableSetOf<String>()
            
            // Add ALL approvers/managers (for group chat, include everyone)
            allMemberIds.addAll(allApproverIds)
            
            // Add ALL production heads (for group chat, include everyone)
            allMemberIds.addAll(BusinessHeadIds)
            
            // Add ALL team members/users (for group chat, include everyone)
            allMemberIds.addAll(teamMembers)
            
            // Add manager if exists
            if (managerId.isNotEmpty()) {
                allMemberIds.add(managerId)
            }
            
            // Remove current user from the list (they shouldn't see themselves in group chat members)
            allMemberIds.remove(currentUserId)
            
            Log.d("ChatRepository", "🔷 Group chat will include ${allMemberIds.size} members (excluding current user)")
            Log.d("ChatRepository", "🔷 Member IDs: $allMemberIds")
            
            // Convert to phone numbers for consistency with chat operations
            val memberPhones = mutableListOf<String>()
            for (memberId in allMemberIds) {
                try {
                    // Try to get user by document ID first (UID)
                    var userDoc = usersCollection.document(memberId).get().await()
                    var userData = userDoc.data
                    
                    // If not found by UID, try by phone number
                    if (userData == null || !userDoc.exists()) {
                        val phoneQuery = usersCollection
                            .whereEqualTo("phoneNumber", memberId)
                            .limit(1)
                            .get()
                            .await()
                        
                        if (!phoneQuery.isEmpty) {
                            userDoc = phoneQuery.documents.first()
                            userData = userDoc.data
                        } else {
                            val phoneFieldQuery = usersCollection
                                .whereEqualTo("phone", memberId)
                                .limit(1)
                                .get()
                                .await()
                            
                            if (!phoneFieldQuery.isEmpty) {
                                userDoc = phoneFieldQuery.documents.first()
                                userData = userDoc.data
                            }
                        }
                    }
                    
                    if (userData != null) {
                        val phone = userData["phoneNumber"] as? String ?: userData["phone"] as? String ?: memberId
                        if (phone.isNotEmpty()) {
                            memberPhones.add(phone)
                        } else {
                            // If no phone, use the memberId as is
                            memberPhones.add(memberId)
                        }
                    } else {
                        // If user not found, use memberId as is
                        memberPhones.add(memberId)
                    }
                } catch (e: Exception) {
                    Log.w("ChatRepository", "Could not get phone for member $memberId: ${e.message}")
                    // Use memberId as fallback
                    memberPhones.add(memberId)
                }
            }
            
            // Add current user's phone number
            try {
                val currentUserDoc = usersCollection.document(currentUserId).get().await()
                val currentUserData = currentUserDoc.data
                if (currentUserData == null || !currentUserDoc.exists()) {
                    // Try by phone
                    val phoneQuery = usersCollection
                        .whereEqualTo("phoneNumber", currentUserId)
                        .limit(1)
                        .get()
                        .await()
                    
                    if (!phoneQuery.isEmpty) {
                        val phone = phoneQuery.documents.first().data?.get("phoneNumber") as? String ?: 
                                   phoneQuery.documents.first().data?.get("phone") as? String ?: currentUserId
                        memberPhones.add(phone)
                    } else {
                        memberPhones.add(currentUserId)
                    }
                } else {
                    val currentUserPhone = currentUserData["phoneNumber"] as? String ?: 
                                         currentUserData["phone"] as? String ?: currentUserId
                    memberPhones.add(currentUserPhone)
                }
            } catch (e: Exception) {
                Log.w("ChatRepository", "Could not get current user phone: ${e.message}")
                memberPhones.add(currentUserId)
            }
            
            Log.d("ChatRepository", "🔷 Final group chat members (with phones): ${memberPhones.size} - $memberPhones")
            memberPhones.distinct()
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error getting all project members for group chat: ${e.message}", e)
            emptyList()
        }
    }
    
    // Get or create a group chat for a project (includes all users and approvers)
    suspend fun getOrCreateGroupChat(projectId: String, currentUserId: String): String {
        return try {
            val chatsCollection = getChatsCollection(projectId)
            
            // Generate group chat document ID in format: group_<uniqueId>
            // Generate unique alphanumeric ID (similar to screenshot: group_dc95v6I4SIDiuGTU2veh)
            // Use lowercase letters and numbers for Firebase-like appearance
            val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
            val uniqueId = (1..20).map { chars.random() }.joinToString("")
            val groupChatId = "group_$uniqueId"
            
            Log.d("ChatRepository", "🔷 Getting or creating group chat for project: $projectId")
            Log.d("ChatRepository", "🔷 Generated group chat document ID: $groupChatId")
            
            // Check if group chat already exists for this project
            // Look for existing group chats for this project
            val existingGroupChats = chatsCollection
                .whereEqualTo("isGroupChat", true)
                .get()
                .await()
            
            // Find group chat that contains current user and is for this project
            val existingGroupChat = existingGroupChats.documents.firstOrNull { doc ->
                val participants = (doc.get("participants") as? List<*>)?.filterIsInstance<String>() 
                    ?: (doc.get("members") as? List<*>)?.filterIsInstance<String>() // Backward compatibility
                    ?: emptyList()
                val currentChatUserId = getChatUserId(currentUserId)
                participants.contains(currentChatUserId)
            }
            
            if (existingGroupChat != null) {
                val existingChatId = existingGroupChat.id
                Log.d("ChatRepository", "✅ Group chat already exists: $existingChatId")
                
                // Update participants list to ensure all current project members are included
                val currentParticipants = (existingGroupChat.get("participants") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() 
                    ?: (existingGroupChat.get("members") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() // Backward compatibility
                    ?: mutableSetOf()
                val allMemberIds = getAllProjectMembersForGroupChat(projectId, currentUserId).toSet()
                
                // Add any missing participants
                val participantsUpdated = allMemberIds.any { !currentParticipants.contains(it) }
                if (participantsUpdated) {
                    val updatedParticipants = (currentParticipants + allMemberIds).toList()
                    chatsCollection.document(existingChatId).update(
                        mapOf(
                            "participants" to updatedParticipants,
                            "updatedAt" to Timestamp.now()
                        )
                    ).await()
                    Log.d("ChatRepository", "✅ Updated group chat participants: ${updatedParticipants.size} total")
                }
                
                // If existing chat doesn't follow new format, migrate it
                if (!existingChatId.startsWith("group_")) {
                    Log.d("ChatRepository", "🔄 Migrating group chat from old format $existingChatId to new format $groupChatId")
                    val chatData = existingGroupChat.data?.toMutableMap() ?: mutableMapOf()
                    chatsCollection.document(groupChatId).set(chatData).await()
                    // Optionally delete old document (commented out for safety)
                    // existingGroupChat.reference.delete().await()
                    Log.d("ChatRepository", "✅ Migrated group chat to new format: $groupChatId")
                    return groupChatId
                }
                
                return existingChatId
            }
            
            // Create new group chat
            Log.d("ChatRepository", "🆕 Creating new group chat: $groupChatId")
            
            // Get all project members (users and approvers) - includes everyone for group chat
            val allMemberIds = getAllProjectMembersForGroupChat(projectId, currentUserId)
            
            Log.d("ChatRepository", "🔷 Group chat will include ${allMemberIds.size} members: $allMemberIds")
            
            if (allMemberIds.isEmpty()) {
                Log.w("ChatRepository", "⚠️ No members found for group chat")
                return ""
            }
            
            // Create unread count map for all participants
            val initialUnreadCount = allMemberIds.associateWith { 0 }
            
            val groupChatData = hashMapOf(
                "participants" to allMemberIds,
                "lastMessage" to "",
                "lastMessageTime" to Timestamp.now(),
                "lastMessageSenderId" to "",
                "unreadCount" to initialUnreadCount,
                "isGroupChat" to true, // Flag to identify group chats
                "projectId" to projectId, // Store projectId for reference
                "createdAt" to Timestamp.now(),
                "updatedAt" to Timestamp.now()
            )
            
            chatsCollection.document(groupChatId).set(groupChatData).await()
            Log.d("ChatRepository", "✅ Created group chat: $groupChatId with ${allMemberIds.size} members")
            
            groupChatId
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error creating group chat: ${e.message}", e)
            ""
        }
    }
    
    // Get or create a chat between two users for a specific project
    suspend fun getOrCreateChat(projectId: String, currentUserId: String, otherUserId: String): String {
        return try {
            val chatsCollection = getChatsCollection(projectId)
            
            // Get the correct user IDs for chat operations
            val currentChatUserId = getChatUserId(currentUserId)
            val otherChatUserId = getChatUserId(otherUserId)
            
            // Generate chat document ID based on format: phoneNumber_BusinessHead, phoneNumber_phoneNumber, etc.
            val chatDocumentId = generateChatDocumentId(currentUserId, otherUserId, isGroupChat = false)
            
            Log.d("ChatRepository", "🔍 Looking for existing PRIVATE chat between $currentUserId ($currentChatUserId) and $otherUserId ($otherChatUserId)")
            Log.d("ChatRepository", "🔍 Generated chat document ID: $chatDocumentId")
            
            // Check if chat already exists with the generated document ID
            val existingChatDoc = chatsCollection.document(chatDocumentId).get().await()
            
            if (existingChatDoc.exists()) {
                Log.d("ChatRepository", "✅ Found existing private chat with document ID: $chatDocumentId")
                
                // Verify it contains both users
                val participants = (existingChatDoc.get("participants") as? List<*>)?.filterIsInstance<String>() 
                    ?: (existingChatDoc.get("members") as? List<*>)?.filterIsInstance<String>() // Backward compatibility
                    ?: emptyList()
                val containsBothUsers = participants.contains(currentChatUserId) && participants.contains(otherChatUserId)
                
                if (containsBothUsers) {
                    Log.d("ChatRepository", "✅ Existing chat contains both users, using: $chatDocumentId")
                    return chatDocumentId
                } else {
                    Log.w("ChatRepository", "⚠️ Chat document exists but doesn't contain both users. Participants: $participants")
                }
            }
            
            // Also check for existing chats using old format (backward compatibility)
            val existingChats = chatsCollection
                .whereArrayContains("participants", currentChatUserId)
                .get()
                .await()
            
            // If no results, try with old "members" field for backward compatibility
            val existingChatsOld = if (existingChats.isEmpty) {
                chatsCollection
                    .whereArrayContains("members", currentChatUserId)
                    .get()
                    .await()
            } else {
                existingChats
            }
            
            Log.d("ChatRepository", "🔍 Found ${existingChatsOld.documents.size} chats containing current user (checking for backward compatibility)")
            
            val existingChat = existingChatsOld.documents.firstOrNull { doc ->
                val chatId = doc.id
                val isGroupChat = chatId.startsWith("group_") || 
                                 chatId == "group_chat_$projectId" ||
                                 (doc.get("isGroupChat") as? Boolean) == true
                
                // Skip group chats
                if (isGroupChat) {
                    Log.d("ChatRepository", "🔍 Skipping group chat: $chatId")
                    return@firstOrNull false
                }
                
                val participants = (doc.get("participants") as? List<*>)?.filterIsInstance<String>() 
                    ?: (doc.get("members") as? List<*>)?.filterIsInstance<String>() // Backward compatibility
                    ?: emptyList()
                val containsOtherUser = participants.contains(otherChatUserId)
                val isPrivateChat = participants.size == 2 // Private chats should have exactly 2 participants
                
                Log.d("ChatRepository", "🔍 Chat ${doc.id} - participants: $participants (size: ${participants.size}), contains other user: $containsOtherUser, is private: $isPrivateChat")
                
                // Only match if it's a private chat (2 participants) AND contains both users
                containsOtherUser && isPrivateChat
            }
            
            if (existingChat != null) {
                Log.d("ChatRepository", "✅ Found existing private chat (old format): ${existingChat.id}")
                // Migrate to new format if needed
                if (existingChat.id != chatDocumentId) {
                    Log.d("ChatRepository", "🔄 Migrating chat from old format ${existingChat.id} to new format $chatDocumentId")
                    // Copy data to new document ID
                    val chatData = existingChat.data?.toMutableMap() ?: mutableMapOf()
                    chatsCollection.document(chatDocumentId).set(chatData).await()
                    // Optionally delete old document (commented out for safety)
                    // existingChat.reference.delete().await()
                    Log.d("ChatRepository", "✅ Migrated chat to new format: $chatDocumentId")
                }
                return chatDocumentId
            }
            
            Log.d("ChatRepository", "🆕 No existing private chat found, creating new one with document ID: $chatDocumentId")
            // Create new PRIVATE chat with exactly 2 participants using the generated document ID
            val chatData = hashMapOf(
                "participants" to listOf(currentChatUserId, otherChatUserId),
                "lastMessage" to "",
                "lastMessageTime" to Timestamp.now(),
                "lastMessageSenderId" to "",
                "unreadCount" to mapOf(currentChatUserId to 0, otherChatUserId to 0),
                "isGroupChat" to false, // Explicitly mark as NOT a group chat
                "createdAt" to Timestamp.now(),
                "updatedAt" to Timestamp.now()
            )
            
            chatsCollection.document(chatDocumentId).set(chatData).await()
            Log.d("ChatRepository", "✅ Created new private chat with document ID: $chatDocumentId with 2 participants: [$currentChatUserId, $otherChatUserId]")
            chatDocumentId
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error creating chat: ${e.message}", e)
            ""
        }
    }

    // Send a message
    suspend fun sendMessage(
        projectId: String,
        chatId: String, 
        senderId: String, 
        senderName: String, 
        senderRole: String, 
        message: String,
        messageType: String = "Text",
        mediaUrl: String? = null,
        context: android.content.Context? = null
    ): Boolean {
        // Wrap entire function in NonCancellable to ensure it completes
        return withContext(NonCancellable) {
            try {
                Log.d("ChatRepository", "🚀 ========== SEND MESSAGE START ==========")
                Log.d("ChatRepository", "🚀 ProjectId: $projectId")
                Log.d("ChatRepository", "🚀 ChatId: $chatId")
                Log.d("ChatRepository", "🚀 SenderId: $senderId")
                Log.d("ChatRepository", "🚀 SenderName: $senderName")
                Log.d("ChatRepository", "🚀 SenderRole: $senderRole")
                Log.d("ChatRepository", "🚀 Message: $message")
                Log.d("ChatRepository", "🚀 Is Expense Chat: ${chatId.startsWith("expense_approval_")}")
            
            val messagesCollection = getMessagesCollection(projectId, chatId)
            val chatsCollection = getChatsCollection(projectId)
            
            // Check if chat exists, if not create it
            val chatDoc = chatsCollection.document(chatId).get().await()
            if (!chatDoc.exists()) {
                Log.d("ChatRepository", "🆕 Chat $chatId does not exist, creating it")
                Log.d("ChatRepository", "🆕 ChatId starts with 'expense_approval_': ${chatId.startsWith("expense_approval_")}")
                
                // FOR EXPENSE APPROVAL CHATS: Include both user and approver in initial chat creation
                val initialMembers = if (chatId.startsWith("expense_approval_")) {
                    Log.d("ChatRepository", "📋 ========== NEW EXPENSE CHAT CREATION ==========")
                    Log.d("ChatRepository", "📋 Chat ID: $chatId")
                    Log.d("ChatRepository", "📋 Project ID: $projectId")
                    Log.d("ChatRepository", "📋 Sender ID: $senderId")
                    Log.d("ChatRepository", "📋 Sender Name: $senderName")
                    Log.d("ChatRepository", "📋 Sender Role: $senderRole")
                    
                    try {
                        val participants = mutableSetOf<String>()
                        
                        // Add the current sender
                        participants.add(senderId)
                        Log.d("ChatRepository", "📋 ✅ Added sender to participants: $senderId")
                        
                        // Get expense details to find the user who submitted it
                        val expense = getExpenseFromChatId(projectId, chatId)
                        if (expense != null) {
                            Log.d("ChatRepository", "📋 Found expense: ${expense.id}")
                            Log.d("ChatRepository", "📋 Expense submitter: ${expense.userId}")
                            Log.d("ChatRepository", "📋 Expense status: ${expense.status}")
                            
                            // ALWAYS add expense submitter to ensure they receive notifications
                            if (expense.userId != senderId) {
                                participants.add(expense.userId)
                                Log.d("ChatRepository", "📋 ✅ Added expense submitter to participants: ${expense.userId}")
                            } else {
                                Log.d("ChatRepository", "📋 ✓ Sender is the expense submitter")
                            }
                            
                            // Get project details to find approvers/manager from correct path
                            val projectDoc = projectRepository.getProjectDocument(projectId)
                            if (projectDoc != null && projectDoc.exists()) {
                                // Add manager if exists
                                val managerId = projectDoc.get("managerId") as? String
                                Log.d("ChatRepository", "📋 Project manager: ${managerId ?: "none"}")
                                if (!managerId.isNullOrEmpty()) {
                                    participants.add(managerId)
                                    Log.d("ChatRepository", "📋 ✅ Added project manager to participants: $managerId")
                                }
                                
                                // CRITICAL: Add ALL approvers to ensure notifications work
                                val approverIds = projectDoc.get("approverIds") as? List<*>
                                if (approverIds != null && approverIds.isNotEmpty()) {
                                    Log.d("ChatRepository", "📋 Found ${approverIds.size} approvers")
                                    approverIds.filterIsInstance<String>().forEach { approverId ->
                                        participants.add(approverId)
                                        Log.d("ChatRepository", "📋 ✅ Added approver to participants: $approverId")
                                    }
                                } else {
                                    Log.w("ChatRepository", "📋 ⚠️ No approvers found in approverIds")
                                }
                                
                                // Add production heads
                                val BusinessHeadIds = projectDoc.get("BusinessHeadIds") as? List<*>
                                if (BusinessHeadIds != null && BusinessHeadIds.isNotEmpty()) {
                                    Log.d("ChatRepository", "📋 Found ${BusinessHeadIds.size} production heads")
                                    BusinessHeadIds.filterIsInstance<String>().forEach { headId ->
                                        participants.add(headId)
                                        Log.d("ChatRepository", "📋 ✅ Added production head to participants: $headId")
                                    }
                                }
                                
                                // Add temporary approver if exists
                                val tempApprover = projectDoc.get("temporaryApproverPhone") as? String
                                if (!tempApprover.isNullOrEmpty()) {
                                    participants.add(tempApprover)
                                    Log.d("ChatRepository", "📋 ✅ Added temporary approver to participants: $tempApprover")
                                }
                            } else {
                                Log.w("ChatRepository", "📋 ⚠️ Project document not found: $projectId")
                            }
                        } else {
                            Log.w("ChatRepository", "📋 ⚠️ Expense not found for chat: $chatId")
                            // Fallback: Get all approvers if expense not found
                            val allApprovers = getApproversForExpenseChat(projectId, chatId)
                            Log.d("ChatRepository", "📋 Fallback: Found ${allApprovers.size} approvers")
                            participants.addAll(allApprovers)
                        }
                        
                        Log.d("ChatRepository", "📋 ✅ Creating chat with ${participants.size} participants: $participants")
                        Log.d("ChatRepository", "📋 ========== CHAT CREATION COMPLETE ==========")
                        participants.toList()
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "📋 ❌ Error creating expense chat members: ${e.message}")
                        e.printStackTrace()
                        // Fallback to sender only
                        Log.w("ChatRepository", "📋 ⚠️ Falling back to sender only due to error")
                        listOf(senderId)
                    }
                } else {
                    Log.d("ChatRepository", "📋 Creating regular chat with sender only: $senderId")
                    listOf(senderId)
                }
                
                Log.d("ChatRepository", "📋 Final initial participants list: $initialMembers (size: ${initialMembers.size})")
                
                // Create unread count map for all participants
                val initialUnreadCount = initialMembers.associateWith { 0 }
                
                val chatData = hashMapOf(
                    "participants" to initialMembers,
                    "lastMessage" to "",
                    "lastMessageTime" to Timestamp.now(),
                    "lastMessageSenderId" to "",
                    "unreadCount" to initialUnreadCount,
                    "createdAt" to Timestamp.now(),
                    "updatedAt" to Timestamp.now()
                )
                chatsCollection.document(chatId).set(chatData).await()
                Log.d("ChatRepository", "Created chat: $chatId with ${initialMembers.size} participants")
            } else {
                Log.d("ChatRepository", "✅ Chat $chatId already exists")
                
                // Get current chat participants for logging
                val existingParticipants = (chatDoc.get("participants") as? List<*>)?.filterIsInstance<String>() 
                    ?: (chatDoc.get("members") as? List<*>)?.filterIsInstance<String>() // Backward compatibility
                    ?: emptyList()
                Log.d("ChatRepository", "✅ Existing chat participants: $existingParticipants (size: ${existingParticipants.size})")
                
                // Chat exists - FOR EXPENSE APPROVAL CHATS: Ensure both user and approver are ALWAYS participants
                if (chatId.startsWith("expense_approval_")) {
                    Log.d("ChatRepository", "📋 ========== EXPENSE CHAT PARTICIPANT UPDATE ==========")
                    Log.d("ChatRepository", "📋 Chat ID: $chatId")
                    Log.d("ChatRepository", "📋 Project ID: $projectId")
                    Log.d("ChatRepository", "📋 Sender ID: $senderId")
                    Log.d("ChatRepository", "📋 Sender Name: $senderName")
                    Log.d("ChatRepository", "📋 Sender Role: $senderRole")
                    
                    try {
                        // Get current chat participants
                        val currentParticipants = (chatDoc.get("participants") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() 
                            ?: (chatDoc.get("members") as? List<*>)?.filterIsInstance<String>()?.toMutableSet() // Backward compatibility
                            ?: mutableSetOf()
                        Log.d("ChatRepository", "📋 Current chat participants: $currentParticipants (count: ${currentParticipants.size})")
                        
                        var participantsUpdated = false
                        val originalSize = currentParticipants.size
                        
                        // Always add sender if not already in participants
                        if (!currentParticipants.contains(senderId)) {
                            currentParticipants.add(senderId)
                            Log.d("ChatRepository", "📋 ✅ Added sender to chat participants: $senderId")
                            participantsUpdated = true
                        } else {
                            Log.d("ChatRepository", "📋 ✓ Sender already in participants: $senderId")
                        }
                        
                        // CRITICAL: For expense chats, ensure BOTH submitter AND manager/approver are included
                        val expense = getExpenseFromChatId(projectId, chatId)
                        if (expense != null) {
                            Log.d("ChatRepository", "📋 Found expense: ${expense.id}")
                            Log.d("ChatRepository", "📋 Expense submitter: ${expense.userId}")
                            Log.d("ChatRepository", "📋 Expense status: ${expense.status}")
                            
                            // Add expense submitter if not already in participants
                            if (!currentParticipants.contains(expense.userId)) {
                                currentParticipants.add(expense.userId)
                                Log.d("ChatRepository", "📋 ✅ Added expense submitter to participants: ${expense.userId}")
                                participantsUpdated = true
                            } else {
                                Log.d("ChatRepository", "📋 ✓ Expense submitter already in participants: ${expense.userId}")
                            }
                            
                            // Get project details to find manager/approvers from correct path
                            val projectDoc = projectRepository.getProjectDocument(projectId)
                            if (projectDoc != null && projectDoc.exists()) {
                                // Add manager if exists and not already in participants
                                val managerId = projectDoc.get("managerId") as? String
                                Log.d("ChatRepository", "📋 Project manager: ${managerId ?: "none"}")
                                if (!managerId.isNullOrEmpty() && !currentParticipants.contains(managerId)) {
                                    currentParticipants.add(managerId)
                                    Log.d("ChatRepository", "📋 ✅ Added project manager to participants: $managerId")
                                    participantsUpdated = true
                                } else if (managerId != null && currentParticipants.contains(managerId)) {
                                    Log.d("ChatRepository", "📋 ✓ Project manager already in participants: $managerId")
                                }
                                
                                // IMPORTANT: Also add ALL approvers to ensure notifications reach the right people
                                val approverIds = projectDoc.get("approverIds") as? List<*>
                                if (approverIds != null && approverIds.isNotEmpty()) {
                                    approverIds.filterIsInstance<String>().forEach { approverId ->
                                        if (!currentParticipants.contains(approverId)) {
                                            currentParticipants.add(approverId)
                                            Log.d("ChatRepository", "📋 ✅ Added approver to participants: $approverId")
                                            participantsUpdated = true
                                        }
                                    }
                                }
                                
                                // Add production head if exists
                                val BusinessHeadIds = projectDoc.get("BusinessHeadIds") as? List<*>
                                if (BusinessHeadIds != null && BusinessHeadIds.isNotEmpty()) {
                                    BusinessHeadIds.filterIsInstance<String>().forEach { headId ->
                                        if (!currentParticipants.contains(headId)) {
                                            currentParticipants.add(headId)
                                            Log.d("ChatRepository", "📋 ✅ Added production head to participants: $headId")
                                            participantsUpdated = true
                                        }
                                    }
                                }
                                
                                // Add temporary approver if exists
                                val tempApprover = projectDoc.get("temporaryApproverPhone") as? String
                                if (!tempApprover.isNullOrEmpty() && !currentParticipants.contains(tempApprover)) {
                                    currentParticipants.add(tempApprover)
                                    Log.d("ChatRepository", "📋 ✅ Added temporary approver to participants: $tempApprover")
                                    participantsUpdated = true
                                }
                            } else {
                                Log.w("ChatRepository", "📋 ⚠️ Project document not found: $projectId")
                            }
                        } else {
                            Log.w("ChatRepository", "📋 ⚠️ Expense not found for chat: $chatId")
                            Log.w("ChatRepository", "📋 ⚠️ This may cause notification issues!")
                        }
                        
                        // Update chat participants and unread counts if needed
                        // IMPORTANT: Only update participants for expense approval chats, NEVER for private chats
                        val isExpenseChat = chatId.startsWith("expense_approval_")
                        val isPrivateChat = !isExpenseChat && 
                                          currentParticipants.size == 2 && 
                                          (chatDoc.get("isGroupChat") as? Boolean) != true
                        
                        if (participantsUpdated && isExpenseChat && !isPrivateChat) {
                            // Only update participants for expense chats, never for private chats
                            val unreadCount = (chatDoc.get("unreadCount") as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value }?.toMutableMap() ?: mutableMapOf()
                            
                            // Initialize unread count for all participants
                            currentParticipants.forEach { participantId ->
                                if (!unreadCount.containsKey(participantId)) {
                                    unreadCount[participantId] = 0
                                    Log.d("ChatRepository", "📋 Initialized unread count for: $participantId")
                                }
                            }
                            
                            chatsCollection.document(chatId).update(
                                mapOf(
                                    "participants" to currentParticipants.toList(),
                                    "unreadCount" to unreadCount,
                                    "lastUpdated" to Timestamp.now()
                                )
                            ).await()
                            
                            val newSize = currentParticipants.size
                            Log.d("ChatRepository", "📋 ✅ Updated chat participants: $originalSize -> $newSize participants")
                            Log.d("ChatRepository", "📋 ✅ Final participants list: ${currentParticipants.toList()}")
                        } else if (isPrivateChat && participantsUpdated) {
                            Log.w("ChatRepository", "📋 ⚠️ Skipping participant update for private chat (2 participants only): $chatId")
                            Log.w("ChatRepository", "📋 ⚠️ Private chats should never have participants added - keeping at 2 participants")
                        } else {
                            Log.d("ChatRepository", "📋 ✓ No participant updates needed (all participants already present)")
                            Log.d("ChatRepository", "📋 ✓ Current participants (${currentParticipants.size}): ${currentParticipants.toList()}")
                        }
                        
                        Log.d("ChatRepository", "📋 ========== PARTICIPANT UPDATE COMPLETE ==========")
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "📋 ❌ Error updating expense chat members: ${e.message}")
                        e.printStackTrace()
                        // Continue with sending message even if this fails
                    }
                } else {
                    Log.d("ChatRepository", "📋 Regular chat, no member updates needed")
                }
            }
            
            // Get chat participants to determine if it's a group message
            val chatParticipants = (chatDoc.get("participants") as? List<*>)?.filterIsInstance<String>() 
                ?: (chatDoc.get("members") as? List<*>)?.filterIsInstance<String>() // Backward compatibility
                ?: emptyList()
            val isGroupMessage = chatParticipants.size > 2
            
            // Format timestamp
            val timestampNow = Timestamp.now()
            val timestampString = com.deeksha.avr.utils.FormatUtils.formatMessageTimestamp(timestampNow)
            
            // Determine message type (text or media)
            val messageTypeString = if (messageType == "Media" || mediaUrl != null) "media" else "text"
            
            // Use message text or media placeholder
            val messageText = if (messageType == "Media" && mediaUrl != null) {
                "📷 Image" // Or use the message parameter if it contains text
            } else {
                message
            }
            
            // Store only the fields as per screenshot: isGroupMessage, isRead, senderId, text, timestamp, type
            val messageData = hashMapOf<String, Any>(
                "isGroupMessage" to isGroupMessage,
                "isRead" to false,
                "senderId" to senderId,
                "text" to messageText,
                "timestamp" to timestampString,
                "type" to messageTypeString
            )
            
            val messageDocRef = messagesCollection.add(messageData).await()
            
            // If this is an expense approval chat, also save to expenseChats subcollection
            if (chatId.startsWith("expense_approval_")) {
                try {
                    val expenseId = chatId.removePrefix("expense_approval_")
                    Log.d("ChatRepository", "💾 ========== SAVING TO EXPENSECHATS ==========")
                    Log.d("ChatRepository", "💾 ProjectId: $projectId")
                    Log.d("ChatRepository", "💾 ExpenseId: $expenseId")
                    Log.d("ChatRepository", "💾 ChatId: $chatId")
                    Log.d("ChatRepository", "💾 Message: $message")
                    Log.d("ChatRepository", "💾 SenderId: $senderId")
                    Log.d("ChatRepository", "💾 SenderRole: $senderRole")
                    Log.d("ChatRepository", "💾 MediaUrl: $mediaUrl")
                    
                    if (expenseId.isEmpty()) {
                        Log.e("ChatRepository", "💾 ❌ ExpenseId is empty! Cannot save to expenseChats")
                    } else {
                        val expenseChatsCollection = getExpenseChatsCollection(projectId, expenseId)
                        Log.d("ChatRepository", "💾 ExpenseChats collection path: customers/{customerId}/projects/$projectId/expenses/$expenseId/expenseChats")
                        
                        val expenseChatData = hashMapOf<String, Any>(
                            "id" to messageDocRef.id,
                            "senderId" to senderId,
                            "senderRole" to senderRole,
                            "textMessage" to message,
                            "timestamp" to Timestamp.now()
                        )
                        
                        // Only add mediaURL if it's not null/empty
                        if (!mediaUrl.isNullOrEmpty()) {
                            expenseChatData["mediaURL"] = mediaUrl
                        }
                        
                        // Only add mention if it's not null (for future use)
                        // expenseChatData["mention"] = null // Skip null fields
                        
                        Log.d("ChatRepository", "💾 ExpenseChat data: $expenseChatData")
                        
                        val expenseChatDocRef = expenseChatsCollection.add(expenseChatData).await()
                        Log.d("ChatRepository", "💾 ✅ Successfully saved to expenseChats with doc ID: ${expenseChatDocRef.id}")
                    }
                } catch (e: Exception) {
                    Log.e("ChatRepository", "💾 ❌ Error saving to expenseChats: ${e.message}", e)
                    Log.e("ChatRepository", "💾 ❌ Stack trace: ${e.stackTrace.joinToString("\n")}")
                    // Don't fail the entire message send if expenseChats save fails
                }
            } else {
                Log.d("ChatRepository", "💾 Not an expense approval chat, skipping expenseChats save")
            }
            
            // Update chat's last message
            chatsCollection.document(chatId).update(
                mapOf(
                    "lastMessage" to message,
                    "lastMessageTime" to Timestamp.now(),
                    "lastMessageSenderId" to senderId,
                    "updatedAt" to Timestamp.now()
                )
            ).await()
            
            // Increment unread count for other participants
            Log.d("ChatRepository", "📊 Fetching chat to update unread counts...")
            val chat = chatsCollection.document(chatId).get().await()
            val participants = (chat.get("participants") as? List<*>)?.filterIsInstance<String>() 
                ?: (chat.get("members") as? List<*>)?.filterIsInstance<String>() // Backward compatibility
                ?: emptyList()
            Log.d("ChatRepository", "📊 Retrieved participants from chat: $participants (size: ${participants.size})")
            
            val unreadCount = (chat.get("unreadCount") as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value } ?: emptyMap()
            val updatedUnreadCount = mutableMapOf<String, Any>()
            unreadCount.forEach { (k, v) -> updatedUnreadCount[k] = v ?: 0 }
            
            participants.forEach { participantId ->
                if (participantId != senderId) {
                    val currentCount = (updatedUnreadCount[participantId] as? Number)?.toInt() ?: 0
                    updatedUnreadCount[participantId] = currentCount + 1
                    Log.d("ChatRepository", "📊 Incremented unread count for $participantId: $currentCount -> ${currentCount + 1}")
                }
            }
            
            chatsCollection.document(chatId).update("unreadCount", updatedUnreadCount).await()
            Log.d("ChatRepository", "📊 Updated unread counts in Firestore")
            
            // Send notifications to other participants
            Log.d("ChatRepository", "💬 ========== NOTIFICATION PREPARATION ==========")
            Log.d("ChatRepository", "💬 Chat ID: $chatId")
            Log.d("ChatRepository", "💬 Is Expense Chat: ${chatId.startsWith("expense_approval_")}")
            Log.d("ChatRepository", "💬 All participants: $participants")
            Log.d("ChatRepository", "💬 All participants count: ${participants.size}")
            Log.d("ChatRepository", "💬 SenderId: $senderId")
            Log.d("ChatRepository", "💬 SenderName: $senderName")
            Log.d("ChatRepository", "💬 SenderRole: $senderRole")
            Log.d("ChatRepository", "💬 SenderId type: ${senderId.javaClass.simpleName}")
            Log.d("ChatRepository", "💬 Message: $message")
            
            val otherParticipants = participants.filter { it != senderId }
            Log.d("ChatRepository", "💬 Other participants (after filtering sender): $otherParticipants")
            Log.d("ChatRepository", "💬 Other participants count: ${otherParticipants.size}")
            
            // Check if senderId matches any participant
            participants.forEachIndexed { index, participantId ->
                Log.d("ChatRepository", "💬 Participant[$index]: '$participantId' (equals senderId: ${participantId == senderId})")
            }
            
            // Additional check for expense chat
            if (chatId.startsWith("expense_approval_")) {
                Log.d("ChatRepository", "💬 📋 EXPENSE CHAT - Notification Recipients:")
                otherParticipants.forEach { participantId ->
                    Log.d("ChatRepository", "💬 📋   - Will notify: $participantId")
                }
            }
            
            if (otherParticipants.isNotEmpty()) {
                Log.d("ChatRepository", "✅ Creating notifications for ${otherParticipants.size} participants")
                
                // Get project name for notification from correct path: customers/{customerId}/Projects/{projectId}
                val projectDoc = projectRepository.getProjectDocument(projectId)
                val projectName = if (projectDoc != null && projectDoc.exists()) {
                    projectDoc.get("name") as? String ?: "Unknown Project"
                } else {
                    "Unknown Project"
                }
                
                // Create notifications for each receiver
                // Note: Entire function is already wrapped in NonCancellable
                for (receiverId in otherParticipants) {
                    try {
                            // Get the normalized user ID for notification (same as chat creation)
                            val normalizedReceiverId = getChatUserId(receiverId)
                            Log.d("ChatRepository", "Creating notification for receiver: $receiverId -> $normalizedReceiverId")
                            
                            // Get receiver's role for notification
                            val receiverDoc = usersCollection.document(normalizedReceiverId).get().await()
                            val receiverRole = receiverDoc.get("role") as? String ?: "USER"
                            
                            // Create notification with appropriate title based on chat type
                            val notificationTitle = if (chatId.startsWith("expense_approval_")) {
                                "New message about pending expense from $senderName"
                            } else {
                                "New message from $senderName"
                            }
                            
                            val notification = Notification(
                                recipientId = normalizedReceiverId, // Use normalized ID
                                recipientRole = receiverRole,
                                title = notificationTitle,
                                message = message,
                                type = NotificationType.CHAT_MESSAGE,
                                projectId = projectId,
                                projectName = projectName,
                                relatedId = chatId,
                                isRead = false,
                                actionRequired = if (chatId.startsWith("expense_approval_")) true else false,
                                navigationTarget = "chat/$projectId/$chatId/$senderName",
                                createdAt = Timestamp.now() // Ensure timestamp is set
                            )
                            
                            // Notification creation removed - notifications are now handled by FCM only
                            Log.d("ChatRepository", "📧 Notification will be sent via FCM (not stored in Firestore)")
                            
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "❌ Exception creating notification for $receiverId: ${e.message}")
                        e.printStackTrace()
                    }
                }
                
                Log.d("ChatRepository", "💬 ========== NOTIFICATION SUMMARY ==========")
                Log.d("ChatRepository", "💬 Total notifications attempted: ${otherParticipants.size}")
                Log.d("ChatRepository", "💬 Chat ID: $chatId")
                Log.d("ChatRepository", "💬 Sender: $senderName ($senderId)")
                Log.d("ChatRepository", "💬 Is Expense Chat: ${chatId.startsWith("expense_approval_")}")
                Log.d("ChatRepository", "💬 ========== ========== ==========")
                
                // Notify Production Head for all chat messages (single or group)
                try {
                    Log.d("ChatRepository", "👔 ========== NOTIFYING PRODUCTION HEAD ==========")
                    
                    // Get project document to find production heads
                    val projectDocForPH = projectRepository.getProjectDocument(projectId)
                    if (projectDocForPH != null && projectDocForPH.exists()) {
                        val projectNameForPH = projectDocForPH.get("name") as? String ?: "Unknown Project"
                        
                        // Get production head IDs from project document
                        val BusinessHeadIds = projectDocForPH.get("BusinessHeadIds") as? List<*>
                        val ownerID = projectDocForPH.get("ownerID") as? String
                        
                        // Collect all production head IDs
                        val allBusinessHeadIds = mutableListOf<String>()
                        
                        // Add BusinessHeadIds from list
                        if (BusinessHeadIds != null && BusinessHeadIds.isNotEmpty()) {
                            BusinessHeadIds.filterIsInstance<String>().forEach { phId ->
                                if (phId.isNotEmpty() && !allBusinessHeadIds.contains(phId)) {
                                    allBusinessHeadIds.add(phId)
                                }
                            }
                        }
                        
                        // Add ownerID if it exists and is not already in the list
                        if (!ownerID.isNullOrEmpty() && !allBusinessHeadIds.contains(ownerID)) {
                            allBusinessHeadIds.add(ownerID)
                        }
                        
                        Log.d("ChatRepository", "👔 Found ${allBusinessHeadIds.size} production head(s) to notify")
                        Log.d("ChatRepository", "👔 Production Head IDs: $allBusinessHeadIds")
                        
                        // Notify each production head
                        for (BusinessHeadId in allBusinessHeadIds) {
                            try {
                                // Skip if production head is the sender
                                if (BusinessHeadId == senderId || getChatUserId(BusinessHeadId) == getChatUserId(senderId)) {
                                    Log.d("ChatRepository", "👔 Skipping production head (is sender): $BusinessHeadId")
                                    continue
                                }
                                
                                // Check if production head is already in otherParticipants (already notified)
                                val alreadyNotified = otherParticipants.any { 
                                    getChatUserId(it) == getChatUserId(BusinessHeadId) 
                                }
                                
                                if (alreadyNotified) {
                                    Log.d("ChatRepository", "👔 Production head already notified in chat members: $BusinessHeadId")
                                    // Still send notification to ensure production head gets it
                                }
                                
                                // Get production head's role - try multiple ways to find the user document
                                var BusinessHeadRole = "BUSINESS_HEAD"
                                try {
                                    val normalizedPHId = getChatUserId(BusinessHeadId)
                                    val phDoc = usersCollection.document(normalizedPHId).get().await()
                                    if (phDoc.exists()) {
                                        BusinessHeadRole = phDoc.get("role") as? String ?: "BUSINESS_HEAD"
                                        Log.d("ChatRepository", "👔 Found production head role: $BusinessHeadRole")
                                    } else {
                                        // Try by phone number field
                                        Log.d("ChatRepository", "👔 User not found by normalized ID, trying by phoneNumber field: $BusinessHeadId")
                                        val phoneQuery = usersCollection.whereEqualTo("phoneNumber", BusinessHeadId).limit(1).get().await()
                                        if (!phoneQuery.isEmpty) {
                                            val userDoc = phoneQuery.documents.first()
                                            BusinessHeadRole = userDoc.get("role") as? String ?: "BUSINESS_HEAD"
                                            Log.d("ChatRepository", "👔 Found production head by phoneNumber field, role: $BusinessHeadRole")
                                        } else {
                                            Log.w("ChatRepository", "👔 ⚠️ Production head user not found in Firestore, using default role: BUSINESS_HEAD")
                                        }
                                    }
                                } catch (e: Exception) {
                                    Log.e("ChatRepository", "👔 ❌ Error getting production head role: ${e.message}")
                                    e.printStackTrace()
                                }
                                
                                // Create notification for production head
                                // Use BusinessHeadId (phone number) directly as recipientId
                                val phNotificationTitle = if (chatId.startsWith("expense_approval_")) {
                                    "New message about pending expense from $senderName"
                                } else {
                                    "New message from $senderName in $projectNameForPH"
                                }
                                
                                val phNotification = Notification(
                                    recipientId = BusinessHeadId, // Use phone number directly
                                    recipientRole = BusinessHeadRole,
                                    title = phNotificationTitle,
                                    message = message,
                                    type = NotificationType.CHAT_MESSAGE,
                                    projectId = projectId,
                                    projectName = projectNameForPH,
                                    relatedId = chatId,
                                    isRead = false,
                                    actionRequired = if (chatId.startsWith("expense_approval_")) true else false,
                                    navigationTarget = "chat/$projectId/$chatId/$senderName",
                                    createdAt = Timestamp.now()
                                )
                                
                                // Notification creation removed - notifications are now handled by FCM only
                                Log.d("ChatRepository", "👔 Production head notification will be sent via FCM (not stored in Firestore)")
                            } catch (e: Exception) {
                                Log.e("ChatRepository", "👔 ❌ Error notifying production head $BusinessHeadId: ${e.message}")
                                e.printStackTrace()
                            }
                        }
                        
                        Log.d("ChatRepository", "👔 ========== PRODUCTION HEAD NOTIFICATIONS COMPLETE ==========")
                    } else {
                        Log.w("ChatRepository", "👔 ⚠️ Project document not found: $projectId")
                    }
                } catch (e: Exception) {
                    Log.e("ChatRepository", "👔 ❌ Error notifying production head: ${e.message}")
                    e.printStackTrace()
                    // Don't fail the entire message send if this fails
                }
                
                // Special handling: Notify approvers when user sends message in pending expense chat
                if (chatId.startsWith("expense_approval_")) {
                    try {
                        Log.d("ChatRepository", "🔔 ========== CHECKING PENDING EXPENSE CHAT NOTIFICATION ==========")
                        
                        // Get expense details
                        val expense = getExpenseFromChatId(projectId, chatId)
                        if (expense != null) {
                            Log.d("ChatRepository", "🔔 Expense found: ${expense.id}, Status: ${expense.status}")
                            
                            // Check if expense is PENDING and sender is a USER (not approver)
                            val isPending = expense.status == com.deeksha.avr.model.ExpenseStatus.PENDING
                            val isUserSender = senderRole.uppercase() != "APPROVER" && 
                                              senderRole.uppercase() != "BUSINESS_HEAD" &&
                                              senderRole.uppercase() != "PRODUCTION HEAD"
                            
                            Log.d("ChatRepository", "🔔 Expense is PENDING: $isPending")
                            Log.d("ChatRepository", "🔔 Sender is USER: $isUserSender (senderRole: $senderRole)")
                            
                            if (isPending && isUserSender) {
                                Log.d("ChatRepository", "🔔 ✅ Conditions met: Notifying approvers for pending expense chat")
                                
                                // Get specific approvers for this expense chat
                                // Smart detection: Returns only approvers who have participated in the chat,
                                // or all project approvers if none have participated yet (first message)
                                val approvers = getApproversForExpenseChat(projectId, chatId)
                                Log.d("ChatRepository", "🔔 Found ${approvers.size} specific approver(s) to notify")
                                Log.d("ChatRepository", "🔔 Approvers: $approvers")
                                
                                // Get project name
                                val projectDoc = projectRepository.getProjectDocument(projectId)
                                val projectName = if (projectDoc != null && projectDoc.exists()) {
                                    projectDoc.get("name") as? String ?: "Unknown Project"
                                } else {
                                    "Unknown Project"
                                }
                                
                                // Send notification only to specific approver(s) who have participated,
                                // or all project approvers if this is the first message
                                for (approverId in approvers) {
                                    try {
                                        // Skip if approver is the sender
                                        if (approverId == senderId) {
                                            Log.d("ChatRepository", "🔔 Skipping approver (is sender): $approverId")
                                            continue
                                        }
                                        
                                        // Get normalized approver ID (approverId from project is already a phone number)
                                        val normalizedApproverId = getChatUserId(approverId)
                                        Log.d("ChatRepository", "🔔 Notifying approver: $approverId -> $normalizedApproverId")
                                        
                                        // Check if this approver already received a notification (is in otherParticipants)
                                        val alreadyNotified = otherParticipants.any { getChatUserId(it) == normalizedApproverId }
                                        if (alreadyNotified) {
                                            Log.d("ChatRepository", "🔔 Approver already notified in chat members: $normalizedApproverId")
                                            // Still send the specific notification for pending expense
                                            // This ensures approvers get a clear notification about pending expenses
                                        }
                                        
                                        // Get approver's role - try multiple ways to find the user document
                                        var approverRole = "APPROVER"
                                        try {
                                            // Try to get user document by normalized ID (which should be phone number as document ID)
                                            val approverDoc = usersCollection.document(normalizedApproverId).get().await()
                                            if (approverDoc.exists()) {
                                                approverRole = approverDoc.get("role") as? String ?: "APPROVER"
                                                Log.d("ChatRepository", "🔔 Found approver role: $approverRole")
                                            } else {
                                                // If not found by normalized ID, try by phone number field
                                                Log.d("ChatRepository", "🔔 User not found by normalized ID, trying by phoneNumber field: $approverId")
                                                val phoneQuery = usersCollection.whereEqualTo("phoneNumber", approverId).limit(1).get().await()
                                                if (!phoneQuery.isEmpty) {
                                                    val userDoc = phoneQuery.documents.first()
                                                    approverRole = userDoc.get("role") as? String ?: "APPROVER"
                                                    Log.d("ChatRepository", "🔔 Found approver by phoneNumber field, role: $approverRole")
                                                } else {
                                                    Log.w("ChatRepository", "🔔 ⚠️ Approver user not found in Firestore, using default role: APPROVER")
                                                    Log.w("ChatRepository", "🔔 ⚠️ Approver ID from project: $approverId")
                                                    Log.w("ChatRepository", "🔔 ⚠️ Normalized ID: $normalizedApproverId")
                                                }
                                            }
                                        } catch (e: Exception) {
                                            Log.e("ChatRepository", "🔔 ❌ Error getting approver role: ${e.message}")
                                            Log.e("ChatRepository", "🔔 Using default role: APPROVER")
                                            e.printStackTrace()
                                        }
                                        
                                        // Create specific notification for approver
                                        // Use approverId (phone number) directly as recipientId, not normalizedApproverId
                                        // This matches how expense submission notifications work and how approvers query notifications
                                        val approverNotification = Notification(
                                            recipientId = approverId, // Use phone number directly (same as expense notifications)
                                            recipientRole = approverRole,
                                            title = "New message about pending expense from $senderName",
                                            message = "Message: $message\n\nExpense: ${expense.category} - ₹${String.format("%.2f", expense.amount)}",
                                            type = NotificationType.CHAT_MESSAGE,
                                            projectId = projectId,
                                            projectName = projectName,
                                            relatedId = expense.id, // Use expense ID as relatedId
                                            isRead = false,
                                            actionRequired = true, // Action required for pending expense
                                            navigationTarget = "expense_chat/${projectId}/${expense.id}",
                                            createdAt = Timestamp.now()
                                        )
                                        
                                        Log.d("ChatRepository", "🔔 Creating notification for approver:")
                                        Log.d("ChatRepository", "   - Recipient ID (phone): '$approverId'")
                                        Log.d("ChatRepository", "   - Recipient Role: $approverRole")
                                        Log.d("ChatRepository", "   - Title: '${approverNotification.title}'")
                                        Log.d("ChatRepository", "   - Message: '${approverNotification.message}'")
                                        Log.d("ChatRepository", "   - Project: $projectName ($projectId)")
                                        Log.d("ChatRepository", "   - Expense ID: ${expense.id}")
                                        
                                        // Generate unique notification ID
                                        val notificationId = "expense_chat_${projectId}_${expense.id}_${System.currentTimeMillis()}"
                                        val notificationWithId = approverNotification.copy(id = notificationId)
                                        
                                        // Save notification to local storage so it appears in notification tab immediately
                                        try {
                                            // @ApplicationContext provides non-null context, use non-null assertion since it's guaranteed
                                            val storageManager = NotificationLocalStorageManager(context!!)
                                            storageManager.saveNotification(notificationWithId)
                                            Log.d("ChatRepository", "💾 Saved notification to local storage for immediate display")
                                            Log.d("ChatRepository", "💾 Notification ID: $notificationId")
                                        } catch (e: Exception) {
                                            Log.e("ChatRepository", "❌ Error saving notification to local storage: ${e.message}", e)
                                        }
                                        
                                        // Notification will also be sent via FCM for push notification
                                        Log.d("ChatRepository", "📧 Approver notification saved locally and will be sent via FCM")
                                    } catch (e: Exception) {
                                        Log.e("ChatRepository", "🔔 ❌ Error notifying approver $approverId: ${e.message}")
                                        e.printStackTrace()
                                    }
                                }
                                
                                Log.d("ChatRepository", "🔔 ========== APPROVER NOTIFICATIONS COMPLETE ==========")
                            } else {
                                Log.d("ChatRepository", "🔔 ⚠️ Conditions not met - Expense not pending or sender is not a user")
                                Log.d("ChatRepository", "🔔   - isPending: $isPending")
                                Log.d("ChatRepository", "🔔   - isUserSender: $isUserSender")
                            }
                        } else {
                            Log.w("ChatRepository", "🔔 ⚠️ Expense not found for chat: $chatId")
                        }
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "🔔 ❌ Error checking pending expense chat notification: ${e.message}")
                        e.printStackTrace()
                        // Don't fail the entire message send if this fails
                    }
                }
                
                // Send FCM push notifications if context is available
                if (context != null) {
                    try {
                        Log.d("ChatRepository", "Message sent successfully to ${otherParticipants.size} recipients")
                        // FCM notifications are handled by the notification system
                        // when messages are stored in Firestore
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "Error processing message: ${e.message}")
                    }
                } else {
                    Log.w("ChatRepository", "Context not provided, message sent without notifications")
                }
            } else {
                Log.w("ChatRepository", "⚠️ ========== NO NOTIFICATIONS SENT ==========")
                Log.w("ChatRepository", "⚠️ No other participants to notify! otherParticipants is empty.")
                Log.w("ChatRepository", "⚠️ This means either:")
                Log.w("ChatRepository", "⚠️   1. Chat has no participants")
                Log.w("ChatRepository", "⚠️   2. Sender ID doesn't match any participant (ID format mismatch)")
                Log.w("ChatRepository", "⚠️   3. Chat only has 1 participant (the sender)")
                Log.w("ChatRepository", "⚠️ Chat participants: $participants")
                Log.w("ChatRepository", "⚠️ SenderId: $senderId")
                Log.w("ChatRepository", "⚠️ Is Expense Chat: ${chatId.startsWith("expense_approval_")}")
                if (chatId.startsWith("expense_approval_")) {
                    Log.e("ChatRepository", "⚠️ ❌ CRITICAL: Expense chat has no recipients for notifications!")
                    Log.e("ChatRepository", "⚠️ ❌ This is a serious issue - expense chat notifications will not work!")
                }
            }
            
                Log.d("ChatRepository", "🎉 ========== SEND MESSAGE SUCCESS ==========")
                true
            } catch (e: Exception) {
                Log.e("ChatRepository", "❌ ========== SEND MESSAGE FAILED ==========")
                Log.e("ChatRepository", "❌ Error sending message: ${e.message}")
                e.printStackTrace()
                false
            }
        }
    }

    // Send an image message
    suspend fun sendImageMessage(
        projectId: String,
        chatId: String, 
        senderId: String, 
        senderName: String, 
        senderRole: String, 
        imageUri: android.net.Uri
    ): Boolean {
        return try {
            Log.d("ChatRepository", "Starting image upload for project: $projectId, chat: $chatId")
            Log.d("ChatRepository", "Image URI: $imageUri")
            Log.d("ChatRepository", "Image URI scheme: ${imageUri.scheme}")
            Log.d("ChatRepository", "Image URI path: ${imageUri.path}")
            Log.d("ChatRepository", "Sender: $senderName ($senderId)")
            
            // Check if URI is valid
            if (imageUri.toString().isEmpty()) {
                Log.e("ChatRepository", "Image URI is empty")
                return false
            }
            
            // Test if the URI is accessible
            try {
                val context = FirebaseAuth.getInstance().app?.applicationContext
                if (context != null) {
                    val inputStream = context.contentResolver.openInputStream(imageUri)
                    if (inputStream == null) {
                        Log.e("ChatRepository", "Cannot access image URI")
                        return false
                    }
                    inputStream.close()
                    Log.d("ChatRepository", "Image URI is accessible")
                }
            } catch (e: Exception) {
                Log.e("ChatRepository", "Error accessing image URI: ${e.message}", e)
                return false
            }
            
            // Upload image to Firebase Storage first
            val storageRef = FirebaseStorage.getInstance().reference
            val imageRef = storageRef.child("chat_images/${projectId}/${chatId}/${System.currentTimeMillis()}.jpg")
            
            Log.d("ChatRepository", "Uploading image to: chat_images/${projectId}/${chatId}/")
            
            // Upload the file
            val uploadTask = imageRef.putFile(imageUri)
            uploadTask.addOnProgressListener { taskSnapshot ->
                val progress = (100.0 * taskSnapshot.bytesTransferred / taskSnapshot.totalByteCount)
                Log.d("ChatRepository", "Upload progress: ${progress.toInt()}%")
            }
            
            // Wait for upload to complete
            val uploadResult = uploadTask.await()
            Log.d("ChatRepository", "Upload completed successfully")
            
            // Get download URL
            val downloadUrl = imageRef.downloadUrl.await()
            Log.d("ChatRepository", "Download URL obtained: $downloadUrl")
            
            if (downloadUrl.toString().isEmpty()) {
                Log.e("ChatRepository", "Download URL is empty")
                return false
            }
            
            // Send message with image URL
            val success = sendMessage(
                projectId = projectId,
                chatId = chatId,
                senderId = senderId,
                senderName = senderName,
                senderRole = senderRole,
                message = "📷 Image",
                messageType = "Media",
                mediaUrl = downloadUrl.toString()
            )
            
            Log.d("ChatRepository", "Message sent with image URL: $success")
            success
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error sending image message: ${e.message}", e)
            Log.e("ChatRepository", "Exception type: ${e.javaClass.simpleName}")
            Log.e("ChatRepository", "Stack trace: ${e.stackTrace.joinToString("\n")}")
            false
        }
    }

    // Get messages for a chat
    fun getChatMessages(projectId: String, chatId: String): Flow<List<Message>> = callbackFlow {
        val messagesCollection = getMessagesCollection(projectId, chatId)
        
        Log.d("ChatRepository", "Setting up message listener for project: $projectId, chat: $chatId")
        
        // Get all messages and sort in memory (handles both old and new formats)
        val listener = messagesCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ChatRepository", "Error listening to messages: ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }
                
                Log.d("ChatRepository", "Received ${snapshot?.documents?.size ?: 0} messages from Firestore")
                
                val messages = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        Log.d("ChatRepository", "Processing message document: ${doc.id}")
                        Log.d("ChatRepository", "Message data: ${doc.data}")
                        
                        // Parse message - new format only has: isGroupMessage, isRead, senderId, text, timestamp, type
                        val data = doc.data ?: return@mapNotNull null
                        
                        // Get timestamp string and parse it to Date for sorting
                        val timestampString = data["timestamp"] as? String ?: ""
                        val timestampDate = if (timestampString.isNotBlank()) {
                            com.deeksha.avr.utils.FormatUtils.parseMessageTimestamp(timestampString)
                        } else {
                            null
                        }
                        val timestampTimestamp = timestampDate?.let { Timestamp(it) }
                        
                        val message = Message(
                            id = doc.id,
                            chatId = "", // Not stored in new format
                            senderId = (data["senderId"] as? String) ?: "",
                            isGroupMessage = (data["isGroupMessage"] as? Boolean) ?: false,
                            isRead = (data["isRead"] as? Boolean) ?: false,
                            text = (data["text"] as? String) ?: "",
                            timestamp = timestampString,
                            type = (data["type"] as? String) ?: "text",
                            // Legacy fields (for backward compatibility with old messages)
                            messageType = (data["messageType"] as? String) ?: "Text",
                            message = (data["message"] as? String) ?: (data["text"] as? String) ?: "",
                            mediaUrl = (data["mediaUrl"] as? String),
                            timestampTimestamp = timestampTimestamp ?: (data["timestampTimestamp"] as? Timestamp),
                            // UI fields (for backward compatibility)
                            senderName = (data["senderName"] as? String) ?: "",
                            senderRole = (data["senderRole"] as? String) ?: "",
                            readBy = (data["readBy"] as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                        )
                        
                        Log.d("ChatRepository", "Successfully parsed message: ${message.text} from senderId: ${message.senderId}")
                        message
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "Error parsing message: ${e.message}", e)
                        null
                    }
                } ?: emptyList()
                
                // Sort messages by timestamp (parse string timestamp if timestampTimestamp is null)
                val sortedMessages = messages.sortedBy { msg ->
                    msg.timestampTimestamp?.toDate()?.time 
                        ?: (msg.timestamp.takeIf { it.isNotBlank() }?.let { 
                            com.deeksha.avr.utils.FormatUtils.parseMessageTimestamp(it)?.time 
                        } ?: 0L)
                }
                
                Log.d("ChatRepository", "Sending ${sortedMessages.size} messages to UI")
                trySend(sortedMessages)
            }
        
        awaitClose { 
            Log.d("ChatRepository", "Removing message listener")
            listener.remove()
        }
    }

    // Mark messages as read
    suspend fun markMessagesAsRead(projectId: String, chatId: String, userId: String) {
        // Use NonCancellable to ensure this operation completes even if the coroutine is cancelled
        withContext(NonCancellable) {
            try {
                Log.d("ChatRepository", "📖 ========== MARK MESSAGES AS READ START ==========")
                Log.d("ChatRepository", "📖 User: $userId, Chat: $chatId, Project: $projectId")
                
                val messagesCollection = getMessagesCollection(projectId, chatId)
                val chatsCollection = getChatsCollection(projectId)
                
                val messages = messagesCollection
                    .whereNotEqualTo("senderId", userId)
                    .get()
                    .await()
                
                Log.d("ChatRepository", "📖 Found ${messages.size()} unread messages to mark as read")
                
                messages.documents.forEach { doc ->
                    // Update isRead field (readBy field is not stored in new format)
                    val currentIsRead = doc.get("isRead") as? Boolean ?: false
                    if (!currentIsRead) {
                        messagesCollection.document(doc.id).update(
                            mapOf(
                                "isRead" to true
                            )
                        ).await()
                    }
                }
                
                // Reset unread count - need to handle both phone and UID formats
                val chat = chatsCollection.document(chatId).get().await()
                val unreadCount = (chat.get("unreadCount") as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { it.value } ?: emptyMap()
                val updatedUnreadCount = mutableMapOf<String, Any>()
                unreadCount.forEach { (k, v) -> updatedUnreadCount[k] = v ?: 0 }
                
                // Try to find user by phone or UID to get both identifiers
                var userPhone = userId
                var userUid = userId
                
                try {
                    // Try to get user document to find both phone and UID
                    val userDoc = usersCollection.document(userId).get().await()
                    if (userDoc.exists()) {
                        val userData = userDoc.data
                        userPhone = userData?.get("phoneNumber") as? String ?: userData?.get("phone") as? String ?: userId
                        userUid = userDoc.id
                    } else {
                        // Try to find by phone number
                        val phoneQuery = usersCollection
                            .whereEqualTo("phoneNumber", userId)
                            .limit(1)
                            .get()
                            .await()
                        
                        if (!phoneQuery.isEmpty) {
                            val doc = phoneQuery.documents.first()
                            userUid = doc.id
                            val userData = doc.data
                            userPhone = userData?.get("phoneNumber") as? String ?: userData?.get("phone") as? String ?: userId
                        }
                    }
                } catch (e: Exception) {
                    Log.w("ChatRepository", "Could not fetch user details, using provided userId: ${e.message}")
                }
                
                // Reset unread count for both phone and UID (in case either is used as key)
                // Also check all existing keys in unreadCount to find any that match the user
                val keysToReset = mutableSetOf<String>()
                keysToReset.add(userPhone)
                keysToReset.add(userUid)
                keysToReset.add(userId)
                
                // Check if any existing keys in unreadCount match the user (by phone or UID)
                unreadCount.keys.forEach { key ->
                    val keyStr = key.toString()
                    // If the key matches userPhone, userUid, or userId, reset it
                    if (keyStr == userPhone || keyStr == userUid || keyStr == userId) {
                        keysToReset.add(keyStr)
                    }
                }
                
                // Reset unread count for all matching keys
                keysToReset.forEach { key ->
                    updatedUnreadCount[key] = 0
                }
                
                Log.d("ChatRepository", "📖 Resetting unread count for user (phone: $userPhone, uid: $userUid, original: $userId)")
                Log.d("ChatRepository", "📖 Keys being reset: $keysToReset")
                Log.d("ChatRepository", "📖 Current unreadCount map: $unreadCount")
                Log.d("ChatRepository", "📖 Updated unreadCount map: $updatedUnreadCount")
                
                // Update unread count - use update() with the map directly
                chatsCollection.document(chatId).update("unreadCount", updatedUnreadCount).await()
                
                // Verify the update was successful
                val verifyChat = chatsCollection.document(chatId).get().await()
                val verifyUnreadCount = (verifyChat.get("unreadCount") as? Map<*, *>)?.mapKeys { it.key.toString() } ?: emptyMap()
                Log.d("ChatRepository", "📖 Verified unreadCount after update: $verifyUnreadCount")
                
                Log.d("ChatRepository", "✅ Successfully marked messages as read and reset unread count")
                Log.d("ChatRepository", "📖 ========== MARK MESSAGES AS READ COMPLETE ==========")
            } catch (e: Exception) {
                Log.e("ChatRepository", "❌ Error marking messages as read: ${e.message}", e)
                e.printStackTrace()
                // Don't re-throw - we want to complete even if there's an error
            }
        }
    }

    // Get user chats
    fun getUserChats(userId: String, projectId: String): Flow<List<Chat>> = callbackFlow {
        var listener: com.google.firebase.firestore.ListenerRegistration? = null
        
        try {
            // Get chats collection - this is a suspend function, so we need to await it
            val chatsCollection = withContext(kotlinx.coroutines.Dispatchers.IO) {
                getChatsCollection(projectId)
            }
            
            Log.d("ChatRepository", "📡 Setting up real-time listener for chats - userId: $userId, projectId: $projectId")
            
            // Helper function to handle chat snapshot (defined before use)
            fun handleChatSnapshot(snapshot: com.google.firebase.firestore.QuerySnapshot?, error: Exception?, flow: kotlinx.coroutines.channels.ProducerScope<List<Chat>>, userId: String) {
                if (error != null) {
                    Log.e("ChatRepository", "❌ Error listening to chats: ${error.message}")
                    // Send empty list instead of closing with error to prevent crash
                    flow.trySend(emptyList())
                    return
                }
                
                Log.d("ChatRepository", "📡 ========== REAL-TIME CHAT UPDATE ==========")
                Log.d("ChatRepository", "📡 Received ${snapshot?.documents?.size ?: 0} chats")
                Log.d("ChatRepository", "📡 Has pending writes: ${snapshot?.metadata?.hasPendingWrites()}")
                Log.d("ChatRepository", "📡 Is from cache: ${snapshot?.metadata?.isFromCache}")
                
                val chats = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val chat = doc.toObject(Chat::class.java)?.copy(id = doc.id)
                        // Log unread counts for debugging
                        chat?.let {
                            val unreadCount = it.unreadCount
                            val rawUnreadCount = doc.get("unreadCount") as? Map<*, *>
                            Log.d("ChatRepository", "📡 Chat ${doc.id}:")
                            Log.d("ChatRepository", "📡   - Parsed unreadCount: $unreadCount")
                            Log.d("ChatRepository", "📡   - Raw unreadCount: $rawUnreadCount")
                            // Check specific user's unread count
                            val userUnreadCount = (unreadCount[userId] as? Number)?.toInt() ?: 0
                            Log.d("ChatRepository", "📡   - User ($userId) unread count: $userUnreadCount")
                        }
                        chat
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "❌ Error parsing chat: ${e.message}", e)
                        null
                    }
                } ?: emptyList()
                
                // Sort by lastMessageTime in memory (descending - most recent first)
                val sortedChats = chats.sortedByDescending { chat ->
                    chat.lastMessageTime?.seconds ?: 0L
                }
                
                Log.d("ChatRepository", "📡 Sending ${sortedChats.size} chats to UI")
                flow.trySend(sortedChats)
            }
            
            // Remove orderBy to avoid requiring a composite index
            // We'll sort in memory instead
            // Try participants first, fallback to members for backward compatibility
            listener = try {
                chatsCollection
                    .whereArrayContains("participants", userId)
                    .addSnapshotListener { snapshot, error ->
                        handleChatSnapshot(snapshot, error, this@callbackFlow, userId)
                    }
            } catch (e: Exception) {
                // Fallback to old "members" field for backward compatibility
                chatsCollection
                    .whereArrayContains("members", userId)
                    .addSnapshotListener { snapshot, error ->
                        handleChatSnapshot(snapshot, error, this@callbackFlow, userId)
                    }
            }
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error setting up chat listener: ${e.message}", e)
            e.printStackTrace()
            // Send empty list on error to prevent crash
            trySend(emptyList())
        }
        
        awaitClose { 
            Log.d("ChatRepository", "📡 Removing chat listener")
            listener?.remove()
        }
    }

    // Get Production Head by role
    private suspend fun getBusinessHeadByRole(): ChatMember? {
        return try {
            Log.d("ChatRepository", "Fetching Production Head by role...")
            // Try different role formats
            val roleVariations = listOf("BUSINESS_HEAD", "Production Head", "BUSINESS_HEAD", "PRODUCTION HEAD")
            
            for (roleFormat in roleVariations) {
                Log.d("ChatRepository", "Trying role format: '$roleFormat'")
                val querySnapshot = usersCollection
                    .whereEqualTo("role", roleFormat)
                    .get()
                    .await()
            
                if (!querySnapshot.isEmpty) {
                    val document = querySnapshot.documents.first()
                    val userData = document.data
                    
                    if (userData != null) {
                        val deviceInfoData = userData["deviceInfo"] as? Map<*, *>
                        val isOnline = deviceInfoData?.get("isOnline") as? Boolean ?: false
                        val lastLoginAt = deviceInfoData?.get("lastLoginAt") as? Long ?: 0L
                        
                        val member = ChatMember(
                            userId = document.id,
                            name = userData["name"] as? String ?: "Unknown",
                            phone = userData["phoneNumber"] as? String ?: userData["phone"] as? String ?: "",
                            role = UserRole.BUSINESS_HEAD,
                            isOnline = isOnline,
                            lastSeen = lastLoginAt
                        )
                        
                        Log.d("ChatRepository", "Found Production Head with role '$roleFormat': ${member.name} (${member.userId})")
                        return member
                    } else {
                        Log.w("ChatRepository", "Production Head user data is null for role '$roleFormat'")
                    }
                } else {
                    Log.d("ChatRepository", "No Production Head found with role '$roleFormat'")
                }
            }
            
            Log.w("ChatRepository", "No Production Head found in users collection with any role format")
            null
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error fetching Production Head by role: ${e.message}", e)
            null
        }
    }

    // Get user details by ID
    suspend fun getUserById(userId: String): ChatMember? {
        return try {
            val userDoc = usersCollection.document(userId).get().await()
            val userData = userDoc.data
            
            if (userData != null) {
                val deviceInfoData = userData["deviceInfo"] as? Map<*, *>
                val isOnline = deviceInfoData?.get("isOnline") as? Boolean ?: false
                val lastLoginAt = deviceInfoData?.get("lastLoginAt") as? Long ?: 0L
                
                val roleString = userData["role"] as? String
                val userRole = when (roleString?.uppercase()?.replace(" ", "_")) {
                    "APPROVER" -> UserRole.APPROVER
                    "BUSINESS_HEAD" -> UserRole.BUSINESS_HEAD
                    "ADMIN" -> UserRole.ADMIN
                    else -> UserRole.USER
                }
                
                ChatMember(
                    userId = userId,
                    name = userData["name"] as? String ?: "Unknown",
                    phone = userData["phoneNumber"] as? String ?: userData["phone"] as? String ?: "",
                    role = userRole,
                    isOnline = isOnline,
                    lastSeen = lastLoginAt
                )
            } else null
        } catch (e: Exception) {
            Log.e("ChatRepository", "Error getting user: ${e.message}")
            null
        }
    }
    
    // Get expenseChats for a specific expense
    fun getExpenseChats(projectId: String, expenseId: String): Flow<List<com.deeksha.avr.model.ExpenseChat>> = callbackFlow {
        Log.d("ChatRepository", "📋 Loading expenseChats for expense: $expenseId in project: $projectId")
        
        try {
            val expenseChatsCollection = getExpenseChatsCollection(projectId, expenseId)
            
            val listener = expenseChatsCollection
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("ChatRepository", "❌ Error loading expenseChats: ${error.message}")
                        close(error)
                        return@addSnapshotListener
                    }
                    
                    if (snapshot != null) {
                        Log.d("ChatRepository", "📋 Received snapshot with ${snapshot.documents.size} documents")
                        val expenseChats = snapshot.documents.mapNotNull { doc ->
                            try {
                                val data = doc.data ?: return@mapNotNull null
                                Log.d("ChatRepository", "📋 Parsing expenseChat doc: ${doc.id}, data keys: ${data.keys}")
                                
                                val expenseChat = com.deeksha.avr.model.ExpenseChat(
                                    id = doc.id,
                                    mediaURL = data["mediaURL"] as? String,
                                    mention = data["mention"] as? String,
                                    senderId = data["senderId"] as? String ?: "",
                                    senderRole = data["senderRole"] as? String ?: "",
                                    textMessage = data["textMessage"] as? String ?: "",
                                    timestamp = data["timestamp"] as? Timestamp
                                )
                                
                                Log.d("ChatRepository", "📋 Parsed expenseChat: ${expenseChat.senderId} - ${expenseChat.textMessage}")
                                expenseChat
                            } catch (e: Exception) {
                                Log.e("ChatRepository", "❌ Error parsing expenseChat doc ${doc.id}: ${e.message}", e)
                                null
                            }
                        }
                        
                        Log.d("ChatRepository", "📋 Loaded ${expenseChats.size} expenseChats")
                        trySend(expenseChats)
                    } else {
                        Log.w("ChatRepository", "📋 Snapshot is null")
                        trySend(emptyList())
                    }
                }
            
            awaitClose { listener.remove() }
        } catch (e: Exception) {
            Log.e("ChatRepository", "❌ Error setting up expenseChats listener: ${e.message}", e)
            close(e)
        }
    }
}
