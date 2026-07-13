package com.example.slideshowkioskapp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    
    val password by SettingsStore.getPassword(context).collectAsState(initial = "0000")
    val slideInterval by SettingsStore.getSlideInterval(context).collectAsState(initial = 3)
    val screensaverTimeout by SettingsStore.getScreensaverTimeout(context).collectAsState(initial = 30)
    val enableAnimation by SettingsStore.getEnableAnimation(context).collectAsState(initial = false)

    var editPassword by remember { mutableStateOf(password) }
    var editSlideInterval by remember { mutableStateOf(slideInterval.toFloat()) }
    var editScreensaverTimeout by remember { mutableStateOf(screensaverTimeout.toFloat()) }
    var editEnableAnimation by remember { mutableStateOf(enableAnimation) }
    
    val animationSpeed by SettingsStore.getAnimationSpeed(context).collectAsState(initial = 60)
    var editAnimationSpeed by remember { mutableStateOf(animationSpeed.toFloat()) }
    
    val animationMaxZoom by SettingsStore.getAnimationMaxZoom(context).collectAsState(initial = 1.15f)
    var editAnimationMaxZoom by remember { mutableStateOf(animationMaxZoom) }

    // Update local state when flow emits new values
    LaunchedEffect(password) { editPassword = password }
    LaunchedEffect(slideInterval) { editSlideInterval = slideInterval.toFloat() }
    LaunchedEffect(screensaverTimeout) { editScreensaverTimeout = screensaverTimeout.toFloat() }
    LaunchedEffect(enableAnimation) { editEnableAnimation = enableAnimation }
    LaunchedEffect(animationSpeed) { editAnimationSpeed = animationSpeed.toFloat() }
    LaunchedEffect(animationMaxZoom) { editAnimationMaxZoom = animationMaxZoom }

    val allowedApps by SettingsStore.getAllowedApps(context).collectAsState(initial = emptyList())
    var showAppDrawer by remember { mutableStateOf(false) }

    if (showAppDrawer) {
        AppDrawerDialog(
            onDismiss = { showAppDrawer = false },
            onAppSelected = { packageName ->
                coroutineScope.launch {
                    val newApps = allowedApps.toMutableList()
                    if (!newApps.contains(packageName)) {
                        newApps.add(packageName)
                        SettingsStore.saveAllowedApps(context, newApps)
                    }
                    showAppDrawer = false
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("설정") },
                navigationIcon = {
                    Button(onClick = onBack) {
                        Text("뒤로")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text("비밀번호 설정", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = editPassword,
                onValueChange = { editPassword = it },
                label = { Text("비밀번호 (초기값: 0000)") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = {
                coroutineScope.launch {
                    SettingsStore.savePassword(context, editPassword)
                }
            }) {
                Text("비밀번호 저장")
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("슬라이드쇼 전환 시간: ${editSlideInterval.toInt()}초", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = editSlideInterval,
                onValueChange = { editSlideInterval = it },
                onValueChangeFinished = {
                    coroutineScope.launch {
                        SettingsStore.saveSlideInterval(context, editSlideInterval.toInt())
                    }
                },
                valueRange = 1f..30f,
                steps = 28
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = editEnableAnimation,
                    onCheckedChange = { checked ->
                        editEnableAnimation = checked
                        coroutineScope.launch {
                            SettingsStore.saveEnableAnimation(context, checked)
                        }
                    }
                )
                Text("애니메이션 효과 (확대 및 이동)", style = MaterialTheme.typography.bodyLarge)
            }

            if (editEnableAnimation) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("애니메이션 속도 (1주기): ${editAnimationSpeed.toInt()}초", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = editAnimationSpeed,
                    onValueChange = { editAnimationSpeed = it },
                    onValueChangeFinished = {
                        coroutineScope.launch {
                            SettingsStore.saveAnimationSpeed(context, editAnimationSpeed.toInt())
                        }
                    },
                    valueRange = 1f..120f,
                    steps = 118
                )

                Spacer(modifier = Modifier.height(16.dp))
                Text("애니메이션 최대 줌 (배율): ${String.format("%.2f", editAnimationMaxZoom)}배", style = MaterialTheme.typography.titleMedium)
                Slider(
                    value = editAnimationMaxZoom,
                    onValueChange = { editAnimationMaxZoom = it },
                    onValueChangeFinished = {
                        coroutineScope.launch {
                            SettingsStore.saveAnimationMaxZoom(context, editAnimationMaxZoom)
                        }
                    },
                    valueRange = 1.05f..3.0f,
                    steps = 39
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text("화면보호기(잠금) 진입 시간: ${editScreensaverTimeout.toInt()}초", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = editScreensaverTimeout,
                onValueChange = { editScreensaverTimeout = it },
                onValueChangeFinished = {
                    coroutineScope.launch {
                        SettingsStore.saveScreensaverTimeout(context, editScreensaverTimeout.toInt())
                    }
                },
                valueRange = 10f..300f,
                steps = 29
            )

            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // Navigation Mode Warning
            val navMode = remember {
                try {
                    android.provider.Settings.Secure.getInt(context.contentResolver, "navigation_mode", 0)
                } catch (e: Exception) {
                    0
                }
            }
            if (navMode == 2) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("⚠️ 보안 경고: 제스처 내비게이션 감지됨", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "완벽한 화면 잠금을 위해서는 안드로이드 설정에서 내비게이션 바를 '제스처'가 아닌 '버튼' 방식으로 변경해야 합니다. 제스처 방식에서는 잠금이 풀릴 위험이 있습니다.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }


            Text("허용된 앱 관리", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(8.dp))
            
            val pm = context.packageManager
            Column(modifier = Modifier.fillMaxWidth()) {
                allowedApps.forEach { packageName ->
                    val appName = try {
                        val info = pm.getApplicationInfo(packageName, 0)
                        pm.getApplicationLabel(info).toString()
                    } catch (e: Exception) {
                        "알 수 없는 앱 ($packageName)"
                    }
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        Text(appName, style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = {
                            coroutineScope.launch {
                                val newApps = allowedApps.toMutableList()
                                newApps.remove(packageName)
                                SettingsStore.saveAllowedApps(context, newApps)
                            }
                        }) {
                            Text("삭제", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            OutlinedButton(
                onClick = { showAppDrawer = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("홈화면으로 가기")
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    val intent = android.content.Intent(android.provider.Settings.ACTION_SETTINGS)
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("안드로이드 설정")
            }
        }
    }
}

@Composable
fun AppDrawerDialog(onDismiss: () -> Unit, onAppSelected: (String) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    
    val apps = remember {
        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN, null).apply {
            addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        }
        pm.queryIntentActivities(intent, 0).sortedBy { it.loadLabel(pm).toString() }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("설치된 앱 목록") },
        text = {
            LazyColumn(modifier = Modifier.fillMaxHeight(0.7f)) {
                items(apps) { resolveInfo ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onAppSelected(resolveInfo.activityInfo.packageName)
                                onDismiss()
                            }
                            .padding(16.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        val icon = resolveInfo.loadIcon(pm).toBitmap().asImageBitmap()
                        Image(
                            bitmap = icon,
                            contentDescription = null,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(resolveInfo.loadLabel(pm).toString(), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("닫기") }
        }
    )
}

