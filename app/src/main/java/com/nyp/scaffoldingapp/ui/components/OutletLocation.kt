package com.nyp.scaffoldingapp.ui.components

import com.nyp.scaffoldingapp.R
import androidx.compose.ui.res.painterResource
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import android.os.CancellationSignal
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nyp.scaffoldingapp.data.UserCoordinates
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import kotlinx.coroutines.delay

// RETRIEVE PLAYER LOCATION
@Composable
fun OutletLocation(coordinates: UserCoordinates?, onLocationChanged: (UserCoordinates?) -> Unit) {

    val context = LocalContext.current // access android system services (localcontext does that)
    var message by remember { mutableStateOf("") } // message displayed to user
    var loading by remember { mutableStateOf(false) } // whether location retrieval is in progress
    var asked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) } // whether permission has already been requested
    var request by remember { mutableStateOf<CancellationSignal?>(null) } // reference used to cancel the location request (cancellationsignal can cancel ongoing android operation)
    val currentCallback by rememberUpdatedState(onLocationChanged) // keeps the latest callback accessible

    // check if user grant permission for location
    fun allowed(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    fun locate() {
        val precise = allowed(Manifest.permission.ACCESS_FINE_LOCATION) // PRECISE LOCATION
        if (!precise && !allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) { // APPROXIMATE LOCAITON
            currentCallback(null)
            message = "Location not allowed. Search for an outlet manually or enable permission in Settings."
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager // get location manager
        if (!manager.isLocationEnabled) {
            currentCallback(null)
            message = "Location is switched off. You can still choose an outlet manually."
            return
        }

        // cancel request aand just create new one and updatet the ui to show that its loading
        request?.cancel()
        val signal = CancellationSignal()
        request = signal
        loading = true
        message = "Finding your location"

        // android limits the location accuracy based on the permission given
        // try all available providers instead of waiting for only gps (because google map works but not mine???)
        // they got 3 different providers
        // fused = combine avaliable location sources
        // network = use wifi and mobile network
        // gps = use satellite
        val providers = listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
            .filter { provider ->
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) // exception (unaavaliable)
            }

        // when got location (success) (also i can have functions inside functions in kotlin for some reason)
        fun finish(location: Location, cached: Boolean) {
            // stop remaining request, and create user coordinates object and give to viewmodel
            if (signal.isCanceled) return
            signal.cancel()
            request = null
            loading = false
            currentCallback(UserCoordinates(location.latitude, location.longitude, !precise))
            message = if (cached) "Distances use a recent saved location." else "Distances are estimates from your current location."
        }

        // reuse a recent location if android already has one
        val recent = (providers + LocationManager.PASSIVE_PROVIDER).distinct().mapNotNull { provider -> // distinct = remove duplicate providers
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.filter { location -> // filter because location older than 2 mins are just straight up wrong
            val age = SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos
            age >= 0 && age <= 120_000_000_000L // in nanoseconds!!!
        }.maxByOrNull { it.elapsedRealtimeNanos }

        // DONE (cached location)
        if (recent != null) {
            finish(recent, true)
            return
        }


        var remaining = providers.size // basically the gps, internet and fused (ONE just have to succeed)
        fun failed() {
            remaining--
            if (remaining <= 0 && !signal.isCanceled) {
                signal.cancel()
                request = null
                loading = false
                currentCallback(null)
                message = "Could not find location. Try again or search manually."
            }
        }
        if (providers.isEmpty()) {
            failed()
            return
        }

        // each provider needs its own cancellation signal
        val signals = providers.map { CancellationSignal() }
        signal.setOnCancelListener { signals.forEach { it.cancel() } }
        providers.forEachIndexed { index, provider -> // REQUEST LOCATION
            try {
                manager.getCurrentLocation(provider, signals[index], context.mainExecutor) { location ->
                    if (!signal.isCanceled) {
                        if (location != null) finish(location, false) else failed()
                    }
                }
            } catch (e: Exception) {
                failed()
            }
        }
    }

    // creates launcher taht allow to request multiple android permissions
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { locate() }
    // stop waiting if android takes too long to return a location
    LaunchedEffect(request) {
        val signal = request
        if (signal != null && loading) {
            delay(30000)
            signal.cancel()
            request = null
            loading = false
            currentCallback(null)
            message = "Location request timed out. Try again or search manually."
        }
    }

    // cancel the request when leaving this screen
    DisposableEffect(Unit) {
        onDispose { request?.cancel() }
    }

    // check again if player STILL have location on
    LaunchedEffect(Unit) {
        if (!allowed(Manifest.permission.ACCESS_FINE_LOCATION) && !allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) currentCallback(null)
    }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !loading, onClick = {
                if (allowed(Manifest.permission.ACCESS_FINE_LOCATION) || allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) locate() // just call it
                else {
                    val activity = context as? android.app.Activity
                    val canAskAgain = activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) == true || // do the permission screen thing again
                        activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) == true
                    if (asked && !canAskAgain) locate()
                    else {
                        asked = true
                        permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
            }) { Icon(painterResource(R.drawable.ic_dash_navigation), contentDescription = null, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(if (loading) "Finding location" else "Use my location") }

            // remove player location from viewmodel and stop any ongoing reuqest
            if (coordinates != null) TextButton(onClick = { request?.cancel(); request = null; loading = false; currentCallback(null); message = "Location cleared" }) { Text("Clear") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodySmall)
        if (coordinates != null && message.isEmpty()) Text("Distances use your last requested location", style = MaterialTheme.typography.bodySmall)
        if (coordinates != null && coordinates.approximate) Text("Approximate location", style = MaterialTheme.typography.bodySmall)
        if (message.startsWith("Location not allowed") || message.startsWith("Location is switched off")) {
            TextButton(onClick = {
                // open android settings (just something extra)
                val intent = if (message.startsWith("Location not allowed")) Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + context.packageName)) else Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                context.startActivity(intent)
            }) { Text("Open Settings") }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun OutletLocationPreview() {
    ScaffoldingTheme { OutletLocation(null, {}) }
}
