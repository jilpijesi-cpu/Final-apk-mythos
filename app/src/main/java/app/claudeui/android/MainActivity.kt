package app.claudeui.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.claudeui.android.data.ChatViewModel
import app.claudeui.android.ui.ClaudeApp
import app.claudeui.android.ui.ClaudeTheme

class MainActivity : ComponentActivity() {
    private val vm: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ClaudeTheme {
                ClaudeApp(vm)
            }
        }
    }
}
