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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun FavoriteFilterDialog(
    modifier: Modifier = Modifier,
    isFavorite: Boolean = true,
    onSetFilter: (isFavorite: Boolean) -> Unit = {},
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentSelection by remember(isFavorite) { mutableStateOf(isFavorite) }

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
                    text = stringResource(R.string.menu_favorite),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                FavoriteFilterDialogContent(
                    isFavorite = currentSelection,
                    onIsFavoriteSelected = { currentSelection = it }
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
                            onSetFilter(currentSelection)
                            onDismissRequest()
                        }
                    ) {
                        Text(stringResource(R.string.set))
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteFilterDialogContent(
    isFavorite: Boolean,
    modifier: Modifier = Modifier,
    onIsFavoriteSelected: (Boolean) -> Unit = {},
) {
    val favoritesLabel = stringResource(R.string.favorites)
    val notFavoritesLabel = stringResource(R.string.not_favorites)
    val options = remember(favoritesLabel, notFavoritesLabel) {
        listOf(
            true to favoritesLabel,
            false to notFavoritesLabel
        )
    }

    Column(
        modifier = modifier
            .selectableGroup()
            .verticalScroll(rememberScrollState())
    ) {
        options.forEach { (favoriteOption, label) ->
            val isSelected = (favoriteOption == isFavorite)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = isSelected,
                        onClick = { onIsFavoriteSelected(favoriteOption) },
                        role = Role.RadioButton
                    )
                    .padding(horizontal = 8.dp)
            ) {
                RadioButton(
                    selected = isSelected,
                    onClick = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(text = label)
            }
        }
    }
}

@Preview(showBackground = true, name = "Favorite Dialog Content - Favorites Selected")
@Composable
private fun FavoriteFilterDialogContentFavoritesPreview() {
    BggAppTheme {
        FavoriteFilterDialogContent(
            isFavorite = true,
        )
    }
}

@Preview(showBackground = true, name = "Favorite Dialog Content - Not Favorites Selected")
@Composable
private fun FavoriteFilterDialogContentNotFavoritesPreview() {
    BggAppTheme {
        FavoriteFilterDialogContent(
            isFavorite = false,
        )
    }
}

@Preview(name = "Favorite Dialog Preview")
@Composable
private fun FavoriteFilterDialogPreview() {
    BggAppTheme {
        FavoriteFilterDialog(
            isFavorite = true,
            onSetFilter = {}
        ) {}
    }
}
