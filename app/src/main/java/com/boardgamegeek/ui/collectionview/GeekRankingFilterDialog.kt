package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.GeekRankingFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun GeekRankingFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Int = GeekRankingFilterer.LOWER_BOUND,
    max: Int = GeekRankingFilterer.UPPER_BOUND,
    includeUnranked: Boolean = false,
    onSetFilter: (min: Int, max: Int, includeUnranked: Boolean) -> Unit = { _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) {
        mutableIntStateOf(min.coerceIn(GeekRankingFilterer.LOWER_BOUND, GeekRankingFilterer.UPPER_BOUND))
    }
    var currentMax by remember(max) {
        mutableIntStateOf(max.coerceIn(GeekRankingFilterer.LOWER_BOUND, GeekRankingFilterer.UPPER_BOUND))
    }
    var currentIncludeUnranked by remember(includeUnranked) { mutableStateOf(includeUnranked) }

    FilterDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        buttons = {
            TextButton(
                onClick = {
                    onClearFilter()
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.clear))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onSetFilter(currentMin, currentMax, currentIncludeUnranked)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        GeekRankingFilterDialogContent(
            min = currentMin,
            max = currentMax,
            includeUnranked = currentIncludeUnranked,
            onMinChange = { currentMin = it },
            onMaxChange = { currentMax = it },
            onIncludeUnrankedChange = { currentIncludeUnranked = it }
        )
    }
}

@Composable
private fun GeekRankingFilterDialogContent(
    min: Int,
    max: Int,
    includeUnranked: Boolean,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onIncludeUnrankedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val displayText = remember(min, max, includeUnranked, context) {
        GeekRankingFilterer(context).apply {
            this.min = min
            this.max = max
            this.includeUnranked = includeUnranked
        }.describeRange()
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "#$displayText",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        val sliderRange = GeekRankingFilterer.LOWER_BOUND.toFloat()..GeekRankingFilterer.UPPER_BOUND.toFloat()

        RangeSlider(
            value = min.toFloat()..max.toFloat(),
            onValueChange = { range ->
                onMinChange(range.start.roundToInt())
                onMaxChange(range.endInclusive.roundToInt())
            },
            valueRange = sliderRange,
            modifier = Modifier.fillMaxWidth()
        )

        RangeStepperButtons(
            min = min,
            max = max,
            lowerBound = GeekRankingFilterer.LOWER_BOUND,
            upperBound = GeekRankingFilterer.UPPER_BOUND,
            onMinChange = onMinChange,
            onMaxChange = onMaxChange
        )

        FilterCheckboxRow(
            text = stringResource(R.string.include_missing_values),
            checked = includeUnranked,
            onCheckedChange = onIncludeUnrankedChange
        )
    }
}

@Preview(showBackground = true, name = "Geek Ranking Dialog Content")
@Composable
private fun GeekRankingFilterDialogContentPreview() {
    BggAppTheme {
        GeekRankingFilterDialogContent(
            min = 1,
            max = 500,
            includeUnranked = true,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUnrankedChange = {}
        )
    }
}

@Preview(name = "Geek Ranking Dialog Preview")
@Composable
private fun GeekRankingFilterDialogPreview() {
    BggAppTheme {
        GeekRankingFilterDialog(
            title = "Geek Ranking",
            min = 1,
            max = 100
        )
    }
}
