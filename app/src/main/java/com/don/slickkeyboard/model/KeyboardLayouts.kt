package com.don.slickkeyboard.model

enum class KeyboardMode {
    HANGUL_FLICK,
    ENGLISH_QWERTY,
    SYMBOLS,
    EMOJI,
    CLIPBOARD
}

enum class ShiftState {
    OFF,
    ON,
    CAPS_LOCK
}

enum class OneHandedMode(val code: Int) {
    NONE(0),
    LEFT(1),
    RIGHT(2);

    companion object {
        fun fromCode(code: Int): OneHandedMode = entries.firstOrNull { it.code == code } ?: NONE
    }
}

object KeyboardLayouts {
    val qwertyRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
    )

    val qwertyTopFlickNumbers: Map<String, String> = mapOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
    )

    val symbolRowsPage1: List<List<String>> = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"),
        listOf("*", "\"", "'", ":", ";", "!", "?", "~", "_")
    )

    val symbolRowsPage2: List<List<String>> = listOf(
        listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "="),
        listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "₩"),
        listOf("•", "°", "※", "★", "☆", "♥", "♡", "♪", "✓")
    )

    val emojis: List<String> = listOf(
        "😀", "😂", "🤣", "😊", "😍", "🥰", "😘", "😎",
        "🤔", "😅", "😭", "😤", "😡", "😱", "😴", "🥳",
        "👍", "👎", "👏", "🙏", "💪", "🤝", "✌️", "👌",
        "❤️", "🧡", "💛", "💚", "💙", "💜", "🔥", "✨",
        "🎉", "🎂", "☕", "🍺", "🍕", "🚗", "✈️", "⛳"
    )
}
