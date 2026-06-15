package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class Subject(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val nombre: String = "",
    val maestro: String = "",
    val horario: String = "",
    val color: String = "#0A1628", // Hex color string
    val grado: String = "",
    val grupo: String = "",
    val calificacion: Double? = null
)

data class Topic(
    @DocumentId val id: String = "",
    val nombre: String = "",
    val fecha: Long = System.currentTimeMillis(),
    val descripcion: String = "",
    val agregadoPor: String = "",
    val esProximo: Boolean = false
)
