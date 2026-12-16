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
        enableEdgeToEdge()
        val container = (application as EmyApplication).container
        setContent { EmyTheme { EmyRoot(container) } }
    }
}
