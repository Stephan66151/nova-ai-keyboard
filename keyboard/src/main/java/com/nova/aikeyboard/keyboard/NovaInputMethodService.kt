package com.nova.aikeyboard.keyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.nova.aikeyboard.ai.AiService
import com.nova.aikeyboard.data.AiHistoryRepository
import com.nova.aikeyboard.data.DataStoreSettingsRepository
import com.nova.aikeyboard.data.EmojiUsageStore
import com.nova.aikeyboard.data.NovaDatabase
import com.nova.aikeyboard.data.SecureApiKeyStore
import com.nova.aikeyboard.designsystem.theme.NovaTheme
import com.nova.aikeyboard.keyboard.ui.KeyboardScreen

/**
 * NOVA system keyboard (Input Method Editor).
 *
 * Typing works offline. Network requests happen only when the user taps an
 * AI or Translate tool. The keyboard never sends typed text by itself.
 */
class NovaInputMethodService : InputMethodService() {

    private var viewLifecycleOwner: InputViewLifecycleOwner? = null

    private val editor: TextEditor by lazy {
        InputConnectionEditor(
            inputConnection = { currentInputConnection },
            sendDefaultEditorAction = { sendDefaultEditorAction(true) },
            sendKeyEvent = { event -> currentInputConnection?.sendKeyEvent(event) ?: false }
        )
    }

    private val controller: KeyboardController by lazy { KeyboardController(editor) }

    private val session: NovaKeyboardSession by lazy {
        NovaKeyboardSession(
            context = applicationContext,
            controller = controller,
            editor = editor,
            settingsRepository = DataStoreSettingsRepository(applicationContext),
            secureKeyStore = SecureApiKeyStore(applicationContext),
            aiService = AiService(),
            historyRepository = AiHistoryRepository(NovaDatabase.get(applicationContext).aiHistoryDao()),
            emojiUsageStore = EmojiUsageStore(applicationContext),
            onHideKeyboard = { requestHideSelf(0) },
            onShowKeyboardPicker = {
                val manager = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                manager?.showInputMethodPicker()
            }
        )
    }

    override fun onCreate() {
        super.onCreate()
        session.start()
        val owner = InputViewLifecycleOwner().also { it.create() }
        viewLifecycleOwner = owner
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(owner)
            decorView.setViewTreeViewModelStoreOwner(owner)
            decorView.setViewTreeSavedStateRegistryOwner(owner)
        }
    }

    override fun onCreateInputView(): View {
        val activeSession = session
        val composeView = ComposeView(this)
        composeView.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool
        )
        viewLifecycleOwner?.let { owner ->
            composeView.setViewTreeLifecycleOwner(owner)
            composeView.setViewTreeViewModelStoreOwner(owner)
            composeView.setViewTreeSavedStateRegistryOwner(owner)
        }
        composeView.setContent {
            NovaTheme {
                KeyboardScreen(session = activeSession)
            }
        }
        return composeView
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        editor.updateEditorInfo(info)
        controller.onStartInput(info?.inputType ?: InputType.TYPE_NULL)
        session.onInputStarted()
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        controller.refreshSuggestions()
        viewLifecycleOwner?.resume()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        viewLifecycleOwner?.pause()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        controller.onFinishInput()
        session.onInputFinished()
    }

    /** Keep the same keyboard in landscape; do not enter fullscreen extract mode. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onDestroy() {
        session.close()
        viewLifecycleOwner?.destroy()
        viewLifecycleOwner = null
        super.onDestroy()
    }
}
