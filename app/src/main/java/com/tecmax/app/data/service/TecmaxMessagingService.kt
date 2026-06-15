package com.tecmax.app.data.service

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class TecmaxMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d("TecmaxMessagingService", "onNewToken: $token")
        
        // Si hay un usuario logueado actualmente, actualizamos su token FCM en Firestore
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            FirebaseFirestore.getInstance()
                .collection("users")
                .document(currentUser.uid)
                .update("fcmToken", token)
                .addOnSuccessListener {
                    Log.d("TecmaxMessagingService", "Token FCM actualizado en Firestore para el usuario: ${currentUser.uid}")
                }
                .addOnFailureListener { e ->
                    Log.e("TecmaxMessagingService", "Error al actualizar token FCM en Firestore", e)
                }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        Log.d("TecmaxMessagingService", "onMessageReceived de: ${remoteMessage.from}")

        // Extraer título y cuerpo de la notificación
        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "TecMax"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: "Nueva notificación recibida"
        val data = remoteMessage.data

        Log.d("TecmaxMessagingService", "Mostrando notificación. Título: $title, Mensaje: $body, Data: $data")
        
        // Mostrar la notificación usando nuestro helper
        NotificationHelper.showNotification(applicationContext, title, body, data)
    }
}
