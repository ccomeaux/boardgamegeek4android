@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.boardgamegeek.ui

import android.content.Context
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.dialog.PlayerColorPickerDialogFragment
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.PlayerColorsViewModel
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import com.boardgamegeek.extensions.*
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.EmptyContent
import com.boardgamegeek.ui.compose.ListItemDefaults
import com.boardgamegeek.ui.compose.SwipeToDeleteBackground
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import timber.log.Timber

@AndroidEntryPoint
class PlayerColorsActivity : BaseActivity() {
    private val viewModel by viewModels<PlayerColorsViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val username = intent.getStringExtra(KEY_USERNAME)
        val playerName = intent.getStringExtra(KEY_PLAYER_NAME)

        if (username.isNullOrBlank() && playerName.isNullOrBlank()) {
            Timber.w("Can't launch - missing both buddy name and username.")
            finish()
            return
        }

        if (username.isNullOrEmpty()) {
            viewModel.setPlayerName(playerName)
        } else {
            viewModel.setUsername(username)
        }

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "PlayerColors")
                param(FirebaseAnalytics.Param.ITEM_ID, username.orEmpty())
                param(FirebaseAnalytics.Param.ITEM_NAME, playerName.orEmpty())
            }
        }

        setContent {
            val colors by viewModel.colors.observeAsState(emptyList())
            BggAppTheme {
                PlayerColorsContent(
                    colors = colors,
                    username = username,
                    playerName = playerName,
                    onBack = {
                        BuddyActivity.startUp(this, username, playerName)
                        finish()
                    },
                    onShowColorPicker = {
                        PlayerColorPickerDialogFragment.launch(this, ArrayList(colors))
                    },
                    onClear = { viewModel.clear() },
                    onGenerate = { viewModel.generate() },
                    onRemove = { viewModel.remove(it) },
                    onUndoRemove = { color, index -> viewModel.add(color, index) },
                    onReorder = { from, to -> viewModel.move(from.index, to.index) }
                )
            }
        }
    }

    override fun onStop() {
        viewModel.save()
        super.onStop()
    }

    companion object {
        private const val KEY_USERNAME = "USERNAME"
        private const val KEY_PLAYER_NAME = "PLAYER_NAME"

        fun start(context: Context, username: String?, playerName: String?) {
            context.startActivity<PlayerColorsActivity>(
                KEY_USERNAME to username,
                KEY_PLAYER_NAME to playerName,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerColorsContent(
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
        when {
            !username.isNullOrBlank() && !playerName.isNullOrBlank() -> "$playerName ($username)"
            !username.isNullOrBlank() -> username
            !playerName.isNullOrBlank() -> playerName
            else -> null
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
            val hapticFeedback = LocalHapticFeedback.current
            val lazyListState = rememberLazyListState()
            val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                onReorder(from, to)
                hapticFeedback.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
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
        backgroundContent = { SwipeToDeleteBackground() },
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
        val hapticFeedback = LocalHapticFeedback.current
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
                        modifier = Modifier.draggableHandle(
                            onDragStarted = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                            },
                            onDragStopped = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            },
                        ),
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
private fun PlayerColorsScreenPreview() {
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
private fun PlayerColorsScreenEmptyPreview() {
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
private fun PlayerColorsScreenPlayerEmptyPreview() {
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
private fun PlayerColorsScreenUserEmptyPreview() {
    BggAppTheme {
        PlayerColorsContent(
            colors = emptyList(),
            username = "ccomeaux",
            playerName = null,
        )
    }
}
