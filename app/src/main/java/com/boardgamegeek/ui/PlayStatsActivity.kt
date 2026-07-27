package com.boardgamegeek.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.*
import com.boardgamegeek.ui.compose.BggLoadingIndicatorBox
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.PlayStatsViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking

@AndroidEntryPoint
class PlayStatsActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "PlayStats")
            }
        }

        setContent {
            val viewModel by viewModels<PlayStatsViewModel>()
            BggAppTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(stringResource(R.string.title_play_stats)) },
                            scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState()),
                            navigationIcon = { UpAppBarAction { intentFor<PlaysSummaryActivity>().clearTop() } },
                        )
                    },
                ) { contentPadding ->
                    val plays by viewModel.plays.observeAsState()
                    val players by viewModel.players.observeAsState()
                    val isOwnedSynced by viewModel.isOwnedSynced.observeAsState(false)
                    val isPlayedSynced by viewModel.isPlaySynced.observeAsState(false)
                    val includeIncomplete by viewModel.includeIncomplete.observeAsState(false)
                    val includeExpansions by viewModel.includeExpansions.observeAsState(false)
                    val includeAccessories by viewModel.includeAccessories.observeAsState(false)

                    PlayStatsContent(
                        plays = plays,
                        players = players,
                        includeIncomplete = includeIncomplete ?: false,
                        includeExpansions = includeExpansions ?: false,
                        includeAccessories = includeAccessories ?: false,
                        isOwnedSynced = isOwnedSynced,
                        isPlayedSynced = isPlayedSynced,
                        modifier = Modifier.padding(contentPadding),
                        onCollectionStatusModify = viewModel::updateCollectionStatus,
                        onIncludeSettingsEdit = viewModel::updateSettings,
                        onPlayerHIndexClick = {
                            PlayersActivity.startByPlayCount(this)
                        }
                    )
                }
            }
        }
    }
}

private enum class DialogType {
    ConfirmIncludeSettingsEdit,
    ConfirmCollectionStatusModify,
}

