package com.tecmax.app.data.service

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await

object NotificationSender {
    private const val COLLECTION = "notification_requests"

    /**
     * Encola una solicitud de notificación push en Firestore dirigida a un token FCM específico.
     * Esto activa la notificación mediante Cloud Functions en el backend y a través del simulador local en los clientes activos.
     */
    suspend fun sendNotificationToToken(
        token: String,
        title: String,
        body: String,
        data: Map<String, String> = emptyMap()
    ): Result<Unit> {
        if (token.isBlank()) return Result.failure(Exception("Token vacío"))
        return try {
            val firestore = Firebase.firestore
            val docRef = firestore.collection(COLLECTION).document()
            val request = mapOf(
                "id" to docRef.id,
                "to" to token,
                "title" to title,
                "body" to body,
                "data" to data,
                "createdAt" to System.currentTimeMillis()
            )
            docRef.set(request).await()
            Log.d("NotificationSender", "Notificación encolada para token FCM: $token")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NotificationSender", "Error al encolar notificación para token", e)
            Result.failure(e)
        }
    }

    /**
     * Encola una solicitud de notificación push dirigida a un tema (topic) como "school_{schoolId}".
     */
    suspend fun sendNotificationToTopic(
        topic: String,
        title: String,
        body: String,
        data: Map<String, String> = emptyMap()
    ): Result<Unit> {
        if (topic.isBlank()) return Result.failure(Exception("Topic vacío"))
        return try {
            val firestore = Firebase.firestore
            val docRef = firestore.collection(COLLECTION).document()
            val request = mapOf(
                "id" to docRef.id,
                "topic" to topic,
                "title" to title,
                "body" to body,
                "data" to data,
                "createdAt" to System.currentTimeMillis()
            )
            docRef.set(request).await()
            Log.d("NotificationSender", "Notificación encolada para topic: $topic")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("NotificationSender", "Error al encolar notificación para topic: $topic", e)
            Result.failure(e)
        }
    }
}
