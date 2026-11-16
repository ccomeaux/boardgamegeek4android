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
import androidx.compose.foundation.lazy.items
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

@AndroidEntryPoint
class NewPlayPlayerIsNewFragment : Fragment() {
    private val viewModel by activityViewModels<NewPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val mightBeNewPlayers by viewModel.mightBeNewPlayers.observeAsState(emptyList())
                val sortedPlayers = remember(mightBeNewPlayers) {
                    mightBeNewPlayers.orEmpty().sortedBy { it.seat }
                }

                BggAppTheme {
                    NewPlayPlayerIsNewScreen(
                        players = sortedPlayers,
                        onIsNewChanged = { playerId, isNew ->
                            viewModel.addIsNewToPlayer(playerId, isNew)
                        },
                        onNextClicked = {
                            viewModel.finishPlayerIsNew()
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.setSubtitle(R.string.title_new_players)
    }
}

@Composable
fun NewPlayPlayerIsNewScreen(
    players: List<NewPlayPlayer>,
    onIsNewChanged: (playerId: String, isNew: Boolean) -> Unit,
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
                items(
                    items = players,
                    key = { it.id },
                ) { player ->
                    PlayerIsNewRow(
                        player = player,
                        onIsNewChanged = { isNew ->
                            onIsNewChanged(player.id, isNew)
                        },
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
private fun PlayerIsNewRow(
    player: NewPlayPlayer,
    onIsNewChanged: (Boolean) -> Unit,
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
            .clickable { onIsNewChanged(!player.isNew) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasColor || seatText != null) {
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
            if (player.seat == null && player.sortOrder.isNotBlank()) {
                Text(
                    text = player.sortOrder,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.new_label),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 16.dp)
            )
            Checkbox(
                checked = player.isNew,
                onCheckedChange = null,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun NewPlayPlayerIsNewScreenPreview() {
    BggAppTheme {
        NewPlayPlayerIsNewScreen(
            players = listOf(
                NewPlayPlayer(
                    name = "Alice",
                    username = "alice123",
                    isNew = true,
                    color = "Red",
                    sortOrder = "1",
                ),
                NewPlayPlayer(
                    name = "Bob",
                    username = "",
                    isNew = false,
                    color = "Blue",
                    sortOrder = "2",
                ),
                NewPlayPlayer(
                    name = "Charlie",
                    username = "charlie_g",
                    isNew = false,
                    color = "",
                    sortOrder = "3",
                ),
            ),
            onIsNewChanged = { _, _ -> },
            onNextClicked = {},
        )
    }
}
