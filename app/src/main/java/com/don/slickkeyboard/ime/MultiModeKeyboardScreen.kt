package com.don.slickkeyboard.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.don.slickkeyboard.R
import com.don.slickkeyboard.data.KeyboardSettings
import com.don.slickkeyboard.data.KeyboardSettingsRepository
import com.don.slickkeyboard.model.*
import com.don.slickkeyboard.util.ClipboardHistoryManager
import com.don.slickkeyboard.util.HapticHelper
import com.don.slickkeyboard.voice.ImeVoiceRecognizer
import kotlinx.coroutines.delay

@Composable
fun MultiModeKeyboardScreen(
    sessionKey: Int,
    initialMode: KeyboardMode,
    imeActionLabel: String,
    canSwitchNextIme: Boolean,
    onSwitchNextIme: () -> Unit,
    onHangulCharFlicked: (Char) -> Unit,
    onDirectTextCommit: (String) -> Unit,
    onFlushHangul: () -> Unit,
    onBackspace: () -> Unit,
    onSpace: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onActionEnter: () -> Unit
) {
    val context = LocalContext.current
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

    var voiceState by remember { mutableStateOf<ImeVoiceRecognizer.VoiceState>(ImeVoiceRecognizer.VoiceState.Idle) }
    var partialPreview by remember { mutableStateOf("") }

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
                onDirectTextCommit("$final ")
            }
        )
    }

    DisposableEffect(Unit) {
        onDispose { voiceRecognizer.stopListening() }
    }

    fun triggerHaptic(multiplier: Int = 1) {
        val level = (settings.hapticStrength * multiplier).coerceAtMost(3)
        hapticHelper.tick(level)
    }

    fun switchMode(target: KeyboardMode) {
        triggerHaptic()
        onFlushHangul()
        currentMode = target
        if (target == KeyboardMode.SYMBOLS) symbolPage = 1
    }

    val mainAreaHeight = (180f * settings.heightScale).dp
    val rowKeyHeight = ((180f * settings.heightScale - 10f) / 3f).dp
    val defaultToolbarTitle = stringResource(R.string.toolbar_title_default)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1C1E24))
            .navigationBarsPadding()
            .padding(horizontal = 5.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = {
                    val next = if (currentMode == KeyboardMode.EMOJI) initialMode else KeyboardMode.EMOJI
                    switchMode(next)
                },
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.height(32.dp)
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
                contentPadding = PaddingValues(horizontal = 6.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = if (currentMode == KeyboardMode.CLIPBOARD) "⌨️" else "📋",
                    fontSize = 15.sp
                )
            }

            Text(
                text = when {
                    isCursorDragging -> "◀ 커서 이동 모드 ▶"
                    voiceState is ImeVoiceRecognizer.VoiceState.Listening ->
                        if (partialPreview.isNotEmpty()) "인식 중: $partialPreview" else "말씀하세요..."
                    voiceState is ImeVoiceRecognizer.VoiceState.Error ->
                        (voiceState as ImeVoiceRecognizer.VoiceState.Error).message
                    else -> when (currentMode) {
                        KeyboardMode.HANGUL_FLICK -> defaultToolbarTitle
                        KeyboardMode.ENGLISH_QWERTY -> "English (QWERTY)"
                        KeyboardMode.SYMBOLS -> "숫자 / 기호 ($symbolPage/2)"
                        KeyboardMode.EMOJI -> "이모지"
                        KeyboardMode.CLIPBOARD -> "클립보드 / 상용구"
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

            if (voiceState is ImeVoiceRecognizer.VoiceState.Listening) {
                TextButton(
                    onClick = {
                        triggerHaptic()
                        onFlushHangul()
                        onDirectTextCommit(". ")
                    },
                    contentPadding = PaddingValues(horizontal = 6.dp),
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
                        voiceRecognizer.startListening(continuous = settings.continuousVoice)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (voiceState is ImeVoiceRecognizer.VoiceState.Listening)
                        Color(0xFFE53935) else Color(0xFF2E7D32)
                ),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text(
                    text = if (voiceState is ImeVoiceRecognizer.VoiceState.Listening) "⏹ 중지" else "🎙 음성입력",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mainAreaHeight)
        ) {
            when (currentMode) {
                KeyboardMode.HANGUL_FLICK -> {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        DingulKeyMap.rows.forEach { rowSpecs ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowSpecs.forEach { spec ->
                                    FlickKeyButton(
                                        spec = spec,
                                        thresholdDp = settings.flickThresholdDp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(rowKeyHeight),
                                        onTrigger = { char ->
                                            triggerHaptic()
                                            onHangulCharFlicked(char)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                KeyboardMode.ENGLISH_QWERTY -> {
                    QwertySection(
                        shiftState = shiftState,
                        rowHeight = rowKeyHeight,
                        onToggleShift = {
                            triggerHaptic()
                            shiftState = when (shiftState) {
                                ShiftState.OFF -> ShiftState.ON
                                ShiftState.ON -> ShiftState.CAPS_LOCK
                                ShiftState.CAPS_LOCK -> ShiftState.OFF
                            }
                        },
                        onKeyClick = { rawChar ->
                            triggerHaptic()
                            val out = if (shiftState != ShiftState.OFF) rawChar.uppercase() else rawChar
                            onDirectTextCommit(out)
                            if (shiftState == ShiftState.ON) shiftState = ShiftState.OFF
                        },
                        onBackspace = {
                            triggerHaptic()
                            onBackspace()
                        }
                    )
                }

                KeyboardMode.SYMBOLS -> {
                    SymbolsSection(
                        page = symbolPage,
                        rowHeight = rowKeyHeight,
                        onTogglePage = {
                            triggerHaptic()
                            symbolPage = if (symbolPage == 1) 2 else 1
                        },
                        onSymbolClick = { sym ->
                            triggerHaptic()
                            onDirectTextCommit(sym)
                        },
                        onBackspace = {
                            triggerHaptic()
                            onBackspace()
                        }
                    )
                }

                KeyboardMode.EMOJI -> {
                    EmojiSection(
                        onEmojiClick = { emoji ->
                            triggerHaptic()
                            onDirectTextCommit(emoji)
                        }
                    )
                }

                KeyboardMode.CLIPBOARD -> {
                    ClipboardAndPhrasesSection(
                        recentClips = clipboardManager.recentClips,
                        quickPhrases = settings.quickPhrases,
                        onSelectText = { text ->
                            triggerHaptic()
                            onFlushHangul()
                            onDirectTextCommit(text)
                        }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ActionKeyButton(
                label = if (currentMode == KeyboardMode.SYMBOLS) "가/A" else "!#1",
                modifier = Modifier
                    .weight(1.0f)
                    .height(44.dp),
                containerColor = if (currentMode == KeyboardMode.SYMBOLS) Color(0xFF455A64) else Color(0xFF323642),
                onClick = {
                    val next = if (currentMode == KeyboardMode.SYMBOLS) KeyboardMode.HANGUL_FLICK else KeyboardMode.SYMBOLS
                    switchMode(next)
                }
            )

            ActionKeyButton(
                label = if (currentMode == KeyboardMode.ENGLISH_QWERTY) "한글" else "영문",
                modifier = Modifier
                    .weight(1.0f)
                    .height(44.dp),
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
                        .weight(0.85f)
                        .height(44.dp),
                    containerColor = Color(0xFF323642),
                    onClick = {
                        triggerHaptic()
                        onFlushHangul()
                        onSwitchNextIme()
                    }
                )
            }

            SpaceTrackpadButton(
                modifier = Modifier
                    .weight(if (canSwitchNextIme) 2.1f else 2.6f)
                    .height(44.dp),
                onSpaceTap = {
                    triggerHaptic()
                    onSpace()
                },
                onDragStateChanged = { isCursorDragging = it },
                onCursorStep = { step ->
                    triggerHaptic()
                    onMoveCursor(step)
                }
            )

            RepeatableBackspaceButton(
                modifier = Modifier
                    .weight(1.0f)
                    .height(44.dp),
                onBackspace = {
                    triggerHaptic()
                    onBackspace()
                }
            )

            val isSpecialAction = imeActionLabel != "↵"
            ActionKeyButton(
                label = imeActionLabel,
                modifier = Modifier
                    .weight(1.1f)
                    .height(44.dp),
                containerColor = if (isSpecialAction) Color(0xFF1E88E5) else Color(0xFF3949AB),
                onClick = {
                    triggerHaptic()
                    onActionEnter()
                }
            )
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
    val stepThresholdPx = with(density) { 16.dp.toPx() }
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
            text = "◀  스페이스  ▶",
            color = Color(0xFFD0D4DC),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RepeatableBackspaceButton(
    modifier: Modifier = Modifier,
    onBackspace: () -> Unit
) {
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed) {
        if (isPressed) {
            delay(400L)
            while (isPressed) {
                onBackspace()
                delay(55L)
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
                        onBackspace()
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
    rowHeight: androidx.compose.ui.unit.Dp,
    onToggleShift: () -> Unit,
    onKeyClick: (String) -> Unit,
    onBackspace: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KeyboardLayouts.qwertyRows[0].forEach { ch ->
                val display = if (shiftState != ShiftState.OFF) ch.uppercase() else ch
                CharKeyCap(
                    label = display,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onClick = { onKeyClick(ch) }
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
                CharKeyCap(
                    label = display,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onClick = { onKeyClick(ch) }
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
                CharKeyCap(
                    label = display,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onClick = { onKeyClick(ch) }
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
    rowHeight: androidx.compose.ui.unit.Dp,
    onTogglePage: () -> Unit,
    onSymbolClick: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = if (page == 1) KeyboardLayouts.symbolRowsPage1 else KeyboardLayouts.symbolRowsPage2

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        rows.take(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEach { sym ->
                    CharKeyCap(
                        label = sym,
                        modifier = Modifier.weight(1f).height(rowHeight),
                        onClick = { onSymbolClick(sym) }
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
                CharKeyCap(
                    label = sym,
                    modifier = Modifier.weight(1f).height(rowHeight),
                    onClick = { onSymbolClick(sym) }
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
private fun CharKeyCap(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(Color(0xFF2D3039), RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium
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
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
