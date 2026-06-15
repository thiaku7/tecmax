package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class School(
    @DocumentId val id: String = "",
    val name: String = "",
    val logoUrl: String = "",
    val active: Boolean = true, // To enable SaaS activation/deactivation
    val createdAt: Long = System.currentTimeMillis(),
    val plan: String = "Básico", // "Básico", "Premium", "Enterprise"
    val expiryDate: Long = 0,
    val studentCount: Int = 0
)
