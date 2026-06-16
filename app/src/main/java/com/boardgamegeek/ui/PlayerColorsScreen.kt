@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.boardgamegeek.ui

import android.content.res.Resources
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.EmptyContent
import com.boardgamegeek.ui.compose.ListItemDefaults
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme
import com.boardgamegeek.ui.viewmodel.PlayerColorsViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun PlayerColorsScreen(
    viewModel: PlayerColorsViewModel,
    username: String?,
    playerName: String?,
    onBack: () -> Unit,
    onShowColorPicker: () -> Unit,
) {
    val colors by viewModel.colors.observeAsState(emptyList())

    PlayerColorsContent(
        colors = colors,
        username = username,
        playerName = playerName,
        onBack = onBack,
        onShowColorPicker = onShowColorPicker,
        onClear = { viewModel.clear() },
        onGenerate = { viewModel.generate() },
        onRemove = { viewModel.remove(it) },
        onUndoRemove = { color, index -> viewModel.add(color, index) },
        onReorder = { from, to -> viewModel.move(from.index, to.index) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerColorsContent(
    colors: List<String>,
    username: String?,
    playerName: String?,
    onBack: () -> Unit = {},
    onShowColorPicker: () -> Unit = {},
    onClear: () -> Unit = {},
    onGenerate: () -> Unit = {},
    onRemove: (String) -> Unit = {},
    onUndoRemove: (String, Int) -> Unit = { _, _ -> },
    onReorder: (from: LazyListItemInfo, to: LazyListItemInfo) -> Unit = { _, _ -> },
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    val subtitle = remember(username, playerName) {
        if (username.isNullOrBlank()) {
            playerName
        } else if (playerName.isNullOrBlank()) {
            username
        } else {
            "$playerName ($username)"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(R.string.title_colors))
                },
                subtitle = {
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                navigationIcon = {
                    UpAppBarAction(onBack)
                },
                actions = {
                    var showClearConfirm by remember { mutableStateOf(false) }
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(
                            painter = painterResource(R.drawable.delete_24px),
                            contentDescription = stringResource(R.string.clear),
                        )
                    }
                    if (showClearConfirm) {
                        AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            title = { Text(stringResource(R.string.are_you_sure_clear_colors)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    onClear()
                                    showClearConfirm = false
                                }) {
                                    Text(stringResource(R.string.clear))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearConfirm = false }) {
                                    Text(stringResource(R.string.cancel))
                                }
                            }
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onShowColorPicker) {
                Icon(
                    painterResource(R.drawable.add_24px),
                    contentDescription = stringResource(R.string.title_add_color)
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { contentPadding ->
        if (colors.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            ) {
                EmptyContent(
                    text = stringResource(R.string.empty_player_colors),
                    iconPainter = painterResource(R.drawable.color_24px),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
                ) {
                    Button(
                        onClick = onGenerate,
                        modifier = Modifier.padding(top = 16.dp)
                    ) {
                        Text(stringResource(R.string.empty_player_colors_button))
                    }
                }
            }
        } else {
            val lazyListState = rememberLazyListState()
            val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                onReorder(from, to)
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = lazyListState,
                contentPadding = contentPadding,
            ) {
                itemsIndexed(colors, key = { _, colorName -> colorName }) { index, colorName ->
                    ReorderableItem(reorderableLazyListState, key = colorName) { isDragging ->
                        PlayerColorItem(
                            colorName = colorName,
                            index = index,
                            isDragging = isDragging,
                            onRemove = onRemove,
                            onUndoRemove = onUndoRemove,
                            snackbarHostState = snackbarHostState,
                            scope = scope,
                            resources = resources
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReorderableCollectionItemScope.PlayerColorItem(
    colorName: String,
    index: Int,
    isDragging: Boolean,
    onRemove: (String) -> Unit,
    onUndoRemove: (String, Int) -> Unit,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
    resources: Resources,
    modifier: Modifier = Modifier,
) {
    val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp, label = "elevation")
    val dismissState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val backgroundColor = colorResource(R.color.delete)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(backgroundColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd)
                    Alignment.CenterStart else Alignment.CenterEnd
            ) {
                Icon(
                    painterResource(R.drawable.delete_24px),
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.extendedColorScheme.current.onDarkBackground,
                )
            }
        },
        onDismiss = { dismissValue ->
            if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                scope.launch {
                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                    onRemove(colorName)
                    val result = snackbarHostState.showSnackbar(
                        message = resources.getString(R.string.removed_suffix, colorName),
                        actionLabel = resources.getString(R.string.undo),
                        duration = SnackbarDuration.Long,
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        onUndoRemove(colorName, index)
                    }
                }
            }
        },
        enableDismissFromStartToEnd = false,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ListItemDefaults.twoLineHeight),
            shadowElevation = elevation,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                ColorBox(colorName = colorName) { foregroundColor ->
                    IconButton(
                        modifier = Modifier.draggableHandle(),
                        onClick = {},
                    ) {
                        Icon(
                            painterResource(R.drawable.drag_handle_24px),
                            contentDescription = null,
                            tint = foregroundColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    text = colorName,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PlayerColorsScreenPreview() {
    BggAppTheme {
        PlayerColorsContent(
            colors = listOf("Red", "Blue", "Green", "Yellow"),
            username = "Chris",
            playerName = null,
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PlayerColorsScreenEmptyPreview() {
    BggAppTheme {
        PlayerColorsContent(
            colors = emptyList(),
            username = "ccomeaux",
            playerName = "Chris",
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PlayerColorsScreenPlayerEmptyPreview() {
    BggAppTheme {
        PlayerColorsContent(
            colors = emptyList(),
            username = null,
            playerName = "Chris",
        )
    }
}

@Preview(showBackground = true)
@Composable
fun PlayerColorsScreenUserEmptyPreview() {
    BggAppTheme {
        PlayerColorsContent(
            colors = emptyList(),
            username = "ccomeaux",
            playerName = null,
        )
    }
}
