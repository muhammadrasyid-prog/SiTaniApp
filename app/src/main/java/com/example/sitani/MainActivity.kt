package com.example.sitani

import android.animation.ObjectAnimator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.sitani.data.SyncScheduler
import com.example.sitani.ui.theme.SiTaniTheme
import io.github.jan.supabase.auth.status.SessionStatus

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SessionManager.install(applicationContext)

        var appReady = false
        splashScreen.setKeepOnScreenCondition { !appReady }
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            ObjectAnimator.ofFloat(splashScreenView, "alpha", 1f, 0f).apply {
                duration = 200L
                doOnEnd { splashScreenView.remove() }
                start()
            }
        }

        setContent {
            SiTaniTheme {
                MainAppFlow(onAppReady = { appReady = true })
            }
        }
    }
}

@Composable
private fun MainAppFlow(onAppReady: () -> Unit) {
    val context = LocalContext.current
    val authRepository = remember { AuthRepository() }
    val sessionStatus by authRepository.sessionStatus.collectAsState()

    LaunchedEffect(sessionStatus) {
        if (sessionStatus !is SessionStatus.Initializing) {
            onAppReady()
        }
        if (sessionStatus is SessionStatus.Authenticated) {
            SyncScheduler.schedule(context.applicationContext)
        }
    }

    AppRoot()
}
