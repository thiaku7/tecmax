package com.tecmax.app.data.model

import com.google.firebase.firestore.DocumentId

/**
 * Respuesta de un directivo a una denuncia anónima.
 *
 * El directivo SÍ es identificado en su respuesta (su nombre se muestra al alumno),
 * pero el alumno que envió la denuncia permanece anónimo para el directivo.
 *
 * Se almacena como subcolección en:
 * /complaints/{complaintId}/responses/{responseId}
 */
data class ComplaintResponse(
    @DocumentId val id: String = "",
    val complaintId: String = "",
    val responseText: String = "",
    val responderName: String = "",   // Nombre del directivo que respondió
    val responderId: String = "",     // UID del directivo (NO del alumno denunciante)
    val respondedAt: Long = System.currentTimeMillis()
)
