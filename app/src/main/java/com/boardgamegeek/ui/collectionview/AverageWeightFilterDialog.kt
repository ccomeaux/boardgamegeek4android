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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.AverageWeightFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun AverageWeightFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Double = AverageWeightFilterer.LOWER_BOUND,
    max: Double = AverageWeightFilterer.UPPER_BOUND,
    includeUndefined: Boolean = false,
    ignoreRange: Boolean = false,
    onSetFilter: (min: Double, max: Double, includeUndefined: Boolean, ignoreRange: Boolean) -> Unit = { _, _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) { mutableDoubleStateOf(min.coerceIn(AverageWeightFilterer.LOWER_BOUND, AverageWeightFilterer.UPPER_BOUND)) }
    var currentMax by remember(max) { mutableDoubleStateOf(max.coerceIn(AverageWeightFilterer.LOWER_BOUND, AverageWeightFilterer.UPPER_BOUND)) }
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
                    onSetFilter(currentMin.roundWeight(), currentMax.roundWeight(), isIncludeUndefined, isRangeIgnored)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        AverageWeightFilterDialogContent(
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
private fun AverageWeightFilterDialogContent(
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
            val displayWeightText = if ((rangeType == FilterRangeType.SINGLE) || (min == max)) {
                String.format(locale, "%.1f", min)
            } else {
                String.format(locale, "%.1f - %.1f", min, max)
            }

            Text(
                text = displayWeightText,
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
            val sliderRange = AverageWeightFilterer.LOWER_BOUND.toFloat()..AverageWeightFilterer.UPPER_BOUND.toFloat()

            if (rangeType == FilterRangeType.RANGE) {
                RangeSlider(
                    value = min.toFloat()..max.toFloat(),
                    onValueChange = { range ->
                        onMinChange(range.start.toDouble().roundWeight())
                        onMaxChange(range.endInclusive.toDouble().roundWeight())
                    },
                    valueRange = sliderRange,
                    modifier = Modifier.fillMaxWidth()
                )

                RangeStepperButtons(
                    min = min,
                    max = max,
                    lowerBound = AverageWeightFilterer.LOWER_BOUND,
                    upperBound = AverageWeightFilterer.UPPER_BOUND,
                    step = 0.1,
                    onMinChange = onMinChange,
                    onMaxChange = onMaxChange,
                    roundValue = { it.roundWeight() }
                )
            } else {
                Slider(
                    value = min.toFloat(),
                    onValueChange = { value ->
                        val newMin = value.toDouble().roundWeight()
                        onMinChange(newMin)
                        onMaxChange(newMin)
                    },
                    valueRange = sliderRange,
                    modifier = Modifier.fillMaxWidth(),
                )

                SingleStepperButtons(
                    value = min,
                    lowerBound = AverageWeightFilterer.LOWER_BOUND,
                    upperBound = AverageWeightFilterer.UPPER_BOUND,
                    step = 0.1,
                    onValueChange = {
                        onMinChange(it)
                        onMaxChange(it)
                    },
                    roundValue = { it.roundWeight() }
                )
            }
        }

        FilterCheckboxRow(
            text = stringResource(R.string.include_missing_values),
            checked = if (rangeType == FilterRangeType.NONE) true else includeUndefined,
            enabled = rangeType != FilterRangeType.NONE,
            onCheckedChange = onIncludeUndefinedChange
        )

        Text(
            text = AnnotatedString.fromHtml(stringResource(R.string.filter_description_include_missing_average_weight)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

private fun Double.roundWeight() = (this * 10).roundToInt() / 10.0

@Preview(showBackground = true, name = "Average Weight Dialog Content - Range")
@Composable
private fun AverageWeightFilterDialogContentRangePreview() {
    BggAppTheme {
        AverageWeightFilterDialogContent(
            min = 1.0,
            max = 5.0,
            includeUndefined = false,
            rangeType = FilterRangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Average Weight Dialog Content - Single")
@Composable
private fun AverageWeightFilterDialogContentSinglePreview() {
    BggAppTheme {
        AverageWeightFilterDialogContent(
            min = 3.5,
            max = 3.5,
            includeUndefined = true,
            rangeType = FilterRangeType.SINGLE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(name = "Average Weight Dialog Preview")
@Composable
private fun AverageWeightFilterDialogPreview() {
    BggAppTheme {
        AverageWeightFilterDialog(
            title = "Average Weight",
            min = 2.0,
            max = 4.0,
        )
    }
}
