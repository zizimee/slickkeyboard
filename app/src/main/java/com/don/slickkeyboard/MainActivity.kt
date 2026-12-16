package com.don.slickkeyboard

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.don.slickkeyboard.data.KeyboardSettings
import com.don.slickkeyboard.data.KeyboardSettingsRepository
import com.don.slickkeyboard.ime.FlickVoiceImeService
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(0xFF121418)
                ) {
                    SetupAndTestScreen()
                }
            }
        }
    }
}

@Composable
fun SetupAndTestScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasMicPermission by remember { mutableStateOf(checkMicPermission(context)) }
    var isImeEnabled by remember { mutableStateOf(isFlickImeEnabled(context)) }
    var isImeSelected by remember { mutableStateOf(isFlickImeSelected(context)) }
    var testText by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasMicPermission = checkMicPermission(context)
                isImeEnabled = isFlickImeEnabled(context)
                isImeSelected = isFlickImeSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.setup_screen_title),
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = "아래 3단계를 완료하면 모든 앱에서 슬릭 플릭 자판과 원터치 음성 입력을 사용할 수 있습니다.",
            fontSize = 14.sp,
            color = Color(0xFFB0B3B8)
        )

        SetupStepCard(
            stepNumber = "1",
            title = "마이크 권한 허용 (음성 입력용)",
            description = "키보드 상단 '음성' 버튼으로 바로 받아쓰기 위해 필요합니다.",
            isDone = hasMicPermission,
            buttonLabel = if (hasMicPermission) "권한 허용됨" else "마이크 권한 허용하기",
            onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
        )

        SetupStepCard(
            stepNumber = "2",
            title = "시스템 설정에서 키보드 켜기",
            description = "화면 키보드 목록에서 '슬릭키보드' 스위치를 켜주세요.",
            isDone = isImeEnabled,
            buttonLabel = if (isImeEnabled) "활성화 완료" else "키보드 설정 열기",
            onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        )

        SetupStepCard(
            stepNumber = "3",
            title = "기본 키보드로 선택하기",
            description = "입력 방법 선택 팝업에서 '슬릭키보드'를 선택하세요.",
            isDone = isImeSelected,
            buttonLabel = if (isImeSelected) "현재 기본 키보드" else "입력기 선택 팝업 열기",
            onClick = {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
        )

        KeyboardCustomizationCard()

        HorizontalDivider(color = Color(0xFF2C303A))

        Text(
            text = "즉석 키보드 테스트",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
        OutlinedTextField(
            value = testText,
            onValueChange = { testText = it },
            placeholder = { Text("여기를 눌러 플릭 자판과 음성 입력을 테스트하세요") },
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        )

        Text(
            text = "개인정보 보호 안내: 슬릭키보드는 키 입력 내용을 외부 서버로 수집·전송하지 않으며, 음성 인식 시에만 Android 표준 음성 서비스를 호출합니다.",
            fontSize = 12.sp,
            color = Color(0xFF8A909A)
        )
    }
}

@Composable
fun KeyboardCustomizationCard() {
    val context = LocalContext.current
    val repo = remember { KeyboardSettingsRepository(context) }
    val settings by repo.settingsFlow.collectAsState(initial = KeyboardSettings())
    val scope = rememberCoroutineScope()
    var newPhrase by remember { mutableStateOf("") }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E222B)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "키보드 맞춤 설정",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            // 초보자용 4방향 보조 문자 가이드 표시 여부
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "초보자 가이드 (키 상하좌우 글자 표시)",
                    fontSize = 13.sp,
                    color = Color(0xFFD0D4DC),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.showBeginnerGuide,
                    onCheckedChange = { enabled ->
                        scope.launch { repo.updateShowBeginnerGuide(enabled) }
                    }
                )
            }

            val oneHandedLabels = listOf("전체 폭", "왼손 모드", "오른손 모드")
            Text(
                text = "자판 정렬: ${oneHandedLabels[settings.oneHandedMode]}",
                fontSize = 13.sp,
                color = Color(0xFFD0D4DC)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                oneHandedLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = settings.oneHandedMode == idx,
                        onClick = { scope.launch { repo.updateOneHandedMode(idx) } },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            Text(
                text = "자판 높이 배율: ${String.format(Locale.US, "%.2f", settings.heightScale)}x",
                fontSize = 13.sp,
                color = Color(0xFFD0D4DC)
            )
            Slider(
                value = settings.heightScale,
                onValueChange = { v -> scope.launch { repo.updateHeightScale(v) } },
                valueRange = 0.85f..1.25f
            )

            Text(
                text = "플릭 드래그 거리: ${settings.flickThresholdDp.toInt()}dp (낮을수록 민감)",
                fontSize = 13.sp,
                color = Color(0xFFD0D4DC)
            )
            Slider(
                value = settings.flickThresholdDp,
                onValueChange = { v -> scope.launch { repo.updateFlickThreshold(v) } },
                valueRange = 14f..34f
            )

            val hapticLabels = listOf("끔", "약하게", "보통", "강하게")
            Text(
                text = "진동 세기: ${hapticLabels[settings.hapticStrength]}",
                fontSize = 13.sp,
                color = Color(0xFFD0D4DC)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                hapticLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = settings.hapticStrength == idx,
                        onClick = { scope.launch { repo.updateHapticStrength(idx) } },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "음성 입력 시 연속 문장 듣기",
                    fontSize = 13.sp,
                    color = Color(0xFFD0D4DC),
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = settings.continuousVoice,
                    onCheckedChange = { enabled ->
                        scope.launch { repo.updateContinuousVoice(enabled) }
                    }
                )
            }

            HorizontalDivider(color = Color(0xFF2C303A))

            Text(
                text = "자주 쓰는 상용구 관리 (${settings.quickPhrases.size}/12)",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFD0D4DC)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newPhrase,
                    onValueChange = { newPhrase = it },
                    placeholder = { Text("새 상용구 입력", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        scope.launch {
                            repo.addQuickPhrase(newPhrase)
                            newPhrase = ""
                        }
                    }
                ) {
                    Text("추가")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                settings.quickPhrases.forEach { phrase ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF272B36), RoundedCornerShape(6.dp))
                            .padding(start = 10.dp, end = 4.dp, top = 2.dp, bottom = 2.dp)
                    ) {
                        Text(
                            text = phrase,
                            color = Color.White,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { scope.launch { repo.removeQuickPhrase(phrase) } },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("삭제", color = Color(0xFFEF9A9A), fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupStepCard(
    stepNumber: String,
    title: String,
    description: String,
    isDone: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isDone) Color(0xFF1B2B22) else Color(0xFF1E222B)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isDone) "✅ STEP $stepNumber" else "STEP $stepNumber",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDone) Color(0xFF66BB6A) else Color(0xFF64B5F6)
            )
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = description,
                fontSize = 13.sp,
                color = Color(0xFFB0B3B8)
            )
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDone) Color(0xFF2E7D32) else Color(0xFF3949AB)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = buttonLabel, color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun checkMicPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
}

private fun isFlickImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val expectedComponent = ComponentName(context, FlickVoiceImeService::class.java)
    return imm.enabledInputMethodList.any { it.component == expectedComponent }
}

private fun isFlickImeSelected(context: Context): Boolean {
    val currentId = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD
    ) ?: return false
    val expectedId = ComponentName(context, FlickVoiceImeService::class.java).flattenToShortString()
    return currentId == expectedId
}
