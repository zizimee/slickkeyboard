package com.don.slickkeyboard.ime

import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.don.slickkeyboard.engine.HangulAutomata
import com.don.slickkeyboard.model.KeyboardMode

class FlickVoiceImeService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val automata = HangulAutomata()

    private var currentInitialMode by mutableStateOf(KeyboardMode.HANGUL_FLICK)
    private var currentImeActionId by mutableIntStateOf(EditorInfo.IME_ACTION_NONE)
    private var currentImeActionLabel by mutableStateOf("↵")
    private var inputSessionKey by mutableIntStateOf(0)
    private var forceStopVoiceSignal by mutableIntStateOf(0)
    private var composeViewRef: ComposeView? = null

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        automata.reset()

        val (actionId, actionLabel) = resolveImeAction(info)
        currentImeActionId = actionId
        currentImeActionLabel = actionLabel
        currentInitialMode = resolveInitialMode(info)
        inputSessionKey++

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        automata.flush(currentInputConnection)
        forceStopVoiceSignal++
        composeViewRef?.keepScreenOn = false
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int
    ) {
        super.onUpdateSelection(
            oldSelStart, oldSelEnd,
            newSelStart, newSelEnd,
            candidatesStart, candidatesEnd
        )
        if (candidatesStart == -1 && candidatesEnd == -1) {
            automata.reset()
        }
    }

    override fun onDestroy() {
        forceStopVoiceSignal++
        composeViewRef?.keepScreenOn = false
        composeViewRef = null
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val decorView = window?.window?.decorView
        decorView?.setViewTreeLifecycleOwner(this)
        decorView?.setViewTreeSavedStateRegistryOwner(this)

        return ComposeView(this).also { view ->
            composeViewRef = view
            view.setContent {
                MultiModeKeyboardScreen(
                    sessionKey = inputSessionKey,
                    forceStopVoiceSignal = forceStopVoiceSignal,
                    initialMode = currentInitialMode,
                    imeActionLabel = currentImeActionLabel,
                    canSwitchNextIme = canOfferNextImeSwitch(),
                    onKeepScreenOnChanged = { keepOn ->
                        view.keepScreenOn = keepOn
                    },
                    onSwitchNextIme = { switchToOtherKeyboard() },
                    onHangulCharFlicked = { char ->
                        automata.commitCharacter(char, currentInputConnection)
                    },
                    onDirectTextCommit = { text ->
                        currentInputConnection?.commitText(text, 1)
                    },
                    onDeleteBeforeCursor = { count ->
                        automata.flush(currentInputConnection)
                        if (count > 0) {
                            currentInputConnection?.deleteSurroundingText(count, 0)
                        }
                    },
                    onFlushHangul = {
                        automata.flush(currentInputConnection)
                    },
                    onBackspace = { isFastRepeat ->
                        if (isFastRepeat) {
                            automata.flush(currentInputConnection)
                            currentInputConnection?.deleteSurroundingText(1, 0)
                        } else {
                            automata.backspace(currentInputConnection)
                        }
                    },
                    onSpace = {
                        automata.flush(currentInputConnection)
                        currentInputConnection?.commitText(" ", 1)
                    },
                    onMoveCursor = { step ->
                        automata.flush(currentInputConnection)
                        sendDpadHorizontal(step)
                    },
                    onActionEnter = {
                        automata.flush(currentInputConnection)
                        executeEditorActionOrEnter(currentImeActionId)
                    }
                )
            }
        }
    }

    private fun canOfferNextImeSwitch(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            shouldOfferSwitchingToNextInputMethod()
        } else {
            true
        }
    }

    private fun switchToOtherKeyboard() {
        @Suppress("DEPRECATION")
        switchToNextInputMethod(false)
    }

    private fun sendDpadHorizontal(step: Int) {
        val ic = currentInputConnection ?: return
        val keyCode = if (step < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        val repeatCount = kotlin.math.abs(step)
        val now = SystemClock.uptimeMillis()

        repeat(repeatCount) {
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
        }
    }

    private fun executeEditorActionOrEnter(actionId: Int) {
        val ic = currentInputConnection ?: return
        val hasCustomAction = actionId != EditorInfo.IME_ACTION_NONE &&
                actionId != EditorInfo.IME_ACTION_UNSPECIFIED

        if (hasCustomAction) {
            val handled = ic.performEditorAction(actionId)
            if (!handled) {
                sendEnterKeyEvent()
            }
        } else {
            sendEnterKeyEvent()
        }
    }

    private fun sendEnterKeyEvent() {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER, 0))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER, 0))
    }

    private fun resolveImeAction(info: EditorInfo?): Pair<Int, String> {
        if (info == null) return EditorInfo.IME_ACTION_NONE to "↵"

        val isMultiLine = (info.inputType and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0
        val noEnterAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (isMultiLine && noEnterAction) {
            return EditorInfo.IME_ACTION_NONE to "↵"
        }

        val customLabel = info.actionLabel?.toString()?.takeIf { it.isNotBlank() }
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION

        return when (action) {
            EditorInfo.IME_ACTION_SEARCH -> action to (customLabel ?: "검색")
            EditorInfo.IME_ACTION_SEND -> action to (customLabel ?: "전송")
            EditorInfo.IME_ACTION_GO -> action to (customLabel ?: "이동")
            EditorInfo.IME_ACTION_NEXT -> action to (customLabel ?: "다음")
            EditorInfo.IME_ACTION_DONE -> action to (customLabel ?: "완료")
            EditorInfo.IME_ACTION_PREVIOUS -> action to (customLabel ?: "이전")
            else -> EditorInfo.IME_ACTION_NONE to "↵"
        }
    }

    private fun resolveInitialMode(info: EditorInfo?): KeyboardMode {
        val inputType = info?.inputType ?: return KeyboardMode.HANGUL_FLICK
        val klass = inputType and InputType.TYPE_MASK_CLASS
        val variation = inputType and InputType.TYPE_MASK_VARIATION

        return when {
            klass == InputType.TYPE_CLASS_NUMBER ||
            klass == InputType.TYPE_CLASS_PHONE ||
            klass == InputType.TYPE_CLASS_DATETIME -> KeyboardMode.SYMBOLS

            variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS ||
            variation == InputType.TYPE_TEXT_VARIATION_URI -> KeyboardMode.ENGLISH_QWERTY

            else -> KeyboardMode.HANGUL_FLICK
        }
    }
}
