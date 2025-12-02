package com.deeksha.avr.utils

import android.content.Context
import android.content.SharedPreferences
import com.deeksha.avr.model.PhaseDraft
import com.deeksha.avr.model.PhaseDraftSerializable
import com.deeksha.avr.model.ProjectDraft
import com.deeksha.avr.model.DepartmentBudget
import com.deeksha.avr.model.DepartmentDraft
import com.deeksha.avr.model.ContractorMode
import com.deeksha.avr.model.LineItem
import com.google.gson.Gson
import java.util.Date

/**
 * Utility class to manage autosave functionality for project creation
 */
class ProjectDraftManager(private val context: Context) {
    
    private val sharedPreferences: SharedPreferences = 
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    private val gson = Gson()
    
    companion object {
        private const val PREFS_NAME = "project_draft_prefs"
        private const val KEY_DRAFT = "project_draft" // For backward compatibility - single draft
        private const val KEY_DRAFTS_LIST = "project_drafts_list" // For multiple drafts
    }
    
    /**
     * Save draft project data (single draft - for autosave)
     */
    fun saveDraft(draft: ProjectDraft) {
        try {
            val json = gson.toJson(draft)
            sharedPreferences.edit()
                .putString(KEY_DRAFT, json)
                .apply()
            android.util.Log.d("ProjectDraftManager", "✅ Draft saved successfully")
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error saving draft: ${e.message}", e)
        }
    }
    
    /**
     * Load draft project data (single draft - for autosave)
     */
    fun loadDraft(): ProjectDraft? {
        return try {
            val json = sharedPreferences.getString(KEY_DRAFT, null)
            if (json != null) {
                val draft = gson.fromJson(json, ProjectDraft::class.java)
                android.util.Log.d("ProjectDraftManager", "✅ Draft loaded successfully")
                draft
            } else {
                android.util.Log.d("ProjectDraftManager", "ℹ️ No draft found")
                null
            }
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error loading draft: ${e.message}", e)
            null
        }
    }
    
    /**
     * Save draft to the drafts list (for manual save)
     * Updates existing draft if one with the same ID or projectId exists, otherwise adds new
     * Priority: Draft ID > Project ID (projectId) > Project Name (only if no projectId)
     */
    fun saveDraftToList(draft: ProjectDraft) {
        try {
            val drafts = getAllDrafts().toMutableList()
            // First check if draft with same ID exists, update it
            var existingIndex = drafts.indexOfFirst { it.id == draft.id }
            
            // If not found by ID, check by projectId (highest priority for preventing duplicates)
            if (existingIndex < 0 && draft.projectId != null && draft.projectId.isNotBlank()) {
                existingIndex = drafts.indexOfFirst { it.projectId == draft.projectId }
                if (existingIndex >= 0) {
                    // Update existing draft with same projectId, preserving its ID
                    val existingDraft = drafts[existingIndex]
                    drafts[existingIndex] = draft.copy(
                        id = existingDraft.id, // Preserve the original draft ID
                        lastSaved = System.currentTimeMillis()
                    )
                    android.util.Log.d("ProjectDraftManager", "✅ Updated existing draft with projectId: ${draft.projectId}")
                }
            }
            
            // Only check by project name if no projectId is available (fallback for new projects without projectId)
            if (existingIndex < 0 && (draft.projectId == null || draft.projectId.isBlank()) && draft.projectName.isNotBlank()) {
                existingIndex = drafts.indexOfFirst { 
                    it.projectName.equals(draft.projectName, ignoreCase = true) && 
                    it.projectName.isNotBlank() &&
                    (it.projectId == null || it.projectId.isBlank()) // Only match drafts without projectId
                }
                if (existingIndex >= 0) {
                    // Update existing draft with same project name, preserving its ID
                    val existingDraft = drafts[existingIndex]
                    drafts[existingIndex] = draft.copy(
                        id = existingDraft.id, // Preserve the original draft ID
                        projectId = existingDraft.projectId ?: draft.projectId, // Preserve existing projectId or use new one
                        lastSaved = System.currentTimeMillis()
                    )
                    android.util.Log.d("ProjectDraftManager", "✅ Updated existing draft with project name: ${draft.projectName}")
                }
            }
            
            if (existingIndex >= 0) {
                // Draft was updated above
            } else {
                // Add new draft if no draft with same ID or projectId exists
                drafts.add(draft.copy(lastSaved = System.currentTimeMillis()))
                android.util.Log.d("ProjectDraftManager", "✅ Added new draft with ID: ${draft.id}, projectId: ${draft.projectId}, Name: ${draft.projectName}")
            }
            
            val json = gson.toJson(drafts)
            sharedPreferences.edit()
                .putString(KEY_DRAFTS_LIST, json)
                .apply()
            android.util.Log.d("ProjectDraftManager", "✅ Draft saved to list successfully")
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error saving draft to list: ${e.message}", e)
        }
    }
    
