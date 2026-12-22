package com.gopakpak.learn

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.gopakpak.learn.ui.theme.GplAppTheme
import com.gopakpak.learn.ui.theme.LocalGplColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        setContent {
            GplAppTheme(darkTheme = false, fontScalePreset = 1) {
                val gplColors = LocalGplColors.current
                val alphaAnim = remember { Animatable(0f) }
                val scaleAnim = remember { Animatable(0.8f) }

                LaunchedEffect(Unit) {
                    launch {
                        alphaAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                    }
                    launch {
                        scaleAnim.animateTo(
                            1f,
                            spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                    delay(750L)
                    if (!isFinishing && !isDestroyed) {
                        startActivity(Intent(this@SplashActivity, MainActivity::class.java))
                        finish()
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(gplColors.navy, gplColors.navyElevated, gplColors.navy)
                            )
                        )
                        .safeDrawingPadding()
                        .padding(24.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .alpha(alphaAnim.value)
                            .scale(scaleAnim.value)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.gpl_brand_art),
                            contentDescription = "Logo GO PAKPAK LEARN",
                            modifier = Modifier
                                .size(136.dp)
                                .clip(RoundedCornerShape(30.dp))
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            text = "GO PAKPAK LEARN",
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Bahasa & Budaya Pakpak • Versi ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = gplColors.gold
                        )
                        Spacer(Modifier.height(26.dp))
                        CircularProgressIndicator(
                            color = gplColors.gold,
                            strokeWidth = 2.6.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}
