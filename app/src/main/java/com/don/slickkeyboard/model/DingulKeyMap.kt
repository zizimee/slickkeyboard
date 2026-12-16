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
    val isVowel: Boolean = false,
    val centerLabel: String? = null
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
            KeySpec(center = 'ㄴ', down = '2', right = '-', left = '@'),
            KeySpec(center = 'ㄷ', up = 'ㄸ', right = 'ㅌ', down = '3'),
            KeySpec(
                center = 'ㅏ',
                left = 'ㅓ',
                right = 'ㅏ',
                up = 'ㅑ',
                upLeft = 'ㅕ',
                upRight = 'ㅑ',
                down = 'ㅐ',
                downLeft = 'ㅔ',
                isVowel = true,
                centerLabel = "ㅓ·ㅏ"
            )
        ),
        listOf(
            KeySpec(center = 'ㄹ', down = '4', right = '/'),
            KeySpec(center = 'ㅁ', down = '5', right = '!'),
            KeySpec(center = 'ㅂ', up = 'ㅃ', right = 'ㅍ', down = '6'),
            KeySpec(
                center = 'ㅗ',
                up = 'ㅗ',
                down = 'ㅜ',
                left = 'ㅛ',
                right = 'ㅠ',
                upRight = 'ㅘ',
                downRight = 'ㅝ',
                isVowel = true,
                centerLabel = "ㅗ·ㅜ"
            )
        ),
        listOf(
            KeySpec(center = 'ㅅ', up = 'ㅆ', down = '7', left = ','),
            KeySpec(center = 'ㅇ', right = 'ㅎ', down = '8', left = '.'),
            KeySpec(center = 'ㅈ', up = 'ㅉ', right = 'ㅊ', down = '9', left = '0'),
            KeySpec(
                center = 'ㅣ',
                left = 'ㅡ',
                right = 'ㅣ',
                up = 'ㅡ',
                upRight = 'ㅢ',
                down = '?',
                isVowel = true,
                centerLabel = "ㅡ·ㅣ"
            )
        )
    )
}
