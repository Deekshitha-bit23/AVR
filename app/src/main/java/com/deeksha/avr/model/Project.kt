package com.deeksha.avr.model

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.DocumentId
import com.google.firebase.Timestamp

// ProjectStatus enum matching iOS
enum class ProjectStatus(val value: String) {
    DRAFT("DRAFT"),
    ACTIVE("ACTIVE"),
    INACTIVE("INACTIVE"),
    COMPLETED("COMPLETED"),
    HANDOVER("HANDOVER"),
    SUSPENDED("SUSPENDED"),
    LOCKED("LOCKED");
    
    companion object {
        fun fromString(value: String): ProjectStatus {
            return values().find { it.value == value } ?: INACTIVE
        }
    }
}

data class Project(
    @DocumentId @PropertyName("id") val id: String? = null,
    @PropertyName("name") val name: String = "",
    @PropertyName("description") val description: String = "",
    @PropertyName("client") val client: String = "",
    @PropertyName("location") val location: String = "",
    @PropertyName("currency") val currency: String = "",
    @PropertyName("budget") val budget: Double = 0.0,
    @PropertyName("status") val status: String = "INACTIVE",
    @PropertyName("startDate") val startDate: String? = null, // Format: "dd/MM/yyyy" - Planned Start Date
    @PropertyName("endDate") val endDate: String? = null, // Format: "dd/MM/yyyy"
    @PropertyName("handoverDate") val handoverDate: String? = null, // Format: "dd/MM/yyyy"
    @PropertyName("maintenanceDate") val maintenanceDate: String? = null, // Format: "dd/MM/yyyy"
    @PropertyName("teamMembers") val teamMembers: List<String> = emptyList(),
    @PropertyName("managerIds") val managerIds: List<String> = emptyList(), // Project approvers/managers
    @PropertyName("tempApproverID") val tempApproverID: String? = null,
    @PropertyName("Allow_Template_Overrides") val Allow_Template_Overrides: Boolean? = null,
    @PropertyName("createdAt") val createdAt: Timestamp = Timestamp.now(),
    @PropertyName("updatedAt") val updatedAt: Timestamp = Timestamp.now(),
    
    // Legacy fields for backward compatibility (will be removed in future)
    @PropertyName("spent") val spent: Double? = null,
    @PropertyName("managerId") val managerId: String? = null,
    @PropertyName("approverIds") val approverIds: List<String>? = null,
    @PropertyName("productionHeadIds") val productionHeadIds: List<String>? = null,
    @PropertyName("code") val code: String? = null,
    @PropertyName("departmentBudgets") val departmentBudgets: Map<String, Double>? = null,
    @PropertyName("categories") val categories: List<String>? = null,
    @PropertyName("temporaryApproverPhone") val temporaryApproverPhone: String? = null,
    @PropertyName("rejectionReason") val rejectionReason: String? = null,
    @PropertyName("rejectedBy") val rejectedBy: String? = null, // Document ID of user who rejected the project
    
    // Project Suspension fields
    @PropertyName("isSuspended") val isSuspended: Boolean? = null,
    @PropertyName("suspensionDate") val suspensionDate: String? = null, // Format: "dd/MM/yyyy"
    @PropertyName("suspensionReason") val suspensionReason: String? = null
) {
    // Computed properties matching iOS
    val statusType: ProjectStatus
        get() = ProjectStatus.fromString(status)
    
    val budgetFormatted: String
        get() {
            val formatter = java.text.NumberFormat.getCurrencyInstance(java.util.Locale("en", "IN"))
            return formatter.format(budget) ?: "₹0.00"
        }
    
    val dateRangeFormatted: String
        get() {
            val inputFormatter = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
            val outputFormatter = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
            
            return when {
                startDate != null && endDate != null -> {
                    val start = inputFormatter.parse(startDate)
                    val end = inputFormatter.parse(endDate)
                    if (start != null && end != null) {
                        "${outputFormatter.format(start)} - ${outputFormatter.format(end)}"
                    } else {
                        "Invalid Dates"
                    }
                }
                startDate != null -> {
                    val start = inputFormatter.parse(startDate)
                    if (start != null) {
                        "From ${outputFormatter.format(start)}"
                    } else {
                        "Invalid Date"
                    }
                }
                endDate != null -> {
                    val end = inputFormatter.parse(endDate)
                    if (end != null) {
                        "Until ${outputFormatter.format(end)}"
                    } else {
                        "Invalid Date"
                    }
                }
                else -> "No timeline set"
            }
        }
    
    val lastUpdatedDate: java.util.Date
        get() = updatedAt.toDate() // updatedAt is non-null Timestamp
}

data class DepartmentBudget(
    val departmentName: String = "",
    val allocatedBudget: Double = 0.0
) 

// Contractor Mode enum
enum class ContractorMode {
    LABOUR_ONLY,
    TURNKEY
}

// Line Item data model
data class LineItem(
    @PropertyName("itemType") val itemType: String = "",
    @PropertyName("item") val item: String = "",
    @PropertyName("spec") val spec: String = "",
    @PropertyName("quantity") val quantity: Double = 0.0,
    @PropertyName("unitPrice") val unitPrice: Double = 0.0,
    @PropertyName("uom") val uom: String = ""
) {
    val total: Double
        get() = quantity * unitPrice
}

// Department with contractor mode and line items (UI only, not saved to backend)
data class DepartmentDraft(
    val departmentName: String = "",
    val contractorMode: ContractorMode = ContractorMode.LABOUR_ONLY,
    val lineItems: MutableList<LineItem> = mutableListOf()
) {
    val totalBudget: Double
        get() = lineItems.sumOf { it.total }
}

// Draft model for building phases in the UI before saving
data class PhaseDraft(
    var phaseName: String = "",
    var start: java.util.Date? = null,
    var end: java.util.Date? = null,
    var departments: MutableList<DepartmentDraft> = mutableListOf(), // Changed from DepartmentBudget to DepartmentDraft
    var categories: MutableList<String> = mutableListOf()
) 