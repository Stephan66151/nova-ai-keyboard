package com.nova.aikeyboard.keyboard

/** Shift state of the keyboard. */
enum class ShiftState {
    /** Lowercase input. */
    OFF,

    /** Uppercase for the next character only. */
    ON,

    /** Uppercase until the user turns Caps Lock off. */
    CAPS_LOCK
}
