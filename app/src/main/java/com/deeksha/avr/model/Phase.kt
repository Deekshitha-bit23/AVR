package com.deeksha.avr.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.PropertyName

data class Phase(
	@PropertyName("id") val id: String = "",
	@PropertyName("phaseName") val phaseName: String = "",
	@PropertyName("phaseNumber") val phaseNumber: Int = 0,
	@PropertyName("startDate") val startDate: String? = null, // Format: dd/MM/yyyy
	@PropertyName("endDate") val endDate: String? = null, // Format: dd/MM/yyyy
	@PropertyName("departments") val departments: Map<String, Double> = emptyMap(),
	@PropertyName("categories") val categories: List<String> = emptyList(),
	@PropertyName("isEnabled") val isEnabled: Boolean = true,
	@PropertyName("isanonymous") val isanonymous: Map<String, Boolean> = emptyMap(), // Track deleted departments: departmentName -> true
	@PropertyName("createdAt") val createdAt: Timestamp = Timestamp.now(),
	@PropertyName("updatedAt") val updatedAt: Timestamp = Timestamp.now()
)


