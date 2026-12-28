package com.nova.aikeyboard.keyboard

import android.text.InputType

/**
 * Returns true when the field is a password-style field.
 *
 * NOVA never stores or sends text from these fields. The flag is used to
 * disable AI tools and history for sensitive input.
 */
fun isSensitiveInputType(inputType: Int): Boolean {
    val inputClass = inputType and InputType.TYPE_MASK_CLASS
    val variation = inputType and InputType.TYPE_MASK_VARIATION
    return when (inputClass) {
        InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD

        InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD

        else -> false
    }
}
