package com.boardgamegeek.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asBoundedRating
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme
import java.text.DecimalFormat

object RatingDefaults {
    val widthLarge = 56.dp
    val widthSmall = 48.dp
    val shape = RoundedCornerShape(4.dp)
    val borderWidth = 1.dp
    val borderDarkenRatio = 0.75f
    const val format = "#0.#"

    @Composable
    fun textStyleLarge() = MaterialTheme.typography.titleMedium

    @Composable
    fun textStyleSmall() = MaterialTheme.typography.labelLarge

    val colors = listOf(
        Color(0xFFFF0000.toInt()), // 1
        Color(0xFFFF3366.toInt()), // 2
        Color(0xFFFF6699.toInt()), // 3
        Color(0xFFFF66CC.toInt()), // 4
        Color(0xFFCC99FF.toInt()), // 5
        Color(0xFF9999FF.toInt()), // 6
        Color(0xFF99FFFF.toInt()), // 7
        Color(0xFF66FF99.toInt()), // 8
        Color(0xFF33CC99.toInt()), // 9
        Color(0xFF00CC00.toInt()), // 10
    )

//    val newColors = listOf(
//        Color(0xffb2151f.toInt()), // 1
//        Color(0xffb2151f.toInt()), // 2
//        Color(0xffd71925.toInt()), // 3
//        Color(0xffd71925.toInt()), // 4
//        Color(0xff5369a2.toInt()), // 5
//        Color(0xff5369a2.toInt()), // 6
//        Color(0xff1978b3.toInt()), // 7
//        Color(0xff1D804C.toInt()), // 8
//        Color(0xff186b40.toInt()), // 9
//        Color(0xff186B40.toInt()), // 10
//    )
}

@Composable
fun SmallRating(
    rating: Double,
    modifier: Modifier = Modifier,
) {
    Rating(
        rating = rating,
        modifier = modifier,
        style = RatingDefaults.textStyleSmall(),
        width = RatingDefaults.widthSmall,
    )
}

@Composable
fun Rating(
    rating: Double,
    modifier: Modifier = Modifier,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    format: DecimalFormat = remember { DecimalFormat(RatingDefaults.format) },
    style: TextStyle = RatingDefaults.textStyleLarge(),
    width: Dp = RatingDefaults.widthLarge,
) {
    val backgroundColor = remember(rating) { rating.ratingToColor() }
    val borderColor = remember(backgroundColor) { backgroundColor.darkenColor(RatingDefaults.borderDarkenRatio) }
    val shape = RatingDefaults.shape

    Text(
        text = rating.asBoundedRating(LocalContext.current, format, R.string.unrated_abbr),
        color = backgroundColor.getTextColor(textColor).takeUnless { it == Color.Transparent } ?: textColor,
        textAlign = TextAlign.Center,
        modifier = modifier
            .widthIn(min = width)
            .background(backgroundColor, shape)
            .border(RatingDefaults.borderWidth, borderColor, shape),
        style = style,
        overflow = TextOverflow.Clip,
        maxLines = 1,
    )
}

fun Double.ratingToColor(): Color = toComposeColor(RatingDefaults.colors)

fun Double.toComposeColor(colors: List<Color>, defaultColor: Color = Color.Transparent): Color {
    return if (this < 1.0 || this > colors.size) {
        defaultColor
    } else {
        val index = this.toInt()
        val low = colors.getOrNull(index - 1) ?: defaultColor
        val high = colors.getOrNull(index) ?: return low
        lerp(low, high, (this - index).toFloat())
    }
}

fun Color.darkenColor(ratio: Float = 0.5f): Color {
    return if (this == Color.Transparent) {
        Color.Gray.copy(alpha = ratio)
    } else {
        lerp(this, Color.Black, ratio)
    }
}

@Composable
fun Color.getTextColor(transparentColor: Color = Color.Black): Color {
    return if (this == Color.Transparent) {
        transparentColor
    } else if (this.isDark()) {
        MaterialTheme.extendedColorScheme.current.onDarkBackground
    } else {
        MaterialTheme.extendedColorScheme.current.onLightBackground
    }
}

fun Color.isDark(): Boolean {
    return luminance() < 0.3f
}

@PreviewLightDark
@Composable
private fun RatingPreview(
    @PreviewParameter(RatingPreviewParameterProvider::class) rating: Double
) {
    BggAppTheme {
        Rating(
            rating = rating,
            modifier = Modifier.background(MaterialTheme.colorScheme.background)
        )
    }
}

private class RatingPreviewParameterProvider : PreviewParameterProvider<Double> {
    override val values = sequenceOf(
        0.0,
        1.0,
        2.0,
        3.0,
        4.0,
        5.0,
        6.0,
        7.0,
        8.0,
        9.0,
        10.0,
        8.5,
        6.49,
    )
}
