package com.boardgamegeek.ui.dialog

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun PlayerColorPickerDialog(
    title: String,
    onDismissRequest: () -> Unit,
    onColorSelected: (Pair<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    hiddenColors: List<String>? = null,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        PlayerColorPickerDialogContent(
            title = title,
            onColorSelected = onColorSelected,
            hiddenColors = hiddenColors,
            modifier = modifier,
        )
    }
}

@Composable
fun PlayerColorPickerDialogContent(
    title: String,
    onColorSelected: (Pair<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    hiddenColors: List<String>? = null,
) {
    LogPlayPlayerColorPickerDialogContent(
        title = title,
        onColorSelected = onColorSelected,
        modifier = modifier,
        hiddenColors = hiddenColors,
        showAddButton = false,
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun PlayerColorPickerDialogContentPreview() {
    BggAppTheme {
        PlayerColorPickerDialogContent(
            title = "Add Color",
            hiddenColors = listOf("Red", "Blue"),
            onColorSelected = { (_, _) -> },
        )
    }
}
