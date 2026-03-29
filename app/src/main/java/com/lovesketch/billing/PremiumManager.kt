package com.lovesketch.billing

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class PremiumManager(private val context: Context) {

    private val prefs get() = context.getSharedPreferences("lovesketch_premium", Context.MODE_PRIVATE)

    val isPremium: Flow<Boolean> get() = flowOf(isPremiumNow())

    fun isPremiumNow(): Boolean = prefs.getBoolean("premium", false)

    fun activate() { prefs.edit().putBoolean("premium", true).apply() }

    fun deactivate() { prefs.edit().putBoolean("premium", false).apply() }

    fun checkSubscriptionStatus() { /* TODO: проверка через сервер */ }
}
