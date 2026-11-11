package com.boardgamegeek.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.PlayPlayer
import com.boardgamegeek.model.Player
import com.boardgamegeek.model.User
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.compose.ColorBox
import com.boardgamegeek.ui.compose.ColorBoxDefaults
import com.boardgamegeek.ui.compose.getTextColor
import com.boardgamegeek.ui.dialog.LogPlayPlayerColorPickerDialog
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme
import com.boardgamegeek.ui.viewmodel.LogPlayerViewModel
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale

@AndroidEntryPoint
class LogPlayerActivity : BaseActivity() {
    private val viewModel by viewModels<LogPlayerViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val gameId = intent.getIntExtra(KEY_GAME_ID, BggContract.INVALID_ID)
        val position = intent.getIntExtra(KEY_POSITION, INVALID_POSITION)
        val gameName = intent.getStringExtra(KEY_GAME_NAME).orEmpty()
        val heroImageUrl = intent.getStringExtra(KEY_HERO_IMAGE_URL).orEmpty()
        val autoPosition = intent.getIntExtra(KEY_AUTO_POSITION, PlayPlayer.SEAT_UNKNOWN)
        val usedColorsArray = intent.getStringArrayExtra(KEY_USED_COLORS)
        val isRequestingToEndPlay = intent.getBooleanExtra(KEY_END_PLAY, false)
        val fabColorInt = intent.getIntExtra(KEY_FAB_COLOR, ContextCompat.getColor(this, R.color.accent))
        val isNewPlayer = intent.getBooleanExtra(KEY_NEW_PLAYER, false)

        val initialPlayer = if (savedInstanceState == null) {
            var p = intent.getParcelableCompat<PlayPlayer>(KEY_PLAYER) ?: PlayPlayer()
            if (autoPosition != PlayPlayer.SEAT_UNKNOWN) {
                p = p.copy(startingPosition = autoPosition.toString())
            }
            p
        } else {
            savedInstanceState.getParcelableCompat(KEY_PLAYER) ?: PlayPlayer()
        }

        val originalPlayer = if (savedInstanceState == null) {
            initialPlayer.copy()
        } else {
            intent.getParcelableCompat<PlayPlayer>(KEY_PLAYER) ?: PlayPlayer()
        }

        val usedColorsList = (usedColorsArray?.toList() ?: emptyList()).filterNot { it == initialPlayer.color }

        viewModel.setGameId(gameId)

