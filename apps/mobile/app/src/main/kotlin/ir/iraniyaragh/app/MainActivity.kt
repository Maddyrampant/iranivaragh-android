package ir.iraniyaragh.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ir.iraniyaragh.core.datastore.AppSettings
import ir.iraniyaragh.core.datastore.SettingsDataStore
import kotlinx.coroutines.launch
import javax.inject.Inject
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dagger.hilt.android.AndroidEntryPoint
import ir.iraniyaragh.core.designsystem.IraniyaraghTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var settingsDataStore: SettingsDataStore
    private val paymentReturns = PaymentReturnInbox()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleReturn(intent)
        setContent {
            val settings by settingsDataStore.settings.collectAsStateWithLifecycle(initialValue = AppSettings())
            val systemDark = isSystemInDarkTheme()
            val mode = ThemePreference.fromStored(settings.themeMode)
            val dark = mode.isDark(systemDark)
            val scope = rememberCoroutineScope()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            IraniyaraghTheme(darkTheme = dark) {
                AppNavHost(
                    themePreference = mode,
                    paymentReturns = paymentReturns.returns,
                    onThemePreferenceChange = { preference ->
                        scope.launch { settingsDataStore.setThemeMode(preference.stored) }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleReturn(intent)
    }

    private fun handleReturn(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) paymentReturns.accept(intent.dataString)
    }
}
