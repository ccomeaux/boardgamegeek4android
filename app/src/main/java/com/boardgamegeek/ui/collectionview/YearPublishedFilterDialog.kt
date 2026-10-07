package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.YearPublishedFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun YearPublishedFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Int = YearPublishedFilterer.LOWER_BOUND,
    max: Int = YearPublishedFilterer.upperBound,
    onSetFilter: (min: Int, max: Int) -> Unit = { _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) {
        mutableIntStateOf(min.coerceIn(YearPublishedFilterer.LOWER_BOUND, YearPublishedFilterer.upperBound))
    }
    var currentMax by remember(max) {
        mutableIntStateOf(max.coerceIn(YearPublishedFilterer.LOWER_BOUND, YearPublishedFilterer.upperBound))
    }

    val initialRangeType = remember(min, max) {
        if (min == max) FilterRangeType.SINGLE else FilterRangeType.RANGE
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
                    onSetFilter(currentMin, currentMax)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        YearPublishedFilterDialogContent(
            min = currentMin,
            max = currentMax,
            rangeType = currentRangeType,
            onMinChange = { currentMin = it },
            onMaxChange = { currentMax = it },
            onRangeTypeChange = { newType ->
                currentRangeType = newType
                if (newType == FilterRangeType.SINGLE) {
                    currentMax = currentMin
                }
            }
        )
    }
}

@Composable
private fun YearPublishedFilterDialogContent(
    min: Int,
    max: Int,
    rangeType: FilterRangeType,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onRangeTypeChange: (FilterRangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val defaultText = stringResource(R.string.all)
    val displayText = remember(min, max, resources, defaultText) {
        YearPublishedFilterer().apply {
            this.min = min
            this.max = max
        }.chipText(resources).ifBlank { defaultText }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = displayText,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        RangeTypeSelector(
            selectedType = rangeType,
            onTypeSelected = onRangeTypeChange,
            supportsNone = false
        )

        val sliderRange = YearPublishedFilterer.LOWER_BOUND.toFloat()..YearPublishedFilterer.upperBound.toFloat()

        if (rangeType == FilterRangeType.RANGE) {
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
                lowerBound = YearPublishedFilterer.LOWER_BOUND,
                upperBound = YearPublishedFilterer.upperBound,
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
                modifier = Modifier.fillMaxWidth()
            )

            SingleStepperButtons(
                value = min,
                lowerBound = YearPublishedFilterer.LOWER_BOUND,
                upperBound = YearPublishedFilterer.upperBound,
                onValueChange = {
                    onMinChange(it)
                    onMaxChange(it)
                }
            )
        }
    }
}

@Preview(showBackground = true, name = "Year Published Dialog Content - Range")
@Composable
private fun YearPublishedFilterDialogContentRangePreview() {
    BggAppTheme {
        YearPublishedFilterDialogContent(
            min = 2000,
            max = 2020,
            rangeType = FilterRangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Year Published Dialog Content - Single")
@Composable
private fun YearPublishedFilterDialogContentSinglePreview() {
    BggAppTheme {
        YearPublishedFilterDialogContent(
            min = 2015,
            max = 2015,
            rangeType = FilterRangeType.SINGLE,
            onMinChange = {},
            onMaxChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(name = "Year Published Dialog Preview")
@Composable
private fun YearPublishedFilterDialogPreview() {
    BggAppTheme {
        YearPublishedFilterDialog(
            title = "Year Published",
            min = 1995,
            max = 2020
        )
    }
}