        setContent {
            BggAppTheme {
                LogPlayerScreen(
                    viewModel = viewModel,
                    gameName = gameName,
                    heroImageUrl = heroImageUrl,
                    autoPosition = autoPosition,
                    position = position,
                    initialPlayer = initialPlayer,
                    originalPlayer = originalPlayer,
                    usedColors = usedColorsList,
                    isRequestingToEndPlay = isRequestingToEndPlay,
                    fabColorInt = fabColorInt,
                    isNewPlayer = isNewPlayer,
                    savedState = savedInstanceState,
                    onSaveResult = { updatedPlayer, pos ->
                        setResult(RESULT_OK, Intent().apply {
                            putExtra(KEY_PLAYER, updatedPlayer)
                            putExtra(KEY_POSITION, pos)
                        })
                        finish()
                    },
                    onCancelResult = {
                        setResult(RESULT_CANCELED)
                        finish()
                    }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(KEY_PLAYER, currentSavedPlayer)
        outState.putBoolean(KEY_USER_HAS_SHOWN_TEAM_COLOR, currentSavedUserHasShownTeamColor)
        outState.putBoolean(KEY_USER_HAS_SHOWN_POSITION, currentSavedUserHasShownPosition)
        outState.putBoolean(KEY_USER_HAS_SHOWN_SCORE, currentSavedUserHasShownScore)
        outState.putBoolean(KEY_USER_HAS_SHOWN_RATING, currentSavedUserHasShownRating)
        outState.putBoolean(KEY_USER_HAS_SHOWN_NEW, currentSavedUserHasShownNew)
        outState.putBoolean(KEY_USER_HAS_SHOWN_WIN, currentSavedUserHasShownWin)
    }

    companion object {
        const val KEY_GAME_ID = "GAME_ID"
        const val KEY_GAME_NAME = "GAME_NAME"
        const val KEY_HERO_IMAGE_URL = "HERO_IMAGE_URL"
        const val KEY_AUTO_POSITION = "AUTO_POSITION"
        const val KEY_USED_COLORS = "USED_COLORS"
        const val KEY_END_PLAY = "SCORE_SHOWN"
        const val KEY_PLAYER = "PLAYER"
        const val KEY_FAB_COLOR = "FAB_COLOR"
        const val KEY_POSITION = "POSITION"
        const val KEY_NEW_PLAYER = "NEW_PLAYER"
        const val INVALID_POSITION = -1
        const val KEY_USER_HAS_SHOWN_TEAM_COLOR = "USER_HAS_SHOWN_TEAM_COLOR"
        const val KEY_USER_HAS_SHOWN_POSITION = "USER_HAS_SHOWN_POSITION"
        const val KEY_USER_HAS_SHOWN_SCORE = "USER_HAS_SHOWN_SCORE"
        const val KEY_USER_HAS_SHOWN_RATING = "USER_HAS_SHOWN_RATING"
        const val KEY_USER_HAS_SHOWN_NEW = "USER_HAS_SHOWN_NEW"
        const val KEY_USER_HAS_SHOWN_WIN = "USER_HAS_SHOWN_WIN"

        var currentSavedPlayer: PlayPlayer = PlayPlayer()
        var currentSavedUserHasShownTeamColor = false
        var currentSavedUserHasShownPosition = false
        var currentSavedUserHasShownScore = false
        var currentSavedUserHasShownRating = false
        var currentSavedUserHasShownNew = false
        var currentSavedUserHasShownWin = false
    }

    data class LaunchInput(
        val gameId: Int,
        val gameName: String,
        val heroImageUrl: String,
        val isRequestingToEndPlay: Boolean,
        val fabColor: Int,
        val usedColors: List<String>,
        val autoPosition: Int,
    )

    class AddPlayerContract : ActivityResultContract<LaunchInput, PlayPlayer?>() {
        override fun createIntent(context: Context, input: LaunchInput): Intent {
            return Intent(context, LogPlayerActivity::class.java).apply {
                putExtra(KEY_GAME_ID, input.gameId)
                putExtra(KEY_GAME_NAME, input.gameName)
                putExtra(KEY_HERO_IMAGE_URL, input.heroImageUrl)
                putExtra(KEY_END_PLAY, input.isRequestingToEndPlay)
                putExtra(KEY_FAB_COLOR, input.fabColor)
                putExtra(KEY_USED_COLORS, input.usedColors.toTypedArray())
                putExtra(KEY_NEW_PLAYER, true)
                putExtra(KEY_AUTO_POSITION, input.autoPosition)
            }
        }

        override fun parseResult(resultCode: Int, intent: Intent?): PlayPlayer? {
            return if (resultCode == RESULT_OK) {
                intent?.getParcelableCompat<PlayPlayer>(KEY_PLAYER)
            } else null
        }
    }

    class EditPlayerContract : ActivityResultContract<Pair<LaunchInput, Pair<Int, PlayPlayer>>, Pair<Int, PlayPlayer?>>() {
        override fun createIntent(context: Context, input: Pair<LaunchInput, Pair<Int, PlayPlayer>>): Intent {
            return Intent(context, LogPlayerActivity::class.java).apply {
                putExtra(KEY_GAME_ID, input.first.gameId)
                putExtra(KEY_GAME_NAME, input.first.gameName)
                putExtra(KEY_HERO_IMAGE_URL, input.first.heroImageUrl)
                putExtra(KEY_END_PLAY, input.first.isRequestingToEndPlay)
                putExtra(KEY_FAB_COLOR, input.first.fabColor)
                putExtra(KEY_USED_COLORS, input.first.usedColors.toTypedArray())
                putExtra(KEY_NEW_PLAYER, false)
                putExtra(KEY_AUTO_POSITION, input.first.autoPosition)
                putExtra(KEY_POSITION, input.second.first)
                putExtra(KEY_PLAYER, input.second.second)
            }
        }

        override fun parseResult(resultCode: Int, intent: Intent?): Pair<Int, PlayPlayer?> {
            return if (resultCode == RESULT_OK) {
                val position = intent?.getIntExtra(KEY_POSITION, INVALID_POSITION) ?: INVALID_POSITION
                val player = intent?.getParcelableCompat<PlayPlayer>(KEY_PLAYER)
                position to player
            } else INVALID_POSITION to null
        }
    }
}

@Composable
private fun LogPlayerScreen(
    viewModel: LogPlayerViewModel,
    gameName: String,
    heroImageUrl: String,
    autoPosition: Int,
    position: Int,
    initialPlayer: PlayPlayer,
    originalPlayer: PlayPlayer,
    usedColors: List<String>,
    isRequestingToEndPlay: Boolean,
    fabColorInt: Int,
    isNewPlayer: Boolean,
    savedState: Bundle?,
    onSaveResult: (PlayPlayer, Int) -> Unit,
    onCancelResult: () -> Unit,
) {
    val players by viewModel.players.observeAsState(emptyList())
    val users by viewModel.users.observeAsState(emptyList())
    val colors by viewModel.colors.observeAsState(emptyList())

    LogPlayerContent(
        gameName = gameName,
        heroImageUrl = heroImageUrl,
        autoPosition = autoPosition,
        position = position,
        initialPlayer = initialPlayer,
        originalPlayer = originalPlayer,
        usedColors = usedColors,
        isRequestingToEndPlay = isRequestingToEndPlay,
        fabColorInt = fabColorInt,
        isNewPlayer = isNewPlayer,
        savedState = savedState,
        players = players,
        users = users,
        colors = colors,
        onSaveResult = onSaveResult,
        onCancelResult = onCancelResult,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LogPlayerContent(
    gameName: String,
    heroImageUrl: String,
    autoPosition: Int,
    position: Int,
    initialPlayer: PlayPlayer,
    originalPlayer: PlayPlayer,
    usedColors: List<String>,
    isRequestingToEndPlay: Boolean,
    fabColorInt: Int,
    isNewPlayer: Boolean,
    savedState: Bundle? = null,
    players: List<Player> = emptyList(),
    users: List<User> = emptyList(),
    colors: List<String> = emptyList(),
    onSaveResult: (PlayPlayer, Int) -> Unit = { _, _ -> },
    onCancelResult: () -> Unit = {},
) {
    val context = LocalContext.current
    val hasAutoPosition = autoPosition != PlayPlayer.SEAT_UNKNOWN

    val nameState = rememberTextFieldState(initialPlayer.name)
    val usernameState = rememberTextFieldState(initialPlayer.username)
    val colorState = rememberTextFieldState(initialPlayer.color)
    val startingPositionState = rememberTextFieldState(initialPlayer.startingPosition)
    val scoreState = rememberTextFieldState(initialPlayer.score)
    val ratingState = rememberTextFieldState(if (initialPlayer.rating == PlayPlayer.DEFAULT_RATING) "" else initialPlayer.rating.toString())

    val name = nameState.text.toString()
    val username = usernameState.text.toString()
    val color = colorState.text.toString()
    val startingPosition = startingPositionState.text.toString()
    val score = scoreState.text.toString()
    val ratingText = ratingState.text.toString()

    var isNew by rememberSaveable { mutableStateOf(initialPlayer.isNew) }
    var isWin by rememberSaveable { mutableStateOf(initialPlayer.isWin) }

    var userHasShownTeamColor by rememberSaveable {
        mutableStateOf(savedState?.getBoolean(LogPlayerActivity.KEY_USER_HAS_SHOWN_TEAM_COLOR) ?: false)
    }
    var userHasShownPosition by rememberSaveable {
        mutableStateOf(savedState?.getBoolean(LogPlayerActivity.KEY_USER_HAS_SHOWN_POSITION) ?: false)
    }
    var userHasShownScore by rememberSaveable {
        mutableStateOf((savedState?.getBoolean(LogPlayerActivity.KEY_USER_HAS_SHOWN_SCORE) ?: false) || isRequestingToEndPlay)
    }
    var userHasShownRating by rememberSaveable {
        mutableStateOf(savedState?.getBoolean(LogPlayerActivity.KEY_USER_HAS_SHOWN_RATING) ?: false)
    }
    var userHasShownNew by rememberSaveable {
        mutableStateOf(savedState?.getBoolean(LogPlayerActivity.KEY_USER_HAS_SHOWN_NEW) ?: false)
    }
    var userHasShownWin by rememberSaveable {
        mutableStateOf(savedState?.getBoolean(LogPlayerActivity.KEY_USER_HAS_SHOWN_WIN) ?: false)
    }

    var isPositionNumeric by rememberSaveable { mutableStateOf(true) }
    var isScoreNumeric by rememberSaveable { mutableStateOf(true) }

    var showDiscardDialog by remember { mutableStateOf(false) }
    var showAddFieldDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }

    val currentPlayer = remember(name, username, color, startingPosition, score, ratingText, isNew, isWin) {
        initialPlayer.copy(
            name = name.trim(),
            username = username.trim(),
            color = color.trim(),
            startingPosition = startingPosition.trim(),
            score = score.trim(),
            rating = ratingText.trim().toDoubleOrNull() ?: 0.0,
            isNew = isNew,
            isWin = isWin,
        )
    }

    // TODO delete this section? I think it's duplicating logic
    LaunchedEffect(
        currentPlayer,
        userHasShownTeamColor,
        userHasShownPosition,
        userHasShownScore,
        userHasShownRating,
        userHasShownNew,
        userHasShownWin
    ) {
        LogPlayerActivity.currentSavedPlayer = currentPlayer
        LogPlayerActivity.currentSavedUserHasShownTeamColor = userHasShownTeamColor
        LogPlayerActivity.currentSavedUserHasShownPosition = userHasShownPosition
        LogPlayerActivity.currentSavedUserHasShownScore = userHasShownScore
        LogPlayerActivity.currentSavedUserHasShownRating = userHasShownRating
        LogPlayerActivity.currentSavedUserHasShownNew = userHasShownNew
        LogPlayerActivity.currentSavedUserHasShownWin = userHasShownWin
    }

    val onSave = {
        onSaveResult(currentPlayer, position)
    }

    val onCancel = {
        if (currentPlayer.copy(userId = null, uiId = 0, internalId = 0) == originalPlayer.copy(userId = null, uiId = 0, internalId = 0)) {
            onCancelResult()
        } else {
            showDiscardDialog = true
        }
    }

    BackHandler { onCancel() }

    // TODO we should show if the property starts out set; otherwise, deleting a color will make the field disappear
    val prefs = remember { context.preferences() }
    val showTeamColor = prefs.showLogPlayerTeamColor() || userHasShownTeamColor || color.isNotEmpty()
    val showPosition = !hasAutoPosition && (prefs.showLogPlayerPosition() || userHasShownPosition || startingPosition.isNotEmpty())
    val showScore = prefs.showLogPlayerScore() || userHasShownScore || score.isNotEmpty()
    val showRating = prefs.showLogPlayerRating() || userHasShownRating || ratingText.isNotEmpty() || (ratingText.toDoubleOrNull() ?: 0.0) > 0
    val showNew = prefs.showLogPlayerNew() || userHasShownNew || isNew
    val showWin = prefs.showLogPlayerWin() || userHasShownWin || isWin

    val scoreFocusRequester = remember { FocusRequester() }
    val teamColorFocusRequester = remember { FocusRequester() }
    val positionFocusRequester = remember { FocusRequester() }
    val ratingFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        if (isRequestingToEndPlay) {
            scoreFocusRequester.requestFocus()
        }
    }

    val teamColorLabel = stringResource(R.string.team_color)
    val startingPositionLabel = stringResource(R.string.starting_position)
    val scoreLabel = stringResource(R.string.score)
    val ratingLabel = stringResource(R.string.rating)
    val newLabel = stringResource(R.string.new_label)
    val winLabel = stringResource(R.string.win)

    val addableFields = remember(
        showTeamColor, showPosition, showScore, showRating, showNew, showWin,
        teamColorLabel, startingPositionLabel, scoreLabel, ratingLabel, newLabel, winLabel
    ) {
        buildList {
            if (!showTeamColor) add(teamColorLabel)
            if (!hasAutoPosition && !showPosition) add(startingPositionLabel)
            if (!showScore) add(scoreLabel)
            if (!showRating) add(ratingLabel)
            if (!showNew) add(newLabel)
            if (!showWin) add(winLabel)
        }
    }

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
                title = {},
                navigationIcon = {
                    TextButton(onClick = onCancel) {
                        Icon(
                            painter = painterResource(R.drawable.close_24px),
                            contentDescription = stringResource(R.string.close)
                        )
                    }
                },
                actions = {
                    Button(onClick = onSave) {
                        Text(stringResource(R.string.save))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                },
            )
        },
        // TODO Look to replace this with a FAB Menu = https://m3.material.io/components/fab-menu/specs
        floatingActionButton = {
            if (addableFields.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showAddFieldDialog = true },
                    containerColor = containerColor,
                    contentColor = contentColor,
                    modifier = Modifier.imePadding(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.add_24px),
                        contentDescription = stringResource(R.string.add_field)
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            HeaderView(
                gameName = gameName,
                heroImageUrl = heroImageUrl,
                autoPosition = autoPosition,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Name Field
                var isNameExpanded by remember { mutableStateOf(false) }
                val nameResults = remember(name, players, users) {
                    val playerListFiltered = if (name.isEmpty()) players else {
                        players.filter { it.name.contains(name, ignoreCase = true) }
                    }
                    val playerResults = playerListFiltered.map { player ->
                        PlayerNameResult(
                            title = player.userFullName?.ifBlank { player.name } ?: player.name,
                            subtitle = player.username,
                            avatarUrl = player.userAvatarUrl,
                            username = player.username,
                            nickname = player.name,
                        )
                    }
                    val userListFiltered = if (name.isEmpty()) users else {
                        users.filter {
                            it.username.contains(name, ignoreCase = true) ||
                                    it.firstName.contains(name, ignoreCase = true) ||
                                    it.lastName.contains(name, ignoreCase = true) ||
                                    it.fullName.contains(name, ignoreCase = true) ||
                                    it.playNickname.contains(name, ignoreCase = true)
                        }
                    }
                    val usernames = playerResults.map { it.username }.toSet()
                    val userResults = userListFiltered
                        .filterNot { usernames.contains(it.username) }
                        .map { user ->
                            PlayerNameResult(
                                title = user.playNickname.ifBlank { user.fullName },
                                subtitle = if (user.playNickname.isBlank()) user.username else "${user.fullName} (${user.username})",
                                avatarUrl = user.avatarUrl,
                                username = user.username,
                                nickname = user.playNickname.ifBlank { user.fullName },
                            )
                        }
                    playerResults + userResults
                }

                ExposedDropdownMenuBox(
                    expanded = isNameExpanded,
                    onExpandedChange = { isNameExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        state = nameState,
                        label = { Text(stringResource(R.string.player_name)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.face_24px),
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isNameExpanded)
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                    )
                    if (nameResults.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = isNameExpanded,
                            onDismissRequest = { isNameExpanded = false },
                            modifier = Modifier
                                .exposedDropdownSize()
                                .requiredSizeIn(maxHeight = 240.dp)
                        ) {
                            nameResults.forEach { result ->
                                DropdownMenuItem(
                                    text = {
                                        PlayerDropdownRow(
                                            title = result.title,
                                            subtitle = result.subtitle,
                                            avatarUrl = result.avatarUrl
                                        )
                                    },
                                    onClick = {
                                        nameState.setTextAndPlaceCursorAtEnd(result.nickname)
                                        if (result.username.isNotBlank()) {
                                            usernameState.setTextAndPlaceCursorAtEnd(result.username)
                                        }
                                        isNameExpanded = false
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                )
                            }
                        }
                    }
                }

                // Username Field
                var isUsernameExpanded by remember { mutableStateOf(false) }
                val usernameResults = remember(username, players, users) {
                    val playerListFiltered = if (username.isEmpty()) {
                        players.filter { it.username.isNotBlank() }.distinctBy { it.username }
                    } else {
                        players.filter { it.username.isNotBlank() && it.username.startsWith(username, ignoreCase = true) }.distinctBy { it.username }
                    }
                    val playerResults = playerListFiltered.map { player ->
                        BuddyNameResult(
                            title = player.userFullName?.ifBlank { player.name } ?: player.name,
                            subtitle = player.username,
                            avatarUrl = player.userAvatarUrl,
                            username = player.username,
                            nickname = player.name,
                        )
                    }
                    val userListFiltered = if (username.isEmpty()) users else {
                        users.filter { it.username.startsWith(username, ignoreCase = true) }
                    }
                    val usernames = playerResults.map { it.username }.toSet()
                    val userResults = userListFiltered
                        .filterNot { usernames.contains(it.username) }
                        .map { user ->
                            BuddyNameResult(
                                title = user.playNickname.ifBlank { user.fullName },
                                subtitle = if (user.playNickname.isBlank()) user.username else "${user.fullName} (${user.username})",
                                avatarUrl = user.avatarUrl,
                                username = user.username,
                                nickname = user.playNickname.ifBlank { user.fullName },
                            )
                        }
                    playerResults + userResults
                }

                ExposedDropdownMenuBox(
                    expanded = isUsernameExpanded,
                    onExpandedChange = { isUsernameExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        state = usernameState,
                        label = { Text(stringResource(R.string.username)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.person_24px),
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = isUsernameExpanded)
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                    )
                    if (usernameResults.isNotEmpty()) {
                        ExposedDropdownMenu(
                            expanded = isUsernameExpanded,
                            onDismissRequest = { isUsernameExpanded = false },
                            modifier = Modifier
                                .exposedDropdownSize()
                                .requiredSizeIn(maxHeight = 240.dp)
                        ) {
                            usernameResults.forEach { result ->
                                DropdownMenuItem(
                                    text = {
                                        PlayerDropdownRow(
                                            title = result.title,
                                            subtitle = result.subtitle,
                                            avatarUrl = result.avatarUrl
                                        )
                                    },
                                    onClick = {
                                        usernameState.setTextAndPlaceCursorAtEnd(result.username)
                                        if (result.nickname.isNotBlank()) {
                                            nameState.setTextAndPlaceCursorAtEnd(result.nickname)
                                        }
                                        isUsernameExpanded = false
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                )
                            }
                        }
                    }
                }

                // Team/Color Field
                if (showTeamColor) {
                    var isColorExpanded by remember { mutableStateOf(false) }
                    val colorFilteredList = remember(color, colors) {
                        if (color.isEmpty()) colors else {
                            colors.filter { it.contains(color, ignoreCase = true) }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = isColorExpanded,
                            onExpandedChange = { isColorExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                state = colorState,
                                label = { Text(stringResource(R.string.team_color)) },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.color_24px),
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isColorExpanded)
                                },
                                lineLimits = TextFieldLineLimits.SingleLine,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    keyboardType = KeyboardType.Text
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(teamColorFocusRequester)
                                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable)
                            )
                            if (colorFilteredList.isNotEmpty()) {
                                ExposedDropdownMenu(
                                    expanded = isColorExpanded,
                                    onDismissRequest = { isColorExpanded = false },
                                    modifier = Modifier
                                        .exposedDropdownSize()
                                        .requiredSizeIn(maxHeight = 200.dp)
                                ) {
                                    colorFilteredList.forEach { colorName ->
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(text = colorName)
                                                    ColorBox(colorName = colorName, size = ColorBoxDefaults.sizeSmall)
                                                }
                                            },
                                            onClick = {
                                                colorState.setTextAndPlaceCursorAtEnd(colorName)
                                                isColorExpanded = false
                                            },
                                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(color.isKnownColor()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            ColorBox(
                                colorName = color,
                                size = ColorBoxDefaults.sizeMedium,
                                modifier = Modifier.clickable { showColorPicker = true }
                            )
                        }
                    }
                }

                // Starting Position Field
                if (showPosition) {
                    OutlinedTextField(
                        state = startingPositionState,
                        label = { Text(stringResource(R.string.starting_position)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.sort_24px),
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { isPositionNumeric = !isPositionNumeric }) {
                                Icon(
                                    painter = painterResource(
                                        if (isScoreNumeric) R.drawable.dialpad_24px
                                        else R.drawable.keyboard_keys_24px
                                    ),
                                    contentDescription = null
                                )
                            }
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = if (isPositionNumeric) {
                            KeyboardOptions(keyboardType = KeyboardType.Number)
                        } else {
                            KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                keyboardType = KeyboardType.Text
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(positionFocusRequester)
                    )
                }

                // Score Field
                if (showScore) {
                    OutlinedTextField(
                        state = scoreState,
                        label = { Text(stringResource(R.string.score)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.trophy_24px),
                                contentDescription = null
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { isScoreNumeric = !isScoreNumeric }) {
                                Icon(
                                    painter = painterResource(
                                        if (isScoreNumeric) R.drawable.dialpad_24px
                                        else R.drawable.keyboard_keys_24px
                                    ),
                                    contentDescription = null
                                )
                            }
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = if (isScoreNumeric) {
                            KeyboardOptions(keyboardType = KeyboardType.Number)
                        } else {
                            KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                keyboardType = KeyboardType.Text
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(scoreFocusRequester)
                    )
                }

                // TODO move to common code
                val ratingIsValid by remember {
                    derivedStateOf {
                        val text = ratingState.text.toString()
                        if (text.isEmpty()) return@derivedStateOf true
                        val ratingValue = text.toDoubleOrNull()
                        ratingValue == null || ratingValue in 1.0..10.0
                    }
                }

                // Rating Field
                if (showRating) {
                    OutlinedTextField(
                        state = ratingState,
                        label = { Text(stringResource(R.string.rating)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.star_rate_24px),
                                contentDescription = null
                            )
                        },
                        lineLimits = TextFieldLineLimits.SingleLine,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        isError = !ratingIsValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(ratingFocusRequester)
                    )
                }

                // New Switch
                if (showNew) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.new_label),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Switch(
                            checked = isNew,
                            onCheckedChange = { isNew = it }
                        )
                    }
                }

