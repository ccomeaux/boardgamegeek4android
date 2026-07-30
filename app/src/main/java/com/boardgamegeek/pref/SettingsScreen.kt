package com.boardgamegeek.pref

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.mappers.mapToEnum
import com.boardgamegeek.mappers.mapToPreference
import com.boardgamegeek.model.CollectionStatus
import com.boardgamegeek.ui.theme.BggAppTheme

sealed interface SettingsDestination {
    data object Main : SettingsDestination
    data object Sync : SettingsDestination
    data object Log : SettingsDestination
    data object Advanced : SettingsDestination
}

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    initialDestination: SettingsDestination = SettingsDestination.Main,
    onBack: () -> Unit,
    onSyncStatusChanged: () -> Unit,
    onPlaysSyncChanged: () -> Unit,
    onBuddiesSyncChanged: () -> Unit,
) {
    var currentDestination by remember { mutableStateOf(initialDestination) }

    AnimatedContent(
        targetState = currentDestination,
        transitionSpec = {
            if (targetState != SettingsDestination.Main) {
                // Forward navigation (to sub-screen): Slide in from right, slide out left
                slideInHorizontally { it } + fadeIn() togetherWith
                        slideOutHorizontally { -it / 2 } + fadeOut()
            } else {
                // Backward navigation (back to main): Slide in from left, slide out right
                slideInHorizontally { -it / 2 } + fadeIn() togetherWith
                        slideOutHorizontally { it } + fadeOut()
            }
        },
        label = "SettingsDestinationTransition",
        modifier = modifier
    ) { destination ->
        when (destination) {
            SettingsDestination.Main -> MainSettingsScreen(
                onNavigate = { key ->
                    when (key) {
                        "com.boardgamegeek.prefs.SYNC" -> currentDestination = SettingsDestination.Sync
                        "com.boardgamegeek.prefs.LOG" -> currentDestination = SettingsDestination.Log
                        "com.boardgamegeek.prefs.ADVANCED" -> currentDestination = SettingsDestination.Advanced
                        else -> {}
                    }
                },
                onBack = onBack
            )
            SettingsDestination.Sync -> SyncSettingsScreen(
                onBack = { currentDestination = SettingsDestination.Main },
                onSyncStatusChanged = onSyncStatusChanged,
                onPlaysSyncChanged = onPlaysSyncChanged,
                onBuddiesSyncChanged = onBuddiesSyncChanged
            )
            SettingsDestination.Log -> LogSettingsScreen(
                onBack = { currentDestination = SettingsDestination.Main }
            )
            SettingsDestination.Advanced -> AdvancedSettingsScreen(
                onBack = { currentDestination = SettingsDestination.Main }
            )
        }
    }
}

@Composable
internal fun MainSettingsScreen(
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        item {
            PreferenceHeaderItem(
                icon = painterResource(R.drawable.sync_24px),
                title = stringResource(R.string.pref_sync),
                summary = stringResource(R.string.pref_sync_summary),
                onClick = { onNavigate("com.boardgamegeek.prefs.SYNC") }
            )
        }
        item {
            PreferenceHeaderItem(
                icon = painterResource(R.drawable.plays_24px),
                title = stringResource(R.string.pref_log),
                summary = stringResource(R.string.pref_log_summary),
                onClick = { onNavigate("com.boardgamegeek.prefs.LOG") }
            )
        }
        item {
            PreferenceHeaderItem(
                icon = painterResource(R.drawable.ic_baseline_warning_24),
                title = stringResource(R.string.pref_advanced),
                summary = stringResource(R.string.pref_advanced_summary),
                onClick = { onNavigate("com.boardgamegeek.prefs.ADVANCED") }
            )
        }
    }
}