@Composable
private fun PlayStatsContent(
    plays: PlayStats?,
    players: PlayerStats?,
    includeIncomplete: Boolean,
    includeExpansions: Boolean,
    includeAccessories: Boolean,
    isOwnedSynced: Boolean,
    isPlayedSynced: Boolean,
    modifier: Modifier = Modifier,
    onCollectionStatusModify: () -> Unit = {},
    onIncludeSettingsEdit: (Boolean, Boolean, Boolean) -> Unit = { _, _, _ -> },
    onPlayerHIndexClick: () -> Unit = {},
) {
    if (plays == null) {
        BggLoadingIndicatorBox(modifier.fillMaxSize())
    } else {
        var dialogType by remember { mutableStateOf<DialogType?>(null) }
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp)
        ) {
            PlayCountSection(plays, isPlayedSynced)

            HIndexSection(
                title = stringResource(R.string.play_stat_game_h_index),
                entries = plays.getHIndexGames(),
                hIndex = plays.hIndex,
            )

            players?.let { playerStats ->
                HIndexSection(
                    title = stringResource(R.string.play_stat_player_h_index),
                    entries = playerStats.hIndexPlayers,
                    hIndex = playerStats.hIndex,
                    onTableClick = onPlayerHIndexClick
                )
            }

            AdvancedSection(plays)

            if (!isOwnedSynced || !isPlayedSynced) {
                CollectionStatusWarning { dialogType = DialogType.ConfirmCollectionStatusModify }
            }

            AccuracyInfo(
                includeIncomplete = includeIncomplete,
                includeExpansions = includeExpansions,
                includeAccessories = includeAccessories,
                onEditClick = { dialogType = DialogType.ConfirmIncludeSettingsEdit },
            )
        }
        dialogType?.let {
            when (it) {
                DialogType.ConfirmIncludeSettingsEdit -> {
                    var incomplete by remember { mutableStateOf(includeIncomplete) }
                    var expansions by remember { mutableStateOf(includeExpansions) }
                    var accessories by remember { mutableStateOf(includeAccessories) }
                    AlertDialog(
                        onDismissRequest = { dialogType = null },
                        title = { Text(stringResource(R.string.pref_stats_play_settings)) },
                        text = {
                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                SelectableSettingRow(
                                    text = stringResource(R.string.pref_log_stats_incomplete),
                                    selected = incomplete,
                                    onClick = { incomplete = !incomplete }
                                )
                                SelectableSettingRow(
                                    text = stringResource(R.string.pref_log_stats_expansions),
                                    selected = expansions,
                                    onClick = { expansions = !expansions }
                                )
                                SelectableSettingRow(
                                    text = stringResource(R.string.pref_log_stats_accessories),
                                    selected = accessories,
                                    onClick = { accessories = !accessories }
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                onIncludeSettingsEdit(incomplete, expansions, accessories)
                                dialogType = null
                            }) {
                                Text(stringResource(R.string.ok))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { dialogType = null }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
                DialogType.ConfirmCollectionStatusModify -> {
                    AlertDialog(
                        onDismissRequest = { dialogType = null },
                        title = { Text(stringResource(R.string.title_modify_collection_status)) },
                        text = { Text(stringResource(R.string.msg_modify_collection_status)) },
                        confirmButton = {
                            TextButton(onClick = {
                                onCollectionStatusModify()
                                dialogType = null
                            }) {
                                Text(stringResource(R.string.modify))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { dialogType = null }) {
                                Text(stringResource(R.string.cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectableSettingRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Checkbox
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = selected,
            onCheckedChange = null,
        )
        Text(
            text = text,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}


@Composable
private fun PlayCountSection(stats: PlayStats, isPlayedSynced: Boolean) {
    SectionTitle(stringResource(R.string.title_play_count))
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        MaybeStatRow(R.string.play_stat_play_count, stats.numberOfPlays)
        MaybeStatRow(R.string.play_stat_distinct_games, stats.numberOfPlayedGames)
        MaybeStatRow(R.string.play_stat_dollars, stats.numberOfDollars)
        MaybeStatRow(R.string.play_stat_half_dollars, stats.numberOfHalfDollars)
        MaybeStatRow(R.string.play_stat_quarters, stats.numberOfQuarters)
        MaybeStatRow(R.string.play_stat_dimes, stats.numberOfDimes)
        MaybeStatRow(R.string.play_stat_nickels, stats.numberOfNickels)
        if (isPlayedSynced) {
            StatRow(stringResource(R.string.play_stat_top_100), "${stats.top100Count}%")
        }
    }
}

@Composable
private fun HIndexSection(
    title: String,
    entries: List<Pair<String, Int>>?,
    hIndex: HIndex,
    onTableClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal))
            .padding(top = 24.dp, bottom = 4.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline()
        )
        Text(
            text = hIndex.description,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .padding(end = 8.dp)
                .alignByBaseline()
        )
        val context = LocalContext.current
        val infoText = stringResource(R.string.play_stat_game_h_index_info, hIndex.h, hIndex.n)
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
            tooltip = {
                RichTooltip(
                    title = { Text(stringResource(R.string.play_stat_game_h_index)) },
                    action = {
                        Button(onClick = { context.link("https://boardgamegeek.com/thread/953084") }) {
                            Text(stringResource(R.string.more))
                        }
                    },
                ) {
                    Text(infoText)
                }
            },
            state = rememberTooltipState(isPersistent = true)
        ) {
            Icon(
                painter = painterResource(R.drawable.help_24px),
                contentDescription = stringResource(R.string.help_title),
                modifier = Modifier
                    .padding(vertical = 4.dp, horizontal = 8.dp)
                    .size(20.dp)
            )
        }
    }

    if (!entries.isNullOrEmpty()) {
        // TODO move this logic into ViewModel. Plus, it doesn't work for small lists
        val rankedEntries = remember(entries) {
            entries.filter { it.first.isNotBlank() && it.second > 0 }
                .mapIndexed { index, pair -> "${pair.first} (#${index + 1})" to pair.second }
        }

        val nextHighestHIndex = remember(entries, hIndex.h) {
            entries.findLast { it.second > hIndex.h }?.second ?: (hIndex.h + 1)
        }
        val nextLowestHIndex = remember(entries, hIndex.h) {
            entries.find { it.second < hIndex.h }?.second ?: (hIndex.h - 1)
        }

        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .then(if (onTableClick == null) Modifier else Modifier.clickable { onTableClick() })
        ) {
            rankedEntries.filter { it.second == nextHighestHIndex }.forEach {
                StatRow(it.first, it.second.toString())
            }

            val list = rankedEntries.filter { it.second == hIndex.h }
            if (list.isEmpty()) {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.primary)
            } else {
                list.forEach {
                    StatRow(
                        it.first,
                        it.second.toString(),
                        contentColor = MaterialTheme.colorScheme.secondaryContainer,
                    )
                }
            }

            rankedEntries.filter { it.second == nextLowestHIndex }.forEach {
                StatRow(it.first, it.second.toString())
            }
        }
    }
}

@Composable
private fun AdvancedSection(stats: PlayStats) {
    val showAdvanced = stats.gIndex.isValid() ||
            stats.friendless != PlayStats.INVALID_FRIENDLESS ||
            stats.utilization != PlayStats.INVALID_UTILIZATION ||
            stats.cfm != PlayStats.INVALID_CFM

    if (showAdvanced) {
        SectionTitle(stringResource(R.string.title_advanced))
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (stats.gIndex.isValid()) {
                StatRow(
                    label = stringResource(R.string.g_index),
                    value = stats.gIndex.description,
                    helpText = stringResource(R.string.play_stat_game_g_index_info),
                    helpTitle = stringResource(R.string.g_index),
                )
            }
            if (stats.friendless != PlayStats.INVALID_FRIENDLESS) {
                StatRow(
                    label = stringResource(R.string.play_stat_friendless),
                    value = stats.friendless.toString(),
                    helpText = stringResource(R.string.play_stat_friendless_info),
                    helpTitle = stringResource(R.string.play_stat_friendless),
                    helpUrl = "https://extstats.drfriendless.com",
                )
            }
            if (stats.utilization != PlayStats.INVALID_UTILIZATION) {
                StatRow(
                    label = stringResource(R.string.play_stat_utilization),
                    value = stats.utilization.asPercentage(),
                    helpText = stringResource(R.string.play_stat_utilization_info),
                    helpTitle = stringResource(R.string.play_stat_utilization),
                )
            }
            if (stats.cfm != PlayStats.INVALID_CFM) {
                StatRow(
                    label = stringResource(R.string.play_stat_cfm),
                    value = "%.2f".format(stats.cfm),
                    helpText = stringResource(R.string.play_stat_cfm_info),
                    helpTitle = stringResource(R.string.play_stat_cfm),
                    helpUrl = "https://extstats.drfriendless.com/",
                )
            }
        }
    }
}

@Composable
private fun CollectionStatusWarning(onModifyClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.play_stat_collection_status),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.width(8.dp))
        Button(onClick = onModifyClick) {
            Text(stringResource(R.string.modify))
        }
    }
}

