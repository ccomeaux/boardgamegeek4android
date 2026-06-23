@file:OptIn(ExperimentalCoilApi::class)

package com.boardgamegeek.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.useExistingImageAsPlaceholder
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.Play
import com.boardgamegeek.model.PlayPlayer
import com.boardgamegeek.provider.BggContract.Companion.INVALID_ID
import com.boardgamegeek.ui.compose.BggLoadingIndicatorBox
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.Drawer
import com.boardgamegeek.ui.compose.EmptyContent
import com.boardgamegeek.ui.compose.PullToRefreshBox
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.PlayViewModel
import com.boardgamegeek.util.XmlApiMarkupConverter
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private val rowHeight = 36.dp

@AndroidEntryPoint
class PlayActivity : BaseActivity() {
    private val viewModel by viewModels<PlayViewModel>()
    private var hasBeenNotified = false

    enum class DialogType {
        ConfirmDiscard,
        ConfirmDelete,
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasBeenNotified = savedInstanceState?.getBoolean(KEY_HAS_BEEN_NOTIFIED) ?: false

        val internalId = intent.getLongExtra(KEY_ID, INVALID_ID.toLong())

        if (savedInstanceState == null) {
            firebaseAnalytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "Play")
                param(FirebaseAnalytics.Param.ITEM_ID, internalId.toString())
            }
        }

        viewModel.setId(internalId)

        setContent {
            val play by viewModel.play.observeAsState()
            val errorMessage by viewModel.errorMessage.observeAsState()

            val snackbarHostState = remember { SnackbarHostState() }
            var dialogType by remember { mutableStateOf<DialogType?>(null) }
            val context = LocalContext.current

            LaunchedEffect(play) {
                maybeShowNotification(play)
            }
            LaunchedEffect(errorMessage) {
                errorMessage?.getContentIfNotHandled()?.let { error ->
                    snackbarHostState.showSnackbar(error, duration = SnackbarDuration.Long)
                }
            }
            BggAppTheme {
                Drawer {
                    Scaffold(
                        topBar = {
                            PlayTopBar(
                                play = play,
                                onUpClick = {
                                    context.startActivity(context.intentFor<PlaysActivity>().clearTop())
                                    finish()
                                },
                                onDiscard = {
                                    dialogType = DialogType.ConfirmDiscard
                                },
                                onEdit = {
                                    play?.let {
                                        logDataManipulationAction("Edit", it)
                                        LogPlayActivity.editPlay(context, it)
                                    }
                                },
                                onSend = {
                                    logDataManipulationAction("Send", play)
                                    viewModel.send()
                                },
                                onDelete = {
                                    dialogType = DialogType.ConfirmDelete
                                },
                                onRematch = {
                                    play?.let {
                                        logDataManipulationAction("Rematch", it)
                                        LogPlayActivity.rematch(context, it)
                                        finish()
                                    }
                                },
                                onChangeGame = {
                                    play?.let {
                                        logDataManipulationAction("ChangeGame", it)
                                        PlayGameChangeActivity.start(context, it.internalId)
                                        finish()
                                    }
                                },
                                onShare = {
                                    play?.let {
                                        sharePlay(it)
                                    }
                                }
                            )
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { contentPadding ->
                        val play by viewModel.play.observeAsState()
                        val isRefreshing by viewModel.isRefreshing.observeAsState(false)
                        PlayScreen(
                            play = play,
                            isRefreshing = isRefreshing,
                            internalId = internalId,
                            contentPadding = contentPadding,
                            onRefresh = { viewModel.refresh() },
                            onGameClick = { gameId: Int, gameName: String ->
                                GameActivity.start(context, gameId, gameName)
                            },
                            onTimerEndClick = { id: Long, gId: Int, gName: String, imgUrl: String ->
                                LogPlayActivity.endPlay(context, id, gId, gName, imgUrl)
                            },
                            onPlayerClick = { username: String, name: String ->
                                BuddyActivity.start(context, username, name)
                            },
                        )
                    }
                }
                dialogType?.let {
                    when (it) {
                        DialogType.ConfirmDiscard -> {
                            AlertDialog(
                                onDismissRequest = { dialogType = null },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            logDataManipulationAction("Discard", play)
                                            viewModel.discard()
                                        },
                                    ) {
                                        Text(stringResource(R.string.discard))
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { dialogType = null }) { Text(stringResource(R.string.cancel)) }
                                },
                                title = { Text(text = stringResource(R.string.confirm_discard_title)) },
                                text = {
                                    Text(stringResource(R.string.confirm_discard_play_text))
                                },
                            )
                        }
                        DialogType.ConfirmDelete -> {
                            AlertDialog(
                                onDismissRequest = { dialogType = null },
                                confirmButton = {
                                    TextButton(
                                        onClick = {
                                            if (play?.hasStarted() == true) cancelNotification(
                                                TAG_PLAY_TIMER,
                                                play?.internalId ?: INVALID_ID.toLong()
                                            )
                                            logDataManipulationAction("Delete", play)
                                            viewModel.delete()
                                            finish()
                                        },
                                    ) {
                                        Text(stringResource(R.string.delete))
                                    }
                                },
                                dismissButton = {
                                    TextButton(onClick = { dialogType = null }) { Text(stringResource(R.string.cancel)) }
                                },
                                title = { Text(text = stringResource(R.string.confirm_delete_play_title)) },
                                text = {
                                    Text(stringResource(R.string.confirm_delete_play_text))
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // TODO move this to the view model
        outState.putBoolean(KEY_HAS_BEEN_NOTIFIED, hasBeenNotified)
    }

    private fun maybeShowNotification(play: Play?) {
        play?.let {
            if (it.hasStarted() && !hasBeenNotified) {
                launchPlayingNotification(
                    it.internalId,
                    it.gameName,
                    it.location,
                    it.playerCount,
                    it.startTime,
                    it.heroImageUrl,
                )
                hasBeenNotified = true
            }
        }
    }

    private fun logDataManipulationAction(action: String, play: Play?) {
        firebaseAnalytics.logEvent("DataManipulation") {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "Play")
            param("Action", action)
            param("GameName", play?.gameName.orEmpty())
        }
    }

    private fun sharePlay(play: Play) {
        val subject = getString(R.string.play_description_game_segment, play.gameName) + getString(
            R.string.play_description_date_segment,
            play.dateInMillis.formatDateTime(this)
        )
        val sb = StringBuilder()
        sb.append(getString(R.string.play_description_game_segment, play.gameName))
        if (play.dateInMillis != Play.UNKNOWN_DATE) sb.append(
            getString(
                R.string.play_description_date_segment,
                play.dateInMillis.formatDateTime(
                    this,
                    DateUtils.FORMAT_SHOW_YEAR or DateUtils.FORMAT_SHOW_WEEKDAY or DateUtils.FORMAT_ABBREV_ALL
                )
            )
        )
        if (play.quantity > 1) sb.append(
            resources.getQuantityString(
                R.plurals.play_description_quantity_segment,
                play.quantity,
                play.quantity
            )
        )
        if (play.location.isNotBlank()) sb.append(getString(R.string.play_description_location_segment, play.location))
        if (play.length > 0) sb.append(getString(R.string.play_description_length_segment, play.length.asTime()))
        if (play.players.isNotEmpty()) {
            sb.append(" ").append(getString(R.string.with))
            if (play.arePlayersCustomSorted()) {
                for (player in play.players) {
                    sb.append("\n").append(describePlayer(player))
                }
            } else {
                for (i in play.sortedPlayers.indices) {
                    play.getPlayerAtSeat(i + 1)?.let { player ->
                        sb.append("\n").append(describePlayer(player))
                    }
                }
            }
        }
        if (play.comments.isNotBlank()) {
            sb.append("\n\n").append(play.comments)
        }
        if (play.playId > 0) {
            sb.append("\n\n").append(getString(R.string.play_description_play_url_segment, play.playId.toString()).trim())
        } else {
            sb.append("\n\n").append(getString(R.string.play_description_game_url_segment, play.gameId.toString()).trim())
        }
        val text = sb.toString()
        share(subject, text, R.string.share_play_title)
        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SHARE) {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "Play")
            param(FirebaseAnalytics.Param.ITEM_ID, play.playId.toString())
            param(FirebaseAnalytics.Param.ITEM_NAME, subject)
        }
    }

    private fun describePlayer(player: PlayPlayer): String {
        val sb = StringBuilder()
        if (player.seat != PlayPlayer.SEAT_UNKNOWN) sb.append(getString(R.string.player_description_starting_position_segment, player.seat))
        sb.append(player.name)
        if (player.username.isNotEmpty()) sb.append(getString(R.string.player_description_username_segment, player.username))
        if (player.isNew) sb.append(getString(R.string.player_description_new_segment))
        if (player.color.isNotBlank()) sb.append(getString(R.string.player_description_color_segment, player.color))
        if (player.score.isNotBlank()) sb.append(getString(R.string.player_description_score_segment, player.score))
        if (player.isWin) sb.append(getString(R.string.player_description_win_segment))
        return sb.toString()
    }

    companion object {
        private const val KEY_ID = "ID"
        private const val KEY_HAS_BEEN_NOTIFIED = "HAS_BEEN_NOTIFIED"

        fun start(context: Context, internalId: Long) {
            context.startActivity(createIntent(context, internalId))
        }

        fun createIntent(context: Context, internalId: Long): Intent {
            return context.intentFor<PlayActivity>(KEY_ID to internalId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayTopBar(
    play: Play?,
    onUpClick: () -> Unit = {},
    onDiscard: () -> Unit = {},
    onEdit: () -> Unit = {},
    onSend: () -> Unit = {},
    onDelete: () -> Unit = {},
    onRematch: () -> Unit = {},
    onChangeGame: () -> Unit = {},
    onShare: () -> Unit = {},
) {
    var overflowMenuExpanded by remember { mutableStateOf(false) }

    TopAppBar(
        title = { Text(text = stringResource(R.string.title_play)) },
        navigationIcon = { UpAppBarAction(onUpClick) },
        actions = {
            if (play != null) {
                IconButton(onClick = { overflowMenuExpanded = true }) {
                    Icon(painterResource(R.drawable.overflow_menu_24px), contentDescription = stringResource(R.string.more))
                }
                DropdownMenu(
                    expanded = overflowMenuExpanded,
                    onDismissRequest = { overflowMenuExpanded = false }
                ) {
                    if ((play.playId != INVALID_ID) && (play.dirtyTimestamp > 0L)) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_discard_changes)) },
                            onClick = {
                                overflowMenuExpanded = false
                                onDiscard()
                            },
                            leadingIcon = { Icon(painterResource(R.drawable.undo_24px), null) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_edit)) },
                        onClick = {
                            overflowMenuExpanded = false
                            onEdit()
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.edit_24px), stringResource(R.string.menu_edit)) }
                    )
                    if (play.dirtyTimestamp > 0L) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.send)) },
                            onClick = {
                                overflowMenuExpanded = false
                                onSend()
                            },
                            leadingIcon = { Icon(painterResource(R.drawable.send_24px), stringResource(R.string.send)) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_delete)) },
                        onClick = {
                            overflowMenuExpanded = false
                            onDelete()
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.delete_24px), stringResource(R.string.menu_delete)) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.rematch)) },
                        onClick = {
                            overflowMenuExpanded = false
                            onRematch()
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.rematch_24px), stringResource(R.string.rematch)) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_change_game)) },
                        onClick = {
                            overflowMenuExpanded = false
                            onChangeGame()
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.change_circle_24px), stringResource(R.string.menu_change_game)) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_share)) },
                        onClick = {
                            overflowMenuExpanded = false
                            onShare()
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.share_24px), stringResource(R.string.menu_share)) }
                    )
                }
            }
        }
    )
}

