package com.boardgamegeek.ui.dialog

import android.content.res.Configuration
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.boardgamegeek.extensions.BggColors
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun NewPlayPlayerColorPickerDialog(
    title: String,
    onDismissRequest: () -> Unit,
    onColorSelected: (Pair<String, Int>) -> Unit,
    onAddTeamColor: (String) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Pair<String, Int>> = BggColors.colorList,
    featuredColors: List<String>? = null,
    selectedColor: String? = null,
    disabledColors: List<String>? = null,
    hiddenColors: List<String>? = null,
    columns: Int = 4,
    showAddButton: Boolean = true,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismissRequest) {
        NewPlayPlayerColorPickerDialogContent(
            title = title,
            colors = colors,
            featuredColors = featuredColors,
            selectedColor = selectedColor,
            disabledColors = disabledColors,
            hiddenColors = hiddenColors,
            columns = columns,
            showAddButton = showAddButton,
            onAddClicked = { showAddDialog = true },
            onColorSelected = onColorSelected,
            modifier = modifier,
        )
    }

    if (showAddDialog) {
        AddTeamColorDialog(
            onDismissRequest = { showAddDialog = false },
            onAddColor = { color ->
                showAddDialog = false
                onAddTeamColor(color)
            },
        )
    }
}

@Composable
fun NewPlayPlayerColorPickerDialogContent(
    title: String,
    onColorSelected: (Pair<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Pair<String, Int>> = BggColors.colorList,
    featuredColors: List<String>? = null,
    selectedColor: String? = null,
    disabledColors: List<String>? = null,
    hiddenColors: List<String>? = null,
    columns: Int = 4,
    showAddButton: Boolean = true,
    onAddClicked: () -> Unit = {},
) {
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

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun NewPlayPlayerColorPickerDialogContentPreview() {
    BggAppTheme {
        NewPlayPlayerColorPickerDialogContent(
            title = "Player 1",
            featuredColors = listOf("Red", "Blue"),
            selectedColor = "Red",
            disabledColors = listOf("Yellow"),
            showAddButton = true,
            onColorSelected = {},
            onAddClicked = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun AddTeamColorDialogPreview() {
    BggAppTheme {
        AddTeamColorDialogContent(
            textFieldState = rememberTextFieldState("Purple"),
            onDismissRequest = {},
            onAddColor = {},
        )
    }
}
