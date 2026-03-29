package com.lovesketch.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lovesketch.billing.DailyLimitManager
import com.lovesketch.billing.PremiumManager
import com.lovesketch.drawing.DeliveryMode
import com.lovesketch.drawing.DrawingActivity
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

private val Bg       = Color(0xFF181B22)
private val Card     = Color(0xFF2A2D36)
private val CardDark = Color(0xFF262931)
private val Border   = Color(0x15FFFFFF)
private val BorderHi = Color(0x20FFFFFF)
private val Gold     = Color(0xFFF0C541)
private val GoldDim  = Color(0x1EF0C541)
private val GoldBrd  = Color(0x40F0C541)
private val Green    = Color(0xFF4CD964)
private val Txt      = Color(0xFFE8E8EA)
private val TxtSec   = Color(0xFF8A8D95)
private val TxtDim   = Color(0xFF555860)

class MainActivity : ComponentActivity() {
    
    private lateinit var premiumManager: PremiumManager
    private lateinit var limitManager: DailyLimitManager

    // Состояние, которое обновляется в onResume
    private val paired = mutableStateOf(false)
    private val partnerName = mutableStateOf("Партнёр")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        premiumManager = PremiumManager(this)
        limitManager = DailyLimitManager(this)
        refreshPairState()
        setContent { MainScreen(premiumManager, limitManager, paired, partnerName) }
    }

    // Каждый раз при возврате на экран — обновляем состояние привязки
    override fun onResume() {
        super.onResume()
        refreshPairState()
    }

    private fun refreshPairState() {
        paired.value = PairActivity.isPaired(this)
        partnerName.value = PairActivity.getPartnerName(this)
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent) }
}

