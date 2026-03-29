package com.lovesketch.ui

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Bg = Color(0xFF181B22)
private val Card = Color(0xFF2A2D36)
private val Gold = Color(0xFFF0C541)
private val GoldBrd = Color(0x40F0C541)
private val Txt = Color(0xFFE8E8EA)
private val TxtSec = Color(0xFF8A8D95)
private val TxtDim = Color(0xFF555860)

class PairActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            var tab by remember { mutableStateOf("create") }
            var code by remember { mutableStateOf<String?>(null) }
            var inputCode by remember { mutableStateOf("") }
            var partnerNameCreate by remember { mutableStateOf("") }
            var myNameJoin by remember { mutableStateOf("") }

            Column(Modifier.fillMaxSize().background(Bg).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth()) { TextButton(onClick = { finish() }) { Text("← Назад", color = TxtSec, fontSize = 14.sp) } }
                Spacer(Modifier.height(16.dp)); Text("💕", fontSize = 48.sp); Spacer(Modifier.height(12.dp))
                Text("Привязка партнёра", color = Txt, fontSize = 22.sp, fontWeight = FontWeight.Light)
                Text("Свяжите два телефона", color = TxtSec, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(24.dp))

                Row(Modifier.fillMaxWidth().background(Color(0xFF1F222A), RoundedCornerShape(12.dp)).padding(3.dp)) {
                    listOf("create" to "Создать пару", "join" to "Ввести код").forEach { (id, lbl) ->
                        Box(Modifier.weight(1f).background(if (tab == id) Card else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { tab = id }.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(lbl, color = if (tab == id) Gold else TxtDim, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))

                if (tab == "create") {
                    if (code != null) {
                        Text("Ваш код:", color = TxtDim, fontSize = 12.sp); Spacer(Modifier.height(10.dp))
                        Box(Modifier.background(Color(0xFF1F222A), RoundedCornerShape(16.dp)).border(1.dp, GoldBrd, RoundedCornerShape(16.dp)).padding(horizontal = 32.dp, vertical = 20.dp)) {
                            Text(code!!, color = Gold, fontSize = 40.sp, fontWeight = FontWeight.Bold, letterSpacing = 10.sp)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Отправьте код партнёру", color = TxtSec, fontSize = 14.sp)
                        Text("Партнёр вводит его во вкладке «Ввести код»", color = TxtDim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        Spacer(Modifier.height(16.dp))
                        Text("✅ Привязка сохранена", color = Color(0xFF4CD964), fontSize = 13.sp)
                    } else {
                        // Имя партнёра
                        Text("Имя партнёра (кого подключаете)", color = TxtDim, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = partnerNameCreate, onValueChange = { if (it.length <= 20) partnerNameCreate = it },
                            placeholder = { Text("Например: Саша", color = TxtDim) }, singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color(0x20FFFFFF), cursorColor = Gold, focusedTextColor = Txt, unfocusedTextColor = Txt),
                            shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                val newCode = (100000..999999).random().toString()
                                code = newCode
                                val name = partnerNameCreate.ifBlank { "Партнёр" }
                                savePair(this@PairActivity, newCode, name)
                                Toast.makeText(this@PairActivity, "Код: $newCode", Toast.LENGTH_LONG).show()
                            },
                            modifier = Modifier.fillMaxWidth().height(56.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Gold),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Создать код", color = Color(0xFF181B22), fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                    }
                } else {
                    // ВВОД КОДА
                    Text("Ваше имя (увидит партнёр)", color = TxtDim, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = myNameJoin, onValueChange = { if (it.length <= 20) myNameJoin = it },
                        placeholder = { Text("Например: Маша", color = TxtDim) }, singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = Color(0x20FFFFFF), cursorColor = Gold, focusedTextColor = Txt, unfocusedTextColor = Txt),
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(14.dp))
                    Text("6-значный код от партнёра", color = TxtDim, fontSize = 12.sp, modifier = Modifier.align(Alignment.Start))
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = inputCode, onValueChange = { v -> val f = v.filter { it.isDigit() }; if (f.length <= 6) inputCode = f },
                        placeholder = { Text("000000", color = TxtDim) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = LocalTextStyle.current.copy(color = Gold, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = 8.sp, textAlign = TextAlign.Center),
                        singleLine = true, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Gold, unfocusedBorderColor = if (inputCode.length == 6) GoldBrd else Color(0x20FFFFFF), cursorColor = Gold),
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (inputCode.length == 6) {
                                val name = myNameJoin.ifBlank { "Партнёр" }
                                savePair(this@PairActivity, inputCode, name)
                                Toast.makeText(this@PairActivity, "Подключено! 💕", Toast.LENGTH_SHORT).show()
                                finish()
                            }
                        },
                        enabled = inputCode.length == 6,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (inputCode.length == 6) Gold else Card, disabledContainerColor = Card),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Присоединиться 💕", color = if (inputCode.length == 6) Color(0xFF181B22) else TxtDim, fontSize = 18.sp, fontWeight = FontWeight.Bold) }
                }

                Spacer(Modifier.weight(1f))
                Column(Modifier.fillMaxWidth().background(Color(0xFF1F222A), RoundedCornerShape(14.dp)).border(1.dp, Color(0x10FFFFFF), RoundedCornerShape(14.dp)).padding(16.dp)) {
                    Text("Как это работает?", color = TxtSec, fontSize = 12.sp, fontWeight = FontWeight.Medium); Spacer(Modifier.height(10.dp))
                    listOf("1" to "Один создаёт код и говорит его партнёру", "2" to "Партнёр вводит этот код", "3" to "Готово! Рисуйте друг другу 💕").forEach { (n, t) ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                            Box(Modifier.size(24.dp).background(Color(0x1EF0C541), RoundedCornerShape(12.dp)).border(1.dp, GoldBrd, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                                Text(n, color = Gold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                            Spacer(Modifier.width(10.dp)); Text(t, color = TxtSec, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val P = "lovesketch_pair"
        fun savePair(ctx: Context, code: String, name: String) {
            ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit()
                .putBoolean("paired", true).putString("room", code).putString("name", name).apply()
        }
        fun isPaired(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getBoolean("paired", false)
        fun getPartnerName(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getString("name", "Партнёр") ?: "Партнёр"
        fun getRoomCode(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE).getString("room", "") ?: ""
        fun unpair(ctx: Context) = ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit().clear().apply()
    }
}
