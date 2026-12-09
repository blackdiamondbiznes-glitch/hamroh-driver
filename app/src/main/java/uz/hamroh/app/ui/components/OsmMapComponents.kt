package uz.hamroh.app.ui.components

import android.Manifest
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import uz.hamroh.app.domain.GeoPointCoord
import uz.hamroh.app.domain.UzbekistanGeoCoords
import uz.hamroh.app.model.PassengerRequestItem
import uz.hamroh.app.model.formatSum
import uz.hamroh.app.ui.theme.HamrohBrand
import uz.hamroh.app.util.LocationAndIntents

private data class MapRenderSignature(
  val fromCoord: GeoPointCoord,
  val toCoord: GeoPointCoord,
  val fromLabel: String,
  val toLabel: String,
  val requestIds: List<String>,
  val driverLatLon: Pair<Double, Double>?,
  val isDark: Boolean,
  val lineColor: Int,
)

@Composable
fun RouteOsmMapView(
  fromCoord: GeoPointCoord,
  fromLabel: String,
  toCoord: GeoPointCoord,
  toLabel: String,
  passengerRequests: List<PassengerRequestItem>,
  driverLatLon: Pair<Double, Double>?,
  isDark: Boolean,
  allowScrollParentSteal: Boolean,
  onSelectRequest: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val currentOnSelect by rememberUpdatedState(onSelectRequest)

  remember(context) {
    Configuration.getInstance().apply {
      userAgentValue = context.packageName
      osmdroidBasePath = File(context.cacheDir, "osmdroid")
      osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles")
    }
    true
  }

  val mapView = remember {
    MapView(context).apply {
      setTileSource(TileSourceFactory.MAPNIK)
      setMultiTouchControls(true)
      isHorizontalMapRepetitionEnabled = false
      isVerticalMapRepetitionEnabled = false
      if (allowScrollParentSteal) {
        setOnTouchListener { v, event ->
          when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
              v.parent?.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_UP -> {
              v.parent?.requestDisallowInterceptTouchEvent(false)
              v.performClick()
            }
            MotionEvent.ACTION_CANCEL ->
              v.parent?.requestDisallowInterceptTouchEvent(false)
          }
          false
        }
      }
    }
  }

  DisposableEffect(lifecycleOwner, mapView) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> mapView.onResume()
        Lifecycle.Event.ON_PAUSE -> mapView.onPause()
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      mapView.onDetach()
    }
  }

  val lineColor = HamrohBrand.Cobalt.toArgb()
  val visiblePins = remember(passengerRequests) { passengerRequests.take(15) }
  val signature =
    remember(fromCoord, toCoord, fromLabel, toLabel, visiblePins, driverLatLon, isDark, lineColor) {
      MapRenderSignature(
        fromCoord = fromCoord,
        toCoord = toCoord,
        fromLabel = fromLabel,
        toLabel = toLabel,
        requestIds = visiblePins.map { it.id },
        driverLatLon = driverLatLon,
        isDark = isDark,
        lineColor = lineColor,
      )
    }

  AndroidView(
    factory = { mapView },
    update = { mv ->
      val prevSig = mv.tag as? MapRenderSignature
      if (prevSig == signature) return@AndroidView

      if (prevSig?.isDark != isDark) {
        mv.overlayManager.tilesOverlay.setColorFilter(
          if (isDark) TilesOverlay.INVERT_COLORS else null
        )
      }

      val dataChanged =
        prevSig == null ||
          prevSig.fromCoord != signature.fromCoord ||
          prevSig.toCoord != signature.toCoord ||
          prevSig.fromLabel != signature.fromLabel ||
          prevSig.toLabel != signature.toLabel ||
          prevSig.requestIds != signature.requestIds ||
          prevSig.driverLatLon != signature.driverLatLon ||
          prevSig.lineColor != signature.lineColor

      if (dataChanged) {
        mv.overlays.clear()

        val startPoint = GeoPoint(fromCoord.lat, fromCoord.lon)
        val endPoint = GeoPoint(toCoord.lat, toCoord.lon)

        val routeLine =
          Polyline(mv).apply {
            setPoints(listOf(startPoint, endPoint))
            outlinePaint.color = lineColor
            outlinePaint.strokeWidth = 8f
          }
        mv.overlays.add(routeLine)

        val startMarker =
          Marker(mv).apply {
            position = startPoint
            title = fromLabel.ifBlank { "Jo‘nash" }
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
          }
        val endMarker =
          Marker(mv).apply {
            position = endPoint
            title = toLabel.ifBlank { "Manzil" }
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
          }
        mv.overlays.add(startMarker)
        mv.overlays.add(endMarker)

        val pointsForBounds = mutableListOf(startPoint, endPoint)

        visiblePins.forEach { req ->
          val (reqFrom, _) = UzbekistanGeoCoords.resolveRoute(req.route)
          val p = GeoPoint(reqFrom.lat, reqFrom.lon)
          pointsForBounds.add(p)
          val reqMarker =
            Marker(mv).apply {
              position = p
              title = "${req.passengerName} · ${req.route}"
              snippet = "${req.party} kishi · ${formatSum(req.totalPrice)}"
              setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
              setOnMarkerClickListener { marker, _ ->
                marker.showInfoWindow()
                currentOnSelect(req.id)
                true
              }
            }
          mv.overlays.add(reqMarker)
        }

        if (driverLatLon != null) {
          val gpsPoint = GeoPoint(driverLatLon.first, driverLatLon.second)
          pointsForBounds.add(gpsPoint)
          val gpsMarker =
            Marker(mv).apply {
              position = gpsPoint
              title = "Mening joylashuvim (GPS)"
              setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
          mv.overlays.add(gpsMarker)
        }

        mv.post {
          if (mv.width > 0 && mv.height > 0 && pointsForBounds.size >= 2) {
            val box = BoundingBox.fromGeoPointsSafe(pointsForBounds)
            if (box != null) {
              runCatching { mv.zoomToBoundingBox(box, false, 72) }
            }
          } else {
            mv.controller.setZoom(7.0)
            mv.controller.setCenter(startPoint)
          }
        }
      }

      mv.tag = signature
      mv.invalidate()
    },
    modifier = modifier,
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DriverOsmMapCard(
  fromReg: String,
  fromDist: String,
  toReg: String,
  toDist: String,
  passengerRequests: List<PassengerRequestItem>,
  driverLatLon: Pair<Double, Double>?,
  isDark: Boolean,
  onGpsUpdated: (Double, Double) -> Unit,
  onGpsError: (String) -> Unit,
  onSelectRequest: (String) -> Unit,
  onExpandMap: () -> Unit,
  mapHeight: Dp = 200.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val fromCoord = UzbekistanGeoCoords.resolve(fromReg, fromDist)
  val toCoord = UzbekistanGeoCoords.resolve(toReg, toDist)
  val distKm = UzbekistanGeoCoords.distanceKm(fromCoord, toCoord)

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
      val granted =
        grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        LocationAndIntents.fetchCurrentLocation(context, onGpsUpdated, onGpsError)
      } else {
        onGpsError("GPS uchun joylashuv ruxsati berilmadi")
      }
    }

  ElevatedCard(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
    modifier = modifier.fillMaxWidth().testTag("driver_osm_map_card"),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            Icons.Outlined.Route,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
          Column {
            Text(
              text = "Yo‘nalish xaritasi (OSM)",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                "${fromDist.ifBlank { "Jo‘nash" }} → ${toDist.ifBlank { "Manzil" }} · ~$distKm km",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        if (driverLatLon != null) {
          Surface(
            shape = RoundedCornerShape(100.dp),
            color = HamrohBrand.TealMint.copy(alpha = 0.16f),
          ) {
            Text(
              text = "GPS faol",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = HamrohBrand.TealDeep,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
      }

      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(mapHeight)
            .clip(RoundedCornerShape(14.dp))
      ) {
        RouteOsmMapView(
          fromCoord = fromCoord,
          fromLabel = fromDist,
          toCoord = toCoord,
          toLabel = toDist,
          passengerRequests = passengerRequests,
          driverLatLon = driverLatLon,
          isDark = isDark,
          allowScrollParentSteal = true,
          onSelectRequest = onSelectRequest,
          modifier = Modifier.fillMaxSize(),
        )
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            if (LocationAndIntents.hasLocationPermission(context)) {
              LocationAndIntents.fetchCurrentLocation(context, onGpsUpdated, onGpsError)
            } else {
              permissionLauncher.launch(
                arrayOf(
                  Manifest.permission.ACCESS_FINE_LOCATION,
                  Manifest.permission.ACCESS_COARSE_LOCATION,
                )
              )
            }
          },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("map_gps_button"),
        ) {
          Icon(Icons.Outlined.MyLocation, contentDescription = "GPS", modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Mening joylashuvim", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }

        OutlinedButton(
          onClick = {
            LocationAndIntents.openExternalNavigator(
              context = context,
              lat = toCoord.lat,
              lon = toCoord.lon,
              label = toDist.ifBlank { toReg },
            )
          },
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("map_navigator_button"),
        ) {
          Icon(Icons.Outlined.Navigation, contentDescription = "Navigator", modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Navigator", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }

        Button(
          onClick = onExpandMap,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
          modifier = Modifier.testTag("map_expand_button"),
        ) {
          Icon(Icons.Outlined.Fullscreen, contentDescription = "Kengaytirish", modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Kattalashtirish", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
