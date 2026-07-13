package com.example.slideshowkioskapp

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageAdjustScreen(
    uri: Uri,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var scale by remember { mutableStateOf(1f) }
    var offsetX by remember { mutableStateOf(0f) }
    var offsetY by remember { mutableStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var imageSize by remember { mutableStateOf(IntSize.Zero) }

    // Load saved settings if they exist
    LaunchedEffect(uri) {
        SettingsStore.getCropParams(context, uri.toString()).collect { savedParams ->
            scale = savedParams.scale.coerceIn(1f, 5f)
            offsetX = savedParams.offsetX
            offsetY = savedParams.offsetY
        }
    }

    // Hide system bars while adjusting
    DisposableEffect(Unit) {
        val window = (context as? android.app.Activity)?.window
        val insetsController = window?.let {
            androidx.core.view.WindowCompat.getInsetsController(it, it.decorView)
        }
        
        insetsController?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        
        onDispose {
            insetsController?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
    }

    // Dynamically calculate bounding limits based on container and original image sizes under ContentScale.Crop
    val limits by remember(scale, containerSize, imageSize) {
        derivedStateOf {
            val w = containerSize.width.toFloat()
            val h = containerSize.height.toFloat()
            val iw = imageSize.width.toFloat()
            val ih = imageSize.height.toFloat()

            if (w > 0 && h > 0 && iw > 0 && ih > 0) {
                val factor = minOf(w / iw, h / ih)
                val scaledW = iw * factor
                val scaledH = ih * factor
                Pair(
                    maxOf(0f, (scaledW * scale - w) / 2f),
                    maxOf(0f, (scaledH * scale - h) / 2f)
                )
            } else {
                Pair(0f, 0f)
            }
        }
    }

    // Auto-clamp offsets when limits contract (e.g. zooming out) to prevent black margins
    LaunchedEffect(limits) {
        val (limitX, limitY) = limits
        offsetX = offsetX.coerceIn(-limitX, limitX)
        offsetY = offsetY.coerceIn(-limitY, limitY)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Image Container supporting zoom/pan
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { containerSize = it.size }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        val (limitX, limitY) = limits
                        offsetX = (offsetX + pan.x).coerceIn(-limitX, limitX)
                        offsetY = (offsetY + pan.y).coerceIn(-limitY, limitY)
                    }
                }
        ) {
            if (containerSize != IntSize.Zero) {
                AsyncImage(
                    model = uri,
                    contentDescription = null,
                    onSuccess = { state ->
                        val drawable = state.result.drawable
                        imageSize = IntSize(drawable.intrinsicWidth, drawable.intrinsicHeight)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offsetX,
                            translationY = offsetY
                        ),
                    contentScale = ContentScale.Fit // Start with fit, users can pull and zoom from there
                )
            } else {
                CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        // Top Control Panel
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
            ) {
                Text("취소")
            }

            Text(
                text = "화면 맞춤 조절",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )

            Button(
                onClick = {
                    scope.launch {
                        SettingsStore.saveCropParams(
                            context = context,
                            uri = uri.toString(),
                            params = CropParams(scale, offsetX, offsetY)
                        )
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("저장")
            }
        }

        // Bottom Help Guide
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
                .align(Alignment.BottomCenter)
        ) {
            Surface(
                color = Color.Black.copy(alpha = 0.6f),
                shape = ShapeDefaults.Medium,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "두 손가락으로 확대/축소하고, 드래그하여 위치를 조절하세요.",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}

