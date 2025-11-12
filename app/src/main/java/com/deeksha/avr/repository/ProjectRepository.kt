package com.deeksha.avr.repository

import android.util.Log
import com.deeksha.avr.model.Project
import com.deeksha.avr.model.Phase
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
            val startDateString = when (val startDate = projectData["startDate"]) {
                is com.google.firebase.Timestamp -> dateFormatter.format(startDate.toDate())
                is String -> startDate
                else -> null
            }
            
            val endDateString = when (val endDate = projectData["endDate"]) {
                is com.google.firebase.Timestamp -> dateFormatter.format(endDate.toDate())
                is String -> endDate
                else -> null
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
                productionHeadIds = (projectData["productionHeadIds"] as? List<*>)?.mapNotNull { it as? String },
                code = projectData["code"] as? String,
                departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues { 
                    (it.value as? Number)?.toDouble() ?: 0.0 
                },
                categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String },
                temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String
            )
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
        
        var listener: com.google.firebase.firestore.ListenerRegistration? = null
        
        try {
            listener = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .whereArrayContains("teamMembers", userId)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.e("ProjectRepository", "❌ Error fetching user projects: ${error.message}")
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    
                    Log.d("ProjectRepository", "📊 Received ${snapshot?.documents?.size ?: 0} projects for user $userId from customers/$customerId/Projects")
                    
                    val projects = snapshot?.documents?.mapNotNull { doc ->
                        try {
                            parseProjectFromDocument(doc)
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error parsing project ${doc.id}: ${e.message}")
                            null
                        }
                    } ?: emptyList()
                    
                    Log.d("ProjectRepository", "🎯 Sending ${projects.size} projects for user $userId to UI")
                    projects.forEach { project ->
                        Log.d("ProjectRepository", "  📋 User Project: ${project.name} (ID: ${project.id}, Budget: ${project.budget})")
                    }
                    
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
            .collection("Projects")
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

                Log.d("ProjectRepository", "🎯 Sending ${activeTemporaryProjects.size} active temporary approver projects for user $userId to UI")
                activeTemporaryProjects.forEach { project ->
                    Log.d("ProjectRepository", "  📋 Active Temporary Project: ${project.name} (ID: ${project.id}, Budget: ${project.budget})")
                }
                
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
            .collection("Projects")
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

                Log.d("ProjectRepository", "🎯 Sending ${allProjects.size} projects for user $userId to UI (${regularProjects.size} regular + ${temporaryProjects.size} temporary)")
                allProjects.forEach { project ->
                    val managerId = project.managerId ?: project.managerIds.firstOrNull()
                    val projectType = if (managerId == userId) "Regular" else "Temporary"
                    Log.d("ProjectRepository", "  📋 $projectType Project: ${project.name} (ID: ${project.id}, Budget: ${project.budget})")
                }
                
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
                    .collection("Projects")
                    .document(projectId)
                    .get()
                    .await()
                
                if (document.exists()) {
                    val project = parseProjectFromDocument(document)
                    if (project != null) {
                        Log.d("ProjectRepository", "✅ Found project in current customer: ${project.name}")
                        return project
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
                        .collection("Projects")
                        .document(projectId)
                        .get()
                        .await()
                    
                    if (document.exists()) {
                        val project = parseProjectFromDocument(document)
                        if (project != null) {
                            Log.d("ProjectRepository", "✅ Found project in customer $customerId: ${project.name}")
                            return project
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
    private suspend fun getCurrentUserCustomerId(): String? {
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
            if (currentUser.role == com.deeksha.avr.model.UserRole.PRODUCTION_HEAD) {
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
                // For Users/Approvers: Use their customerId field (don't create customer documents)
                val customerId = currentUser.customerId
                if (customerId != null && customerId.isNotBlank()) {
                    Log.d("ProjectRepository", "📧 User/Approver - Using customerId from user document: $customerId")
                    return customerId
                } else {
                    Log.w("ProjectRepository", "⚠️ User/Approver has no customerId field. Cannot find projects.")
                    return null
                }
            }
        } catch (e: Exception) {
            Log.e("ProjectRepository", "Error getting current user customer ID: ${e.message}", e)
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
                .collection("Projects")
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
                .collection("Projects")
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
                .collection("Projects")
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
                                .collection("Projects")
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
                .collection("Projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .document(requestId)
            
            // Update request status to APPROVED
            requestRef.update(
                "status", "APPROVED",
                "reasonToReact", reason,
                "updatedAt", com.google.firebase.Timestamp.now()
            ).await()
            
            // Update phase end date
            val phaseRef = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
            
            // Parse extended date (dd/MM/yyyy) and update phase endDate
            val dateFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val date = dateFormatter.parse(extendedDate)
            val formattedDate = dateFormatter.format(date ?: java.util.Date())
            
            phaseRef.update("endDate", formattedDate).await()
            
            Log.d("ProjectRepository", "✅ Phase request approved successfully")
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
                .collection("Projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .collection("requests")
                .document(requestId)
            
            // Update request status to REJECTED
            requestRef.update(
                "status", "REJECTED",
                "reasonToReact", reason,
                "updatedAt", com.google.firebase.Timestamp.now()
            ).await()
            
            Log.d("ProjectRepository", "✅ Phase request rejected successfully")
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
                    .collection("Projects")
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
                    .collection("Projects")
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
                .collection("Projects")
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
            val projectData = mapOf(
                "name" to project.name,
                "description" to project.description,
                "client" to project.client,
                "location" to project.location,
                "currency" to project.currency,
                "budget" to project.budget,
                "status" to project.status,
                "startDate" to project.startDate,
                "endDate" to project.endDate,
                "teamMembers" to project.teamMembers,
                "managerIds" to project.managerIds,
                "tempApproverID" to project.tempApproverID,
                "Allow_Template_Overrides" to project.Allow_Template_Overrides,
                "createdAt" to project.createdAt,
                "updatedAt" to project.updatedAt
            )
            
            val docRef = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .add(projectData)
                .await()
            
            Log.d("ProjectRepository", "✅ Created project under customers/$customerId/Projects: ${docRef.id}")
            Result.success(docRef.id)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error creating project: ${e.message}")
            Result.failure(e)
        }
    }
    

    suspend fun addPhasesToProject(customerId: String, projectId: String, phases: List<Phase>): Result<Unit> {
        return try {
            val batch = firestore.batch()
            // Phases under customers/{customerId}/Projects/{projectId}/phases
            val phasesCol = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                .collection("phases")
            phases.forEach { phase ->
                val doc = phasesCol.document()
                batch.set(doc, phase)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error adding phases to project: ${e.message}")
            Result.failure(e)
        }
    }
    
    // Add a single phase to a project
    suspend fun addPhaseToProject(customerId: String, projectId: String, phase: Phase): Result<String> {
        return try {
            val phasesCol = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                .collection("phases")
            val docRef = phasesCol.add(phase).await()
            Result.success(docRef.id)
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
                .collection("Projects")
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
                    
                    Phase(
                        id = doc.id,
                        phaseName = doc.getString("phaseName") ?: "",
                        phaseNumber = (doc.getLong("phaseNumber") ?: 0L).toInt(),
                        startDate = doc.getString("startDate"),
                        endDate = doc.getString("endDate"),
                        departments = (doc.get("departments") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 } ?: emptyMap(),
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
                .collection("Projects")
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
                .collection("Projects")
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
            }
            
            // Use the correct path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}
            firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .update(updateData)
                .await()
            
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
            val projectData = mapOf(
                "name" to project.name,
                "description" to project.description,
                "client" to project.client,
                "location" to project.location,
                "currency" to project.currency,
                "budget" to project.budget,
                "status" to project.status,
                "startDate" to project.startDate,
                "endDate" to project.endDate,
                "teamMembers" to project.teamMembers,
                "managerIds" to project.managerIds,
                "tempApproverID" to project.tempApproverID,
                "Allow_Template_Overrides" to project.Allow_Template_Overrides,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                .update(projectData)
                .await()
            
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
                .collection("Projects")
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
                .collection("Projects")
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
                .collection("Projects")
                .document(projectId)
                .collection("phases")
                .document(phaseId)

            // Read current departments, then write back merged map to avoid field-path issues
            val snapshot = phaseRef.get().await()
            if (!snapshot.exists()) {
                Log.e("ProjectRepository", "❌ Phase document does not exist: $phaseId")
                return Result.failure(Exception("Phase not found: $phaseId"))
            }
            
            val currentDepartments = (snapshot.get("departments") as? Map<String, Any>)
                ?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 }
                ?: emptyMap()

            Log.d("ProjectRepository", "📋 Current departments: $currentDepartments")

            val updated = currentDepartments.toMutableMap()
            updated[departmentName] = budget

            Log.d("ProjectRepository", "📋 Updated departments: $updated")

            phaseRef.update(
                mapOf(
                    "departments" to updated,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            Log.d("ProjectRepository", "✅ Successfully updated phase with new department")

            // Update project total budget - sum of all department budgets across all active phases
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                
            val allPhases = getPhasesForProject(projectId)
            val newTotalBudget = allPhases
                .filter { it.isEnabled }
                .sumOf { phase ->
                    phase.departments.values.sum()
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
            
            Log.d("ProjectRepository", "✅ Found customerId: $customerId for project: $projectId")
            
            // Use the new path: customers/{customerId}/Projects/{projectId}/phases/{phaseId}
            val phaseRef = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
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

            Log.d("ProjectRepository", "📋 Current departments: $currentDepartments")

            // Use case-insensitive matching to find the department
            val matchingDeptName = currentDepartments.keys.firstOrNull { 
                it.trim().equals(departmentName.trim(), ignoreCase = true) 
            }
            
            if (matchingDeptName == null) {
                Log.e("ProjectRepository", "❌ Department '$departmentName' not found in phase $phaseId")
                return Result.failure(Exception("Department not found in this phase"))
            }

            val updated = currentDepartments.toMutableMap()
            updated[matchingDeptName] = newBudget

            Log.d("ProjectRepository", "📋 Updated departments: $updated")

            phaseRef.update(
                mapOf(
                    "departments" to updated,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            Log.d("ProjectRepository", "✅ Successfully updated phase with new department budget")

            // Update project total budget - sum of all department budgets across all active phases
            val projectRef = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                
            val allPhases = getPhasesForProject(projectId)
            val newTotalBudget = allPhases
                .filter { it.isEnabled }
                .sumOf { phase ->
                    phase.departments.values.sum()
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
     * Delete department from a specific phase
     */
    suspend fun deleteDepartmentFromPhase(
        projectId: String,
        phaseId: String,
        departmentName: String
    ): Result<Unit> {
        return try {
            val phaseRef = firestore.collection("Project1")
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

            val updated = currentDepartments.toMutableMap()
            updated.remove(departmentName)

            phaseRef.update(
                mapOf(
                    "departments" to updated,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                )
            ).await()

            // Update project total budget - sum of all department budgets across all active phases
            val projectRef = firestore.collection("Project1").document(projectId)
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
                    .collection("Projects")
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
                .collection("Projects")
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
        productionHeadIds: List<String>
    ): Result<Unit> {
        return try {
            Log.d("ProjectRepository", "🔄 Updating project assignments for project: $projectId")
            Log.d("ProjectRepository", "📋 Approvers: $approverIds")
            Log.d("ProjectRepository", "📋 Production Heads: $productionHeadIds")
            
            val projectRef = firestore.collection("Project1").document(projectId)
            projectRef.update(
                mapOf(
                    "approverIds" to approverIds,
                    "productionHeadIds" to productionHeadIds,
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
    
    // Direct method to get all projects for debugging purposes - ONLY from Project1 collection
    suspend fun getAllProjects(): List<Project> {
        return try {
            Log.d("ProjectRepository", "🔍 Getting all projects directly for debugging (from Project1 collection only)")
            val snapshot = firestore.collection("Project1").get().await()
            
            val projects = snapshot.documents.mapNotNull { doc ->
                parseProjectFromDocument(doc)
            }
            
            Log.d("ProjectRepository", "✅ Found ${projects.size} projects in total")
            projects.forEach { project ->
                Log.d("ProjectRepository", "  📋 Project: ${project.name} (ID: ${project.id}, Budget: ${project.budget})")
            }
            projects
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting all projects: ${e.message}")
            e.printStackTrace()
            emptyList()
        }
    }
    
    // Get all projects as a Flow for production heads - from all customers/{customerId}/Projects
    fun getAllProjectsFlow(): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch all projects for production head (from all customers/Projects)")

        val allProjects = mutableListOf<Project>()
        val projectListeners = mutableListOf<com.google.firebase.firestore.ListenerRegistration>()
        
        // Helper function to fetch and listen to projects for a customer
        fun setupCustomerProjectsListener(customerId: String) {
            val listener = firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .addSnapshotListener { projectsSnapshot, error ->
                    if (error != null) {
                        Log.e("ProjectRepository", "❌ Error fetching projects for customer $customerId: ${error.message}")
                        return@addSnapshotListener
                    }
                    
                    // Remove old projects for this customer (if any)
                    allProjects.removeAll { true } // For simplicity, we'll rebuild the list each time
                    
                    // Rebuild list from all active listeners
                    // This will be handled by the customer listener
                }
            
            projectListeners.add(listener)
        }
        
        // Listen to customers collection
        val customerListener = firestore.collection("customers")
            .addSnapshotListener { customersSnapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching customers: ${error.message}")
                    return@addSnapshotListener
                }
                
                // Fetch projects from all customers synchronously
                CoroutineScope(Dispatchers.IO).launch {
                    val fetchedProjects = mutableListOf<Project>()
                    
                    customersSnapshot?.documents?.forEach { customerDoc ->
                        val customerId = customerDoc.id
                        try {
                            val projectsSnapshot = firestore.collection("customers")
                                .document(customerId)
                                .collection("Projects")
                                .get()
                                .await()
                            
                            val customerProjects = projectsSnapshot.documents.mapNotNull { doc ->
                                parseProjectFromDocument(doc)
                            }
                            
                            Log.d("ProjectRepository", "📊 Found ${customerProjects.size} projects for customer: $customerId")
                            fetchedProjects.addAll(customerProjects)
                        } catch (e: Exception) {
                            Log.e("ProjectRepository", "❌ Error fetching projects for customer $customerId: ${e.message}")
                        }
                    }
                    
                    allProjects.clear()
                    allProjects.addAll(fetchedProjects)
                    
                    Log.d("ProjectRepository", "🎯 Sending ${allProjects.size} total projects from all customers/Projects to UI")
                    trySend(allProjects.toList())
                }
            }

        awaitClose {
            Log.d("ProjectRepository", "🔚 Closing all projects listeners")
            customerListener.remove()
            projectListeners.forEach { it.remove() }
        }
    }
    
    suspend fun updateProjectStatus(projectId: String, newStatus: String): Result<Unit> {
        return try {
            // Find which customer this project belongs to
            val customerId = findCustomerIdForProject(projectId)
            if (customerId == null) {
                Log.e("ProjectRepository", "❌ Could not find customer for project: $projectId")
                return Result.failure(Exception("Project not found"))
            }
            
            firestore.collection("customers")
                .document(customerId)
                .collection("Projects")
                .document(projectId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to com.google.firebase.Timestamp.now()
                    )
                ).await()
            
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
} 