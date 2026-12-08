package com.batterytwin.collectors

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class NetType { WIFI, CELLULAR, OTHER, NONE }

class NetworkMonitor(ctx: Context) {
    private val cm = ctx.getSystemService(ConnectivityManager::class.java)

    val state: Flow<NetType> = callbackFlow {
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(n: Network, c: NetworkCapabilities) {
                trySend(when {
                    !c.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetType.NONE
                    c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetType.WIFI
                    c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetType.CELLULAR
                    else -> NetType.OTHER
                })
            }
            override fun onLost(n: Network) {
                trySend(NetType.NONE)
            }
        }
        cm.registerDefaultNetworkCallback(cb)
        trySend(current())
        awaitClose { cm.unregisterNetworkCallback(cb) }
    }.distinctUntilChanged()

    fun current(): NetType {
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return NetType.NONE
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetType.CELLULAR
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> NetType.OTHER
            else -> NetType.NONE
        }
    }
}
