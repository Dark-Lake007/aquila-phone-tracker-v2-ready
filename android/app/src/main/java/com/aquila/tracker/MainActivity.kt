package com.aquila.tracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : ComponentActivity() {
    private val requestCode = 10

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val status = TextView(this).apply {
            text = "Location sharing is OFF"
            textSize = 18f
            setPadding(24, 24, 24, 24)
        }

        val deviceId = EditText(this).apply {
            hint = "Device ID"
            setText("my-phone")
        }

        val serverUrl = EditText(this).apply {
            hint = "Server URL, e.g. https://example.com"
            setText("http://10.0.2.2:8000")
        }

        val token = EditText(this).apply {
            hint = "Device token"
        }

        val start = Button(this).apply {
            text = "Start sharing location"
            setOnClickListener {
                if (!hasLocationPermission()) {
                    ActivityCompat.requestPermissions(
                        this@MainActivity,
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ),
                        requestCode
                    )
                    return@setOnClickListener
                }
                val intent = Intent(this@MainActivity, LocationService::class.java).apply {
                    putExtra("device_id", deviceId.text.toString())
                    putExtra("server_url", serverUrl.text.toString().trimEnd('/'))
                    putExtra("token", token.text.toString())
                }
                ContextCompat.startForegroundService(this@MainActivity, intent)
                status.text = "Location sharing is ON"
            }
        }

        val stop = Button(this).apply {
            text = "Stop sharing location"
            setOnClickListener {
                stopService(Intent(this@MainActivity, LocationService::class.java))
                status.text = "Location sharing is OFF"
            }
        }

        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                addView(status)
                addView(deviceId)
                addView(serverUrl)
                addView(token)
                addView(start)
                addView(stop)
            }
        )
    }

    private fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
}
