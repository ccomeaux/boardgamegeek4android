package com.boardgamegeek.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.Location
import com.boardgamegeek.model.NewPlayPlayer
import com.boardgamegeek.provider.BggContract.Companion.INVALID_ID
import com.boardgamegeek.ui.compose.CloseAppBarAction
import com.boardgamegeek.ui.dialog.NewPlayPlayerColorPickerDialog
import com.boardgamegeek.ui.dialog.NewPlayerScoreNumberPadDialog
import com.boardgamegeek.ui.dialog.TeamPickerDialog
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint

enum class NewPlayDialog {
    DISCARD,
    PLAYER_COLOR,
    TEAM,
    PLAYER_SCORE,
}

@AndroidEntryPoint
class NewPlayActivity : BaseActivity() {
    private val viewModel by viewModels<NewPlayViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val gameId = intent.getIntExtra(KEY_GAME_ID, INVALID_ID)
        val initialGameName = intent.getStringExtra(KEY_GAME_NAME).orEmpty()

        viewModel.setGame(gameId, initialGameName)

        setContent {
            BggAppTheme {
                NewPlayScreen(
                    viewModel = viewModel,
                    onFinishWithSuccess = { insertedId, gameName, location, playerSize, startTime, thumbnailUrl, heroImageUrl, imageUrl ->
                        if (startTime == 0L) {
                            cancelNotification(TAG_PLAY_TIMER, insertedId)
                        } else {
                            launchPlayingNotification(
                                insertedId,
                                gameName,
                                location,
                                playerSize,
                                startTime,
                                thumbnailUrl,
                                heroImageUrl,
                                imageUrl,
                            )
                        }
                        setResult(RESULT_OK)
                        finish()
                    },
                    onCancel = {
                        setResult(RESULT_CANCELED)
                        finish()
                    },
                )
            }
        }
    }

    companion object {
        private const val KEY_GAME_ID = "GAME_ID"
        private const val KEY_GAME_NAME = "GAME_NAME"

        fun start(context: Context, gameId: Int, gameName: String) {
            context.startActivity<NewPlayActivity>(
                KEY_GAME_ID to gameId,
                KEY_GAME_NAME to gameName,
            )
        }
    }
}