@Composable
private fun AccuracyInfo(
    includeIncomplete: Boolean,
    includeExpansions: Boolean,
    includeAccessories: Boolean,
    onEditClick: () -> Unit,
) {
    val locale = LocalLocale.current.platformLocale
    val incompleteMsg = stringResource(R.string.incomplete_plays)
    val expansionsMsg = stringResource(R.string.expansions)
    val accessoriesMsg = stringResource(R.string.accessories)
    val orMsg = stringResource(R.string.or)

    val formattedAccuracy = remember(includeIncomplete, includeExpansions, includeAccessories, locale) {
        val messages = mutableListOf<String>()
        if (!includeIncomplete) messages.add(incompleteMsg.lowercase(locale))
        if (!includeExpansions) messages.add(expansionsMsg.lowercase(locale))
        if (!includeAccessories) messages.add(accessoriesMsg.lowercase(locale))

        if (messages.isEmpty()) "" else messages.formatList(orMsg.lowercase(locale))
    }

    if (formattedAccuracy.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.play_stat_accuracy, formattedAccuracy),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.width(8.dp))
            OutlinedButton(onClick = onEditClick) {
                Text(stringResource(R.string.edit))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 24.dp, bottom = 4.dp)
    )
}

@Composable
private fun MaybeStatRow(@StringRes labelResId: Int, value: Int) {
    if (value > 0) {
        StatRow(stringResource(labelResId), value.toString())
    }
}

@Composable
private fun StatRow(
    label: String,
    value: String,
    contentColor: Color = Color.Transparent,
    onInfoClick: (() -> Unit)? = null,
    helpText: String? = null,
    helpTitle: String? = null,
    helpUrl: String? = null,
) {
    Surface(color = contentColor) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (onInfoClick == null) Modifier else Modifier.clickable { onInfoClick() })
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .width(60.dp)
                    .alignByBaseline(),
                textAlign = TextAlign.End,
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .alignByBaseline()
                )
                if (!helpText.isNullOrBlank()) {
                    val context = LocalContext.current
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                        tooltip = {
                            RichTooltip(
                                title = {
                                    helpTitle?.let {
                                        Text(it)
                                    }
                                },
                                action = {
                                    helpUrl?.let {
                                        Button(onClick = { context.link(it) }) {
                                            Text(stringResource(R.string.more))
                                        }
                                    }
                                },
                            ) {
                                Text(helpText)
                            }
                        },
                        state = rememberTooltipState(isPersistent = true)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.help_24px),
                            contentDescription = stringResource(R.string.help_title),
                            modifier = Modifier
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayStatsPreview() {
    BggAppTheme {
        val mockPlays = runBlocking {
            PlayStats.fromList(
                listOf(
                    //GameForPlayStats(1, "Gloomhaven", 15, 1, true),
                    GameForPlayStats(2, "Pandemic", 10, 100, true),
                    GameForPlayStats(3, "Catan", 5, 500, true),
                    GameForPlayStats(4, "Brass: Birmingham", 2, 2, true)
                ),
                4
            )
        }
        val mockPlayers = runBlocking {
            PlayerStats.fromList(
                listOf(
                    Player(name = "Chris", username = "chris", playCount = 20),
                    Player(name = "Alice", username = "alice", playCount = 15),
                    Player(name = "Bob", username = "bob", playCount = 10)
                )
            )
        }

        PlayStatsContent(
            plays = mockPlays,
            players = mockPlayers,
            includeIncomplete = false,
            includeExpansions = true,
            includeAccessories = false,
            isOwnedSynced = true,
            isPlayedSynced = false,
        )
    }
}
