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
    val centerLabel: String? = null // 우측 모음키처럼 중앙에 복수 기호 표시용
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
    /**
     * 실제 딩굴 한글 키보드 표준 3행 x 4열 배열
     * - 좌측 3x3 (9키): 자음 (탭=기본자음, 위=된소리, 오른쪽=거센소리, 아래=숫자)
     * - 우측 3x1 (3키): 모음 방향키 (획 방향과 동일한 직관적 플릭)
     */
    val rows: List<List<KeySpec>> = listOf(
        // 1행: ㄱ(ㄲ,ㅋ), ㄴ, ㄷ(ㄸ,ㅌ) + 모음 [ㅓ ← · → ㅏ] (위쪽 대각선 ㅕ, ㅑ)
        listOf(
            KeySpec(center = 'ㄱ', up = 'ㄲ', right = 'ㅋ', down = '1'),
            KeySpec(center = 'ㄴ', down = '2', right = 'ㄹ'), // ㄴ 키에서 우측 플릭 시 ㄹ 보조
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
        // 2행: ㄹ, ㅁ, ㅂ(ㅃ,ㅍ) + 모음 [↑ ㅗ / ↓ ㅜ] (좌=ㅛ, 우=ㅠ)
        listOf(
            KeySpec(center = 'ㄹ', down = '4'),
            KeySpec(center = 'ㅁ', down = '5'),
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
        // 3행: ㅅ(ㅆ), ㅇ(ㅎ), ㅈ(ㅉ,ㅊ) + 모음 [← ㅡ / → ㅣ]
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
