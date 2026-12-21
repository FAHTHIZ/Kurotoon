package kurotoon.ui.util

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import eu.kanade.tachiyomi.util.system.activeNetworkState
import eu.kanade.tachiyomi.util.system.connectivityManager

/**
 * Calls [action] on the main thread each time the phone gets a working connection back after being
 * offline while this is on screen. Screens use it to quietly retry what failed for lack of a network.
 */
@Composable
fun OnBackOnline(action: () -> Unit) {
    val context = LocalContext.current
    val latest by rememberUpdatedState(action)
    DisposableEffect(context) {
        val main = Handler(Looper.getMainLooper())
        var offline = !context.activeNetworkState().isOnline
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                main.post {
                    if (online && offline) latest()
                    offline = !online
                }
            }

            override fun onLost(network: Network) {
                main.post { offline = true }
            }
        }
        val registered = runCatching { context.connectivityManager.registerDefaultNetworkCallback(callback) }.isSuccess
        onDispose {
            if (registered) runCatching { context.connectivityManager.unregisterNetworkCallback(callback) }
            main.removeCallbacksAndMessages(null)
        }
    }
}