@Preview
@Composable
private fun PlayTopBarPreview() {
    BggAppTheme {
        PlayTopBar(
            play = Play(
                gameId = 1,
                gameName = "Kathmandu",
                dateInMillis = 0L,
                playId = 12345,
                dirtyTimestamp = 1L
            ),
        )
    }
}

@Composable
fun PlayScreen(
    play: Play?,
    isRefreshing: Boolean,
    internalId: Long,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onRefresh: () -> Unit = {},
    onGameClick: (Int, String) -> Unit = { _, _ -> },
    onTimerEndClick: (Long, Int, String, String) -> Unit = { _, _, _, _ -> },
    onPlayerClick: (String, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val markupConverter = remember { XmlApiMarkupConverter(context) }

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        if (play == null) {
            if (isRefreshing) {
                BggLoadingIndicatorBox(
                    Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                ) {
                    EmptyContent(
                        text = stringResource(R.string.empty_play, internalId),
                        iconPainter = painterResource(R.drawable.log_play_24px),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
                    )
                }
            }
        } else {
            PlayContent(
                play = play,
                markupConverter = markupConverter,
                contentPadding = contentPadding,
                onGameClick = onGameClick,
                onTimerEndClick = onTimerEndClick,
                onPlayerClick = onPlayerClick
            )
        }
    }
}

