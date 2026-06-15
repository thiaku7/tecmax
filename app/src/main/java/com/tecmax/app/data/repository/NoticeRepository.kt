package com.tecmax.app.data.repository

import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.tecmax.app.data.model.Notice
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NoticeRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {
    fun getNotices(escuelaId: String): Flow<List<Notice>> = callbackFlow {
        val listener = firestore.collection("avisos")
            .whereEqualTo("escuelaId", escuelaId)
            .orderBy("fecha", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val notices = snapshot?.toObjects(Notice::class.java) ?: emptyList()
                trySend(notices)
            }
        awaitClose { listener.remove() }
    }

    suspend fun saveNotice(notice: Notice): Result<Unit> {
        return try {
            firestore.collection("avisos").add(notice).await()
            
            // Enviar notificación a todos los suscriptores del tema de la escuela (school_SCHOOL_ID)
            if (notice.escuelaId.isNotEmpty()) {
                com.tecmax.app.data.service.NotificationSender.sendNotificationToTopic(
                    topic = "school_${notice.escuelaId}",
                    title = "Nuevo Aviso: ${notice.titulo}",
                    body = notice.contenido,
                    data = mapOf(
                        "type" to "new_notice",
                        "schoolId" to notice.escuelaId
                    )
                )
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
