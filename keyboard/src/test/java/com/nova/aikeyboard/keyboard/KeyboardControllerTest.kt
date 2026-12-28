package com.nova.aikeyboard.keyboard

import android.text.InputType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardControllerTest {

    private class RecordingEditor : TextEditor {
        val log = mutableListOf<String>()

        override fun commitText(text: CharSequence) {
            log += "commit:$text"
        }

        override fun deleteBackward(): Boolean {
            log += "deleteBackward"
            return true
        }

        override fun deleteForward(): Boolean {
            log += "deleteForward"
            return true
        }

        override fun moveCursor(delta: Int): Boolean {
            log += "move:$delta"
            return true
        }

        override fun performEnter() {
            log += "enter"
        }

        override fun hasSelection(): Boolean = false
    }

    private val editor = RecordingEditor()
    private val controller = KeyboardController(editor)

    @Test
    fun lettersTypeInLowercaseByDefault() {
        controller.onLetter('n')
        controller.onLetter('o')
        controller.onLetter('v')
        controller.onLetter('a')
        assertEquals(listOf("commit:n", "commit:o", "commit:v", "commit:a"), editor.log)
        assertEquals(ShiftState.OFF, controller.shiftState)
    }

    @Test
    fun shiftTapAppliesToNextLetterOnly() {
        controller.onShiftTap()
        assertEquals(ShiftState.ON, controller.shiftState)
        controller.onLetter('h')
        controller.onLetter('i')
        assertEquals(listOf("commit:H", "commit:i"), editor.log)
        assertEquals(ShiftState.OFF, controller.shiftState)
    }

    @Test
    fun shiftTapTwiceTurnsShiftOff() {
        controller.onShiftTap()
        controller.onShiftTap()
        assertEquals(ShiftState.OFF, controller.shiftState)
        controller.onLetter('a')
        assertEquals(listOf("commit:a"), editor.log)
    }

    @Test
    fun shiftTapThenSpaceConsumesOneShotShift() {
        controller.onShiftTap()
        controller.onSpace()
        assertEquals(ShiftState.OFF, controller.shiftState)
        controller.onLetter('a')
        assertEquals(listOf("commit: ", "commit:a"), editor.log)
    }

    @Test
    fun longPressShiftTurnsCapsLockOnAndOff() {
        controller.onShiftLongPress()
        assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)
        controller.onLetter('n')
        controller.onLetter('o')
        controller.onLetter('v')
        controller.onLetter('a')
        assertEquals(listOf("commit:N", "commit:O", "commit:V", "commit:A"), editor.log)
        assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)

        controller.onShiftLongPress()
        assertEquals(ShiftState.OFF, controller.shiftState)
        controller.onLetter('a')
        assertEquals("commit:a", editor.log.last())
    }

    @Test
    fun longPressShiftFromOneShotEntersCapsLock() {
        controller.onShiftTap()
        controller.onShiftLongPress()
        assertEquals(ShiftState.CAPS_LOCK, controller.shiftState)
        controller.onLetter('x')
        assertEquals("commit:X", editor.log.last())
    }

    @Test
    fun shiftTapFromCapsLockTurnsItOff() {
        controller.onShiftLongPress()
        controller.onShiftTap()
        assertEquals(ShiftState.OFF, controller.shiftState)
        controller.onLetter('x')
        assertEquals("commit:x", editor.log.last())
    }

    @Test
    fun punctuationAndSpaceCommitText() {
        controller.onComma()
        controller.onPeriod()
        controller.onSpace()
        assertEquals(listOf("commit:,", "commit:.", "commit: "), editor.log)
    }

    @Test
    fun editingKeysDelegateToEditor() {
        controller.onBackspace()
        controller.onEnter()
        controller.onCursorLeft()
        controller.onCursorRight()
        assertEquals(listOf("deleteBackward", "enter", "move:-1", "move:1"), editor.log)
    }

    @Test
    fun editingKeysDoNotChangeOneShotShift() {
        controller.onShiftTap()
        controller.onBackspace()
        controller.onCursorLeft()
        assertEquals(ShiftState.ON, controller.shiftState)
    }

    @Test
    fun passwordFieldIsFlaggedAsSensitiveAndResetsShift() {
        controller.onShiftTap()
        controller.onStartInput(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD)
        assertTrue(controller.isSensitiveField)
        assertEquals(ShiftState.OFF, controller.shiftState)
    }

    @Test
    fun normalTextFieldIsNotSensitive() {
        controller.onStartInput(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_NORMAL)
        assertFalse(controller.isSensitiveField)
    }

    @Test
    fun finishInputClearsSensitiveFlagAndShift() {
        controller.onStartInput(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)
        controller.onShiftLongPress()
        assertTrue(controller.isSensitiveField)
        controller.onFinishInput()
        assertFalse(controller.isSensitiveField)
        assertEquals(ShiftState.OFF, controller.shiftState)
    }
}
