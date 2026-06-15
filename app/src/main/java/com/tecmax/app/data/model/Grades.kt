package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class GradeRecord(
    @DocumentId val id: String = "", // subjectId
    val subjectName: String = "",
    val partials: Map<String, Double> = emptyMap(), // "1": 9.0, "2": 8.5
    val finalGrade: Double? = null
)
