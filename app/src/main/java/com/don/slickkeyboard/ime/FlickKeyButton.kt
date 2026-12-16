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
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun FlickKeyButton(
    spec: KeySpec,
    thresholdDp: Float = 20f,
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
            onTrigger(spec.resolve(currentDir))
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
                            val dist = hypot(dx, dy)
                            currentDir = if (dist < thresholdPx) {
                                FlickDirection.CENTER
                            } else {
                                resolveEightDirection(dx, dy)
                            }
                        } else {
                            change.consume()
                            break
                        }
                    }

                    if (!hasCommitted) {
                        hasCommitted = true
                        onTrigger(spec.resolve(currentDir))
                    }
                    isPressed = false
                    currentDir = FlickDirection.CENTER
                }
            }
            .padding(4.dp)
    ) {
        // IME WindowManager BadTokenException을 방지하기 위해 Popup 대신 안전하게 오버레이 Box 사용
        if (isPressed) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-46).dp)
                    .size(46.dp)
                    .background(Color(0xFF3949AB), RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFF90CAF9), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = activeChar.toString(),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        spec.up?.let {
            Text(
                text = it.toString(),
                color = if (isPressed && currentDir == FlickDirection.UP) Color.Yellow else Color(0xFF90CAF9),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
        spec.upLeft?.let {
            Text(
                text = it.toString(),
                color = if (isPressed && currentDir == FlickDirection.UP_LEFT) Color.Yellow else Color(0xFFA5D6A7),
                fontSize = 9.sp,
                modifier = Modifier.align(Alignment.TopStart)
            )
        }
        spec.upRight?.let {
            Text(
                text = it.toString(),
                color = if (isPressed && currentDir == FlickDirection.UP_RIGHT) Color.Yellow else Color(0xFFA5D6A7),
                fontSize = 9.sp,
                modifier = Modifier.align(Alignment.TopEnd)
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
        Text(
            text = spec.centerLabel ?: spec.center.toString(),
            color = Color.White,
            fontSize = if (spec.centerLabel != null) 13.sp else 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )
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
        spec.downLeft?.let {
            Text(
                text = it.toString(),
                color = if (isPressed && currentDir == FlickDirection.DOWN_LEFT) Color.Yellow else Color(0xFFA5D6A7),
                fontSize = 9.sp,
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }
        spec.downRight?.let {
            Text(
                text = it.toString(),
                color = if (isPressed && currentDir == FlickDirection.DOWN_RIGHT) Color.Yellow else Color(0xFFA5D6A7),
                fontSize = 9.sp,
                modifier = Modifier.align(Alignment.BottomEnd)
            )
        }
    }
}

private fun resolveEightDirection(dx: Float, dy: Float): FlickDirection {
    val angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble()))
    return when {
        angle >= -22.5 && angle < 22.5 -> FlickDirection.RIGHT
        angle >= 22.5 && angle < 67.5 -> FlickDirection.DOWN_RIGHT
        angle >= 67.5 && angle < 112.5 -> FlickDirection.DOWN
        angle >= 112.5 && angle < 157.5 -> FlickDirection.DOWN_LEFT
        angle >= 157.5 || angle < -157.5 -> FlickDirection.LEFT
        angle >= -157.5 && angle < -112.5 -> FlickDirection.UP_LEFT
        angle >= -112.5 && angle < -67.5 -> FlickDirection.UP
        else -> FlickDirection.UP_RIGHT
    }
}
