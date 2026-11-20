package com.boardgamegeek.ui.dialog

import androidx.annotation.ColorInt
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.boardgamegeek.R
import com.boardgamegeek.extensions.BggColors
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.getTextColor
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme

@Suppress("unused")
@Composable
fun LogPlayPlayerColorPickerDialog(
    title: String,
    onDismissRequest: () -> Unit,
    onColorSelected: (Pair<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Pair<String, Int>> = BggColors.colorList,
    featuredColors: List<String>? = null,
    selectedColor: String? = null,
    disabledColors: List<String>? = null,
    hiddenColors: List<String>? = null,
    columns: Int = 4,
    showAddButton: Boolean = false,
    onAddClicked: () -> Unit = {},
) {
    Dialog(onDismissRequest = onDismissRequest) {
        LogPlayPlayerColorPickerDialogContent(
            title = title,
            colors = colors,
            featuredColors = featuredColors,
            selectedColor = selectedColor,
            disabledColors = disabledColors,
            hiddenColors = hiddenColors,
            columns = columns,
            showAddButton = showAddButton,
            onAddClicked = onAddClicked,
            onColorSelected = onColorSelected,
            modifier = modifier,
        )
    }
}

@Composable
fun LogPlayPlayerColorPickerDialogContent(
    title: String,
    onColorSelected: (Pair<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Pair<String, Int>> = BggColors.colorList,
    featuredColors: List<String>? = null,
    selectedColor: String? = null,
    disabledColors: List<String>? = null,
    hiddenColors: List<String>? = null,
    columns: Int = 4,
    showAddButton: Boolean = false,
    onAddClicked: () -> Unit = {},
) {
    val choices = remember(colors, hiddenColors) {
        if (hiddenColors.isNullOrEmpty()) {
            colors.toMutableList()
        } else {
            colors.filterNot { hiddenColors.contains(it.first) }.toMutableList()
        }
    }

    val (featuredChoices, remainingChoices) = remember(choices, featuredColors) {
        if (featuredColors.isNullOrEmpty()) {
            emptyList<Pair<String, Int>>() to choices
        } else {
            val featured = mutableListOf<Pair<String, Int>>()
            val remaining = choices.toMutableList()
            for (fColor in featuredColors) {
                val foundIndex = remaining.indexOfFirst { it.first == fColor }
                if (foundIndex != -1) {
                    featured.add(remaining.removeAt(foundIndex))
                }
            }
            featured to remaining
        }
    }

    var showMore by remember(featuredChoices) { mutableStateOf(featuredChoices.isEmpty()) }

    Surface(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .widthIn(min = 320.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                )
            }

            if (featuredChoices.isNotEmpty()) {
                featuredChoices.chunked(columns).forEach { rowItems ->
                    ColorGridRow(
                        rowItems = rowItems,
                        columns = columns,
                        selectedColor = selectedColor,
                        disabledColors = disabledColors,
                        onColorClick = onColorSelected,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    IconButton(
                        onClick = { showMore = !showMore },
                    ) {
                        val rotation by animateFloatAsState(
                            targetValue = if (showMore) 180f else 0f,
                            label = "expand_rotation",
                        )
                        Icon(
                            painter = painterResource(R.drawable.expand_circle_down_24px),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.rotate(rotation),
                        )
                    }
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }

                if (showMore) {
                    remainingChoices.chunked(columns).forEach { rowItems ->
                        ColorGridRow(
                            rowItems = rowItems,
                            columns = columns,
                            selectedColor = selectedColor,
                            disabledColors = disabledColors,
                            onColorClick = onColorSelected,
                        )
                    }
                }
            } else {
                remainingChoices.chunked(columns).forEach { rowItems ->
                    ColorGridRow(
                        rowItems = rowItems,
                        columns = columns,
                        selectedColor = selectedColor,
                        disabledColors = disabledColors,
                        onColorClick = onColorSelected,
                    )
                }
            }

            if (showAddButton) {
                Button(
                    onClick = onAddClicked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add_24px),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(stringResource(R.string.title_add_team_color))
                }
            }
        }
    }
}

@Composable
private fun ColorGridRow(
    rowItems: List<Pair<String, Int>>,
    columns: Int,
    selectedColor: String?,
    disabledColors: List<String>?,
    onColorClick: (Pair<String, Int>) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        for (item in rowItems) {
            val isSelected = item.first == selectedColor
            val isDisabled = !isSelected && disabledColors?.contains(item.first) == true
            ColorChoiceItem(
                name = item.first,
                colorRgb = item.second,
                isSelected = isSelected,
                isDisabled = isDisabled,
                onClick = { onColorClick(item) },
                modifier = Modifier.weight(1f),
            )
        }
        repeat(columns - rowItems.size) {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ColorChoiceItem(
    name: String,
    @ColorInt colorRgb: Int,
    isSelected: Boolean,
    isDisabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp),
    ) {
        val extendedColorScheme = MaterialTheme.extendedColorScheme.current
        ColorBox(
            colorRgb = colorRgb,
            size = 48.dp,
            isDisabled = isDisabled,
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.ic_color_picker_selected),
                    contentDescription = null,
                    tint = Color(colorRgb).getTextColor(extendedColorScheme),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview(name = "Featured Colors", showBackground = true)
@Composable
private fun LogPlayPlayerColorPickerDialogContentFeaturedPreview() {
    BggAppTheme {
        LogPlayPlayerColorPickerDialogContent(
            title = "Player 1",
            featuredColors = listOf("Red", "Blue"),
            selectedColor = "Red",
            disabledColors = listOf("Yellow"),
            onColorSelected = {},
        )
    }
}

@Preview(name = "All Colors", showBackground = true)
@Composable
private fun LogPlayPlayerColorPickerDialogContentAllPreview() {
    BggAppTheme {
        LogPlayPlayerColorPickerDialogContent(
            title = "Player 2",
            selectedColor = "Blue",
            disabledColors = listOf("Red", "Green"),
            onColorSelected = {},
        )
    }
}

@Preview(name = "With Add Button", showBackground = true)
@Composable
private fun LogPlayPlayerColorPickerDialogContentWithAddButtonPreview() {
    BggAppTheme {
        LogPlayPlayerColorPickerDialogContent(
            title = "Team Color",
            selectedColor = "Yellow",
            showAddButton = true,
            onColorSelected = {},
            onAddClicked = {},
        )
    }
}

@Preview(name = "Dark Theme", showBackground = true)
@Composable
private fun LogPlayPlayerColorPickerDialogContentDarkPreview() {
    BggAppTheme(darkTheme = true, dynamicColor = false) {
        LogPlayPlayerColorPickerDialogContent(
            title = "Player 1",
            featuredColors = listOf("Red", "Blue"),
            selectedColor = "Red",
            disabledColors = listOf("Yellow"),
            onColorSelected = {},
        )
    }
}