@Composable
fun MainScreen(
    premiumManager: PremiumManager,
    limitManager: DailyLimitManager,
    pairedState: MutableState<Boolean>,
    partnerNameState: MutableState<String>
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var selectedMode by remember { mutableStateOf(DeliveryMode.PUSH) }
    val isPremium by premiumManager.isPremium.collectAsState(initial = false)
    var remainingDrawings by remember { mutableIntStateOf(10) }
    var limitText by remember { mutableStateOf("10 из 10") }

    val paired = pairedState.value
    val partnerName = partnerNameState.value

    var showPartnerMenu by remember { mutableStateOf(false) }
    var showDisconnectConfirm by remember { mutableStateOf(false) }
    var showWidgetInfo by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showInstruction by remember { mutableStateOf(false) }
    var showWidgetArrow by remember { mutableStateOf(false) }

    // Показать инструкцию ОДИН РАЗ при первом подключении
    LaunchedEffect(paired) {
        if (paired) {
            val prefs = context.getSharedPreferences("lovesketch_ui", android.content.Context.MODE_PRIVATE)
            val shown = prefs.getBoolean("instruction_shown", false)
            if (!shown) {
                prefs.edit().putBoolean("instruction_shown", true).apply()
                showInstruction = true
            }
        }
    }

    LaunchedEffect(Unit) { premiumManager.checkSubscriptionStatus() }

    LaunchedEffect(isPremium) {
        limitManager.remainingDrawings(isPremium).collect { remaining ->
            remainingDrawings = remaining
            limitText = limitManager.getStatusText(isPremium)
        }
    }

    // ═══ Диалоги ═══
    if (showPartnerMenu) {
        Dialog(onDismissRequest = { showPartnerMenu = false }) {
            Column(
                Modifier.background(Card, RoundedCornerShape(20.dp)).border(1.dp, BorderHi, RoundedCornerShape(20.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(56.dp).background(CardDark, CircleShape).border(1.dp, GoldBrd, CircleShape), contentAlignment = Alignment.Center) {
                    Text(partnerName.take(1), color = Gold, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(12.dp))
                Text(partnerName, color = Txt, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Box(Modifier.size(6.dp).background(Green, CircleShape)); Spacer(Modifier.width(5.dp))
                    Text("Подключён", color = Green, fontSize = 12.sp)
                }
                Spacer(Modifier.height(24.dp))
                Button(onClick = { showPartnerMenu = false; showDisconnectConfirm = true }, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0x18FF3B5C)), shape = RoundedCornerShape(12.dp)) {
                    Text("Отключить партнёра", color = Color(0xFFFF3B5C), fontSize = 14.sp)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showPartnerMenu = false }) { Text("Закрыть", color = TxtSec) }
            }
        }
    }

    if (showDisconnectConfirm) {
        Dialog(onDismissRequest = { showDisconnectConfirm = false }) {
            Column(
                Modifier.background(Card, RoundedCornerShape(20.dp)).border(1.dp, BorderHi, RoundedCornerShape(20.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("😢", fontSize = 40.sp); Spacer(Modifier.height(12.dp))
                Text("Отключить $partnerName?", color = Txt, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("Вы сможете подключить другого\nпартнёра после отключения", color = TxtSec, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(20.dp))
                Button(onClick = {
                    PairActivity.unpair(context)
                    pairedState.value = false
                    partnerNameState.value = ""
                    showDisconnectConfirm = false
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF3B5C)), shape = RoundedCornerShape(12.dp)) {
                    Text("Да, отключить", color = Color.White, fontSize = 14.sp)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = { showDisconnectConfirm = false }) { Text("Отмена", color = TxtSec) }
            }
        }
    }

    if (showWidgetInfo) {
        Dialog(onDismissRequest = { showWidgetInfo = false }) {
            Column(Modifier.background(Card, RoundedCornerShape(20.dp)).border(1.dp, BorderHi, RoundedCornerShape(20.dp)).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📱", fontSize = 40.sp); Spacer(Modifier.height(12.dp))
                Text("Виджет на обоях", color = Txt, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Text("Рисунки от партнёра будут появляться\nпрямо на вашем рабочем столе\nчерез Live Wallpaper.", color = TxtSec, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(16.dp))
                Button(onClick = {
                    showWidgetInfo = false
                    try { context.startActivity(Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: Exception) {}
                }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Gold), shape = RoundedCornerShape(12.dp)) {
                    Text("Установить", color = Color(0xFF181B22), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp)); TextButton(onClick = { showWidgetInfo = false }) { Text("Закрыть", color = TxtSec) }
            }
        }
    }

    if (showSettings) {
        Dialog(onDismissRequest = { showSettings = false }) {
            Column(Modifier.background(Card, RoundedCornerShape(20.dp)).border(1.dp, BorderHi, RoundedCornerShape(20.dp)).padding(20.dp)) {
                Text("Настройки", color = Txt, fontSize = 18.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.height(16.dp))
                SettingsRow("📱", "Установить Live Wallpaper") {
                    showSettings = false; try { context.startActivity(Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (_: Exception) {}
                }
                
                SettingsRow("🔗", "Привязка партнёра") { showSettings = false; context.startActivity(Intent(context, PairActivity::class.java)) }
                Spacer(Modifier.height(12.dp))
                TextButton(onClick = { showSettings = false }, modifier = Modifier.align(Alignment.End)) { Text("Закрыть", color = TxtSec) }
            }
        }
    }

    // ═══ Инструкция по виджету ═══
    if (showInstruction) {
        Dialog(onDismissRequest = { showInstruction = false; showWidgetArrow = true }) {
            Column(
                Modifier.background(Card, RoundedCornerShape(20.dp)).border(1.dp, BorderHi, RoundedCornerShape(20.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("📱", fontSize = 40.sp)
                Spacer(Modifier.height(12.dp))
                Text("Настройте обои!", color = Txt, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(12.dp))
                Text(
                    "Чтобы рисовать прямо на обоях собеседника, оба включите виджет:",
                    color = TxtSec, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 20.sp
                )
                Spacer(Modifier.height(16.dp))

                Column(Modifier.fillMaxWidth().background(Color(0xFF1F222A), RoundedCornerShape(14.dp)).padding(14.dp)) {
                    Text("1. Нажмите «Виджет» внизу экрана", color = Txt, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("2. Нажмите «Установить Live Wallpaper»", color = Txt, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("3. Найдите «LoveSketch» в списке", color = Txt, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("4. Нажмите «Установить как обои»", color = Txt, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text("5. Выберите «Главный экран и экран блокировки»", color = Gold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }

                Spacer(Modifier.height(16.dp))
                Text("⚠️ Оба партнёра должны это сделать!", color = Color(0xFFF0C541), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = { showInstruction = false; showWidgetArrow = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("Понятно!", color = Color(0xFF181B22), fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }

    // ═══ ЭКРАН ═══
    Column(Modifier.fillMaxSize().background(Bg).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row { Text("Love", color = Txt, fontSize = 22.sp, fontWeight = FontWeight.Light, letterSpacing = 1.sp); Text("Sketch", color = Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            Text("💕", fontSize = 20.sp)
        }

        if (!paired) {
            Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).border(1.dp, GoldBrd, RoundedCornerShape(16.dp))
                .clickable { context.startActivity(Intent(context, PairActivity::class.java)) }.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👫", fontSize = 32.sp); Spacer(Modifier.height(8.dp))
                Text("Подключи партнёра", color = Txt, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text("Создай код и отправь любимому человеку,\nчтобы начать рисовать друг другу", color = TxtSec, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 18.sp, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(14.dp))
                Box(Modifier.background(Gold, RoundedCornerShape(12.dp)).padding(horizontal = 20.dp, vertical = 10.dp)) {
                    Text("Подключить партнёра", color = Color(0xFF181B22), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).border(1.dp, BorderHi, RoundedCornerShape(16.dp))
                .clickable { showPartnerMenu = true }.padding(14.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(CardDark, CircleShape).border(1.dp, GoldBrd, CircleShape), contentAlignment = Alignment.Center) {
                    Text(partnerName.take(1), color = Gold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(partnerName, color = Txt, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 3.dp)) {
                        Box(Modifier.size(6.dp).background(Green, CircleShape)); Spacer(Modifier.width(5.dp))
                        Text("Подключён", color = Green, fontSize = 11.sp)
                    }
                }
                Text("›", color = TxtDim, fontSize = 16.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        Column(Modifier.fillMaxWidth().background(Card, RoundedCornerShape(16.dp)).border(1.dp, BorderHi, RoundedCornerShape(16.dp))
            .clickable { if (!isPremium) context.startActivity(Intent(context, PaywallActivity::class.java)) }.padding(14.dp, 12.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(if (isPremium) "Тариф" else "Остаток рисунков", color = TxtSec, fontSize = 13.sp)
                Text(if (isPremium) "ПОЛНЫЙ 💎" else limitText, color = Txt, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
            if (!isPremium) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(progress = remainingDrawings.toFloat() / DailyLimitManager.FREE_DAILY_LIMIT, modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)), color = Gold, trackColor = Bg)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Box(Modifier.background(Card, RoundedCornerShape(10.dp)).border(1.dp, BorderHi, RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 5.dp)) {
                        Text("Премиум", color = Gold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        if (paired) {
            Spacer(Modifier.height(18.dp))
            Text("РЕЖИМ ДОСТАВКИ", color = TxtDim, fontSize = 10.sp, letterSpacing = 2.sp, modifier = Modifier.padding(bottom = 10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModeCard("🎨", "LIVE", "Рисунок в реальном\nвремени на обоях", selectedMode == DeliveryMode.LIVE, Green, Modifier.weight(1f)) {
                    selectedMode = DeliveryMode.LIVE; 
                }
                ModeCard("💌", "Готовый рисунок", "Открытка для\nпартнёра", selectedMode == DeliveryMode.PUSH, Gold, Modifier.weight(1f)) {
                    selectedMode = DeliveryMode.PUSH; 
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // Кнопка "?" — инструкция по виджету
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF2A2D36))
                    .border(1.dp, BorderHi, CircleShape)
                    .clickable { showInstruction = true },
                contentAlignment = Alignment.Center
            ) { Text("?", color = TxtSec, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        }

        Button(onClick = {
            if (!paired) { context.startActivity(Intent(context, PairActivity::class.java)); return@Button }
            if (!limitManager.canDraw(isPremium)) { context.startActivity(Intent(context, PaywallActivity::class.java)); return@Button }
            context.startActivity(Intent(context, DrawingActivity::class.java).apply { putExtra("mode", selectedMode.name); putExtra("is_premium", isPremium) })
        }, modifier = Modifier.fillMaxWidth().height(56.dp), colors = ButtonDefaults.buttonColors(containerColor = if (paired) Gold else CardDark), shape = RoundedCornerShape(14.dp)) {
            Text(
                when { !paired -> "🎨  Сначала подключите партнёра"; !isPremium && remainingDrawings == 0 -> "Лимит исчерпан — Премиум"; selectedMode == DeliveryMode.LIVE -> "🎨  Рисовать"; else -> "💌  Нарисовать рисунок" },
                color = if (paired) Color(0xFF181B22) else TxtDim, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
            NavItem("👫", "Пара", true) { context.startActivity(Intent(context, PairActivity::class.java)) }
            NavItem("✨", "Премиум", false) { context.startActivity(Intent(context, PaywallActivity::class.java)) }
            Box(Modifier.border(1.5.dp, TxtSec, RoundedCornerShape(8.dp)).clickable {
                if (paired) {
                    if (limitManager.canDraw(isPremium)) context.startActivity(Intent(context, DrawingActivity::class.java).apply { putExtra("mode", selectedMode.name); putExtra("is_premium", isPremium) })
                    else context.startActivity(Intent(context, PaywallActivity::class.java))
                } else context.startActivity(Intent(context, PairActivity::class.java))
            }.padding(horizontal = 12.dp, vertical = 4.dp)) { Text("Рисунок", color = Txt, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showWidgetArrow) {
                    Text("↓", color = Gold, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                NavItem("📱", "Виджет", false) { showWidgetInfo = true; showWidgetArrow = false }
            }
            NavItem("⚙️", "Ещё", false) { showSettings = true }
        }
    }
}

@Composable
fun ModeCard(emoji: String, title: String, desc: String, sel: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(if (sel) accent.copy(alpha = 0.07f) else Card)
        .border(1.dp, if (sel) accent.copy(alpha = 0.22f) else BorderHi, RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(14.dp)) {
        Column {
            Text(emoji, fontSize = 22.sp); Spacer(Modifier.height(6.dp))
            Text(title, color = if (sel) accent else TxtSec, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.5.sp); Spacer(Modifier.height(3.dp))
            Text(desc, color = TxtDim, fontSize = 10.sp, lineHeight = 14.sp)
            if (sel) { Spacer(Modifier.height(7.dp)); Box(Modifier.background(accent.copy(alpha = 0.1f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp)) { Text("Активен", color = accent, fontSize = 9.sp) } }
        }
    }
}

@Composable
fun NavItem(icon: String, label: String, active: Boolean, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(icon, fontSize = 16.sp, color = if (active) Txt else TxtDim); Text(label, fontSize = 9.sp, color = if (active) Txt else TxtDim)
    }
}

@Composable
fun SettingsRow(icon: String, label: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 18.sp); Spacer(Modifier.width(12.dp)); Text(label, color = Txt, fontSize = 14.sp); Spacer(Modifier.weight(1f)); Text("›", color = TxtDim)
    }
}
