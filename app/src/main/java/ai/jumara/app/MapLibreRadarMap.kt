package ai.jumara.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngQuad
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.sources.ImageSource

private const val RADAR_MAP_STYLE = "https://tiles.openfreemap.org/styles/liberty"
private const val RADAR_IMAGE_SOURCE = "jumara-opera-radar-image"
private const val RADAR_IMAGE_LAYER = "jumara-opera-radar-layer"

/**
 * Native MapLibre map host. MapLibre owns touch gestures, camera transforms,
 * geographic image placement and tile rendering; Compose only hosts controls.
 */
@Composable
internal fun MapLibreRadarMap(
    latitude: Double,
    longitude: Double,
    frame: NativeRadarFrame?,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var nativeMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var styleReady by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                MapLibre.getInstance(context.applicationContext)
                MapView(context).apply {
                    onCreate(null)
                    mapView = this
                    getMapAsync { map ->
                        map.uiSettings.isZoomGesturesEnabled = true
                        map.uiSettings.isScrollGesturesEnabled = true
                        map.uiSettings.isRotateGesturesEnabled = false
                        map.uiSettings.isTiltGesturesEnabled = false
                        map.setStyle(Style.Builder().fromUri(RADAR_MAP_STYLE)) {
                            nativeMap = map
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(45.65, 19.95))
                                .zoom(7.8)
                                .build()
                            styleReady = true
                        }
                    }
                }
            }
        )
        Column(
            modifier = Modifier.align(Alignment.TopEnd)
                .padding(9.dp)
                .background(Color.White.copy(alpha = 0.94f), RoundedCornerShape(10.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            TextButton(
                onClick = { nativeMap?.animateCamera(CameraUpdateFactory.zoomIn()) },
                modifier = Modifier.size(width = 46.dp, height = 43.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("+", color = Color(0xFF173D2F), fontSize = 21.sp) }
            TextButton(
                onClick = { nativeMap?.animateCamera(CameraUpdateFactory.zoomOut()) },
                modifier = Modifier.size(width = 46.dp, height = 43.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("−", color = Color(0xFF173D2F), fontSize = 21.sp) }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val view = mapView
        if (view == null) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> view.onStart()
                    Lifecycle.Event.ON_RESUME -> view.onResume()
                    Lifecycle.Event.ON_PAUSE -> view.onPause()
                    Lifecycle.Event.ON_STOP -> view.onStop()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                view.onStart()
            }
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                view.onResume()
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                view.onPause()
                view.onStop()
                view.onDestroy()
                mapView = null
                nativeMap = null
                styleReady = false
            }
        }
    }

    LaunchedEffect(frame, styleReady, nativeMap) {
        val currentFrame = frame ?: return@LaunchedEffect
        val map = nativeMap ?: return@LaunchedEffect
        if (!styleReady) return@LaunchedEffect
        val style = map.style ?: return@LaunchedEffect
        val quad = LatLngQuad(
            LatLng(currentFrame.topLeftLatitude, currentFrame.topLeftLongitude),
            LatLng(currentFrame.topRightLatitude, currentFrame.topRightLongitude),
            LatLng(currentFrame.bottomRightLatitude, currentFrame.bottomRightLongitude),
            LatLng(currentFrame.bottomLeftLatitude, currentFrame.bottomLeftLongitude)
        )
        val source = style.getSource(RADAR_IMAGE_SOURCE) as? ImageSource
        if (source == null) {
            style.addSource(ImageSource(RADAR_IMAGE_SOURCE, quad, currentFrame.bitmap))
            style.addLayer(RasterLayer(RADAR_IMAGE_LAYER, RADAR_IMAGE_SOURCE))
        } else {
            source.setCoordinates(quad)
            source.setImage(currentFrame.bitmap)
        }
    }
}
