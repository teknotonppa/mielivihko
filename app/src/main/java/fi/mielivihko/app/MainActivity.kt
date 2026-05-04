package fi.mielivihko.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import fi.mielivihko.app.ui.LocalAppContainer
import fi.mielivihko.app.ui.MielivihkoApp as MielivihkoAppUi

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as MielivihkoApp).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                MielivihkoAppUi()
            }
        }
    }
}
