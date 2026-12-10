package uz.hamroh.app.ui.components

import android.Manifest
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.io.File
import kotlin.math.abs
import kotlinx.coroutines.delay
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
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
import uz.hamroh.app.ui.theme.HamrohThemeTokens
import uz.hamroh.app.util.GpsIssueKind
import uz.hamroh.app.util.LocationAndIntents

private enum class MapTouchGestureMode {
  NONE,
  MAP_PAN_OR_PINCH,
  PARENT_VERTICAL_SCROLL,
}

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

private class MapRuntimeController {
  var latestBoundsPoints: List<GeoPoint> = emptyList()
  var isProgrammaticMove: Boolean = false
  var userHasInteracted: Boolean = false
  var lastCenteredGpsNonce: Int = 0
}

private fun fitRouteBounds(
  mv: MapView,
  points: List<GeoPoint>,
  controller: MapRuntimeController,
  paddingDp: Float = 38f,
) {
  controller.isProgrammaticMove = true
  val distinct = points.distinctBy { "%.4f,%.4f".format(it.latitude, it.longitude) }
  when {
    distinct.isEmpty() -> {
      runCatching {
        mv.controller.setZoom(6.2)
        mv.controller.setCenter(GeoPoint(40.35, 66.95))
      }
    }
    distinct.size == 1 -> {
      runCatching {
        mv.controller.setZoom(11.5)
        mv.controller.setCenter(distinct.first())
      }
    }
    else -> {
      val rawBox = BoundingBox.fromGeoPointsSafe(distinct)
      if (rawBox != null && mv.width > 0 && mv.height > 0) {
        val minSpan = 0.06
        val latCenter = (rawBox.latNorth + rawBox.latSouth) / 2.0
        val lonCenter = (rawBox.lonEast + rawBox.lonWest) / 2.0
        val north = maxOf(rawBox.latNorth, latCenter + minSpan / 2.0)
        val south = minOf(rawBox.latSouth, latCenter - minSpan / 2.0)
        val east = maxOf(rawBox.lonEast, lonCenter + minSpan / 2.0)
        val west = minOf(rawBox.lonWest, lonCenter - minSpan / 2.0)
        val paddedBox = BoundingBox(north, east, south, west)
        val padPx = (paddingDp * mv.resources.displayMetrics.density).toInt().coerceAtLeast(24)
        runCatching { mv.zoomToBoundingBox(paddedBox, false, padPx) }
      } else {
        runCatching {
          mv.controller.setZoom(7.0)
          mv.controller.setCenter(distinct.first())
        }
      }
    }
  }
  mv.postDelayed({ controller.isProgrammaticMove = false }, 350L)
}

