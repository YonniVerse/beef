package mg.beef.app.feature.addplace.data

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.location.LocationManagerCompat
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.suspendCancellableCoroutine
import mg.beef.app.feature.addplace.domain.Fix
import mg.beef.app.feature.addplace.domain.Locator
import mg.beef.app.feature.place.domain.GeoPoint

val LocationPermissions = arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

fun Context.canLocate(): Boolean =
    LocationPermissions.any { ContextCompat.checkSelfPermission(this, it) == PERMISSION_GRANTED }

/** Position donnée par Android, sans les services Google. Elle n'est ni gardée ni écrite dans les journaux. */
class GpsLocator(private val context: Context) : Locator {
    override suspend fun locate(): Fix? {
        val manager = context.getSystemService<LocationManager>()
        val provider = manager?.bestProvider()
        return if (provider == null || !context.canLocate()) null else manager.currentFix(provider)
    }

    // Une position approximative suffit au réseau, mais le GPS seul exige la permission précise.
    private fun LocationManager.bestProvider(): String? {
        val isPrecise = ContextCompat.checkSelfPermission(context, ACCESS_FINE_LOCATION) == PERMISSION_GRANTED
        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            if (isPrecise) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
        }.firstOrNull { it in allProviders && isProviderEnabled(it) }
    }

    @Suppress("MissingPermission") // Vérifiée juste avant par canLocate().
    private suspend fun LocationManager.currentFix(provider: String): Fix? = suspendCancellableCoroutine { waiting ->
        val signal = CancellationSignal()
        waiting.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(this, provider, signal, ContextCompat.getMainExecutor(context)) {
            if (waiting.isActive) waiting.resume(it?.toFix())
        }
    }

    private fun Location.toFix() = Fix(GeoPoint(longitude, latitude), accuracy.roundToInt())
}