    /**
     * Get all saved drafts
     */
    fun getAllDrafts(): List<ProjectDraft> {
        return try {
            val json = sharedPreferences.getString(KEY_DRAFTS_LIST, null)
            if (json != null) {
                val type = object : com.google.gson.reflect.TypeToken<List<ProjectDraft>>() {}.type
                val drafts = gson.fromJson<List<ProjectDraft>>(json, type)
                android.util.Log.d("ProjectDraftManager", "✅ Loaded ${drafts.size} drafts")
                drafts.sortedByDescending { it.lastSaved } // Sort by most recent first
            } else {
                android.util.Log.d("ProjectDraftManager", "ℹ️ No drafts found")
                emptyList()
            }
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error loading drafts: ${e.message}", e)
            emptyList()
        }
    }
    
    /**
     * Delete a draft by ID
     */
    fun deleteDraft(draftId: String) {
        try {
            val drafts = getAllDrafts().toMutableList()
            drafts.removeAll { it.id == draftId }
            val json = gson.toJson(drafts)
            sharedPreferences.edit()
                .putString(KEY_DRAFTS_LIST, json)
                .apply()
            android.util.Log.d("ProjectDraftManager", "✅ Draft deleted successfully")
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error deleting draft: ${e.message}", e)
        }
    }
    
    /**
     * Load a specific draft by ID
     */
    fun loadDraftById(draftId: String): ProjectDraft? {
        return try {
            val allDrafts = getAllDrafts()
            android.util.Log.d("ProjectDraftManager", "🔍 Looking for draft with ID: $draftId")
            android.util.Log.d("ProjectDraftManager", "📋 Total drafts available: ${allDrafts.size}")
            allDrafts.forEach { draft ->
                android.util.Log.d("ProjectDraftManager", "  - Draft ID: ${draft.id}, Name: ${draft.projectName}")
            }
            val foundDraft = allDrafts.find { it.id == draftId }
            if (foundDraft != null) {
                android.util.Log.d("ProjectDraftManager", "✅ Found draft: ${foundDraft.projectName} (ID: ${foundDraft.id})")
            } else {
                android.util.Log.e("ProjectDraftManager", "❌ Draft not found with ID: $draftId")
            }
            foundDraft
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error loading draft by ID: ${e.message}", e)
            null
        }
    }
    
    /**
     * Clear draft data (called when project is successfully created)
     */
    fun clearDraft() {
        try {
            sharedPreferences.edit()
                .remove(KEY_DRAFT)
                .apply()
            android.util.Log.d("ProjectDraftManager", "✅ Draft cleared successfully")
        } catch (e: Exception) {
            android.util.Log.e("ProjectDraftManager", "❌ Error clearing draft: ${e.message}", e)
        }
    }
    
    /**
     * Check if draft exists (single draft for autosave)
     */
    fun hasDraft(): Boolean {
        return sharedPreferences.contains(KEY_DRAFT)
    }
    
    /**
     * Check if any drafts exist in the list
     */
    fun hasDrafts(): Boolean {
        return getAllDrafts().isNotEmpty()
    }
    
    /**
     * Convert PhaseDraft to PhaseDraftSerializable
     */
    fun toSerializable(phase: PhaseDraft): PhaseDraftSerializable {
        return PhaseDraftSerializable(
            phaseName = phase.phaseName,
            startDate = phase.start?.time,
            endDate = phase.end?.time,
            departments = phase.departments.map { deptDraft ->
                DepartmentBudget(
                    departmentName = deptDraft.departmentName,
                    allocatedBudget = deptDraft.totalBudget
                )
            },
            categories = phase.categories.toList()
        )
    }
    
    /**
     * Convert PhaseDraftSerializable to PhaseDraft
     */
    fun fromSerializable(serializable: PhaseDraftSerializable): PhaseDraft {
        return PhaseDraft(
            phaseName = serializable.phaseName,
            start = serializable.startDate?.let { Date(it) },
            end = serializable.endDate?.let { Date(it) },
            departments = serializable.departments.map { deptBudget ->
                // Convert DepartmentBudget to DepartmentDraft
                // Create a DepartmentDraft with a line item to match the budget
                DepartmentDraft(
                    departmentName = deptBudget.departmentName,
                    contractorMode = ContractorMode.LABOUR_ONLY,
                    lineItems = if (deptBudget.allocatedBudget > 0) {
                        mutableListOf(LineItem(
                            itemType = "Budget",
                            item = "Total Budget",
                            spec = "",
                            quantity = 1.0,
                            unitPrice = deptBudget.allocatedBudget
                        ))
                    } else {
                        mutableListOf()
                    }
                )
            }.toMutableList(),
            categories = serializable.categories.toMutableList()
        )
    }
}

