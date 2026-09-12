package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boardgamegeek.R
import com.boardgamegeek.filterer.CollectionStatusFilterer
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun CollectionStatusFilterDialog(
    modifier: Modifier = Modifier,
    selectedStatuses: BooleanArray = BooleanArray(0),
    onSetFilter: (selectedStatuses: BooleanArray, shouldJoinWithOr: Boolean) -> Unit = { _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    val context = LocalContext.current
    val options = remember(context) { CollectionStatusFilterer(context).getDescriptions() }
    val currentStatuses = remember(selectedStatuses, options.size) {
        mutableStateListOf<Boolean>().apply {
            options.indices.forEach { i ->
                add(selectedStatuses.getOrElse(i) { false })
            }
        }
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth(0.9f)
                .widthIn(min = 280.dp, max = 560.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Text(
                    text = stringResource(R.string.menu_collection_status),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                CollectionStatusFilterDialogContent(
                    options = options,
                    selectedStatuses = currentStatuses,
                    onStatusToggle = { index, isChecked ->
                        currentStatuses[index] = isChecked
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            onClearFilter()
                            onDismissRequest()
                        }
                    ) {
                        Text(stringResource(R.string.clear))
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            onSetFilter(currentStatuses.toBooleanArray(), true)
                            onDismissRequest()
                        }
                    ) {
                        Text(stringResource(R.string.or))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            onSetFilter(currentStatuses.toBooleanArray(), false)
                            onDismissRequest()
                        }
                    ) {
                        Text(stringResource(R.string.and))
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionStatusFilterDialogContent(
    options: List<String>,
    selectedStatuses: List<Boolean>,
    onStatusToggle: (Int, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        options.forEachIndexed { index, label ->
            val checked = selectedStatuses.getOrElse(index) { false }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .toggleable(
                        value = checked,
                        onValueChange = { isChecked -> onStatusToggle(index, isChecked) },
                        role = Role.Checkbox
                    )
                    .padding(horizontal = 8.dp)
            ) {
                Checkbox(
                    checked = checked,
                    onCheckedChange = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(text = label)
            }
        }
    }
}

@Preview(showBackground = true, name = "Collection Status Dialog Content")
@Composable
private fun CollectionStatusFilterDialogContentPreview() {
    BggAppTheme {
        CollectionStatusFilterDialogContent(
            options = listOf(
                "Own", "Previously Owned", "For Trade", "Want in Trade",
                "Want to Buy", "Wishlist", "Want to Play", "Preordered"
            ),
            selectedStatuses = listOf(true, false, false, false, false, true, false, false),
            onStatusToggle = { _, _ -> }
        )
    }
}

@Preview(name = "Collection Status Dialog Preview")
@Composable
private fun CollectionStatusFilterDialogPreview() {
    BggAppTheme {
        CollectionStatusFilterDialog(
            selectedStatuses = booleanArrayOf(true, false, false, false, false, true, false, false),
            onSetFilter = { _, _ -> },
            onClearFilter = {}
        ) {}
    }
}
