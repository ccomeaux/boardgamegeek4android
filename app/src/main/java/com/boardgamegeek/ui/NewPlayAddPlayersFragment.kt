package com.boardgamegeek.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.DefaultAlpha
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asColorRgb
import com.boardgamegeek.model.NewPlayPlayer
import com.boardgamegeek.model.Player
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint


@AndroidEntryPoint
class NewPlayAddPlayersFragment : Fragment() {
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
                val availablePlayers by viewModel.availablePlayers.observeAsState(emptyList())

                BggAppTheme {
                    NewPlayAddPlayersScreen(
                        addedPlayers = addedPlayers.orEmpty(),
                        availablePlayers = availablePlayers.orEmpty(),
                        onFilterChanged = { filter ->
                            viewModel.filterPlayers(filter)
                        },
                        onAddPlayer = { player ->
                            viewModel.addPlayer(player)
                        },
                        onRemovePlayer = { player ->
                            viewModel.removePlayer(player)
                        },
                        onFinishAddingPlayers = {
                            viewModel.finishAddingPlayers()
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.setSubtitle(R.string.title_players)
    }
}

@Composable
fun NewPlayAddPlayersScreen(
    addedPlayers: List<NewPlayPlayer>,
    availablePlayers: List<Player>,
    onFilterChanged: (String) -> Unit,
    onAddPlayer: (Player) -> Unit,
    onRemovePlayer: (NewPlayPlayer) -> Unit,
    onFinishAddingPlayers: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filterState = rememberTextFieldState()

    LaunchedEffect(filterState.text) {
        onFilterChanged(filterState.text.toString())
    }

    val filterText = filterState.text.toString()
    val isFiltering = filterText.isNotBlank()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (addedPlayers.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    addedPlayers.forEach { player ->
                        InputChip(
                            selected = true,
                            onClick = { onRemovePlayer(player) },
                            label = { Text(player.description) },
                            leadingIcon = {
                                if (!player.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(LocalContext.current)
                                            .data(player.avatarUrl)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = null,
                                        placeholder = painterResource(R.drawable.person_image_empty),
                                        error = painterResource(R.drawable.person_image_empty),
                                        modifier = Modifier
                                            .size(InputChipDefaults.AvatarSize)
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop,
                                    )
                                } else {
                                    Icon(
                                        painter = painterResource(R.drawable.account_circle_24px),
                                        contentDescription = null,
                                        tint = player.favoriteColor?.let {
                                            Color(it.asColorRgb())
                                        } ?: LocalContentColor.current,
                                        modifier = Modifier.size(InputChipDefaults.AvatarSize),
                                    )
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.clear_24px),
                                    contentDescription = stringResource(R.string.remove),
                                    modifier = Modifier.size(InputChipDefaults.AvatarSize),
                                )
                            },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    state = filterState,
                    label = { Text(stringResource(R.string.new_play_location_hint)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.team),
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (filterState.text.isNotEmpty()) {
                            IconButton(onClick = { filterState.clearText() }) {
                                Icon(
                                    painter = painterResource(R.drawable.clear_24px),
                                    contentDescription = stringResource(R.string.clear),
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    onKeyboardAction = {
                        if (isFiltering) {
                            onAddPlayer(Player(filterText, ""))
                            filterState.clearText()
                        } else {
                            onFinishAddingPlayers()
                        }
                    },
                )

                IconButton(
                    onClick = {
                        if (isFiltering) {
                            onAddPlayer(Player(filterText, ""))
                            filterState.clearText()
                        } else {
                            onFinishAddingPlayers()
                        }
                    },
                ) {
                    Icon(
                        painter = painterResource(
                            if (isFiltering) R.drawable.add_circle_24px
                            else R.drawable.check_circle,
                        ),
                        contentDescription = stringResource(
                            if (isFiltering) R.string.title_add_players else R.string.next,
                        ),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider()

            if (availablePlayers.isEmpty()) {
                val emptyMessageRes = if (filterText.isBlank()) {
                    R.string.empty_new_play_players
                } else {
                    R.string.empty_new_play_players_filter
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(emptyMessageRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 80.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(
                        items = availablePlayers,
                        key = { it.id },
                    ) { player ->
                        PlayerGridItem(
                            player = player,
                            onClick = {
                                onAddPlayer(player)
                                filterState.clearText()
                            },
                        )
                    }
                }
            }
        }
    }
}

fun forwardingPainter(
    painter: Painter,
    alpha: Float = DefaultAlpha,
    colorFilter: ColorFilter? = null,
    onDraw: DrawScope.(ForwardingDrawInfo) -> Unit = { info ->
        with(info.painter) {
            draw(size, info.alpha, info.colorFilter)
        }
    }
): Painter = object : Painter() {
    private var info = newInfo()

    override val intrinsicSize: Size get() = painter.intrinsicSize

    override fun applyAlpha(alpha: Float): Boolean {
        if (alpha != DefaultAlpha) {
            this.info = info.copy(alpha = alpha)
        }
        return true
    }

    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean {
        if (colorFilter != null) {
            this.info = info.copy(colorFilter = colorFilter)
        }
        return true
    }

    override fun DrawScope.onDraw() = onDraw(info)

    private fun newInfo() = ForwardingDrawInfo(painter, alpha, colorFilter)
}

data class ForwardingDrawInfo(
    val painter: Painter,
    val alpha: Float,
    val colorFilter: ColorFilter?
)

@Composable
private fun PlayerGridItem(
    player: Player,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(player.userAvatarUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            placeholder = painterResource(R.drawable.person_image_empty),
            error = forwardingPainter(
                painter = painterResource(R.drawable.person_image_empty),
                colorFilter = player.favoriteColor?.let {
                    ColorFilter.tint(Color(it))
                }
            ),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = player.name,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        if (player.username.isNotBlank()) {
            Text(
                text = player.username,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NewPlayAddPlayersScreenPreview() {
    BggAppTheme {
        NewPlayAddPlayersScreen(
            addedPlayers = listOf(
                NewPlayPlayer(Player("Alice", "alice123")),
                NewPlayPlayer(Player("Bob", "")),
            ),
            availablePlayers = listOf(
                Player("Charlie", "charlie_g"),
                Player("Dave", ""),
                Player("Eve", "eve_online"),
            ),
            onFilterChanged = {},
            onAddPlayer = {},
            onRemovePlayer = {},
            onFinishAddingPlayers = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun NewPlayAddPlayersScreenEmptyPreview() {
    BggAppTheme {
        NewPlayAddPlayersScreen(
            addedPlayers = emptyList(),
            availablePlayers = emptyList(),
            onFilterChanged = {},
            onAddPlayer = {},
            onRemovePlayer = {},
            onFinishAddingPlayers = {},
        )
    }
}
