package com.example.data.engine

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.data.model.NetworkPreference

enum class NetworkCheckResult {
    OK,
    OFFLINE,
    WIFI_ONLY_BLOCKED
}

object NetworkChecker {

    fun check(context: Context, preference: NetworkPreference): NetworkCheckResult {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkCheckResult.OFFLINE
            val activeNetwork = cm.activeNetwork ?: return NetworkCheckResult.OFFLINE
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return NetworkCheckResult.OFFLINE
            val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            if (!hasInternet && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
                return NetworkCheckResult.OFFLINE
            }
            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            if (preference == NetworkPreference.WIFI_ONLY && !isWifi) {
                NetworkCheckResult.WIFI_ONLY_BLOCKED
            } else {
                NetworkCheckResult.OK
            }
        } catch (_: Exception) {
            NetworkCheckResult.OK
        }
    }
}
