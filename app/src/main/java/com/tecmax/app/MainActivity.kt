package com.tecmax.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.rememberNavController
import com.google.firebase.messaging.FirebaseMessaging
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.service.NotificationHelper
import com.tecmax.app.ui.navigation.TecmaxNavGraph
import com.tecmax.app.ui.theme.TecmaxTheme

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Log.d("MainActivity", "Permiso de notificaciones concedido")
        } else {
            Log.d("MainActivity", "Permiso de notificaciones denegado")
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                Log.d("MainActivity", "Permiso de notificaciones ya concedido anteriormente")
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Crear canal de notificaciones
        NotificationHelper.createNotificationChannel(this)

        // Solicitar permisos en Android 13+
        askNotificationPermission()

        // Obtener el token de FCM actual y guardarlo en SharedPreferences
        FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
            if (task.isSuccessful) {
                val token = task.result
                Log.d("MainActivity", "Token FCM obtenido al iniciar: $token")
                val prefs = getSharedPreferences("tecmax_anonymous_prefs", MODE_PRIVATE)
                prefs.edit().putString("device_fcm_token", token).apply()
            } else {
                Log.w("MainActivity", "Error al obtener token FCM al iniciar", task.exception)
            }
        }

        enableEdgeToEdge()
        setContent {
            TecmaxTheme {
                val navController = rememberNavController()
                val authRepository = remember { AuthRepository() }
                
                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    TecmaxNavGraph(
                        navController = navController,
                        authRepository = authRepository,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