@Composable
private fun PlayContent(
    play: Play,
    markupConverter: XmlApiMarkupConverter,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    onGameClick: (Int, String) -> Unit = { _, _ -> },
    onTimerEndClick: (Long, Int, String, String) -> Unit = { _, _, _, _ -> },
    onPlayerClick: (String, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 16.dp),
        contentPadding = contentPadding,
    ) {
        val horizontalPadding = Modifier.padding(horizontal = 16.dp)
        item {
            // TODO the image should load with without showing, then show once loaded successfully; hiding it now will cause it to not load
            var showImage by remember { mutableStateOf(true) }
            AnimatedVisibility(
                showImage,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                // TODO add a scrim and move the game name on top of the image?
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(play.robustHeroImageUrl)
                        .useExistingImageAsPlaceholder(true)
                        .crossfade(true)
                        .allowHardware(false)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    error = painterResource(id = R.drawable.thumbnail_image_empty),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 128.dp)
                        .clickable(onClick = { ImageActivity.start(context, play.imageUrl) }),
                    onSuccess = { showImage = true },
                    onError = { showImage = false },
                )
            }
            Text(
                text = play.gameName,
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 2,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .then(horizontalPadding)
                    .clickable { onGameClick(play.gameId, play.gameName) },
            )
        }

        item {
            PlayDetailRow(label = stringResource(R.string.on), value = play.dateForDisplay(context).toString())

            if (play.location.isNotBlank()) {
                PlayDetailRow(label = stringResource(R.string.at), value = play.location)
            }

            if (play.length > 0) {
                PlayDetailRow(label = stringResource(R.string.for_), value = play.length.asMinutes(context))
            } else if (play.hasStarted()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(min = rowHeight),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.for_),
                        modifier = Modifier.width(48.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(16.dp))
                    TimerText(startTime = play.startTime)
                    Spacer(Modifier.weight(1f))
                    FilledTonalButton(
                        onClick = {
                            onTimerEndClick(play.internalId, play.gameId, play.gameName, play.robustHeroImageUrl)
                        }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.timer_off_24px),
                            contentDescription = stringResource(R.string.timer)
                        )
                    }
                }
            }

            if (play.quantity > 1) {
                PlayDetailRow(value = pluralStringResource(R.plurals.times_suffix, play.quantity, play.quantity))
            }

            if (play.incomplete) {
                PlayDetailRow(value = stringResource(R.string.incomplete))
            }

            if (play.noWinStats) {
                PlayDetailRow(value = stringResource(R.string.noWinStats))
            }

            if (play.comments.isNotBlank()) {
                SubHeader(stringResource(R.string.comments), horizontalPadding)
                Text(
                    // TODO move markupConvert to mapper
                    text = AnnotatedString.fromHtml(markupConverter.toHtml(play.comments, prewrap = false)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = horizontalPadding.padding(bottom = 8.dp)
                )
            }

            if (play.players.isNotEmpty()) {
                SubHeader(stringResource(R.string.title_players), horizontalPadding)
            }
        }

        items(play.sortedPlayers) { player ->
            PlayerItem(player = player, horizontalPadding, onClick = { onPlayerClick(player.username, player.name) })
        }

        item {
            if (play.deleteTimestamp > 0) {
                TimestampText(play.deleteTimestamp, stringResource(R.string.delete_pending_prefix), modifier = horizontalPadding)
            } else if (play.updateTimestamp > 0) {
                TimestampText(play.updateTimestamp, stringResource(R.string.update_pending_prefix), modifier = horizontalPadding)
            } else if (play.dirtyTimestamp > 0) {
                val prefixRes = if (play.isSynced) R.string.editing_prefix else R.string.draft_prefix
                TimestampText(timestamp = play.dirtyTimestamp, format = stringResource(prefixRes), modifier = horizontalPadding)
            }
            if (play.playId > 0) {
                Text(
                    text = stringResource(R.string.play_id_prefix, play.playId.toString()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = horizontalPadding,
                )
            }
            TimestampText(play.syncTimestamp, stringResource(R.string.synced_prefix), modifier = horizontalPadding)
        }
    }
}

