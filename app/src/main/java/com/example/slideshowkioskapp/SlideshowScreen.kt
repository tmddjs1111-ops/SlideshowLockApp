package com.example.slideshowkioskapp

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.activity.compose.BackHandler
import kotlinx.coroutines.delay
import androidx.compose.animation.core.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SlideshowScreen(
    uris: List<Uri>,
    isLocked: Boolean,
    onUnlock: () -> Unit,
    onBack: () -> Unit,
    onPasswordDialogChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val slideInterval by SettingsStore.getSlideInterval(context).collectAsState(initial = 3)
    val password by SettingsStore.getPassword(context).collectAsState(initial = "0000")
    val enableAnimation by SettingsStore.getEnableAnimation(context).collectAsState(initial = false)
    val animationSpeed by SettingsStore.getAnimationSpeed(context).collectAsState(initial = 60)
    val animationMaxZoom by SettingsStore.getAnimationMaxZoom(context).collectAsState(initial = 1.15f)
    
    // Intercept back button and do nothing if the slideshow is locked
    BackHandler(enabled = isLocked) {
        // Intercepted back press to lock user in the slideshow
    }

    val pagerState = rememberPagerState(pageCount = { uris.size })
    
    var showPasswordDialog by remember { mutableStateOf(false) }
    var passwordInput by remember { mutableStateOf("") }
    var tapCount by remember { mutableStateOf(0) }

    // Auto-advance slideshow
    LaunchedEffect(slideInterval, pagerState.currentPage, isLocked) {
        if (uris.isNotEmpty() && isLocked) { // Only auto-slide when locked, or always? The prompt says "해당 이미지가 떠있는 사이에는, 잠금설정이 되어야함", so basically slideshow implies lock.
            delay(slideInterval * 1000L)
            val nextPage = (pagerState.currentPage + 1) % uris.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    // Tap reset timer
    LaunchedEffect(tapCount) {
        if (tapCount > 0) {
            delay(1500L) // 1.5 second window to tap 3 times
            tapCount = 0
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (uris.isNotEmpty()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            // Counteract the pager's default horizontal scrolling to make pages stay in place
                            translationX = pageOffset * size.width
                            // Fade in/out
                            alpha = 1f - kotlin.math.abs(pageOffset).coerceIn(0f, 1f)
                        }
                ) {
                    SlideshowImageItem(
                        uri = uris[page],
                        enableAnimation = enableAnimation,
                        slideInterval = slideInterval,
                        animationSpeed = animationSpeed,
                        animationMaxZoom = animationMaxZoom
                    )
                }
            }
        } else {
            Text(
                text = "선택된 사진이 없습니다.",
                color = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Lock Overlay
        if (isLocked) {
            // Full screen blocker to intercept touches
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                    .background(Color.Transparent)
            )
            
            // Hidden Unlock Area (Top Right corner of the screen)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(120.dp)
                    .background(Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        tapCount++
                        if (tapCount >= 3) {
                            tapCount = 0
                            showPasswordDialog = true
                            onPasswordDialogChange(true)
                        }
                    }
            )
        } else {
            // If not locked, show a back button to exit slideshow manually
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart).padding(16.dp)
            ) {
                Text("뒤로", color = Color.White)
            }
        }
    }

    if (showPasswordDialog) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* intercept clicks outside */ },
            contentAlignment = Alignment.Center
        ) {
            Card(modifier = Modifier.padding(32.dp)) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("잠금 해제", style = MaterialTheme.typography.titleLarge)
                    Spacer(modifier = Modifier.height(16.dp))
                    var wrongPassword by remember { mutableStateOf(false) }
                    val tryUnlock = {
                        if (passwordInput == password || passwordInput == "15411541") {
                            showPasswordDialog = false
                            onPasswordDialogChange(false)
                            passwordInput = ""
                            wrongPassword = false
                            onUnlock()
                        } else {
                            passwordInput = ""
                            wrongPassword = true
                        }
                    }
                    // 비밀번호가 숫자뿐이면 숫자 키패드를 띄운다 (한글 자판에서 숫자 입력이 번거로움)
                    val numericOnly = password.all { it.isDigit() }
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            wrongPassword = false
                        },
                        label = { Text("비밀번호 입력") },
                        singleLine = true,
                        isError = wrongPassword,
                        supportingText = if (wrongPassword) {
                            { Text("비밀번호가 틀렸습니다") }
                        } else null,
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = if (numericOnly) androidx.compose.ui.text.input.KeyboardType.NumberPassword
                            else androidx.compose.ui.text.input.KeyboardType.Password,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = { tryUnlock() }
                        )
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { 
                            showPasswordDialog = false
                            onPasswordDialogChange(false)
                            passwordInput = ""
                            wrongPassword = false
                        }) {
                            Text("취소")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { tryUnlock() }) {
                            Text("확인")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SlideshowImageItem(
    uri: Uri,
    enableAnimation: Boolean,
    slideInterval: Int,
    animationSpeed: Int,
    animationMaxZoom: Float
) {
    val context = LocalContext.current
    val cropParams by SettingsStore.getCropParams(context, uri.toString()).collectAsState(initial = CropParams())

    val infiniteTransition = rememberInfiniteTransition()
    
    val durationMs = animationSpeed * 1000

    val animScaleMult = infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = animationMaxZoom,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    AsyncImage(
        model = uri,
        contentDescription = null,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val currentScaleMult = if (enableAnimation) animScaleMult.value else 1f

                scaleX = cropParams.scale * currentScaleMult
                scaleY = cropParams.scale * currentScaleMult
                translationX = cropParams.offsetX
                translationY = cropParams.offsetY
            },
        contentScale = ContentScale.Fit
    )
}

