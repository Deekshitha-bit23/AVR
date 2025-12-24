package com.deeksha.avr.repository

import android.util.Log
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.VideoLibrary
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.Phase
import com.deeksha.avr.model.PhaseWithDepartments
import com.deeksha.avr.model.Department
import com.deeksha.avr.model.LineItem
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.TemporaryApprover
import com.deeksha.avr.model.isExpired
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val temporaryApproverRepository: TemporaryApproverRepository,
    private val authRepository: AuthRepository
) {
    
    // Helper function to parse project from Firestore document
    private fun parseProjectFromDocument(doc: com.google.firebase.firestore.DocumentSnapshot): Project? {
        return try {
            val projectData = doc.data ?: return null
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            
            // Convert Timestamp to String for dates
            // Check both startDate and plannedDate (for backward compatibility)
            val startDateString = when {
                projectData.containsKey("startDate") -> {
                    when (val startDate = projectData["startDate"]) {
                is com.google.firebase.Timestamp -> dateFormatter.format(startDate.toDate())
                        is String -> if (startDate.isNotBlank()) startDate else null
                        else -> null
                    }
                }
                projectData.containsKey("plannedDate") -> {
                    when (val plannedDate = projectData["plannedDate"]) {
                        is com.google.firebase.Timestamp -> dateFormatter.format(plannedDate.toDate())
                        is String -> if (plannedDate.isNotBlank()) plannedDate else null
                        else -> null
                    }
                }
                else -> null
            }
            
            if (startDateString != null) {
                Log.d("ProjectRepository", "📅 Parsed startDate/plannedDate for project ${doc.id}: $startDateString")
            }
            
            val endDateString = when (val endDate = projectData["endDate"]) {
                is com.google.firebase.Timestamp -> dateFormatter.format(endDate.toDate())
                is String -> endDate
                else -> null
            }
            
            val handoverDateString = when (val handoverDate = projectData["handoverDate"]) {
                is com.google.firebase.Timestamp -> dateFormatter.format(handoverDate.toDate())
                is String -> if (handoverDate.isNotBlank()) handoverDate else null
                else -> null
            }
            
            if (handoverDateString != null) {
                Log.d("ProjectRepository", "📅 Parsed handoverDate for project ${doc.id}: $handoverDateString")
            } else {
                Log.d("ProjectRepository", "⚠️ No handoverDate found for project ${doc.id} (raw value: ${projectData["handoverDate"]})")
            }
            
            val maintenanceDateString = when (val maintenanceDate = projectData["maintenanceDate"]) {
                is com.google.firebase.Timestamp -> dateFormatter.format(maintenanceDate.toDate())
                is String -> if (maintenanceDate.isNotBlank()) maintenanceDate else null
                else -> null
            }
            
            // Log maintenance date for debugging
            if (maintenanceDateString != null) {
                Log.d("ProjectRepository", "📅 Parsed maintenanceDate for project ${doc.id}: $maintenanceDateString")
            } else {
                Log.d("ProjectRepository", "⚠️ No maintenanceDate found for project ${doc.id} (raw value: ${projectData["maintenanceDate"]})")
            }
            
            // Handle createdAt and updatedAt - ensure they're non-null Timestamps
            val createdAt = when (val created = projectData["createdAt"]) {
                is com.google.firebase.Timestamp -> created
                else -> com.google.firebase.Timestamp.now()
            }
            
            val updatedAt = when (val updated = projectData["updatedAt"]) {
                is com.google.firebase.Timestamp -> updated
                else -> com.google.firebase.Timestamp.now()
            }
            
            // Handle managerIds - check both new field and legacy managerId
            val managerIds = when {
                projectData.containsKey("managerIds") -> (projectData["managerIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
                else -> {
                    val legacyManagerId = projectData["managerId"] as? String
                    if (!legacyManagerId.isNullOrEmpty()) listOf(legacyManagerId) else emptyList()
                }
            }
            
            Project(
                id = doc.id,
                name = projectData["name"] as? String ?: "",
                description = projectData["description"] as? String ?: "",
                client = projectData["client"] as? String ?: "",
                location = projectData["location"] as? String ?: "",
                currency = projectData["currency"] as? String ?: "",
                budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                status = projectData["status"] as? String ?: "INACTIVE",
                startDate = startDateString,
                endDate = endDateString,
                handoverDate = handoverDateString,
                maintenanceDate = maintenanceDateString,
                teamMembers = (projectData["teamMembers"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                managerIds = managerIds,
                tempApproverID = projectData["tempApproverID"] as? String,
                Allow_Template_Overrides = projectData["Allow_Template_Overrides"] as? Boolean,
                createdAt = createdAt,
                updatedAt = updatedAt,
                // Legacy fields for backward compatibility
                spent = (projectData["spent"] as? Number)?.toDouble(),
                managerId = projectData["managerId"] as? String,
                approverIds = (projectData["approverIds"] as? List<*>)?.mapNotNull { it as? String },
                BusinessHeadIds = (projectData["BusinessHeadIds"] as? List<*>)?.mapNotNull { it as? String },
                code = projectData["code"] as? String,
                departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues { 
                    (it.value as? Number)?.toDouble() ?: 0.0 
                },
                categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String },
                temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String,
                rejectionReason = projectData["rejectionReason"] as? String,
                rejectedBy = projectData["rejectedBy"] as? String,
                // Suspension fields
                isSuspended = projectData["isSuspended"] as? Boolean,
                suspensionDate = projectData["suspensionDate"] as? String,
                suspensionReason = projectData["suspensionReason"] as? String
            ).also {
                // Log suspension fields for debugging
                if (it.isSuspended == true) {
                    Log.d("ProjectRepository", "📋 Parsed suspension fields for project ${doc.id}: isSuspended=${it.isSuspended}, suspensionDate=${it.suspensionDate}, suspensionReason=${it.suspensionReason}")
                }
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error parsing project document ${doc.id}: ${e.message}", e)
            null
        }
    }
    
    fun getUserProjects(userId: String): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch projects for user: $userId (from customers/{customerId}/Projects)")
        
        // Get customer ID first with retry mechanism
        var customerId: String? = null
        var retryCount = 0
        val maxRetries = 3
        
        while (customerId == null && retryCount < maxRetries) {
            try {
                customerId = getCurrentUserCustomerId()
                if (customerId == null) {
                    retryCount++
                    if (retryCount < maxRetries) {
                        Log.w("ProjectRepository", "⚠️ No customer ID found, retrying... ($retryCount/$maxRetries)")
                        delay(1000L * retryCount) // Exponential backoff
                    }
                }
            } catch (e: Exception) {
                Log.e("ProjectRepository", "❌ Error getting customer ID: ${e.message}")
                retryCount++
                if (retryCount < maxRetries) {
                    delay(1000L * retryCount)
                }
            }
        }
        
        if (customerId == null) {
            Log.e("ProjectRepository", "❌ No customer ID found for user after $maxRetries retries")
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        Log.d("ProjectRepository", "📧 Using customer ID: $customerId for user: $userId")
        
        // Normalize phone number (remove +91 prefix if present)
        val normalizedUserId = userId.replace("+91", "").trim()
        Log.d("ProjectRepository", "🔍 Querying: customers/$customerId/projects where teamMembers contains '$normalizedUserId' (normalized from '$userId')")
        
        var listener: com.google.firebase.firestore.ListenerRegistration? = null
        
        try {
            // Try querying with normalized phone number first
            listener = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .whereArrayContains("teamMembers", normalizedUserId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("ProjectRepository", "❌ Error fetching user projects: ${error.message}")
                        Log.e("ProjectRepository", "❌ Error code: ${error.code}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    
                    var projectCount = snapshot?.documents?.size ?: 0
                    Log.d("ProjectRepository", "📊 Received $projectCount projects for user $normalizedUserId from customers/$customerId/Projects")
                    
                    // Log first few projects' teamMembers for debugging
                    snapshot?.documents?.take(3)?.forEach { doc ->
                        val teamMembers = doc.data?.get("teamMembers") as? List<*>
                        Log.d("ProjectRepository", "🔍 Project ${doc.id} teamMembers: $teamMembers")
                        Log.d("ProjectRepository", "🔍 Looking for userId: $normalizedUserId in teamMembers")
                        val contains = teamMembers?.any { it.toString().replace("+91", "").trim() == normalizedUserId } == true
                        Log.d("ProjectRepository", "🔍 Match found: $contains")
                    }
                    
                    // If no projects found, log a warning
                    if (projectCount == 0) {
                        Log.w("ProjectRepository", "⚠️ No projects found for user $normalizedUserId in customer $customerId")
                        Log.w("ProjectRepository", "⚠️ This might indicate:")
                        Log.w("ProjectRepository", "   1. User is not assigned to any projects")
                        Log.w("ProjectRepository", "   2. Customer ID mismatch")
                        Log.w("ProjectRepository", "   3. Phone number format mismatch in teamMembers array")
                    }
                    
                    val projects = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            parseProjectFromDocument(doc)
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing project ${doc.id}: ${e.message}")
                            null
                        }
                    } ?: emptyList()
                    
                    // Skip expensive status checks during initial load for better performance
                    // Status will be checked on-demand when project is opened
                    Log.d("ProjectRepository", "🎯 Sending ${projects.size} projects for user $userId to UI")
                    
                    trySend(projects)
                }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error setting up listener: ${e.message}", e)
            trySend(emptyList())
            close(e)
            return@callbackFlow
        }
        
        awaitClose { 
            Log.d("ProjectRepository", "🔚 Closing user projects listener for user: $userId")
            listener?.remove()
        }
    }

    /**
     * Get projects where the user is a temporary approver
     */
    fun getTemporaryApproverProjects(userId: String): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch temporary approver projects for user: $userId (from customers/{customerId}/Projects)")
        Log.d("ProjectRepository", "📱 User ID type: ${userId::class.simpleName}, length: ${userId.length}")

        // Get customer ID first
        val customerId = kotlinx.coroutines.runBlocking { getCurrentUserCustomerId() }
        if (customerId == null) {
            Log.e("ProjectRepository", "❌ No customer ID found for temporary approver")
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        Log.d("ProjectRepository", "📧 Using customer ID: $customerId for temporary approver: $userId")

        val listener = firestore.collection("customers")
            .document(customerId)
            .collection("projects")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching temporary approver projects: ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }

                Log.d("ProjectRepository", "📊 Received ${snapshot?.documents?.size ?: 0} projects for temporary approver check")

                val allProjects = snapshot?.documents?.mapNotNull { doc ->
                    Log.d("ProjectRepository", "🔍 Processing project document: ${doc.id}")
                    parseProjectFromDocument(doc)?.also { project ->
                        Log.d("ProjectRepository", "📋 Project ${project.name}: temporaryApproverPhone='${project.temporaryApproverPhone}'")
                    }
                } ?: emptyList()

                // Filter projects where user is a temporary approver (only accepted assignments)
                val temporaryProjects = allProjects.filter { project ->
                    // Normalize phone numbers for comparison (remove +91, spaces, etc.)
                    val projectPhone = project.temporaryApproverPhone ?: ""
                    val normalizedProjectPhone = projectPhone.replace("+91", "").replace(" ", "").trim()
                    val normalizedUserId = userId.replace("+91", "").replace(" ", "").trim()
                    
                    val isMatch = normalizedProjectPhone == normalizedUserId
                    Log.d("ProjectRepository", "🔍 Checking project ${project.name}:")
                    Log.d("ProjectRepository", "   - temporaryApproverPhone='$projectPhone' -> normalized='$normalizedProjectPhone'")
                    Log.d("ProjectRepository", "   - userId='$userId' -> normalized='$normalizedUserId'")
                    Log.d("ProjectRepository", "   - Match: $isMatch")
                    isMatch
                }

                // Filter out rejected assignments - rejected assignments have empty temporaryApproverPhone
                // because the reject logic removes this field from the project document
                val acceptedTemporaryProjects = temporaryProjects.filter { project ->
                    val hasTemporaryApproverPhone = !project.temporaryApproverPhone.isNullOrEmpty()
                    Log.d("ProjectRepository", "🔍 Project ${project.name}: hasTemporaryApproverPhone=$hasTemporaryApproverPhone")
                    hasTemporaryApproverPhone
                }
                
                // Filter out projects where delegation has expired
                // Note: We'll do this filtering in a different way since we can't call suspend functions in filter
                val activeTemporaryProjects = acceptedTemporaryProjects

                // Skip expensive status checks during initial load for better performance
                Log.d("ProjectRepository", "🎯 Sending ${activeTemporaryProjects.size} active temporary approver projects for user $userId to UI")
                
                trySend(activeTemporaryProjects)
            }
        
        awaitClose { 
            Log.d("ProjectRepository", "🔚 Closing temporary approver projects listener for user: $userId")
            listener.remove() 
        }
    }

    fun getApproverProjects(userId: String): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch projects for approver: $userId (from customers/{customerId}/Projects)")

        // Get customer ID first
        val customerId = kotlinx.coroutines.runBlocking { getCurrentUserCustomerId() }
        if (customerId == null) {
            Log.e("ProjectRepository", "❌ No customer ID found for approver")
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        Log.d("ProjectRepository", "📧 Using customer ID: $customerId for approver: $userId")

        val listener = firestore.collection("customers")
            .document(customerId)
            .collection("projects")
            .whereArrayContains("managerIds", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching approver projects: ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }

                Log.d("ProjectRepository", "📊 Received ${snapshot?.documents?.size ?: 0} projects for approver $userId from customers/$customerId/Projects")

                val regularProjects = snapshot?.documents?.mapNotNull { doc ->
                    parseProjectFromDocument(doc)
                } ?: emptyList()

                // For now, we'll only show regular projects
                // Temporary approver projects will be handled by a separate query
                val temporaryProjects = emptyList<Project>()

                // Combine regular and temporary projects
                val allProjects = (regularProjects + temporaryProjects).distinctBy { it.id }

                // Skip expensive status checks during initial load for better performance
                Log.d("ProjectRepository", "🎯 Sending ${allProjects.size} projects for user $userId to UI (${regularProjects.size} regular + ${temporaryProjects.size} temporary)")
                
                trySend(allProjects)
            }
        
        awaitClose { 
            Log.d("ProjectRepository", "🔚 Closing user projects listener for user: $userId")
            listener.remove() 
        }
    }
    
    // Get a single project by ID - ONLY from Project1 collection
    suspend fun getProjectById(projectId: String): Project? {
        return try {
            Log.d("ProjectRepository", "🔍 Getting project by ID: $projectId (from customers/{customerId}/Projects)")
            
            // First, try to get from current user's customer (most common case)
            val customerId = getCurrentUserCustomerId()
            if (customerId != null) {
                val document = firestore.collection("customers")
                    .document(customerId)
                    .collection("projects")
                    .document(projectId)
                    .get()
                    .await()
                
                if (document.exists()) {
                    val project = parseProjectFromDocument(document)
                    if (project != null) {
                        Log.d("ProjectRepository", "✅ Found project in current customer: ${project.name}")
                            return checkAndSuspendProjectIfNeeded(project)
                    }
                }
            }
            
            // If not found in current customer, search across all customers
            Log.d("ProjectRepository", "🔍 Project not found in current customer, searching all customers...")
            val customersSnapshot = firestore.collection("customers").get().await()
            
            for (customerDoc in customersSnapshot.documents) {
                val customerId = customerDoc.id
                try {
                    val document = firestore.collection("customers")
                        .document(customerId)
                        .collection("projects")
                        .document(projectId)
                        .get()
                        .await()
                    
                    if (document.exists()) {
                        val project = parseProjectFromDocument(document)
                        if (project != null) {
                            Log.d("ProjectRepository", "✅ Found project in customer $customerId: ${project.name}")
                            return checkAndSuspendProjectIfNeeded(project)
                        }
                    }
                } catch (e: Exception) {
                    Log.w("ProjectRepository", "⚠️ Error checking customer $customerId: ${e.message}")
                }
            }
            
            Log.d("ProjectRepository", "❌ Project not found in any customer")
            null
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting project by ID: ${e.message}", e)
            null
        }
    }
    
    /**
     * Get customer ID by email. If not found, returns null.
     */
    suspend fun getCustomerIdByEmail(email: String): String? {
        return try {
            val querySnapshot = firestore.collection("customers")
                .whereEqualTo("email", email)
                .limit(1)
                .get()
                .await()
            
            if (!querySnapshot.isEmpty) {
                querySnapshot.documents.first().id
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting customer by email: ${e.message}")
            null
        }
    }
    
    /**
     * Get or create customer for the given email
     */
    suspend fun getOrCreateCustomer(email: String, name: String, phoneNumber: String? = null): Result<String> {
        return try {
            // First try to get existing customer
            val existingCustomerId = getCustomerIdByEmail(email)
            if (existingCustomerId != null) {
                return Result.success(existingCustomerId)
            }
            
            // Create new customer if not found
            val customer = com.deeksha.avr.model.Customer(
                name = name,
                email = email,
                phoneNumber = phoneNumber,
                businessName = "",
                location = null,
                createdAt = com.google.firebase.Timestamp.now(),
                updatedAt = com.google.firebase.Timestamp.now()
            )
            
            val docRef = firestore.collection("customers").add(customer).await()
            Log.d("ProjectRepository", "✅ Created new customer: ${docRef.id}")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting or creating customer: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Get or create customer document with specific UID as document ID
     */
    suspend fun getOrCreateCustomerWithUid(uid: String, email: String, name: String, phoneNumber: String? = null): Result<String> {
        return try {
            // Check if customer document with this UID exists
            val customerDoc = firestore.collection("customers").document(uid).get().await()
            if (customerDoc.exists()) {
                Log.d("ProjectRepository", "✅ Customer document already exists with UID: $uid")
                // Update customer info if needed (don't overwrite existing data)
                val existingData = customerDoc.data
                if (existingData != null) {
                    val updates = mutableMapOf<String, Any>()
                    if (existingData["email"] != email && email.isNotBlank()) updates["email"] = email
                    if (existingData["name"] != name && name.isNotBlank()) updates["name"] = name
                    if (existingData["phoneNumber"] != phoneNumber && phoneNumber != null && phoneNumber.isNotBlank()) {
                        updates["phoneNumber"] = phoneNumber
                    }
                    if (updates.isNotEmpty()) {
                        updates["updatedAt"] = com.google.firebase.Timestamp.now()
                        firestore.collection("customers").document(uid).update(updates).await()
                        Log.d("ProjectRepository", "✅ Updated customer document with UID: $uid")
                    }
                }
                return Result.success(uid)
            }
            
            // Create customer document with UID as document ID (only if it doesn't exist)
            val customer = com.deeksha.avr.model.Customer(
                name = name,
                email = email,
                phoneNumber = phoneNumber,
                businessName = "",
                location = null,
                createdAt = com.google.firebase.Timestamp.now(),
                updatedAt = com.google.firebase.Timestamp.now()
            )
            
            firestore.collection("customers").document(uid).set(customer).await()
            Log.d("ProjectRepository", "✅ Created customer document with UID: $uid")
            Result.success(uid)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting or creating customer with UID: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Get customer by customer ID
     */
    suspend fun getCustomerById(customerId: String): com.deeksha.avr.model.Customer? {
        return try {
            val document = firestore.collection("customers")
                .document(customerId)
                .get()
                .await()
            
            if (document.exists()) {
                val data = document.data
                if (data != null) {
                    com.deeksha.avr.model.Customer(
                        id = document.id,
                        name = data["name"] as? String ?: "",
                        email = data["email"] as? String ?: "",
                        phoneNumber = data["phoneNumber"] as? String,
                        businessName = data["businessName"] as? String ?: "",
                        businessType = data["businessType"] as? String,
                        location = data["location"] as? String,
                        createdAt = data["createdAt"] as? com.google.firebase.Timestamp ?: com.google.firebase.Timestamp.now(),
                        updatedAt = data["updatedAt"] as? com.google.firebase.Timestamp ?: com.google.firebase.Timestamp.now()
                    )
                } else {
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting customer by ID: ${e.message}", e)
            null
        }
    }
    
    /**
     * Get current user's customer ID
     * - For Production Head: Use their UID as customerId
     * - For Users/Approvers: Use their customerId field from the user document (don't create customer documents)
     */
    suspend fun getCurrentUserCustomerId(): String? {
        return try {
            // Get Firebase Auth current user UID
            val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            if (firebaseUser == null || firebaseUser.uid.isBlank()) {
                Log.w("ProjectRepository", "⚠️ No Firebase user found")
                return null
            }
            
            // Get current user from Firestore to check their role and customerId
            val currentUser = authRepository.getCurrentUserFromFirebase()
            if (currentUser == null) {
                Log.w("ProjectRepository", "⚠️ No current user found in Firestore")
                return null
            }
            
            // Check if user is Production Head
            if (currentUser.role == com.deeksha.avr.model.UserRole.BUSINESS_HEAD) {
                // For Production Head: Use their UID as customerId and ensure customer document exists
                val customerId = firebaseUser.uid
                Log.d("ProjectRepository", "📧 Production Head - Using UID as customer ID: $customerId")
                
                val userEmail = if (currentUser.email.isNotBlank()) {
                    currentUser.email
                } else if (currentUser.phone.isNotBlank()) {
                    "${currentUser.phone}@avr.local"
                } else {
                    "user@avr.local"
                }
                
                // Ensure customer document exists with this UID (only for Production Head)
                getOrCreateCustomerWithUid(
                    uid = customerId,
                    email = userEmail,
                    name = currentUser.name.ifBlank { "User ${currentUser.phone}" },
                    phoneNumber = currentUser.phone
                )
                
                return customerId
            } else {
                // For Users/Approvers: ownerID is the Production Head's UID who created them
                // This ownerID should be used as customerId to query projects
                // Projects are stored under customers/{BusinessHeadUID}/projects
                var customerId = currentUser.customerId
                
                // Always try to get ownerID directly from user document (most reliable)
                // ownerID = Production Head's UID = customer ID for projects
                try {
                    val phoneNumber = currentUser.phone
                    if (phoneNumber.isNotBlank()) {
                        // Query user document by phone number to get ownerID
                        val userQuery = firestore.collection("users")
                            .whereEqualTo("phoneNumber", phoneNumber)
                            .limit(1)
                            .get()
                            .await()
                        
                        if (!userQuery.isEmpty) {
                            val userDoc = userQuery.documents.first()
                            val ownerID = userDoc.data?.get("ownerID") as? String
                            if (ownerID != null && ownerID.isNotBlank()) {
                                customerId = ownerID
                                Log.d("ProjectRepository", "📧 User/Approver - Found ownerID (Production Head UID): $customerId")
                                Log.d("ProjectRepository", "📧 This is the Production Head who created this user")
                            } else {
                                Log.w("ProjectRepository", "⚠️ User document has no ownerID field")
                                Log.w("ProjectRepository", "⚠️ User document data keys: ${userDoc.data?.keys}")
                            }
                        } else {
                            Log.w("ProjectRepository", "⚠️ User document not found for phone: $phoneNumber")
                        }
                    }
                } catch (e: Exception) {
                    Log.e("ProjectRepository", "❌ Error getting ownerID from user document: ${e.message}", e)
                }
                
                if (customerId != null && customerId.isNotBlank()) {
                    Log.d("ProjectRepository", "📧 User/Approver - Using customerId (from ownerID): $customerId")
                    Log.d("ProjectRepository", "📧 Projects will be queried from: customers/$customerId/projects")
                    return customerId
                } else {
                    Log.w("ProjectRepository", "⚠️ User/Approver has no ownerID field. Cannot find projects.")
                    Log.w("ProjectRepository", "⚠️ User phone: ${currentUser.phone}, User name: ${currentUser.name}")
                    Log.w("ProjectRepository", "⚠️ ownerID should be the Production Head's UID who created this user")
                    return null
                }
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting current user customer ID: ${e.message}", e)
            null
        }
    }
    
   /**
     * Get current user's identifier
     * - Fetches current user from Firebase Authentication
     * - IF phone number exists: returns it starting from index 3 (removes first 3 chars like "+91")
     * - ELSE returns the User UID
     */
    fun getCurrentUserIdentifier(): String? {
        return try {
            val firebaseUser = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser
            
            if (firebaseUser == null) {
                android.util.Log.w("ProjectRepository", "⚠️ No Firebase user found")
                return null
            }

            val phoneNumber = firebaseUser.phoneNumber

            if (!phoneNumber.isNullOrBlank()) {
                // Safety check: Ensure string is long enough before slicing
                if (phoneNumber.length > 3) {
                    val slicedNumber = phoneNumber.substring(3)
                    android.util.Log.d("ProjectRepository", "✅ User identified by Phone (sliced): $slicedNumber")
                    return slicedNumber
                } else {
                    // Fallback if number is unusually short (e.g. just "+91")
                    android.util.Log.w("ProjectRepository", "⚠️ Phone number too short to slice, returning original: $phoneNumber")
                    return phoneNumber
                }
            } else {
                // Return UID if phone is null
                val uid = firebaseUser.uid
                android.util.Log.d("ProjectRepository", "✅ User identified by UID: $uid")
                return uid
            }

        } catch (e: Exception) {
            android.util.Log.e("ProjectRepository", "❌ Error getting user identifier: ${e.message}", e)
            null
        }
    }
    /**
     * Add a phase override request to Firebase
     * Path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}/requests/{requestId}
     */
    suspend fun addPhaseOverrideRequest(
        projectId: String,
        phaseId: String,
        reason: String,
        extendedDate: String,
        userPhoneNumber: String,
        phase: Phase
    ): Result<String> {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Customer not found for project"))
            }
            
            Log.d("ProjectRepository", "📝 Adding phase override request for phase: $phaseId in project: $projectId")
            
            // Create request document
            val requestData = hashMapOf<String, Any>(
                "createdAt" to com.google.firebase.Timestamp.now(),
                "extendedDate" to extendedDate,
                "reason" to reason,
                "reasonToReact" to "",
                "status" to "PENDING",
                "updatedAt" to com.google.firebase.Timestamp.now(),
                "userID" to userPhoneNumber,
                "categories" to hashMapOf<String, Any>(
                    "createdAt" to com.google.firebase.Timestamp.now()
                ),
                "departments" to hashMapOf<String, Any>().apply {
                    // Add all department budgets
                    phase.departments.forEach { (deptName, budget) ->
                        put(deptName, budget)
                    }
                    // Add phase details
                    put("endDate", phase.endDate ?: "")
                    put("isEnabled", phase.isEnabled)
                    put("phaseName", phase.phaseName)
                    put("phaseNumber", phase.phaseNumber)
                    put("startDate", phase.startDate ?: "")
                    put("updatedAt", phase.updatedAt)
                }
            )
            
            val requestRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .document()
            
            val requestId = requestRef.id
            
            // Add the id field to the request data
            requestData["id"] = requestId
            
            requestRef.set(requestData).await()
            
            Log.d("ProjectRepository", "✅ Phase override request added successfully with ID: $requestId")
            
            Result.success(requestId)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error adding phase override request: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Get phase override requests for a specific phase
     * Path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}/requests
     */
    suspend fun getPhaseOverrideRequests(
        projectId: String,
        phaseId: String,
        userPhoneNumber: String
    ): List<Map<String, Any>> {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return emptyList()
            }
            
            Log.d("ProjectRepository", "🔍 Fetching phase override requests for phase: $phaseId")
            
            val requestsSnapshot = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .whereEqualTo("userID", userPhoneNumber)
                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .get()
                .await()
            
            val requests = requestsSnapshot.documents.map { doc ->
                val data = doc.data ?: emptyMap()
                data.toMutableMap().apply {
                    put("id", doc.id)
                }
            }
            
            Log.d("ProjectRepository", "✅ Found ${requests.size} requests for phase: $phaseId")
            requests
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error fetching phase override requests: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Check if a phase has an approved override request
     * Returns true if the phase has at least one approved request
     */
    suspend fun hasApprovedPhaseRequest(projectId: String, phaseId: String): Boolean {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return false
            }
            
            val requestsSnapshot = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .whereEqualTo("status", "APPROVED")
                .limit(1)
                .get()
                .await()
            
            val hasApproved = !requestsSnapshot.isEmpty
            Log.d("ProjectRepository", "🔍 Phase $phaseId has approved request: $hasApproved")
            hasApproved
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking approved phase request: ${e.message}", e)
            false
        }
    }
    
    /**
     * Get all pending phase override requests for a project (across all phases)
     * Path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}/requests
     * Optimized with parallel queries for faster loading
     */
    suspend fun getAllPendingPhaseRequests(projectId: String): List<Map<String, Any>> {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return emptyList()
            }
            
            Log.d("ProjectRepository", "🔍 Fetching all pending phase requests for project: $projectId")
            
            // Get all phases for the project
            val phases = getPhasesForProject(projectId)
            
            // Fetch requests from all phases in parallel for faster loading
            val allRequests = coroutineScope {
                phases.map { phase ->
                    async {
                        try {
                            val requestsSnapshot = firestore.collection("customers")
                                .document(customerId)
                                .collection("projects")
                                .document(projectId)
                                .collection("phases")
                                .document(phase.id)
                                .collection("requests")
                                .whereEqualTo("status", "PENDING")
                                .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                                .get()
                                .await()
                            
                            requestsSnapshot.documents.map { doc ->
                                val data = doc.data ?: emptyMap()
                                data.toMutableMap().apply {
                                    put("id", doc.id)
                                    put("phaseId", phase.id)
                                    put("phaseName", phase.phaseName)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error fetching requests for phase ${phase.id}: ${e.message}")
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }
            
            Log.d("ProjectRepository", "✅ Found ${allRequests.size} pending requests for project: $projectId")
            allRequests
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error fetching all pending phase requests: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Get all pending phase requests across all projects for production head
     */
    suspend fun getAllPendingPhaseRequestsAcrossAllProjects(): List<Map<String, Any>> {
        return try {
            val customerId = getCurrentUserCustomerId()
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ No customer ID found for fetching all phase requests")
                return emptyList()
            }
            
            Log.d("ProjectRepository", "🔍 Fetching all pending phase requests across all projects for customer: $customerId")
            
            // Get all projects for this customer
            val allProjects = getAllProjects()
            Log.d("ProjectRepository", "📋 Found ${allProjects.size} projects to check for phase requests")
            
            // Fetch requests from all projects in parallel
            val allRequests = coroutineScope {
                allProjects.map { project ->
                    async {
                        try {
                            project.id?.let { projectId ->
                                getAllPendingPhaseRequests(projectId).map { request ->
                                    request.toMutableMap().apply {
                                        put("projectId", projectId)
                                        put("projectName", project.name)
                                    }
                                }
                            } ?: emptyList()
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error fetching requests for project ${project.id}: ${e.message}")
                            emptyList()
                        }
                    }
                }.awaitAll().flatten()
            }
            
            // Sort by createdAt descending (most recent first)
            val sortedRequests = allRequests.sortedByDescending { 
                (it["createdAt"] as? com.google.firebase.Timestamp)?.seconds ?: 0L
            }
            
            Log.d("ProjectRepository", "✅ Found ${sortedRequests.size} total pending phase requests across all projects")
            sortedRequests
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error fetching all pending phase requests: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Approve a phase request
     */
    suspend fun approvePhaseRequest(
        projectId: String,
        phaseId: String,
        requestId: String,
        extendedDate: String,
        reason: String
    ): Result<Unit> {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            val requestRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .document(requestId)
            
            // Get request data to get userID
            val requestDoc = requestRef.get().await()
            val userID = requestDoc.getString("userID") ?: ""
            
            // Update request status to APPROVED with both reasonToReact and reason fields
            // reasonToReact is used internally, reason is used for user display
            requestRef.update(
                mapOf(
                    "status" to "APPROVED",
                    "reasonToReact" to reason,
                    "reason" to reason, // Also update reason field for user display
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            
            Log.d("ProjectRepository", "✅ Updated request status to APPROVED for user: $userID")
            
            // Update phase end date to the extended date
            val phaseRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
            
            // Parse extended date (dd/MM/yyyy) and update phase endDate
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val date = dateFormatter.parse(extendedDate)
            val formattedDate = dateFormatter.format(date ?: java.util.Date())
            
            phaseRef.update("endDate", formattedDate).await()
            
            Log.d("ProjectRepository", "✅ Updated phase end date to: $formattedDate")
            Log.d("ProjectRepository", "✅ Phase request approved successfully - Extended badge will now show")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error approving phase request: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Reject a phase request
     */
    suspend fun rejectPhaseRequest(
        projectId: String,
        phaseId: String,
        requestId: String,
        reason: String
    ): Result<Unit> {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            val requestRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .document(requestId)
            
            // Get request data to get userID
            val requestDoc = requestRef.get().await()
            val userID = requestDoc.getString("userID") ?: ""
            
            // Update request status to REJECTED with both reasonToReact and reason fields
            // reasonToReact is used internally, reason is used for user display
            requestRef.update(
                mapOf(
                    "status" to "REJECTED",
                    "reasonToReact" to reason,
                    "reason" to reason, // Also update reason field for user display
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            
            Log.d("ProjectRepository", "✅ Updated request status to REJECTED for user: $userID")
            Log.d("ProjectRepository", "✅ Phase request rejected successfully - User will see rejected status")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error rejecting phase request: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Find customer ID for a given project ID
     */
    suspend fun findCustomerIdForProject(projectId: String): String? {
        return try {
            // First try current user's customer
            val customerId = getCurrentUserCustomerId()
            if (customerId != null) {
                val document = firestore.collection("customers")
                    .document(customerId)
                    .collection("projects")
                    .document(projectId)
                    .get()
                    .await()
                
                if (document.exists()) {
                    return customerId
                }
            }
            
            // Search across all customers
            val customersSnapshot = firestore.collection("customers").get().await()
            for (customerDoc in customersSnapshot.documents) {
                val customerId = customerDoc.id
                val document = firestore.collection("customers")
                    .document(customerId)
                    .collection("projects")
                    .document(projectId)
                    .get()
                    .await()
                
                if (document.exists()) {
                    return customerId
                }
            }
            
            null
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error finding customer ID for project: ${e.message}", e)
            null
        }
    }
    
    /**
     * Get project document from the correct path: customers/{customerId}/Projects/{projectId}
     * This replaces the old top-level projects collection access
     */
    suspend fun getProjectDocument(projectId: String): com.google.firebase.firestore.DocumentSnapshot? {
        return try {
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return null
            }
            
            val projectDoc = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .get()
                .await()
            
            if (!projectDoc.exists()) {
                Log.e("ProjectRepository", "❌ Project not found: $projectId under customer: $customerId")
                return null
            }
            
            projectDoc
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting project document: ${e.message}", e)
            null
        }
    }
    
    suspend fun createProject(project: Project, customerId: String): Result<String> {
        return try {
            // Create project under customers/{customerId}/Projects subcollection
            val projectData = mutableMapOf<String, Any>(
                "name" to project.name,
                "description" to project.description,
                "client" to project.client,
                "location" to project.location,
                "currency" to project.currency,
                "budget" to project.budget,
                "status" to project.status,
                "startDate" to (project.startDate ?: ""),
                "endDate" to (project.endDate ?: ""),
                "teamMembers" to project.teamMembers,
                "managerIds" to project.managerIds,
                "createdAt" to project.createdAt,
                "updatedAt" to project.updatedAt
            )
            
            // Add handoverDate if set
            if (!project.handoverDate.isNullOrBlank()) {
                projectData["handoverDate"] = project.handoverDate
                Log.d("ProjectRepository", "📅 Saving handoverDate: ${project.handoverDate}")
            }
            
            // Add maintenanceDate if set
            if (!project.maintenanceDate.isNullOrBlank()) {
                projectData["maintenanceDate"] = project.maintenanceDate
                Log.d("ProjectRepository", "📅 Saving maintenanceDate: ${project.maintenanceDate}")
            }
            
            // Add optional fields
            project.tempApproverID?.let { projectData["tempApproverID"] = it }
            project.Allow_Template_Overrides?.let { projectData["Allow_Template_Overrides"] = it }
            
            // Also save as plannedDate for backward compatibility (if startDate is set)
            if (!project.startDate.isNullOrBlank()) {
                projectData["plannedDate"] = project.startDate
                Log.d("ProjectRepository", "📅 Saving plannedDate (alias for startDate): ${project.startDate}")
            }
            
            Log.d("ProjectRepository", "📦 Creating project with dates - startDate: ${project.startDate}, handoverDate: ${project.handoverDate}, maintenanceDate: ${project.maintenanceDate}")
            
            val docRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .add(projectData)
                .await()
            
            Log.d("ProjectRepository", "✅ Created project under customers/$customerId/Projects: ${docRef.id}")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error creating project: ${e.message}", e)
            Result.failure(e)
        }
    }
    

    suspend fun addPhasesToProject(customerId: String, projectId: String, phases: List<Phase>): Result<Unit> {
        return try {
            val batch = firestore.batch()
            // Phases under customers/{customerId}/Projects/{projectId}/phases
            val phasesCol = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
            
            // Track phase document IDs and their corresponding phases
            val phaseIdToPhaseMap = mutableMapOf<String, Pair<Phase, Map<String, Double>>>()
            
            phases.forEach { phase ->
                // Generate document ID first
                val doc = phasesCol.document()
                val phaseDocumentId = doc.id
                
                // Store original departments map before transformation
                val originalDepartments = phase.departments
                
                // Transform departments map to use format: phaseDocumentId_enteredDepartmentName
                val transformedDepartments = phase.departments.mapKeys { (enteredDepartmentName, _) ->
                    "${phaseDocumentId}_$enteredDepartmentName"
                }
                
                Log.d("ProjectRepository", "📋 Transforming departments for phase: ${phase.phaseName}")
                Log.d("ProjectRepository", "  Phase Document ID: $phaseDocumentId")
                phase.departments.forEach { (originalName, budget) ->
                    val transformedName = "${phaseDocumentId}_$originalName"
                    Log.d("ProjectRepository", "  - '$originalName' -> '$transformedName' (Budget: $budget)")
                }
                
                // Create new Phase object with transformed departments
                val phaseWithTransformedDepartments = phase.copy(
                    departments = transformedDepartments
                )
                
                batch.set(doc, phaseWithTransformedDepartments)
                
                // Store mapping for later use when saving departments
                phaseIdToPhaseMap[phaseDocumentId] = Pair(phase, originalDepartments)
            }
            batch.commit().await()
            
            // Save each department as separate document in phases/{phaseId}/departments collection
            phaseIdToPhaseMap.forEach { (phaseDocumentId, phaseData) ->
                val (phase, originalDepartments) = phaseData
                
                // Save each department as separate document
                originalDepartments.forEach { (departmentName, budget) ->
                    val department = Department.fromNameAndBudget(departmentName, budget, phaseDocumentId, projectId)
                    val deptResult = saveDepartmentToPhase(customerId, projectId, phaseDocumentId, department)
                    if (deptResult.isSuccess) {
                        Log.d("ProjectRepository", "✅ Saved department: ${department.name} to phase: $phaseDocumentId")
                    } else {
                        Log.e("ProjectRepository", "❌ Failed to save department: ${department.name}")
                    }
                }
            }
            
            // After phases are added, calculate and update handover and maintenance dates
            calculateAndUpdateProjectDates(customerId, projectId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error adding phases to project: ${e.message}")
            Result.failure(e)
        }
    }
    
    /**
     * Add phases with departments as separate documents
     * Each department is saved as a separate document in phases/{phaseId}/departments
     */
    suspend fun addPhasesWithDepartmentsToProject(
        customerId: String,
        projectId: String,
        phaseDrafts: List<com.deeksha.avr.model.PhaseDraft>
    ): Result<Unit> {
        return try {
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val phasesCol = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
            
            var phaseNumber = 1
            phaseDrafts.forEach { phaseDraft ->
                // Create phase document
                val phaseDoc = phasesCol.document()
                val phaseId = phaseDoc.id
                
                // Create Phase object WITHOUT departments dictionary
                // Departments are now stored only in the departments subcollection
                val phase = Phase(
                    id = phaseId,
                    phaseName = phaseDraft.phaseName,
                    phaseNumber = phaseNumber++,
                    startDate = phaseDraft.start?.let { dateFormatter.format(it) },
                    endDate = phaseDraft.end?.let { dateFormatter.format(it) },
                    departments = emptyMap(), // No longer storing departments in phase document
                    categories = phaseDraft.categories,
                    isEnabled = true,
                    isanonymous = emptyMap(),
                    createdAt = com.google.firebase.Timestamp.now(),
                    updatedAt = com.google.firebase.Timestamp.now()
                )
                
                // Save phase
                phaseDoc.set(phase).await()
                Log.d("ProjectRepository", "✅ Saved phase: ${phase.phaseName} (ID: $phaseId)")
                
                // Save each department as separate document
                phaseDraft.departments.forEach { deptDraft ->
                    Log.d("ProjectRepository", "🔄 Processing DepartmentDraft:")
                    Log.d("ProjectRepository", "  📝 Name: ${deptDraft.departmentName}")
                    Log.d("ProjectRepository", "  🔧 ContractorMode: ${deptDraft.contractorMode}")
                    Log.d("ProjectRepository", "  📋 LineItems count: ${deptDraft.lineItems.size}")
                    deptDraft.lineItems.forEachIndexed { idx, item ->
                        Log.d("ProjectRepository", "    [$idx] itemType='${item.itemType}', item='${item.item}', spec='${item.spec}', qty=${item.quantity}, price=${item.unitPrice}")
                    }
                    
                    val department = Department.fromDepartmentDraft(deptDraft, phaseId, projectId)
                    Log.d("ProjectRepository", "✅ Converted to Department:")
                    Log.d("ProjectRepository", "  📝 Name: ${department.name}")
                    Log.d("ProjectRepository", "  🔧 ContractorMode: ${department.contractorMode}")
                    Log.d("ProjectRepository", "  📋 LineItems count: ${department.lineItems.size}")
                    
                    val deptResult = saveDepartmentToPhase(customerId, projectId, phaseId, department)
                    if (deptResult.isSuccess) {
                        Log.d("ProjectRepository", "✅ Saved department: ${department.name} to phase: $phaseId")
                    } else {
                        Log.e("ProjectRepository", "❌ Failed to save department: ${department.name}: ${deptResult.exceptionOrNull()?.message}")
                    }
                }
            }
            
            // After phases are added, calculate and update handover and maintenance dates
            calculateAndUpdateProjectDates(customerId, projectId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error adding phases with departments: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Calculate handover date (last phase's end date) and maintenance date (handover + 1 month)
     * and update the project document
     */
    private suspend fun calculateAndUpdateProjectDates(customerId: String, projectId: String) {
        try {
            // Get all phases for this project
            val phases = getPhasesForProject(projectId)
            
            if (phases.isEmpty()) {
                Log.w("ProjectRepository", "⚠️ No phases found for project $projectId, skipping date calculation")
                return
            }
            
            // Find the last phase's end date (the phase with the latest end date)
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            var latestEndDate: java.util.Date? = null
            var latestEndDateString: String? = null
            
            phases.forEach { phase ->
                if (!phase.endDate.isNullOrBlank()) {
                    try {
                        val endDate = dateFormatter.parse(phase.endDate)
                        if (endDate != null) {
                            if (latestEndDate == null || endDate.after(latestEndDate)) {
                                latestEndDate = endDate
                                latestEndDateString = phase.endDate
                            }
                        }
                    } catch (e: Exception) {
                        Log.e("ProjectRepository", "⚠️ Error parsing phase end date: ${phase.endDate}, ${e.message}")
                    }
                }
            }
            
            if (latestEndDateString == null) {
                Log.w("ProjectRepository", "⚠️ No valid end dates found in phases, skipping date calculation")
                return
            }
            
            // Handover date = last phase's end date
            val handoverDate = latestEndDateString
            
            // Maintenance date = handover date + 1 month
            val maintenanceDate = if (latestEndDate != null) {
                val calendar = java.util.Calendar.getInstance()
                calendar.time = latestEndDate
                calendar.add(java.util.Calendar.MONTH, 1)
                dateFormatter.format(calendar.time)
            } else {
                null
            }
            
            // Update project document with calculated dates
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            
            val updateData = mutableMapOf<String, Any>(
                "handoverDate" to handoverDate,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            if (maintenanceDate != null) {
                updateData["maintenanceDate"] = maintenanceDate
            }
            
            projectRef.update(updateData).await()
            
            Log.d("ProjectRepository", "✅ Updated project dates - handoverDate: $handoverDate, maintenanceDate: $maintenanceDate")
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error calculating and updating project dates: ${e.message}", e)
            // Don't fail the entire operation if date calculation fails
        }
    }
    
    // Add a single phase to a project
    suspend fun addPhaseToProject(customerId: String, projectId: String, phase: Phase): Result<String> {
        return try {
            val phasesCol = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
            
            // Generate document ID first
            val doc = phasesCol.document()
            val phaseDocumentId = doc.id
            
            // Store original departments map before transformation
            val originalDepartments = phase.departments
            
            // Transform departments map to use format: phaseDocumentId_enteredDepartmentName
            val transformedDepartments = phase.departments.mapKeys { (enteredDepartmentName, _) ->
                "${phaseDocumentId}_$enteredDepartmentName"
            }
            
            Log.d("ProjectRepository", "📋 Transforming departments for single phase: ${phase.phaseName}")
            Log.d("ProjectRepository", "  Phase Document ID: $phaseDocumentId")
            phase.departments.forEach { (originalName, budget) ->
                val transformedName = "${phaseDocumentId}_$originalName"
                Log.d("ProjectRepository", "  - '$originalName' -> '$transformedName' (Budget: $budget)")
            }
            
            // Create new Phase object with transformed departments
            val phaseWithTransformedDepartments = phase.copy(
                departments = transformedDepartments
            )
            
            doc.set(phaseWithTransformedDepartments).await()
            
            // Save each department as separate document in phases/{phaseId}/departments collection
            originalDepartments.forEach { (departmentName, budget) ->
                val department = Department.fromNameAndBudget(departmentName, budget, phaseDocumentId, projectId)
                val deptResult = saveDepartmentToPhase(customerId, projectId, phaseDocumentId, department)
                if (deptResult.isSuccess) {
                    Log.d("ProjectRepository", "✅ Saved department: ${department.name} to phase: $phaseDocumentId")
                } else {
                    Log.e("ProjectRepository", "❌ Failed to save department: ${department.name}")
                }
            }
            
            // After phase is added, recalculate and update handover and maintenance dates
            calculateAndUpdateProjectDates(customerId, projectId)
            
            Result.success(phaseDocumentId)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error adding phase to project: ${e.message}")
            Result.failure(e)
        }
    }
    

    // Fetch phases for a project - ONLY from Project1 collection
    suspend fun getPhasesForProject(projectId: String): List<Phase> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.w("ProjectRepository", "⚠️ Could not find customer for project: $projectId")
                return emptyList()
            }
            
            val phasesQuery = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
            
            val snapshot = phasesQuery.get().await()
            snapshot.documents.mapNotNull { doc ->
                try {
                    // Support both isEnabled (new) and active/isActive (legacy) for backward compatibility
                    val isEnabled = when {
                        doc.contains("isEnabled") -> doc.getBoolean("isEnabled") ?: true
                        doc.contains("active") -> doc.getBoolean("active") ?: true
                        doc.contains("isActive") -> doc.getBoolean("isActive") ?: true
                        else -> true // Default to true if not found
                    }
                    
                    // Parse departments and extract original department names (remove phaseDocumentId_ prefix)
                    val phaseDocumentId = doc.id
                    val departmentsWithPrefix = (doc.get("departments") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 } ?: emptyMap()
                    
                    // Extract original department names by removing the phaseDocumentId_ prefix
                    val departments = departmentsWithPrefix.mapKeys { (key, _) ->
                        // Check if key starts with phaseDocumentId_ prefix
                        if (key.startsWith("${phaseDocumentId}_")) {
                            // Remove the prefix to get original department name
                            key.substring(phaseDocumentId.length + 1)
                        } else {
                            // If it doesn't have the prefix (backward compatibility with old data), use as-is
                            key
                        }
                    }
                    
                    Phase(
                        id = doc.id,
                        phaseName = doc.getString("phaseName") ?: "",
                        phaseNumber = (doc.getLong("phaseNumber") ?: 0L).toInt(),
                        startDate = doc.getString("startDate"),
                        endDate = doc.getString("endDate"),
                        departments = departments,
                        categories = (doc.get("categories") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        isEnabled = isEnabled,
                        isanonymous = (doc.get("isanonymous") as? Map<String, Any>)?.mapValues { (it.value as? Boolean) ?: false } ?: emptyMap(),
                        createdAt = doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now(),
                        updatedAt = doc.getTimestamp("updatedAt") ?: com.google.firebase.Timestamp.now()
                    )
                } catch (e: Exception) {
                    null
                }
            }.sortedBy { it.phaseNumber }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting phases for project: ${e.message}", e)
            emptyList()
        }
    }

    /**
     * Fetch phases for a project with their departments from subcollection
     * This is the preferred method to get phases with full department details
     */
    suspend fun getPhasesWithDepartmentsForProject(projectId: String): List<PhaseWithDepartments> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.w("ProjectRepository", "⚠️ Could not find customer for project: $projectId")
                return emptyList()
            }
            
            // Get phases first
            val phases = getPhasesForProject(projectId)
            
            // Fetch departments for each phase in parallel
            val phasesWithDepartments = phases.map { phase ->
                val departments = getDepartmentsForPhase(customerId, projectId, phase.id)
                PhaseWithDepartments(phase = phase, departments = departments)
            }
            
            Log.d("ProjectRepository", "✅ Fetched ${phasesWithDepartments.size} phases with departments for project: $projectId")
            phasesWithDepartments
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting phases with departments: ${e.message}", e)
            emptyList()
        }
    }

    suspend fun updatePhaseEnabled(
        projectId: String,
        phaseId: String,
        isEnabled: Boolean
    ): Result<Unit> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .update(mapOf(
                    "isEnabled" to isEnabled,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                ))
                .await()
            
            Log.d("ProjectRepository", "✅ Phase $phaseId isEnabled updated to $isEnabled")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating phase enabled: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Complete a phase by setting end date to today and disabling it in a single operation
     */
    suspend fun completePhase(
        projectId: String,
        phaseId: String,
        endDate: String
    ): Result<Unit> {
        return try {
            Log.d("ProjectRepository", "🔄 Starting completePhase: projectId=$projectId, phaseId=$phaseId, endDate=$endDate")
            
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            Log.d("ProjectRepository", "✅ Found customerId: $customerId")
            
            val phaseRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
            
            // Verify document exists before updating
            val docSnapshot = phaseRef.get().await()
            if (!docSnapshot.exists()) {
                Log.e("ProjectRepository", "❌ Phase document does not exist: $phaseId")
                return Result.failure(Exception("Phase document not found"))
            }
            
            Log.d("ProjectRepository", "📋 Current phase data before update:")
            Log.d("ProjectRepository", "  - endDate: ${docSnapshot.getString("endDate")}")
            Log.d("ProjectRepository", "  - isEnabled: ${docSnapshot.getBoolean("isEnabled")}")
            
            // Prepare update data
            val updateData = mapOf(
                "endDate" to endDate,
                "isEnabled" to false,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            Log.d("ProjectRepository", "📝 Updating phase with data: $updateData")
            
            // Update both endDate and isEnabled in a single operation
            phaseRef.update(updateData).await()
            
            // Verify the update was successful
            val updatedSnapshot = phaseRef.get().await()
            val updatedEndDate = updatedSnapshot.getString("endDate")
            val updatedIsEnabled = updatedSnapshot.getBoolean("isEnabled")
            
            Log.d("ProjectRepository", "✅ Phase update completed:")
            Log.d("ProjectRepository", "  - endDate: $updatedEndDate (expected: $endDate)")
            Log.d("ProjectRepository", "  - isEnabled: $updatedIsEnabled (expected: false)")
            
            if (updatedEndDate != endDate) {
                Log.e("ProjectRepository", "❌ endDate mismatch! Expected: $endDate, Got: $updatedEndDate")
                return Result.failure(Exception("endDate was not updated correctly"))
            }
            
            // Recalculate project handover and maintenance dates after phase completion
            calculateAndUpdateProjectDates(customerId, projectId)
            
            Log.d("ProjectRepository", "✅ Phase $phaseId completed successfully: endDate=$endDate, isEnabled=false")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error completing phase: ${e.message}", e)
            e.printStackTrace()
            Result.failure(e)
        }
    }
    
    
    // Update phase name, start date, and end date
    suspend fun updatePhaseDetails(
        projectId: String,
        phaseId: String,
        phaseName: String,
        startDate: String?,
        endDate: String?
    ): Result<Unit> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            val updateData = mutableMapOf<String, Any>(
                "phaseName" to phaseName,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            if (startDate != null) {
                updateData["startDate"] = startDate
            }
            
            if (endDate != null) {
                updateData["endDate"] = endDate
                Log.d("ProjectRepository", "📅 Updating phase end date to: $endDate")
                
                // Check if the new end date is in the future
                // If so, set isEnabled to true to make the phase active again
                try {
                    val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                    val endDateObj = dateFormatter.parse(endDate)
                    val today = java.util.Calendar.getInstance().apply {
                        set(java.util.Calendar.HOUR_OF_DAY, 0)
                        set(java.util.Calendar.MINUTE, 0)
                        set(java.util.Calendar.SECOND, 0)
                        set(java.util.Calendar.MILLISECOND, 0)
                    }.time
                    
                    // If new end date is in the future (greater than today), enable the phase
                    if (endDateObj != null && endDateObj.time > today.time) {
                        updateData["isEnabled"] = true
                        Log.d("ProjectRepository", "✅ New end date is in the future, setting isEnabled to true")
                    }
                } catch (e: Exception) {
                    Log.e("ProjectRepository", "⚠️ Error parsing end date for isEnabled check: ${e.message}")
                    // Continue with update even if date parsing fails
                }
            }
            
            // Use the correct path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}
            firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .update(updateData)
                .await()
            
            // If end date was updated, recalculate project handover and maintenance dates
            if (endDate != null) {
                calculateAndUpdateProjectDates(customerId, projectId)
            }
            
            Log.d("ProjectRepository", "✅ Phase details updated successfully (endDate: $endDate)")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating phase details: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    suspend fun updateProject(projectId: String, project: Project): Result<Unit> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            // Update project data
            val projectData = mutableMapOf<String, Any>(
                "name" to project.name,
                "description" to project.description,
                "client" to project.client,
                "location" to project.location,
                "currency" to project.currency,
                "budget" to project.budget,
                "status" to project.status,
                "startDate" to (project.startDate ?: ""),
                "endDate" to (project.endDate ?: ""),
                "teamMembers" to project.teamMembers,
                "managerIds" to project.managerIds,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            // Add handoverDate if set
            if (!project.handoverDate.isNullOrBlank()) {
                projectData["handoverDate"] = project.handoverDate
                Log.d("ProjectRepository", "📅 Updating handoverDate: ${project.handoverDate}")
            } else {
                // Remove handoverDate if it's empty (use FieldValue.delete())
                projectData["handoverDate"] = com.google.firebase.firestore.FieldValue.delete()
            }
            
            // Add maintenanceDate if set
            if (!project.maintenanceDate.isNullOrBlank()) {
                projectData["maintenanceDate"] = project.maintenanceDate
                Log.d("ProjectRepository", "📅 Updating maintenanceDate: ${project.maintenanceDate}")
            } else {
                // Remove maintenanceDate if it's empty (use FieldValue.delete())
                projectData["maintenanceDate"] = com.google.firebase.firestore.FieldValue.delete()
            }
            
            // Also save as plannedDate for backward compatibility (if startDate is set)
            if (!project.startDate.isNullOrBlank()) {
                projectData["plannedDate"] = project.startDate
                Log.d("ProjectRepository", "📅 Updating plannedDate (alias for startDate): ${project.startDate}")
            }
            
            // Add optional fields only if they are not null
            project.tempApproverID?.let { projectData["tempApproverID"] = it }
            project.Allow_Template_Overrides?.let { projectData["Allow_Template_Overrides"] = it }
            
            Log.d("ProjectRepository", "📦 Updating project with dates - startDate: ${project.startDate}, handoverDate: ${project.handoverDate}, maintenanceDate: ${project.maintenanceDate}")
            
            // Add rejectionReason if present
            if (project.rejectionReason != null && project.rejectionReason.isNotBlank()) {
                projectData["rejectionReason"] = project.rejectionReason
            }
            
            // Add suspension fields if present
            if (project.isSuspended == true) {
                projectData["isSuspended"] = true
                if (!project.suspensionDate.isNullOrBlank()) {
                    projectData["suspensionDate"] = project.suspensionDate
                    Log.d("ProjectRepository", "📅 Updating suspensionDate: ${project.suspensionDate}")
                }
                if (!project.suspensionReason.isNullOrBlank()) {
                    projectData["suspensionReason"] = project.suspensionReason
                    Log.d("ProjectRepository", "📝 Updating suspensionReason: ${project.suspensionReason}")
                }
            }
            
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            
            // Build delete map for fields that should be removed
            val deleteData = mutableMapOf<String, Any>()
            if (project.rejectionReason == null || project.rejectionReason.isBlank()) {
                deleteData["rejectionReason"] = com.google.firebase.firestore.FieldValue.delete()
            }
            if (project.handoverDate.isNullOrBlank()) {
                deleteData["handoverDate"] = com.google.firebase.firestore.FieldValue.delete()
            }
            if (project.maintenanceDate.isNullOrBlank()) {
                deleteData["maintenanceDate"] = com.google.firebase.firestore.FieldValue.delete()
            }
            // Remove suspension fields if suspension is disabled
            if (project.isSuspended != true) {
                deleteData["isSuspended"] = com.google.firebase.firestore.FieldValue.delete()
                deleteData["suspensionDate"] = com.google.firebase.firestore.FieldValue.delete()
                deleteData["suspensionReason"] = com.google.firebase.firestore.FieldValue.delete()
                Log.d("ProjectRepository", "🗑️ Removing suspension fields (isSuspended=false or null)")
            }
            
            // Update project data
            if (deleteData.isNotEmpty()) {
                projectRef.update(deleteData as Map<String, Any>).await()
            }
            
            // Update the main project data
            projectRef.update(projectData).await()
            
            Log.d("ProjectRepository", "✅ Updated project: $projectId in customer: $customerId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating project: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Check if a project can be deleted (must be in DRAFT status with no expenses)
     */
    suspend fun canDeleteProject(projectId: String): Boolean {
        return try {
            // Find customerId for this project
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return false
            }
            
            // Use the new path: customers/{customerId}/Projects/{projectId}
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            
            val projectDoc = projectRef.get().await()
            
            if (!projectDoc.exists()) {
                Log.e("ProjectRepository", "❌ Project document does not exist: $projectId")
                return false
            }
            
            val status = projectDoc.getString("status") ?: "ACTIVE"
            Log.d("ProjectRepository", "🔍 Checking project deletion - Project ID: $projectId, Status: $status")
            
            if (status != "DRAFT") {
                Log.w("ProjectRepository", "⚠️ Project status is not DRAFT: $status")
                return false
            }
            
            // Check if there are any expenses
            val expensesSnapshot = projectRef.collection("expenses").limit(1).get().await()
            val hasExpenses = expensesSnapshot.documents.isNotEmpty()
            
            Log.d("ProjectRepository", "🔍 Project has expenses: $hasExpenses")
            
            // Can delete only if DRAFT and no expenses
            val canDelete = !hasExpenses
            Log.d("ProjectRepository", "✅ Can delete project: $canDelete")
            canDelete
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking if project can be deleted: ${e.message}", e)
            false
        }
    }
    
    /**
     * Delete a project and all its subcollections (phases, expenses, etc.)
     */
    suspend fun deleteProject(projectId: String): Result<Unit> {
        return try {
            // Find customerId for this project
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            Log.d("ProjectRepository", "🗑️ Deleting project: $projectId from customer: $customerId")
            
            // Use the new path: customers/{customerId}/Projects/{projectId}
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            
            // First verify the project can be deleted
            if (!canDeleteProject(projectId)) {
                Log.w("ProjectRepository", "⚠️ Project cannot be deleted - validation failed")
                return Result.failure(Exception("Project cannot be deleted. It must be in DRAFT status with no expenses."))
            }
            
            // Delete all phases
            val phasesSnapshot = projectRef.collection("phases").get().await()
            Log.d("ProjectRepository", "🗑️ Deleting ${phasesSnapshot.documents.size} phases")
            phasesSnapshot.documents.forEach { phaseDoc ->
                phaseDoc.reference.delete().await()
            }
            
            // Delete all expenses (should be empty, but clean up anyway)
            val expensesSnapshot = projectRef.collection("expenses").get().await()
            Log.d("ProjectRepository", "🗑️ Deleting ${expensesSnapshot.documents.size} expenses")
            expensesSnapshot.documents.forEach { expenseDoc ->
                expenseDoc.reference.delete().await()
            }
            
            // Delete the project document itself
            projectRef.delete().await()
            
            Log.d("ProjectRepository", "✅ Successfully deleted project: $projectId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error deleting project: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Add or update a single department allocation under a specific phase document.
     * Phase documents are stored under customers/{customerId}/Projects/{projectId}/phases/{phaseId}.
     */
    suspend fun addDepartmentToPhase(
        projectId: String,
        phaseId: String,
        departmentName: String,
        budget: Double
    ): Result<Unit> {
        return try {
            Log.d("ProjectRepository", "🔍 Adding department '$departmentName' (₹$budget) to phase: $phaseId in project: $projectId")
            
            // Find customerId for this project
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customerId for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            Log.d("ProjectRepository", "✅ Found customerId: $customerId for project: $projectId")
            
            // Use the new path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}
            val phaseRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)

            // Verify phase exists
            val snapshot = phaseRef.get().await()
            if (!snapshot.exists()) {
                Log.e("ProjectRepository", "❌ Phase document does not exist: $phaseId")
                return Result.failure(Exception("Phase not found: $phaseId"))
            }
            
            // Note: We no longer read or update the phase's departments map dictionary
            // Departments are stored only in the departments subcollection
            // Create a Department object and save it to the subcollection
            val department = Department.fromNameAndBudget(departmentName, budget, phaseId, projectId)
            val saveResult = saveDepartmentToPhase(customerId, projectId, phaseId, department)
            
            if (saveResult.isFailure) {
                Log.e("ProjectRepository", "❌ Failed to save department to subcollection: ${saveResult.exceptionOrNull()?.message}")
                return Result.failure(saveResult.exceptionOrNull() ?: Exception("Failed to save department"))
            }

            Log.d("ProjectRepository", "✅ Successfully saved department to subcollection")

            // Update project total budget from departments subcollection
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                
            val allPhasesWithDepts = getPhasesWithDepartmentsForProject(projectId)
            val newTotalBudget = allPhasesWithDepts
                .filter { it.phase.isEnabled }
                .sumOf { phaseWithDepts ->
                    phaseWithDepts.departments.sumOf { it.totalBudget }
                }
            
            Log.d("ProjectRepository", "💰 Updating project budget to: $newTotalBudget")
            
            projectRef.update(
                mapOf(
                    "budget" to newTotalBudget,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            Log.d("ProjectRepository", "✅ Successfully updated project budget")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error adding department to phase: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Update department budget in a specific phase
     * Now updates the department in the subcollection instead of the phase dictionary
     */
    suspend fun updateDepartmentBudgetInPhase(
        projectId: String,
        phaseId: String,
        departmentName: String,
        newBudget: Double
    ): Result<Unit> {
        return try {
            Log.d("ProjectRepository", "🔄 Updating department budget: $departmentName to ₹$newBudget in phase: $phaseId")
            
            // Find customerId for this project
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customerId for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            // Find the department in the subcollection
            val departmentsCol = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("departments")
            
            // Find department by name (case-insensitive)
            val existingDept = departmentsCol
                .whereEqualTo("name", departmentName)
                .get()
                .await()
            
            if (existingDept.documents.isEmpty()) {
                Log.e("ProjectRepository", "❌ Department '$departmentName' not found in phase $phaseId subcollection")
                return Result.failure(Exception("Department not found in this phase"))
            }
            
            // Update the department's totalBudget by updating lineItems or directly
            // For now, we'll update the totalBudget field directly
            val deptDoc = existingDept.documents.first()
            val currentDept = deptDoc.toObject(Department::class.java)
            
            if (currentDept != null) {
                // Update the department document
                deptDoc.reference.update(
                    mapOf(
                        "totalBudget" to newBudget,
                        "updatedAt" to com.google.firebase.Timestamp.now()
                    )
                ).await()
                Log.d("ProjectRepository", "✅ Successfully updated department budget in subcollection")
            } else {
                return Result.failure(Exception("Could not parse department"))
            }

            // Update project total budget from departments subcollection
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                
            val allPhasesWithDepts = getPhasesWithDepartmentsForProject(projectId)
            val newTotalBudget = allPhasesWithDepts
                .filter { it.phase.isEnabled }
                .sumOf { phaseWithDepts ->
                    phaseWithDepts.departments.sumOf { it.totalBudget }
                }
            
            Log.d("ProjectRepository", "💰 Updating project budget to: $newTotalBudget")
            
            projectRef.update(
                mapOf(
                    "totalBudget" to newTotalBudget,
                    "budget" to newTotalBudget,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            Log.d("ProjectRepository", "✅ Successfully updated project budget")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating department budget: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Save a department as a separate document in phases/{phaseId}/departments collection
     */
    suspend fun saveDepartmentToPhase(
        customerId: String,
        projectId: String,
        phaseId: String,
        department: Department
    ): Result<String> {
        return try {
            Log.d("ProjectRepository", "💾 Saving department '${department.name}' to phase: $phaseId, project: $projectId")
            Log.d("ProjectRepository", "  🔧 ContractorMode: ${department.contractorMode}")
            Log.d("ProjectRepository", "  📋 Department has ${department.lineItems.size} lineItems")
            department.lineItems.forEachIndexed { index, item ->
                Log.d("ProjectRepository", "    [$index] itemType='${item.itemType}', item='${item.item}', spec='${item.spec}', qty=${item.quantity}, price=${item.unitPrice}")
            }
            
            val departmentsCol = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("departments")
            
            // Check if department with same name already exists
            val existingDept = departmentsCol
                .whereEqualTo("name", department.name)
                .get()
                .await()
            
            // Filter out empty/invalid lineItems before saving
            val validLineItems = department.lineItems.filter { lineItem ->
                lineItem.itemType.isNotBlank() &&
                lineItem.item.isNotBlank() &&
                lineItem.spec.isNotBlank() &&
                lineItem.quantity > 0 &&
                lineItem.unitPrice > 0
            }
            
            Log.d("ProjectRepository", "  🔍 Filtering lineItems:")
            Log.d("ProjectRepository", "    Before filter: ${department.lineItems.size} items")
            Log.d("ProjectRepository", "    After filter: ${validLineItems.size} items")
            department.lineItems.forEachIndexed { index, item ->
                val isValid = item.itemType.isNotBlank() && item.item.isNotBlank() && 
                             item.spec.isNotBlank() && item.quantity > 0 && item.unitPrice > 0
                Log.d("ProjectRepository", "      [$index] ${if (isValid) "✅" else "❌ EMPTY"} itemType='${item.itemType}', item='${item.item}', spec='${item.spec}', qty=${item.quantity}, price=${item.unitPrice}")
            }
            
            // Ensure phaseId and projectId are set
            val departmentToSave = department.copy(
                phaseId = phaseId,
                projectId = projectId,
                lineItems = validLineItems
            )
            
            // Convert lineItems to maps for proper Firestore serialization
            val lineItemsAsMaps = departmentToSave.lineItems.map { lineItem ->
                mapOf(
                    "itemType" to lineItem.itemType,
                    "item" to lineItem.item,
                    "spec" to lineItem.spec,
                    "quantity" to lineItem.quantity,
                    "unitPrice" to lineItem.unitPrice,
                    "uom" to lineItem.uom
                )
            }
            
            Log.d("ProjectRepository", "  📦 Converting ${departmentToSave.lineItems.size} lineItems to maps")
            lineItemsAsMaps.forEachIndexed { index, map ->
                Log.d("ProjectRepository", "    [$index] Map: $map")
            }
            
            // Create a map with only the fields we want to save (excluding id, totalBudget, contractorModeEnum)
            val now = com.google.firebase.Timestamp.now()
            val dataToSave = mutableMapOf<String, Any>(
                "name" to departmentToSave.name,
                "contractorMode" to departmentToSave.contractorMode,
                "lineItems" to lineItemsAsMaps,
                "phaseId" to departmentToSave.phaseId,
                "projectId" to departmentToSave.projectId,
                "updatedAt" to now
            )
            
            Log.d("ProjectRepository", "  💾 Final data to save:")
            Log.d("ProjectRepository", "    contractorMode: '${dataToSave["contractorMode"]}' (type: ${dataToSave["contractorMode"]?.javaClass?.simpleName})")
            Log.d("ProjectRepository", "    lineItems count: ${(dataToSave["lineItems"] as? List<*>)?.size}")
            Log.d("ProjectRepository", "    departmentToSave.contractorMode: '${departmentToSave.contractorMode}'")
            
            val departmentId = if (existingDept.documents.isNotEmpty()) {
                // Update existing department - preserve createdAt
                val existingId = existingDept.documents.first().id
                val existingDoc = existingDept.documents.first()
                val existingContractorMode = existingDoc.getString("contractorMode")
                Log.d("ProjectRepository", "  🔄 Updating existing department: $existingId")
                Log.d("ProjectRepository", "    Existing contractorMode in Firestore: '$existingContractorMode'")
                Log.d("ProjectRepository", "    New contractorMode to save: '${dataToSave["contractorMode"]}'")
                
                val existingCreatedAt = existingDoc.getTimestamp("createdAt")
                if (existingCreatedAt != null) {
                    dataToSave["createdAt"] = existingCreatedAt
                }
                Log.d("ProjectRepository", "  📤 Sending to Firestore - dataToSave keys: ${dataToSave.keys}")
                Log.d("ProjectRepository", "  📤 contractorMode value: '${dataToSave["contractorMode"]}'")
                Log.d("ProjectRepository", "  📤 lineItems in dataToSave: ${(dataToSave["lineItems"] as? List<*>)?.size ?: 0} items")
                departmentsCol.document(existingId).set(dataToSave).await()
                
                // Verify what was actually saved
                val savedDoc = departmentsCol.document(existingId).get().await()
                val savedContractorMode = savedDoc.getString("contractorMode")
                val savedLineItems = savedDoc.get("lineItems")
                Log.d("ProjectRepository", "  ✅ Verified saved document:")
                Log.d("ProjectRepository", "    Document ID: $existingId")
                Log.d("ProjectRepository", "    Saved contractorMode: '$savedContractorMode' (type: ${savedContractorMode?.javaClass?.simpleName})")
                Log.d("ProjectRepository", "    Saved lineItems type: ${savedLineItems?.javaClass?.simpleName}")
                Log.d("ProjectRepository", "    Saved lineItems count: ${(savedLineItems as? List<*>)?.size ?: 0}")
                if (savedLineItems is List<*>) {
                    savedLineItems.forEachIndexed { idx, item ->
                        Log.d("ProjectRepository", "      [$idx] $item")
                    }
                }
                
                // Verify contractorMode was saved correctly
                if (savedContractorMode != dataToSave["contractorMode"]) {
                    Log.e("ProjectRepository", "  ⚠️ MISMATCH! Expected contractorMode '${dataToSave["contractorMode"]}' but got '$savedContractorMode'")
                } else {
                    Log.d("ProjectRepository", "  ✅ ContractorMode saved correctly: '$savedContractorMode'")
                }
                
                Log.d("ProjectRepository", "✅ Updated existing department: $existingId with phaseId=$phaseId, projectId=$projectId, contractorMode=${departmentToSave.contractorMode}, lineItems=${departmentToSave.lineItems.size}")
                existingId
            } else {
                // Create new department - set createdAt
                val newDoc = departmentsCol.document()
                dataToSave["createdAt"] = departmentToSave.createdAt
                Log.d("ProjectRepository", "  🆕 Creating new department: ${newDoc.id}")
                Log.d("ProjectRepository", "  📤 Sending to Firestore - dataToSave keys: ${dataToSave.keys}")
                Log.d("ProjectRepository", "  📤 contractorMode value: '${dataToSave["contractorMode"]}'")
                Log.d("ProjectRepository", "  📤 lineItems in dataToSave: ${(dataToSave["lineItems"] as? List<*>)?.size ?: 0} items")
                departmentsCol.document(newDoc.id).set(dataToSave).await()
                
                // Verify what was actually saved
                val savedDoc = departmentsCol.document(newDoc.id).get().await()
                val savedContractorMode = savedDoc.getString("contractorMode")
                val savedLineItems = savedDoc.get("lineItems")
                Log.d("ProjectRepository", "  ✅ Verified saved document:")
                Log.d("ProjectRepository", "    Document ID: ${newDoc.id}")
                Log.d("ProjectRepository", "    Saved contractorMode: '$savedContractorMode' (type: ${savedContractorMode?.javaClass?.simpleName})")
                Log.d("ProjectRepository", "    Saved lineItems type: ${savedLineItems?.javaClass?.simpleName}")
                Log.d("ProjectRepository", "    Saved lineItems count: ${(savedLineItems as? List<*>)?.size ?: 0}")
                if (savedLineItems is List<*>) {
                    savedLineItems.forEachIndexed { idx, item ->
                        Log.d("ProjectRepository", "      [$idx] $item")
                    }
                }
                
                // Verify contractorMode was saved correctly
                if (savedContractorMode != dataToSave["contractorMode"]) {
                    Log.e("ProjectRepository", "  ⚠️ MISMATCH! Expected contractorMode '${dataToSave["contractorMode"]}' but got '$savedContractorMode'")
                } else {
                    Log.d("ProjectRepository", "  ✅ ContractorMode saved correctly: '$savedContractorMode'")
                }
                
                Log.d("ProjectRepository", "✅ Created new department: ${newDoc.id} with phaseId=$phaseId, projectId=$projectId, contractorMode=${departmentToSave.contractorMode}, lineItems=${departmentToSave.lineItems.size}")
                newDoc.id
            }
            
            // Note: We no longer update the phase's departments map dictionary
            // Departments are now stored only in the departments subcollection
            
            // Update project total budget from departments subcollection
            val allPhasesWithDepts = getPhasesWithDepartmentsForProject(projectId)
            val newTotalBudget = allPhasesWithDepts
                .filter { it.phase.isEnabled }
                .sumOf { phaseWithDepts ->
                    phaseWithDepts.departments.sumOf { it.totalBudget }
                }
            
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            
            projectRef.update(
                mapOf(
                    "totalBudget" to newTotalBudget,
                    "budget" to newTotalBudget,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            
            Result.success(departmentId)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error saving department: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Get all departments for a phase from the departments subcollection
     */
    suspend fun getDepartmentsForPhase(
        customerId: String,
        projectId: String,
        phaseId: String
    ): List<Department> {
        return try {
            val departmentsCol = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("departments")
            
            val snapshot = departmentsCol.get().await()
            Log.d("ProjectRepository", "📥 Fetched ${snapshot.documents.size} department documents for phase: $phaseId")
            
            snapshot.documents.mapNotNull { doc ->
                try {
                    // Always use manual parsing for lineItems since they're stored as maps
                    // toObject doesn't properly deserialize List<Map> to List<LineItem>
                    var department: Department? = null
                    
                    // Log what's actually in the document
                    val lineItemsRaw = doc.get("lineItems")
                    Log.d("ProjectRepository", "📦 Raw lineItems from Firestore: ${lineItemsRaw?.javaClass?.simpleName}, value: $lineItemsRaw")
                    
                    // Manual parsing to handle lineItems as maps
                    val name = doc.getString("name") ?: ""
                    // Handle both old format (LABOUR_ONLY/TURNKEY) and new format (Labour-Only/Turnkey)
                    val contractorModeRaw = doc.getString("contractorMode") ?: "Labour-Only"
                    val contractorMode = when (contractorModeRaw) {
                        "LABOUR_ONLY" -> "Labour-Only"
                        "TURNKEY" -> "Turnkey"
                        else -> contractorModeRaw // Already in correct format
                    }
                    
                    // Parse lineItems - handle both List<Map> and List<DocumentSnapshot>
                    val lineItemsList = doc.get("lineItems")
                    Log.d("ProjectRepository", "🔍 Parsing lineItems - type: ${lineItemsList?.javaClass?.simpleName}, is List: ${lineItemsList is List<*>}, size: ${(lineItemsList as? List<*>)?.size ?: 0}")
                    
                    val lineItems = when {
                        lineItemsList is List<*> -> {
                            Log.d("ProjectRepository", "  📋 Processing ${lineItemsList.size} lineItems from list")
                            lineItemsList.mapIndexedNotNull { index, item ->
                                Log.d("ProjectRepository", "    [$index] Item type: ${item?.javaClass?.simpleName}, value: $item")
                                when (item) {
                                    is Map<*, *> -> {
                                        try {
                                            val itemMap = item as? Map<String, Any> ?: emptyMap()
                                            Log.d("ProjectRepository", "      Parsing as Map: $itemMap")
                                            val lineItem = LineItem(
                                                itemType = itemMap["itemType"] as? String ?: "",
                                                item = itemMap["item"] as? String ?: "",
                                                spec = itemMap["spec"] as? String ?: "",
                                                quantity = (itemMap["quantity"] as? Number)?.toDouble() ?: 0.0,
                                                unitPrice = (itemMap["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                                                uom = itemMap["uom"] as? String ?: ""
                                            )
                                            Log.d("ProjectRepository", "      ✅ Created LineItem: itemType='${lineItem.itemType}', item='${lineItem.item}', qty=${lineItem.quantity}, price=${lineItem.unitPrice}")
                                            lineItem
                                        } catch (e: Exception) {
                                            Log.w("ProjectRepository", "      ⚠️ Error parsing lineItem from Map: ${e.message}", e)
                                            null
                                        }
                                    }
                                    else -> {
                                        try {
                                            Log.d("ProjectRepository", "      Trying toObject conversion")
                                            val lineItem = (item as? com.google.firebase.firestore.DocumentSnapshot)?.toObject(LineItem::class.java)
                                            if (lineItem != null) {
                                                Log.d("ProjectRepository", "      ✅ Created LineItem using toObject")
                                            }
                                            lineItem
                                        } catch (e: Exception) {
                                            Log.w("ProjectRepository", "      ⚠️ Error parsing lineItem using toObject: ${e.message}")
                                            null
                                        }
                                    }
                                }
                            }
                        }
                        else -> {
                            Log.w("ProjectRepository", "  ⚠️ lineItems is not a List, type: ${lineItemsList?.javaClass?.simpleName}")
                            emptyList()
                        }
                    }
                    
                    Log.d("ProjectRepository", "  ✅ Parsed ${lineItems.size} lineItems successfully")
                    
                    val phaseIdFromDoc = doc.getString("phaseId") ?: phaseId // Use provided phaseId as fallback
                    val projectIdFromDoc = doc.getString("projectId") ?: projectId // Use provided projectId as fallback
                    
                    department = Department(
                        id = doc.id,
                        name = name,
                        contractorMode = contractorMode,
                        lineItems = lineItems,
                        phaseId = phaseIdFromDoc,
                        projectId = projectIdFromDoc,
                        createdAt = doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now(),
                        updatedAt = doc.getTimestamp("updatedAt") ?: com.google.firebase.Timestamp.now()
                    )
                    Log.d("ProjectRepository", "✅ Parsed department manually: ${department.name}, contractorMode=${department.contractorMode}, lineItems: ${department.lineItems.size}")
                    
                    // Log detailed lineItems information
                    department.lineItems.forEachIndexed { index, lineItem ->
                        Log.d("ProjectRepository", "  📋 LineItem[$index]: itemType='${lineItem.itemType}', item='${lineItem.item}', spec='${lineItem.spec}', qty=${lineItem.quantity}, price=${lineItem.unitPrice}")
                    }
                    
                    // Log itemTypes found
                    val itemTypes = department.lineItems.mapNotNull { it.itemType }.distinct().filter { it.isNotEmpty() }
                    Log.d("ProjectRepository", "  🔍 Found ${itemTypes.size} unique itemTypes: $itemTypes")
                    
                    department
                } catch (e: Exception) {
                    Log.e("ProjectRepository", "❌ Error parsing department ${doc.id}: ${e.message}", e)
                    null
                }
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting departments: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Delete department from a specific phase
     */
    suspend fun deleteDepartmentFromPhase(
        projectId: String,
        phaseId: String,
        departmentName: String
    ): Result<Unit> {
        return try {
            // Find customerId for this project
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customerId for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            // Use the new path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}
            val phaseRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)

            val snapshot = phaseRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(Exception("Phase not found"))
            }
            
            val currentDepartments = (snapshot.get("departments") as? Map<String, Any>)
                ?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 }
                ?: emptyMap()
            
            // Check both old format (just department name) and new format (phaseDocumentId_departmentName)
            val departmentKeyWithPrefix = "${phaseId}_$departmentName"
            val matchingDeptKey = currentDepartments.keys.firstOrNull { key ->
                // Check if it matches the new format
                key.equals(departmentKeyWithPrefix, ignoreCase = true) ||
                // Or if it matches the old format (backward compatibility)
                (key.trim().equals(departmentName.trim(), ignoreCase = true) && !key.contains("_"))
            }
            
            if (matchingDeptKey == null) {
                Log.e("ProjectRepository", "❌ Department '$departmentName' not found in phase $phaseId")
                return Result.failure(Exception("Department not found in this phase"))
            }

            val updated = currentDepartments.toMutableMap()
            updated.remove(matchingDeptKey)

            phaseRef.update(
                mapOf(
                    "departments" to updated,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            // Update project total budget - sum of all department budgets across all active phases
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            val allPhases = getPhasesForProject(projectId)
            val newTotalBudget = allPhases
                .filter { it.isEnabled }
                .sumOf { phase ->
                    phase.departments.values.sum()
                }
            
            projectRef.update(
                mapOf(
                    "totalBudget" to newTotalBudget,
                    "budget" to newTotalBudget
                )
            ).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error deleting department from phase: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Delete department from all phases in a project
     * Instead of removing the department, sets isanonymous=true to mark it as deleted
     * This allows existing expenses to be shown under "Others" category
     */
    suspend fun deleteDepartmentFromAllPhases(
        projectId: String,
        departmentName: String
    ): Result<Unit> {
        return try {
            Log.d("ProjectRepository", "🗑️ Marking department '$departmentName' as anonymous in all phases")
            
            // Find customerId for this project
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customerId for project: $projectId")
                return Result.failure(Exception("Could not find customer for project"))
            }
            
            Log.d("ProjectRepository", "✅ Found customerId: $customerId for project: $projectId")
            
            val phases = getPhasesForProject(projectId)
            val batch = firestore.batch()
            
            phases.forEach { phase ->
                // Use the new path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}
                val phaseRef = firestore.collection("customers")
                    .document(customerId)
                    .collection("projects")
                    .document(projectId)
                    .collection("phases")
                    .document(phase.id)
                
                // Check if department exists in this phase
                val matchingDeptName = phase.departments.keys.firstOrNull { 
                    it.trim().equals(departmentName.trim(), ignoreCase = true) 
                }
                
                if (matchingDeptName != null) {
                    // Get current isanonymous map
                    val currentIsAnonymous = (phase.isanonymous ?: emptyMap()).toMutableMap()
                    
                    // Mark this department as anonymous (deleted)
                    currentIsAnonymous[matchingDeptName] = true
                    
                    // Update phase with isanonymous field
                    // Keep the department in the map but mark it as anonymous
                    batch.update(
                        phaseRef,
                        mapOf(
                            "isanonymous" to currentIsAnonymous,
                            "updatedAt" to com.google.firebase.Timestamp.now()
                        )
                    )
                    
                    Log.d("ProjectRepository", "✅ Marked department '$matchingDeptName' as anonymous in phase ${phase.id}")
                }
            }
            
            batch.commit().await()
            
            // Update project total budget - sum of all non-anonymous department budgets across all active phases
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
                
            val allPhases = getPhasesForProject(projectId)
            val newTotalBudget = allPhases
                .filter { it.isEnabled }
                .sumOf { phase ->
                    // Only count non-anonymous departments
                    phase.departments.filter { (deptName, _) ->
                        phase.isanonymous[deptName] != true
                    }.values.sum()
                }
            
            Log.d("ProjectRepository", "💰 Updating project budget to: $newTotalBudget (excluding anonymous departments)")
            
            projectRef.update(
                mapOf(
                    "totalBudget" to newTotalBudget,
                    "budget" to newTotalBudget,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            
            Log.d("ProjectRepository", "✅ Successfully marked department as anonymous in all phases")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error marking department as anonymous: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Check if at least one department exists in each phase
     * Returns false if any phase would have zero departments after deletion
     * A phase must have at least one department at all times
     */
    /**
     * Get department name by ID from departments collection
     */
    suspend fun getDepartmentNameById(departmentId: String): String? {
        return try {
            val doc = firestore.collection("departments")
                .document(departmentId)
                .get()
                .await()
            
            if (doc.exists()) {
                val data = doc.data
                val name = data?.get("name") as? String 
                    ?: data?.get("departmentName") as? String
                    ?: data?.get("title") as? String
                Log.d("ProjectRepository", "✅ Found department name for ID $departmentId: $name")
                name
            } else {
                Log.w("ProjectRepository", "⚠️ Department not found for ID: $departmentId")
                null
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error fetching department name for ID $departmentId: ${e.message}")
            null
        }
    }
    
    /**
     * Get multiple department names by IDs (batch fetch)
     */
    suspend fun getDepartmentNamesByIds(departmentIds: List<String>): Map<String, String> {
        return try {
            val results = mutableMapOf<String, String>()
            departmentIds.forEach { id ->
                val name = getDepartmentNameById(id)
                if (name != null) {
                    results[id] = name
                }
            }
            
            Log.d("ProjectRepository", "✅ Fetched ${results.size} department names out of ${departmentIds.size} IDs")
            results
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error batch fetching department names: ${e.message}")
            emptyMap()
        }
    }
    
    suspend fun canDeleteDepartment(
        projectId: String,
        departmentName: String
    ): Boolean {
        return try {
            val phases = getPhasesForProject(projectId)
            if (phases.isEmpty()) return true // No phases, can delete
            
            // Check if every phase has at least one other department besides the one being deleted
            // A phase must always have at least one department
            phases.all { phase ->
                // If phase contains this department, check if there are other departments
                if (phase.departments.containsKey(departmentName)) {
                    val otherDepartments = phase.departments.keys.filter { it != departmentName }
                    // Must have at least one other department to allow deletion
                    otherDepartments.isNotEmpty()
                } else {
                    // Department not in this phase, so deletion is fine
                    true
                }
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking if department can be deleted: ${e.message}", e)
            false
        }
    }
    
    // Update project approvers and production heads
    suspend fun updateProjectAssignments(
        projectId: String,
        approverIds: List<String>,
        BusinessHeadIds: List<String>
    ): Result<Unit> {
        return try {
            Log.d("ProjectRepository", "🔄 Updating project assignments for project: $projectId")
            Log.d("ProjectRepository", "📋 Approvers: $approverIds")
            Log.d("ProjectRepository", "📋 Production Heads: $BusinessHeadIds")
            
            val projectRef = firestore.collection("Project1").document(projectId)
            projectRef.update(
                mapOf(
                    "approverIds" to approverIds,
                    "BusinessHeadIds" to BusinessHeadIds,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()
            
            Log.d("ProjectRepository", "✅ Successfully updated project assignments")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating project assignments: ${e.message}")
            Result.failure(e)
        }
    }
    
    // Direct method to get all projects - optimized
    suspend fun getAllProjects(): List<Project> {
        return try {
            // Get current user's customer ID
            val customerId = getCurrentUserCustomerId()
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ No customer ID found")
                return emptyList()
            }
            
            val snapshot = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .get()
                .await()
            
            val projects = snapshot.documents.mapNotNull { doc ->
                parseProjectFromDocument(doc)
            }
            
            Log.d("ProjectRepository", "✅ Found ${projects.size} projects")
            projects
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting all projects: ${e.message}")
            emptyList()
        }
    }
    
    // Get all projects as a Flow for production heads - optimized to only fetch current customer's projects
    fun getAllProjectsFlow(): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch projects for production head")

        // Get current user's customer ID using coroutine
        var customerId: String? = null
        try {
            customerId = getCurrentUserCustomerId()
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting customer ID: ${e.message}")
        }
        
        if (customerId == null) {
            Log.e("ProjectRepository", "❌ No customer ID found")
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        
        Log.d("ProjectRepository", "📧 Using customer ID: $customerId")
        
        // Listen to only the current customer's projects for better performance
        val listener = firestore.collection("customers")
            .document(customerId)
            .collection("projects")
            .addSnapshotListener { projectsSnapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching projects: ${error.message}")
                    return@addSnapshotListener
                }
                
                val projects = projectsSnapshot?.documents?.mapNotNull { doc ->
                    parseProjectFromDocument(doc)
                } ?: emptyList()
                
                Log.d("ProjectRepository", "🎯 Sending ${projects.size} projects to UI")
                trySend(projects)
            }

        awaitClose {
            Log.d("ProjectRepository", "🔚 Closing projects listener")
            listener.remove()
        }
    }
    
    /**
     * Check if a phase is currently active based on:
     * 1. Phase is enabled
     * 2. Phase start date <= current date (or no start date)
     * 3. Phase end date >= current date (or no end date)
     */
    private fun isPhaseCurrentlyActive(phase: com.deeksha.avr.model.Phase, currentDate: java.util.Date): Boolean {
        // Phase must be enabled
        if (!phase.isEnabled) {
            return false
        }
        
        val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
        
        // Check start date - phase must have started (or no start date means always active)
        if (!phase.startDate.isNullOrBlank()) {
            try {
                val phaseStartDate = dateFormatter.parse(phase.startDate)
                phaseStartDate?.let {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = it
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    cal.set(java.util.Calendar.MINUTE, 0)
                    cal.set(java.util.Calendar.SECOND, 0)
                    cal.set(java.util.Calendar.MILLISECOND, 0)
                    val phaseStart = cal.time
                    if (currentDate.before(phaseStart)) {
                        return false // Phase hasn't started yet
                    }
                }
            } catch (e: Exception) {
                // Invalid date format, skip date check
            }
        }
        
        // Check end date - phase must not have ended (or no end date means always active)
        if (!phase.endDate.isNullOrBlank()) {
            try {
                val phaseEndDate = dateFormatter.parse(phase.endDate)
                phaseEndDate?.let {
                    val cal = java.util.Calendar.getInstance()
                    cal.time = it
                    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
                    cal.set(java.util.Calendar.MINUTE, 0)
                    cal.set(java.util.Calendar.SECOND, 0)
                    cal.set(java.util.Calendar.MILLISECOND, 0)
                    val phaseEnd = cal.time
                    if (currentDate.after(phaseEnd)) {
                        return false // Phase has ended
                    }
                }
            } catch (e: Exception) {
                // Invalid date format, skip date check
            }
        }
        
        return true
    }
    
    /**
     * Check if a project should be suspended based on:
     * 1. Planned start date has passed or is today (current date >= planned start date)
     * 2. No active phases exist (enabled and within their date range)
     */
    private suspend fun shouldSuspendProject(project: Project): Boolean {
        return try {
            // Check if planned start date exists and has passed or is today
            val startDate = project.startDate
            if (startDate.isNullOrBlank()) {
                return false // No start date, can't determine if it should be suspended
            }
            
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val plannedStartDate = dateFormatter.parse(startDate)
            
            if (plannedStartDate == null) {
                Log.w("ProjectRepository", "⚠️ Could not parse start date for project ${project.id}: $startDate")
                return false
            }
            
            // Get current date (without time component for comparison)
            val currentDate = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            val plannedDate = java.util.Calendar.getInstance().apply {
                time = plannedStartDate
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            // Check if planned start date has passed or is today (current date >= planned start date)
            val hasPlannedStartDatePassed = currentDate >= plannedDate
            
            if (!hasPlannedStartDatePassed) {
                return false // Planned start date hasn't arrived yet
            }
            
            // Check if there are any currently active phases (enabled and within date range)
            val projectId = project.id
            if (projectId.isNullOrBlank()) {
                return false
            }
            
            val phases = getPhasesForProject(projectId)
            val hasActivePhases = phases.any { phase -> isPhaseCurrentlyActive(phase, currentDate) }
            
            // Should suspend if planned start date has passed/today AND there are no active phases
            val shouldSuspend = !hasActivePhases
            
            if (shouldSuspend) {
                val activePhaseCount = phases.count { phase -> isPhaseCurrentlyActive(phase, currentDate) }
                Log.d("ProjectRepository", "🔍 Project ${project.id} (${project.name}) should be suspended: plannedStartDate=$startDate (passed/today), activePhases=$activePhaseCount (total phases=${phases.size})")
            }
            
            shouldSuspend
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking if project should be suspended: ${e.message}", e)
            false
        }
    }
    
    /**
     * Check if a project should be locked based on planned start date
     * Project should be locked if planned start date > current date
     */
    private fun shouldLockProject(project: Project): Boolean {
        return try {
            val startDate = project.startDate
            if (startDate.isNullOrBlank()) {
                return false // No start date, can't determine if it should be locked
            }
            
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val plannedStartDate = dateFormatter.parse(startDate)
            
            if (plannedStartDate == null) {
                Log.w("ProjectRepository", "⚠️ Could not parse start date for project ${project.id}: $startDate")
                return false
            }
            
            // Get current date (without time component for comparison)
            val currentDate = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            val plannedDate = java.util.Calendar.getInstance().apply {
                time = plannedStartDate
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            
            // Project should be locked if planned start date > current date
            val shouldLock = plannedDate > currentDate
            
            if (shouldLock) {
                Log.d("ProjectRepository", "🔒 Project ${project.id} (${project.name}) should be locked: plannedStartDate=$startDate (future date)")
            }
            
            shouldLock
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking if project should be locked: ${e.message}", e)
            false
        }
    }
    
    /**
     * Check and update project status to LOCKED or SUSPENDED if conditions are met
     * LOCKED takes priority over SUSPENDED
     */
    private suspend fun checkAndSuspendProjectIfNeeded(project: Project): Project {
        return try {
            // Only check projects that are not already COMPLETED, HANDOVER, IN REVIEW, or REVIEW REJECTED
            // IN REVIEW and REVIEW REJECTED should only be changed by approver actions
            // LOCKED and SUSPENDED can be changed dynamically
            if (project.status == "COMPLETED" || 
                project.status == "HANDOVER" || 
                project.status == "IN REVIEW" || 
                project.status == "REVIEW REJECTED") {
                return project
            }
            
            // First check if project should be locked (planned date > current date)
            if (shouldLockProject(project)) {
                val projectId = project.id
                if (!projectId.isNullOrBlank()) {
                    // Only update if not already locked
                    if (project.status != "LOCKED") {
                        val updateResult = updateProjectStatus(projectId, "LOCKED")
                        if (updateResult.isSuccess) {
                            Log.d("ProjectRepository", "✅ Auto-locked project ${project.id} (${project.name})")
                            return project.copy(status = "LOCKED")
                        } else {
                            Log.w("ProjectRepository", "⚠️ Failed to auto-lock project ${project.id}: ${updateResult.exceptionOrNull()?.message}")
                        }
                    } else {
                        // Already locked, return as is
                        return project
                    }
                }
            } else {
                // Planned date has passed or is today (at 12:00 AM), unlock the project
                // If project was locked and planned date has arrived, set to ACTIVE
                if (project.status == "LOCKED") {
                    val projectId = project.id
                    if (!projectId.isNullOrBlank()) {
                        // When planned start date arrives (at 12:00 AM), automatically set to ACTIVE
                        val updateResult = updateProjectStatus(projectId, "ACTIVE")
                        if (updateResult.isSuccess) {
                            Log.d("ProjectRepository", "✅ Auto-unlocked project ${project.id} (${project.name}) to ACTIVE (planned start date has arrived)")
                            return project.copy(status = "ACTIVE")
                        } else {
                            Log.w("ProjectRepository", "⚠️ Failed to auto-unlock project ${project.id}: ${updateResult.exceptionOrNull()?.message}")
                        }
                    }
                }
            }
            
            // If not locked, check if it should be suspended
            // This handles cases where project was ACTIVE but phases ended or were disabled
            if (shouldSuspendProject(project)) {
                val projectId = project.id
                if (!projectId.isNullOrBlank()) {
                    // Only update if not already suspended
                    if (project.status != "SUSPENDED") {
                        val updateResult = updateProjectStatus(projectId, "SUSPENDED")
                        if (updateResult.isSuccess) {
                            Log.d("ProjectRepository", "✅ Auto-suspended project ${project.id} (${project.name})")
                            return project.copy(status = "SUSPENDED")
                        } else {
                            Log.w("ProjectRepository", "⚠️ Failed to auto-suspend project ${project.id}: ${updateResult.exceptionOrNull()?.message}")
                        }
                    }
                }
            } else {
                // Project should not be suspended (has active phases)
                // If it was suspended but now has active phases, reactivate it
                if (project.status == "SUSPENDED") {
                    val projectId = project.id
                    if (!projectId.isNullOrBlank()) {
                        val updateResult = updateProjectStatus(projectId, "ACTIVE")
                        if (updateResult.isSuccess) {
                            Log.d("ProjectRepository", "✅ Auto-reactivated project ${project.id} (${project.name}) - active phases now available")
                            return project.copy(status = "ACTIVE")
                        }
                    }
                }
            }
            
            project
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error in checkAndSuspendProjectIfNeeded: ${e.message}", e)
            project
        }
    }
    
    suspend fun updateProjectStatus(projectId: String, newStatus: String, rejectionReason: String? = null, rejectedBy: String? = null): Result<Unit> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            // Get current project data to check dates
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("projects")
                .document(projectId)
            
            val projectDoc = projectRef.get().await()
            if (!projectDoc.exists()) {
                Log.e("ProjectRepository", "❌ Project document does not exist: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            val updateData = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            // Date formatter for parsing and formatting dates
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val today = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }.time
            val todayString = dateFormatter.format(today)
            
            // Handle date updates based on status change
            when (newStatus.uppercase()) {
                "ACTIVE" -> {
                    // If plannedDate (startDate) > current date, set plannedDate = current date
                    val startDate = projectDoc.getString("startDate") ?: projectDoc.getString("plannedDate")
                    if (!startDate.isNullOrBlank()) {
                        try {
                            val startDateParsed = dateFormatter.parse(startDate)
                            if (startDateParsed != null && startDateParsed.after(today)) {
                                updateData["startDate"] = todayString
                                updateData["plannedDate"] = todayString // Also update plannedDate for backward compatibility
                                Log.d("ProjectRepository", "📅 Updated plannedDate to current date for ACTIVE status: $todayString")
                            }
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing startDate: ${e.message}", e)
                        }
                    }
                }
                "MAINTENANCE" -> {
                    // If handoverDate > current date, set handoverDate = current date
                    val handoverDate = projectDoc.getString("handoverDate")
                    if (!handoverDate.isNullOrBlank()) {
                        try {
                            val handoverDateParsed = dateFormatter.parse(handoverDate)
                            if (handoverDateParsed != null && handoverDateParsed.after(today)) {
                                updateData["handoverDate"] = todayString
                                Log.d("ProjectRepository", "📅 Updated handoverDate to current date for MAINTENANCE status: $todayString")
                            }
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing handoverDate: ${e.message}", e)
                        }
                    }
                }
                "COMPLETED" -> {
                    // If handoverDate > current date, set handoverDate = current date
                    val handoverDate = projectDoc.getString("handoverDate")
                    if (!handoverDate.isNullOrBlank()) {
                        try {
                            val handoverDateParsed = dateFormatter.parse(handoverDate)
                            if (handoverDateParsed != null && handoverDateParsed.after(today)) {
                                updateData["handoverDate"] = todayString
                                Log.d("ProjectRepository", "📅 Updated handoverDate to current date for COMPLETED status: $todayString")
                            }
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing handoverDate: ${e.message}", e)
                        }
                    }
                    
                    // If maintenanceDate > current date, set maintenanceDate = current date
                    val maintenanceDate = projectDoc.getString("maintenanceDate")
                    if (!maintenanceDate.isNullOrBlank()) {
                        try {
                            val maintenanceDateParsed = dateFormatter.parse(maintenanceDate)
                            if (maintenanceDateParsed != null && maintenanceDateParsed.after(today)) {
                                updateData["maintenanceDate"] = todayString
                                Log.d("ProjectRepository", "📅 Updated maintenanceDate to current date for COMPLETED status: $todayString")
                            }
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing maintenanceDate: ${e.message}", e)
                        }
                    }
                }
            }
            
            // Add rejection reason if provided
            if (rejectionReason != null && rejectionReason.isNotBlank()) {
                updateData["rejectionReason"] = rejectionReason
            }
            
            // Add rejectedBy if provided (when status is REVIEW REJECTED)
            if (newStatus == "REVIEW REJECTED" && rejectedBy != null && rejectedBy.isNotBlank()) {
                updateData["rejectedBy"] = rejectedBy
            }
            
            projectRef.update(updateData).await()
            
            Log.d("ProjectRepository", "✅ Updated project status: $projectId to $newStatus in customer: $customerId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating project status: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Remove a user from all projects where they are team members
     * This is called when a user is disabled
     */
    suspend fun removeUserFromAllProjects(userId: String): Result<Int> {
        return try {
            Log.d("ProjectRepository", "🔄 Removing user $userId from all projects")
            
            // Get all projects where this user is a team member - ONLY from Project1 collection
            val snapshot = firestore.collection("Project1")
                .whereArrayContains("teamMembers", userId)
                .get()
                .await()
            
            var removedCount = 0
            
            // Remove user from each project
            snapshot.documents.forEach { doc ->
                val projectData = doc.data ?: emptyMap()
                val currentTeamMembers = projectData["teamMembers"] as? List<String> ?: emptyList()
                
                // Remove the user from the list
                val updatedTeamMembers = currentTeamMembers.filter { it != userId }
                
                if (updatedTeamMembers.size < currentTeamMembers.size) {
                    // Update the project with the new team members list
                    firestore.collection("Project1")
                        .document(doc.id)
                        .update(
                            mapOf(
                                "teamMembers" to updatedTeamMembers,
                                "updatedAt" to com.google.firebase.Timestamp.now()
                            )
                        )
                        .await()
                    
                    removedCount++
                    Log.d("ProjectRepository", "✅ Removed user from project: ${doc.data?.get("name")}")
                }
            }
            
            Log.d("ProjectRepository", "✅ Successfully removed user from $removedCount project(s)")
            Result.success(removedCount)
            
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error removing user from projects: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    /**
     * Check if delegation is still active for a user in a project
     * This method can be called from UI layer to filter expired delegations
     */
    suspend fun isDelegationActiveForUser(projectId: String, userId: String): Boolean {
        return try {
            Log.d("ProjectRepository", "🔍 Checking delegation status for user $userId in project $projectId")
            
            // Get temporary approvers for this project
            val tempApprovers = temporaryApproverRepository.getTemporaryApproversForProject(projectId)
            
            // Find active delegation for this user
            val userDelegation = tempApprovers.find { approver ->
                approver.approverId == userId && approver.isActive && approver.status == "ACCEPTED"
            }
            
            if (userDelegation == null) {
                Log.d("ProjectRepository", "❌ No active delegation found for user $userId in project $projectId")
                return false
            }
            
            // Check if delegation has expired
            val isExpired = userDelegation.isExpired()
            val isActive = !isExpired
            
            Log.d("ProjectRepository", "📊 Delegation status for user $userId in project $projectId:")
            Log.d("ProjectRepository", "   - isActive: ${userDelegation.isActive}")
            Log.d("ProjectRepository", "   - status: ${userDelegation.status}")
            Log.d("ProjectRepository", "   - isExpired: $isExpired")
            Log.d("ProjectRepository", "   - final result: $isActive")
            
            isActive
            
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking delegation status: ${e.message}", e)
            false // Return false on error to be safe
        }
    }
    
    /**
     * Get customer's businessType from Firebase
     */
    suspend fun getCustomerBusinessType(): String? {
        return try {
            val customerId = getCurrentUserCustomerId()
            if (customerId == null) {
                Log.w("ProjectRepository", "⚠️ No customer ID found")
                return null
            }
            
            val customer = getCustomerById(customerId)
            customer?.businessType
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting customer business type: ${e.message}")
            null
        }
    }
    
    /**
     * Fetch templates from Firebase for a specific business type
     * Templates are stored in firestore collection "templates" with businessType field
     */
    fun getTemplatesFromFirebase(businessType: String): Flow<List<com.deeksha.avr.model.ProjectTemplate>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Fetching templates from Firebase for business type: $businessType")
        
        try {
            val listener = firestore.collection("templates")
                .whereEqualTo("businessType", businessType)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("ProjectRepository", "❌ Error fetching templates: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    
                    val templates = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            val data = doc.data ?: return@mapNotNull null
                            
                            // Parse template from Firebase document
                            val id = doc.id
                            val name = data["name"] as? String ?: ""
                            val description = data["description"] as? String ?: ""
                            val templateBusinessType = data["businessType"] as? String
                            
                            // Parse phases (simplified - you'll need to implement full parsing)
                            val phasesData = data["phases"] as? List<Map<String, Any>> ?: emptyList()
                            val phases = phasesData.mapNotNull { phaseData ->
                                try {
                                    val phaseName = phaseData["phaseName"] as? String ?: ""
                                    val departmentsData = phaseData["departments"] as? List<Map<String, Any>> ?: emptyList()
                                    val departments = departmentsData.mapNotNull { deptData ->
                                        try {
                                            com.deeksha.avr.model.DepartmentDraft(
                                                departmentName = deptData["departmentName"] as? String ?: "",
                                                contractorMode = when (deptData["contractorMode"] as? String) {
                                                    "LABOUR_ONLY" -> com.deeksha.avr.model.ContractorMode.LABOUR_ONLY
                                                    "TURNKEY" -> com.deeksha.avr.model.ContractorMode.TURNKEY
                                                    else -> com.deeksha.avr.model.ContractorMode.TURNKEY
                                                },
                                                lineItems = mutableListOf()
                                            )
                                        } catch (e: Exception) {
                                            Log.e("ProjectRepository", "Error parsing department: ${e.message}")
                                            null
                                        }
                                    }.toMutableList()
                                    
                                    com.deeksha.avr.model.PhaseDraft(
                                        phaseName = phaseName,
                                        departments = departments
                                    )
                                } catch (e: Exception) {
                                    Log.e("ProjectRepository", "Error parsing phase: ${e.message}")
                                    null
                                }
                            }
                            
                            // Get icon based on template name or use default
                            val icon = when {
                                name.contains("Video", ignoreCase = true) -> androidx.compose.material.icons.Icons.Default.VideoLibrary
                                name.contains("Content", ignoreCase = true) -> androidx.compose.material.icons.Icons.Default.Create
                                name.contains("Residential", ignoreCase = true) -> androidx.compose.material.icons.Icons.Default.Home
                                name.contains("Commercial", ignoreCase = true) -> androidx.compose.material.icons.Icons.Default.Apartment
                                else -> androidx.compose.material.icons.Icons.Default.Build
                            }
                            
                            com.deeksha.avr.model.ProjectTemplate(
                                id = id,
                                name = name,
                                description = description,
                                icon = icon,
                                phases = phases,
                                businessType = templateBusinessType
                            )
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing template: ${e.message}")
                            null
                        }
                    } ?: emptyList()
                    
                    Log.d("ProjectRepository", "✅ Fetched ${templates.size} templates from Firebase for $businessType")
                    trySend(templates)
                }
            
            awaitClose {
                listener.remove()
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error setting up template listener: ${e.message}")
            trySend(emptyList())
            awaitClose { }
        }
    }
} 