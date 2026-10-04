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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.SuggestedAgeFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun SuggestedAgeFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Int = SuggestedAgeFilterer.LOWER_BOUND,
    max: Int = SuggestedAgeFilterer.UPPER_BOUND,
    includeUndefined: Boolean = false,
    ignoreRange: Boolean = false,
    onSetFilter: (min: Int, max: Int, includeUndefined: Boolean, ignoreRange: Boolean) -> Unit = { _, _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) {
        mutableIntStateOf(min.coerceIn(SuggestedAgeFilterer.LOWER_BOUND, SuggestedAgeFilterer.UPPER_BOUND))
    }
    var currentMax by remember(max) {
        mutableIntStateOf(max.coerceIn(SuggestedAgeFilterer.LOWER_BOUND, SuggestedAgeFilterer.UPPER_BOUND))
    }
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
                    onSetFilter(currentMin, currentMax, isIncludeUndefined, isRangeIgnored)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        SuggestedAgeFilterDialogContent(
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
private fun SuggestedAgeFilterDialogContent(
    min: Int,
    max: Int,
    includeUndefined: Boolean,
    rangeType: FilterRangeType,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onIncludeUndefinedChange: (Boolean) -> Unit,
    onRangeTypeChange: (FilterRangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rangeType != FilterRangeType.NONE) {
            val context = LocalContext.current
            val defaultText = stringResource(R.string.all)
            val displayAgeText = remember(min, max, rangeType, context, defaultText) {
                SuggestedAgeFilterer(context).apply {
                    this.min = min
                    this.max = max
                }.describeRange(rangeSeparator = " - ").ifEmpty { defaultText }
            }

            Text(
                text = displayAgeText,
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
            val sliderRange = SuggestedAgeFilterer.LOWER_BOUND.toFloat()..SuggestedAgeFilterer.UPPER_BOUND.toFloat()
            val totalSteps = SuggestedAgeFilterer.UPPER_BOUND - SuggestedAgeFilterer.LOWER_BOUND - 1

            if (rangeType == FilterRangeType.RANGE) {
                RangeSlider(
                    value = min.toFloat()..max.toFloat(),
                    onValueChange = { range ->
                        onMinChange(range.start.roundToInt())
                        onMaxChange(range.endInclusive.roundToInt())
                    },
                    valueRange = sliderRange,
                    steps = totalSteps,
                    modifier = Modifier.fillMaxWidth()
                )

                RangeStepperButtons(
                    min = min,
                    max = max,
                    lowerBound = SuggestedAgeFilterer.LOWER_BOUND,
                    upperBound = SuggestedAgeFilterer.UPPER_BOUND,
                    onMinChange = onMinChange,
                    onMaxChange = onMaxChange
                )
            } else {
                Slider(
                    value = min.toFloat(),
                    onValueChange = { value ->
                        val newMin = value.roundToInt()
                        onMinChange(newMin)
                        onMaxChange(newMin)
                    },
                    valueRange = sliderRange,
                    steps = totalSteps,
                    modifier = Modifier.fillMaxWidth(),
                )

                SingleStepperButtons(
                    value = min,
                    lowerBound = SuggestedAgeFilterer.LOWER_BOUND,
                    upperBound = SuggestedAgeFilterer.UPPER_BOUND,
                    onValueChange = {
                        onMinChange(it)
                        onMaxChange(it)
                    }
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
            text = AnnotatedString.fromHtml(stringResource(R.string.filter_description_include_missing_suggested_age)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Preview(showBackground = true, name = "Suggested Age Dialog Content - Range")
@Composable
private fun SuggestedAgeFilterDialogContentRangePreview() {
    BggAppTheme {
        SuggestedAgeFilterDialogContent(
            min = 8,
            max = 14,
            includeUndefined = false,
            rangeType = FilterRangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Suggested Age Dialog Content - Single")
@Composable
private fun SuggestedAgeFilterDialogContentSinglePreview() {
    BggAppTheme {
        SuggestedAgeFilterDialogContent(
            min = 10,
            max = 10,
            includeUndefined = true,
            rangeType = FilterRangeType.SINGLE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(name = "Suggested Age Dialog Preview")
@Composable
private fun SuggestedAgeFilterDialogPreview() {
    BggAppTheme {
        SuggestedAgeFilterDialog(
            title = "Suggested Age",
            min = 10,
            max = 16,
        )
    }
}
