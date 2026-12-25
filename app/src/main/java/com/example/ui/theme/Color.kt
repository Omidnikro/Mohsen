package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary brand palette: Academic Emerald-Teal & Warm Amber-Gold
val TealPrimary = Color(0xFF0E6B6B)
val TealPrimaryDark = Color(0xFF094B4B)
val TealContainer = Color(0xFFD2F0ED)
val OnTealContainer = Color(0xFF053333)

val AmberSecondary = Color(0xFFD99026)
val AmberContainer = Color(0xFFFFEBC8)
val OnAmberContainer = Color(0xFF4A2C00)

val CoralTertiary = Color(0xFFD95D24)
val CoralContainer = Color(0xFFFFE0D3)
val OnCoralContainer = Color(0xFF4C1904)

val TelegramBlue = Color(0xFF229ED9)
val TelegramBlueLight = Color(0xFFE3F5FC)

// Light surfaces (warm ivory academic paper aesthetic)
val LightBackground = Color(0xFFF6F7F2)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEBF0EC)
val LightOnSurface = Color(0xFF142121)
val LightOnSurfaceVariant = Color(0xFF4B5E5D)
val LightOutline = Color(0xFFC5D2CE)

// Dark surfaces (deep slate-teal calm study mode)
val DarkTealPrimary = Color(0xFF66D1CA)
val DarkTealContainer = Color(0xFF0B4646)
val DarkAmberSecondary = Color(0xFFF5B851)
val DarkAmberContainer = Color(0xFF4E3508)
val DarkCoralTertiary = Color(0xFFFF9364)
val DarkCoralContainer = Color(0xFF562209)

val DarkBackground = Color(0xFF0D1718)
val DarkSurface = Color(0xFF152426)
val DarkSurfaceVariant = Color(0xFF1E3235)
val DarkOnSurface = Color(0xFFE7F2F0)
val DarkOnSurfaceVariant = Color(0xFFA0B8B6)
val DarkOutline = Color(0xFF334B4E)

// Vibrant Course Accent Swatches
val CoursePaletteHex = listOf(
    "#0E6B6B", // Emerald Teal
    "#D95D24", // Terracotta Coral
    "#2B5EA7", // Royal Cobalt
    "#B87D14", // Academic Gold
    "#8E3B63", // Berry Plum
    "#2D8A5E", // Forest Mint
    "#5B4B9E", // Deep Iris
    "#C0395B", // Crimson Rose
)

fun parseHexColor(hex: String, fallback: Color = TealPrimary): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        if (cleaned.length == 6) {
            Color(android.graphics.Color.parseColor("#$cleaned"))
        } else {
            fallback
        }
    } catch (_: Exception) {
        fallback
    }
}