@Composable
fun NewPlayScreen(
    viewModel: NewPlayViewModel,
    onFinishWithSuccess: (
        insertedId: Long,
        gameName: String,
        location: String,
        playerSize: Int,
        startTime: Long,
        thumbnailUrl: String,
        heroImageUrl: String,
        imageUrl: String,
    ) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentStep by viewModel.currentStep.observeAsState(NewPlayViewModel.INITIAL_STEP)
    val game by viewModel.game.observeAsState()
    val playDate by viewModel.playDate.observeAsState()
    val startTime by viewModel.startTime.observeAsState(0L)
    val length by viewModel.length.observeAsState(0)
    val location by viewModel.location.observeAsState("")
    val addedPlayers by viewModel.addedPlayers.observeAsState(emptyList())
    val insertedId by viewModel.insertedId.observeAsState()
    val gameColors by viewModel.gameColors.observeAsState(emptyList())
    val selectedColors by viewModel.selectedColors.observeAsState(emptyList())

    val gameName = game?.name.orEmpty()
    val thumbnailUrl = game?.thumbnailUrl.orEmpty()
    val imageUrl = game?.imageUrl.orEmpty()
    val heroImageUrl = game?.heroImageUrl.orEmpty()

    LaunchedEffect(insertedId) {
        insertedId?.let { id ->
            onFinishWithSuccess(
                id,
                gameName,
                location,
                addedPlayers.size,
                startTime,
                thumbnailUrl,
                heroImageUrl,
                imageUrl,
            )
        }
    }

    var activeDialog by remember { mutableStateOf<NewPlayDialog?>(null) }
    var selectedPlayerIndex by remember { mutableIntStateOf(0) }
    var selectedPlayer by remember { mutableStateOf<NewPlayPlayer?>(null) }

    val hasUnsavedData = remember(startTime, location, addedPlayers, viewModel.comments) {
        startTime > 0L || location.isNotBlank() || addedPlayers.isNotEmpty() || viewModel.comments.isNotBlank()
    }

    val handleBack: () -> Unit = {
        if (currentStep != NewPlayViewModel.Step.DATE) {
            viewModel.previousPage()
        } else {
            if (hasUnsavedData) {
                activeDialog = NewPlayDialog.DISCARD
            } else {
                onCancel()
            }
        }
    }

    BackHandler(onBack = handleBack)

    NewPlayContent(
        currentStep = currentStep,
        gameName = gameName,
        heroImageUrl = heroImageUrl,
        playDate = playDate,
        startTime = startTime,
        length = length,
        location = location,
        playerCount = addedPlayers.size,
        onCloseClick = handleBack,
        onToggleTimer = { viewModel.toggleTimer() },
        stepContent = { step ->
            NewPlayStepHost(
                step = step,
                viewModel = viewModel,
                onPickColorOrTeam = { playerIndex, player ->
                    selectedPlayerIndex = playerIndex
                    selectedPlayer = player
                    val useColorPicker = gameColors.all { it.isKnownColor() }
                    activeDialog = if (useColorPicker) NewPlayDialog.PLAYER_COLOR else NewPlayDialog.TEAM
                },
                onScoreClick = { player ->
                    selectedPlayer = player
                    activeDialog = NewPlayDialog.PLAYER_SCORE
                },
            )
        },
        modifier = modifier,
    )

    when (activeDialog) {
        NewPlayDialog.DISCARD -> {
            AlertDialog(
                onDismissRequest = { activeDialog = null },
                text = {
                    Text(
                        stringResource(
                            R.string.discard_changes_message,
                            stringResource(R.string.play).lowercase(),
                        ),
                    )
                },
                confirmButton = {
                    TextButton(onClick = { activeDialog = null }) {
                        Text(stringResource(R.string.keep_editing))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            activeDialog = null
                            onCancel()
                        },
                    ) {
                        Text(stringResource(R.string.discard))
                    }
                },
            )
        }
        NewPlayDialog.PLAYER_COLOR -> {
            selectedPlayer?.let { player ->
                NewPlayPlayerColorPickerDialog(
                    title = player.description,
                    colors = BggColors.colorList,
                    featuredColors = gameColors,
                    selectedColor = player.color,
                    disabledColors = selectedColors,
                    columns = 4,
                    showAddButton = true,
                    onDismissRequest = { activeDialog = null },
                    onColorSelected = { (colorName) ->
                        viewModel.addColorToPlayer(selectedPlayerIndex, colorName)
                        activeDialog = null
                    },
                    onAddTeamColor = { color ->
                        viewModel.addColorToPlayer(selectedPlayerIndex, color)
                        activeDialog = null
                    },
                )
            }
        }
        NewPlayDialog.TEAM -> {
            selectedPlayer?.let { player ->
                val title = if (player.description.isBlank()) {
                    stringResource(R.string.team_color)
                } else {
                    stringResource(R.string.team_color_prefix, player.description)
                }
                TeamPickerDialog(
                    title = title,
                    teams = gameColors,
                    playerTeam = player.color,
                    selectedColors = selectedColors,
                    onDismissRequest = { activeDialog = null },
                    onTeamSelected = { team ->
                        viewModel.addColorToPlayer(selectedPlayerIndex, team)
                        activeDialog = null
                    },
                    onAddTeamColor = { newTeamColor ->
                        viewModel.addColorToPlayer(selectedPlayerIndex, newTeamColor)
                        activeDialog = null
                    },
                )
            }
        }
        NewPlayDialog.PLAYER_SCORE -> {
            selectedPlayer?.let { player ->
                NewPlayerScoreNumberPadDialog(
                    playerId = player.id,
                    initialValue = player.score,
                    colorDescription = player.color,
                    subtitle = player.description,
                    onDismissRequest = { activeDialog = null },
                    onScoreEntered = { id, score ->
                        viewModel.addScoreToPlayer(id, score)
                        activeDialog = null
                    },
                )
            }
        }
        null -> {}
    }
}

