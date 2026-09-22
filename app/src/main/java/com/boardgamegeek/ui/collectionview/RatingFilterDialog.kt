package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
            ignoreRange -> RangeType.NONE
            min == max -> RangeType.SINGLE
            else -> RangeType.RANGE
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
                    val isRangeIgnored = currentRangeType == RangeType.NONE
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
                    RangeType.NONE -> {
                        currentIgnoreRange = true
                        currentIncludeUndefined = true
                    }
                    RangeType.SINGLE -> {
                        currentIgnoreRange = false
                        currentMax = currentMin
                    }
                    RangeType.RANGE -> {
                        currentIgnoreRange = false
                    }
                }
            }
        )
    }
}

private enum class RangeType {
    RANGE, SINGLE, NONE
}

@Composable
private fun MyRatingFilterDialogContent(
    min: Double,
    max: Double,
    includeUndefined: Boolean,
    rangeType: RangeType,
    onMinChange: (Double) -> Unit,
    onMaxChange: (Double) -> Unit,
    onIncludeUndefinedChange: (Boolean) -> Unit,
    onRangeTypeChange: (RangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rangeType != RangeType.NONE) {
            val locale = LocalLocale.current.platformLocale
            val displayRatingText = if ((rangeType == RangeType.SINGLE) || (min == max)) {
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectable(
                    selected = (rangeType == RangeType.RANGE),
                    onClick = { onRangeTypeChange(RangeType.RANGE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == RangeType.RANGE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.range),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectable(
                    selected = (rangeType == RangeType.SINGLE),
                    onClick = { onRangeTypeChange(RangeType.SINGLE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == RangeType.SINGLE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.single_value),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectable(
                    selected = (rangeType == RangeType.NONE),
                    onClick = { onRangeTypeChange(RangeType.NONE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == RangeType.NONE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.none),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        if (rangeType != RangeType.NONE) {
            val sliderRange = RatingFilterer.LOWER_BOUND.toFloat()..RatingFilterer.UPPER_BOUND.toFloat()

            if (rangeType == RangeType.RANGE) {
                RangeSlider(
                    value = min.toFloat()..max.toFloat(),
                    onValueChange = { range ->
                        onMinChange(range.start.toDouble().roundRating())
                        onMaxChange(range.endInclusive.toDouble().roundRating())
                    },
                    valueRange = sliderRange,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newMin = (min - 0.1).roundRating().coerceIn(RatingFilterer.LOWER_BOUND, max)
                            onMinChange(newMin)
                        },
                        enabled = min > RatingFilterer.LOWER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove_circle_24px),
                            contentDescription = null,
                            tint = if (min > RatingFilterer.LOWER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    IconButton(
                        onClick = {
                            val newMin = (min + 0.1).roundRating().coerceIn(RatingFilterer.LOWER_BOUND, RatingFilterer.UPPER_BOUND)
                            val newMax = maxOf(newMin, max)
                            onMinChange(newMin)
                            onMaxChange(newMax)
                        },
                        enabled = min < RatingFilterer.UPPER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_circle_24px),
                            contentDescription = null,
                            tint = if (min < RatingFilterer.UPPER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = {
                            val newMax = (max - 0.1).roundRating().coerceIn(RatingFilterer.LOWER_BOUND, RatingFilterer.UPPER_BOUND)
                            val newMin = minOf(min, newMax)
                            onMinChange(newMin)
                            onMaxChange(newMax)
                        },
                        enabled = max > RatingFilterer.LOWER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove_circle_24px),
                            contentDescription = null,
                            tint = if (max > RatingFilterer.LOWER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    IconButton(
                        onClick = {
                            val newMax = (max + 0.1).roundRating()
                            val clampedMax = newMax.coerceIn(min, RatingFilterer.UPPER_BOUND)
                            onMaxChange(clampedMax)
                        },
                        enabled = max < RatingFilterer.UPPER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_circle_24px),
                            contentDescription = null,
                            tint = if (max < RatingFilterer.UPPER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }
                }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newMin = (min - 0.1).roundRating().coerceIn(RatingFilterer.LOWER_BOUND, RatingFilterer.UPPER_BOUND)
                            onMinChange(newMin)
                            onMaxChange(newMin)
                        },
                        enabled = min > RatingFilterer.LOWER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove_circle_24px),
                            contentDescription = null,
                            tint = if (min > RatingFilterer.LOWER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    IconButton(
                        onClick = {
                            val newMin = (min + 0.1).roundRating().coerceIn(RatingFilterer.LOWER_BOUND, RatingFilterer.UPPER_BOUND)
                            onMinChange(newMin)
                            onMaxChange(newMin)
                        },
                        enabled = min < RatingFilterer.UPPER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_circle_24px),
                            contentDescription = null,
                            tint = if (min < RatingFilterer.UPPER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .padding(top = 8.dp)
                .toggleable(
                    value = if (rangeType == RangeType.NONE) true else includeUndefined,
                    enabled = rangeType != RangeType.NONE,
                    onValueChange = onIncludeUndefinedChange,
                    role = Role.Checkbox
                )
                .padding(horizontal = 8.dp)
        ) {
            Checkbox(
                checked = if (rangeType == RangeType.NONE) true else includeUndefined,
                onCheckedChange = null,
                enabled = rangeType != RangeType.NONE,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(text = stringResource(R.string.unrated))
        }
    }
}

@Preview(showBackground = true, name = "Rating Dialog Content - Range")
@Composable
private fun MyRatingFilterDialogContentRangePreview() {
    BggAppTheme {
        MyRatingFilterDialogContent(
            min = 1.0,
            max = 10.0,
            includeUndefined = false,
            rangeType = RangeType.RANGE,
            onMinChange = {},
            onMaxChange = {},
            onIncludeUndefinedChange = {},
            onRangeTypeChange = {}
        )
    }
}

private fun Double.roundRating() = (this * 10).roundToInt() / 10.0

@Preview(showBackground = true, name = "Rating Dialog Content - Single")
@Composable
private fun MyRatingFilterDialogContentSinglePreview() {
    BggAppTheme {
        MyRatingFilterDialogContent(
            min = 7.5,
            max = 7.5,
            includeUndefined = true,
            rangeType = RangeType.SINGLE,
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
