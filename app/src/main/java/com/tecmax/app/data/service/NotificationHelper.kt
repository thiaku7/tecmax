package com.tecmax.app.data.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.tecmax.app.MainActivity
import kotlin.random.Random

object NotificationHelper {
    private const val CHANNEL_ID = "tecmax_notifications"
    private const val CHANNEL_NAME = "Notificaciones TecMax"
    private const val CHANNEL_DESC = "Notificaciones sobre denuncias y avisos"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
                enableLights(true)
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showNotification(context: Context, title: String, message: String, data: Map<String, String> = emptyMap()) {
        createNotificationChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            data.forEach { (key, value) ->
                putExtra(key, value)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            Random.nextInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Intentamos usar el icono de la app si está disponible, sino un icono por defecto
        val iconRes = if (context.applicationInfo.icon != 0) {
            context.applicationInfo.icon
        } else {
            android.R.drawable.ic_dialog_info
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(iconRes)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(Random.nextInt(), builder.build())
    }

    private var registrationListener: com.google.firebase.firestore.ListenerRegistration? = null
    private val simulatorStartTime = System.currentTimeMillis()

    fun startListeningForSimulatedNotifications(context: Context, deviceFcmToken: String?, userSchoolId: String?) {
        // Cancelar listener previo si existía
        registrationListener?.remove()

        if (deviceFcmToken.isNullOrEmpty() && userSchoolId.isNullOrEmpty()) return

        val firestore = com.google.firebase.firestore.FirebaseFirestore.getInstance()

        // Escuchamos notificaciones encoladas a partir del tiempo de inicio del simulador
        registrationListener = firestore.collection("notification_requests")
            .whereGreaterThan("createdAt", simulatorStartTime)
            .addSnapshotListener { snapshots, error ->
                if (error != null) {
                    android.util.Log.e("NotificationHelper", "Error en listener del simulador de notificaciones", error)
                    return@addSnapshotListener
                }

                snapshots?.documentChanges?.forEach { change ->
                    if (change.type == com.google.firebase.firestore.DocumentChange.Type.ADDED) {
                        val doc = change.document
                        val toToken = doc.getString("to")
                        val toTopic = doc.getString("topic")
                        val title = doc.getString("title") ?: "TecMax"
                        val body = doc.getString("body") ?: ""

                        @Suppress("UNCHECKED_CAST")
                        val data = (doc.get("data") as? Map<String, String>) ?: emptyMap()

                        // Comprobar si la notificación está dirigida a este dispositivo
                        val isForMeToken = !toToken.isNullOrEmpty() && toToken == deviceFcmToken
                        val isForMeTopic = !toTopic.isNullOrEmpty() && !userSchoolId.isNullOrEmpty() && toTopic == "school_$userSchoolId"

                        if (isForMeToken || isForMeTopic) {
                            android.util.Log.d("NotificationHelper", "Simulación: Recibida notificación local para el dispositivo. Título: $title")
                            showNotification(context, title, body, data)
                        }
                    }
                }
            }
    }

    fun stopListeningForSimulatedNotifications() {
        registrationListener?.remove()
        registrationListener = null
    }
}