@Composable
fun RouteOsmMapView(
  fromCoord: GeoPointCoord,
  fromLabel: String,
  toCoord: GeoPointCoord,
  toLabel: String,
  passengerRequests: List<PassengerRequestItem>,
  driverLatLon: Pair<Double, Double>?,
  isDark: Boolean,
  isOnline: Boolean,
  allowScrollParentSteal: Boolean,
  gpsCenterNonce: Int = 0,
  onSelectRequest: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val currentOnSelect by rememberUpdatedState(onSelectRequest)
  val currentDriverLatLon by rememberUpdatedState(driverLatLon)
  val runtime = remember { MapRuntimeController() }

  var isPannedManually by remember { mutableStateOf(false) }
  var isTilesSettling by remember { mutableStateOf(true) }

  LaunchedEffect(fromCoord, toCoord) {
    isTilesSettling = true
    delay(900)
    isTilesSettling = false
  }

  remember(context) {
    Configuration.getInstance().apply {
      userAgentValue = context.packageName
      osmdroidBasePath = File(context.cacheDir, "osmdroid")
      osmdroidTileCache = File(context.cacheDir, "osmdroid/tiles")
    }
    true
  }

  val touchSlop = remember(context) { ViewConfiguration.get(context).scaledTouchSlop }

  val mapView = remember {
    var downX = 0f
    var downY = 0f
    var gestureMode = MapTouchGestureMode.NONE

    MapView(context).apply {
      setTileSource(TileSourceFactory.MAPNIK)
      setMultiTouchControls(true)
      isHorizontalMapRepetitionEnabled = false
      isVerticalMapRepetitionEnabled = false

      addMapListener(
        object : MapListener {
          override fun onScroll(event: ScrollEvent?): Boolean {
            if (!runtime.isProgrammaticMove && runtime.userHasInteracted) {
              isPannedManually = true
            }
            return false
          }

          override fun onZoom(event: ZoomEvent?): Boolean {
            if (!runtime.isProgrammaticMove && runtime.userHasInteracted) {
              isPannedManually = true
            }
            return false
          }
        }
      )

      addOnLayoutChangeListener(
        View.OnLayoutChangeListener { v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom ->
          val widthChanged = (right - left) != (oldRight - oldLeft)
          val heightChanged = (bottom - top) != (oldBottom - oldTop)
          if ((widthChanged || heightChanged) && v.width > 0 && v.height > 0 && !isPannedManually) {
            val mv = v as? MapView ?: return@OnLayoutChangeListener
            if (runtime.latestBoundsPoints.isNotEmpty()) {
              mv.post { fitRouteBounds(mv, runtime.latestBoundsPoints, runtime) }
            }
          }
        }
      )

      setOnTouchListener { v, event ->
        if (!allowScrollParentSteal) {
          when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
              runtime.userHasInteracted = true
              v.parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_UP -> {
              v.parent?.requestDisallowInterceptTouchEvent(false)
              v.performClick()
            }
            MotionEvent.ACTION_CANCEL -> {
              v.parent?.requestDisallowInterceptTouchEvent(false)
            }
          }
          return@setOnTouchListener false
        }

        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            downX = event.x
            downY = event.y
            gestureMode = MapTouchGestureMode.NONE
            v.parent?.requestDisallowInterceptTouchEvent(false)
            false
          }
          MotionEvent.ACTION_POINTER_DOWN -> {
            gestureMode = MapTouchGestureMode.MAP_PAN_OR_PINCH
            runtime.userHasInteracted = true
            v.parent?.requestDisallowInterceptTouchEvent(true)
            false
          }
          MotionEvent.ACTION_MOVE -> {
            if (event.pointerCount > 1) {
              gestureMode = MapTouchGestureMode.MAP_PAN_OR_PINCH
              runtime.userHasInteracted = true
              v.parent?.requestDisallowInterceptTouchEvent(true)
              false
            } else {
              if (gestureMode == MapTouchGestureMode.NONE) {
                val dx = abs(event.x - downX)
                val dy = abs(event.y - downY)
                if (dx > touchSlop || dy > touchSlop) {
                  if (dx > dy * 1.15f) {
                    gestureMode = MapTouchGestureMode.MAP_PAN_OR_PINCH
                    runtime.userHasInteracted = true
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                  } else {
                    gestureMode = MapTouchGestureMode.PARENT_VERTICAL_SCROLL
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                  }
                }
              }
              // Consume vertical drag locally so MapView does not pan while parent scroll intercepts
              gestureMode == MapTouchGestureMode.PARENT_VERTICAL_SCROLL
            }
          }
          MotionEvent.ACTION_UP -> {
            val wasVerticalScroll = gestureMode == MapTouchGestureMode.PARENT_VERTICAL_SCROLL
            gestureMode = MapTouchGestureMode.NONE
            v.parent?.requestDisallowInterceptTouchEvent(false)
            if (!wasVerticalScroll) v.performClick()
            wasVerticalScroll
          }
          MotionEvent.ACTION_CANCEL -> {
            gestureMode = MapTouchGestureMode.NONE
            v.parent?.requestDisallowInterceptTouchEvent(false)
            false
          }
          else -> false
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

  LaunchedEffect(gpsCenterNonce, driverLatLon) {
    val gps = currentDriverLatLon
    if (gpsCenterNonce > runtime.lastCenteredGpsNonce && gps != null) {
      runtime.lastCenteredGpsNonce = gpsCenterNonce
      runtime.isProgrammaticMove = true
      runCatching {
        mapView.controller.setZoom(14.0)
        mapView.controller.animateTo(GeoPoint(gps.first, gps.second))
      }
      isPannedManually = true
      mapView.postDelayed({ runtime.isProgrammaticMove = false }, 450L)
    }
  }

  val lineColor = MaterialTheme.colorScheme.primary.toArgb()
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

  Box(
    modifier =
      modifier.background(HamrohThemeTokens.colors.subtleSurface),
  ) {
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

        val routeChanged =
          prevSig == null ||
            prevSig.fromCoord != signature.fromCoord ||
            prevSig.toCoord != signature.toCoord

        val dataChanged =
          routeChanged ||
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
              outlinePaint.strokeWidth = 9f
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

          val routeOnlyPoints = mutableListOf(startPoint, endPoint)
          val allBoundsPoints = mutableListOf(startPoint, endPoint)

          visiblePins.forEach { req ->
            val (reqFrom, _) = UzbekistanGeoCoords.resolveRoute(req.route)
            val p = GeoPoint(reqFrom.lat, reqFrom.lon)
            allBoundsPoints.add(p)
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
            allBoundsPoints.add(gpsPoint)
            val gpsMarker =
              Marker(mv).apply {
                position = gpsPoint
                title = "Mening joylashuvim (GPS)"
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
              }
            mv.overlays.add(gpsMarker)
          }

          runtime.latestBoundsPoints = routeOnlyPoints

          if (routeChanged || !isPannedManually) {
            isPannedManually = false
            runtime.userHasInteracted = false
            mv.post {
              fitRouteBounds(mv, allBoundsPoints, runtime)
            }
          }
        }

        mv.tag = signature
        mv.invalidate()
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Safe loading / offline overlay badge so slow networks never look broken
    val statusBadgeText =
      when {
        !isOnline -> "Oflayn · Marshrut chizmasi"
        isTilesSettling -> "Xarita yuklanmoqda..."
        else -> null
      }
    if (statusBadgeText != null) {
      Surface(
        shape = RoundedCornerShape(100.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier =
          Modifier
            .align(Alignment.TopStart)
            .padding(8.dp)
            .testTag("map_status_badge"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (isOnline && isTilesSettling) {
            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.8.dp)
          }
          Text(
            text = statusBadgeText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    // Floating "Yo'nalishga qaytish" button whenever user manually pans/zooms or centers on GPS
    AnimatedVisibility(
      visible = isPannedManually,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
    ) {
      FilledTonalButton(
        onClick = {
          isPannedManually = false
          runtime.userHasInteracted = false
          val targetPoints =
            runtime.latestBoundsPoints.ifEmpty {
              listOf(GeoPoint(fromCoord.lat, fromCoord.lon), GeoPoint(toCoord.lat, toCoord.lon))
            }
          fitRouteBounds(mapView, targetPoints, runtime)
        },
        shape = RoundedCornerShape(100.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("map_return_to_route_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.CenterFocusStrong,
          contentDescription = "Yo‘nalishga qaytish",
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = "Yo‘nalishga qaytish",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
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
  isOnline: Boolean,
  onGpsUpdated: (Double, Double) -> Unit,
  onGpsError: (String) -> Unit,
  onSelectRequest: (String) -> Unit,
  onExpandMap: () -> Unit,
  mapHeight: Dp = 210.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val tokens = HamrohThemeTokens.colors
  val fromCoord = UzbekistanGeoCoords.resolve(fromReg, fromDist)
  val toCoord = UzbekistanGeoCoords.resolve(toReg, toDist)
  val distKm = UzbekistanGeoCoords.distanceKm(fromCoord, toCoord)

  var gpsIssue by remember { mutableStateOf<Pair<String, GpsIssueKind>?>(null) }
  var gpsLocating by remember { mutableStateOf(false) }
  var gpsCenterNonce by remember { mutableIntStateOf(0) }

  val runLocationFetch = {
    gpsLocating = true
    gpsIssue = null
    LocationAndIntents.fetchCurrentLocation(
      context = context,
      onSuccess = { lat, lon ->
        gpsLocating = false
        gpsIssue = null
        gpsCenterNonce++
        onGpsUpdated(lat, lon)
      },
      onError = { msg, kind ->
        gpsLocating = false
        gpsIssue = msg to kind
        onGpsError(msg)
      },
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
      val granted =
        grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
          grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
      if (granted) {
        runLocationFetch()
      } else {
        val msg = "Joylashuv ruxsati berilmadi. Sozlamalardan ruxsat bering."
        gpsLocating = false
        gpsIssue = msg to GpsIssueKind.PERMISSION_DENIED
        onGpsError(msg)
      }
    }

  ElevatedCard(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.elevatedCardColors(containerColor = tokens.cardSurface),
    modifier = modifier.fillMaxWidth().testTag("driver_osm_map_card"),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = tokens.cardSurface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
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
            modifier = Modifier.weight(1f).padding(end = 8.dp),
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${fromDist.ifBlank { "Jo‘nash" }} → ${toDist.ifBlank { "Manzil" }} · ~$distKm km",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
          if (driverLatLon != null) {
            Surface(
              shape = RoundedCornerShape(100.dp),
              color = tokens.successContainer,
              border = BorderStroke(1.dp, tokens.successBorder),
            ) {
              Text(
                text = "GPS faol",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.onSuccessContainer,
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
            isOnline = isOnline,
            allowScrollParentSteal = true,
            gpsCenterNonce = gpsCenterNonce,
            onSelectRequest = onSelectRequest,
            modifier = Modifier.fillMaxSize(),
          )
        }

        if (gpsIssue != null) {
          val (msg, kind) = gpsIssue!!
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = tokens.warningContainer,
            border = BorderStroke(1.dp, tokens.warning.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("map_gps_issue_banner"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                Icons.Outlined.LocationOff,
                contentDescription = null,
                tint = tokens.warning,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = msg,
                style = MaterialTheme.typography.labelSmall,
                color = tokens.onWarningContainer,
                modifier = Modifier.weight(1f),
              )
              if (kind == GpsIssueKind.PERMISSION_DENIED || kind == GpsIssueKind.GPS_DISABLED) {
                TextButton(
                  onClick = {
                    if (kind == GpsIssueKind.GPS_DISABLED) {
                      LocationAndIntents.openDeviceLocationSettings(context)
                    } else {
                      LocationAndIntents.openAppLocationSettings(context)
                    }
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier = Modifier.testTag("map_gps_settings_button"),
                ) {
                  Icon(
                    Icons.Outlined.Settings,
                    contentDescription = null,
                    tint = tokens.onWarningContainer,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(
                    text = "Sozlamalar",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onWarningContainer,
                  )
                }
              }
              IconButton(
                onClick = { gpsIssue = null },
                modifier = Modifier.size(28.dp),
              ) {
                Icon(
                  Icons.Outlined.Close,
                  contentDescription = "Yopish",
                  tint = tokens.onWarningContainer,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
          }
        }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = {
              if (LocationAndIntents.hasLocationPermission(context)) {
                runLocationFetch()
              } else {
                permissionLauncher.launch(
                  arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                  )
                )
              }
            },
            enabled = !gpsLocating,
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.testTag("map_gps_button"),
          ) {
            if (gpsLocating) {
              CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
            } else {
              Icon(Icons.Outlined.MyLocation, contentDescription = "GPS", modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text("Mening joylashuvim", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
          }

          OutlinedButton(
            onClick = {
              val launched =
                LocationAndIntents.openExternalNavigator(
                  context = context,
                  lat = toCoord.lat,
                  lon = toCoord.lon,
                  label = toDist.ifBlank { toReg },
                )
              if (!launched) {
                onGpsError("Navigator ilovasi topilmadi")
              }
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
}
