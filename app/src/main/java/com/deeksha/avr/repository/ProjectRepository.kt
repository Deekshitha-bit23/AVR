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
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val temporaryApproverRepository: TemporaryApproverRepository
) {
    
    fun getUserProjects(userId: String): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch projects for user: $userId (from Project1 collection only)")
        
        val listener = firestore.collection("Project1")
            .whereArrayContains("teamMembers", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching user projects: ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }
                
                Log.d("ProjectRepository", "📊 Received ${snapshot?.documents?.size ?: 0} projects for user $userId from Firebase")
                
                val projects = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val projectData = doc.data ?: emptyMap()
                        
                        Project(
                            id = doc.id,
                            name = projectData["name"] as? String ?: "",
                            description = projectData["description"] as? String ?: "",
                            client = projectData["client"] as? String ?: "",
                            location = projectData["location"] as? String ?: "",
                            currency = projectData["currency"] as? String ?: "",
                            budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                            spent = (projectData["spent"] as? Number)?.toDouble() ?: 0.0,
                            startDate = projectData["startDate"] as? com.google.firebase.Timestamp,
                            endDate = projectData["endDate"] as? com.google.firebase.Timestamp,
                            status = projectData["status"] as? String ?: "ACTIVE",
                            managerId = projectData["managerId"] as? String ?: "",
                            approverIds = projectData["approverIds"] as? List<String> ?: emptyList(),
                            productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList(),
                            teamMembers = projectData["teamMembers"] as? List<String> ?: emptyList(),
                            createdAt = projectData["createdAt"] as? com.google.firebase.Timestamp,
                            updatedAt = projectData["updatedAt"] as? com.google.firebase.Timestamp,
                            code = projectData["code"] as? String ?: "",
                            departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues { 
                                (it.value as? Number)?.toDouble() ?: 0.0 
                            } ?: emptyMap(),
                            categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String ?: ""
                        )
                    } catch (e: Exception) {
                        Log.e("ProjectRepository", "Error parsing user project document ${doc.id}: ${e.message}")
                        null
                    }
                } ?: emptyList()
                
                Log.d("ProjectRepository", "🎯 Sending ${projects.size} projects for user $userId to UI")
                projects.forEach { project ->
                    Log.d("ProjectRepository", "  📋 User Project: ${project.name} (ID: ${project.id}, Budget: ${project.budget})")
                }
                
                trySend(projects)
            }
        
        awaitClose { 
            Log.d("ProjectRepository", "🔚 Closing user projects listener for user: $userId")
            listener.remove() 
        }
    }

    /**
     * Get projects where the user is a temporary approver
     */
    fun getTemporaryApproverProjects(userId: String): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch temporary approver projects for user: $userId (from Project1 collection only)")
        Log.d("ProjectRepository", "📱 User ID type: ${userId::class.simpleName}, length: ${userId.length}")

        val listener = firestore.collection("Project1")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching temporary approver projects: ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }

                Log.d("ProjectRepository", "📊 Received ${snapshot?.documents?.size ?: 0} projects for temporary approver check")

                val allProjects = snapshot?.documents?.mapNotNull { doc ->
                    Log.d("ProjectRepository", "🔍 Processing project document: ${doc.id}")
                    try {
                        val projectData = doc.data ?: emptyMap()
                        Project(
                            id = doc.id,
                            name = projectData["name"] as? String ?: "",
                            description = projectData["description"] as? String ?: "",
                            client = projectData["client"] as? String ?: "",
                            location = projectData["location"] as? String ?: "",
                            currency = projectData["currency"] as? String ?: "",
                            budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                            spent = (projectData["spent"] as? Number)?.toDouble() ?: 0.0,
                            startDate = projectData["startDate"] as? com.google.firebase.Timestamp,
                            endDate = projectData["endDate"] as? com.google.firebase.Timestamp,
                            status = projectData["status"] as? String ?: "ACTIVE",
                            managerId = projectData["managerId"] as? String ?: "",
                            approverIds = projectData["approverIds"] as? List<String> ?: emptyList(),
                            productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList(),
                            teamMembers = projectData["teamMembers"] as? List<String> ?: emptyList(),
                            createdAt = projectData["createdAt"] as? com.google.firebase.Timestamp,
                            updatedAt = projectData["updatedAt"] as? com.google.firebase.Timestamp,
                            code = projectData["code"] as? String ?: "",
                            departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues {
                                (it.value as? Number)?.toDouble() ?: 0.0
                            } ?: emptyMap(),
                            categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String ?: ""
                        ).also { project ->
                            Log.d("ProjectRepository", "📋 Project ${project.name}: temporaryApproverPhone='${project.temporaryApproverPhone}'")
                        }
                    } catch (e: Exception) {
                        Log.e("ProjectRepository", "Error parsing project document ${doc.id}: ${e.message}")
                        null
                    }
                } ?: emptyList()

                // Filter projects where user is a temporary approver (only accepted assignments)
                val temporaryProjects = allProjects.filter { project ->
                    // Normalize phone numbers for comparison (remove +91, spaces, etc.)
                    val normalizedProjectPhone = project.temporaryApproverPhone.replace("+91", "").replace(" ", "").trim()
                    val normalizedUserId = userId.replace("+91", "").replace(" ", "").trim()
                    
                    val isMatch = normalizedProjectPhone == normalizedUserId
                    Log.d("ProjectRepository", "🔍 Checking project ${project.name}:")
                    Log.d("ProjectRepository", "   - temporaryApproverPhone='${project.temporaryApproverPhone}' -> normalized='$normalizedProjectPhone'")
                    Log.d("ProjectRepository", "   - userId='$userId' -> normalized='$normalizedUserId'")
                    Log.d("ProjectRepository", "   - Match: $isMatch")
                    isMatch
                }

                // Filter out rejected assignments - rejected assignments have empty temporaryApproverPhone
                // because the reject logic removes this field from the project document
                val acceptedTemporaryProjects = temporaryProjects.filter { project ->
                    val hasTemporaryApproverPhone = project.temporaryApproverPhone.isNotEmpty()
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
        Log.d("ProjectRepository", "🔥 Starting to fetch projects for user: $userId (from Project1 collection only)")

        val listener = firestore.collection("Project1")
            .whereEqualTo("managerId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching user projects: ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }

                Log.d("ProjectRepository", "📊 Received ${snapshot?.documents?.size ?: 0} projects for user $userId from Firebase")

                val regularProjects = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val projectData = doc.data ?: emptyMap()

                        Project(
                            id = doc.id,
                            name = projectData["name"] as? String ?: "",
                            description = projectData["description"] as? String ?: "",
                            client = projectData["client"] as? String ?: "",
                            location = projectData["location"] as? String ?: "",
                            currency = projectData["currency"] as? String ?: "",
                            budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                            spent = (projectData["spent"] as? Number)?.toDouble() ?: 0.0,
                            startDate = projectData["startDate"] as? com.google.firebase.Timestamp,
                            endDate = projectData["endDate"] as? com.google.firebase.Timestamp,
                            status = projectData["status"] as? String ?: "ACTIVE",
                            managerId = projectData["managerId"] as? String ?: "",
                            approverIds = projectData["approverIds"] as? List<String> ?: emptyList(),
                            productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList(),
                            teamMembers = projectData["teamMembers"] as? List<String> ?: emptyList(),
                            createdAt = projectData["createdAt"] as? com.google.firebase.Timestamp,
                            updatedAt = projectData["updatedAt"] as? com.google.firebase.Timestamp,
                            code = projectData["code"] as? String ?: "",
                            departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues {
                                (it.value as? Number)?.toDouble() ?: 0.0
                            } ?: emptyMap(),
                            categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String ?: ""
                        )
                    } catch (e: Exception) {
                        Log.e("ProjectRepository", "Error parsing user project document ${doc.id}: ${e.message}")
                        null
                    }
                } ?: emptyList()

                // For now, we'll only show regular projects
                // Temporary approver projects will be handled by a separate query
                val temporaryProjects = emptyList<Project>()

                // Combine regular and temporary projects
                val allProjects = (regularProjects + temporaryProjects).distinctBy { it.id }

                Log.d("ProjectRepository", "🎯 Sending ${allProjects.size} projects for user $userId to UI (${regularProjects.size} regular + ${temporaryProjects.size} temporary)")
                allProjects.forEach { project ->
                    val projectType = if (project.managerId == userId) "Regular" else "Temporary"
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
            Log.d("ProjectRepository", "🔍 Getting project by ID: $projectId (from Project1 collection only)")
            val document = firestore.collection("Project1").document(projectId).get().await()

            if (!document.exists()) return null

            val projectData = document.data ?: emptyMap()

            val project = Project(
                id = document.id,
                name = projectData["name"] as? String ?: "",
                description = projectData["description"] as? String ?: "",
                client = projectData["client"] as? String ?: "",
                location = projectData["location"] as? String ?: "",
                currency = projectData["currency"] as? String ?: "",
                budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                spent = (projectData["spent"] as? Number)?.toDouble() ?: 0.0,
                startDate = projectData["startDate"] as? com.google.firebase.Timestamp,
                endDate = projectData["endDate"] as? com.google.firebase.Timestamp,
                status = projectData["status"] as? String ?: "ACTIVE",
                managerId = projectData["managerId"] as? String ?: "",
                approverIds = projectData["approverIds"] as? List<String> ?: emptyList(),
                productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList(),
                teamMembers = projectData["teamMembers"] as? List<String> ?: emptyList(),
                createdAt = projectData["createdAt"] as? com.google.firebase.Timestamp,
                updatedAt = projectData["updatedAt"] as? com.google.firebase.Timestamp,
                code = projectData["code"] as? String ?: "",
                departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 } ?: emptyMap(),
                categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String ?: ""
            )

            Log.d("ProjectRepository", "✅ Found project: ${project.name}")
            project
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error getting project by ID: ${e.message}")
            null
        }
    }
    
    suspend fun createProject(project: Project): Result<String> {
        return try {
            // Store new projects temporarily in Project1 collection as requested
            val docRef = firestore.collection("Project1").add(project).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addPhasesToProject(projectId: String, phases: List<Phase>): Result<Unit> {
        return try {
            val batch = firestore.batch()
            // Phases under the temporary Project1 collection
            val phasesCol = firestore.collection("Project1").document(projectId).collection("phases")
            phases.forEach { phase ->
                val doc = phasesCol.document()
                batch.set(doc, phase)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    // Add a single phase to a project
    suspend fun addPhaseToProject(projectId: String, phase: Phase): Result<String> {
        return try {
            val phasesCol = firestore.collection("Project1").document(projectId).collection("phases")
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
            val phasesQuery = firestore.collection("Project1").document(projectId).collection("phases")
            val snapshot = phasesQuery.get().await()
            snapshot.documents.mapNotNull { doc ->
                try {
                    Phase(
                        id = doc.id,
                        phaseName = doc.getString("phaseName") ?: "",
                        phaseNumber = (doc.getLong("phaseNumber") ?: 0L).toInt(),
                        startDate = doc.getString("startDate"),
                        endDate = doc.getString("endDate"),
                        departments = (doc.get("departments") as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 } ?: emptyMap(),
                        categories = (doc.get("categories") as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        isActive = doc.getBoolean("isActive") ?: true,
                        createdAt = doc.getTimestamp("createdAt") ?: com.google.firebase.Timestamp.now(),
                        updatedAt = doc.getTimestamp("updatedAt") ?: com.google.firebase.Timestamp.now()
                    )
                } catch (e: Exception) {
                    null
                }
            }.sortedBy { it.phaseNumber }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun updatePhaseActive(
        projectId: String,
        phaseId: String,
        isActive: Boolean
    ): Result<Unit> {
        return try {
            firestore.collection("Project1")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .update(mapOf(
                    "isActive" to isActive,
                    "updatedAt" to com.google.firebase.Timestamp.now()
                ))
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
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
            val updateData = mutableMapOf<String, Any>(
                "phaseName" to phaseName,
                "updatedAt" to com.google.firebase.Timestamp.now()
            )
            
            if (startDate != null) {
                updateData["startDate"] = startDate
            }
            
            if (endDate != null) {
                updateData["endDate"] = endDate
            }
            
            firestore.collection("Project1")
                .document(projectId)
                .collection("phases")
                .document(phaseId)
                .update(updateData)
                .await()
            
            Log.d("ProjectRepository", "✅ Phase details updated successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error updating phase details: ${e.message}", e)
            Result.failure(e)
        }
    }
    
    suspend fun updateProject(projectId: String, project: Project): Result<Unit> {
        return try {
            firestore.collection("Project1").document(projectId).set(project).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Check if a project can be deleted (must be in DRAFT status with no expenses)
     */
    suspend fun canDeleteProject(projectId: String): Boolean {
        return try {
            val projectRef = firestore.collection("Project1").document(projectId)
            val projectDoc = projectRef.get().await()
            
            if (!projectDoc.exists()) {
                return false
            }
            
            val status = projectDoc.getString("status") ?: "ACTIVE"
            if (status != "DRAFT") {
                return false
            }
            
            // Check if there are any expenses
            val expensesSnapshot = projectRef.collection("expenses").limit(1).get().await()
            val hasExpenses = expensesSnapshot.documents.isNotEmpty()
            
            // Can delete only if DRAFT and no expenses
            !hasExpenses
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error checking if project can be deleted: ${e.message}")
            false
        }
    }
    
    /**
     * Delete a project and all its subcollections (phases, expenses, etc.)
     */
    suspend fun deleteProject(projectId: String): Result<Unit> {
        return try {
            val projectRef = firestore.collection("Project1").document(projectId)
            
            // First verify the project can be deleted
            if (!canDeleteProject(projectId)) {
                return Result.failure(Exception("Project cannot be deleted. It must be in DRAFT status with no expenses."))
            }
            
            // Delete all phases
            val phasesSnapshot = projectRef.collection("phases").get().await()
            phasesSnapshot.documents.forEach { phaseDoc ->
                phaseDoc.reference.delete().await()
            }
            
            // Delete all expenses (should be empty, but clean up anyway)
            val expensesSnapshot = projectRef.collection("expenses").get().await()
            expensesSnapshot.documents.forEach { expenseDoc ->
                expenseDoc.reference.delete().await()
            }
            
            // Delete the project document itself
            projectRef.delete().await()
            
            Log.d("ProjectRepository", "✅ Successfully deleted project: $projectId")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error deleting project: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Add or update a single department allocation under a specific phase document.
     * Phase documents are stored under Project1/{projectId}/phases/{phaseId}.
     */
    suspend fun addDepartmentToPhase(
        projectId: String,
        phaseId: String,
        departmentName: String,
        budget: Double
    ): Result<Unit> {
        return try {
            val phaseRef = firestore.collection("Project1")
                .document(projectId)
                .collection("phases")
                .document(phaseId)

            // Read current departments, then write back merged map to avoid field-path issues
            val snapshot = phaseRef.get().await()
            val currentDepartments = (snapshot.get("departments") as? Map<String, Any>)
                ?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 }
                ?: emptyMap()

            val updated = currentDepartments.toMutableMap()
            updated[departmentName] = budget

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
                .filter { it.isActive }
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

            if (!currentDepartments.containsKey(departmentName)) {
                return Result.failure(Exception("Department not found in this phase"))
            }

            val updated = currentDepartments.toMutableMap()
            updated[departmentName] = newBudget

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
                .filter { it.isActive }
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
                .filter { it.isActive }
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
     */
    suspend fun deleteDepartmentFromAllPhases(
        projectId: String,
        departmentName: String
    ): Result<Unit> {
        return try {
            val phases = getPhasesForProject(projectId)
            val batch = firestore.batch()
            
            phases.forEach { phase ->
                val phaseRef = firestore.collection("Project1")
                    .document(projectId)
                    .collection("phases")
                    .document(phase.id)
                
                val currentDepartments = phase.departments.toMutableMap()
                if (currentDepartments.containsKey(departmentName)) {
                    currentDepartments.remove(departmentName)
                    batch.update(
                        phaseRef,
                        mapOf(
                            "departments" to currentDepartments,
                            "updatedAt" to com.google.firebase.Timestamp.now()
                        )
                    )
                }
            }
            
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("ProjectRepository", "❌ Error deleting department from all phases: ${e.message}", e)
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
                try {
                    val projectData = doc.data ?: emptyMap()
                    
                    Project(
                        id = doc.id,
                        name = projectData["name"] as? String ?: "",
                        description = projectData["description"] as? String ?: "",
                        client = projectData["client"] as? String ?: "",
                        location = projectData["location"] as? String ?: "",
                        currency = projectData["currency"] as? String ?: "",
                        budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                        spent = (projectData["spent"] as? Number)?.toDouble() ?: 0.0,
                        startDate = projectData["startDate"] as? com.google.firebase.Timestamp,
                        endDate = projectData["endDate"] as? com.google.firebase.Timestamp,
                        status = projectData["status"] as? String ?: "ACTIVE",
                        managerId = projectData["managerId"] as? String ?: "",
                        approverIds = projectData["approverIds"] as? List<String> ?: emptyList(),
                        productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList(),
                        teamMembers = projectData["teamMembers"] as? List<String> ?: emptyList(),
                        createdAt = projectData["createdAt"] as? com.google.firebase.Timestamp,
                        updatedAt = projectData["updatedAt"] as? com.google.firebase.Timestamp,
                        code = projectData["code"] as? String ?: "",
                        departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues { 
                            (it.value as? Number)?.toDouble() ?: 0.0 
                        } ?: emptyMap(),
                        categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                        temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String ?: ""
                    )
                } catch (e: Exception) {
                    Log.e("ProjectRepository", "Error parsing project document ${doc.id}: ${e.message}")
                    null
                }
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
    
    // Get all projects as a Flow for production heads - ONLY from Project1 collection
    fun getAllProjectsFlow(): Flow<List<Project>> = callbackFlow {
        Log.d("ProjectRepository", "🔥 Starting to fetch all projects for production head (Project1 only)")

        val listener = firestore.collection("Project1")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("ProjectRepository", "❌ Error fetching all projects (Project1): ${error.message}")
                    close(error)
                    return@addSnapshotListener
                }

                val projects = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        val projectData = doc.data ?: emptyMap()
                        Project(
                            id = doc.id,
                            name = projectData["name"] as? String ?: "",
                            description = projectData["description"] as? String ?: "",
                            client = projectData["client"] as? String ?: "",
                            location = projectData["location"] as? String ?: "",
                            currency = projectData["currency"] as? String ?: "",
                            budget = (projectData["budget"] as? Number)?.toDouble() ?: 0.0,
                            spent = (projectData["spent"] as? Number)?.toDouble() ?: 0.0,
                            startDate = projectData["startDate"] as? com.google.firebase.Timestamp,
                            endDate = projectData["endDate"] as? com.google.firebase.Timestamp,
                            status = projectData["status"] as? String ?: "ACTIVE",
                            managerId = projectData["managerId"] as? String ?: "",
                            approverIds = projectData["approverIds"] as? List<String> ?: emptyList(),
                            productionHeadIds = projectData["productionHeadIds"] as? List<String> ?: emptyList(),
                            teamMembers = projectData["teamMembers"] as? List<String> ?: emptyList(),
                            createdAt = projectData["createdAt"] as? com.google.firebase.Timestamp,
                            updatedAt = projectData["updatedAt"] as? com.google.firebase.Timestamp,
                            code = projectData["code"] as? String ?: "",
                            departmentBudgets = (projectData["departmentBudgets"] as? Map<String, Any>)?.mapValues { (it.value as? Number)?.toDouble() ?: 0.0 } ?: emptyMap(),
                            categories = (projectData["categories"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                            temporaryApproverPhone = projectData["temporaryApproverPhone"] as? String ?: ""
                        )
                    } catch (e: Exception) {
                        Log.e("ProjectRepository", "Error parsing project document ${doc.id}: ${e.message}")
                        null
                    }
                } ?: emptyList()

                Log.d("ProjectRepository", "🎯 Sending ${projects.size} projects from Project1 collection to UI")
                trySend(projects)
            }

        awaitClose {
            Log.d("ProjectRepository", "🔚 Closing all projects listener")
            listener.remove()
        }
    }
    
    suspend fun updateProjectStatus(projectId: String, newStatus: String): Result<Unit> {
        return try {
            firestore.collection("Project1").document(projectId)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to com.google.firebase.Timestamp.now()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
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