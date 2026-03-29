package com.lovesketch.premium

import androidx.compose.ui.graphics.Color

// ══════════════════════════════════════════════
// СТИКЕРЫ
// ══════════════════════════════════════════════

data class StickerPack(
    val id: String,
    val name: String,
    val stickers: List<String>,
    val isPremium: Boolean
)

val FREE_STICKERS = StickerPack(
    id = "basic",
    name = "Базовые",
    stickers = listOf("❤️", "💕", "✨", "🌙", "☀️", "🦋", "🌸", "💫", "😘", "🥰"),
    isPremium = false
)

val PREMIUM_STICKER_PACKS = listOf(
    StickerPack(
        id = "romantic",
        name = "Романтика 💝",
        stickers = listOf("💝", "💘", "💖", "💗", "💓", "💞", "💟", "❣️", "💌", "🫶",
                          "👩‍❤️‍👨", "💑", "👩‍❤️‍💋‍👨", "🫂", "💋", "👄", "🌹", "💐", "🥂", "🍾"),
        isPremium = true
    ),
    StickerPack(
        id = "cute_animals",
        name = "Милые зверьки 🐱",
        stickers = listOf("🐱", "🐰", "🦊", "🐻", "🐼", "🐨", "🦁", "🐯", "🐶", "🐹",
                          "🦄", "🐸", "🐧", "🦋", "🐝", "🐾", "🐣", "🦢", "🕊️", "🐇"),
        isPremium = true
    ),
    StickerPack(
        id = "nature",
        name = "Природа 🌿",
        stickers = listOf("🌈", "🌊", "🏔️", "🌅", "🌄", "🌻", "🌷", "🌺", "🍀", "🌿",
                          "🍃", "🍂", "🌾", "🎋", "🪷", "🌵", "🌴", "🪻", "🌼", "🪸"),
        isPremium = true
    ),
    StickerPack(
        id = "galaxy",
        name = "Космос 🌌",
        stickers = listOf("🌌", "🪐", "⭐", "🌟", "💫", "✨", "☄️", "🌠", "🌑", "🌕",
                          "🔭", "🚀", "👽", "🛸", "🌍", "🌙", "🌛", "🌜", "⚡", "🌀"),
        isPremium = true
    ),
    StickerPack(
        id = "food_love",
        name = "Вкусняшки 🍰",
        stickers = listOf("🍰", "🧁", "🍩", "🍪", "🎂", "🍫", "🍬", "🍭", "🍓", "🍒",
                          "🥐", "🧇", "🍦", "🍨", "☕", "🍵", "🧋", "🥤", "🍷", "🫖"),
        isPremium = true
    )
)

fun getAllStickerPacks(): List<StickerPack> =
    listOf(FREE_STICKERS) + PREMIUM_STICKER_PACKS


// ══════════════════════════════════════════════
// КИСТИ
// ══════════════════════════════════════════════

data class BrushStyle(
    val id: String,
    val name: String,
    val icon: String,
    val isPremium: Boolean,
    // Параметры рендеринга
    val opacity: Float = 1f,
    val spacing: Float = 0f,       // 0 = непрерывная линия
    val softEdge: Boolean = false,  // мягкие края (blur)
    val pattern: BrushPattern = BrushPattern.SOLID,
    val widthMultiplier: Float = 1f
)

enum class BrushPattern {
    SOLID,       // обычная сплошная
    DOTTED,      // точечная
    DASHED,      // пунктирная
    CALLIGRAPHY, // каллиграфия (ширина зависит от угла)
    GLOW,        // светящаяся
    SPRAY,       // спрей
    MARKER,      // маркер (полупрозрачный)
    NEON,        // неоновая
    WATERCOLOR,  // акварель (мягкие края + прозрачность)
    GLITTER      // блёстки (точки вокруг линии)
}

val FREE_BRUSHES = listOf(
    BrushStyle(id = "basic", name = "Обычная", icon = "✏️",
        isPremium = false),
    BrushStyle(id = "thick", name = "Толстая", icon = "🖊️",
        isPremium = false, widthMultiplier = 2f),
    BrushStyle(id = "dotted", name = "Точечная", icon = "⚬",
        isPremium = false, pattern = BrushPattern.DOTTED, spacing = 8f),
)

val PREMIUM_BRUSHES = listOf(
    BrushStyle(id = "calligraphy", name = "Каллиграфия", icon = "🖋️",
        isPremium = true, pattern = BrushPattern.CALLIGRAPHY),
    BrushStyle(id = "glow", name = "Свечение", icon = "✨",
        isPremium = true, pattern = BrushPattern.GLOW),
    BrushStyle(id = "neon", name = "Неон", icon = "💡",
        isPremium = true, pattern = BrushPattern.NEON),
    BrushStyle(id = "spray", name = "Спрей", icon = "💨",
        isPremium = true, pattern = BrushPattern.SPRAY, spacing = 2f),
    BrushStyle(id = "marker", name = "Маркер", icon = "🖍️",
        isPremium = true, pattern = BrushPattern.MARKER, opacity = 0.5f),
    BrushStyle(id = "watercolor", name = "Акварель", icon = "🎨",
        isPremium = true, pattern = BrushPattern.WATERCOLOR, softEdge = true, opacity = 0.6f),
    BrushStyle(id = "glitter", name = "Блёстки", icon = "💎",
        isPremium = true, pattern = BrushPattern.GLITTER),
)

fun getAllBrushes(): List<BrushStyle> = FREE_BRUSHES + PREMIUM_BRUSHES


// ══════════════════════════════════════════════
// ПАЛИТРЫ ЦВЕТОВ
// ══════════════════════════════════════════════

data class ColorPalette(
    val id: String,
    val name: String,
    val colors: List<Long>,  // ARGB hex
    val isPremium: Boolean
)

val FREE_PALETTE = ColorPalette(
    id = "basic",
    name = "Базовая",
    colors = listOf(
        0xFFFF6B8A, 0xFFFF8FA3, 0xFFFFB3C1, 0xFFFFC8DD,
        0xFFC9B1FF, 0xFFA78BFA, 0xFF7C5CFC,
        0xFF67E8F9, 0xFF5EEAD4, 0xFF86EFAC,
        0xFFFDE68A, 0xFFFDBA74, 0xFFFFFFFF, 0xFF1E1E2E
    ),
    isPremium = false
)

val PREMIUM_PALETTES = listOf(
    ColorPalette(
        id = "pastel",
        name = "Пастель 🌸",
        colors = listOf(
            0xFFFAD2E1, 0xFFE8C2E0, 0xFFBBD5F0, 0xFFC5E8D4,
            0xFFFFF3C7, 0xFFFFDEB4, 0xFFE2D4F0, 0xFFD1EAF0,
            0xFFF3E0D2, 0xFFD4E9E2, 0xFFE8E0F0, 0xFFF0E4D4
        ),
        isPremium = true
    ),
    ColorPalette(
        id = "neon",
        name = "Неон 💡",
        colors = listOf(
            0xFFFF0080, 0xFFFF00FF, 0xFF8000FF, 0xFF0040FF,
            0xFF00FFFF, 0xFF00FF80, 0xFF00FF00, 0xFF80FF00,
            0xFFFFFF00, 0xFFFF8000, 0xFFFF0000, 0xFFFF0040
        ),
        isPremium = true
    )
)