@Composable
internal fun SyncSettingsScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onSyncStatusChanged: () -> Unit = {},
    onPlaysSyncChanged: () -> Unit = {},
    onBuddiesSyncChanged: () -> Unit = {},
) {
    val context = LocalContext.current
    val prefs = remember { context.preferences() }

    var syncPlays by rememberPreferenceState("syncPlays", false) { onPlaysSyncChanged() }
    var syncBuddies by rememberPreferenceState("syncBuddies", false) { onBuddiesSyncChanged() }
    var syncUploads by rememberPreferenceState("sync_uploads", true)
    var syncErrors by rememberPreferenceState("sync_errors", false)
    var syncOnlyCharging by rememberPreferenceState("sync_only_charging", false)
    var syncOnlyWifi by rememberPreferenceState("sync_only_wifi", false)

    var showStatusDialog by remember { mutableStateOf(false) }
    var syncStatuses by remember { mutableStateOf(prefs.getSyncStatuses()) }

    val stringStatusMap = remember { context.createStatusMap() }

    val statusSummary = remember(syncStatuses) {
        if (syncStatuses.isEmpty()) {
            null
        } else {
            stringStatusMap.filter { it.key in syncStatuses.map { s -> s.mapToPreference() } }.map { it.value }.joinToString()
        }
    } ?: stringResource(R.string.pref_list_empty)

    BackHandler { onBack() }
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            PreferenceCategoryHeader(title = stringResource(R.string.pref_sync_group_what))
        }
        item {
            PreferenceClickableItem(
                title = stringResource(R.string.pref_sync_statuses),
                summary = statusSummary,
                onClick = { showStatusDialog = true }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_sync_plays),
                checked = syncPlays,
                onCheckedChange = { syncPlays = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_sync_buddies),
                checked = syncBuddies,
                onCheckedChange = { syncBuddies = it }
            )
        }
        item {
            PreferenceCategoryHeader(title = stringResource(R.string.pref_sync_group_how))
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_sync_upload),
                checked = syncUploads,
                onCheckedChange = { syncUploads = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_sync_errors),
                checked = syncErrors,
                onCheckedChange = { syncErrors = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_sync_only_charging),
                checked = syncOnlyCharging,
                onCheckedChange = { syncOnlyCharging = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_sync_only_wifi),
                checked = syncOnlyWifi,
                onCheckedChange = { syncOnlyWifi = it }
            )
        }
    }

    if (showStatusDialog) {
        MultiSelectPreferenceDialog(
            title = stringResource(R.string.pref_sync_statuses),
            statusMap = stringStatusMap,
            selectedStatuses = syncStatuses,
            onDismiss = { showStatusDialog = false },
            onConfirm = { newSelected ->
                syncStatuses = newSelected
                val stringSet = newSelected.map { it.mapToPreference() }.toSet()
                prefs.edit { putStringSet("sync_statuses", stringSet) }
                showStatusDialog = false
                onSyncStatusChanged()
            }
        )
    }
}

@Composable
internal fun LogSettingsScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    val playTypes = stringArrayResource(R.array.pref_play_log_type)
    val playTypeValues = stringArrayResource(R.array.pref_play_log_type_values)

    var currentPlayType by rememberPreferenceState("logPlayType", playTypeValues.firstOrNull() ?: "")
    var logEditPlayer by rememberPreferenceState("logEditPlayer", false)
    var logPlayLocation by rememberPreferenceState("logPlayLocation", false)
    var logPlayLength by rememberPreferenceState("logPlayLength", false)
    var logPlayQuantity by rememberPreferenceState("logPlayQuantity", false)
    var logPlayIncomplete by rememberPreferenceState("logPlayIncomplete", false)
    var logPlayNoWinStats by rememberPreferenceState("logPlayNoWinStats", false)
    var logPlayComments by rememberPreferenceState("logPlayComments", false)
    var logPlayPlayerList by rememberPreferenceState("logPlayPlayerList", true)

    var logPlayerTeamColor by rememberPreferenceState("logPlayerTeamColor", false)
    var logPlayerPosition by rememberPreferenceState("logPlayerPosition", false)
    var logPlayerScore by rememberPreferenceState("logPlayerScore", false)
    var logPlayerRating by rememberPreferenceState("logPlayerRating", false)
    var logPlayerNew by rememberPreferenceState("logPlayerNew", false)
    var logPlayerWin by rememberPreferenceState("logPlayerWin", false)

    var logPlayStatsIncomplete by rememberPreferenceState("logPlayStatsIncomplete", false)
    var logPlayStatsExpansions by rememberPreferenceState("logPlayStatsExpansions", false)
    var logPlayStatsAccessories by rememberPreferenceState("logPlayStatsAccessories", false)

    var showPlayTypeDialog by remember { mutableStateOf(false) }

    val currentPlayTypeLabel = remember(currentPlayType) {
        val index = playTypeValues.indexOf(currentPlayType)
        if (index >= 0 && index < playTypes.size) playTypes[index] else playTypes.firstOrNull() ?: ""
    }

    BackHandler { onBack() }
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        item {
            PreferenceClickableItem(
                title = stringResource(R.string.pref_log_play_type),
                summary = currentPlayTypeLabel,
                onClick = { showPlayTypeDialog = true }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_edit_player),
                checked = logEditPlayer,
                onCheckedChange = { logEditPlayer = it }
            )
        }
        item {
            PreferenceCategoryHeader(title = stringResource(R.string.pref_general))
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_location),
                checked = logPlayLocation,
                onCheckedChange = { logPlayLocation = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_length),
                checked = logPlayLength,
                onCheckedChange = { logPlayLength = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_quantity),
                checked = logPlayQuantity,
                onCheckedChange = { logPlayQuantity = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_incomplete),
                checked = logPlayIncomplete,
                onCheckedChange = { logPlayIncomplete = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_no_win_stats),
                checked = logPlayNoWinStats,
                onCheckedChange = { logPlayNoWinStats = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_comments),
                checked = logPlayComments,
                onCheckedChange = { logPlayComments = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_play_players),
                checked = logPlayPlayerList,
                onCheckedChange = { logPlayPlayerList = it }
            )
        }
        item {
            PreferenceCategoryHeader(title = stringResource(R.string.pref_player_settings))
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_player_team_color),
                checked = logPlayerTeamColor,
                onCheckedChange = { logPlayerTeamColor = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_player_position),
                checked = logPlayerPosition,
                onCheckedChange = { logPlayerPosition = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_player_score),
                checked = logPlayerScore,
                onCheckedChange = { logPlayerScore = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_player_rating),
                checked = logPlayerRating,
                onCheckedChange = { logPlayerRating = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_player_new),
                checked = logPlayerNew,
                onCheckedChange = { logPlayerNew = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_player_win),
                checked = logPlayerWin,
                onCheckedChange = { logPlayerWin = it }
            )
        }
        item {
            PreferenceCategoryHeader(title = stringResource(R.string.pref_stats))
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_stats_incomplete),
                checked = logPlayStatsIncomplete,
                onCheckedChange = { logPlayStatsIncomplete = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_stats_expansions),
                checked = logPlayStatsExpansions,
                onCheckedChange = { logPlayStatsExpansions = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_log_stats_accessories),
                checked = logPlayStatsAccessories,
                onCheckedChange = { logPlayStatsAccessories = it }
            )
        }
    }

    if (showPlayTypeDialog) {
        AlertDialog(
            onDismissRequest = { showPlayTypeDialog = false },
            title = { Text(stringResource(R.string.pref_log_play_type)) },
            text = {
                Column {
                    playTypes.forEachIndexed { index, label ->
                        val value = playTypeValues[index]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    currentPlayType = value
                                    showPlayTypeDialog = false
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentPlayType == value,
                                onClick = {
                                    currentPlayType = value
                                    showPlayTypeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlayTypeDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}

@Composable
internal fun AdvancedSettingsScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
) {
    var advancedForumDates by rememberPreferenceState("advancedForumDates", false)
    var hapticFeedback by rememberPreferenceState("haptic_feedback", true)

    BackHandler { onBack() }
    LazyColumn(
        modifier = modifier.fillMaxSize()
    ) {
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_advanced_forum_dates),
                summary = if (advancedForumDates) stringResource(R.string.pref_advanced_forum_dates_on) else stringResource(R.string.pref_advanced_forum_dates_off),
                checked = advancedForumDates,
                onCheckedChange = { advancedForumDates = it }
            )
        }
        item {
            PreferenceSwitchItem(
                title = stringResource(R.string.pref_advanced_haptic_feedback),
                summary = stringResource(R.string.pref_advanced_haptic_feedback_summary),
                checked = hapticFeedback,
                onCheckedChange = { hapticFeedback = it }
            )
        }
    }
}

@Composable
private fun PreferenceHeaderItem(
    icon: Painter,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(text = summary, style = MaterialTheme.typography.bodyMedium) },
        leadingContent = {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
        },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun PreferenceClickableItem(
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = { Text(text = summary, style = MaterialTheme.typography.bodyMedium) },
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun PreferenceSwitchItem(
    title: String,
    summary: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(text = title, style = MaterialTheme.typography.titleMedium) },
        supportingContent = summary?.let { { Text(text = it, style = MaterialTheme.typography.bodyMedium) } },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null
            )
        },
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    )
}

