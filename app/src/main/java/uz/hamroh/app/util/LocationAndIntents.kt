package uz.hamroh.app.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource

enum class GpsIssueKind {
  PERMISSION_DENIED,
  GPS_DISABLED,
  SIGNAL_UNAVAILABLE,
}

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

  fun isLocationEnabled(context: Context): Boolean {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return runCatching {
      manager.isLocationEnabled ||
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
        manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }.getOrDefault(false)
  }

  fun openAppLocationSettings(context: Context) {
    val intent =
      Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        "package:${context.packageName}".toUri(),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
  }

  fun openDeviceLocationSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
      openAppLocationSettings(context)
    }
  }

  @SuppressLint("MissingPermission")
  fun fetchCurrentLocation(
    context: Context,
    onSuccess: (Double, Double) -> Unit,
    onError: (String, GpsIssueKind) -> Unit,
  ) {
    if (!hasLocationPermission(context)) {
      onError("Joylashuv ruxsati berilmagan. Sozlamalardan ruxsat bering.", GpsIssueKind.PERMISSION_DENIED)
      return
    }
    if (!isLocationEnabled(context)) {
      onError("Qurilma GPS xizmati o‘chirilgan. Joylashuvni yoqing.", GpsIssueKind.GPS_DISABLED)
      return
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    val cts = CancellationTokenSource()
    runCatching {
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
                  onError("GPS signali topilmadi. Ochiq joyda qayta urining.", GpsIssueKind.SIGNAL_UNAVAILABLE)
                }
              }
              .addOnFailureListener { err ->
                onError(
                  err.localizedMessage ?: "Joylashuvni aniqlab bo‘lmadi.",
                  GpsIssueKind.SIGNAL_UNAVAILABLE,
                )
              }
          }
        }
        .addOnFailureListener { err ->
          onError(
            err.localizedMessage ?: "Joylashuvni aniqlab bo‘lmadi.",
            GpsIssueKind.SIGNAL_UNAVAILABLE,
          )
        }
    }.onFailure { err ->
      onError(err.localizedMessage ?: "Joylashuv xizmati ishlamadi.", GpsIssueKind.SIGNAL_UNAVAILABLE)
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
    onUnavailable: (() -> Unit)? = null,
  ): Boolean {
    val encoded = Uri.encode(label.ifBlank { "Manzil" })
    val geoIntent =
      Intent(Intent.ACTION_VIEW, "geo:$lat,$lon?q=$lat,$lon($encoded)".toUri()).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val hasGeoHandler =
      runCatching { geoIntent.resolveActivity(context.packageManager) != null }.getOrDefault(false)
    if (hasGeoHandler) {
      val chooser =
        Intent.createChooser(geoIntent, "Navigatorni tanlang").apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      if (runCatching { context.startActivity(chooser) }.isSuccess) return true
      if (runCatching { context.startActivity(geoIntent) }.isSuccess) return true
    }

    val webIntent =
      Intent(
        Intent.ACTION_VIEW,
        "https://www.google.com/maps/dir/?api=1&destination=$lat,$lon".toUri(),
      ).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val launchedWeb = runCatching { context.startActivity(webIntent) }.isSuccess
    if (!launchedWeb) {
      onUnavailable?.invoke()
    }
    return launchedWeb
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
