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
            ignoreRange -> AverageWeightRangeType.NONE
            min == max -> AverageWeightRangeType.SINGLE
            else -> AverageWeightRangeType.RANGE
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
                    val isRangeIgnored = currentRangeType == AverageWeightRangeType.NONE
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
                    AverageWeightRangeType.NONE -> {
                        currentIgnoreRange = true
                        currentIncludeUndefined = true
                    }
                    AverageWeightRangeType.SINGLE -> {
                        currentIgnoreRange = false
                        currentMax = currentMin
                    }
                    AverageWeightRangeType.RANGE -> {
                        currentIgnoreRange = false
                    }
                }
            }
        )
    }
}

private enum class AverageWeightRangeType {
    RANGE, SINGLE, NONE
}

@Composable
private fun AverageWeightFilterDialogContent(
    min: Double,
    max: Double,
    includeUndefined: Boolean,
    rangeType: AverageWeightRangeType,
    onMinChange: (Double) -> Unit,
    onMaxChange: (Double) -> Unit,
    onIncludeUndefinedChange: (Boolean) -> Unit,
    onRangeTypeChange: (AverageWeightRangeType) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rangeType != AverageWeightRangeType.NONE) {
            val locale = LocalLocale.current.platformLocale
            val displayWeightText = if ((rangeType == AverageWeightRangeType.SINGLE) || (min == max)) {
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
                    selected = (rangeType == AverageWeightRangeType.RANGE),
                    onClick = { onRangeTypeChange(AverageWeightRangeType.RANGE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == AverageWeightRangeType.RANGE),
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
                    selected = (rangeType == AverageWeightRangeType.SINGLE),
                    onClick = { onRangeTypeChange(AverageWeightRangeType.SINGLE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == AverageWeightRangeType.SINGLE),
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
                    selected = (rangeType == AverageWeightRangeType.NONE),
                    onClick = { onRangeTypeChange(AverageWeightRangeType.NONE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == AverageWeightRangeType.NONE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.none),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        if (rangeType != AverageWeightRangeType.NONE) {
            val sliderRange = AverageWeightFilterer.LOWER_BOUND.toFloat()..AverageWeightFilterer.UPPER_BOUND.toFloat()

            if (rangeType == AverageWeightRangeType.RANGE) {
                RangeSlider(
                    value = min.toFloat()..max.toFloat(),
                    onValueChange = { range ->
                        onMinChange(range.start.toDouble().roundWeight())
                        onMaxChange(range.endInclusive.toDouble().roundWeight())
                    },
                    valueRange = sliderRange,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newMin = (min - 0.1).roundWeight().coerceIn(AverageWeightFilterer.LOWER_BOUND, max)
                            onMinChange(newMin)
                        },
                        enabled = min > AverageWeightFilterer.LOWER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove_circle_24px),
                            contentDescription = null,
                            tint = if (min > AverageWeightFilterer.LOWER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    IconButton(
                        onClick = {
                            val newMin = (min + 0.1).roundWeight().coerceIn(AverageWeightFilterer.LOWER_BOUND, AverageWeightFilterer.UPPER_BOUND)
                            val newMax = maxOf(newMin, max)
                            onMinChange(newMin)
                            onMaxChange(newMax)
                        },
                        enabled = min < AverageWeightFilterer.UPPER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_circle_24px),
                            contentDescription = null,
                            tint = if (min < AverageWeightFilterer.UPPER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = {
                            val newMax = (max - 0.1).roundWeight().coerceIn(AverageWeightFilterer.LOWER_BOUND, AverageWeightFilterer.UPPER_BOUND)
                            val newMin = minOf(min, newMax)
                            onMinChange(newMin)
                            onMaxChange(newMax)
                        },
                        enabled = max > AverageWeightFilterer.LOWER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove_circle_24px),
                            contentDescription = null,
                            tint = if (max > AverageWeightFilterer.LOWER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    IconButton(
                        onClick = {
                            val newMax = (max + 0.1).roundWeight()
                            val clampedMax = newMax.coerceIn(min, AverageWeightFilterer.UPPER_BOUND)
                            onMaxChange(clampedMax)
                        },
                        enabled = max < AverageWeightFilterer.UPPER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_circle_24px),
                            contentDescription = null,
                            tint = if (max < AverageWeightFilterer.UPPER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }
                }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val newMin = (min - 0.1).roundWeight().coerceIn(AverageWeightFilterer.LOWER_BOUND, AverageWeightFilterer.UPPER_BOUND)
                            onMinChange(newMin)
                            onMaxChange(newMin)
                        },
                        enabled = min > AverageWeightFilterer.LOWER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.remove_circle_24px),
                            contentDescription = null,
                            tint = if (min > AverageWeightFilterer.LOWER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
                                alpha = 0.38f
                            )
                        )
                    }

                    IconButton(
                        onClick = {
                            val newMin = (min + 0.1).roundWeight().coerceIn(AverageWeightFilterer.LOWER_BOUND, AverageWeightFilterer.UPPER_BOUND)
                            onMinChange(newMin)
                            onMaxChange(newMin)
                        },
                        enabled = min < AverageWeightFilterer.UPPER_BOUND
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.add_circle_24px),
                            contentDescription = null,
                            tint = if (min < AverageWeightFilterer.UPPER_BOUND) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(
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
                    value = if (rangeType == AverageWeightRangeType.NONE) true else includeUndefined,
                    enabled = rangeType != AverageWeightRangeType.NONE,
                    onValueChange = onIncludeUndefinedChange,
                    role = Role.Checkbox
                )
                .padding(horizontal = 8.dp)
        ) {
            Checkbox(
                checked = if (rangeType == AverageWeightRangeType.NONE) true else includeUndefined,
                onCheckedChange = null,
                enabled = rangeType != AverageWeightRangeType.NONE,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(text = stringResource(R.string.include_missing_values))
        }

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
            rangeType = AverageWeightRangeType.RANGE,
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
            rangeType = AverageWeightRangeType.SINGLE,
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
