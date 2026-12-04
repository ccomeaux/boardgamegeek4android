package com.boardgamegeek.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.format.DateUtils
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.Location
import com.boardgamegeek.model.Play
import com.boardgamegeek.model.PlayPlayer
import com.boardgamegeek.model.Player
import com.boardgamegeek.provider.BggContract.Companion.INVALID_ID
import com.boardgamegeek.ui.compose.BggLoadingIndicatorBox
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.SwipeToDeleteBackground
import com.boardgamegeek.ui.compose.getTextColor
import com.boardgamegeek.ui.dialog.LogPlayPlayerColorPickerDialog
import com.boardgamegeek.ui.dialog.LogPlayPlayerRatingNumberPadDialog
import com.boardgamegeek.ui.dialog.LogPlayPlayerScoreNumberPadDialog
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme
import com.boardgamegeek.ui.viewmodel.LogPlayViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import timber.log.Timber
import java.text.DecimalFormat
import kotlin.time.Duration.Companion.seconds

@AndroidEntryPoint
class LogPlayActivity : BaseActivity() {
    private val viewModel by viewModels<LogPlayViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        var internalId = intent.getLongExtra(KEY_ID, INVALID_ID.toLong())
        val gameId = intent.getIntExtra(KEY_GAME_ID, INVALID_ID)
        val gameName = intent.getStringExtra(KEY_GAME_NAME).orEmpty()
        val heroImageUrl = intent.getStringExtra(KEY_HERO_IMAGE_URL).orEmpty()
        val initialCustomPlayerSort = intent.getBooleanExtra(KEY_CUSTOM_PLAYER_SORT, false)
        val isRequestingToEndPlay = intent.getBooleanExtra(KEY_END_PLAY, false)
        val isRequestingRematch = intent.getBooleanExtra(KEY_REMATCH, false)
        val isChangingGame = intent.getBooleanExtra(KEY_CHANGE_GAME, false)

