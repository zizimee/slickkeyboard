package com.don.slickkeyboard.model

enum class FlickDirection {
    CENTER, UP, DOWN, LEFT, RIGHT,
    UP_LEFT, UP_RIGHT, DOWN_LEFT, DOWN_RIGHT
}

data class KeySpec(
    val center: Char,
    val up: Char? = null,
    val down: Char? = null,
    val left: Char? = null,
    val right: Char? = null,
    val upLeft: Char? = null,
    val upRight: Char? = null,
    val downLeft: Char? = null,
    val downRight: Char? = null,
    val isVowel: Boolean = false
) {
    fun resolve(dir: FlickDirection): Char = when (dir) {
        FlickDirection.CENTER -> center
        FlickDirection.UP -> up ?: center
        FlickDirection.DOWN -> down ?: center
        FlickDirection.LEFT -> left ?: center
        FlickDirection.RIGHT -> right ?: center
        FlickDirection.UP_LEFT -> upLeft ?: up ?: left ?: center
        FlickDirection.UP_RIGHT -> upRight ?: up ?: right ?: center
        FlickDirection.DOWN_LEFT -> downLeft ?: down ?: left ?: center
        FlickDirection.DOWN_RIGHT -> downRight ?: down ?: right ?: center
    }
}

object DingulKeyMap {
    val rows: List<List<KeySpec>> = listOf(
        listOf(
            KeySpec(center = 'ㄱ', up = 'ㄲ', right = 'ㅋ', down = '1'),
            KeySpec(center = 'ㄴ', up = 'ㄸ', right = 'ㄷ', down = 'ㅌ'),
            KeySpec(center = 'ㄹ', up = '2', right = '3', down = '?'),
            KeySpec(
                center = 'ㅏ', up = 'ㅑ', left = 'ㅓ', right = 'ㅕ', down = 'ㅐ',
                upRight = 'ㅒ', isVowel = true
            )
        ),
        listOf(
            KeySpec(center = 'ㅁ', up = 'ㅃ', right = 'ㅂ', down = 'ㅍ'),
            KeySpec(center = 'ㅅ', up = 'ㅆ', right = '4', down = '5'),
            KeySpec(center = 'ㅇ', up = 'ㅎ', right = '6', down = '7'),
            KeySpec(
                center = 'ㅗ', up = 'ㅛ', down = 'ㅜ', right = 'ㅠ', left = 'ㅚ',
                upRight = 'ㅘ', downRight = 'ㅝ', isVowel = true
            )
        ),
        listOf(
            KeySpec(center = 'ㅈ', up = 'ㅉ', right = 'ㅊ', down = '8'),
            KeySpec(center = '.', up = ',', right = '!', down = '0'),
            KeySpec(center = 'ㅡ', up = 'ㅢ', right = '9', isVowel = true),
            KeySpec(
                center = 'ㅣ', left = 'ㅔ', right = 'ㅖ', up = 'ㅟ',
                upLeft = 'ㅙ', downLeft = 'ㅞ', isVowel = true
            )
        )
    )
}
