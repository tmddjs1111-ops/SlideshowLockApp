package com.example.slideshowlockapp

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.Color
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.background

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Lay out app content behind the status bar and navigation bar (edge-to-edge)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        // Auto-hide system bars immediately if the user swipes to reveal them when locked
        @Suppress("DEPRECATION")
        window.decorView.setOnSystemUiVisibilityChangeListener { visibility ->
            if (viewModel.isLocked.value && (visibility and android.view.View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) {
                val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
                windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
                window.decorView.systemUiVisibility = (
                    android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                )
            }
        }

        setContent {
            val isLocked by viewModel.isLocked.collectAsState()

            LaunchedEffect(isLocked) {
                val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
                if (isLocked) {
                    windowInsetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    windowInsetsController.hide(WindowInsetsCompat.Type.systemBars())
                    
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = (
                        android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                    )

                    try {
                        startLockTask()
                        
                        // Check if Screen Pinning is enabled in device settings
                        window.decorView.postDelayed({
                            val am = getSystemService(android.content.Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                            val isPinned = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                                am.lockTaskModeState != android.app.ActivityManager.LOCK_TASK_MODE_NONE
                            } else {
                                @Suppress("DEPRECATION")
                                am.isInLockTaskMode
                            }
                            
                            if (!isPinned) {
                                android.widget.Toast.makeText(
                                    this@MainActivity,
                                    "완벽한 잠금을 위해 설정 -> 보안에서 '앱 고정' 또는 '화면 고정' 기능을 활성화해주세요.",
                                    android.widget.Toast.LENGTH_LONG
                                ).show()
                            }
                        }, 1000)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                } else {
                    windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE

                    try {
                        stopLockTask()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }

            MaterialTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    AppContent(viewModel)
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (viewModel.isLocked.value) {
            val intent = android.content.Intent(this, MainActivity::class.java).apply {
                addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            }
            startActivity(intent)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus && viewModel.isLocked.value) {
            try {
                @Suppress("WrongConstant")
                val service = getSystemService("statusbar")
                val statusbarManager = Class.forName("android.app.StatusBarManager")
                val collapse = statusbarManager.getMethod("collapsePanels")
                collapse.invoke(service)
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Post a short delay to bring activity back to front if focus is lost
            window.decorView.postDelayed({
                if (viewModel.isLocked.value) {
                    val intent = android.content.Intent(this, MainActivity::class.java).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
                    }
                    startActivity(intent)
                }
            }, 100)
        }
    }
}

enum class Screen {
    MAIN, SETTINGS, SLIDESHOW
}

@Composable
fun AppContent(viewModel: AppViewModel) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentScreen by remember { mutableStateOf(Screen.MAIN) }
    
    val selectedImages by viewModel.selectedImages.collectAsState()
    val isLocked by viewModel.isLocked.collectAsState()
    val adjustingImageUri by viewModel.adjustingImageUri.collectAsState()

    val screensaverTimeout by SettingsStore.getScreensaverTimeout(context).collectAsState(initial = 30)
    var lastInteractionTime by remember { mutableStateOf(System.currentTimeMillis()) }

    // Idle Timer Logic
    LaunchedEffect(lastInteractionTime, screensaverTimeout, currentScreen, selectedImages.size) {
        if (currentScreen != Screen.SLIDESHOW && selectedImages.isNotEmpty()) {
            val timeoutMillis = screensaverTimeout * 1000L
            delay(timeoutMillis)
            currentScreen = Screen.SLIDESHOW
            viewModel.setLocked(true)
        }
    }

    // Restore saved images on launch
    LaunchedEffect(Unit) {
        SettingsStore.getSelectedImages(context).collect { savedUriStrings ->
            if (viewModel.selectedImages.value.isEmpty() && savedUriStrings.isNotEmpty()) {
                val restoredUris = savedUriStrings.map { Uri.parse(it) }
                viewModel.setImages(restoredUris)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent(PointerEventPass.Initial)
                        lastInteractionTime = System.currentTimeMillis()
                    }
                }
            }
    ) {
        if (adjustingImageUri != null) {
            ImageAdjustScreen(
                uri = adjustingImageUri!!,
                onDismiss = { viewModel.setAdjustingImage(null) }
            )
        } else {
            when (currentScreen) {
                Screen.MAIN -> MainScreen(
                    onSettingsClick = { 
                        currentScreen = Screen.SETTINGS 
                        lastInteractionTime = System.currentTimeMillis()
                    },
                    onStartSlideshow = {
                        currentScreen = Screen.SLIDESHOW
                        viewModel.setLocked(true)
                        lastInteractionTime = System.currentTimeMillis()
                    },
                    selectedImages = selectedImages,
                    onImagesSelected = { newUris -> 
                        viewModel.setImages(newUris) 
                        lastInteractionTime = System.currentTimeMillis()
                        coroutineScope.launch {
                            SettingsStore.saveSelectedImages(context, newUris.map { it.toString() })
                        }
                    },
                    onAdjustImage = { uri ->
                        viewModel.setAdjustingImage(uri)
                    }
                )
                Screen.SETTINGS -> SettingsScreen(
                    onBack = { 
                        currentScreen = Screen.MAIN 
                        lastInteractionTime = System.currentTimeMillis()
                    }
                )
                Screen.SLIDESHOW -> SlideshowScreen(
                    uris = selectedImages,
                    isLocked = isLocked,
                    onUnlock = {
                        viewModel.setLocked(false)
                        currentScreen = Screen.MAIN
                        lastInteractionTime = System.currentTimeMillis()
                    },
                    onBack = { 
                        currentScreen = Screen.MAIN 
                        lastInteractionTime = System.currentTimeMillis()
                    }
                )
            }
        }
    }
}

@Composable
fun MainScreen(
    onSettingsClick: () -> Unit,
    onStartSlideshow: () -> Unit,
    selectedImages: List<Uri>,
    onImagesSelected: (List<Uri>) -> Unit,
    onAdjustImage: (Uri) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    val pickMultipleMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            onImagesSelected(uris)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("슬라이드쇼 잠금 앱", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = {
            pickMultipleMedia.launch(arrayOf("image/*"))
        }) {
            Text("갤러리에서 사진 선택")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text("선택된 사진: ${selectedImages.size}장", style = MaterialTheme.typography.titleMedium)

        if (selectedImages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(selectedImages) { uri ->
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .fillMaxHeight()
                    ) {
                        Card(
                            modifier = Modifier.fillMaxSize(),
                            shape = ShapeDefaults.Medium
                        ) {
                            AsyncImage(
                                model = uri,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // Delete Overlay Button (Top Right)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(24.dp)
                                .background(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = androidx.compose.foundation.shape.CircleShape
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onImagesSelected(selectedImages.filter { it != uri })
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✕", color = Color.White, style = MaterialTheme.typography.bodySmall)
                        }

                        // Crop/Adjust Overlay Button (Bottom Center)
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                                    shape = ShapeDefaults.ExtraSmall
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    onAdjustImage(uri)
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("위치 조절", color = Color.White, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onStartSlideshow, 
            enabled = selectedImages.isNotEmpty()
        ) {
            Text("슬라이드쇼 시작 (잠금)")
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(onClick = onSettingsClick) {
            Text("설정")
        }
    }
}
