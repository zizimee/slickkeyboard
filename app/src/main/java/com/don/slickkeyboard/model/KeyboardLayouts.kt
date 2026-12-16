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

object KeyboardLayouts {
    val qwertyRows: List<List<String>> = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("z", "x", "c", "v", "b", "n", "m")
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
