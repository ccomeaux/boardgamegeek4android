package com.boardgamegeek.ui.compose

import androidx.annotation.ColorInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.boardgamegeek.extensions.asColorRgb
import com.boardgamegeek.extensions.darkenColor
import com.boardgamegeek.extensions.isColorDark
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme

object ColorBoxDefaults {
    val sizeSmall = 24.dp
    val sizeMedium = 40.dp
    val sizeLarge = 64.dp
    val Padding = 4.dp
    val BorderWidth = 1.dp
}

/**
 * A circular box that displays a color.
 *
 * @param colorName The name of the color to display (e.g., "red", "blue").
 * @param modifier The modifier to be applied to the box.
 * @param size The size of the box.
 * @param content The content to be displayed inside the box. It receives the recommended "on" color
 * based on the brightness of the background color.
 */
@Composable
fun ColorBox(
    colorName: String,
    modifier: Modifier = Modifier,
    size: Dp = ColorBoxDefaults.sizeMedium,
    content: @Composable BoxScope.(Color) -> Unit = {},
) {
    val colorRgb = remember(colorName) { colorName.asColorRgb() }
    ColorBox(
        colorRgb = colorRgb,
        modifier = modifier,
        size = size,
        content = content,
    )
}

/**
 * A circular box that displays a color.
 *
 * @param colorRgb The RGB value of the color to display.
 * @param modifier The modifier to be applied to the box.
 * @param size The size of the box.
 * @param content The content to be displayed inside the box. It receives the recommended "on" color
 * based on the brightness of the background color.
 */
@Composable
fun ColorBox(
    @ColorInt colorRgb: Int,
    modifier: Modifier = Modifier,
    size: Dp = ColorBoxDefaults.sizeMedium,
    content: @Composable BoxScope.(Color) -> Unit = {},
) {
    val backgroundColor = remember(colorRgb) { Color(colorRgb) }
    val borderColor = remember(colorRgb) { Color(colorRgb.darkenColor(0.75)) }
    val isDark = remember(colorRgb) { colorRgb.isColorDark() }

    val onColor = if (colorRgb == 0) {
        Color.Unspecified
    } else if (isDark) {
        MaterialTheme.extendedColorScheme.current.onDarkBackground
    } else {
        MaterialTheme.extendedColorScheme.current.onLightBackground
    }

    Box(
        modifier = modifier
            .padding(ColorBoxDefaults.Padding)
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(ColorBoxDefaults.BorderWidth, borderColor, CircleShape)
    ) {
        content(onColor)
    }
}

@Preview(showBackground = true)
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

class ColorNameProvider : PreviewParameterProvider<String> {
    override val values = sequenceOf(
        "red",
        "green",
        "blue",
        "yellow",
        "",
    )
}

