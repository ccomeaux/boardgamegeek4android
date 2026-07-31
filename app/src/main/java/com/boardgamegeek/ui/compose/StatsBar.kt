package com.boardgamegeek.ui.compose

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme
import java.text.NumberFormat

@Composable
fun StatsBar(
    @StringRes titleResId: Int,
    value: Int,
    max: Int,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.outline,
    numberFormat: NumberFormat = NumberFormat.getInstance()
) {
    val title = stringResource(titleResId, numberFormat.format(value))

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.stat_bar_height))
            .clip(MaterialTheme.shapes.small)
            .background(backgroundColor)
        ,
        contentAlignment = Alignment.Center,
    ) {
        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            if (value > 0) {
                Box(
                    modifier = Modifier
                        .weight(value.toFloat())
                        .fillMaxHeight()
                        .background(barColor),
                )
            }
            if (max > value) {
                Box(
                    modifier = Modifier
                        .weight((max - value).toFloat())
                        .fillMaxHeight()
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = colorResource(R.color.inverse_secondary_text)
        )
    }
}

@Preview
@Composable
private fun StatsBarPreview() {
    BggAppTheme {
        StatsBar(
            titleResId = R.string.owning_meter_text,
            value = 75,
            max = 100
        )
    }
}

@Preview
@Composable
private fun StatsBarZeroPreview() {
    BggAppTheme {
        StatsBar(
            titleResId = R.string.owning_meter_text,
            value = 0,
            max = 100
        )
    }
}

@Preview
@Composable
private fun StatsBarFullPreview() {
    BggAppTheme {
        StatsBar(
            titleResId = R.string.owning_meter_text,
            value = 100,
            max = 100,
        )
    }
}
