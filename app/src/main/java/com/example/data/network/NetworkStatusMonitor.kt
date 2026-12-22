package com.example.data.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.NetworkStatus
import com.example.data.model.NetworkTransport

/**
 * Queries real active network capabilities using the already-declared
 * ACCESS_NETWORK_STATE permission. Distinguishes Ethernet (Android TV boxes),
 * Wi-Fi, Cellular, Other, and Offline states cleanly on API 24+.
 */
fun queryCurrentNetworkStatus(context: Context): NetworkStatus {
  val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    ?: return NetworkStatus(isConnected = false, transport = NetworkTransport.NONE)
  val activeNetwork = cm.activeNetwork ?: return NetworkStatus(isConnected = false, transport = NetworkTransport.NONE)
  val caps = cm.getNetworkCapabilities(activeNetwork)
    ?: return NetworkStatus(isConnected = false, transport = NetworkTransport.NONE)

  val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  val isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
  val isOnline = hasInternet && isValidated

  val transport = when {
    caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
    hasInternet -> NetworkTransport.OTHER
    else -> NetworkTransport.NONE
  }

  return NetworkStatus(
    isConnected = isOnline,
    transport = if (hasInternet) transport else NetworkTransport.NONE,
  )
}

@Composable
fun rememberNetworkStatus(): State<NetworkStatus> {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val state = remember { mutableStateOf(queryCurrentNetworkStatus(context)) }

  DisposableEffect(context, lifecycleOwner) {
    val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    fun update() {
      state.value = queryCurrentNetworkStatus(context)
    }

    val callback = object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) = update()
      override fun onLost(network: Network) = update()
      override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) = update()
      override fun onUnavailable() = update()
    }

    val registered = if (cm != null) {
      runCatching {
        val request = NetworkRequest.Builder()
          .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
          .build()
        cm.registerNetworkCallback(request, callback)
      }.isSuccess
    } else {
      false
    }

    val lifecycleObserver = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        update()
      }
    }
    lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

    onDispose {
      lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
      if (registered && cm != null) {
        runCatching { cm.unregisterNetworkCallback(callback) }
      }
    }
  }

  return state
}
