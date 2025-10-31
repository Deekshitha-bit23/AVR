package com.deeksha.avr.model

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Date

@IgnoreExtraProperties
data class Customer(
	@DocumentId var id: String? = null,
	var name: String = "",
	var email: String? = null,
	var createdAt: Date = Date()
)


