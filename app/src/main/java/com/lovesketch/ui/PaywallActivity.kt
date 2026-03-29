package com.lovesketch.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lovesketch.billing.PremiumManager
import kotlinx.coroutines.launch

class PaywallActivity : ComponentActivity() {

    private lateinit var premium: PremiumManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        premium = PremiumManager(this)
        setContent { PaywallScreen() }
    }

    @Composable
    private fun PaywallScreen() {
        val scope = rememberCoroutineScope()
        var isPurchasing by remember { mutableStateOf(false) }

        val pulse = rememberInfiniteTransition(label = "p")
        val s by pulse.animateFloat(1f, 1.03f,
            infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "s")

        Column(
            Modifier.fillMaxSize()
                .background(Brush.verticalGradient(
                    listOf(Color(0xFF181B22), Color(0xFF1F222A), Color(0xFF181B22))))
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth()) {
                TextButton(onClick = { finish() }) {
                    Text("✕ Закрыть", color = Color(0xFF8A8D95))
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("💎", fontSize = 56.sp)
            Spacer(Modifier.height(12.dp))
            Text("Тариф ПОЛНЫЙ", color = Color(0xFFF0C541),
                fontSize = 28.sp, fontWeight = FontWeight.Light, letterSpacing = 2.sp)
            Text("Рисуй без ограничений", color = Color(0xFF8A8D95),
                fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))

            Spacer(Modifier.height(28.dp))

            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp)) {
                PlanColumn("Бесплатный", listOf(
                    "✓ 10 рисунков/день" to true,
                    "✓ Базовые стикеры" to true,
                    "✓ 3 кисти" to true,
                    "✗ Премиум стикеры" to false,
                    "✗ Премиум кисти" to false,
                ), false, Modifier.weight(1f))

                PlanColumn("ПОЛНЫЙ 💎", listOf(
                    "✓ Безлимит рисунков" to true,
                    "✓ Все стикеры (60+)" to true,
                    "✓ Все кисти (10)" to true,
                    "✓ Неон, акварель, блёстки" to true,
                    "✓ Премиум палитры" to true,
                ), true, Modifier.weight(1f))
            }

            Spacer(Modifier.height(24.dp))

            Box(Modifier.fillMaxWidth()
                .background(Color(0xFF262931), RoundedCornerShape(16.dp))
                .border(1.dp, Color(0x15FFFFFF), RoundedCornerShape(16.dp))
                .padding(16.dp)) {
                Column {
                    Text("Премиум кисти:", color = Color(0xFF8A8D95), fontSize = 12.sp)
                    Text("✨ Свечение  💡 Неон  🎨 Акварель  💎 Блёстки  🖋️ Каллиграфия",
                        color = Color(0xFF555860), fontSize = 12.sp, lineHeight = 20.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("Премиум стикеры:", color = Color(0xFF8A8D95), fontSize = 12.sp)
                    Text("💝 Романтика  🐱 Зверьки  🌿 Природа  🌌 Космос  🍰 Вкусняшки",
                        color = Color(0xFF555860), fontSize = 12.sp, lineHeight = 20.sp)
                }
            }

            Spacer(Modifier.height(24.dp))

            // Кнопка покупки
            Button(
                onClick = {
                    isPurchasing = true
                    scope.launch {
                        try {
                            // TODO: Подключить ЮКассу для реальных платежей
                            // Сейчас: просто активируем подписку для тестирования
                            premium.activate()
                            Toast.makeText(this@PaywallActivity,
                                "Добро пожаловать в ПОЛНЫЙ! 💎", Toast.LENGTH_LONG).show()
                            finish()
                        } catch (e: Exception) {
                            Toast.makeText(this@PaywallActivity,
                                "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                        } finally {
                            isPurchasing = false
                        }
                    }
                },
                enabled = !isPurchasing,
                modifier = Modifier.fillMaxWidth().height(58.dp).scale(if (!isPurchasing) s else 1f),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF0C541)),
                shape = RoundedCornerShape(16.dp),
            ) {
                if (isPurchasing) {
                    CircularProgressIndicator(color = Color(0xFF181B22), strokeWidth = 2.dp,
                        modifier = Modifier.size(24.dp))
                } else {
                    Text("Подключить — 199 ₽/мес", color = Color(0xFF181B22),
                        fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("Оплата через ЮКассу. Карта, SberPay, СБП, ЮMoney.\nОтменить подписку можно в любой момент.",
                color = Color(0xFF555860), fontSize = 11.sp,
                textAlign = TextAlign.Center, lineHeight = 16.sp)
        }
    }
}

@Composable
fun PlanColumn(title: String, features: List<Pair<String, Boolean>>, highlighted: Boolean, modifier: Modifier) {
    Column(modifier
        .background(if (highlighted) Color(0x18F0C541) else Color(0xFF262931), RoundedCornerShape(16.dp))
        .border(1.dp, if (highlighted) Color(0x40F0C541) else Color(0x15FFFFFF), RoundedCornerShape(16.dp))
        .padding(14.dp)) {
        Text(title, color = if (highlighted) Color(0xFFF0C541) else Color(0xFF8A8D95),
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        features.forEach { (text, active) ->
            Text(text,
                color = if (active && highlighted) Color(0xFFF0C541)
                        else if (active) Color(0xFF8A8D95)
                        else Color(0xFF555860),
                fontSize = 11.sp, lineHeight = 18.sp)
        }
    }
}
