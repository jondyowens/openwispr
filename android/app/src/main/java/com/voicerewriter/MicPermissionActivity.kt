package com.voicerewriter

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

/**
 * A keyboard is a service and cannot show a runtime permission prompt, so it sends the user
 * here. Translucent, no UI of its own: it asks and finishes, and the keyboard reads the
 * permission again the next time the mic is tapped.
 */
class MicPermissionActivity : ComponentActivity() {
    private val request = registerForActivityResult(ActivityResultContracts.RequestPermission()) { finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (SetupUtils.micGranted(this)) finish() else request.launch(Manifest.permission.RECORD_AUDIO)
    }
}