@Composable
fun NewPlayContent(
    currentStep: NewPlayViewModel.Step,
    gameName: String,
    heroImageUrl: String,
    playDate: Long?,
    startTime: Long,
    length: Int,
    location: String,
    playerCount: Int,
    onCloseClick: () -> Unit,
    onToggleTimer: () -> Unit,
    stepContent: @Composable (NewPlayViewModel.Step) -> Unit,
    modifier: Modifier = Modifier,
) {
    val subtitleResId = when (currentStep) {
        NewPlayViewModel.Step.DATE -> R.string.title_date
        NewPlayViewModel.Step.LOCATION -> R.string.title_location
        NewPlayViewModel.Step.ADD_PLAYERS -> R.string.title_players
        NewPlayViewModel.Step.PLAYERS_COLOR -> R.string.title_team_colors
        NewPlayViewModel.Step.PLAYERS_SORT -> R.string.title_sort
        NewPlayViewModel.Step.PLAYERS_NEW -> R.string.title_new_players
        NewPlayViewModel.Step.PLAYERS_WIN -> R.string.title_winners
        NewPlayViewModel.Step.COMMENTS -> R.string.title_comments
        NewPlayViewModel.Step.SAVING -> R.string.title_saving
    }

    val context = LocalContext.current
    val summaryText = remember(gameName, currentStep, playDate, startTime, length, location, playerCount, context) {
        createSummaryText(context, gameName, currentStep, playDate, startTime, length, location, playerCount)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.title_new_play),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(subtitleResId),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    CloseAppBarAction(onClose = onCloseClick)
                },
                actions = {
                    IconButton(onClick = onToggleTimer) {
                        Icon(
                            painter = painterResource(
                                if (startTime > 0L) R.drawable.timer_off_24px else R.drawable.timer_24px
                            ),
                            contentDescription = stringResource(R.string.timer),
                        )
                    }
                },
            )
        },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NewPlayHeader(
                heroImageUrl = heroImageUrl,
                summaryText = summaryText,
            )
            Box(modifier = Modifier.weight(1f)) {
                stepContent(currentStep)
            }
        }
    }
}

