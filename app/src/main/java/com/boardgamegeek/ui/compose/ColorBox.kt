package com.boardgamegeek.ui.compose

import android.content.res.Configuration
import androidx.annotation.ColorInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.boardgamegeek.extensions.asColorRgb
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme

object ColorBoxDefaults {
    val sizeSmall = 24.dp
    val sizeMedium = 40.dp
    val sizeLarge = 64.dp
    val padding = 4.dp
    val borderWidth = 1.dp
}

/**
 * A circular box that displays a color.
 *
 * @param colorName The name of the color to display (e.g., "red", "blue").
 * @param modifier The modifier to be applied to the box.
 * @param size The size of the box.
 * @param isDisabled Whether to display the color as disabled.
 * @param content The content to be displayed inside the box. It receives the recommended "on" color
 * based on the brightness of the background color.
 */
@Composable
fun ColorBox(
    colorName: String,
    modifier: Modifier = Modifier,
    size: Dp = ColorBoxDefaults.sizeMedium,
    isDisabled: Boolean = false,
    content: @Composable BoxScope.(Color) -> Unit = {},
) {
    val colorRgb = remember(colorName) { colorName.asColorRgb() }
    ColorBox(
        colorRgb = colorRgb,
        modifier = modifier,
        size = size,
        isDisabled = isDisabled,
        content = content,
    )
}

/**
 * A circular box that displays a color.
 *
 * @param colorRgb The RGB value of the color to display.
 * @param modifier The modifier to be applied to the box.
 * @param size The size of the box.
 * @param isDisabled Whether to display the color as disabled.
 * @param content The content to be displayed inside the box. It receives the recommended "on" color
 * based on the brightness of the background color.
 */
@Composable
fun ColorBox(
    @ColorInt colorRgb: Int,
    modifier: Modifier = Modifier,
    size: Dp = ColorBoxDefaults.sizeMedium,
    isDisabled: Boolean = false,
    content: @Composable BoxScope.(Color) -> Unit = {},
) {
    val extendedColorScheme = MaterialTheme.extendedColorScheme.current
    val darkTheme = isSystemInDarkTheme()
    val backgroundColor = remember(colorRgb) {
        if (colorRgb == 0) Color.Transparent else Color(colorRgb)
    }
    val borderColor = remember(backgroundColor, darkTheme) {
        if (backgroundColor == Color.Transparent)
            if (darkTheme) Color.White else Color.Black
        else
            backgroundColor.darkenColor()
    }
    val onColor = remember(backgroundColor, extendedColorScheme, isDisabled, darkTheme) {
        if (backgroundColor == Color.Transparent)
            if (darkTheme) Color.White else Color.Black
        else {
            val color = backgroundColor.getTextColor(extendedColorScheme)
            if (isDisabled) color.copy(alpha = 0.5f) else color
        }
    }
    val backgroundModifier = remember(backgroundColor, isDisabled) {
        if (backgroundColor == Color.Transparent) {
            Modifier
        } else if (isDisabled) {
            val grayish = lerp(backgroundColor, Color.Gray, 0.5f)
            Modifier.background(grayish)
        } else {
            val gradientColors = listOf(backgroundColor.lightenColor(), backgroundColor, backgroundColor.darkenColor())
            Modifier.background(Brush.linearGradient(gradientColors))
        }
    }

    Box(
        modifier = modifier
            .padding(ColorBoxDefaults.padding)
            .size(size)
            .clip(CircleShape)
            .then(backgroundModifier)
            .border(ColorBoxDefaults.borderWidth, borderColor, CircleShape)
    ) {
        content(onColor)
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ColorBoxPreviewRgb(
    @PreviewParameter(ColorRgbProvider::class) color: Int
) {
    BggAppTheme {
        ColorBox(color, size = ColorBoxDefaults.sizeMedium) { onColor ->
            Text(
                text = "X",
                color = onColor,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

class ColorRgbProvider : PreviewParameterProvider<Int> {
    override val values = sequenceOf(
        0xFF_DB_93_70.toInt(),
        0xFF_FF_D7_00.toInt(),
        0xFF_C0_C0_C0.toInt(),
        0xFF_8C_78_53.toInt(),
        0,
    )
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun ColorBoxPreviewName(
    @PreviewParameter(ColorNameProvider::class) color: String
) {
    BggAppTheme {
        ColorBox(color, size = ColorBoxDefaults.sizeMedium) { onColor ->
            Text(
                text = color.ifBlank { "X" }.first().uppercaseChar().toString(),
                color = onColor,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ColorBoxPreviewDisabled(
    @PreviewParameter(ColorNameProvider::class) color: String
) {
    BggAppTheme {
        ColorBox(color, size = ColorBoxDefaults.sizeMedium, isDisabled = true) { onColor ->
            Text(
                text = color.ifBlank { "X" }.first().uppercaseChar().toString(),
                color = onColor,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

class ColorNameProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf(
        "red",
        "green",
        "blue",
        "yellow",
        "",
    )
}

