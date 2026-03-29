package com.lovesketch.billing

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import java.time.LocalDate

class DailyLimitManager(private val context: Context) {
    companion object { const val FREE_DAILY_LIMIT = 50 }
    private val prefs get() = context.getSharedPreferences("lovesketch_limits", Context.MODE_PRIVATE)
    private fun today(): String = LocalDate.now().toString()
    private fun resetIfNewDay() { if (prefs.getString("date", "") != today()) prefs.edit().putString("date", today()).putInt("used", 0).apply() }
    fun getUsedToday(): Int { resetIfNewDay(); return prefs.getInt("used", 0) }
    fun canDraw(isPremium: Boolean): Boolean { if (isPremium) return true; return getUsedToday() < FREE_DAILY_LIMIT }
    fun recordDrawing(isPremium: Boolean): Boolean { if (isPremium) return true; resetIfNewDay(); val u = prefs.getInt("used", 0); if (u >= FREE_DAILY_LIMIT) return false; prefs.edit().putInt("used", u + 1).apply(); return true }
    fun getRemaining(isPremium: Boolean): Int { if (isPremium) return Int.MAX_VALUE; return (FREE_DAILY_LIMIT - getUsedToday()).coerceAtLeast(0) }
    fun getStatusText(isPremium: Boolean): String { if (isPremium) return "∞ Безлимит"; return "${getRemaining(false)} из $FREE_DAILY_LIMIT" }
    fun remainingDrawings(isPremium: Boolean): Flow<Int> = flowOf(getRemaining(isPremium))
}
