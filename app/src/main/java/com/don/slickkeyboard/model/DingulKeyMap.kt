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
    val center: Char? = null,
    val centerLabel: String? = null,
    val up: Char? = null,
    val down: Char? = null,
    val left: Char? = null,
    val right: Char? = null,
    val rightThenLeft: Char? = null,
    val leftThenRight: Char? = null,
    val upThenDown: Char? = null,
    val downThenUp: Char? = null,
    val isVowel: Boolean = false,
    val isBackspace: Boolean = false
) {
    fun resolve(gesture: FlickGesture): Char? = when (gesture) {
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
        // 1행: ㄱ | ㄴ | ㅢ | ⌫
        listOf(
            KeySpec(center = 'ㄱ', up = 'ㄲ', left = 'ㅋ', right = 'ㅋ', down = '#'),
            KeySpec(center = 'ㄴ', up = 'ㄸ', left = 'ㅌ', right = 'ㅌ', down = 'ㄷ'),
            KeySpec(
                center = 'ㅢ',
                centerLabel = "ㅢ",
                up = 'ㅚ',
                down = 'ㅟ',
                left = 'ㅝ',
                right = 'ㅘ',
                isVowel = true
            ),
            KeySpec(centerLabel = "⌫", isBackspace = true)
        ),
        // 2행: ㄹ | ㅁ | ㅣ· (왕복 플릭 ㅑ/ㅕ/ㅛ/ㅠ 지원) | ?
        listOf(
            KeySpec(center = 'ㄹ', left = '=', right = '='),
            KeySpec(center = 'ㅁ', up = 'ㅃ', left = 'ㅍ', right = 'ㅍ', down = 'ㅂ'),
            KeySpec(
                center = 'ㅣ',
                centerLabel = "ㅣ·",
                up = 'ㅗ',
                upThenDown = 'ㅛ',
                down = 'ㅜ',
                downThenUp = 'ㅠ',
                left = 'ㅓ',
                leftThenRight = 'ㅕ',
                right = 'ㅏ',
                rightThenLeft = 'ㅑ',
                isVowel = true
            ),
            KeySpec(center = '?', up = '+', down = '!')
        ),
        // 3행: ㅅ | ㅇ | ㅡㅣㅣ | .
        listOf(
            KeySpec(center = 'ㅅ', up = 'ㅆ', left = '1', right = '3', down = '2'),
            KeySpec(center = 'ㅇ', up = '♥', left = '4', right = '6', down = '5'),
            KeySpec(
                center = 'ㅡ',
                centerLabel = "ㅡㅣㅣ",
                up = 'ㅙ',
                down = 'ㅞ',
                left = 'ㅔ',
                right = 'ㅐ',
                isVowel = true
            ),
            KeySpec(center = '.', down = ',')
        ),
        // 4행: ㅈ | ㅎ | ¨ (중앙 탭 무입력) | /
        listOf(
            KeySpec(center = 'ㅈ', up = 'ㅉ', left = 'ㅊ', right = 'ㅊ', down = '~'),
            KeySpec(center = 'ㅎ', up = '0', left = '7', right = '9', down = '8'),
            KeySpec(
                center = null,
                centerLabel = "¨",
                up = 'ㅛ',
                down = 'ㅠ',
                left = 'ㅕ',
                right = 'ㅑ',
                isVowel = true
            ),
            KeySpec(center = '/', left = '@')
        )
    )
}
