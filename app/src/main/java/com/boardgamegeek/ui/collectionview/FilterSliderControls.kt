package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

enum class FilterRangeType {
    RANGE, SINGLE, NONE
}

@Composable
fun RangeTypeSelector(
    selectedType: FilterRangeType,
    onTypeSelected: (FilterRangeType) -> Unit,
    modifier: Modifier = Modifier,
    supportsSingle: Boolean = true,
    supportsNone: Boolean = true,
) {
    if (!supportsSingle && !supportsNone) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.selectable(
                selected = (selectedType == FilterRangeType.RANGE),
                onClick = { onTypeSelected(FilterRangeType.RANGE) },
                role = Role.RadioButton
            )
        ) {
            RadioButton(
                selected = (selectedType == FilterRangeType.RANGE),
                onClick = null
            )
            Text(
                text = stringResource(R.string.range),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        if (supportsSingle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectable(
                    selected = (selectedType == FilterRangeType.SINGLE),
                    onClick = { onTypeSelected(FilterRangeType.SINGLE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (selectedType == FilterRangeType.SINGLE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.single_value),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }

        if (supportsNone) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.selectable(
                    selected = (selectedType == FilterRangeType.NONE),
                    onClick = { onTypeSelected(FilterRangeType.NONE) },
                    role = Role.RadioButton
                )
            ) {
                RadioButton(
                    selected = (selectedType == FilterRangeType.NONE),
                    onClick = null
                )
                Text(
                    text = stringResource(R.string.none),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

@Composable
fun RangeStepperButtons(
    min: Double,
    max: Double,
    lowerBound: Double,
    upperBound: Double,
    step: Double,
    onMinChange: (Double) -> Unit,
    onMaxChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    roundValue: (Double) -> Double = { (it * 10).roundToInt() / 10.0 },
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                val newMin = roundValue(min - step).coerceIn(lowerBound, max)
                onMinChange(newMin)
            },
            enabled = min > lowerBound
        ) {
            Icon(
                painter = painterResource(R.drawable.remove_circle_24px),
                contentDescription = null,
                tint = if (min > lowerBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }

        IconButton(
            onClick = {
                val newMin = roundValue(min + step).coerceIn(lowerBound, upperBound)
                val newMax = maxOf(newMin, max)
                onMinChange(newMin)
                onMaxChange(newMax)
            },
            enabled = min < upperBound
        ) {
            Icon(
                painter = painterResource(R.drawable.add_circle_24px),
                contentDescription = null,
                tint = if (min < upperBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(
            onClick = {
                val newMax = roundValue(max - step).coerceIn(lowerBound, upperBound)
                val newMin = minOf(min, newMax)
                onMinChange(newMin)
                onMaxChange(newMax)
            },
            enabled = max > lowerBound
        ) {
            Icon(
                painter = painterResource(R.drawable.remove_circle_24px),
                contentDescription = null,
                tint = if (max > lowerBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }

        IconButton(
            onClick = {
                val newMax = roundValue(max + step)
                val clampedMax = newMax.coerceIn(min, upperBound)
                onMaxChange(clampedMax)
            },
            enabled = max < upperBound
        ) {
            Icon(
                painter = painterResource(R.drawable.add_circle_24px),
                contentDescription = null,
                tint = if (max < upperBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
    }
}

@Composable
fun RangeStepperButtons(
    min: Int,
    max: Int,
    lowerBound: Int,
    upperBound: Int,
    onMinChange: (Int) -> Unit,
    onMaxChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    RangeStepperButtons(
        min = min.toDouble(),
        max = max.toDouble(),
        lowerBound = lowerBound.toDouble(),
        upperBound = upperBound.toDouble(),
        step = step.toDouble(),
        onMinChange = { onMinChange(it.roundToInt()) },
        onMaxChange = { onMaxChange(it.roundToInt()) },
        modifier = modifier,
        roundValue = { it }
    )
}

@Composable
fun SingleStepperButtons(
    value: Double,
    lowerBound: Double,
    upperBound: Double,
    step: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    roundValue: (Double) -> Double = { (it * 10).roundToInt() / 10.0 },
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = {
                val newValue = roundValue(value - step).coerceIn(lowerBound, upperBound)
                onValueChange(newValue)
            },
            enabled = value > lowerBound
        ) {
            Icon(
                painter = painterResource(R.drawable.remove_circle_24px),
                contentDescription = null,
                tint = if (value > lowerBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }

        IconButton(
            onClick = {
                val newValue = roundValue(value + step).coerceIn(lowerBound, upperBound)
                onValueChange(newValue)
            },
            enabled = value < upperBound
        ) {
            Icon(
                painter = painterResource(R.drawable.add_circle_24px),
                contentDescription = null,
                tint = if (value < upperBound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            )
        }
    }
}

@Composable
fun SingleStepperButtons(
    value: Int,
    lowerBound: Int,
    upperBound: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
) {
    SingleStepperButtons(
        value = value.toDouble(),
        lowerBound = lowerBound.toDouble(),
        upperBound = upperBound.toDouble(),
        step = step.toDouble(),
        onValueChange = { onValueChange(it.roundToInt()) },
        modifier = modifier,
        roundValue = { it }
    )
}

@Composable
fun FilterCheckboxRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(top = 8.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                onValueChange = onCheckedChange,
                role = Role.Checkbox
            )
            .padding(horizontal = 8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(text = text)
    }
}

@Preview(showBackground = true, name = "Range Type Selector Preview")
@Composable
private fun RangeTypeSelectorPreview() {
    BggAppTheme {
        RangeTypeSelector(
            selectedType = FilterRangeType.RANGE,
            onTypeSelected = {}
        )
    }
}

@Preview(showBackground = true, name = "Range Stepper Buttons Preview")
@Composable
private fun RangeStepperButtonsPreview() {
    BggAppTheme {
        RangeStepperButtons(
            min = 2.0,
            max = 8.0,
            lowerBound = 1.0,
            upperBound = 10.0,
            step = 0.1,
            onMinChange = {},
            onMaxChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Single Stepper Buttons Preview")
@Composable
private fun SingleStepperButtonsPreview() {
    BggAppTheme {
        SingleStepperButtons(
            value = 5.0,
            lowerBound = 1.0,
            upperBound = 10.0,
            step = 0.1,
            onValueChange = {}
        )
    }
}

@Preview(showBackground = true, name = "Filter Checkbox Row Preview")
@Composable
private fun FilterCheckboxRowPreview() {
    BggAppTheme {
        FilterCheckboxRow(
            text = "Include missing values",
            checked = true,
            onCheckedChange = {}
        )
    }
}
