package com.don.slickkeyboard.model

enum class FlickGesture {
    CENTER,
    UP,
    DOWN,
    LEFT,
    RIGHT,
    RIGHT_THEN_LEFT,
    LEFT_THEN_RIGHT,
    UP_THEN_DOWN,
    DOWN_THEN_UP
}

data class KeySpec(
    val center: Char,
    val up: Char? = null,
    val down: Char? = null,
    val left: Char? = null,
    val right: Char? = null,
    val rightThenLeft: Char? = null,
    val leftThenRight: Char? = null,
    val upThenDown: Char? = null,
    val downThenUp: Char? = null,
    val isVowel: Boolean = false
) {
    fun resolve(gesture: FlickGesture): Char = when (gesture) {
        FlickGesture.CENTER -> center
        FlickGesture.UP -> up ?: center
        FlickGesture.DOWN -> down ?: center
        FlickGesture.LEFT -> left ?: center
        FlickGesture.RIGHT -> right ?: center
        FlickGesture.RIGHT_THEN_LEFT -> rightThenLeft ?: right ?: center
        FlickGesture.LEFT_THEN_RIGHT -> leftThenRight ?: left ?: center
        FlickGesture.UP_THEN_DOWN -> upThenDown ?: up ?: center
        FlickGesture.DOWN_THEN_UP -> downThenUp ?: down ?: center
    }
}

object DingulKeyMap {
    val rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec(center = 'ㄱ', up = 'ㄲ', right = 'ㅋ', down = '1'),
            KeySpec(center = 'ㄴ', right = 'ㄹ', down = '2'),
            KeySpec(center = 'ㄷ', up = 'ㄸ', right = 'ㅌ', down = '3'),
            KeySpec(
                center = 'ㅣ',
                right = 'ㅏ',
                rightThenLeft = 'ㅑ',
                left = 'ㅓ',
                leftThenRight = 'ㅕ',
                isVowel = true
            )
        ),
        listOf(
            KeySpec(center = 'ㅁ', up = 'ㅆ', right = 'ㅅ', down = '4'),
            KeySpec(center = 'ㅂ', up = 'ㅃ', right = 'ㅍ', down = '5'),
            KeySpec(center = 'ㅇ', right = 'ㅎ', down = '6'),
            KeySpec(
                center = 'ㅡ',
                up = 'ㅗ',
                upThenDown = 'ㅛ',
                down = 'ㅜ',
                downThenUp = 'ㅠ',
                isVowel = true
            )
        ),
        listOf(
            KeySpec(center = 'ㅈ', up = 'ㅉ', right = 'ㅊ', down = '7'),
            KeySpec(center = '.', up = '?', right = '!', down = '8'),
            KeySpec(center = ',', up = '~', right = '-', down = '9'),
            KeySpec(center = '0', up = '@', left = '(', right = ')', down = '/')
        )
    )
}
