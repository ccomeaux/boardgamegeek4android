package com.boardgamegeek.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    const val FORMAT = "#0.#"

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
    format: DecimalFormat = remember { DecimalFormat(RatingDefaults.FORMAT) },
    style: TextStyle = RatingDefaults.textStyleLarge(),
    width: Dp = RatingDefaults.widthLarge,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extendedColorScheme = MaterialTheme.extendedColorScheme.current
    val shape = RatingDefaults.shape
    val backgroundColor = remember(rating) { rating.ratingToColor(colorScheme.surface) }
    val borderColor = remember(backgroundColor) { backgroundColor.darkenColor() }
    val textColor = remember(backgroundColor) { backgroundColor.getTextColor(extendedColorScheme) }

    Text(
        text = rating.asBoundedRating(LocalContext.current, format, R.string.unrated_abbr),
        color = textColor,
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

fun Double.ratingToColor(defaultColor: Color): Color = toComposeColor(RatingDefaults.colors, defaultColor)

@PreviewLightDark
@Composable
private fun RatingPreview(
    @PreviewParameter(RatingPreviewParameterProvider::class) rating: Double
) {
    BggAppTheme {
        Rating(
            rating = rating,
            modifier = Modifier.padding(12.dp)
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