@Composable
private fun SubHeader(text: String, modifier: Modifier = Modifier) {
    Spacer(Modifier.height(16.dp))
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
    HorizontalDivider(
        modifier = modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun PlayDetailRow(label: String = "", value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = rowHeight)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.width(48.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(16.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
private fun TimerText(startTime: Long, modifier: Modifier = Modifier) {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(startTime) {
        while (true) {
            delay(1.seconds)
            currentTime = System.currentTimeMillis()
        }
    }
    val elapsed = currentTime - startTime
    AnimatedContent(
        targetState = DateUtils.formatElapsedTime(elapsed / 1000),
        transitionSpec = {
            // other ideas: https://towardsdev.com/5-simple-text-animations-in-jetpack-compose-f35e4ee7bc47
            fadeIn(animationSpec = tween(durationMillis = 250)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 250, delayMillis = (250)))
        },
        contentAlignment = Alignment.Center,
        label = "textChange",
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = 8.dp)
    ) { text ->
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PlayerItem(player: PlayPlayer, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val context = LocalContext.current
    val colorRgb = remember(player.color) { player.color.asColorRgb() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val modifier = Modifier.padding(2.dp)
        if (player.seat != PlayPlayer.SEAT_UNKNOWN) {
            ColorBox(colorRgb = colorRgb, modifier = modifier) { onColor ->
                Text(
                    text = player.startingPosition,
                    color = onColor,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else {
            ColorBox(colorRgb = colorRgb, modifier = modifier)
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            val name = if (player.name.isBlank() && player.username.isBlank()) {
                if (player.seat == PlayPlayer.SEAT_UNKNOWN) stringResource(R.string.title_player)
                else stringResource(R.string.generic_player, player.seat)
            } else {
                player.name.ifBlank { player.username }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (player.isWin) FontWeight.Bold else FontWeight.Normal,
                fontStyle = if (player.isNew) FontStyle.Italic else FontStyle.Normal
            )
            if (player.username.isNotBlank() && player.name.isNotBlank()) {
                Text(
                    text = player.username,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (player.color.isNotBlank() && colorRgb == 0) {
                Text(
                    text = player.color,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (player.rating != 0.0) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                Icon(
                    painter = painterResource(R.drawable.star_rate_24px),
                    contentDescription = stringResource(R.string.rating),
                    tint = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = player.rating.asPersonalRating(context),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }

        if (player.score.isNotBlank()) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                Icon(
                    painter = painterResource(R.drawable.trophy_24px),
                    contentDescription = stringResource(R.string.score),
                    tint = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.size(24.dp)
                )
                val scoreDescription = if (player.numericScore == null) {
                    player.score
                } else {
                    player.numericScore.asScore(context)
                }
                Text(
                    text = scoreDescription,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (player.isWin) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun TimestampText(timestamp: Long, format: String, modifier: Modifier = Modifier, never: String = "") {
    val context = LocalContext.current
    var relativeTimestamp by remember {
        mutableStateOf(never)
    }
    if (timestamp > 0L) {
        LaunchedEffect(timestamp) {
            while (true) {
                relativeTimestamp = String.format(format, timestamp.formatTimestamp(context))
                delay(30.seconds)
            }
        }
    }
    Text(
        relativeTimestamp,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun PlayScreenPreview() {
    BggAppTheme {
        PlayScreen(
            play = samplePlay,
            isRefreshing = true,
            internalId = 123L,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayScreenEmptyPreview() {
    BggAppTheme {
        PlayScreen(
            play = null,
            isRefreshing = false,
            internalId = 123L,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayScreenLoadingPreview() {
    BggAppTheme {
        PlayScreen(
            play = null,
            isRefreshing = true,
            internalId = 123L,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayerItemPreview() {
    BggAppTheme {
        PlayerItem(
            player = samplePlay.players.first(),
        )
    }
}

private val samplePlay = Play(
    playId = 45163,
    gameId = 1,
    gameName = "Kathmandu",
    dateInMillis = 1718610000000L, // Some fixed date
    location = "Home",
    length = 0, // 135
    startTime = System.currentTimeMillis(),
    quantity = 2,
    incomplete = true,
    noWinStats = true,
    comments = "Great session! We finally beat the scenario. [b]Exciting![/b]",
    deleteTimestamp = System.currentTimeMillis(),
    updateTimestamp = 1718620000000L,
    dirtyTimestamp = 1718620000000L,
    syncTimestamp = 1718620000000L,
    _players = listOf(
        PlayPlayer(
            name = "Chris",
            username = "ccomeaux",
            isWin = true,
            score = "100",
            color = "Yellow",
            startingPosition = "1",
            rating = 9.0
        ),
        PlayPlayer(
            name = "Other Player",
            isNew = true,
            score = "80",
            color = "Red",
            startingPosition = "2"
        ),
        PlayPlayer(
            username = "chunky53",
            isNew = false,
            score = "93",
            color = "Lavender",
            startingPosition = "3"
        ),
        PlayPlayer(

        )
    )
)
