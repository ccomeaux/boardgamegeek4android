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
import com.boardgamegeek.extensions.isKnownColor
import com.boardgamegeek.model.NewPlayPlayer
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.ColorBoxDefaults
import com.boardgamegeek.ui.dialog.NewPlayPlayerColorPickerDialogFragment
import com.boardgamegeek.ui.dialog.TeamPickerDialogFragment
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NewPlayPlayerColorsFragment : Fragment() {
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
                val gameColors by viewModel.gameColors.observeAsState(emptyList())
                val selectedColors by viewModel.selectedColors.observeAsState(emptyList())

                val useColorPicker = remember(gameColors) {
                    gameColors.all { it.isKnownColor() }
                }

                BggAppTheme {
                    NewPlayPlayerColorsScreen(
                        players = addedPlayers.orEmpty(),
                        useColorPicker = useColorPicker,
                        onClearColor = { playerIndex ->
                            viewModel.addColorToPlayer(playerIndex, "")
                        },
                        onSelectFavoriteColor = { playerIndex, color ->
                            viewModel.addColorToPlayer(playerIndex, color)
                        },
                        onPickColorOrTeam = { playerIndex, player ->
                            pickTeamOrColor(
                                player = player,
                                playerIndex = playerIndex,
                                useColorPicker = useColorPicker,
                                featuredColors = gameColors,
                                selectedColors = selectedColors.orEmpty(),
                            )
                        },
                        onNextClicked = {
                            viewModel.finishPlayerColors()
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.setSubtitle(R.string.title_team_colors)
    }

    private fun pickTeamOrColor(
        player: NewPlayPlayer,
        playerIndex: Int,
        useColorPicker: Boolean,
        featuredColors: List<String>,
        selectedColors: List<String>,
    ) {
        val act = requireActivity()
        if (useColorPicker) {
            NewPlayPlayerColorPickerDialogFragment.launch(
                act,
                player.description,
                featuredColors,
                player.color,
                selectedColors,
                playerIndex,
            )
        } else {
            TeamPickerDialogFragment.launch(act, playerIndex, player.description, player.color)
        }
    }
}

@Composable
fun NewPlayPlayerColorsScreen(
    players: List<NewPlayPlayer>,
    useColorPicker: Boolean,
    onClearColor: (playerIndex: Int) -> Unit,
    onSelectFavoriteColor: (playerIndex: Int, color: String) -> Unit,
    onPickColorOrTeam: (playerIndex: Int, player: NewPlayPlayer) -> Unit,
    onNextClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                itemsIndexed(
                    items = players,
                    key = { _, player -> player.id },
                ) { index, player ->
                    PlayerColorRow(
                        player = player,
                        useColorPicker = useColorPicker,
                        onClearColor = { onClearColor(index) },
                        onSelectFavoriteColor = { color -> onSelectFavoriteColor(index, color) },
                        onPickColorOrTeam = { onPickColorOrTeam(index, player) },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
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
private fun PlayerColorRow(
    player: NewPlayPlayer,
    useColorPicker: Boolean,
    onClearColor: () -> Unit,
    onSelectFavoriteColor: (color: String) -> Unit,
    onPickColorOrTeam: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorRgb = remember(player.color) {
        if (player.color.isBlank()) Color.TRANSPARENT else player.color.asColorRgb()
    }
    val hasColor = player.color.isNotBlank() && (colorRgb != Color.TRANSPARENT)
    val isTeamName = player.color.isNotBlank() && (colorRgb == Color.TRANSPARENT)

    val favoriteColor = remember(player.favoriteColorsForGame) {
        player.favoriteColorsForGame.firstOrNull().orEmpty()
    }
    val favoriteColorRgb = remember(favoriteColor) {
        if (favoriteColor.isBlank()) Color.TRANSPARENT else favoriteColor.asColorRgb()
    }
    val showFavoriteColor = player.color.isBlank() && (favoriteColorRgb != Color.TRANSPARENT)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPickColorOrTeam)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasColor) {
            ColorBox(
                colorRgb = colorRgb,
                size = ColorBoxDefaults.sizeMedium,
                modifier = Modifier.clickable(onClick = onClearColor),
            ) {
                Icon(
                    painter = painterResource(R.drawable.remove_circle_24px),
                    contentDescription = stringResource(R.string.remove),
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else if (isTeamName) {
            IconButton(
                onClick = onClearColor,
                modifier = Modifier
                    .padding(ColorBoxDefaults.padding)
                    .size(ColorBoxDefaults.sizeMedium),
            ) {
                Icon(
                    painter = painterResource(R.drawable.remove_circle_24px),
                    contentDescription = stringResource(R.string.remove),
                    tint = MaterialTheme.colorScheme.error,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Spacer(modifier = Modifier.width(56.dp))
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        if (showFavoriteColor) {
            ColorBox(
                colorRgb = favoriteColorRgb,
                size = ColorBoxDefaults.sizeMedium,
                modifier = Modifier.clickable { onSelectFavoriteColor(favoriteColor) },
            )
            Spacer(modifier = Modifier.width(8.dp))
        }

        IconButton(onClick = onPickColorOrTeam) {
            Icon(
                painter = painterResource(
                    if (useColorPicker) R.drawable.color_24px
                    else R.drawable.team,
                ),
                contentDescription = stringResource(R.string.team_color),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NewPlayPlayerColorsScreenPreview() {
    BggAppTheme {
        NewPlayPlayerColorsScreen(
            players = listOf(
                NewPlayPlayer(
                    name = "Alice",
                    username = "alice123",
                    color = "Red",
                ),
                NewPlayPlayer(
                    name = "Bob",
                    username = "",
                    color = "",
                ),
                NewPlayPlayer(
                    name = "Charlie",
                    username = "charlie_g",
                    color = "Yetis",
                ),
            ),
            useColorPicker = true,
            onClearColor = {},
            onSelectFavoriteColor = { _, _ -> },
            onPickColorOrTeam = { _, _ -> },
            onNextClicked = {},
        )
    }
}
