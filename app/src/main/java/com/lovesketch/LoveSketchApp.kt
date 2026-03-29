package com.lovesketch

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.google.firebase.auth.FirebaseAuth

class LoveSketchApp : Application() {

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        signInAnonymously()
    }

    /**
     * Анонимная авторизация в Firebase.
     * Без этого нельзя читать/писать в Realtime Database и Storage.
     * Пользователю ничего вводить не нужно — всё происходит автоматически.
     */
    private fun signInAnonymously() {
        val auth = FirebaseAuth.getInstance()
        if (auth.currentUser == null) {
            auth.signInAnonymously()
                .addOnSuccessListener {
                    Log.d("LoveSketch", "Signed in: ${it.user?.uid}")
                }
                .addOnFailureListener {
                    Log.e("LoveSketch", "Auth failed: ${it.message}")
                }
        } else {
            Log.d("LoveSketch", "Already signed in: ${auth.currentUser?.uid}")
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "lovesketch_drawings",
                "Рисунки от партнёра",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления о новых рисунках"
                enableVibration(true)
                enableLights(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }
}
