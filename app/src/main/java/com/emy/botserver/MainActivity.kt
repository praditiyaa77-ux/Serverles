package com.emy.botserver

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.emy.botserver.ui.EmyRoot
import com.emy.botserver.ui.theme.EmyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) {}
                .launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        (application as EmyApplication).container.wa.restore()
        if ((application as EmyApplication).container.wa.needed.value || com.emy.botserver.runtime.ScriptRunner.hasActive(this)) {
            startForegroundService(android.content.Intent(this, com.emy.botserver.whatsapp.WaService::class.java))
        }
        enableEdgeToEdge()
        val container = (application as EmyApplication).container
        setContent { EmyTheme { EmyRoot(container) } }
    }
}
