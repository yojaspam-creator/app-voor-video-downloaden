package nl.fidyo.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import nl.fidyo.app.core.FidyoError

class NetworkMonitor(context: Context) {
    private val manager = context.getSystemService(ConnectivityManager::class.java)

    private val capabilities: NetworkCapabilities?
        get() = manager.activeNetwork?.let(manager::getNetworkCapabilities)

    val isOnline: Boolean
        get() = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

    /** Null als downloaden mag. */
    fun problem(allowMobileData: Boolean): FidyoError? = when {
        !isOnline -> FidyoError.NO_INTERNET
        !allowMobileData && capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true ->
            FidyoError.MOBILE_DATA_OFF
        else -> null
    }
}
