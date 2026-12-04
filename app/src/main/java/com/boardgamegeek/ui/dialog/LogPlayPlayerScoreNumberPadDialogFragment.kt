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
fun LogPlayPlayerScoreNumberPadDialog(
    playerIndex: Int,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onScoreEntered: (playerIndex: Int, score: Double) -> Unit,
    modifier: Modifier = Modifier,
    colorDescription: String? = null,
    subtitle: String? = null,
) {
    val headerColor = remember(colorDescription) {
        val colorInt = colorDescription.asColorRgb()
        if (colorInt != AndroidColor.TRANSPARENT) Color(colorInt) else null
    }

    NumberPadDialog(
        title = stringResource(R.string.score),
        subtitle = subtitle,
        headerColor = headerColor,
        initialValue = initialValue,
        onDismissRequest = onDismissRequest,
        onDone = { score ->
            onScoreEntered(playerIndex, score)
        },
        modifier = modifier,
    )
}
