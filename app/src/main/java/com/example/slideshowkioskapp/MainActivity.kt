package com.example.slideshowkioskapp

import android.net.Uri
import android.os.Bundle
import android.content.Context
import android.content.ComponentName
import android.app.admin.DevicePolicyManager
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.Image

import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.activity.compose.BackHandler

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    private var topOverlayView: android.view.View? = null
    private var bottomOverlayView: android.view.View? = null
    private var isOverlayAdded = false

    private fun showOverlay() {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            val intent = android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
            startActivity(intent)
            return
        }

        if (!isOverlayAdded) {
            val windowManager = getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
            
            val heightPx = android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_DIP, 100f, resources.displayMetrics
            ).toInt()

            // Top Overlay
            topOverlayView = android.view.View(this).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnTouchListener { _, _ -> true } // Block touches to status bar area
            }
            val topParams = android.view.WindowManager.LayoutParams(
                android.view.WindowManager.LayoutParams.MATCH_PARENT,
                heightPx,
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) 
                    android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else 
                    @Suppress("DEPRECATION") android.view.WindowManager.LayoutParams.TYPE_PHONE,
                android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSPARENT
            ).apply { gravity = android.view.Gravity.TOP }
            
            windowManager.addView(topOverlayView, topParams)

            // Bottom Overlay
            bottomOverlayView = android.view.View(this).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                setOnTouchListener { _, _ -> true } // Block touches to navigation bar area
            }
            val bottomParams = android.view.WindowManager.LayoutParams(
                android.view.WindowManager.LayoutParams.MATCH_PARENT,
                heightPx,
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) 
                    android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else 
                    @Suppress("DEPRECATION") android.view.WindowManager.LayoutParams.TYPE_PHONE,
                android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                android.view.WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSPARENT
            ).apply { gravity = android.view.Gravity.BOTTOM }

            windowManager.addView(bottomOverlayView, bottomParams)

            isOverlayAdded = true
        }
    }

    private fun hideOverlay() {
        if (isOverlayAdded) {
            val windowManager = getSystemService(android.content.Context.WINDOW_SERVICE) as android.view.WindowManager
            topOverlayView?.let { windowManager.removeView(it) }
            bottomOverlayView?.let { windowManager.removeView(it) }
            topOverlayView = null
            bottomOverlayView = null
            isOverlayAdded = false
        }
    }

    private fun setBottomOverlayVisible(visible: Boolean) {
        bottomOverlayView?.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
    }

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

        KioskPolicy.ensureDefaultHome(this)
        KioskPolicy.applyDevicePolicies(this)

        setContent {
            val isLocked by viewModel.isLocked.collectAsState()
            val isPasswordDialogShowing by viewModel.isPasswordDialogShowing.collectAsState()
            val allowedApps by SettingsStore.getAllowedApps(this@MainActivity).collectAsState(initial = emptyList())

            LaunchedEffect(isLocked, isPasswordDialogShowing, allowedApps) {
                val windowInsetsController = WindowCompat.getInsetsController(window, window.decorView)
                val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
                val adminComponent = ComponentName(this@MainActivity, KioskDeviceAdminReceiver::class.java)
                val isDeviceOwner = dpm.isDeviceOwnerApp(packageName)

                // 슬라이드쇼(잠금) 중에는 화면이 꺼지지 않게 한다.
                if (isLocked) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }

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

                    if (isDeviceOwner) {
                        try {
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                                dpm.setLockTaskFeatures(adminComponent, DevicePolicyManager.LOCK_TASK_FEATURE_NONE)
                            }
                            val packagesToLock = (listOf(packageName) + allowedApps).toTypedArray()
                            dpm.setLockTaskPackages(adminComponent, packagesToLock)
                            startLockTask()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    } else {
                        showOverlay()
                        setBottomOverlayVisible(!isPasswordDialogShowing)
                    }
                } else {
                    windowInsetsController.show(WindowInsetsCompat.Type.systemBars())
                    @Suppress("DEPRECATION")
                    window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE

                    if (isDeviceOwner) {
                        try {
                            stopLockTask()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    } else {
                        hideOverlay()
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

    override fun onResume() {
        super.onResume()
        // 이 앱으로 돌아오면 알림창을 다시 막는다.
        KioskPolicy.setStatusBarBlocked(this, true)
        // 화면 잠금을 나중에 '없음'으로 바꿔도 앱으로 돌아오면 바로 잠금화면을 끈다.
        KioskPolicy.applyDevicePolicies(this)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        if (dpm.isDeviceOwnerApp(packageName)) {
            return
        }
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

            // Aggressive Focus Recovery Loop (Brute-force hack for Recents button)
            var count = 0
            val handler = android.os.Handler(android.os.Looper.getMainLooper())
            val runnable = object : Runnable {
                override fun run() {
                    if (viewModel.isLocked.value && viewModel.adjustingImageUri.value == null && !hasWindowFocus()) {
                        try {
                            val intent = android.content.Intent(this@MainActivity, MainActivity::class.java).apply {
                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP)
                            }
                            startActivity(intent)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        
                        count++
                        if (count < 10) { // Try every 500ms for up to 5 seconds
                            handler.postDelayed(this, 500)
                        }
                    }
                }
            }
            handler.postDelayed(runnable, 200)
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

    BackHandler(enabled = isLocked) {
        // Block back button when locked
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
                    },
                    onPasswordDialogChange = { showing ->
                        viewModel.setPasswordDialogShowing(showing)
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
    val allowedApps by SettingsStore.getAllowedApps(context).collectAsState(initial = emptyList())
    val pm = context.packageManager
    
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
        Text("슬라이드쇼 키오스크", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = {
            pickMultipleMedia.launch(arrayOf("image/*"))
        }) {
            Text("갤러리에서 사진 선택")
        }

        if (allowedApps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("허용된 앱", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(100.dp),
                contentPadding = PaddingValues(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allowedApps) { pkg ->
                    val appInfo = remember(pkg) {
                        try {
                            pm.getApplicationInfo(pkg, 0)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    val icon = remember(appInfo) { appInfo?.loadIcon(pm) }
                    val label = remember(appInfo) { appInfo?.let { pm.getApplicationLabel(it).toString() } ?: "알 수 없음" }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(80.dp)
                            .clickable {
                                val intent = pm.getLaunchIntentForPackage(pkg)
                                if (intent != null) {
                                    context.startActivity(intent)
                                }
                            }
                    ) {
                        if (icon != null) {
                            Image(
                                bitmap = icon.toBitmap().asImageBitmap(),
                                contentDescription = label,
                                modifier = Modifier.size(48.dp)
                            )
                        } else {
                            Box(modifier = Modifier.size(48.dp).background(Color.Gray))
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(label, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                }
            }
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

