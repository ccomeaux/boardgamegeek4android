package com.boardgamegeek.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asColorRgb
import com.boardgamegeek.model.NewPlayPlayer
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.ColorBoxDefaults
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@AndroidEntryPoint
class NewPlayPlayerSortFragment : Fragment() {
    private val viewModel by activityViewModels<NewPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val addedPlayers by viewModel.addedPlayers.observeAsState(emptyList())
                val sortedPlayers = remember(addedPlayers) {
                    val players = addedPlayers.orEmpty()
                    if (players.all { it.seat != null }) {
                        players.sortedBy { it.seat }
                    } else {
                        players
                    }
                }

                BggAppTheme {
                    NewPlayPlayerSortScreen(
                        players = sortedPlayers,
                        onMovePlayer = { from, to ->
                            viewModel.movePlayer(from, to)
                        },
                        onPlayerClick = { index ->
                            viewModel.selectStartPlayer(index)
                        },
                        onRandomizeAllClicked = {
                            viewModel.randomizePlayers()
                        },
                        onRandomizeStartClicked = {
                            viewModel.randomizeStartPlayer()
                        },
                        onClearClicked = {
                            viewModel.clearSortOrder()
                        },
                        onNextClicked = {
                            viewModel.finishPlayerSort()
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.setSubtitle(R.string.title_sort)
    }
}

@Composable
fun NewPlayPlayerSortScreen(
    players: List<NewPlayPlayer>,
    onMovePlayer: (fromIndex: Int, toIndex: Int) -> Unit,
    onPlayerClick: (index: Int) -> Unit,
    onRandomizeAllClicked: () -> Unit,
    onRandomizeStartClicked: () -> Unit,
    onClearClicked: () -> Unit,
    onNextClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lazyListState = rememberLazyListState()
    val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
        onMovePlayer(from.index, to.index)
    }
    val isDraggable = remember(players) {
        players.isNotEmpty() && players.all { it.seat != null }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onRandomizeAllClicked,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.randomize_all))
                }

                OutlinedButton(
                    onClick = onRandomizeStartClicked,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.randomize_start))
                }

                OutlinedButton(
                    onClick = onClearClicked,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.clear_24px),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.clear))
                }
            }

            HorizontalDivider()

            LazyColumn(
                state = lazyListState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                itemsIndexed(
                    items = players,
                    key = { _, player -> player.id },
                ) { index, player ->
                    ReorderableItem(
                        state = reorderableLazyListState,
                        key = player.id,
                    ) {
                        PlayerSortRow(
                            player = player,
                            isDraggable = isDraggable,
                            reorderableScope = this,
                            onClick = { onPlayerClick(index) },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }

            Button(
                onClick = onNextClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.arrow_forward),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.next))
            }
        }
    }
}

@Composable
private fun PlayerSortRow(
    player: NewPlayPlayer,
    isDraggable: Boolean,
    reorderableScope: ReorderableCollectionItemScope,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorRgb = remember(player.color) {
        if (player.color.isBlank()) Color.TRANSPARENT else player.color.asColorRgb()
    }
    val hasColor = player.color.isNotBlank() && (colorRgb != Color.TRANSPARENT)
    val isTeamName = player.color.isNotBlank() && (colorRgb == Color.TRANSPARENT)
    val seatText = player.seat?.toString()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasColor || (seatText != null)) {
            ColorBox(
                colorRgb = if (hasColor) colorRgb else Color.TRANSPARENT,
                size = ColorBoxDefaults.sizeMedium,
            ) { onColor ->
                seatText?.let { text ->
                    Text(
                        text = text,
                        color = onColor,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = player.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (player.username.isNotBlank()) {
                Text(
                    text = player.username,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isTeamName) {
                Text(
                    text = player.color,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (player.seat == null && (player.sortOrder.isNotBlank())) {
                Text(
                    text = player.sortOrder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (isDraggable) {
            with(reorderableScope) {
                Icon(
                    painter = painterResource(R.drawable.drag_handle_24px),
                    contentDescription = stringResource(R.string.sort),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .draggableHandle()
                        .padding(start = 8.dp),
                )
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NewPlayPlayerSortScreenPreview() {
    BggAppTheme {
        NewPlayPlayerSortScreen(
            players = listOf(
                NewPlayPlayer(
                    name = "Alice",
                    username = "alice123",
                    color = "Red",
                    sortOrder = "1",
                ),
                NewPlayPlayer(
                    name = "Bob",
                    username = "",
                    color = "Blue",
                    sortOrder = "2",
                ),
                NewPlayPlayer(
                    name = "Charlie",
                    username = "charlie_g",
                    color = "",
                    sortOrder = "3",
                ),
            ),
            onMovePlayer = { _, _ -> },
            onPlayerClick = {},
            onRandomizeAllClicked = {},
            onRandomizeStartClicked = {},
            onClearClicked = {},
            onNextClicked = {},
        )
    }
}
