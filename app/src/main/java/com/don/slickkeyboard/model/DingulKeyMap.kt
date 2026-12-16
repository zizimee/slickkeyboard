package com.don.slickkeyboard.model

enum class FlickDirection {
    CENTER,
    UP,
    DOWN,
    LEFT,
    RIGHT
}

data class KeySpec(
    val center: Char? = null,
    val centerLabel: String? = null,
    val up: Char? = null,
    val down: Char? = null,
    val left: Char? = null,
    val right: Char? = null,
    val isVowel: Boolean = false
) {
    fun resolve(dir: FlickDirection): Char? = when (dir) {
        FlickDirection.CENTER -> center
        FlickDirection.UP -> up ?: center
        FlickDirection.DOWN -> down ?: center
        FlickDirection.LEFT -> left ?: center
        FlickDirection.RIGHT -> right ?: center
    }
}

object DingulKeyMap {
    /**
     * 나무위키 '딩굴 키보드' 표준 3x4 (12키) 배열
     * - 자음 8키: ㄱ, ㄴ, ㄹ, ㅁ, ㅅ, ㅇ, ㅈ, ㅎ
     *   (↑ 된소리, ←/→ 거센소리 획추가, ↓ 일반 획추가, 빈칸 숫자/특문)
     * - 모음 4키: ㅣ· / ¨ (중앙 탭 무입력) / ㅡㅣㅣ / ㅢ
     */
    val rows: List<List<KeySpec>> = listOf(
        // 1행: ㄱ | ㄴ | ㄹ | ㅣ· (↑ㅗ, ↓ㅜ, ←ㅓ, →ㅏ)
        listOf(
            KeySpec(center = 'ㄱ', up = 'ㄲ', left = 'ㅋ', right = 'ㅋ', down = '1'),
            KeySpec(center = 'ㄴ', up = 'ㄸ', right = 'ㅌ', down = 'ㄷ', left = '2'),
            KeySpec(center = 'ㄹ', down = '3', left = '(', right = ')'),
            KeySpec(
                center = 'ㅣ',
                centerLabel = "ㅣ·",
                up = 'ㅗ',
                down = 'ㅜ',
                left = 'ㅓ',
                right = 'ㅏ',
                isVowel = true
            )
        ),
        // 2행: ㅁ | ㅅ | ㅇ | ¨ (↑ㅛ, ↓ㅠ, ←ㅕ, →ㅑ, 중앙 탭 무입력)
        listOf(
            KeySpec(center = 'ㅁ', up = 'ㅃ', right = 'ㅍ', down = 'ㅂ', left = '4'),
            KeySpec(center = 'ㅅ', up = 'ㅆ', down = '5', left = ',', right = '!'),
            KeySpec(center = 'ㅇ', down = '6', left = '.', right = '?'),
            KeySpec(
                center = null,
                centerLabel = "¨",
                up = 'ㅛ',
                down = 'ㅠ',
                left = 'ㅕ',
                right = 'ㅑ',
                isVowel = true
            )
        ),
        // 3행: ㅈ | ㅎ | ㅡㅣㅣ (↑ㅙ, ↓ㅞ, ←ㅔ, →ㅐ) | ㅢ (↑ㅚ, ↓ㅟ, ←ㅝ, →ㅘ)
        listOf(
            KeySpec(center = 'ㅈ', up = 'ㅉ', right = 'ㅊ', down = '7', left = '~'),
            KeySpec(center = 'ㅎ', down = '8', left = '0', right = '9'),
            KeySpec(
                center = 'ㅡ',
                centerLabel = "ㅡㅣㅣ",
                up = 'ㅙ',
                down = 'ㅞ',
                left = 'ㅔ',
                right = 'ㅐ',
                isVowel = true
            ),
            KeySpec(
                center = 'ㅢ',
                centerLabel = "ㅢ",
                up = 'ㅚ',
                down = 'ㅟ',
                left = 'ㅝ',
                right = 'ㅘ',
                isVowel = true
            )
        )
    )
}
