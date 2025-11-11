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
        private const val KEY_DRAFT = "project_draft"
    }
    
    /**
     * Save draft project data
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
     * Load draft project data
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
     * Check if draft exists
     */
    fun hasDraft(): Boolean {
        return sharedPreferences.contains(KEY_DRAFT)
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

