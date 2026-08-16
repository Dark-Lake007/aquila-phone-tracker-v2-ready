package com.aquila.tracker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import kotlinx.coroutines.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.Instant

class LocationService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var fused: FusedLocationProviderClient
    private val client = OkHttpClient()

    override fun onCreate() {
        super.onCreate()
        createChannel()
        fused = LocationServices.getFusedLocationProviderClient(this)
        startForeground(7, notification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val deviceId = intent?.getStringExtra("device_id") ?: return START_NOT_STICKY
        val serverUrl = intent.getStringExtra("server_url") ?: return START_NOT_STICKY
        val token = intent.getStringExtra("token") ?: return START_NOT_STICKY

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 10_000L
        ).setMinUpdateIntervalMillis(5_000L).build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach { loc ->
                    scope.launch { send(deviceId, serverUrl, token, loc.latitude, loc.longitude, loc.accuracy) }
                }
            }
        }

        try {
            fused.requestLocationUpdates(request, callback, mainLooper)
        } catch (_: SecurityException) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun send(id: String, url: String, token: String, lat: Double, lon: Double, accuracy: Float) {
        val json = """{"device_id":"${id.replace("\"","")}",
            "latitude":$lat,"longitude":$lon,"accuracy_m":$accuracy,
            "timestamp":"${Instant.now()}"}""".replace("\n","")
        val body = json.toRequestBody("application/json".toMediaType())
        val request = Request.Builder()
            .url("$url/api/v1/location")
            .addHeader("Authorization", "Bearer $token")
            .post(body)
            .build()
        client.newCall(request).execute().use { }
    }

    private fun createChannel() {
        val channel = NotificationChannel(
            "location", "Location sharing", NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun notification(): Notification =
        NotificationCompat.Builder(this, "location")
            .setContentTitle("Aquila location sharing")
            .setContentText("Your location is currently being shared.")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

    override fun onDestroy() {
        scope.cancel()
        fused.removeLocationUpdates(object : LocationCallback() {})
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
