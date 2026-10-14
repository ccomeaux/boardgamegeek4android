package com.boardgamegeek.ui

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.annotation.ColorInt
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.startActivity
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.compose.*
import com.boardgamegeek.ui.compose.ListItemDefaults
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme
import com.boardgamegeek.ui.viewmodel.GameColorsViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.android.awaitFrame
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.Color as ComposeColor

@AndroidEntryPoint
class GameColorsActivity : BaseActivity() {
    private val viewModel by viewModels<GameColorsViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val gameId = intent.getIntExtra(KEY_GAME_ID, BggContract.INVALID_ID)
        val gameName = intent.getStringExtra(KEY_GAME_NAME).orEmpty()
        val iconColor = intent.getIntExtra(KEY_ICON_COLOR, Color.TRANSPARENT)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM_LIST) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "GameColors")
                param(FirebaseAnalytics.Param.ITEM_ID, gameId.toString())
                param(FirebaseAnalytics.Param.ITEM_NAME, gameName)
            }
        }

        viewModel.setGameId(gameId)

        setContent {
            val colors by viewModel.colors.observeAsState(emptyList())
            BggAppTheme {
                GameColorsContent(
                    colors = colors,
                    iconColor = iconColor,
                    gameName = gameName,
                    onUpClick = {
                        GameActivity.startUp(this, gameId, gameName)
                        finish()
                    },
                    onRemoveColor = { viewModel.removeColor(it) },
                    onRemoveColors = { viewModel.removeColors(it) },
                    onClearColors = { viewModel.clearColors() },
                    onAddColor = { viewModel.addColor(it) },
                    onComputeColors = { viewModel.computeColors() },
                )
            }
        }
    }

    companion object {
        private const val KEY_GAME_ID = "GAME_ID"
        private const val KEY_GAME_NAME = "GAME_NAME"
        private const val KEY_ICON_COLOR = "ICON_COLOR"

        fun start(context: Context, gameId: Int, gameName: String, @ColorInt iconColor: Int) {
            context.startActivity<GameColorsActivity>(
                KEY_GAME_ID to gameId,
                KEY_GAME_NAME to gameName,
                KEY_ICON_COLOR to iconColor
            )
        }
    }
}

