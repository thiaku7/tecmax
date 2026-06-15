package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class ClassResource(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val grade: String = "",
    val group: String = "",
    val title: String = "",
    val content: String = "", // URL link or text description
    val type: String = "Link", // "Link" | "Texto"
    val createdAt: Long = System.currentTimeMillis()
)
