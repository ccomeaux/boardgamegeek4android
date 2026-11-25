@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material3.SheetValue.Hidden
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.CollectionViewPrefs
import com.boardgamegeek.model.CollectionView
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlinx.coroutines.launch

@Composable
fun DeleteViewBottomSheet(
    views: List<CollectionView>,
    modifier: Modifier = Modifier,
    onDelete: (CollectionView) -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberBottomSheetState(initialValue = Hidden)
    var viewToDelete by remember { mutableStateOf<CollectionView?>(null) }
    
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        DeleteViewContent(
            views = views,
            modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
            onDeleteClick = { viewToDelete = it }
        )
    }

    viewToDelete?.let { view ->
        AlertDialog(
            title = { Text(stringResource(R.string.confirm_delete_view_title)) },
            text = { Text(stringResource(R.string.confirm_delete_view_text, view.name)) },
            onDismissRequest = { viewToDelete = null },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(view)
                    scope.launch { sheetState.hide() }.invokeOnCompletion {
                        if (!sheetState.isVisible) onDismissRequest()
                    }
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun DeleteViewContent(
    views: List<CollectionView>,
    modifier: Modifier = Modifier,
    onDeleteClick: (CollectionView) -> Unit,
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                stringResource(R.string.title_delete_view),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(16.dp),
            )
        }
        items(items = views, key = { it.id }) { view ->
            if (view.id != CollectionViewPrefs.DEFAULT_DEFAULT_ID) {
                ListItem(
                    colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.clickable { onDeleteClick(view) },
                ) { Text(view.name) }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeleteViewContentPreview() {
    BggAppTheme {
        DeleteViewContent(
            listOf(
                CollectionView(1, "My Favorites"), CollectionView(2, "2-player war games")
            ),
            onDeleteClick = {}
        )
    }
}
