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
                Text("허용할 앱 추가")
            }

            Spacer(modifier = Modifier.height(8.dp))


            Spacer(modifier = Modifier.height(32.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))
            MasterSettingsSection()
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


/**
 * 마스터 설정: 마스터 비밀번호를 맞혀야 열린다.
 * 안에 완전 잠금(기기 소유자) 상태·해제와 홈화면으로 가기가 있다.
 * 설정 화면을 나가면 다시 닫힌다.
 */
@Composable
fun MasterSettingsSection() {
    val context = LocalContext.current
    var unlocked by remember { mutableStateOf(false) }
    var askPassword by remember { mutableStateOf(false) }
    var isOwner by remember { mutableStateOf(KioskPolicy.isDeviceOwner(context)) }
    var confirmRelease by remember { mutableStateOf(false) }

    if (!unlocked) {
        OutlinedButton(onClick = { askPassword = true }, modifier = Modifier.fillMaxWidth()) {
            Text("마스터 설정")
        }
        if (askPassword) {
            MasterPasswordDialog(
                title = "마스터 설정",
                onDismiss = { askPassword = false },
                onSuccess = {
                    askPassword = false
                    unlocked = true
                }
            )
        }
        return
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text("마스터 설정", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { unlocked = false }) { Text("닫기") }
            }
            Spacer(modifier = Modifier.height(8.dp))

            Text("완전 잠금", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            if (isOwner) {
                Text(
                    "사용 중 (기기 소유자). 잠금 중에는 홈·최근 앱·알림창으로 다른 앱에 갈 수 없고, 허용된 앱만 열 수 있습니다.",
                    style = MaterialTheme.typography.bodySmall
                )
                TextButton(onClick = { confirmRelease = true }) {
                    Text("기기 소유자 해제 (앱 삭제 전에만)", color = MaterialTheme.colorScheme.error)
                }
            } else {
                Text(
                    "⚠️ 꺼져 있습니다. 최근 앱 버튼이나 제스처로 다른 앱에 갈 수 있습니다. " +
                        "완전히 막으려면 기기의 모든 계정을 지운 뒤 PC에서 아래 명령을 한 번 실행하세요.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(KioskPolicy.SETUP_COMMAND, style = MaterialTheme.typography.labelSmall)
            }

            Spacer(modifier = Modifier.height(16.dp))
            OutlinedButton(
                onClick = {
                    KioskPolicy.setStatusBarBlocked(context, false)
                    openOriginalLauncher(context)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("홈화면으로 가기")
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    KioskPolicy.setStatusBarBlocked(context, false)
                    context.startActivity(android.content.Intent(android.provider.Settings.ACTION_SETTINGS))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("안드로이드 설정")
            }
        }
    }

    if (confirmRelease) {
        AlertDialog(
            onDismissRequest = { confirmRelease = false },
            title = { Text("기기 소유자 해제") },
            text = { Text("해제하면 완전 잠금이 꺼지고, 다시 켜려면 PC에서 명령을 다시 실행해야 합니다. 해제할까요?") },
            confirmButton = {
                TextButton(onClick = {
                    KioskPolicy.releaseDeviceOwner(context)
                    isOwner = KioskPolicy.isDeviceOwner(context)
                    confirmRelease = false
                }) { Text("해제", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRelease = false }) { Text("취소") }
            }
        )
    }
}

private const val MASTER_PASSWORD = "15411541"

/** 마스터 비밀번호를 맞게 넣어야만 onSuccess 를 부른다. */
@Composable
fun MasterPasswordDialog(title: String, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var input by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val tryConfirm = {
        if (input == MASTER_PASSWORD) {
            onSuccess()
        } else {
            input = ""
            wrong = true
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = {
                    input = it
                    wrong = false
                },
                label = { Text("마스터 비밀번호") },
                singleLine = true,
                isError = wrong,
                supportingText = if (wrong) {
                    { Text("비밀번호가 틀렸습니다") }
                } else null,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                    keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword,
                    imeAction = androidx.compose.ui.text.input.ImeAction.Done
                ),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                    onDone = { tryConfirm() }
                )
            )
        },
        confirmButton = {
            TextButton(onClick = { tryConfirm() }) { Text("확인") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

/**
 * 이 앱이 아닌 원래 홈 화면(런처)을 연다. 이 앱이 기본 홈으로 고정돼 있으므로
 * 런처에서 홈 버튼을 누르면 다시 이 앱으로 돌아온다.
 */
fun openOriginalLauncher(context: android.content.Context) {
    val pm = context.packageManager
    val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
        .addCategory(android.content.Intent.CATEGORY_HOME)
    val launcher = pm.queryIntentActivities(homeIntent, 0)
        .map { it.activityInfo }
        .firstOrNull {
            it.packageName != context.packageName && it.packageName != "com.android.settings"
        }
    if (launcher == null) {
        android.widget.Toast.makeText(context, "원래 홈 화면 앱을 찾지 못했습니다", android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    try {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_MAIN)
                .addCategory(android.content.Intent.CATEGORY_HOME)
                .setClassName(launcher.packageName, launcher.name)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
