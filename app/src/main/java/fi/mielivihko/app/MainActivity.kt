package fi.mielivihko.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import fi.mielivihko.app.ui.LocalAppContainer
import fi.mielivihko.app.ui.MielivihkoApp as MielivihkoAppUi
import fi.mielivihko.app.ui.theme.MielivihkoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MielivihkoApp).container
        setContent {
            MielivihkoTheme {
                CompositionLocalProvider(LocalAppContainer provides container) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        MielivihkoAppUi()
                    }
                }
            }
        }
    }
}
