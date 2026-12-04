package com.boardgamegeek.ui.compose

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import com.boardgamegeek.ui.theme.ExtendedColorScheme

fun Double.toComposeColor(colors: List<Color>, defaultColor: Color): Color {
    return if (this < 1.0 || this > colors.size) {
        defaultColor
    } else {
        val index = this.toInt()
        val low = colors.getOrNull(index - 1) ?: defaultColor
        val high = colors.getOrNull(index) ?: return low
        lerp(low, high, (this - index).toFloat())
    }
}

fun Color.darkenColor(ratio: Float = 0.25f): Color {
    return if (this == Color.Transparent) {
        Color.Gray.copy(alpha = ratio)
    } else {
        lerp(this, Color.Black, ratio)
    }
}

fun Color.lightenColor(ratio: Float = 0.25f): Color {
    return if (this == Color.Transparent) {
        Color.Gray.copy(alpha = ratio)
    } else {
        lerp(this, Color.White, ratio)
    }
}

@Suppress("unused")
fun Color.desaturate(ratio: Float = 0.4f): Color {
    val outHsl = FloatArray(3)
    ColorUtils.colorToHSL(this.toArgb(), outHsl)
    outHsl[1] *= ratio
    return Color(ColorUtils.HSLToColor(outHsl))
}

fun Color?.getTextColor(extendedColorScheme: ExtendedColorScheme): Color {
    return when {
        this == null -> Color.Unspecified
        this == Color.Transparent -> Color.Unspecified
        this.isDark() -> extendedColorScheme.onDarkBackground
        else -> extendedColorScheme.onLightBackground
    }
}

fun Color?.getSurfaceTextColor(extendedColorScheme: ExtendedColorScheme): Color {
    return when {
        this == null -> Color.Unspecified
        this == Color.Transparent -> Color.Unspecified
        this.isDark() -> extendedColorScheme.onDarkSurface
        else -> extendedColorScheme.onLightSurface
    }
}

fun Color?.getSurfaceVariantTextColor(extendedColorScheme: ExtendedColorScheme): Color {
    return when {
        this == null -> Color.Unspecified
        this == Color.Transparent -> Color.Unspecified
        this.isDark() -> extendedColorScheme.onDarkSurfaceVariant
        else -> extendedColorScheme.onLightSurfaceVariant
    }
}

fun Color.isDark(): Boolean {
    // This was the old method, but it seems to be working less well
    //    return (299 * this.red +
    //            587 * this.green +
    //            114 * this.blue) / 1000f < 0.3
    return luminance() < 0.3f
}
