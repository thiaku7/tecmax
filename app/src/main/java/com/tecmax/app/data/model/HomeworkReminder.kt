package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class HomeworkReminder(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val grade: String = "",
    val group: String = "",
    val title: String = "",
    val subject: String = "",
    val description: String = "",
    val dueDate: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)
