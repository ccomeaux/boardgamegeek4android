package com.boardgamegeek.ui.collectionview

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.boardgamegeek.R
import com.boardgamegeek.filterer.TextOperator

@Composable
fun InventoryLocationFilterDialog(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.menu_inventory_location),
    textOperator: TextOperator = TextOperator.default,
    filterText: String = "",
    ignoreCase: Boolean = true,
    suggestions: List<String> = emptyList(),
    onSetFilter: (textOperator: TextOperator, filterText: String, ignoreCase: Boolean) -> Unit = { _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    TextFilterDialog(
        title = title,
        modifier = modifier,
        textOperator = textOperator,
        filterText = filterText,
        ignoreCase = ignoreCase,
        suggestions = suggestions,
        onSetFilter = onSetFilter,
        onClearFilter = onClearFilter,
        onDismissRequest = onDismissRequest
    )
}
