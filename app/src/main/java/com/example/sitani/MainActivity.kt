package com.example.sitani

import android.animation.ObjectAnimator
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.sitani.data.SyncScheduler
import com.example.sitani.ui.theme.BrandPrimary
import com.example.sitani.ui.theme.PlusJakartaSans
import com.example.sitani.ui.theme.SiTaniTheme
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.delay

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
                duration = 150L
                doOnEnd { splashScreenView.remove() }
                start()
            }
        }

        setContent {
            SiTaniTheme {
                SplashFlow(onAppReady = { appReady = true })
            }
        }
    }
}

@Composable
private fun SplashFlow(onAppReady: () -> Unit) {
    val context = LocalContext.current
    val authRepository = remember { AuthRepository() }
    val sessionStatus by authRepository.sessionStatus.collectAsState()

    var sessionChecked by rememberSaveable { mutableStateOf(false) }
    var minSplashElapsed by rememberSaveable { mutableStateOf(false) }
    var showBrand by rememberSaveable { mutableStateOf(true) }
    var brandFadeTarget by remember { mutableStateOf(1f) }

    LaunchedEffect(Unit) { onAppReady() }

    LaunchedEffect(sessionStatus) {
        if (sessionStatus !is SessionStatus.Initializing) {
            sessionChecked = true
        }
        if (sessionStatus is SessionStatus.Authenticated) {
            SyncScheduler.schedule(context.applicationContext)
        }
    }

    LaunchedEffect(Unit) {
        delay(800L)
        minSplashElapsed = true
    }

    val readyToLeave = sessionChecked && minSplashElapsed
    LaunchedEffect(readyToLeave) {
        if (readyToLeave && showBrand) {
            brandFadeTarget = 0f
            delay(250L)
            showBrand = false
        }
    }

    val brandAlpha by animateFloatAsState(
        targetValue = brandFadeTarget,
        animationSpec = tween(250),
        label = "splash_brand_fade"
    )

    if (showBrand) {
        SplashBrandScreen(alpha = brandAlpha)
    } else {
        AppRoot()
    }
}

@Composable
fun SplashBrandScreen(alpha: Float = 1f) {
    var textVisible by remember { mutableStateOf(false) }
    val textAlpha by animateFloatAsState(
        targetValue = if (textVisible) 1f else 0f,
        animationSpec = tween(500),
        label = "splash_text_fade"
    )
    val textOffset by animateDpAsState(
        targetValue = if (textVisible) 0.dp else 12.dp,
        animationSpec = tween(500),
        label = "splash_text_slide"
    )

    LaunchedEffect(Unit) { textVisible = true }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .graphicsLayer { this.alpha = alpha }
    ) {
        Image(
            painter = painterResource(R.drawable.ic_splash_leaf),
            contentDescription = "Logo SITANI",
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.Center)
        )
        Text(
            text = "SiTani",
            color = BrandPrimary,
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = 104.dp + textOffset)
                .graphicsLayer { this.alpha = textAlpha }
        )
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SiTaniTheme {
        Greeting("Android")
    }
}
