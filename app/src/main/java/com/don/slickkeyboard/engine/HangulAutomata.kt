package com.don.slickkeyboard.engine

import android.view.inputmethod.InputConnection

class HangulAutomata {
    companion object {
        private val CHOSUNG = charArrayOf(
            'ㄱ', 'ㄲ', 'ㄴ', 'ㄷ', 'ㄸ', 'ㄹ', 'ㅁ', 'ㅂ', 'ㅃ', 'ㅅ',
            'ㅆ', 'ㅇ', 'ㅈ', 'ㅉ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
        )
        private val JUNGSUNG = charArrayOf(
            'ㅏ', 'ㅐ', 'ㅑ', 'ㅒ', 'ㅓ', 'ㅔ', 'ㅕ', 'ㅖ', 'ㅗ', 'ㅘ',
            'ㅙ', 'ㅚ', 'ㅛ', 'ㅜ', 'ㅝ', 'ㅞ', 'ㅟ', 'ㅠ', 'ㅡ', 'ㅢ', 'ㅣ'
        )
        private val JONGSUNG = charArrayOf(
            '\u0000', 'ㄱ', 'ㄲ', 'ㄳ', 'ㄴ', 'ㄵ', 'ㄶ', 'ㄷ', 'ㄹ', 'ㄺ',
            'ㄻ', 'ㄼ', 'ㄽ', 'ㄾ', 'ㄿ', 'ㅀ', 'ㅁ', 'ㅂ', 'ㅄ', 'ㅅ',
            'ㅆ', 'ㅇ', 'ㅈ', 'ㅊ', 'ㅋ', 'ㅌ', 'ㅍ', 'ㅎ'
        )

        private val DOUBLE_JONGSUNG = mapOf(
            ('ㄱ' to 'ㅅ') to 'ㄳ', ('ㄴ' to 'ㅈ') to 'ㄵ', ('ㄴ' to 'ㅎ') to 'ㄶ',
            ('ㄹ' to 'ㄱ') to 'ㄺ', ('ㄹ' to 'ㅁ') to 'ㄻ', ('ㄹ' to 'ㅂ') to 'ㄼ',
            ('ㄹ' to 'ㅅ') to 'ㄽ', ('ㄹ' to 'ㅌ') to 'ㄾ', ('ㄹ' to 'ㅍ') to 'ㄿ',
            ('ㄹ' to 'ㅎ') to 'ㅀ', ('ㅂ' to 'ㅅ') to 'ㅄ'
        )

        private val SPLIT_JONGSUNG = DOUBLE_JONGSUNG.entries.associate { (k, v) -> v to k }

        private val DOUBLE_JUNGSUNG = mapOf(
            ('ㅏ' to 'ㅣ') to 'ㅐ',
            ('ㅑ' to 'ㅣ') to 'ㅒ',
            ('ㅓ' to 'ㅣ') to 'ㅔ',
            ('ㅕ' to 'ㅣ') to 'ㅖ',
            ('ㅗ' to 'ㅏ') to 'ㅘ',
            ('ㅗ' to 'ㅐ') to 'ㅙ',
            ('ㅘ' to 'ㅣ') to 'ㅙ',
            ('ㅗ' to 'ㅣ') to 'ㅚ',
            ('ㅜ' to 'ㅓ') to 'ㅝ',
            ('ㅜ' to 'ㅔ') to 'ㅞ',
            ('ㅝ' to 'ㅣ') to 'ㅞ',
            ('ㅜ' to 'ㅣ') to 'ㅟ',
            ('ㅡ' to 'ㅣ') to 'ㅢ'
        )

        private val SPLIT_JUNGSUNG = mapOf(
            'ㅐ' to 'ㅏ',
            'ㅒ' to 'ㅑ',
            'ㅔ' to 'ㅓ',
            'ㅖ' to 'ㅕ',
            'ㅘ' to 'ㅗ',
            'ㅙ' to 'ㅘ',
            'ㅚ' to 'ㅗ',
            'ㅝ' to 'ㅜ',
            'ㅞ' to 'ㅝ',
            'ㅟ' to 'ㅜ',
            'ㅢ' to 'ㅡ'
        )
    }

    private var cho = -1
    private var jung = -1
    private var jong = 0
    private var standaloneJung = -1

    fun reset() {
        cho = -1
        jung = -1
        jong = 0
        standaloneJung = -1
    }

    fun commitCharacter(ch: Char, ic: InputConnection?) {
        if (ic == null) return
        val choIdx = CHOSUNG.indexOf(ch)
        val jungIdx = JUNGSUNG.indexOf(ch)

        if (choIdx != -1) {
            if (standaloneJung != -1) {
                flush(ic)
            }
            handleConsonant(ch, choIdx, ic)
        } else if (jungIdx != -1) {
            handleVowel(ch, jungIdx, ic)
        } else {
            flush(ic)
            ic.commitText(ch.toString(), 1)
        }
    }

