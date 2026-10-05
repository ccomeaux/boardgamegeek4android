package com.boardgamegeek.ui.collectionview

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.boardgamegeek.R
import com.boardgamegeek.filterer.TextOperator

@Composable
fun PrivateCommentFilterDialog(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.menu_private_comment),
    textOperator: TextOperator = TextOperator.default,
    filterText: String = "",
    ignoreCase: Boolean = true,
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
        onSetFilter = onSetFilter,
        onClearFilter = onClearFilter,
        onDismissRequest = onDismissRequest
    )
}
