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
import com.don.slickkeyboard.model.FlickGesture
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
    val returnThresholdPx = with(density) { (thresholdDp * 0.55f).dp.toPx() }

    var currentGesture by remember { mutableStateOf(FlickGesture.CENTER) }
    var isPressed by remember { mutableStateOf(false) }
    var hasCommitted by remember { mutableStateOf(false) }

    LaunchedEffect(activeKeyId) {
        if (isPressed && activeKeyId != spec && !hasCommitted) {
            hasCommitted = true
            spec.resolve(currentGesture)?.let { onTrigger(it) }
            isPressed = false
            currentGesture = FlickGesture.CENTER
        }
    }

    val activeChar = spec.resolve(currentGesture)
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
                    currentGesture = FlickGesture.CENTER
                    onKeyDown(spec)

                    var primaryDir: FlickGesture? = null
                    var peakX = startPos.x
                    var peakY = startPos.y

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (change.pressed) {
                            change.consume()
                            val curX = change.position.x
                            val curY = change.position.y
                            val dx = curX - startPos.x
                            val dy = curY - startPos.y

                            if (primaryDir == null) {
                                if (abs(dx) >= thresholdPx || abs(dy) >= thresholdPx) {
                                    primaryDir = if (abs(dx) > abs(dy)) {
                                        if (dx > 0) FlickGesture.RIGHT else FlickGesture.LEFT
                                    } else {
                                        if (dy > 0) FlickGesture.DOWN else FlickGesture.UP
                                    }
                                    peakX = curX
                                    peakY = curY
                                    currentGesture = primaryDir
                                } else {
                                    currentGesture = FlickGesture.CENTER
                                }
                            } else {
                                when (primaryDir) {
                                    FlickGesture.RIGHT -> {
                                        if (curX > peakX) peakX = curX
                                        currentGesture = if (peakX - curX >= returnThresholdPx && spec.rightThenLeft != null) {
                                            FlickGesture.RIGHT_THEN_LEFT
                                        } else {
                                            FlickGesture.RIGHT
                                        }
                                    }
                                    FlickGesture.LEFT -> {
                                        if (curX < peakX) peakX = curX
                                        currentGesture = if (curX - peakX >= returnThresholdPx && spec.leftThenRight != null) {
                                            FlickGesture.LEFT_THEN_RIGHT
                                        } else {
                                            FlickGesture.LEFT
                                        }
                                    }
                                    FlickGesture.UP -> {
                                        if (curY < peakY) peakY = curY
                                        currentGesture = if (curY - peakY >= returnThresholdPx && spec.upThenDown != null) {
                                            FlickGesture.UP_THEN_DOWN
                                        } else {
                                            FlickGesture.UP
                                        }
                                    }
                                    FlickGesture.DOWN -> {
                                        if (curY > peakY) peakY = curY
                                        currentGesture = if (peakY - curY >= returnThresholdPx && spec.downThenUp != null) {
                                            FlickGesture.DOWN_THEN_UP
                                        } else {
                                            FlickGesture.DOWN
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        } else {
                            change.consume()
                            break
                        }
                    }

                    if (!hasCommitted) {
                        hasCommitted = true
                        spec.resolve(currentGesture)?.let { onTrigger(it) }
                    }
                    isPressed = false
                    currentGesture = FlickGesture.CENTER
                }
            }
            .padding(3.dp)
    ) {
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

        if (showGuide || isPressed) {
            spec.up?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && (currentGesture == FlickGesture.UP || currentGesture == FlickGesture.UP_THEN_DOWN))
                        Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }
            spec.left?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && (currentGesture == FlickGesture.LEFT || currentGesture == FlickGesture.LEFT_THEN_RIGHT))
                        Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.CenterStart)
                )
            }
            spec.right?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && (currentGesture == FlickGesture.RIGHT || currentGesture == FlickGesture.RIGHT_THEN_LEFT))
                        Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
            spec.down?.let {
                Text(
                    text = it.toString(),
                    color = if (isPressed && (currentGesture == FlickGesture.DOWN || currentGesture == FlickGesture.DOWN_THEN_UP))
                        Color.Yellow else Color(0xFF90CAF9),
                    fontSize = 9.sp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        val mainText = spec.centerLabel ?: spec.center?.toString().orEmpty()
        Text(
            text = mainText,
            color = Color.White,
            fontSize = if (mainText.length >= 3) 13.sp else 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Center)
        )
    }
}