    private fun handleConsonant(ch: Char, choIdx: Int, ic: InputConnection) {
        if (cho == -1) {
            cho = choIdx
            updateComposing(ic)
        } else if (jung == -1) {
            flush(ic)
            cho = choIdx
            updateComposing(ic)
        } else if (jong == 0) {
            val jongIdx = JONGSUNG.indexOf(ch)
            if (jongIdx > 0) {
                jong = jongIdx
                updateComposing(ic)
            } else {
                flush(ic)
                cho = choIdx
                updateComposing(ic)
            }
        } else {
            val prevJong = JONGSUNG[jong]
            val combined = DOUBLE_JONGSUNG[prevJong to ch]
            if (combined != null) {
                jong = JONGSUNG.indexOf(combined)
                updateComposing(ic)
            } else {
                flush(ic)
                cho = choIdx
                updateComposing(ic)
            }
        }
    }

    private fun handleVowel(ch: Char, jungIdx: Int, ic: InputConnection) {
        if (cho == -1) {
            if (standaloneJung == -1) {
                standaloneJung = jungIdx
                ic.setComposingText(JUNGSUNG[standaloneJung].toString(), 1)
            } else {
                val prevStandalone = JUNGSUNG[standaloneJung]
                val combined = DOUBLE_JUNGSUNG[prevStandalone to ch]
                if (combined != null) {
                    standaloneJung = JUNGSUNG.indexOf(combined)
                    ic.setComposingText(JUNGSUNG[standaloneJung].toString(), 1)
                } else {
                    flush(ic)
                    standaloneJung = jungIdx
                    ic.setComposingText(JUNGSUNG[standaloneJung].toString(), 1)
                }
            }
        } else if (jung == -1) {
            jung = jungIdx
            updateComposing(ic)
        } else if (jong == 0) {
            val prevJung = JUNGSUNG[jung]
            val combined = DOUBLE_JUNGSUNG[prevJung to ch]
            if (combined != null) {
                jung = JUNGSUNG.indexOf(combined)
                updateComposing(ic)
            } else {
                flush(ic)
                standaloneJung = jungIdx
                ic.setComposingText(JUNGSUNG[standaloneJung].toString(), 1)
            }
        } else {
            val currentJongChar = JONGSUNG[jong]
            val split = SPLIT_JONGSUNG[currentJongChar]
            if (split != null) {
                jong = JONGSUNG.indexOf(split.first)
                flush(ic)
                cho = CHOSUNG.indexOf(split.second)
                jung = jungIdx
                updateComposing(ic)
            } else {
                jong = 0
                flush(ic)
                cho = CHOSUNG.indexOf(currentJongChar)
                jung = jungIdx
                updateComposing(ic)
            }
        }
    }

    fun backspace(ic: InputConnection?) {
        if (ic == null) return
        if (standaloneJung != -1) {
            val current = JUNGSUNG[standaloneJung]
            val prev = SPLIT_JUNGSUNG[current]
            if (prev != null) {
                standaloneJung = JUNGSUNG.indexOf(prev)
                ic.setComposingText(JUNGSUNG[standaloneJung].toString(), 1)
            } else {
                standaloneJung = -1
                ic.setComposingText("", 1)
            }
            return
        }
        if (cho == -1) {
            ic.deleteSurroundingText(1, 0)
            return
        }
        if (jong != 0) {
            val currentJong = JONGSUNG[jong]
            val split = SPLIT_JONGSUNG[currentJong]
            jong = if (split != null) JONGSUNG.indexOf(split.first) else 0
            updateComposing(ic)
        } else if (jung != -1) {
            val currentJung = JUNGSUNG[jung]
            val prevJung = SPLIT_JUNGSUNG[currentJung]
            jung = if (prevJung != null) JUNGSUNG.indexOf(prevJung) else -1
            updateComposing(ic)
        } else {
            cho = -1
            ic.setComposingText("", 1)
        }
    }

    fun flush(ic: InputConnection?) {
        if (ic == null) return
        if (standaloneJung != -1) {
            ic.commitText(JUNGSUNG[standaloneJung].toString(), 1)
            reset()
            return
        }
        if (cho == -1) return
        val text = composeCurrent()
        ic.commitText(text, 1)
        reset()
    }

    private fun updateComposing(ic: InputConnection) {
        ic.setComposingText(composeCurrent(), 1)
    }

    private fun composeCurrent(): String {
        if (cho == -1) return ""
        if (jung == -1) return CHOSUNG[cho].toString()
        val unicode = 0xAC00 + (cho * 21 * 28) + (jung * 28) + jong
        return unicode.toChar().toString()
    }
}
