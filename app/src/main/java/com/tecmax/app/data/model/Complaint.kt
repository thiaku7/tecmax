package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

/**
 * Modelo de denuncia anónima escolar.
 *
 * Principio de anonimato:
 * - El campo [anonymousToken] es un UUID generado y almacenado LOCALMENTE en el dispositivo.
 * - Nunca se vincula al UID de Firebase ni a datos identificatorios del alumno.
 * - El directivo solo puede ver [schoolId], [category], [title], [description],
 *   [status] y las respuestas. No puede saber quién la envió.
 * - El alumno recupera SUS denuncias filtrando por el token guardado en su dispositivo.
 */
data class Complaint(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val anonymousToken: String = "",   // UUID local del dispositivo del alumno
    val category: String = ComplaintCategory.GENERAL, // "urgente" | "importante" | "general"
    val title: String = "",
    val description: String = "",
    val status: String = ComplaintStatus.PENDING,     // "pendiente" | "en_revision" | "resuelto"
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val fcmToken: String? = null
)

object ComplaintCategory {
    const val URGENT    = "urgente"
    const val IMPORTANT = "importante"
    const val GENERAL   = "general"

    fun label(category: String) = when (category) {
        URGENT    -> "🔴 Urgente"
        IMPORTANT -> "🟡 Importante"
        else      -> "🟢 General"
    }

    fun shortLabel(category: String) = when (category) {
        URGENT    -> "Urgente"
        IMPORTANT -> "Importante"
        else      -> "General"
    }
}

object ComplaintStatus {
    const val PENDING    = "pendiente"
    const val IN_REVIEW  = "en_revision"
    const val RESOLVED   = "resuelto"

    fun label(status: String) = when (status) {
        PENDING   -> "Recibido"
        IN_REVIEW -> "En revisión"
        RESOLVED  -> "Resuelto"
        else      -> "Desconocido"
    }
}
