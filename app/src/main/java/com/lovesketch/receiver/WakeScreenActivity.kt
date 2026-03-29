package com.lovesketch.receiver

import android.app.KeyguardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Полноэкранная Activity, которая показывается поверх экрана блокировки
 * при получении push-уведомления о новом рисунке.
 *
 * Экран загорается → показывается мягкая анимация с именем отправителя →
 * пользователь видит, что рисунок появился на обоях → Activity закрывается.
 */
class WakeScreenActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // ── Показ поверх экрана блокировки ──
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)

            val keyguardManager = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            keyguardManager.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    or WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
                    or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }

        val senderName = intent.getStringExtra("senderName") ?: "Партнёр"
        val type = intent.getStringExtra("type") ?: "drawing"

        setContent {
            WakeOverlayScreen(
                senderName = senderName,
                type = type,
                onDismiss = { finish() }
            )
        }
    }
}

@Composable
fun WakeOverlayScreen(
    senderName: String,
    type: String,
    onDismiss: () -> Unit
) {
    // Автоматически закрываемся через 5 секунд
    LaunchedEffect(Unit) {
        delay(5000)
        onDismiss()
    }

    // Анимация появления
    val alpha by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(800, easing = EaseOutCubic),
        label = "alpha"
    )

    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "scale"
    )

    // Пульсация сердечка
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val heartScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = EaseInOutCubic),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heartPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xCC0F0A1A),
                        Color(0xEE1A1128),
                        Color(0xCC0F0A1A)
                    )
                )
            )
            .clickable { onDismiss() }
            .alpha(alpha),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.scale(scale)
        ) {
            // Сердце с пульсацией
            Text(
                text = if (type == "drawing") "💕" else "🎨",
                fontSize = 64.sp,
                modifier = Modifier.scale(heartScale)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Имя отправителя
            Text(
                text = senderName,
                color = Color(0xFFFFB3C1),
                fontSize = 28.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Сообщение
            Text(
                text = when (type) {
                    "drawing" -> "отправил(а) тебе рисунок"
                    "live" -> "рисует для тебя прямо сейчас"
                    else -> "отправил(а) что-то милое"
                },
                color = Color(0x88C9B1FF),
                fontSize = 15.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Подсказка
            Box(
                modifier = Modifier
                    .background(
                        Color(0x15FFFFFF),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Посмотри на обои ✨",
                    color = Color(0x88C9B1FF),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Автозакрытие
            Text(
                text = "нажми чтобы закрыть",
                color = Color(0x33FFFFFF),
                fontSize = 11.sp
            )
        }
    }
}

private val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
private val EaseInOutCubic = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)
