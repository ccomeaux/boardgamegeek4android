package com.boardgamegeek.ui.dialog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asColorRgb
import android.graphics.Color as AndroidColor

@Composable
fun LogPlayPlayerRatingNumberPadDialog(
    playerIndex: Int,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onRatingEntered: (playerIndex: Int, rating: Double) -> Unit,
    modifier: Modifier = Modifier,
    colorDescription: String? = null,
    subtitle: String? = null,
) {
    val headerColor = remember(colorDescription) {
        val colorInt = colorDescription.asColorRgb()
        if (colorInt != AndroidColor.TRANSPARENT) Color(colorInt) else null
    }

    NumberPadDialog(
        title = stringResource(R.string.rating),
        subtitle = subtitle,
        headerColor = headerColor,
        initialValue = initialValue,
        minValue = 1.0,
        maxValue = 10.0,
        maxMantissa = 6,
        onDismissRequest = onDismissRequest,
        onDone = { rating ->
            onRatingEntered(playerIndex, rating)
        },
        modifier = modifier,
    )
}
