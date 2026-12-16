package com.don.slickkeyboard.util

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.mutableStateListOf

class ClipboardHistoryManager(context: Context) {
    private val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val recentClips = mutableStateListOf<String>()

    private val listener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentClip()
    }

    fun startObserving() {
        captureCurrentClip()
        clipboard.addPrimaryClipChangedListener(listener)
    }

    fun stopObserving() {
        clipboard.removePrimaryClipChangedListener(listener)
    }

    private fun captureCurrentClip() {
        val clip = clipboard.primaryClip ?: return
        if (clip.itemCount <= 0) return
        val text = clip.getItemAt(0).coerceToText(null)?.toString()?.trim().orEmpty()
        if (text.isNotEmpty() && recentClips.firstOrNull() != text) {
            recentClips.remove(text)
            recentClips.add(0, text)
            if (recentClips.size > 10) {
                recentClips.removeAt(recentClips.lastIndex)
            }
        }
    }
}
