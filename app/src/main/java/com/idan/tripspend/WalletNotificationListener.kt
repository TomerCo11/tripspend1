package com.idan.tripspend

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class WalletNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (!pkg.contains("wallet", ignoreCase = true) && !pkg.contains("gms", ignoreCase = true)) {
            return
        }
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString().orEmpty()
        val combined = "$title $text".trim()
        if (combined.isBlank()) return

        val looksLikePayment = combined.contains("שילמת") ||
            combined.contains("חיוב") ||
            combined.contains("₪") ||
            combined.contains("$") ||
            combined.contains("₫") ||
            combined.contains("฿") ||
            combined.contains("paid", ignoreCase = true) ||
            combined.contains("charged", ignoreCase = true) ||
            combined.contains("wallet", ignoreCase = true)

        if (!looksLikePayment) return

        val prefs = getSharedPreferences("tripspend_native_store", MODE_PRIVATE)
        val lat = prefs.getFloat("last_lat", Float.NaN)
        val lng = prefs.getFloat("last_lng", Float.NaN)
        val latArg = if (lat.isNaN()) "null" else lat.toString()
        val lngArg = if (lng.isNaN()) "null" else lng.toString()

        val escapedText = combined
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", " ")

        val escapedTitle = title
            .replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\n", " ")

        val jsCall = "window.TripSpendNativeBridge && window.TripSpendNativeBridge.onNativeNotification('$escapedText', $latArg, $lngArg, '$escapedTitle', null, null, null);"

        MainActivity.activeInstance?.dispatchJs(jsCall) ?: run {
            val queue = prefs.getStringSet("pending_js_calls", mutableSetOf())?.toMutableSet() ?: mutableSetOf()
            queue.add(jsCall)
            prefs.edit().putStringSet("pending_js_calls", queue).apply()
        }
    }
}
