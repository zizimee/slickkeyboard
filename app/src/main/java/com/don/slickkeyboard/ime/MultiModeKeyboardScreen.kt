package com.don.slickkeyboard.ime

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.don.slickkeyboard.R
import com.don.slickkeyboard.data.KeyboardSettings
import com.don.slickkeyboard.data.KeyboardSettingsRepository
import com.don.slickkeyboard.model.*
import com.don.slickkeyboard.util.ClipboardHistoryManager
import com.don.slickkeyboard.util.HapticHelper
import com.don.slickkeyboard.voice.ImeVoiceRecognizer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MultiModeKeyboardScreen(
    sessionKey: Int,
    forceStopVoiceSignal: Int,
    initialMode: KeyboardMode,
    imeActionLabel: String,
    canSwitchNextIme: Boolean,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onSwitchNextIme: () -> Unit,
    onHangulCharFlicked: (Char) -> Unit,
    onDirectTextCommit: (String) -> Unit,
    onDeleteBeforeCursor: (Int) -> Unit,
    onFlushHangul: () -> Unit,
    onBackspace: (isFastRepeat: Boolean) -> Unit,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onActionEnter: () -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scope = rememberCoroutineScope()

    val settingsRepo = remember { KeyboardSettingsRepository(context) }
    val settings by settingsRepo.settingsFlow.collectAsState(initial = KeyboardSettings())

    val hapticHelper = remember { HapticHelper(context) }
    val clipboardManager = remember { ClipboardHistoryManager(context) }

    DisposableEffect(Unit) {
        clipboardManager.startObserving()
        onDispose { clipboardManager.stopObserving() }
    }

    var currentMode by remember(sessionKey) { mutableStateOf(initialMode) }
    var shiftState by remember(sessionKey) { mutableStateOf(ShiftState.OFF) }
    var symbolPage by remember { mutableIntStateOf(1) }
    var isCursorDragging by remember { mutableStateOf(false) }
    var activeFlickKeyId by remember { mutableStateOf<Any?>(null) }

    var voiceState by remember { mutableStateOf<ImeVoiceRecognizer.VoiceState>(ImeVoiceRecognizer.VoiceState.Idle) }
    var partialPreview by remember { mutableStateOf("") }
    var lastSpokenLength by remember { mutableIntStateOf(0) }

    LaunchedEffect(voiceState) {
        onKeepScreenOnChanged(voiceState is ImeVoiceRecognizer.VoiceState.Listening)
    }

    LaunchedEffect(lastSpokenLength) {
        if (lastSpokenLength > 0) {
            delay(6000L)
            lastSpokenLength = 0
        }
    }

    val voiceRecognizer = remember {
        ImeVoiceRecognizer(
            context = context,
            onStateChanged = { state ->
                voiceState = state
                if (state is ImeVoiceRecognizer.VoiceState.Idle) partialPreview = ""
            },
            onPartialText = { partialPreview = it },
            onFinalText = { final ->
                partialPreview = ""
                onFlushHangul()
                val committed = "$final "
                onDirectTextCommit(committed)
                lastSpokenLength = committed.length
            }
        )
    }

    LaunchedEffect(forceStopVoiceSignal) {
        if (forceStopVoiceSignal > 0) {
            voiceRecognizer.stopListening()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onKeepScreenOnChanged(false)
            voiceRecognizer.stopListening()
        }
    }

    fun triggerHaptic(multiplier: Int = 1) {
        val level = (settings.hapticStrength * multiplier).coerceAtMost(3)
        hapticHelper.tick(level)
    }

    fun pauseVoiceIfListening() {
        if (voiceState is ImeVoiceRecognizer.VoiceState.Listening) {
            voiceRecognizer.stopListening()
        }
    }

    fun switchMode(target: KeyboardMode) {
        triggerHaptic()
        pauseVoiceIfListening()
        onFlushHangul()
        currentMode = target
        if (target == KeyboardMode.SYMBOLS) symbolPage = 1
    }

    val oneHanded = OneHandedMode.fromCode(settings.oneHandedMode)
    val baseHeight = if (isLandscape) 144f else 208f
    val mainAreaHeight = (baseHeight * settings.heightScale).dp
    val dingulRowHeight = ((baseHeight * settings.heightScale - 12f) / 4f).dp
    val threeRowHeight = ((baseHeight * settings.heightScale - 8f) / 3f).dp
    val bottomBarHeight = if (isLandscape) 38.dp else 44.dp
    val defaultToolbarTitle = stringResource(R.string.toolbar_title_default)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF14161B))
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(if (!isLandscape && oneHanded != OneHandedMode.NONE) 0.84f else 1.0f)
                .align(
                    when {
                        isLandscape || oneHanded == OneHandedMode.NONE -> Alignment.Center
                        oneHanded == OneHandedMode.LEFT -> Alignment.CenterStart
                        else -> Alignment.CenterEnd
                    }
                )
                .background(Color(0xFF1C1E24))
                .padding(
                    start = if (isLandscape) 24.dp else 5.dp,
                    end = if (isLandscape) 24.dp else 5.dp,
                    top = 6.dp,
                    bottom = 5.dp
                )
        ) {
            // 1. 상단 툴바
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .zIndex(1f)
                    .padding(bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        val next = if (currentMode == KeyboardMode.EMOJI) initialMode else KeyboardMode.EMOJI
                        switchMode(next)
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.height(32.dp).widthIn(min = 32.dp)
                ) {
                    Text(
                        text = if (currentMode == KeyboardMode.EMOJI) "⌨️" else "😊",
                        fontSize = 15.sp
                    )
                }

                TextButton(
                    onClick = {
                        val next = if (currentMode == KeyboardMode.CLIPBOARD) initialMode else KeyboardMode.CLIPBOARD
                        switchMode(next)
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.height(32.dp).widthIn(min = 32.dp)
                ) {
                    Text(
                        text = if (currentMode == KeyboardMode.CLIPBOARD) "⌨️" else "📋",
                        fontSize = 15.sp
                    )
                }

                if (!isLandscape) {
                    TextButton(
                        onClick = {
                            triggerHaptic()
                            val nextCode = (settings.oneHandedMode + 1) % 3
                            scope.launch { settingsRepo.updateOneHandedMode(nextCode) }
                        },
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        modifier = Modifier.height(32.dp).widthIn(min = 34.dp)
                    ) {
                        Text(
                            text = when (oneHanded) {
                                OneHandedMode.NONE -> "↔"
                                OneHandedMode.LEFT -> "◀손"
                                OneHandedMode.RIGHT -> "손▶"
                            },
                            color = if (oneHanded != OneHandedMode.NONE) Color(0xFF90CAF9) else Color(0xFF9EA3AB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = when {
                        isCursorDragging -> "◀ 커서 이동 ▶"
                        voiceState is ImeVoiceRecognizer.VoiceState.Listening ->
                            if (partialPreview.isNotEmpty()) "인식: $partialPreview" else "말씀하세요..."
                        voiceState is ImeVoiceRecognizer.VoiceState.Error ->
                            (voiceState as ImeVoiceRecognizer.VoiceState.Error).message
                        else -> when (currentMode) {
                            KeyboardMode.HANGUL_FLICK -> defaultToolbarTitle
                            KeyboardMode.ENGLISH_QWERTY -> "QWERTY"
                            KeyboardMode.SYMBOLS -> "기호 ($symbolPage/2)"
                            KeyboardMode.EMOJI -> "이모지"
                            KeyboardMode.CLIPBOARD -> "클립보드"
                        }
                    },
                    color = when {
                        isCursorDragging -> Color(0xFFFFD54F)
                        voiceState is ImeVoiceRecognizer.VoiceState.Listening -> Color(0xFF64B5F6)
                        else -> Color(0xFF9EA3AB)
                    },
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )

                if (lastSpokenLength > 0) {
                    TextButton(
                        onClick = {
                            triggerHaptic()
                            onDeleteBeforeCursor(lastSpokenLength)
                            lastSpokenLength = 0
                        },
                        contentPadding = PaddingValues(horizontal = 5.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(text = "↩취소", color = Color(0xFFFFAB91), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (voiceState is ImeVoiceRecognizer.VoiceState.Listening) {
                    TextButton(
                        onClick = {
                            triggerHaptic()
                            onFlushHangul()
                            onDirectTextCommit(". ")
                        },
                        contentPadding = PaddingValues(horizontal = 5.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(text = "마침표", color = Color(0xFF90CAF9), fontSize = 11.sp)
                    }
                }

                Button(
                    onClick = {
                        triggerHaptic(2)
                        if (voiceState is ImeVoiceRecognizer.VoiceState.Listening) {
                            voiceRecognizer.stopListening()
                        } else {
                            onFlushHangul()
                            voiceRecognizer.startListening(continuous = settings.continuousVoice)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (voiceState is ImeVoiceRecognizer.VoiceState.Listening)
                            Color(0xFFE53935) else Color(0xFF2E7D32)
                    ),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = if (voiceState is ImeVoiceRecognizer.VoiceState.Listening) "⏹ 중지" else "🎙 음성",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // 2. 메인 키 영역 (4행 x 4열 딩굴 배열 + 왕복 플릭)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(mainAreaHeight)
                    .zIndex(5f)
            ) {
                when (currentMode) {
                    KeyboardMode.HANGUL_FLICK -> {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            DingulKeyMap.rows.forEach { rowSpecs ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    rowSpecs.forEach { spec ->
                                        if (spec.isBackspace) {
                                            RepeatableBackspaceButton(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(dingulRowHeight),
                                                onBackspace = { isFastRepeat ->
                                                    pauseVoiceIfListening()
                                                    triggerHaptic()
                                                    onBackspace(isFastRepeat)
                                                }
                                            )
                                        } else {
                                            FlickKeyButton(
                                                spec = spec,
                                                thresholdDp = settings.flickThresholdDp,
                                                showGuide = settings.showBeginnerGuide,
                                                activeKeyId = activeFlickKeyId,
                                                onKeyDown = { id ->
                                                    pauseVoiceIfListening()
                                                    activeFlickKeyId = id
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(dingulRowHeight),
                                                onTrigger = { char ->
                                                    triggerHaptic()
                                                    lastSpokenLength = 0
                                                    onHangulCharFlicked(char)
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    KeyboardMode.ENGLISH_QWERTY -> {
                        QwertySection(
                            shiftState = shiftState,
                            rowHeight = threeRowHeight,
                            onToggleShift = {
                                triggerHaptic()
                                shiftState = when (shiftState) {
                                    ShiftState.OFF -> ShiftState.ON
                                    ShiftState.ON -> ShiftState.CAPS_LOCK
                                    ShiftState.CAPS_LOCK -> ShiftState.OFF
                                }
                            },
                            onKeyCommit = { text ->
                                pauseVoiceIfListening()
                                triggerHaptic()
                                lastSpokenLength = 0
                                onDirectTextCommit(text)
                                if (shiftState == ShiftState.ON && text.firstOrNull()?.isLetter() == true) {
                                    shiftState = ShiftState.OFF
                                }
                            },
                            onBackspace = { isFastRepeat ->
                                pauseVoiceIfListening()
                                triggerHaptic()
                                onBackspace(isFastRepeat)
                            }
                        )
                    }

                    KeyboardMode.SYMBOLS -> {
                        SymbolsSection(
                            page = symbolPage,
                            rowHeight = threeRowHeight,
                            onTogglePage = {
                                triggerHaptic()
                                symbolPage = if (symbolPage == 1) 2 else 1
                            },
                            onSymbolClick = { sym ->
                                pauseVoiceIfListening()
                                triggerHaptic()
                                lastSpokenLength = 0
                                onDirectTextCommit(sym)
                            },
                            onBackspace = { isFastRepeat ->
                                pauseVoiceIfListening()
                                triggerHaptic()
                                onBackspace(isFastRepeat)
                            }
                        )
                    }

                    KeyboardMode.EMOJI -> {
                        EmojiSection(
                            onEmojiClick = { emoji ->
                                pauseVoiceIfListening()
                                triggerHaptic()
                                lastSpokenLength = 0
                                onDirectTextCommit(emoji)
                            }
                        )
                    }

                    KeyboardMode.CLIPBOARD -> {
                        ClipboardAndPhrasesSection(
                            recentClips = clipboardManager.recentClips,
                            quickPhrases = settings.quickPhrases,
                            onSelectText = { text ->
                                pauseVoiceIfListening()
                                triggerHaptic()
                                lastSpokenLength = 0
                                onFlushHangul()
                                onDirectTextCommit(text)
                            }
                        )
                    }
                }
            }

            // 3. 최하단 공통 제어 바
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(1f)
                    .padding(top = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ActionKeyButton(
                    label = if (currentMode == KeyboardMode.SYMBOLS) "가/A" else "?123",
                    modifier = Modifier
                        .weight(0.95f)
                        .height(bottomBarHeight),
                    containerColor = if (currentMode == KeyboardMode.SYMBOLS) Color(0xFF455A64) else Color(0xFF323642),
                    onClick = {
                        val next = if (currentMode == KeyboardMode.SYMBOLS) KeyboardMode.HANGUL_FLICK else KeyboardMode.SYMBOLS
                        switchMode(next)
                    }
                )

                ActionKeyButton(
                    label = if (currentMode == KeyboardMode.ENGLISH_QWERTY) "한글" else "영문",
                    modifier = Modifier
                        .weight(0.9f)
                        .height(bottomBarHeight),
                    containerColor = Color(0xFF323642),
                    onClick = {
                        val next = if (currentMode == KeyboardMode.ENGLISH_QWERTY) {
                            KeyboardMode.HANGUL_FLICK
                        } else {
                            KeyboardMode.ENGLISH_QWERTY
                        }
                        switchMode(next)
                    }
                )

                if (canSwitchNextIme) {
                    ActionKeyButton(
                        label = "🌐",
                        modifier = Modifier
                            .weight(0.75f)
                            .height(bottomBarHeight),
                        containerColor = Color(0xFF323642),
                        onClick = {
                            pauseVoiceIfListening()
                            triggerHaptic()
                            onFlushHangul()
                            onSwitchNextIme()
                        }
                    )
                }

                if (currentMode == KeyboardMode.ENGLISH_QWERTY) {
                    ActionKeyButton(
                        label = ",",
                        modifier = Modifier
                            .weight(0.65f)
                            .height(bottomBarHeight),
                        containerColor = Color(0xFF2D3039),
                        onClick = {
                            pauseVoiceIfListening()
                            triggerHaptic()
                            onDirectTextCommit(",")
                        }
                    )
                }

                SpaceTrackpadButton(
                    modifier = Modifier
                        .weight(
                            when {
                                currentMode == KeyboardMode.ENGLISH_QWERTY -> 1.7f
                                canSwitchNextIme -> 2.1f
                                else -> 2.6f
                            }
                        )
                        .height(bottomBarHeight),
                    onSpaceTap = {
                        pauseVoiceIfListening()
                        triggerHaptic()
                        lastSpokenLength = 0
                        onSpace()
                    },
                    onDragStateChanged = { isCursorDragging = it },
                    onCursorStep = { step ->
                        pauseVoiceIfListening()
                        triggerHaptic()
                        onMoveCursor(step)
                    }
                )

                if (currentMode == KeyboardMode.HANGUL_FLICK) {
                    ActionKeyButton(
                        label = "ㅋㅋㅋ",
                        modifier = Modifier
                            .weight(0.95f)
                            .height(bottomBarHeight),
                        containerColor = Color(0xFF2D3039),
                        onClick = {
                            pauseVoiceIfListening()
                            triggerHaptic()
                            onFlushHangul()
                            onDirectTextCommit("ㅋㅋㅋ")
                        }
                    )
                } else if (currentMode == KeyboardMode.ENGLISH_QWERTY) {
                    ActionKeyButton(
                        label = ".",
                        modifier = Modifier
                            .weight(0.65f)
                            .height(bottomBarHeight),
                        containerColor = Color(0xFF2D3039),
                        onClick = {
                            pauseVoiceIfListening()
                            triggerHaptic()
                            onDirectTextCommit(".")
                        }
                    )
                } else {
                    RepeatableBackspaceButton(
                        modifier = Modifier
                            .weight(0.95f)
                            .height(bottomBarHeight),
                        onBackspace = { isFastRepeat ->
                            pauseVoiceIfListening()
                            triggerHaptic()
                            onBackspace(isFastRepeat)
                        }
                    )
                }

                val isSpecialAction = imeActionLabel != "↵"
                ActionKeyButton(
                    label = imeActionLabel,
                    modifier = Modifier
                        .weight(1.05f)
                        .height(bottomBarHeight),
                    containerColor = if (isSpecialAction) Color(0xFF1E88E5) else Color(0xFF3949AB),
                    onClick = {
                        pauseVoiceIfListening()
                        triggerHaptic()
                        onActionEnter()
                    }
                )
            }
        }
    }
}

@Composable
private fun SpaceTrackpadButton(
    modifier: Modifier = Modifier,
    onSpaceTap: () -> Unit,
    onDragStateChanged: (Boolean) -> Unit,
    onCursorStep: (Int) -> Unit
) {
    val density = LocalDensity.current
    val stepThresholdPx = with(density) { 22.dp.toPx() }
    var accumulatedDx by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(
                if (isPressed) Color(0xFF4A5262) else Color(0xFF3A3E4A),
                RoundedCornerShape(8.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onSpaceTap() }
                )
            }
            .pointerInput(stepThresholdPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isPressed = true
                        accumulatedDx = 0f
                        onDragStateChanged(true)
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        accumulatedDx += dragAmount
                        val steps = (accumulatedDx / stepThresholdPx).toInt()
                        if (steps != 0) {
                            onCursorStep(steps)
                            accumulatedDx -= steps * stepThresholdPx
                        }
                    },
                    onDragEnd = {
                        isPressed = false
                        accumulatedDx = 0f
                        onDragStateChanged(false)
                    },
                    onDragCancel = {
                        isPressed = false
                        accumulatedDx = 0f
                        onDragStateChanged(false)
                    }
                )
            }
    ) {
        Text(
            text = "◀ 스페이스 ▶",
            color = Color(0xFFD0D4DC),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun RepeatableBackspaceButton(
    modifier: Modifier = Modifier,
    onBackspace: (isFastRepeat: Boolean) -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            delay(400L)
            var repeatCount = 0
            while (isPressed) {
                repeatCount++
                onBackspace(repeatCount >= 5)
                delay(if (repeatCount >= 5) 45L else 60L)
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(
                if (isPressed) Color(0xFF525866) else Color(0xFF3A3E4A),
                RoundedCornerShape(8.dp)
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        onBackspace(false)
                        tryAwaitRelease()
                        isPressed = false
                    }
                )
            }
    ) {
        Text(
            text = "⌫",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun QwertySection(
    shiftState: ShiftState,
    rowHeight: Dp,
    onToggleShift: () -> Unit,
    onKeyCommit: (String) -> Unit,
    onBackspace: (isFastRepeat: Boolean) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyboardLayouts.qwertyRows[0].forEach { ch ->
                val display = if (shiftState != ShiftState.OFF) ch.uppercase() else ch
                val topNum = KeyboardLayouts.qwertyTopFlickNumbers[ch]
                InstantKeyCap(
                    label = display,
                    topHint = topNum,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onCommit = { isUpFlick ->
                        if (isUpFlick && topNum != null) {
                            onKeyCommit(topNum)
                        } else {
                            onKeyCommit(display)
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyboardLayouts.qwertyRows[1].forEach { ch ->
                val display = if (shiftState != ShiftState.OFF) ch.uppercase() else ch
                InstantKeyCap(
                    label = display,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onCommit = { onKeyCommit(display) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ActionKeyButton(
                label = when (shiftState) {
                    ShiftState.OFF -> "⇧"
                    ShiftState.ON -> "⬆"
                    ShiftState.CAPS_LOCK -> "⇪"
                },
                modifier = Modifier.weight(1.4f).height(rowHeight),
                containerColor = if (shiftState != ShiftState.OFF) Color(0xFF3949AB) else Color(0xFF3A3E4A),
                onClick = onToggleShift
            )

            KeyboardLayouts.qwertyRows[2].forEach { ch ->
                val display = if (shiftState != ShiftState.OFF) ch.uppercase() else ch
                InstantKeyCap(
                    label = display,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onCommit = { onKeyCommit(display) }
                )
            }

            RepeatableBackspaceButton(
                modifier = Modifier.weight(1.4f).height(rowHeight),
                onBackspace = onBackspace
            )
        }
    }
}

@Composable
private fun SymbolsSection(
    page: Int,
    rowHeight: Dp,
    onTogglePage: () -> Unit,
    onSymbolClick: (String) -> Unit,
    onBackspace: (isFastRepeat: Boolean) -> Unit
) {
    val rows = if (page == 1) KeyboardLayouts.symbolRowsPage1 else KeyboardLayouts.symbolRowsPage2

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        rows.take(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEach { sym ->
                    InstantKeyCap(
                        label = sym,
                        modifier = Modifier.weight(1f).height(rowHeight),
                        onCommit = { onSymbolClick(sym) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ActionKeyButton(
                label = "$page/2",
                modifier = Modifier.weight(1.4f).height(rowHeight),
                containerColor = Color(0xFF3A3E4A),
                onClick = onTogglePage
            )

            rows[2].forEach { sym ->
                InstantKeyCap(
                    label = sym,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onCommit = { onSymbolClick(sym) }
                )
            }

            RepeatableBackspaceButton(
                modifier = Modifier.weight(1.4f).height(rowHeight),
                onBackspace = onBackspace
            )
        }
    }
}

@Composable
private fun EmojiSection(
    onEmojiClick: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(8),
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF252830), RoundedCornerShape(8.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(KeyboardLayouts.emojis) { emoji ->
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(42.dp)
                    .background(Color(0xFF2F333D), RoundedCornerShape(6.dp))
                    .clickable { onEmojiClick(emoji) }
            ) {
                Text(text = emoji, fontSize = 22.sp)
            }
        }
    }
}

@Composable
private fun ClipboardAndPhrasesSection(
    recentClips: List<String>,
    quickPhrases: List<String>,
    onSelectText: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF252830), RoundedCornerShape(8.dp))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (recentClips.isNotEmpty()) {
            item {
                Text(
                    text = "최근 클립보드",
                    color = Color(0xFF90CAF9),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            items(recentClips) { clip ->
                ClipItemRow(badge = "복사", text = clip, onClick = { onSelectText(clip) })
            }
        }

        item {
            Text(
                text = "자주 쓰는 상용구",
                color = Color(0xFFA5D6A7),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
            )
        }
        items(quickPhrases) { phrase ->
            ClipItemRow(badge = "상용구", text = phrase, onClick = { onSelectText(phrase) })
        }
    }
}

@Composable
private fun ClipItemRow(
    badge: String,
    text: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF2F333D), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(
            text = badge,
            color = Color(0xFF90CAF9),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = text,
            color = Color.White,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun InstantKeyCap(
    label: String,
    topHint: String? = null,
    modifier: Modifier = Modifier,
    onCommit: (isUpFlick: Boolean) -> Unit
) {
    val density = LocalDensity.current
    val upFlickThresholdPx = with(density) { 20.dp.toPx() }
    var isPressed by remember { mutableStateOf(false) }
    var isUpFlick by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .background(
                if (isPressed) Color(0xFF4A5568) else Color(0xFF2D3039),
                RoundedCornerShape(6.dp)
            )
            .pointerInput(label, topHint) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startY = down.position.y
                    isPressed = true
                    isUpFlick = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            change.consume()
                            if (topHint != null) {
                                isUpFlick = (startY - change.position.y) > upFlickThresholdPx
                            }
                        } else {
                            change.consume()
                            break
                        }
                    }

                    onCommit(isUpFlick)
                    isPressed = false
                    isUpFlick = false
                }
            }
            .padding(2.dp)
    ) {
        if (topHint != null) {
            Text(
                text = topHint,
                color = if (isPressed && isUpFlick) Color.Yellow else Color(0xFF90CAF9),
                fontSize = 9.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 2.dp)
            )
        }
        Text(
            text = if (isPressed && isUpFlick && topHint != null) topHint else label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}

@Composable
fun ActionKeyButton(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color(0xFF3A3E4A),
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
