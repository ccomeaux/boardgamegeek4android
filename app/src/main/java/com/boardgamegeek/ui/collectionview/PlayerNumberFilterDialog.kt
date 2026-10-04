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
import com.boardgamegeek.filterer.PlayerNumberFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun PlayerNumberFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Int = 4,
    max: Int = 4,
    isExact: Boolean = false,
    onSetFilter: (min: Int, max: Int, isExact: Boolean) -> Unit = { _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) {
        mutableIntStateOf(min.coerceIn(PlayerNumberFilterer.LOWER_BOUND, PlayerNumberFilterer.UPPER_BOUND))
    }
    var currentMax by remember(max) {
        mutableIntStateOf(max.coerceIn(PlayerNumberFilterer.LOWER_BOUND, PlayerNumberFilterer.UPPER_BOUND))
    }
    var currentIsExact by remember(isExact) { mutableStateOf(isExact) }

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
                    onSetFilter(currentMin, currentMax, currentIsExact)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        PlayerNumberFilterDialogContent(
            min = currentMin,
            max = currentMax,
            isExact = currentIsExact,
            rangeType = currentRangeType,
            onMinChange = { currentMin = it },
            onMaxChange = { currentMax = it },
            onIsExactChange = { currentIsExact = it },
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
private fun PlayerNumberFilterDialogContent(
    min: Int,
    max: Int,
    isExact: Boolean,
    rangeType: FilterRangeType,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onIsExactChange: (Boolean) -> Unit,
    onRangeTypeChange: (FilterRangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val displayText = remember(min, max, context) {
        PlayerNumberFilterer(context).apply {
            this.min = min
            this.max = max
        }.describeRange(" - ")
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

        val sliderRange = PlayerNumberFilterer.LOWER_BOUND.toFloat()..PlayerNumberFilterer.UPPER_BOUND.toFloat()
        val totalSteps = PlayerNumberFilterer.UPPER_BOUND - PlayerNumberFilterer.LOWER_BOUND - 1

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
                lowerBound = PlayerNumberFilterer.LOWER_BOUND,
                upperBound = PlayerNumberFilterer.UPPER_BOUND,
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
                modifier = Modifier.fillMaxWidth()
            )

            SingleStepperButtons(
                value = min,
                lowerBound = PlayerNumberFilterer.LOWER_BOUND,
                upperBound = PlayerNumberFilterer.UPPER_BOUND,
                onValueChange = {
                    onMinChange(it)
                    onMaxChange(it)
                }
            )
        }

        FilterCheckboxRow(
            text = stringResource(R.string.exact),
            checked = isExact,
            onCheckedChange = onIsExactChange
        )

        Text(
            text = AnnotatedString.fromHtml(stringResource(R.string.filter_description_player_number)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Preview(showBackground = true, name = "Player Number Dialog Content - Range")
@Composable
private fun PlayerNumberFilterDialogContentRangePreview() {
    BggAppTheme {
        PlayerNumberFilterDialogContent(
            min = 2,
            max = 5,
            isExact = false,
            rangeType = FilterRangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onIsExactChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Player Number Dialog Content - Single")
@Composable
private fun PlayerNumberFilterDialogContentSinglePreview() {
    BggAppTheme {
        PlayerNumberFilterDialogContent(
            min = 4,
            max = 4,
            isExact = true,
            rangeType = FilterRangeType.SINGLE,
            onMinChange = {},
            onMaxChange = {},
            onIsExactChange = {},
            onRangeTypeChange = {}
        )
    }
}

@Preview(name = "Player Number Dialog Preview")
@Composable
private fun PlayerNumberFilterDialogPreview() {
    BggAppTheme {
        PlayerNumberFilterDialog(
            title = "Number of Players",
            min = 2,
            max = 6
        )
    }
}