        Firebase.analytics.logEvent("DataManipulation") {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "Play")
            param("Action", if (internalId == INVALID_ID.toLong()) "Action" else "Edit")
            param("GameName", gameName)
        }

        if (gameId <= 0) {
            val message = getString(R.string.msg_log_play_no_game_id)
            Timber.w(message)
            Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        if (savedInstanceState != null) {
            internalId = savedInstanceState.getLong(KEY_INTERNAL_ID, INVALID_ID.toLong())
        }

        val shouldDeletePlayOnActivityCancel = internalId == INVALID_ID.toLong() || (isRequestingRematch || isChangingGame)

        viewModel.loadPlay(
            internalId = internalId,
            gameId = gameId,
            gameName = gameName,
            isRequestingToEndPlay = isRequestingToEndPlay,
            isRequestingRematch = isRequestingRematch,
            isChangingGame = isChangingGame,
        )

        setContent {
            BggAppTheme {
                LogPlayScreen(
                    viewModel = viewModel,
                    initialInternalId = internalId,
                    gameId = gameId,
                    gameName = gameName,
                    heroImageUrl = heroImageUrl,
                    isRequestingToEndPlay = isRequestingToEndPlay,
                    initialCustomPlayerSort = initialCustomPlayerSort,
                    shouldDeletePlayOnActivityCancel = shouldDeletePlayOnActivityCancel,
                    savedState = savedInstanceState,
                    onSetResultAndFinish = { resultCode ->
                        setResult(resultCode)
                        finish()
                    }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(KEY_INTERNAL_ID, currentInternalId)
        outState.putBoolean(KEY_IS_USER_SHOWING_LOCATION, currentIsUserShowingLocation)
        outState.putBoolean(KEY_IS_USER_SHOWING_LENGTH, currentIsUserShowingLength)
        outState.putBoolean(KEY_IS_USER_SHOWING_QUANTITY, currentIsUserShowingQuantity)
        outState.putBoolean(KEY_IS_USER_SHOWING_INCOMPLETE, currentIsUserShowingIncomplete)
        outState.putBoolean(KEY_IS_USER_SHOWING_NO_WIN_STATS, currentIsUserShowingNoWinStats)
        outState.putBoolean(KEY_IS_USER_SHOWING_COMMENTS, currentIsUserShowingComments)
        outState.putBoolean(KEY_IS_USER_SHOWING_PLAYERS, currentIsUserShowingPlayers)
        outState.putBoolean(KEY_CUSTOM_PLAYER_SORT, currentCustomPlayerSort)
    }

    companion object {
        private const val KEY_ID = "ID"
        private const val KEY_GAME_ID = "GAME_ID"
        private const val KEY_GAME_NAME = "GAME_NAME"
        private const val KEY_HERO_IMAGE_URL = "HERO_IMAGE_URL"
        private const val KEY_CUSTOM_PLAYER_SORT = "CUSTOM_PLAYER_SORT"
        private const val KEY_END_PLAY = "END_PLAY"
        private const val KEY_REMATCH = "REMATCH"
        private const val KEY_CHANGE_GAME = "CHANGE_GAME"
        private const val KEY_INTERNAL_ID = "INTERNAL_ID"
        private const val KEY_IS_USER_SHOWING_LOCATION = "IS_USER_SHOWING_LOCATION"
        private const val KEY_IS_USER_SHOWING_LENGTH = "IS_USER_SHOWING_LENGTH"
        private const val KEY_IS_USER_SHOWING_QUANTITY = "IS_USER_SHOWING_QUANTITY"
        private const val KEY_IS_USER_SHOWING_INCOMPLETE = "IS_USER_SHOWING_INCOMPLETE"
        private const val KEY_IS_USER_SHOWING_NO_WIN_STATS = "IS_USER_SHOWING_NO_WIN_STATS"
        private const val KEY_IS_USER_SHOWING_COMMENTS = "IS_USER_SHOWING_COMMENTS"
        private const val KEY_IS_USER_SHOWING_PLAYERS = "IS_USER_SHOWING_PLAYERS"

        var currentInternalId: Long = INVALID_ID.toLong()
        var currentIsUserShowingLocation: Boolean = false
        var currentIsUserShowingLength: Boolean = false
        var currentIsUserShowingQuantity: Boolean = false
        var currentIsUserShowingIncomplete: Boolean = false
        var currentIsUserShowingNoWinStats: Boolean = false
        var currentIsUserShowingComments: Boolean = false
        var currentIsUserShowingPlayers: Boolean = false
        var currentCustomPlayerSort: Boolean = false

        fun logPlay(
            context: Context,
            gameId: Int,
            gameName: String,
            heroImageUrl: String = "",
            customPlayerSort: Boolean = false,
        ) {
            context.startActivity(
                createIntent(
                    context,
                    INVALID_ID.toLong(),
                    gameId,
                    gameName,
                    heroImageUrl,
                    customPlayerSort
                )
            )
        }

        fun editPlay(
            context: Context,
            play: Play,
        ) {
            context.startActivity(
                createIntent(
                    context,
                    play.internalId,
                    play.gameId,
                    play.gameName,
                    play.heroImageUrl,
                    play.arePlayersCustomSorted()
                )
            )
        }

        fun endPlay(context: Context, internalId: Long, gameId: Int, gameName: String, heroImageUrl: String) {
            context.startActivity(createIntent(context, internalId, gameId, gameName, heroImageUrl, false).also {
                it.putExtra(KEY_END_PLAY, true)
            })
        }

        fun rematch(
            context: Context,
            play: Play
        ) {
            context.startActivity(
                createRematchIntent(
                    context,
                    play.internalId,
                    play.gameId,
                    play.gameName,
                    play.heroImageUrl,
                    play.arePlayersCustomSorted(),
                )
            )
        }

        fun changeGame(
            context: Context,
            internalId: Long,
            gameId: Int,
            gameName: String,
            heroImageUrl: String,
        ) {
            context.startActivity(createIntent(context, internalId, gameId, gameName, heroImageUrl, false).also {
                it.putExtra(KEY_CHANGE_GAME, true)
            })
        }

        fun createRematchIntent(
            context: Context,
            internalId: Long,
            gameId: Int,
            gameName: String,
            heroImageUrl: String,
            customPlayerSort: Boolean,
        ): Intent {
            return createIntent(context, internalId, gameId, gameName, heroImageUrl, customPlayerSort).also {
                it.putExtra(KEY_REMATCH, true)
            }
        }

        private fun createIntent(
            context: Context,
            internalId: Long,
            gameId: Int,
            gameName: String,
            heroImageUrl: String,
            customPlayerSort: Boolean,
        ): Intent {
            return context.intentFor<LogPlayActivity>(
                KEY_ID to internalId,
                KEY_GAME_ID to gameId,
                KEY_GAME_NAME to gameName,
                KEY_HERO_IMAGE_URL to heroImageUrl,
                KEY_CUSTOM_PLAYER_SORT to customPlayerSort,
            )
        }
    }
}

@Composable
fun LogPlayScreen(
    viewModel: LogPlayViewModel,
    initialInternalId: Long,
    gameId: Int,
    gameName: String,
    heroImageUrl: String,
    isRequestingToEndPlay: Boolean,
    initialCustomPlayerSort: Boolean,
    shouldDeletePlayOnActivityCancel: Boolean,
    savedState: Bundle?,
    onSetResultAndFinish: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val isLoading by viewModel.isLoading.observeAsState(false)
    val internalId by viewModel.internalId.observeAsState(initialInternalId)
    val canFinish by viewModel.canFinish.observeAsState(false)
    val dateInMillis by viewModel.dateInMillis.observeAsState()
    val location by viewModel.location.observeAsState("")
    val length by viewModel.length.observeAsState(0)
    val startTime by viewModel.startTime.observeAsState(0L)
    val quantity by viewModel.quantity.observeAsState(1)
    val incomplete by viewModel.incomplete.observeAsState(false)
    val doNotCountWinStats by viewModel.doNotCountWinStats.observeAsState(false)
    val comments by viewModel.comments.observeAsState("")
    val players by viewModel.players.observeAsState(emptyList())
    val customPlayerSort by viewModel.customPlayerSort.observeAsState(initialCustomPlayerSort)
    val gameColors by viewModel.colors.observeAsState(emptyList())
    val locationList by viewModel.locations.observeAsState(emptyList())
    val availablePlayers by viewModel.playersByLocation.observeAsState(emptyList())

    val locationState = rememberTextFieldState(location)
    val lengthState = rememberTextFieldState(if (length > 0) length.toString() else "")
    val quantityState = rememberTextFieldState(quantity.toString())
    val commentsState = rememberTextFieldState(comments)

    LaunchedEffect(location) {
        if (locationState.text.toString() != location) {
            locationState.setTextAndPlaceCursorAtEnd(location)
        }
    }
    LaunchedEffect(locationState.text) {
        viewModel.updateLocation(locationState.text.toString())
    }

    LaunchedEffect(length) {
        val targetText = if (length > 0) length.toString() else ""
        if (lengthState.text.toString() != targetText) {
            lengthState.setTextAndPlaceCursorAtEnd(targetText)
        }
    }
    LaunchedEffect(lengthState.text) {
        viewModel.updateLength(lengthState.text.toString().trim().toIntOrNull() ?: 0)
    }

    LaunchedEffect(quantity) {
        val targetText = quantity.toString()
        if (quantityState.text.toString() != targetText) {
            quantityState.setTextAndPlaceCursorAtEnd(targetText)
        }
    }
    LaunchedEffect(quantityState.text) {
        viewModel.updateQuantity(quantityState.text.toString().trim().toIntOrNull())
    }

    LaunchedEffect(comments) {
        if (commentsState.text.toString() != comments) {
            commentsState.setTextAndPlaceCursorAtEnd(comments)
        }
    }
    LaunchedEffect(commentsState.text) {
        viewModel.updateComments(commentsState.text.toString())
    }

    var isUserShowingLocation by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_LOCATION", false) ?: false)
    }
    var isUserShowingLength by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_LENGTH", false) ?: false)
    }
    var isUserShowingQuantity by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_QUANTITY", false) ?: false)
    }
    var isUserShowingIncomplete by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_INCOMPLETE", false) ?: false)
    }
    var isUserShowingNoWinStats by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_NO_WIN_STATS", false) ?: false)
    }
    var isUserShowingComments by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_COMMENTS", false) ?: false)
    }
    var isUserShowingPlayers by rememberSaveable {
        mutableStateOf(savedState?.getBoolean("IS_USER_SHOWING_PLAYERS", false) ?: false)
    }

    var fabColorInt by remember { mutableIntStateOf(ContextCompat.getColor(context, R.color.accent)) }
    var shouldSaveOnPause by remember { mutableStateOf(true) }
    var isLaunchingActivity by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    // Dialog Visibility States
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showTimerResetDialog by remember { mutableStateOf(false) }
    var showClearColorsDialog by remember { mutableStateOf(false) }
    var showCustomOrderOffDialog by remember { mutableStateOf(false) }
    var showCustomOrderOnDialog by remember { mutableStateOf(false) }
    var showPickStartPlayerDialog by remember { mutableStateOf(false) }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var showPromptEditPlayersDialog by remember { mutableStateOf(false) }
    var showPlayersToAddDialogState by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    var selectedPlayerForScore by remember { mutableStateOf<Pair<Int, PlayPlayer>?>(null) }
    var selectedPlayerForRating by remember { mutableStateOf<Pair<Int, PlayPlayer>?>(null) }
    var selectedPlayerForColor by remember { mutableStateOf<Pair<Int, PlayPlayer>?>(null) }

    // Update Activity static properties for onSaveInstanceState
    SideEffect {
        LogPlayActivity.currentInternalId = internalId
        LogPlayActivity.currentIsUserShowingLocation = isUserShowingLocation
        LogPlayActivity.currentIsUserShowingLength = isUserShowingLength
        LogPlayActivity.currentIsUserShowingQuantity = isUserShowingQuantity
        LogPlayActivity.currentIsUserShowingIncomplete = isUserShowingIncomplete
        LogPlayActivity.currentIsUserShowingNoWinStats = isUserShowingNoWinStats
        LogPlayActivity.currentIsUserShowingComments = isUserShowingComments
        LogPlayActivity.currentIsUserShowingPlayers = isUserShowingPlayers
        LogPlayActivity.currentCustomPlayerSort = customPlayerSort
    }

    fun updateNotification() {
        if (internalId != INVALID_ID.toLong()) {
            if (startTime > 0L) {
                context.launchPlayingNotification(
                    internalId,
                    gameName,
                    locationState.text.toString(),
                    players.size,
                    startTime,
                    heroImageUrl
                )
            } else {
                context.cancelNotification(TAG_PLAY_TIMER, internalId)
            }
        }
    }

    fun cancelPlayingNotification() {
        context.cancelNotification(TAG_PLAY_TIMER, internalId)
    }

    val usedColors = remember(players) { players.map { it.color } }
    val playerCount = players.size
    val playersHaveStartingPositions = remember(players) { players.any { it.startingPosition.isNotBlank() } }

    val createLaunchInput = remember(gameId, gameName, heroImageUrl, isRequestingToEndPlay, fabColorInt, usedColors, customPlayerSort) {
        { autoPosition: Int ->
            LogPlayerActivity.LaunchInput(
                gameId = gameId,
                gameName = gameName,
                heroImageUrl = heroImageUrl,
                isRequestingToEndPlay = isRequestingToEndPlay,
                fabColor = fabColorInt,
                usedColors = usedColors,
                autoPosition = if (!customPlayerSort) autoPosition else LogPlayerActivity.INVALID_POSITION,
            )
        }
    }

    val addPlayerLauncher = rememberLauncherForActivityResult(
        contract = LogPlayerActivity.AddPlayerContract()
    ) { player ->
        player?.let {
            viewModel.addPlayer(it)
            isLaunchingActivity = true
        }
    }

    val editPlayerLauncher = rememberLauncherForActivityResult(
        contract = LogPlayerActivity.EditPlayerContract()
    ) { (position, player) ->
        when {
            position == LogPlayerActivity.INVALID_POSITION -> Timber.w("Invalid player position after edit")
            player == null -> Timber.w("No player found after edit")
            else -> viewModel.editPlayer(player, position)
        }
    }

    fun addNewPlayer(autoPosition: Int = playerCount + 1) {
        isLaunchingActivity = true
        addPlayerLauncher.launch(createLaunchInput(autoPosition))
    }

    fun editPlayer(position: Int) {
        isLaunchingActivity = true
        val player = players.getOrNull(position)
        if (player != null) {
            val input = createLaunchInput(player.seat)
            editPlayerLauncher.launch(input to (position to player))
        } else {
            Timber.w("Attempting to edit a null player at position $position")
        }
    }

    fun addPlayers(editPlayer: Boolean) {
        if (editPlayer) {
            if (availablePlayers.isNotEmpty()) {
                showPlayersToAddDialogState = true
            } else {
                addNewPlayer()
            }
        } else {
            viewModel.addPlayer()
        }
    }

    fun cancelFlow() {
        shouldSaveOnPause = false
        if (viewModel.isDirty()) {
            showDiscardDialog = true
        } else {
            if (shouldDeletePlayOnActivityCancel) {
                viewModel.deletePlay()
                cancelPlayingNotification()
                onSetResultAndFinish(android.app.Activity.RESULT_CANCELED)
            } else {
                onSetResultAndFinish(android.app.Activity.RESULT_CANCELED)
            }
        }
    }

    fun doneFlow() {
        shouldSaveOnPause = false
        viewModel.updateComments(commentsState.text.toString())
        if (startTime > 0L) {
            context.toast(R.string.msg_saving_draft)
            viewModel.saveDraft()
        } else {
            context.toast(R.string.msg_logging_play)
            viewModel.logPlay()
            cancelPlayingNotification()
        }
        onSetResultAndFinish(android.app.Activity.RESULT_OK)
    }

    LaunchedEffect(canFinish) {
        if (canFinish) {
            onSetResultAndFinish(android.app.Activity.RESULT_OK)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    updateNotification()
                    if (shouldSaveOnPause && !isLaunchingActivity) {
                        viewModel.saveDraft(false)
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    isLaunchingActivity = false
                    shouldSaveOnPause = true
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BackHandler {
        cancelFlow()
    }

    val showLocation = locationState.text.isNotEmpty() || isUserShowingLocation || context.preferences().showLogPlayLocation()
    val showLength = (startTime > 0L) || (length > 0 || isUserShowingLength || context.preferences().showLogPlayLength())
    val showQuantity = (quantity != 1) || isUserShowingQuantity || context.preferences().showLogPlayQuantity()
    val showIncomplete = incomplete || isUserShowingIncomplete || context.preferences().showLogPlayIncomplete()
    val showNoWinStats = doNotCountWinStats || isUserShowingNoWinStats || context.preferences().showLogPlayNoWinStats()
    val showComments = commentsState.text.isNotEmpty() || isUserShowingComments || context.preferences().showLogPlayComments()
    val showPlayers = isUserShowingPlayers || context.preferences().showLogPlayPlayerList() || playerCount != 0

    LogPlayContent(
        gameName = gameName,
        heroImageUrl = heroImageUrl,
        dateInMillis = dateInMillis,
        locationState = locationState,
        lengthState = lengthState,
        length = length,
        startTime = startTime,
        quantityState = quantityState,
        incomplete = incomplete,
        doNotCountWinStats = doNotCountWinStats,
        commentsState = commentsState,
        players = players,
        customPlayerSort = customPlayerSort,
        locationList = locationList,
        isLoading = isLoading,
        showLocation = showLocation,
        showLength = showLength,
        showQuantity = showQuantity,
        showIncomplete = showIncomplete,
        showNoWinStats = showNoWinStats,
        showComments = showComments,
        showPlayers = showPlayers,
        fabColorInt = fabColorInt,
        snackbarHostState = snackbarHostState,
        onCancel = { cancelFlow() },
        onDone = { doneFlow() },
        onAddFieldClick = { showAddFieldDialog = true },
        onDateClick = { showDatePicker = true },
        onTimerStartClick = {
            if (length == 0) {
                viewModel.startTimer()
            } else {
                showTimerResetDialog = true
            }
        },
        onTimerStopClick = {
            viewModel.endTimer()
            cancelPlayingNotification()
        },
        onIncompleteChange = { viewModel.updateIncomplete(it) },
        onNoWinStatsChange = { viewModel.updateNoWinStats(it) },
        onAssignColorsClick = {
            if (usedColors.isNotEmpty()) {
                showClearColorsDialog = true
            } else {
                viewModel.assignColors()
            }
        },
        onSortTypeChange = {
            when (it) {
                SortType.Custom -> {
                    if (customPlayerSort) {
                        if (playersHaveStartingPositions) {
                            showCustomOrderOffDialog = true
                        } else {
                            viewModel.shouldCustomSort(false)
                        }
                    } else {
                        if (playersHaveStartingPositions) {
                            showCustomOrderOnDialog = true
                        } else {
                            viewModel.shouldCustomSort(true)
                        }
                    }
                }
                SortType.Pick -> showPickStartPlayerDialog = true
                SortType.Random -> viewModel.randomizeStartPlayer()
                SortType.RandomAll -> viewModel.randomizePlayerOrder()
            }

        },
        onReorderPlayers = { from, to -> viewModel.reorderPlayers(from, to) },
        onRemovePlayer = { player -> viewModel.removePlayer(player) },
        onAddPlayer = { player -> viewModel.addPlayer(player) },
        onEditPlayer = { editPlayer(it) },
        onScoreClick = { idx, player -> selectedPlayerForScore = idx to player },
        onRatingClick = { idx, player -> selectedPlayerForRating = idx to player },
        onColorClick = { idx, player -> selectedPlayerForColor = idx to player },
        onToggleWin = { idx -> viewModel.win(!players[idx].isWin, idx) },
        onToggleNew = { idx -> viewModel.new(!players[idx].isNew, idx) },
        onPaletteExtracted = { fabColorInt = it },
        modifier = modifier
    )

    // --- DIALOGS ---

    // Discard Dialog
    if (showDiscardDialog) {
        val isNewPlay = initialInternalId == INVALID_ID.toLong()
        val messageFormat = stringResource(
            if (isNewPlay) R.string.discard_new_message else R.string.discard_changes_message
        )
        val objectName = stringResource(R.string.play).lowercase()

        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(stringResource(R.string.confirm_discard_title)) },
            text = { Text(String.format(messageFormat, objectName)) },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.keep_editing))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        if (shouldDeletePlayOnActivityCancel) {
                            viewModel.deletePlay()
                            cancelPlayingNotification()
                        }
                        onSetResultAndFinish(android.app.Activity.RESULT_CANCELED)
                    }
                ) {
                    Text(stringResource(R.string.discard))
                }
            }
        )
    }

    // Timer Reset Dialog
    if (showTimerResetDialog) {
        AlertDialog(
            onDismissRequest = { showTimerResetDialog = false },
            text = { Text(stringResource(R.string.are_you_sure_timer_reset)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTimerResetDialog = false
                        viewModel.resumeTimer()
                    }
                ) {
                    Text(stringResource(R.string.continue_))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showTimerResetDialog = false
                        viewModel.startTimer()
                    }
                ) {
                    Text(stringResource(R.string.reset))
                }
            }
        )
    }

    // Clear Colors Dialog
    if (showClearColorsDialog) {
        AlertDialog(
            onDismissRequest = { showClearColorsDialog = false },
            title = { Text(stringResource(R.string.title_clear_colors)) },
            text = { Text(stringResource(R.string.msg_clear_colors)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearColorsDialog = false
                        viewModel.assignColors(true)
                    }
                ) {
                    Text(stringResource(R.string.clear))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showClearColorsDialog = false
                        viewModel.assignColors(false)
                    }
                ) {
                    Text(stringResource(R.string.keep))
                }
            }
        )
    }

    // Custom Order Off Dialog
    if (showCustomOrderOffDialog) {
        AlertDialog(
            onDismissRequest = { showCustomOrderOffDialog = false },
            text = { Text(stringResource(R.string.are_you_sure_player_sort_custom_off)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCustomOrderOffDialog = false
                        viewModel.shouldCustomSort(false)
                    }
                ) {
                    Text(stringResource(R.string.sort))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomOrderOffDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Custom Order On Dialog
    if (showCustomOrderOnDialog) {
        AlertDialog(
            onDismissRequest = { showCustomOrderOnDialog = false },
            text = { Text(stringResource(R.string.message_custom_player_order)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCustomOrderOnDialog = false
                        viewModel.shouldCustomSort(true)
                    }
                ) {
                    Text(stringResource(R.string.keep))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCustomOrderOnDialog = false
                        viewModel.shouldCustomSort(true)
                        viewModel.clearPositions()
                    }
                ) {
                    Text(stringResource(R.string.clear))
                }
            }
        )
    }

    // Pick Start Player Dialog
    if (showPickStartPlayerDialog) {
        val genericPlayerFormat = stringResource(R.string.generic_player)
        val playerDescriptions = remember(players, genericPlayerFormat) {
            players.mapIndexed { i, p ->
                p.description.ifEmpty { String.format(genericPlayerFormat, i + 1) }
            }
        }

        AlertDialog(
            onDismissRequest = { showPickStartPlayerDialog = false },
            title = { Text(stringResource(R.string.title_pick_start_player)) },
            text = {
                LazyColumn {
                    itemsIndexed(playerDescriptions) { index, desc ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showPickStartPlayerDialog = false
                                    viewModel.pickStartPlayer(index)
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp)
                        ) {
                            Text(text = desc, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickStartPlayerDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Add Field Dialog
    if (showAddFieldDialog) {
        val locationStr = stringResource(R.string.location)
        val lengthStr = stringResource(R.string.length)
        val quantityStr = stringResource(R.string.quantity)
        val incompleteStr = stringResource(R.string.incomplete)
        val noWinStatsStr = stringResource(R.string.noWinStats)
        val commentsStr = stringResource(R.string.comments)
        val playersStr = stringResource(R.string.title_players)

        val availableFields = remember(
            showLocation,
            showLength,
            showQuantity,
            showIncomplete,
            showNoWinStats,
            showComments,
            locationStr,
            lengthStr,
            quantityStr,
            incompleteStr,
            noWinStatsStr,
            commentsStr,
            playersStr
        ) {
            mutableListOf<String>().apply {
                if (!showLocation) add(locationStr)
                if (!showLength) add(lengthStr)
                if (!showQuantity) add(quantityStr)
                if (!showIncomplete) add(incompleteStr)
                if (!showNoWinStats) add(noWinStatsStr)
                if (!showComments) add(commentsStr)
                add(playersStr)
            }
        }

        AlertDialog(
            onDismissRequest = { showAddFieldDialog = false },
            title = { Text(stringResource(R.string.add_field)) },
            text = {
                LazyColumn {
                    itemsIndexed(availableFields) { _, fieldName ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showAddFieldDialog = false
                                    when (fieldName) {
                                        locationStr -> isUserShowingLocation = true
                                        lengthStr -> isUserShowingLength = true
                                        quantityStr -> {
                                            isUserShowingQuantity = true
                                            viewModel.updateQuantity(1)
                                        }
                                        incompleteStr -> {
                                            isUserShowingIncomplete = true
                                            viewModel.updateIncomplete(true)
                                        }
                                        noWinStatsStr -> {
                                            isUserShowingNoWinStats = true
                                            viewModel.updateNoWinStats(true)
                                        }
                                        commentsStr -> isUserShowingComments = true
                                        playersStr -> {
                                            isUserShowingPlayers = true
                                            if (context.preferences()[LOG_EDIT_PLAYER_PROMPTED, false] == true) {
                                                addPlayers(context.preferences()[LOG_EDIT_PLAYER, false] ?: false)
                                            } else {
                                                showPromptEditPlayersDialog = true
                                            }
                                        }
                                    }
                                    Firebase.analytics.logEvent("AddField") {
                                        param(FirebaseAnalytics.Param.CONTENT_TYPE, "Play")
                                        param(FirebaseAnalytics.Param.ITEM_NAME, fieldName)
                                    }
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp)
                        ) {
                            Text(text = fieldName, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddFieldDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Prompt Edit Players Dialog
    if (showPromptEditPlayersDialog) {
        AlertDialog(
            onDismissRequest = { showPromptEditPlayersDialog = false },
            title = { Text(stringResource(R.string.pref_edit_player_prompt_title)) },
            text = { Text(stringResource(R.string.pref_edit_player_prompt_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPromptEditPlayersDialog = false
                        context.preferences()[LOG_EDIT_PLAYER] = true
                        context.preferences()[LOG_EDIT_PLAYER_PROMPTED] = true
                        addPlayers(true)
                    }
                ) {
                    Text(stringResource(R.string.pref_edit_player_prompt_positive))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPromptEditPlayersDialog = false
                        context.preferences()[LOG_EDIT_PLAYER] = false
                        context.preferences()[LOG_EDIT_PLAYER_PROMPTED] = true
                        addPlayers(false)
                    }
                ) {
                    Text(stringResource(R.string.pref_edit_player_prompt_negative))
                }
            }
        )
    }

    // Players To Add Dialog
    if (showPlayersToAddDialogState) {
        val selectedPlayersToAdd = remember { mutableStateListOf<Player>() }

        AlertDialog(
            onDismissRequest = { showPlayersToAddDialogState = false },
            title = { Text(stringResource(R.string.title_add_players)) },
            text = {
                LazyColumn {
                    itemsIndexed(availablePlayers) { _, p ->
                        val isChecked = selectedPlayersToAdd.contains(p)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isChecked) selectedPlayersToAdd.remove(p) else selectedPlayersToAdd.add(p)
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) selectedPlayersToAdd.add(p) else selectedPlayersToAdd.remove(p)
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = p.description, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPlayersToAddDialogState = false
                        viewModel.addPlayers(selectedPlayersToAdd.toList())
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            showPlayersToAddDialogState = false
                            viewModel.addPlayers(selectedPlayersToAdd.toList())
                            addNewPlayer()
                        }
                    ) {
                        Text(stringResource(R.string.more))
                    }
                    TextButton(onClick = { showPlayersToAddDialogState = false }) {
                        Text(stringResource(android.R.string.cancel))
                    }
                }
            }
        )
    }

    // Score Dialog
    selectedPlayerForScore?.let { (idx, player) ->
        LogPlayPlayerScoreNumberPadDialog(
            playerIndex = idx,
            initialValue = player.score,
            colorDescription = player.color,
            subtitle = player.fullDescription(context),
            onDismissRequest = { selectedPlayerForScore = null },
            onScoreEntered = { playerIdx, score ->
                selectedPlayerForScore = null
                viewModel.addScoreToPlayer(playerIdx, score)
            }
        )
    }

    // Rating Dialog
    selectedPlayerForRating?.let { (idx, player) ->
        LogPlayPlayerRatingNumberPadDialog(
            playerIndex = idx,
            initialValue = player.rating.asPersonalRating(context, 0),
            colorDescription = player.color,
            subtitle = player.fullDescription(context),
            onDismissRequest = { selectedPlayerForRating = null },
            onRatingEntered = { playerIdx, rating ->
                selectedPlayerForRating = null
                viewModel.addRatingToPlayer(playerIdx, rating)
            }
        )
    }

    // Color Picker Dialog
    selectedPlayerForColor?.let { (idx, player) ->
        val otherUsedColors = remember(players, player) {
            players.filter { it != player }.map { it.color }
        }

        LogPlayPlayerColorPickerDialog(
            title = player.fullDescription(context),
            selectedColor = player.color,
            disabledColors = otherUsedColors,
            featuredColors = gameColors,
            onDismissRequest = { selectedPlayerForColor = null },
            onColorSelected = { (colorName, _) ->
                selectedPlayerForColor = null
                viewModel.addColorToPlayer(idx, colorName)
            }
        )
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = dateInMillis?.fromLocalToUtc() ?: System.currentTimeMillis().fromLocalToUtc()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { timestamp ->
                            viewModel.updateDate(timestamp.fromLocalToUtc())
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

enum class SortType {
    Custom,
    Pick,
    Random,
    RandomAll,
}

@Composable
fun LogPlayContent(
    gameName: String,
    heroImageUrl: String,
    dateInMillis: Long?,
    locationState: TextFieldState,
    lengthState: TextFieldState,
    length: Int,
    startTime: Long,
    quantityState: TextFieldState,
    incomplete: Boolean,
    doNotCountWinStats: Boolean,
    commentsState: TextFieldState,
    players: List<PlayPlayer>,
    customPlayerSort: Boolean,
    locationList: List<Location>,
    isLoading: Boolean,
    showLocation: Boolean,
    showLength: Boolean,
    showQuantity: Boolean,
    showIncomplete: Boolean,
    showNoWinStats: Boolean,
    showComments: Boolean,
    showPlayers: Boolean,
    fabColorInt: Int,
    snackbarHostState: SnackbarHostState,
    onCancel: () -> Unit,
    onDone: () -> Unit,
    onAddFieldClick: () -> Unit,
    onDateClick: () -> Unit,
    onTimerStartClick: () -> Unit,
    onTimerStopClick: () -> Unit,
    onIncompleteChange: (Boolean) -> Unit,
    onNoWinStatsChange: (Boolean) -> Unit,
    onAssignColorsClick: () -> Unit,
    onSortTypeChange: (SortType) -> Unit,
    onReorderPlayers: (fromSeat: Int, toSeat: Int) -> Unit,
    onRemovePlayer: (PlayPlayer) -> Unit,
    onAddPlayer: (PlayPlayer) -> Unit,
    onEditPlayer: (Int) -> Unit,
    onScoreClick: (Int, PlayPlayer) -> Unit,
    onRatingClick: (Int, PlayPlayer) -> Unit,
    onColorClick: (Int, PlayPlayer) -> Unit,
    onToggleWin: (Int) -> Unit,
    onToggleNew: (Int) -> Unit,
    onPaletteExtracted: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var lastRemovedPlayer by remember { mutableStateOf<PlayPlayer?>(null) }
    val playerCount = players.size

    val extendedColorScheme = MaterialTheme.extendedColorScheme.current
    val fabContainerColor: Color? = remember(fabColorInt) {
        if (fabColorInt != 0) {
            Color(fabColorInt)
        } else {
            null
        }
    }
    val containerColor = fabContainerColor ?: MaterialTheme.colorScheme.primaryContainer
    val contentColor = fabContainerColor?.getTextColor(extendedColorScheme) ?: MaterialTheme.colorScheme.onPrimaryContainer

    Scaffold(
        topBar = {
            TopAppBar(
                title = { },
                navigationIcon = {
                    TextButton(onClick = onCancel) {
                        Icon(
                            painter = painterResource(R.drawable.close_24px),
                            contentDescription = stringResource(R.string.cancel)
                        )
                    }
                },
                actions = {
                    Button(onClick = onDone) {
                        Text(stringResource(R.string.save))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddFieldClick,
                containerColor = containerColor,
                contentColor = contentColor,
                modifier = Modifier.imePadding(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.add_24px),
                    contentDescription = stringResource(R.string.add_field)
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            val lazyListState = rememberLazyListState()
            val reorderOffset by remember(
                showLocation, showLength, showQuantity,
                showIncomplete, showNoWinStats, showComments
            ) {
                derivedStateOf {
                    3 + listOf(
                        showLocation, showLength, showQuantity,
                        showIncomplete, showNoWinStats, showComments
                    ).count { it }
                }
            }
            val reorderableLazyListState = rememberReorderableLazyListState(lazyListState) { from, to ->
                onReorderPlayers(from.index - reorderOffset, to.index - reorderOffset)
            }

            LazyColumn(
                state = lazyListState,
                contentPadding = PaddingValues(bottom = 80.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Header Image
                item(key = "header") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(dimensionResource(R.dimen.image_header_height))
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        if (heroImageUrl.isNotEmpty()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(heroImageUrl)
                                    .allowHardware(false)
                                    .build(),
                                contentDescription = gameName,
                                contentScale = ContentScale.Crop,
                                onSuccess = { state ->
                                    coroutineScope.launch {
                                        val palette = withContext(Dispatchers.Default) {
                                            Palette.from(state.result.image.toBitmap()).generate()
                                        }
                                        val iconColor = palette.getIconColor()
                                        if (iconColor != 0) {
                                            onPaletteExtracted(iconColor)
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.4f))
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                Text(
                                    text = gameName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.extendedColorScheme.current.onDarkSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Date Picker Row
                item(key = "date") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDateClick() }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            painter = painterResource(R.drawable.plays_24px),
                            contentDescription = stringResource(R.string.title_date),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = dateInMillis?.formatDateTime(
                                context,
                                flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_WEEKDAY or DateUtils.FORMAT_SHOW_WEEKDAY
                            )?.toString() ?: "",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Location Field
                if (showLocation) {
                    item(key = "location") {
                        var isExpanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = isExpanded,
                            onExpandedChange = { isExpanded = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            OutlinedTextField(
                                state = locationState,
                                label = { Text(stringResource(R.string.location)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.location_24px),
                                        contentDescription = null,
                                    )
                                },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
                                lineLimits = TextFieldLineLimits.SingleLine,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    keyboardType = KeyboardType.Text
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                            )
                            val filteredLocations = remember(locationList, locationState.text) {
                                val filterText = locationState.text.toString()
                                locationList
                                    .filter { loc -> loc.name.isNotBlank() && loc.name.contains(filterText, ignoreCase = true) }
                                    .sortedByDescending { loc -> loc.name.startsWith(filterText, ignoreCase = true) }
                            }
                            if (filteredLocations.isNotEmpty()) {
                                ExposedDropdownMenu(
                                    expanded = isExpanded,
                                    onDismissRequest = { isExpanded = false }
                                ) {
                                    filteredLocations.forEach { loc ->
                                        DropdownMenuItem(
                                            text = { Text(loc.name) },
                                            onClick = {
                                                locationState.setTextAndPlaceCursorAtEnd(loc.name)
                                                isExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Length & Timer Section
                if (showLength) {
                    item(key = "length") {
                        val isTimerActive = startTime > 0L
                        val isTimerEnabled = remember(dateInMillis, length) {
                            ((dateInMillis ?: 0) + (length * DateUtils.MINUTE_IN_MILLIS)).isToday()
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            if (isTimerActive) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        RunningTimerText(startTime = startTime)
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(onClick = onTimerStopClick) {
                                    Icon(
                                        painter = painterResource(R.drawable.timer_off_24px),
                                        contentDescription = stringResource(R.string.timer)
                                    )
                                }
                            } else {
                                OutlinedTextField(
                                    state = lengthState,
                                    label = { Text(stringResource(R.string.length_hint)) },
                                    leadingIcon = {
                                        Icon(
                                            painter = painterResource(R.drawable.length_24px), contentDescription = null
                                        )
                                    },
                                    lineLimits = TextFieldLineLimits.SingleLine,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                IconButton(
                                    enabled = isTimerEnabled,
                                    onClick = onTimerStartClick
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.timer_24px),
                                        contentDescription = stringResource(R.string.timer)
                                    )
                                }
                            }
                        }
                    }
                }

                // Quantity Field
                if (showQuantity) {
                    item(key = "quantity") {
                        OutlinedTextField(
                            state = quantityState,
                            label = { Text(stringResource(R.string.quantity)) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(R.drawable.repeat_24px),
                                    contentDescription = null
                                )
                            },
                            lineLimits = TextFieldLineLimits.SingleLine,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }

                // Incomplete Switch
                if (showIncomplete) {
                    item(key = "incomplete") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onIncompleteChange(!incomplete) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.incomplete),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = incomplete,
                                onCheckedChange = onIncompleteChange
                            )
                        }
                    }
                }

                // No Win Stats Switch
                if (showNoWinStats) {
                    item(key = "noWinStats") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNoWinStatsChange(!doNotCountWinStats) }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.noWinStats),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = doNotCountWinStats,
                                onCheckedChange = onNoWinStatsChange
                            )
                        }
                    }
                }

                // Comments Field
                if (showComments) {
                    item(key = "comments") {
                        OutlinedTextField(
                            state = commentsState,
                            label = { Text(stringResource(R.string.comments)) },
                            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 5),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                keyboardType = KeyboardType.Text
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }

                // Players Header
                if (showPlayers) {
                    item(key = "player_header") {
                        var showSortMenu by remember { mutableStateOf(false) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp)
                        ) {
                            IconButton(
                                enabled = playerCount > 0,
                                onClick = onAssignColorsClick
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.color_24px),
                                    contentDescription = stringResource(R.string.colors)
                                )
                            }

                            Text(
                                text = if (playerCount <= 0)
                                    stringResource(R.string.title_players)
                                else
                                    stringResource(R.string.title_players_with_count, playerCount),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                            )

                            Box {
                                IconButton(onClick = { showSortMenu = true }) {
                                    Icon(
                                        painter = painterResource(R.drawable.sort_24px),
                                        contentDescription = stringResource(R.string.sort)
                                    )
                                }

                                DropdownMenu(
                                    expanded = showSortMenu,
                                    onDismissRequest = { showSortMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.menu_custom_player_order)) },
                                        onClick = {
                                            showSortMenu = false
                                            onSortTypeChange(SortType.Custom)
                                        },
                                        trailingIcon = {
                                            Checkbox(
                                                checked = customPlayerSort,
                                                onCheckedChange = { onSortTypeChange(SortType.Custom) }
                                            )
                                        }
                                    )
                                    if (!customPlayerSort && playerCount > 1) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_pick_start_player)) },
                                            onClick = {
                                                showSortMenu = false
                                                onSortTypeChange(SortType.Pick)
                                            }
                                        )
                                    }
                                    if (!customPlayerSort) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_random_start_player)) },
                                            onClick = {
                                                showSortMenu = false
                                                onSortTypeChange(SortType.Random)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.menu_random_player_order)) },
                                            onClick = {
                                                showSortMenu = false
                                                onSortTypeChange(SortType.RandomAll)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }

                    // Player Items
                    itemsIndexed(
                        items = players,
                        key = { _, player -> player.uiId }
                    ) { index, player ->
                        ReorderableItem(
                            state = reorderableLazyListState,
                            key = player.uiId
                        ) { isDragging ->
                            val dismissState = rememberSwipeToDismissBoxState()
                            val undoText = stringResource(R.string.undo)
                            val msgPlayerDeletedFormat = stringResource(R.string.msg_player_deleted)

                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = { SwipeToDeleteBackground() },
                                onDismiss = { dismissValue ->
                                    if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                                        lastRemovedPlayer = player
                                        onRemovePlayer(player)
                                        val playerDesc = player.fullDescription(context)
                                        coroutineScope.launch {
                                            dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                                            val result = snackbarHostState.showSnackbar(
                                                message = String.format(msgPlayerDeletedFormat, playerDesc),
                                                actionLabel = undoText,
                                                duration = SnackbarDuration.Short
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                lastRemovedPlayer?.let { onAddPlayer(it) }
                                            }
                                        }
                                    }
                                }
                            ) {
                                LogPlayPlayerRow(
                                    player = player,
                                    customPlayerSort = customPlayerSort,
                                    isDragging = isDragging,
                                    reorderableScope = this@ReorderableItem,
                                    onEdit = { onEditPlayer(index) },
                                    onScoreClick = { onScoreClick(index, player) },
                                    onRatingClick = { onRatingClick(index, player) },
                                    onColorClick = { onColorClick(index, player) },
                                    onToggleWin = { onToggleWin(index) },
                                    onToggleNew = { onToggleNew(index) },
                                )
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                BggLoadingIndicatorBox(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
fun LogPlayPlayerRow(
    player: PlayPlayer,
    customPlayerSort: Boolean,
    isDragging: Boolean,
    reorderableScope: sh.calvin.reorderable.ReorderableCollectionItemScope,
    onEdit: () -> Unit,
    onScoreClick: () -> Unit,
    onRatingClick: () -> Unit,
    onColorClick: () -> Unit,
    onToggleWin: () -> Unit,
    onToggleNew: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val ratingFormat = remember { DecimalFormat("0.0######") }
    var showOverflowMenu by remember { mutableStateOf(false) }

    val titlePlayerStr = stringResource(R.string.title_player)
    val genericPlayerFormat = stringResource(R.string.generic_player)

    val nameText = remember(player, titlePlayerStr, genericPlayerFormat) {
        if (player.name.isEmpty() && player.username.isEmpty()) {
            if (player.seat == PlayPlayer.SEAT_UNKNOWN)
                titlePlayerStr
            else
                String.format(genericPlayerFormat, player.seat)
        } else player.name.ifEmpty { player.username }
    }

    val usernameText = remember(player) {
        if (player.name.isNotEmpty() && player.username.isNotEmpty()) player.username else ""
    }

    val scoreDescription = remember(player, context) {
        player.numericScore?.asScore(context) ?: player.score
    }

    val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp, label = "elevation")

    Surface(
        shadowElevation = elevation,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 16.dp)
        ) {
            // Seat Badge / Starting Position
            // Color Box
            ColorBox(
                colorName = player.color,
                modifier = Modifier.clickable { onColorClick() }
            ) { onColor ->
                Text(
                    text = player.startingPosition,
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.Center),
                    color = onColor,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))

            // Name & Username Container
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onEdit() }
                    .padding(vertical = 4.dp, horizontal = 4.dp)
            ) {
                Text(
                    text = nameText,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontStyle = if (player.isNew) FontStyle.Italic else FontStyle.Normal,
                        fontWeight = if (player.isWin) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (usernameText.isNotEmpty()) {
                    Text(
                        text = usernameText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontStyle = if (player.isNew) FontStyle.Italic else FontStyle.Normal,
                            fontWeight = if (player.isWin) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Score Badge/Button
            Box(
                modifier = Modifier.width(40.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.rank_24px),
                    contentDescription = stringResource(R.string.score),
                    tint = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
                TextButton(
                    onClick = onScoreClick,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = scoreDescription.ifEmpty { "-" },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (player.isWin) FontWeight.Bold else FontWeight.Normal
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Rating Badge/Button
            Box(
                modifier = Modifier.width(40.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(onClick = onRatingClick) {
                    Icon(
                        painter = painterResource(R.drawable.star_rate_24px),
                        contentDescription = stringResource(R.string.rating),
                        tint = MaterialTheme.colorScheme.surfaceDim,
                    )
                }
                Text(
                    text = if (player.rating == 0.0) "-" else player.rating.asBoundedRating(context, format = ratingFormat),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Overflow Menu Button
            Box {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(
                        painter = painterResource(R.drawable.overflow_menu_24px),
                        contentDescription = stringResource(R.string.more),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = player.isWin,
                                    onCheckedChange = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.win))
                            }
                        },
                        onClick = {
                            showOverflowMenu = false
                            onToggleWin()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = player.isNew,
                                    onCheckedChange = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.new_label))
                            }
                        },
                        onClick = {
                            showOverflowMenu = false
                            onToggleNew()
                        }
                    )
                }
            }

            // Drag Handle
            if (!customPlayerSort) {
                with(reorderableScope) {
                    Icon(
                        painter = painterResource(R.drawable.drag_handle_24px),
                        contentDescription = stringResource(R.string.sort),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .draggableHandle()
                            .padding(end = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun RunningTimerText(
    startTime: Long,
    modifier: Modifier = Modifier,
) {
    var elapsedTimeMs by remember(startTime) { mutableLongStateOf((System.currentTimeMillis() - startTime).coerceAtLeast(0L)) }

    LaunchedEffect(startTime) {
        while (startTime > 0) {
            elapsedTimeMs = maxOf(0L, System.currentTimeMillis() - startTime)
            delay(1.seconds)
        }
    }

    val totalSeconds = elapsedTimeMs / 1000
    val formattedTime = DateUtils.formatElapsedTime(totalSeconds)

    Text(
        text = formattedTime,
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = modifier
    )
}

@PreviewLightDark
@Composable
private fun LogPlayContentPreview() {
    BggAppTheme {
        Surface {
            LogPlayContent(
                gameName = "Catan",
                heroImageUrl = "",
                dateInMillis = System.currentTimeMillis(),
                locationState = rememberTextFieldState("Home"),
                lengthState = rememberTextFieldState("60"),
                length = 60,
                startTime = 0L,
                quantityState = rememberTextFieldState("1"),
                incomplete = false,
                doNotCountWinStats = false,
                commentsState = rememberTextFieldState("Great game with friends!"),
                players = listOf(
                    PlayPlayer(
                        name = "Alice",
                        username = "alice_bgg",
                        color = "Red",
                        startingPosition = "1",
                        score = "10",
                        rating = 9.0,
                        isWin = true,
                        isNew = false,
                    ),
                    PlayPlayer(
                        name = "Bob",
                        username = "bob_bgg",
                        color = "Blue",
                        startingPosition = "2",
                        score = "8",
                        rating = 7.5,
                        isWin = false,
                        isNew = true,
                    )
                ),
                customPlayerSort = false,
                locationList = emptyList(),
                isLoading = false,
                showLocation = true,
                showLength = true,
                showQuantity = true,
                showIncomplete = true,
                showNoWinStats = true,
                showComments = true,
                showPlayers = true,
                fabColorInt = 0,
                snackbarHostState = remember { SnackbarHostState() },
                onCancel = {},
                onDone = {},
                onAddFieldClick = {},
                onDateClick = {},
                onTimerStartClick = {},
                onTimerStopClick = {},
                onIncompleteChange = {},
                onNoWinStatsChange = {},
                onAssignColorsClick = {},
                onSortTypeChange = {},
                onReorderPlayers = { _, _ -> },
                onRemovePlayer = {},
                onAddPlayer = {},
                onEditPlayer = {},
                onScoreClick = { _, _ -> },
                onRatingClick = { _, _ -> },
                onColorClick = { _, _ -> },
                onToggleWin = {},
                onToggleNew = {},
                onPaletteExtracted = {},
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun LogPlayContentTimerPreview() {
    BggAppTheme {
        Surface {
            LogPlayContent(
                gameName = "Wingspan",
                heroImageUrl = "",
                dateInMillis = System.currentTimeMillis(),
                locationState = rememberTextFieldState("Board Game Cafe"),
                lengthState = rememberTextFieldState(""),
                length = 0,
                startTime = System.currentTimeMillis() - 2700000L,
                quantityState = rememberTextFieldState("1"),
                incomplete = false,
                doNotCountWinStats = false,
                commentsState = rememberTextFieldState(""),
                players = emptyList(),
                customPlayerSort = false,
                locationList = emptyList(),
                isLoading = false,
                showLocation = true,
                showLength = true,
                showQuantity = false,
                showIncomplete = false,
                showNoWinStats = false,
                showComments = false,
                showPlayers = true,
                fabColorInt = 0,
                snackbarHostState = remember { SnackbarHostState() },
                onCancel = {},
                onDone = {},
                onAddFieldClick = {},
                onDateClick = {},
                onTimerStartClick = {},
                onTimerStopClick = {},
                onIncompleteChange = {},
                onNoWinStatsChange = {},
                onAssignColorsClick = {},
                onSortTypeChange = {},
                onReorderPlayers = { _, _ -> },
                onRemovePlayer = {},
                onAddPlayer = {},
                onEditPlayer = {},
                onScoreClick = { _, _ -> },
                onRatingClick = { _, _ -> },
                onColorClick = { _, _ -> },
                onToggleWin = {},
                onToggleNew = {},
                onPaletteExtracted = {},
            )
        }
    }
}
