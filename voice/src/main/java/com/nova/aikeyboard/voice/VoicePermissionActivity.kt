package com.nova.aikeyboard.voice

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Bundle

/**
 * Invisible activity that asks for the microphone permission on behalf of the
 * keyboard. An InputMethodService cannot show a permission dialog itself.
 */
class VoicePermissionActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            VoicePermissionGate.complete(true)
            finish()
            return
        }
        requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_CODE)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE) {
            val granted = grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            VoicePermissionGate.complete(granted)
            finish()
        }
    }

    override fun onDestroy() {
        VoicePermissionGate.complete(false)
        super.onDestroy()
    }

    private companion object {
        const val REQUEST_CODE = 1001
    }
}
