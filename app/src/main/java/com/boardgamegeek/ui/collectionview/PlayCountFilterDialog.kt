package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
        if (min == max) PlayCountRangeType.SINGLE else PlayCountRangeType.RANGE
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
                if (newType == PlayCountRangeType.SINGLE) {
                    currentMax = currentMin
                }
            }
        )
    }
}

private enum class PlayCountRangeType {
    RANGE, SINGLE
}

@Composable
private fun PlayCountFilterDialogContent(
    min: Int,
    max: Int,
    rangeType: PlayCountRangeType,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    onRangeTypeChange: (PlayCountRangeType) -> Unit,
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
                    selected = (rangeType == PlayCountRangeType.RANGE),
                    onClick = { onRangeTypeChange(PlayCountRangeType.RANGE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == PlayCountRangeType.RANGE),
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
                    selected = (rangeType == PlayCountRangeType.SINGLE),
                    onClick = { onRangeTypeChange(PlayCountRangeType.SINGLE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (rangeType == PlayCountRangeType.SINGLE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.single_value),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        val sliderRange = PlayCountFilterer.LOWER_BOUND.toFloat()..PlayCountFilterer.UPPER_BOUND.toFloat()

        if (rangeType == PlayCountRangeType.RANGE) {
            RangeSlider(
                value = min.toFloat()..max.toFloat(),
                onValueChange = { range ->
                    onMinChange(range.start.roundToInt())
                    onMaxChange(range.endInclusive.roundToInt())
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
                        val newMin = (min - 1).coerceIn(PlayCountFilterer.LOWER_BOUND, max)
                        onMinChange(newMin)
                    },
                    enabled = min > PlayCountFilterer.LOWER_BOUND
                ) {
                    Icon(
                        painter = painterResource(R.drawable.remove_circle_24px),
                        contentDescription = null,
                        tint = if (min > PlayCountFilterer.LOWER_BOUND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }

                IconButton(
                    onClick = {
                        val newMin = (min + 1).coerceIn(PlayCountFilterer.LOWER_BOUND, PlayCountFilterer.UPPER_BOUND)
                        val newMax = maxOf(newMin, max)
                        onMinChange(newMin)
                        onMaxChange(newMax)
                    },
                    enabled = min < PlayCountFilterer.UPPER_BOUND
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add_circle_24px),
                        contentDescription = null,
                        tint = if (min < PlayCountFilterer.UPPER_BOUND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                IconButton(
                    onClick = {
                        val newMax = (max - 1).coerceIn(PlayCountFilterer.LOWER_BOUND, PlayCountFilterer.UPPER_BOUND)
                        val newMin = minOf(min, newMax)
                        onMinChange(newMin)
                        onMaxChange(newMax)
                    },
                    enabled = max > PlayCountFilterer.LOWER_BOUND
                ) {
                    Icon(
                        painter = painterResource(R.drawable.remove_circle_24px),
                        contentDescription = null,
                        tint = if (max > PlayCountFilterer.LOWER_BOUND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }

                IconButton(
                    onClick = {
                        val newMax = (max + 1).coerceIn(min, PlayCountFilterer.UPPER_BOUND)
                        onMaxChange(newMax)
                    },
                    enabled = max < PlayCountFilterer.UPPER_BOUND
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add_circle_24px),
                        contentDescription = null,
                        tint = if (max < PlayCountFilterer.UPPER_BOUND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        val newMin = (min - 1).coerceIn(PlayCountFilterer.LOWER_BOUND, PlayCountFilterer.UPPER_BOUND)
                        onMinChange(newMin)
                        onMaxChange(newMin)
                    },
                    enabled = min > PlayCountFilterer.LOWER_BOUND
                ) {
                    Icon(
                        painter = painterResource(R.drawable.remove_circle_24px),
                        contentDescription = null,
                        tint = if (min > PlayCountFilterer.LOWER_BOUND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }

                IconButton(
                    onClick = {
                        val newMin = (min + 1).coerceIn(PlayCountFilterer.LOWER_BOUND, PlayCountFilterer.UPPER_BOUND)
                        onMinChange(newMin)
                        onMaxChange(newMin)
                    },
                    enabled = min < PlayCountFilterer.UPPER_BOUND
                ) {
                    Icon(
                        painter = painterResource(R.drawable.remove_circle_24px),
                        contentDescription = null,
                        tint = if (min < PlayCountFilterer.UPPER_BOUND) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        }
                    )
                }
            }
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
            rangeType = PlayCountRangeType.RANGE,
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
            rangeType = PlayCountRangeType.SINGLE,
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
