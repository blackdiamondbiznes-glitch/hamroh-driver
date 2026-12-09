package uz.hamroh.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

object LocationAndIntents {

  fun hasLocationPermission(context: Context): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  fun fetchCurrentLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onError: (String) -> Unit,
  ) {
    if (!hasLocationPermission(context)) {
      onError("Joylashuv ruxsati berilmagan")
      return
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
      .addOnSuccessListener { location ->
        if (location != null) {
          onSuccess(location.latitude, location.longitude)
        } else {
          client.lastLocation
            .addOnSuccessListener { last ->
              if (last != null) {
                onSuccess(last.latitude, last.longitude)
              } else {
                onError("GPS signali topilmadi")
              }
            }
            .addOnFailureListener { err ->
              onError(err.localizedMessage ?: "Joylashuvni aniqlab bo‘lmadi")
            }
        }
      }
      .addOnFailureListener { err ->
        onError(err.localizedMessage ?: "Joylashuvni aniqlab bo‘lmadi")
      }
  }

  fun dialPhone(context: Context, rawPhone: String) {
    val cleaned = rawPhone.filter { it.isDigit() || it == '+' }
    if (cleaned.isBlank()) return
    val intent =
      Intent(Intent.ACTION_DIAL, "tel:$cleaned".toUri()).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
  }

  fun openExternalNavigator(
    context: Context,
    lat: Double,
    lon: Double,
    label: String,
  ) {
    val encoded = Uri.encode(label.ifBlank { "Manzil" })
    val geoIntent =
      Intent(Intent.ACTION_VIEW, "geo:$lat,$lon?q=$lat,$lon($encoded)".toUri()).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val launched = runCatching { context.startActivity(geoIntent) }.isSuccess
    if (!launched) {
      val webIntent =
        Intent(
          Intent.ACTION_VIEW,
          "https://www.google.com/maps/dir/?api=1&destination=$lat,$lon".toUri(),
        ).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(webIntent) }
    }
  }

  fun shareRouteInfo(context: Context, text: String) {
    if (text.isBlank()) return
    val send =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
    val chooser =
      Intent.createChooser(send, "Yo‘nalishni ulashish").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(chooser) }
  }
}