                // Win Switch
                if (showWin) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.win),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Switch(
                            checked = isWin,
                            onCheckedChange = { isWin = it }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    if (showDiscardDialog) {
        val playerResString = stringResource(R.string.player)
        val playerLowerName = remember(playerResString) { playerResString.lowercase(Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            text = {
                Text(
                    stringResource(
                        if (isNewPlayer) R.string.discard_new_message else R.string.discard_changes_message,
                        playerLowerName
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(stringResource(R.string.keep_editing))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onCancelResult()
                    }
                ) {
                    Text(stringResource(R.string.discard))
                }
            }
        )
    }

    if (showAddFieldDialog) {
        AlertDialog(
            onDismissRequest = { showAddFieldDialog = false },
            title = { Text(stringResource(R.string.add_field)) },
            text = {
                Column {
                    addableFields.forEach { fieldName ->
                        Text(
                            text = fieldName,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showAddFieldDialog = false
                                    when (fieldName) {
                                        teamColorLabel -> {
                                            userHasShownTeamColor = true
                                            teamColorFocusRequester.requestFocus()
                                        }
                                        startingPositionLabel -> {
                                            userHasShownPosition = true
                                            positionFocusRequester.requestFocus()
                                        }
                                        scoreLabel -> {
                                            userHasShownScore = true
                                            scoreFocusRequester.requestFocus()
                                        }
                                        ratingLabel -> {
                                            userHasShownRating = true
                                            ratingFocusRequester.requestFocus()
                                        }
                                        newLabel -> {
                                            userHasShownNew = true
                                            isNew = true
                                        }
                                        winLabel -> {
                                            userHasShownWin = true
                                            isWin = true
                                        }
                                    }
                                    FirebaseAnalytics.getInstance(context).logEvent("AddField") {
                                        param(FirebaseAnalytics.Param.CONTENT_TYPE, "Player")
                                        param(FirebaseAnalytics.Param.ITEM_NAME, fieldName)
                                    }
                                }
                                .padding(vertical = 12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddFieldDialog = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showColorPicker) {
        LogPlayPlayerColorPickerDialog(
            title = stringResource(R.string.team_color),
            onDismissRequest = { showColorPicker = false },
            featuredColors = colors,
            selectedColor = color,
            disabledColors = usedColors,
            onColorSelected = { (colorName, _) ->
                colorState.setTextAndPlaceCursorAtEnd(colorName)
                showColorPicker = false
            }
        )
    }
}

@Composable
private fun HeaderView(
    gameName: String,
    heroImageUrl: String,
    autoPosition: Int,
    modifier: Modifier = Modifier,
) {
    val hasAutoPosition = autoPosition != PlayPlayer.SEAT_UNKNOWN
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.image_header_height))
    ) {
        if (heroImageUrl.isNotEmpty()) {
            AsyncImage(
                model = heroImageUrl,
                contentDescription = null,
                error = ColorPainter(colorResource(R.color.no_image)),
                placeholder = ColorPainter(colorResource(R.color.no_image)),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f))
                .padding(
                    start = dimensionResource(R.dimen.material_indent_horizontal),
                    end = dimensionResource(R.dimen.material_margin_horizontal)
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            if (hasAutoPosition) {
                Column {
                    Text(
                        text = gameName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.extendedColorScheme.current.onDarkSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.generic_player, autoPosition),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.extendedColorScheme.current.onDarkSurfaceVariant,
                    )
                }
            } else {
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

@Composable
private fun PlayerDropdownRow(
    title: String,
    subtitle: String,
    avatarUrl: String?,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        AsyncImage(
            model = avatarUrl,
            contentDescription = null,
            placeholder = painterResource(R.drawable.person_image_empty),
            error = painterResource(R.drawable.person_image_empty),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            if (title.isNotEmpty()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class PlayerNameResult(
    val title: String,
    val subtitle: String,
    val avatarUrl: String?,
    val username: String,
    val nickname: String,
)

private data class BuddyNameResult(
    val title: String,
    val subtitle: String,
    val avatarUrl: String?,
    val username: String,
    val nickname: String,
)

@PreviewLightDark
@Preview(showBackground = true)
@Composable
private fun LogPlayerContentPreview() {
    BggAppTheme {
        LogPlayerContent(
            gameName = "Puerto Rico",
            heroImageUrl = "",
            autoPosition = PlayPlayer.SEAT_UNKNOWN,
            position = 0,
            initialPlayer = PlayPlayer(
                name = "John Doe",
                username = "johndoe",
                color = "Blue",
                startingPosition = "1",
                score = "100",
                rating = 8.0,
                isNew = false,
                isWin = true,
            ),
            originalPlayer = PlayPlayer(),
            usedColors = listOf("Red", "Green"),
            isRequestingToEndPlay = false,
            fabColorInt = 0,
            isNewPlayer = false,
            colors = listOf("Blue", "Red", "Green", "Yellow"),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun LogPlayerContentAutoPositionPreview() {
    BggAppTheme {
        LogPlayerContent(
            gameName = "Puerto Rico",
            heroImageUrl = "",
            autoPosition = 1,
            position = 0,
            initialPlayer = PlayPlayer(
                name = "Jane Smith",
                username = "janesmith",
                color = "Red",
                startingPosition = "1",
                score = "95",
                rating = 9.0,
                isNew = true,
                isWin = false,
            ),
            originalPlayer = PlayPlayer(),
            usedColors = listOf("Blue"),
            isRequestingToEndPlay = false,
            fabColorInt = 0,
            isNewPlayer = true,
            colors = listOf("Blue", "Red", "Green", "Yellow"),
        )
    }
}
