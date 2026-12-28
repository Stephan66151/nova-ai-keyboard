package com.nova.aikeyboard

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager

/**
 * Helpers that read the real system state of the NOVA keyboard and open the
 * real Android keyboards settings.
 */
object KeyboardSetup {

    private const val SERVICE_CLASS = "com.nova.aikeyboard.keyboard.NovaInputMethodService"

    private fun inputMethodManager(context: Context): InputMethodManager =
        context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager

    /** True when NOVA is enabled in the system keyboard settings. */
    fun isNovaEnabled(context: Context): Boolean =
        inputMethodManager(context).enabledInputMethodList.any { info ->
            info.packageName == context.packageName && info.serviceName == SERVICE_CLASS
        }

    /** True when NOVA is the current default keyboard. */
    fun isNovaSelected(context: Context): Boolean {
        val selected = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ) ?: return false
        return selected.startsWith("${context.packageName}/") && selected.contains("NovaInputMethodService")
    }

    /** Opens the Android "Keyboards" system settings screen. */
    fun openEnableSettings(context: Context) {
        val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Opens the Android keyboard picker. NOVA must be enabled first. */
    fun showKeyboardPicker(context: Context) {
        inputMethodManager(context).showInputMethodPicker()
    }
}
