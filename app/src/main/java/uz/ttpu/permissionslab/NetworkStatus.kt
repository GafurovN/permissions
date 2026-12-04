package uz.ttpu.permissionslab

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun NetworkStatus() {
    val context = LocalContext.current
    val connectivity = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var online by remember(connectivity) {
        mutableStateOf(connectivity.getNetworkCapabilities(connectivity.activeNetwork).isOnline())
    }
    DisposableEffect(connectivity) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                online = capabilities.isOnline()
            }

            override fun onLost(network: Network) {
                online = false
            }
        }
        connectivity.registerDefaultNetworkCallback(callback)
        onDispose { connectivity.unregisterNetworkCallback(callback) }
    }

    Text(if (online) "Online" else "Offline", style = MaterialTheme.typography.titleLarge)

    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    Button(
        enabled = !checking,
        onClick = {
            checking = true
            scope.launch {
                try {
                    result = withContext(Dispatchers.IO) { checkInternet() }
                } finally {
                    checking = false
                }
            }
        }
    ) {
        Text(if (checking) "Checking…" else "Test internet access")
    }
    result?.let { Text(it) }
}

private fun NetworkCapabilities?.isOnline() =
    this?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true

private fun checkInternet(): String = try {
    val connection = URL("https://example.com/").openConnection() as HttpsURLConnection
    try {
        connection.requestMethod = "HEAD"
        connection.connectTimeout = 5_000
        connection.readTimeout = 5_000
        "Internet request returned HTTP ${connection.responseCode}."
    } finally {
        connection.disconnect()
    }
} catch (_: SecurityException) {
    "SecurityException: Android blocked the internet request."
} catch (error: IOException) {
    "Internet request failed: ${error.localizedMessage ?: "I/O error"}"
}
