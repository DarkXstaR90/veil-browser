package app.veil.browser

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.veil.browser.ui.VeilBrowserApp

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialUrl = intent?.dataString
        setContent {
            VeilBrowserApp(
                viewModel = viewModel,
                initialUrl = initialUrl,
            )
        }
    }
}
