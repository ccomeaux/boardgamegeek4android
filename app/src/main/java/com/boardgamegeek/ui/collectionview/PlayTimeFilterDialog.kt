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
import com.boardgamegeek.filterer.PlayTimeFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun PlayTimeFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    min: Int = PlayTimeFilterer.LOWER_BOUND,
    max: Int = PlayTimeFilterer.UPPER_BOUND,
    includeUndefined: Boolean = false,
    onSetFilter: (min: Int, max: Int, includeUndefined: Boolean) -> Unit = { _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentMin by remember(min) {
        mutableIntStateOf(min.coerceIn(PlayTimeFilterer.LOWER_BOUND, PlayTimeFilterer.UPPER_BOUND))
    }
    var currentMax by remember(max) {
        mutableIntStateOf(max.coerceIn(PlayTimeFilterer.LOWER_BOUND, PlayTimeFilterer.UPPER_BOUND))
    }
    var currentIncludeUndefined by remember(includeUndefined) { mutableStateOf(includeUndefined) }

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
                    onSetFilter(currentMin, currentMax, currentIncludeUndefined)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        PlayTimeFilterDialogContent(
            min = currentMin,
            max = currentMax,
            includeUndefined = currentIncludeUndefined,
            onMinChange = { currentMin = it },
            onMaxChange = { currentMax = it },
            onIncludeUndefinedChange = { currentIncludeUndefined = it }
        )
    }
}

@Composable
private fun PlayTimeFilterDialogContent(
    min: Int,
    max: Int,
    includeUndefined: Boolean,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onIncludeUndefinedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val defaultText = stringResource(R.string.all)
    val displayText = remember(min, max, context, defaultText) {
        PlayTimeFilterer(context).apply {
            this.min = min
            this.max = max
        }.describeRange(" - ").ifEmpty { defaultText }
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

        val sliderRange = PlayTimeFilterer.LOWER_BOUND.toFloat()..PlayTimeFilterer.UPPER_BOUND.toFloat()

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
            lowerBound = PlayTimeFilterer.LOWER_BOUND,
            upperBound = PlayTimeFilterer.UPPER_BOUND,
            onMinChange = onMinChange,
            onMaxChange = onMaxChange
        )

        FilterCheckboxRow(
            text = stringResource(R.string.include_missing_values),
            checked = includeUndefined,
            onCheckedChange = onIncludeUndefinedChange
        )

        Text(
            text = AnnotatedString.fromHtml(stringResource(R.string.filter_description_include_missing_play_time)),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Preview(showBackground = true, name = "Play Time Dialog Content")
@Composable
private fun PlayTimeFilterDialogContentPreview() {
    BggAppTheme {
        PlayTimeFilterDialogContent(
            min = 30,
            max = 120,
            includeUndefined = true,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {}
        )
    }
}

@Preview(name = "Play Time Dialog Preview")
@Composable
private fun PlayTimeFilterDialogPreview() {
    BggAppTheme {
        PlayTimeFilterDialog(
            title = "Play Time",
            min = 15,
            max = 60
        )
    }
}
