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
import com.boardgamegeek.filterer.PlayCountFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun PlayCountFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Int = PlayCountFilterer.LOWER_BOUND,
    max: Int = PlayCountFilterer.UPPER_BOUND,
    onSetFilter: (min: Int, max: Int) -> Unit = { _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) {
        mutableIntStateOf(min.coerceIn(PlayCountFilterer.LOWER_BOUND, PlayCountFilterer.UPPER_BOUND))
    }
    var currentMax by remember(max) {
        mutableIntStateOf(max.coerceIn(PlayCountFilterer.LOWER_BOUND, PlayCountFilterer.UPPER_BOUND))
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
        PlayCountFilterDialogContent(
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
private fun PlayCountFilterDialogContent(
    min: Int,
    max: Int,
    rangeType: FilterRangeType,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onRangeTypeChange: (FilterRangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val displayRangeText = remember(min, max, context) {
        PlayCountFilterer(context).apply {
            this.min = min
            this.max = max
        }.describeRange(" - ")
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = displayRangeText,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )

        RangeTypeSelector(
            selectedType = rangeType,
            onTypeSelected = onRangeTypeChange,
            supportsNone = false,
        )

        val sliderRange = PlayCountFilterer.LOWER_BOUND.toFloat()..PlayCountFilterer.UPPER_BOUND.toFloat()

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
                lowerBound = PlayCountFilterer.LOWER_BOUND,
                upperBound = PlayCountFilterer.UPPER_BOUND,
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
                lowerBound = PlayCountFilterer.LOWER_BOUND,
                upperBound = PlayCountFilterer.UPPER_BOUND,
                onValueChange = {
                    onMinChange(it)
                    onMaxChange(it)
                }
            )
        }
    }
}

@Preview(showBackground = true, name = "Play Count Dialog Content - Range")
@Composable
private fun PlayCountFilterDialogContentRangePreview() {
    BggAppTheme {
        PlayCountFilterDialogContent(
            min = 1,
            max = 10,
            rangeType = FilterRangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Play Count Dialog Content - Single")
@Composable
private fun PlayCountFilterDialogContentSinglePreview() {
    BggAppTheme {
        PlayCountFilterDialogContent(
            min = 5,
            max = 5,
            rangeType = FilterRangeType.SINGLE,
            onMinChange = {},
            onMaxChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(name = "Play Count Dialog Preview")
@Composable
private fun PlayCountFilterDialogPreview() {
    BggAppTheme {
        PlayCountFilterDialog(
            title = "Play Count",
            min = 3,
            max = 15
        )
    }
}
