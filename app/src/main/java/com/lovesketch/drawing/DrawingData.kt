package com.lovesketch.drawing

import android.graphics.Color

/**
 * Одна точка штриха с координатами и давлением стилуса.
 */
data class DrawPoint(
    val x: Float = 0f,
    val y: Float = 0f,
    val pressure: Float = 1f
) {
    // Firebase требует пустой конструктор
    constructor() : this(0f, 0f, 1f)

    fun toMap(): Map<String, Any> = mapOf(
        "x" to x,
        "y" to y,
        "pressure" to pressure
    )
}

/**
 * Один штрих кисти — набор точек с цветом и толщиной.
 */
data class Stroke(
    val id: String = "",
    val points: List<DrawPoint> = emptyList(),
    val color: String = "#FF6B8A",
    val width: Float = 6f,
    val timestamp: Long = System.currentTimeMillis(),
    val senderId: String = ""
) {
    constructor() : this("", emptyList(), "#FF6B8A", 6f, 0L, "")

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "points" to points.map { it.toMap() },
        "color" to color,
        "width" to width,
        "timestamp" to timestamp,
        "senderId" to senderId
    )

    fun colorInt(): Int = Color.parseColor(color)
}

/**
 * Готовый рисунок (для PUSH-режима).
 */
data class Drawing(
    val id: String = "",
    val imageUrl: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val timestamp: Long = 0L,
    val seen: Boolean = false
) {
    constructor() : this("", "", "", "", 0L, false)
}

/**
 * Режим доставки рисунка.
 */
enum class DeliveryMode {
    LIVE,   // штрихи в реальном времени
    PUSH    // готовый рисунок по уведомлению
}

/**
 * Комната (пара пользователей).
 */
data class Room(
    val id: String = "",
    val users: List<String> = emptyList(),
    val mode: String = "push",
    val createdAt: Long = 0L
) {
    constructor() : this("", emptyList(), "push", 0L)
}
