package com.tecmax.app.data.repository

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestore
import com.tecmax.app.data.model.Complaint
import com.tecmax.app.data.model.ComplaintResponse
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Repositorio de denuncias anónimas escolares.
 *
 * ## Mecánica de anonimato
 * Cada alumno tiene un "anonymousToken" — un UUID aleatorio generado la primera vez
 * y persistido en SharedPreferences. Este token NUNCA es vinculado al UID de Firebase;
 * solo se usa para filtrar las denuncias propias del alumno.
 *
 * El directivo puede ver todas las denuncias de su escuela, pero únicamente accede
 * a [category], [title], [description] y [status]. El [anonymousToken] es opaco para él.
 *
 * ## Estructura Firestore
 * ```
 * /complaints/{complaintId}
 *   - schoolId, anonymousToken, category, title, description, status, createdAt, updatedAt
 *
 * /complaints/{complaintId}/responses/{responseId}
 *   - complaintId, responseText, responderName, responderId, respondedAt
 * ```
 */
class ComplaintRepository(
    private val firestore: FirebaseFirestore = Firebase.firestore
) {

    companion object {
        private const val COLLECTION = "complaints"
        private const val RESPONSES  = "responses"
        private const val PREFS_NAME = "tecmax_anonymous_prefs"
        private const val KEY_TOKEN  = "anonymous_complaint_token"

        /**
         * Devuelve (o crea la primera vez) el token anónimo local del dispositivo.
         * Este token se guarda en SharedPreferences y NUNCA sale del dispositivo
         * salvo como campo opaco de la denuncia.
         */
        fun getOrCreateAnonymousToken(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_TOKEN, null) ?: run {
                val newToken = UUID.randomUUID().toString()
                prefs.edit().putString(KEY_TOKEN, newToken).apply()
                newToken
            }
        }
    }

    // ─── ALUMNO ────────────────────────────────────────────────────────────────

    /**
     * Envía una nueva denuncia anónima.
     * El [anonymousToken] identifica al dispositivo, no al usuario de Firebase.
     */
    suspend fun submitComplaint(complaint: Complaint): Result<String> {
        return try {
            val docRef = firestore.collection(COLLECTION).document()
            val withId = complaint.copy(id = docRef.id)
            docRef.set(withId).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Devuelve las denuncias propias del alumno usando su [anonymousToken] local.
     * En tiempo real mediante Flow.
     */
    fun getMyComplaints(anonymousToken: String, schoolId: String): Flow<List<Complaint>> =
        callbackFlow {
            val listener = firestore.collection(COLLECTION)
                .whereEqualTo("anonymousToken", anonymousToken)
                .whereEqualTo("schoolId", schoolId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val complaints = snapshot?.toObjects(Complaint::class.java) ?: emptyList()
                    trySend(complaints)
                }
            awaitClose { listener.remove() }
        }

    /**
     * Escucha las respuestas de una denuncia específica en tiempo real.
     */
    fun getResponsesForComplaint(complaintId: String): Flow<List<ComplaintResponse>> =
        callbackFlow {
            val listener = firestore.collection(COLLECTION)
                .document(complaintId)
                .collection(RESPONSES)
                .orderBy("respondedAt", Query.Direction.ASCENDING)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) return@addSnapshotListener
                    val responses = snapshot?.toObjects(ComplaintResponse::class.java) ?: emptyList()
                    trySend(responses)
                }
            awaitClose { listener.remove() }
        }

    // ─── DIRECTIVO ─────────────────────────────────────────────────────────────

    /**
     * Devuelve TODAS las denuncias de una escuela (para directivos).
     * El directivo no recibe datos que identifiquen al alumno.
     * Soporta filtros opcionales por [category] y [status].
     */
    fun getAllComplaintsForSchool(
        schoolId: String,
        category: String? = null,
        status: String? = null
    ): Flow<List<Complaint>> = callbackFlow {
        var query: Query = firestore.collection(COLLECTION)
            .whereEqualTo("schoolId", schoolId)

        if (category != null) query = query.whereEqualTo("category", category)
        if (status != null)   query = query.whereEqualTo("status", status)

        query = query.orderBy("createdAt", Query.Direction.DESCENDING)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) return@addSnapshotListener
            val complaints = snapshot?.toObjects(Complaint::class.java) ?: emptyList()
            trySend(complaints)
        }
        awaitClose { listener.remove() }
    }

    /**
     * Directivo actualiza el estado de una denuncia
     * ("pendiente" → "en_revision" → "resuelto").
     */
    suspend fun updateComplaintStatus(complaintId: String, newStatus: String): Result<Unit> {
        return try {
            firestore.collection(COLLECTION).document(complaintId).update(
                mapOf(
                    "status"    to newStatus,
                    "updatedAt" to System.currentTimeMillis()
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Directivo agrega una respuesta anónima a una denuncia.
     * La respuesta sí lleva nombre del directivo (el alumno sabrá QUIÉN respondió),
     * pero el directivo NO conoce la identidad del alumno.
     */
    suspend fun addResponse(
        complaintId: String,
        response: ComplaintResponse
    ): Result<Unit> {
        return try {
            val responsesRef = firestore
                .collection(COLLECTION)
                .document(complaintId)
                .collection(RESPONSES)

            val docRef = responsesRef.document()
            val withId = response.copy(id = docRef.id, complaintId = complaintId)
            docRef.set(withId).await()

            // Al responder, cambiar el estado automáticamente a "en_revision" si estaba "pendiente"
            val complaintDoc = firestore.collection(COLLECTION).document(complaintId).get().await()
            val currentStatus = complaintDoc.getString("status")
            if (currentStatus == "pendiente") {
                firestore.collection(COLLECTION).document(complaintId).update(
                    mapOf(
                        "status"    to "en_revision",
                        "updatedAt" to System.currentTimeMillis()
                    )
                ).await()
            }

            // Enviar notificación al alumno si tiene un token de FCM registrado en su denuncia
            val fcmToken = complaintDoc.getString("fcmToken")
            if (!fcmToken.isNullOrEmpty()) {
                val title = complaintDoc.getString("title") ?: "denuncia"
                com.tecmax.app.data.service.NotificationSender.sendNotificationToToken(
                    token = fcmToken,
                    title = "Respuesta a tu denuncia",
                    body = "Tu denuncia sobre '$title' recibió una respuesta de: ${response.responderName}.",
                    data = mapOf(
                        "type" to "complaint_response",
                        "complaintId" to complaintId
                    )
                )
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
