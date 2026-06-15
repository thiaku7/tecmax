package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

data class Notice(
    @DocumentId val id: String = "",
    val titulo: String = "",
    val contenido: String = "",
    val fecha: Long = System.currentTimeMillis(),
    val autor: String = "",
    val tipo: String = "Escuela", // "Escuela", "Clase", "Urgente", "Comunicado"
    val urgente: Boolean = false,
    val escuelaId: String = "",
    val imageUrl: String? = null,
    val autorRole: String = ""
)
