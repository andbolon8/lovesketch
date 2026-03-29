package com.lovesketch.drawing

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.lovesketch.billing.DailyLimitManager
import com.lovesketch.firebase.FirebaseSyncManager
import com.lovesketch.ui.PaywallActivity

class DrawingActivity : ComponentActivity() {
    private val sync = FirebaseSyncManager()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mode = intent.getStringExtra("mode")?.let { DeliveryMode.valueOf(it) } ?: DeliveryMode.PUSH
        val isPremium = intent.getBooleanExtra("is_premium", false)
        sync.loadRoom(this)
        sync.auth { Log.d("Draw", "Ready room=${sync.roomId}") }
        setContent { DrawScreen(mode, isPremium, sync, DailyLimitManager(this)) { finish() } }
    }
    override fun onDestroy() { super.onDestroy(); sync.stopListening() }
}

@Composable
fun DrawScreen(mode: DeliveryMode, isPremium: Boolean, sync: FirebaseSyncManager,
               lm: DailyLimitManager, onBack: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var color by remember { mutableStateOf("#FF6B8A") }
    var brushSize by remember { mutableFloatStateOf(8f) }
    var isEraser by remember { mutableStateOf(false) }
    var canvasView by remember { mutableStateOf<DrawingCanvas?>(null) }
    var left by remember { mutableIntStateOf(lm.getRemaining(isPremium)) }
    var isSending by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf("colors") }

    val freeColors = listOf("#FF6B8A","#FF8FA3","#FFB3C1","#FFC8DD","#C9B1FF","#A78BFA","#7C5CFC",
        "#4CD964","#00D4AA","#00BFFF","#F0C541","#FFB347","#FFFFFF","#8A8D95")
    val brushSizes = listOf(2f, 5f, 8f, 14f, 22f)
    val premiumBrushes = listOf("✨ Свечение","💡 Неон","🎨 Акварель","💎 Блёстки","🖋️ Каллиграфия","💨 Спрей")
    val premiumStickers = listOf("💝","💘","💖","🦊","🐱","🐰","🌌","🪐","⭐","🍰","🧁","🍩")

    Column(Modifier.fillMaxSize().background(Color(0xFF181B22))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Назад", color = Color(0x99FFFFFF)) }
            if (!isPremium) {
                Text("$left / ${DailyLimitManager.FREE_DAILY_LIMIT}",
                    color = when { left <= 0 -> Color(0xFFFF3B5C); left < 10 -> Color(0xFFF0C541); else -> Color(0xFF8A8D95) },
                    fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            if (mode == DeliveryMode.LIVE) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(6.dp).background(Color(0xFF4CD964), CircleShape))
                    Text("Рисунок в реальном времени", color = Color(0xFF4CD964), fontSize = 10.sp)
                }
            } else {
                Text("Готовый рисунок", color = Color(0xFF8A8D95), fontSize = 12.sp)
            }
        }

        Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            AndroidView(factory = { c ->
                DrawingCanvas(c).also { canvas ->
                    canvasView = canvas
                    canvas.brushColor = android.graphics.Color.parseColor(color)
                    canvas.brushWidth = brushSize
                    canvas.onStrokeCompleted = { stroke ->
                        if (!lm.canDraw(isPremium)) {
                            Toast.makeText(c, "Лимит исчерпан! Подключите Премиум 💎", Toast.LENGTH_LONG).show()
                            c.startActivity(Intent(c, PaywallActivity::class.java))
                        } else {
                            lm.recordDrawing(isPremium); left = lm.getRemaining(isPremium)
                            if (mode == DeliveryMode.LIVE) sync.sendStroke(stroke)
                        }
                    }
                    if (mode == DeliveryMode.LIVE) {
                        sync.listenStrokes { s -> canvas.addExternalStroke(s) }
                    }
                }
            }, update = { canvas ->
                if (isEraser) { canvas.brushColor = android.graphics.Color.parseColor("#000000"); canvas.brushWidth = brushSize * 3; canvas.isEraser = true }
                else { canvas.brushColor = android.graphics.Color.parseColor(color); canvas.brushWidth = brushSize; canvas.isEraser = false }
            }, modifier = Modifier.fillMaxSize())
        }

        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ToolBtn("🎨 Цвета", activeTab == "colors" && !isEraser) { activeTab = "colors"; isEraser = false }
            ToolBtn("🖌️ Кисти", activeTab == "brushes" && !isEraser) { activeTab = "brushes"; isEraser = false }
            ToolBtn("✨ Стикеры", activeTab == "stickers") { activeTab = "stickers" }
            ToolBtn("◻️ Ластик", isEraser) { isEraser = !isEraser }
            ToolBtn("↩", false) { canvasView?.undo() }
            ToolBtn("🗑", false) { canvasView?.clear(); sync.clearAllStrokes() }
        }

        when {
            isEraser -> Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Ластик:", color = Color(0xFF8A8D95), fontSize = 11.sp)
                for (size in brushSizes) { SizeCircle(size, brushSize == size) { brushSize = size } }
            }
            activeTab == "colors" -> Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in freeColors) { val ci = android.graphics.Color.parseColor(c)
                        Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFF000000 or ci.toLong()))
                            .border(if (color == c && !isEraser) 3.dp else 1.dp, if (color == c && !isEraser) Color.White else Color(0x33FFFFFF), CircleShape)
                            .clickable { color = c; isEraser = false }) }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Толщина:", color = Color(0xFF555860), fontSize = 11.sp)
                    for (size in brushSizes) { SizeCircle(size, brushSize == size) { brushSize = size } }
                }
            }
            activeTab == "brushes" -> Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                BrushItem("✏️ Обычная", true, true) {}
                Spacer(Modifier.height(12.dp)); Text("Премиум 🔒", color = Color(0xFFF0C541), fontSize = 11.sp); Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (name in premiumBrushes) { BrushItem(name, false, false) { Toast.makeText(ctx, "Доступно в Премиум 💎", Toast.LENGTH_SHORT).show(); ctx.startActivity(Intent(ctx, PaywallActivity::class.java)) } }
                }
            }
            activeTab == "stickers" -> Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                Text("Премиум стикеры 🔒", color = Color(0xFFF0C541), fontSize = 11.sp); Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (s in premiumStickers) { Box(Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A2D36)).border(1.dp, Color(0x20FFFFFF), RoundedCornerShape(10.dp))
                        .clickable { Toast.makeText(ctx, "Доступно в Премиум 💎", Toast.LENGTH_SHORT).show(); ctx.startActivity(Intent(ctx, PaywallActivity::class.java)) },
                        contentAlignment = Alignment.Center) { Text(s, fontSize = 20.sp); Text("🔒", fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) } }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        if (mode == DeliveryMode.PUSH) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (sent) {
                    Button(onClick = { sync.clearAllStrokes(); canvasView?.clear(); sent = false }, modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2D36)), shape = RoundedCornerShape(14.dp)) {
                        Text("🗑 Стереть у партнёра", color = Color(0xFFFF3B5C), fontSize = 14.sp) }
                    Button(onClick = { sent = false; canvasView?.clear() }, modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2A2D36)), shape = RoundedCornerShape(14.dp)) {
                        Text("Новый рисунок", color = Color(0xFFE8E8EA), fontSize = 14.sp) }
                } else {
                    Button(onClick = { val cv = canvasView ?: return@Button
                        if (cv.isEmpty()) { Toast.makeText(ctx, "Нарисуйте что-нибудь 💕", Toast.LENGTH_SHORT).show(); return@Button }
                        isSending = true
                        sync.sendPushDrawing(cv.getStrokes()) { ok -> isSending = false; if (ok) { sent = true; Toast.makeText(ctx, "Отправлено! 💕", Toast.LENGTH_SHORT).show() } else Toast.makeText(ctx, "Ошибка", Toast.LENGTH_SHORT).show() }
                    }, enabled = !isSending, modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White), shape = RoundedCornerShape(14.dp)) {
                        Text(if (isSending) "Отправка..." else "Отправить рисунок 💌", color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable fun SizeCircle(size: Float, sel: Boolean, onClick: () -> Unit) {
    Box(Modifier.size(36.dp).clip(CircleShape).background(if (sel) Color(0x30F0C541) else Color.Transparent)
        .border(1.dp, if (sel) Color(0xFFF0C541) else Color(0x33FFFFFF), CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) { Box(Modifier.size((size/2+2).dp).clip(CircleShape).background(if (sel) Color(0xFFF0C541) else Color(0xFF555860))) } }
@Composable fun BrushItem(name: String, free: Boolean, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (selected) Color(0x20F0C541) else Color(0xFF2A2D36))
        .border(1.dp, if (selected) Color(0xFFF0C541) else Color(0x20FFFFFF), RoundedCornerShape(10.dp))
        .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(name, color = if (!free) Color(0xFF8A8D95) else Color(0xFFE8E8EA), fontSize = 12.sp); if (!free) { Spacer(Modifier.width(4.dp)); Text("🔒", fontSize = 10.sp) } } } }
@Composable fun ToolBtn(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(Modifier.clip(RoundedCornerShape(10.dp)).background(if (selected) Color(0x20F0C541) else Color(0xFF2A2D36))
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp)) {
        Text(label, color = if (selected) Color(0xFFF0C541) else Color(0xFF8A8D95), fontSize = 11.sp) } }
