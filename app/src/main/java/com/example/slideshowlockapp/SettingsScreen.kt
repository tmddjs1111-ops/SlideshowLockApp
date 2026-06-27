package com.example.slideshowlockapp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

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
        }
    }
}
