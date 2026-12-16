package com.don.slickkeyboard.ime

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.don.slickkeyboard.model.FlickDirection
import com.don.slickkeyboard.model.KeySpec
import kotlin.math.abs

@Composable
fun FlickKeyButton(
    spec: KeySpec,
    thresholdDp: Float = 18f,
    showGuide: Boolean = true,
    activeKeyId: Any?,
    onKeyDown: (Any) -> Unit,
    modifier: Modifier = Modifier,
    onTrigger: (Char) -> Unit
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { thresholdDp.dp.toPx() }

    var currentDir by remember { mutableStateOf(FlickDirection.CENTER) }
    var isPressed by remember { mutableStateOf(false) }
    var hasCommitted by remember { mutableStateOf(false) }

    LaunchedEffect(activeKeyId) {
        if (isPressed && activeKeyId != spec && !hasCommitted) {
            hasCommitted = true
            spec.resolve(currentDir)?.let { onTrigger(it) }
            isPressed = false
            currentDir = FlickDirection.CENTER
        }
    }

    val activeChar = spec.resolve(currentDir)
    val bgColor = when {
        isPressed -> Color(0xFF4A5568)
        spec.isVowel -> Color(0xFF283142)
        else -> Color(0xFF2D3039)
    }

    Box(
        modifier = modifier
            .zIndex(if (isPressed) 10f else 0f)
            .background(bgColor, RoundedCornerShape(8.dp))
            .pointerInput(spec, thresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startPos = down.position
                    isPressed = true
                    hasCommitted = false
                    currentDir = FlickDirection.CENTER
                    onKeyDown(spec)

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            change.consume()
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y

                            currentDir = if (abs(dx) < thresholdPx && abs(dy) < thresholdPx) {
                                FlickDirection.CENTER
                            } else if (abs(dx) > abs(dy)) {
                                if (dx > 0) FlickDirection.RIGHT else FlickDirection.LEFT
                            } else {
                                if (dy > 0) FlickDirection.DOWN else FlickDirection.UP
                            }
                        } else {
                            change.consume()
                            break
                        }
                    }

                    if (!hasCommitted) {
                        hasCommitted = true
                        spec.resolve(currentDir)?.let { onTrigger(it) }
                    }
                    isPressed = false
                    currentDir = FlickDirection.CENTER
                }
            }
            .padding(4.dp)
    ) {
        // IME 상단 경계(38dp+6dp) 내부에 온전히 들어오도록 -34dp 오프셋 적용
        if (isPressed && activeChar != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-34).dp)
                    .size(40.dp)
                    .background(Color(0xFF3949AB), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF90CAF9), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = activeChar.toString(),
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // 초보자 가이드 모드일 때 상하좌우 보조 문자 표시 (누르는 중에는 해당 방향 하이라이트)
        if (showGuide || isPressed) {
            spec.up?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && currentDir == FlickDirection.UP) Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
            spec.left?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && currentDir == FlickDirection.LEFT) Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
            spec.right?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && currentDir == FlickDirection.RIGHT) Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
            spec.down?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && currentDir == FlickDirection.DOWN) Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 10.sp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        val mainText = spec.centerLabel ?: spec.center?.toString().orEmpty()
        Text(
            text = mainText,
            color = Color.White,
            fontSize = if (mainText.length >= 3) 14.sp else 19.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}