@Composable
private fun PreferenceCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    )
}

@Composable
private fun MultiSelectPreferenceDialog(
    title: String,
    statusMap: Map<String, String>,
    selectedStatuses: Set<CollectionStatus>,
    onDismiss: () -> Unit,
    onConfirm: (Set<CollectionStatus>) -> Unit
) {
    val selectedValues = remember {
        mutableStateOf(selectedStatuses.map { it.mapToPreference() }.toSet())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn {
                statusMap.forEach { (value, label) ->
                    item(key = value) {
                        val isChecked = selectedValues.value.contains(value)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .toggleable(
                                    value = isChecked,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        selectedValues.value = if (checked) {
                                            selectedValues.value + value
                                        } else {
                                            selectedValues.value - value
                                        }
                                    }
                                )
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = label)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onConfirm(selectedValues.value.map { it.mapToEnum() }.toSet())
            }) {
                Text(stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

@Composable
private inline fun <reified T : Any> rememberPreferenceState(
    key: String,
    defaultValue: T,
    crossinline onChanged: (T) -> Unit = {}
): MutableState<T> {
    val context = LocalContext.current
    val prefs = remember { context.preferences() }
    val state = remember { mutableStateOf(prefs[key, defaultValue] ?: defaultValue) }

    return remember {
        object : MutableState<T> {
            override var value: T
                get() = state.value
                set(newValue) {
                    if (state.value != newValue) {
                        state.value = newValue
                        prefs[key] = newValue
                        onChanged(newValue)
                    }
                }

            override fun component1(): T = value
            override fun component2(): (T) -> Unit = { value = it }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainSettingsScreenPreview() {
    BggAppTheme {
        Surface {
            MainSettingsScreen(onNavigate = {}, onBack = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SyncSettingsScreenPreview() {
    BggAppTheme {
        Surface {
            SyncSettingsScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
fun LogSettingsScreenPreview() {
    BggAppTheme {
        Surface {
            LogSettingsScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AdvancedSettingsScreenPreview() {
    BggAppTheme {
        Surface {
            AdvancedSettingsScreen()
        }
    }
}
