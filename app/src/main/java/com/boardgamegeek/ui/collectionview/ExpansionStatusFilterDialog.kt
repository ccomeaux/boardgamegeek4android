package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.ExpansionStatusFilterer
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun ExpansionStatusFilterDialog(
    modifier: Modifier = Modifier,
    selectedSubtype: Int = 0,
    onSetSubtype: (Int) -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentSelection by remember(selectedSubtype) { mutableIntStateOf(selectedSubtype) }
    val resources = LocalResources.current
    val options = remember(resources) { ExpansionStatusFilterer().getDescriptions(resources) }

    FilterDialog(
        title = stringResource(R.string.menu_expansion_status),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        buttons = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onSetSubtype(currentSelection)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        ExpansionStatusFilterDialogContent(
            options = options,
            selectedSubtype = currentSelection,
        ) { currentSelection = it }
    }
}

@Composable
private fun ExpansionStatusFilterDialogContent(
    options: List<String>,
    selectedSubtype: Int,
    modifier: Modifier = Modifier,
    onSubtypeSelected: (Int) -> Unit = {},
) {
    Column(
        modifier = modifier
            .selectableGroup()
            .verticalScroll(rememberScrollState())
    ) {
        options.forEachIndexed { index, label ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = (index == selectedSubtype),
                        onClick = { onSubtypeSelected(index) },
                        role = Role.RadioButton
                    )
                    .padding(horizontal = 8.dp)
            ) {
                RadioButton(
                    selected = (index == selectedSubtype),
                    onClick = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(text = label)
            }
        }
    }
}

@Preview(showBackground = true, name = "Expansion Status Dialog Content - All Selected")
@Composable
private fun ExpansionStatusFilterDialogContentPreview() {
    BggAppTheme {
        ExpansionStatusFilterDialogContent(
            options = listOf("All", "Base games", "Expansions", "Accessories"),
            selectedSubtype = 0,
        )
    }
}

@Preview(showBackground = true, name = "Expansion Status Dialog Content - Expansions Selected")
@Composable
private fun ExpansionStatusFilterDialogContentExpansionsPreview() {
    BggAppTheme {
        ExpansionStatusFilterDialogContent(
            options = listOf("All", "Base games", "Expansions", "Accessories"),
            selectedSubtype = 2,
        )
    }
}

@Preview(name = "Expansion Status Dialog Preview")
@Composable
private fun ExpansionStatusFilterDialogPreview() {
    BggAppTheme {
        ExpansionStatusFilterDialog(
            selectedSubtype = 1,
            onSetSubtype = {}
        ) {}
    }
}
