package com.example.vgumapnavi

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

@Composable
fun CampusMapScreen() {
    val calibrator = remember { CampusMapCalibrator.vguDefault() }
    val locationState = rememberCampusLocation()

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val normalizedPos = remember(locationState.location) {
        locationState.location?.let {
            calibrator.gpsToNormalized(it.latitude, it.longitude)
        }
    }

    Scaffold(
        floatingActionButton = {
            if (normalizedPos?.isInsideMap == true && containerSize.width > 0) {
                FloatingActionButton(
                    onClick = {
                        val targetScale = 2.5f
                        val dotX = normalizedPos.u * containerSize.width
                        val dotY = normalizedPos.v * containerSize.height
                        val rawX = (containerSize.width / 2f - dotX) * targetScale
                        val rawY = (containerSize.height / 2f - dotY) * targetScale
                        val maxX = (containerSize.width * (targetScale - 1f)) / 2f
                        val maxY = (containerSize.height * (targetScale - 1f)) / 2f

                        scale = targetScale
                        offset = Offset(
                            x = rawX.coerceIn(-maxX, maxX),
                            y = rawY.coerceIn(-maxY, maxY)
                        )
                    }
                ) {
                    val tint = LocalContentColor.current
                    Canvas(modifier = Modifier.size(24.dp)) {
                        val stroke = 2.dp.toPx()
                        val r = size.minDimension * 0.30f
                        drawCircle(color = tint, radius = r, style = Stroke(width = stroke))
                        drawCircle(color = tint, radius = size.minDimension * 0.09f)
                        drawLine(tint, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height * 0.22f), strokeWidth = stroke)
                        drawLine(tint, Offset(size.width / 2f, size.height * 0.78f), Offset(size.width / 2f, size.height), strokeWidth = stroke)
                        drawLine(tint, Offset(0f, size.height / 2f), Offset(size.width * 0.22f, size.height / 2f), strokeWidth = stroke)
                        drawLine(tint, Offset(size.width * 0.78f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = stroke)
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color.White)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val newScale = (scale * zoom).coerceIn(1f, 5f)
                        val maxX = (containerSize.width * (newScale - 1f)) / 2f
                        val maxY = (containerSize.height * (newScale - 1f)) / 2f
                        scale = newScale
                        offset = Offset(
                            x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1536f / 1087f)
                    .graphicsLayer(
                        scaleX = scale,
                        scaleY = scale,
                        translationX = offset.x,
                        translationY = offset.y
                    )
                    .onSizeChanged { containerSize = it }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.vgu_campus_map),
                    contentDescription = "VGU Campus Map",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.fillMaxSize()
                )

                if (normalizedPos?.isInsideMap == true) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(
                            x = normalizedPos.u * size.width,
                            y = normalizedPos.v * size.height
                        )
                        val baseRadius = 10.dp.toPx() / scale
                        drawCircle(
                            color = Color(0x441A73E8),
                            radius = baseRadius * 2.2f,
                            center = center
                        )
                        drawCircle(
                            color = Color.White,
                            radius = baseRadius * 1.25f,
                            center = center
                        )
                        drawCircle(
                            color = Color(0xFF1A73E8),
                            radius = baseRadius,
                            center = center
                        )
                    }
                }
            }

            val statusText = when {
                !locationState.hasPermission -> "Location permission needed to show your position"
                !locationState.isGpsEnabled -> "Turn on device Location / GPS to see your position"
                locationState.location == null -> "Locating GPS..."
                normalizedPos?.isInsideMap == false -> "You are currently outside the VGU campus map"
                else -> null
            }

            if (statusText != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 16.dp)
                ) {
                    Text(
                        text = statusText,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}