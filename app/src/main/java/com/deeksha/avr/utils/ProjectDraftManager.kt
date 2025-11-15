package com.deeksha.avr.utils

import android.content.Context
import android.content.SharedPreferences
import com.deeksha.avr.model.PhaseDraft
import com.deeksha.avr.model.PhaseDraftSerializable
import com.deeksha.avr.model.ProjectDraft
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
     */
    fun saveDraftToList(draft: ProjectDraft) {
        try {
            val drafts = getAllDrafts().toMutableList()
            // Check if draft with same ID exists, update it; otherwise add new
            val existingIndex = drafts.indexOfFirst { it.id == draft.id }
            if (existingIndex >= 0) {
                drafts[existingIndex] = draft.copy(lastSaved = System.currentTimeMillis())
            } else {
                drafts.add(draft.copy(lastSaved = System.currentTimeMillis()))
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
            departments = phase.departments.toList(),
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
            departments = serializable.departments.toMutableList(),
            categories = serializable.categories.toMutableList()
        )
    }
}

