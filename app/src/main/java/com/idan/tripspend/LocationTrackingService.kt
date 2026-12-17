package com.idan.tripspend

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder

class LocationTrackingService : Service(), LocationListener {

    private var locationManager: LocationManager? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notif = Notification.Builder(this, "tripspend_loc_channel")
            .setContentTitle("TripSpend • מעקב מיקום פעיל")
            .setContentText("שומר קו אדום ומיקום ל-Google Wallet גם ברקע")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .build()
        startForeground(101, notif)

        locationManager = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        try {
            locationManager?.requestLocationUpdates(LocationManager.GPS_PROVIDER, 5000L, 8f, this)
            locationManager?.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 8000L, 12f, this)
        } catch (_: SecurityException) {
        }
    }

    override fun onLocationChanged(location: Location) {
        val prefs = getSharedPreferences("tripspend_native_store", MODE_PRIVATE)
        prefs.edit()
            .putFloat("last_lat", location.latitude.toFloat())
            .putFloat("last_lng", location.longitude.toFloat())
            .apply()

        val jsCall = "window.TripSpendNativeBridge && window.TripSpendNativeBridge.onNativeLocationSample(${location.latitude}, ${location.longitude}, ${location.accuracy}, ${location.speed}, ${location.time});"
        MainActivity.activeInstance?.dispatchJs(jsCall) ?: run {
            val queue = prefs.getStringSet("pending_js_calls", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
            queue.add(jsCall)
            prefs.edit().putStringSet("pending_js_calls", queue).apply()
        }
    }

    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
    override fun onProviderEnabled(provider: String) {}
    override fun onProviderDisabled(provider: String) {}
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        locationManager?.removeUpdates(this)
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "tripspend_loc_channel",
                "מעקב מיקום TripSpend",
                NotificationManager.IMPORTANCE_LOW
            )
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }
}
