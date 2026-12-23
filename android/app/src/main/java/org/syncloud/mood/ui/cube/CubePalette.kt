package org.syncloud.mood.ui.cube

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

object CubePalette {

    val label = Color(0xFFE6EAFF)
    val marker = Color(0xFFC8FAFF)
    val surface = Color(0xE00A0C1B)
    val panel = Color(0xFF0A0C1B)
    val onSurface = Color(0xFFF1F3FF)
    val muted = Color(0x99F1F3FF)
    val liked = Color(0xFFFF6FA5)
    val onAccent = Color(0xFF06101C)

    val accent = Color.hsv(ACCENT_HUE, 0.78f, 1f)
    val lit = lerp(accent, Color.White, 0.25f)

    private const val ACCENT_HUE = 186f
}
