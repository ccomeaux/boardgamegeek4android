package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.RatingFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun RatingFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Double = RatingFilterer.LOWER_BOUND,
    max: Double = RatingFilterer.UPPER_BOUND,
    includeUndefined: Boolean = false,
    ignoreRange: Boolean = false,
    onSetFilter: (min: Double, max: Double, includeUndefined: Boolean, ignoreRange: Boolean) -> Unit = { _, _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) { mutableDoubleStateOf(min.coerceIn(RatingFilterer.LOWER_BOUND, RatingFilterer.UPPER_BOUND)) }
    var currentMax by remember(max) { mutableDoubleStateOf(max.coerceIn(RatingFilterer.LOWER_BOUND, RatingFilterer.UPPER_BOUND)) }
    var currentIncludeUndefined by remember(includeUndefined) { mutableStateOf(includeUndefined) }
    var currentIgnoreRange by remember(ignoreRange) { mutableStateOf(ignoreRange) }

    val initialRangeType = remember(ignoreRange, min, max) {
        when {
            ignoreRange -> FilterRangeType.NONE
            min == max -> FilterRangeType.SINGLE
            else -> FilterRangeType.RANGE
        }
    }
    var currentRangeType by remember { mutableStateOf(initialRangeType) }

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
                    val isRangeIgnored = currentRangeType == FilterRangeType.NONE
                    val isIncludeUndefined = if (isRangeIgnored) true else currentIncludeUndefined
                    onSetFilter(currentMin.roundRating(), currentMax.roundRating(), isIncludeUndefined, isRangeIgnored)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        MyRatingFilterDialogContent(
            min = currentMin,
            max = currentMax,
            includeUndefined = currentIncludeUndefined,
            rangeType = currentRangeType,
            onMinChange = { currentMin = it },
            onMaxChange = { currentMax = it },
            onIncludeUndefinedChange = { currentIncludeUndefined = it },
            onRangeTypeChange = { newType ->
                currentRangeType = newType
                when (newType) {
                    FilterRangeType.NONE -> {
                        currentIgnoreRange = true
                        currentIncludeUndefined = true
                    }
                    FilterRangeType.SINGLE -> {
                        currentIgnoreRange = false
                        currentMax = currentMin
                    }
                    FilterRangeType.RANGE -> {
                        currentIgnoreRange = false
                    }
                }
            }
        )
    }
}

@Composable
private fun MyRatingFilterDialogContent(
    min: Double,
    max: Double,
    includeUndefined: Boolean,
    rangeType: FilterRangeType,
    onMinChange: (Double) -> Unit,
    onMaxChange: (Double) -> Unit,
    onIncludeUndefinedChange: (Boolean) -> Unit,
    onRangeTypeChange: (FilterRangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rangeType != FilterRangeType.NONE) {
            val locale = LocalLocale.current.platformLocale
            val displayRatingText = if ((rangeType == FilterRangeType.SINGLE) || (min == max)) {
                String.format(locale, "%.1f", min)
            } else {
                String.format(locale, "%.1f - %.1f", min, max)
            }

            Text(
                text = displayRatingText,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }

        RangeTypeSelector(
            selectedType = rangeType,
            onTypeSelected = onRangeTypeChange,
        )

        if (rangeType != FilterRangeType.NONE) {
            val sliderRange = RatingFilterer.LOWER_BOUND.toFloat()..RatingFilterer.UPPER_BOUND.toFloat()

            if (rangeType == FilterRangeType.RANGE) {
                RangeSlider(
                    value = min.toFloat()..max.toFloat(),
                    onValueChange = { range ->
                        onMinChange(range.start.toDouble().roundRating())
                        onMaxChange(range.endInclusive.toDouble().roundRating())
                    },
                    valueRange = sliderRange,
                    modifier = Modifier.fillMaxWidth()
                )

                RangeStepperButtons(
                    min = min,
                    max = max,
                    lowerBound = RatingFilterer.LOWER_BOUND,
                    upperBound = RatingFilterer.UPPER_BOUND,
                    step = 0.1,
                    onMinChange = onMinChange,
                    onMaxChange = onMaxChange,
                    roundValue = { it.roundRating() }
                )
            } else {
                Slider(
                    value = min.toFloat(),
                    onValueChange = { value ->
                        val newMin = value.toDouble().roundRating()
                        onMinChange(newMin)
                        onMaxChange(newMin)
                    },
                    valueRange = sliderRange,
                    modifier = Modifier.fillMaxWidth(),
                )

                SingleStepperButtons(
                    value = min,
                    lowerBound = RatingFilterer.LOWER_BOUND,
                    upperBound = RatingFilterer.UPPER_BOUND,
                    step = 0.1,
                    onValueChange = {
                        onMinChange(it)
                        onMaxChange(it)
                    },
                    roundValue = { it.roundRating() }
                )
            }
        }

        FilterCheckboxRow(
            text = stringResource(R.string.unrated),
            checked = if (rangeType == FilterRangeType.NONE) true else includeUndefined,
            enabled = rangeType != FilterRangeType.NONE,
            onCheckedChange = onIncludeUndefinedChange
        )
    }
}

private fun Double.roundRating() = (this * 10).roundToInt() / 10.0

@Preview(showBackground = true, name = "Rating Dialog Content - Range")
@Composable
private fun MyRatingFilterDialogContentRangePreview() {
    BggAppTheme {
        MyRatingFilterDialogContent(
            min = 1.0,
            max = 10.0,
            includeUndefined = false,
            rangeType = FilterRangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Rating Dialog Content - Single")
@Composable
private fun MyRatingFilterDialogContentSinglePreview() {
    BggAppTheme {
        MyRatingFilterDialogContent(
            min = 7.5,
            max = 7.5,
            includeUndefined = true,
            rangeType = FilterRangeType.SINGLE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(name = "Rating Dialog Preview")
@Composable
private fun RatingFilterDialogPreview() {
    BggAppTheme {
        RatingFilterDialog(
            "Title",
            min = 3.0,
            max = 9.0,
        ) {}
    }
}
