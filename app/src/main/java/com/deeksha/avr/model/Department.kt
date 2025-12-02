package com.deeksha.avr.model

import android.util.Log
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.DocumentId
import com.google.firebase.Timestamp

/**
 * Department model - saved as separate documents in phases/{phaseId}/departments collection
 * Based on the handwritten schema:
 * - Name: String
 * - Contractor Mode: String ("Labour-Only" or "Turnkey")
 * - Items: List of LineItem
 */
data class Department(
    @DocumentId @PropertyName("id") val id: String? = null,
    @PropertyName("name") val name: String = "",
    @PropertyName("contractorMode") val contractorMode: String = "Labour-Only",
    @PropertyName("lineItems") val lineItems: List<LineItem> = emptyList(),
    @PropertyName("phaseId") val phaseId: String = "",
    @PropertyName("projectId") val projectId: String = "",
    @PropertyName("createdAt") val createdAt: Timestamp = Timestamp.now(),
    @PropertyName("updatedAt") val updatedAt: Timestamp = Timestamp.now()
) {
    val contractorModeEnumValue: ContractorMode
        get() = try {
            when (contractorMode) {
                "Labour-Only", "LABOUR_ONLY" -> ContractorMode.LABOUR_ONLY
                "Turnkey", "TURNKEY" -> ContractorMode.TURNKEY
                else -> ContractorMode.LABOUR_ONLY
            }
        } catch (e: Exception) {
            ContractorMode.LABOUR_ONLY
        }
    
    // Computed property - not stored in Firestore, calculated from lineItems
    val totalBudget: Double
        get() = lineItems.sumOf { it.total }
    
    companion object {
        /**
         * Convert ContractorMode enum to display format
         */
        private fun ContractorMode.toDisplayFormat(): String {
            return when (this) {
                ContractorMode.LABOUR_ONLY -> "Labour-Only"
                ContractorMode.TURNKEY -> "Turnkey"
            }
        }
        
        /**
         * Parse display format string to ContractorMode enum
         */
        fun parseContractorMode(mode: String): ContractorMode {
            return when (mode) {
                "Labour-Only", "LABOUR_ONLY" -> ContractorMode.LABOUR_ONLY
                "Turnkey", "TURNKEY" -> ContractorMode.TURNKEY
                else -> ContractorMode.LABOUR_ONLY
            }
        }
    
        fun fromDepartmentDraft(draft: DepartmentDraft, phaseId: String = "", projectId: String = ""): Department {
            return try {
                // Filter out null, empty, or invalid lineItems
                val validLineItems = draft.lineItems.filterNotNull().filter { lineItem ->
                    lineItem.itemType.isNotBlank() &&
                    lineItem.item.isNotBlank() &&
                    lineItem.spec.isNotBlank() &&
                    lineItem.quantity > 0 &&
                    lineItem.unitPrice > 0
                }
                
                // Convert contractorMode to display format
                val contractorModeDisplay = draft.contractorMode.toDisplayFormat()
                
                Log.d("Department", "🔄 Converting DepartmentDraft to Department:")
                Log.d("Department", "  📝 Name: ${draft.departmentName}")
                Log.d("Department", "  🔧 ContractorMode enum: ${draft.contractorMode}, Display format: $contractorModeDisplay")
                Log.d("Department", "  📋 LineItems before filter: ${draft.lineItems.size}")
                Log.d("Department", "  ✅ Valid LineItems after filter: ${validLineItems.size}")
                
                draft.lineItems.forEachIndexed { index, item ->
                    val isValid = item != null && item.itemType.isNotBlank() && item.item.isNotBlank() && 
                                 item.spec.isNotBlank() && item.quantity > 0 && item.unitPrice > 0
                    Log.d("Department", "    [$index] ${if (isValid) "✅" else "❌ EMPTY"} itemType='${item?.itemType ?: ""}', item='${item?.item ?: ""}', spec='${item?.spec ?: ""}', qty=${item?.quantity ?: 0.0}, price=${item?.unitPrice ?: 0.0}")
                }
                
                Department(
                    name = draft.departmentName.ifEmpty { "Unnamed Department" },
                    contractorMode = contractorModeDisplay,
                    lineItems = validLineItems,
                    phaseId = phaseId,
                    projectId = projectId
                )
            } catch (e: Exception) {
                Log.e("Department", "❌ Error converting DepartmentDraft: ${e.message}", e)
                // Return a safe default department
                val contractorModeDisplay = draft.contractorMode.toDisplayFormat()
                Log.d("Department", "  🔧 Fallback - ContractorMode enum: ${draft.contractorMode}, Display format: $contractorModeDisplay")
                Department(
                    name = draft.departmentName.ifEmpty { "Unnamed Department" },
                    contractorMode = contractorModeDisplay,
                    lineItems = emptyList(),
                    phaseId = phaseId,
                    projectId = projectId
                )
            }
        }
        
        /**
         * Create a Department from just name and budget (for backward compatibility)
         * Used when departments are passed as Map<String, Double>
         */
        fun fromNameAndBudget(name: String, budget: Double, phaseId: String = "", projectId: String = ""): Department {
            return Department(
                name = name,
                contractorMode = "Labour-Only",
                lineItems = emptyList(),
                phaseId = phaseId,
                projectId = projectId
            )
        }
    }
}

