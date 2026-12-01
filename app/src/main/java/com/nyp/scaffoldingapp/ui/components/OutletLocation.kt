package com.nyp.scaffoldingapp.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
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

@Composable
fun OutletLocation(coordinates: UserCoordinates?, onLocationChanged: (UserCoordinates?) -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var asked by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var request by remember { mutableStateOf<CancellationSignal?>(null) }
    val currentCallback by rememberUpdatedState(onLocationChanged)
    fun allowed(permission: String) = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    fun locate() {
        val precise = allowed(Manifest.permission.ACCESS_FINE_LOCATION)
        if (!precise && !allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) {
            currentCallback(null)
            message = "Location not allowed. Search for an outlet manually or enable permission in Settings."
            return
        }
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        if (!manager.isLocationEnabled) {
            currentCallback(null)
            message = "Location is switched off. You can still choose an outlet manually."
            return
        }
        request?.cancel()
        val signal = CancellationSignal()
        request = signal
        loading = true
        message = "Finding your location"
        // use the android location service without google maps
        try {
            val provider = if (precise && manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) LocationManager.GPS_PROVIDER
            else LocationManager.NETWORK_PROVIDER
            if (!manager.isProviderEnabled(provider)) {
                loading = false
                currentCallback(null)
                message = "Location provider unavailable. Search manually or try again."
                return
            }
            manager.getCurrentLocation(provider, signal, context.mainExecutor) { location ->
                if (!signal.isCanceled) {
                    loading = false
                    request = null
                    if (location == null) {
                        currentCallback(null)
                        message = "Could not find location. Try again or search manually."
                    } else {
                        currentCallback(UserCoordinates(location.latitude, location.longitude, !precise))
                        message = "Distances are estimates from your current location."
                    }
                }
            }
        } catch (e: Exception) {
            signal.cancel()
            loading = false
            currentCallback(null)
            message = "Location unavailable. Search manually or try again."
        }
    }
    val permissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { locate() }
    // stop waiting if android takes too long to return a location
    LaunchedEffect(request) {
        val signal = request
        if (signal != null && loading) {
            delay(15000)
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
    LaunchedEffect(Unit) {
        if (!allowed(Manifest.permission.ACCESS_FINE_LOCATION) && !allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) currentCallback(null)
    }
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(enabled = !loading, onClick = {
                if (allowed(Manifest.permission.ACCESS_FINE_LOCATION) || allowed(Manifest.permission.ACCESS_COARSE_LOCATION)) locate()
                else {
                    val activity = context as? android.app.Activity
                    val canAskAgain = activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION) == true ||
                        activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) == true
                    if (asked && !canAskAgain) locate()
                    else {
                        asked = true
                        permissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                }
            }) { Text(if (loading) "Finding location" else "Use my location") }
            if (coordinates != null) TextButton(onClick = { request?.cancel(); request = null; loading = false; currentCallback(null); message = "Location cleared" }) { Text("Clear") }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotEmpty()) Text(message, style = MaterialTheme.typography.bodySmall)
        if (coordinates != null && message.isEmpty()) Text("Distances use your last requested location", style = MaterialTheme.typography.bodySmall)
        if (coordinates != null && coordinates.approximate) Text("Approximate location", style = MaterialTheme.typography.bodySmall)
        if (message.startsWith("Location not allowed") || message.startsWith("Location is switched off")) {
            TextButton(onClick = {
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