@Composable
private fun NewPlayHeader(
    heroImageUrl: String,
    summaryText: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.image_header_height))
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (heroImageUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(heroImageUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        if (summaryText.isNotBlank()) {
            Text(
                text = summaryText,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (heroImageUrl.isNotBlank()) {
                            colorResource(R.color.black_overlay_light)
                        } else {
                            Color.Transparent
                        },
                    )
                    .wrapContentHeight(Alignment.CenterVertically)
                    .padding(horizontal = dimensionResource(R.dimen.padding_extra)),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NewPlayStepHost(
    step: NewPlayViewModel.Step,
    viewModel: NewPlayViewModel,
    onPickColorOrTeam: (playerIndex: Int, player: NewPlayPlayer) -> Unit,
    onScoreClick: (player: NewPlayPlayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (step) {
        NewPlayViewModel.Step.DATE -> {
            val playDate by viewModel.playDate.observeAsState()
            val lastPlayDate by viewModel.lastPlayDate.observeAsState()
            NewPlayDateScreen(
                selectedDate = playDate,
                lastPlayDate = lastPlayDate,
                onSelectDate = { date -> viewModel.setDate(date) },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.LOCATION -> {
            val locations by viewModel.locations.observeAsState(emptyList())
            NewPlayLocationsScreen(
                locations = locations,
                onFilterChanged = { filter -> viewModel.filterLocations(filter) },
                onLocationSelected = { locationName -> viewModel.setLocation(locationName) },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.ADD_PLAYERS -> {
            val addedPlayers by viewModel.addedPlayers.observeAsState(emptyList())
            val availablePlayers by viewModel.availablePlayers.observeAsState(emptyList())
            NewPlayAddPlayersScreen(
                addedPlayers = addedPlayers,
                availablePlayers = availablePlayers,
                onFilterChanged = { filter -> viewModel.filterPlayers(filter) },
                onAddPlayer = { player -> viewModel.addPlayer(player) },
                onRemovePlayer = { player -> viewModel.removePlayer(player) },
                onFinishAddingPlayers = { viewModel.finishAddingPlayers() },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.PLAYERS_COLOR -> {
            val addedPlayers by viewModel.addedPlayers.observeAsState(emptyList())
            val gameColors by viewModel.gameColors.observeAsState(emptyList())
            val useColorPicker = remember(gameColors) { gameColors.all { it.isKnownColor() } }
            NewPlayPlayerColorsScreen(
                players = addedPlayers,
                useColorPicker = useColorPicker,
                onClearColor = { playerIndex -> viewModel.addColorToPlayer(playerIndex, "") },
                onSelectFavoriteColor = { playerIndex, color -> viewModel.addColorToPlayer(playerIndex, color) },
                onPickColorOrTeam = onPickColorOrTeam,
                onNextClicked = { viewModel.finishPlayerColors() },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.PLAYERS_SORT -> {
            val addedPlayers by viewModel.addedPlayers.observeAsState(emptyList())
            val sortedPlayers = remember(addedPlayers) {
                if (addedPlayers.all { it.seat != null }) {
                    addedPlayers.sortedBy { it.seat }
                } else {
                    addedPlayers
                }
            }
            NewPlayPlayerSortScreen(
                players = sortedPlayers,
                onMovePlayer = { from, to -> viewModel.movePlayer(from, to) },
                onPlayerClick = { index -> viewModel.selectStartPlayer(index) },
                onRandomizeAllClicked = { viewModel.randomizePlayers() },
                onRandomizeStartClicked = { viewModel.randomizeStartPlayer() },
                onClearClicked = { viewModel.clearSortOrder() },
                onNextClicked = { viewModel.finishPlayerSort() },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.PLAYERS_NEW -> {
            val mightBeNewPlayers by viewModel.mightBeNewPlayers.observeAsState(emptyList())
            val sortedPlayers = remember(mightBeNewPlayers) {
                mightBeNewPlayers.sortedBy { it.seat }
            }
            NewPlayPlayerIsNewScreen(
                players = sortedPlayers,
                onIsNewChanged = { playerId, isNew -> viewModel.addIsNewToPlayer(playerId, isNew) },
                onNextClicked = { viewModel.finishPlayerIsNew() },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.PLAYERS_WIN -> {
            val addedPlayers by viewModel.addedPlayers.observeAsState(emptyList())
            val sortedPlayers = remember(addedPlayers) {
                addedPlayers.sortedBy { it.seat }
            }
            NewPlayPlayerWinScreen(
                players = sortedPlayers,
                onWinChanged = { playerId, isWin -> viewModel.addWinToPlayer(playerId, isWin) },
                onScoreClick = onScoreClick,
                onNextClicked = { viewModel.finishPlayerWin() },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.COMMENTS -> {
            NewPlayCommentsScreen(
                initialComments = viewModel.comments,
                onDone = { comments ->
                    viewModel.setComments(comments)
                    viewModel.save()
                    viewModel.finishComments()
                },
                modifier = modifier,
            )
        }
        NewPlayViewModel.Step.SAVING -> {
            NewPlaySavingScreen(
                modifier = modifier,
            )
        }
    }
}

private fun createSummaryText(
    context: Context,
    gameName: String,
    step: NewPlayViewModel.Step,
    date: Long?,
    startTime: Long,
    length: Int,
    location: String,
    playerCount: Int,
): String {
    var summary = gameName

    if (step == NewPlayViewModel.Step.DATE) {
        summary += " ${context.getString(R.string.on)}..."
    } else if (step > NewPlayViewModel.Step.DATE) {
        date?.let { summary += " ${context.getString(R.string.on)} ${it.asPastDaySpan(context)}" }
    }

    if (startTime > 0L || length > 0) {
        val totalLength = length + if (startTime > 0L) startTime.howManyMinutesOld() else 0
        summary += " ${context.getString(R.string.for_)} $totalLength ${context.getString(R.string.minutes_abbr)}"
    }

    summary += when {
        step == NewPlayViewModel.Step.LOCATION -> " ${context.getString(R.string.at)}..."
        step > NewPlayViewModel.Step.LOCATION -> if (location.isNotBlank()) " ${context.getString(R.string.at)} $location" else ""
        else -> ""
    }
    summary += when {
        (step in NewPlayViewModel.Step.ADD_PLAYERS..NewPlayViewModel.Step.COMMENTS) -> " ${context.getString(R.string.with)}..."
        step > NewPlayViewModel.Step.PLAYERS_WIN -> " ${context.getString(R.string.with)} $playerCount ${context.getString(R.string.players)}"
        else -> ""
    }

    return summary.trim()
}

@PreviewLightDark
@Composable
private fun NewPlayContentDatePreview() {
    BggAppTheme {
        NewPlayContent(
            currentStep = NewPlayViewModel.Step.DATE,
            gameName = "Catan",
            heroImageUrl = "",
            playDate = System.currentTimeMillis(),
            startTime = 0L,
            length = 45,
            location = "Home",
            playerCount = 3,
            onCloseClick = {},
            onToggleTimer = {},
            stepContent = {
                NewPlayDateScreen(
                    selectedDate = System.currentTimeMillis(),
                    lastPlayDate = null,
                    onSelectDate = {},
                )
            },
        )
    }
}

@PreviewLightDark
@Composable
private fun NewPlayContentLocationPreview() {
    BggAppTheme {
        NewPlayContent(
            currentStep = NewPlayViewModel.Step.LOCATION,
            gameName = "Wingspan",
            heroImageUrl = "",
            playDate = System.currentTimeMillis(),
            startTime = 1200000L,
            length = 30,
            location = "Game Club",
            playerCount = 4,
            onCloseClick = {},
            onToggleTimer = {},
            stepContent = {
                NewPlayLocationsScreen(
                    locations = listOf(
                        Location("Home", 5),
                        Location("Game Club", 2),
                    ),
                    onFilterChanged = {},
                    onLocationSelected = {},
                )
            },
        )
    }
}