@Composable
private fun GameColorsContent(
    colors: List<String>,
    iconColor: Int,
    gameName: String?,
    onUpClick: () -> Unit = {},
    onRemoveColor: (String) -> Unit = {},
    onRemoveColors: (List<String>) -> Unit = {},
    onClearColors: () -> Unit = {},
    onAddColor: (String) -> Unit = {},
    onComputeColors: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current

    var selectedColors by remember { mutableStateOf(setOf<String>()) }
    val isSelectionMode by remember { derivedStateOf { selectedColors.isNotEmpty() } }
    var showAddColorDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = isSelectionMode) {
        selectedColors = emptySet()
    }

    Scaffold(
        topBar = {
            GameColorsTopBar(
                isSelectionMode = isSelectionMode,
                selectedCount = selectedColors.size,
                gameName = gameName,
                onCloseSelection = { selectedColors = emptySet() },
                onDeleteSelected = {
                    val toDelete = selectedColors.toList()
                    onRemoveColors(toDelete)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getQuantityString(R.plurals.msg_colors_deleted, toDelete.size, toDelete.size)
                        )
                    }
                    selectedColors = emptySet()
                },
                onClearColors = onClearColors,
                onUpClick = onUpClick,
                onComputeColors = {
                    onComputeColors()
                    scope.launch {
                        snackbarHostState.showSnackbar(resources.getString(R.string.msg_colors_generated))
                    }
                }
            )
        },
        floatingActionButton = {
            GameColorsFAB(
                iconColor = iconColor,
                isVisible = !isSelectionMode,
                onClick = { showAddColorDialog = true }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        GameColorsList(
            colors = colors,
            selectedColors = selectedColors,
            isSelectionMode = isSelectionMode,
            onColorClick = { color ->
                selectedColors = if (selectedColors.contains(color)) {
                    selectedColors - color
                } else {
                    selectedColors + color
                }
            },
            onColorLongClick = { color ->
                selectedColors = setOf(color)
            },
            onRemoveColor = onRemoveColor,
            onAddColor = onAddColor,
            onComputeColors = onComputeColors,
            snackbarHostState = snackbarHostState,
            scope = scope,
            resources = resources,
            modifier = Modifier.padding(padding)
        )
    }

    if (showAddColorDialog) {
        AddColorToGameDialog(
            onDismiss = { showAddColorDialog = false },
            onAddColor = { color ->
                onAddColor(color)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddColorToGameDialog(
    modifier: Modifier = Modifier,
    initialColor: String = "",
    onDismiss: () -> Unit = {},
    onAddColor: (color: String) -> Unit = {},
) {
    val textFieldState = rememberTextFieldState(initialColor)
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isInspection = LocalInspectionMode.current

    val dialogContent = @Composable {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.title_add_color),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    state = textFieldState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = {
                        val text = textFieldState.text.toString()
                        if (text.isNotBlank()) {
                            onAddColor(text.trim())
                        }
                        onDismiss()
                    },
                    shape = MaterialTheme.shapes.small,
                    label = { Text(stringResource(R.string.color_name)) },
                    trailingIcon = {
                        if (textFieldState.text.isNotEmpty()) {
                            IconButton(onClick = { textFieldState.clearText() }) {
                                Icon(
                                    painter = painterResource(R.drawable.clear_24px),
                                    contentDescription = stringResource(R.string.clear),
                                )
                            }
                        }
                    },
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val text = textFieldState.text.toString()
                            if (text.isNotBlank()) {
                                onAddColor(text.trim())
                            }
                            onDismiss()
                        },
                    ) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }

    if (isInspection) {
        dialogContent()
    } else {
        BasicAlertDialog(
            onDismissRequest = onDismiss,
            content = dialogContent,
        )

        LaunchedEffect(Unit) {
            awaitFrame()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameColorsTopBar(
    isSelectionMode: Boolean,
    selectedCount: Int,
    gameName: String?,
    onCloseSelection: () -> Unit,
    onDeleteSelected: () -> Unit,
    onClearColors: () -> Unit,
    onUpClick: () -> Unit,
    onComputeColors: () -> Unit,
) {
    AnimatedContent(
        targetState = isSelectionMode,
        label = "TopAppBarAnimation"
    ) { targetState ->
        if (targetState) {
            TopAppBar(
                title = { Text(pluralStringResource(R.plurals.msg_colors_selected, selectedCount, selectedCount)) },
                navigationIcon = {
                    CloseAppBarAction(onCloseSelection)
                },
                actions = {
                    IconButton(onClick = onDeleteSelected) {
                        Icon(painterResource(R.drawable.delete_24px), contentDescription = stringResource(R.string.menu_delete))
                    }
                }
            )
        } else {
            TopAppBar(
                title = { Text(stringResource(R.string.title_colors)) },
                subtitle = {
                    if (!gameName.isNullOrBlank()) {
                        Text(
                            text = gameName,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                },
                navigationIcon = { UpAppBarAction(onUpClick) },
                actions = {
                    IconButton(onClick = onComputeColors) {
                        Icon(
                            painterResource(R.drawable.ic_baseline_color_lens_24),
                            contentDescription = stringResource(R.string.menu_colors_generate)
                        )
                    }
                    var showClearConfirm by remember { mutableStateOf(false) }
                    IconButton(onClick = { showClearConfirm = true }) {
                        Icon(
                            painter = painterResource(R.drawable.delete_24px),
                            contentDescription = stringResource(R.string.clear),
                        )
                    }
                    if (showClearConfirm) {
                        AlertDialog(
                            onDismissRequest = { showClearConfirm = false },
                            title = { Text(stringResource(R.string.are_you_sure_clear_colors)) },
                            confirmButton = {
                                TextButton(onClick = {
                                    onClearColors()
                                    showClearConfirm = false
                                }) {
                                    Text(stringResource(R.string.clear))
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showClearConfirm = false }) {
                                    Text(stringResource(R.string.cancel))
                                }
                            }
                        )
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun GameColorsFAB(
    iconColor: Int,
    isVisible: Boolean,
    onClick: () -> Unit = {},
) {
    val containerColor = if (iconColor == Color.TRANSPARENT) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        remember(iconColor) { ComposeColor(iconColor) }
    }
    val extendedColorScheme = MaterialTheme.extendedColorScheme.current
    val contentColor = if (iconColor == Color.TRANSPARENT) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        containerColor.getTextColor(extendedColorScheme)
    }
    FloatingActionButton(
        onClick = onClick,
        containerColor = containerColor,
        contentColor = contentColor,
        modifier = Modifier.animateFloatingActionButton(
            visible = isVisible,
            alignment = Alignment.Center,
        )
    ) {
        Icon(painterResource(R.drawable.add_24px), contentDescription = stringResource(R.string.title_add_color))
    }
}

@Composable
private fun GameColorsList(
    colors: List<String>,
    selectedColors: Set<String>,
    isSelectionMode: Boolean,
    onColorClick: (String) -> Unit,
    onColorLongClick: (String) -> Unit,
    onRemoveColor: (String) -> Unit,
    onAddColor: (String) -> Unit,
    onComputeColors: () -> Unit,
    snackbarHostState: SnackbarHostState,
    scope: CoroutineScope,
    resources: Resources,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize()
    ) {
        if (colors.isEmpty()) {
            EmptyContent(
                text = stringResource(R.string.empty_colors),
                iconPainter = painterResource(R.drawable.color_24px),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
            ) {
                Button(
                    onClick = onComputeColors,
                    modifier = Modifier.padding(top = 16.dp)
                ) {
                    Text(stringResource(R.string.empty_player_colors_button))
                }
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(colors, key = { it }) { color ->
                    val isSelected = selectedColors.contains(color)
                    val dismissState = rememberSwipeToDismissBoxState()
                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = { SwipeToDeleteBackground() },
                        onDismiss = { dismissValue ->
                            if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                                scope.launch {
                                    dismissState.snapTo(SwipeToDismissBoxValue.Settled)
                                    onRemoveColor(color)
                                    val result = snackbarHostState.showSnackbar(
                                        message = resources.getString(R.string.msg_color_deleted, color),
                                        actionLabel = resources.getString(R.string.undo),
                                        withDismissAction = true,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        onAddColor(color)
                                    }
                                }
                            }
                        },
                        enableDismissFromStartToEnd = false,
                        content = {
                            ColorListItem(
                                colorName = color,
                                isSelected = isSelected,
                                isSelectionMode = isSelectionMode,
                                onClick = { onColorClick(color) },
                                onLongClick = { onColorLongClick(color) }
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorListItem(
    colorName: String,
    isSelectionMode: Boolean,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ListItemDefaults.twoLineHeight)
            .combinedClickable(
                onLongClick = if (isSelectionMode) null else onLongClick,
                onClick = if (isSelectionMode) onClick else ({})
            ),
        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(ListItemDefaults.paddingValues),
        ) {
            ColorBox(colorName)
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = colorName,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GameColorsContentPreview() {
    BggAppTheme {
        GameColorsContent(
            colors = listOf("Red", "Blue", "Green", "Yellow", "Purple", "Orange", "White", "Black"),
            iconColor = Color.RED,
            gameName = "Catan"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GameColorsContentEmptyPreview() {
    BggAppTheme {
        GameColorsContent(
            colors = emptyList(),
            iconColor = Color.TRANSPARENT,
            gameName = "Catan"
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AddColorToGameDialogPreview() {
    BggAppTheme {
        AddColorToGameDialog()
    }
}
