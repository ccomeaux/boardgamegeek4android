@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalCoilApi::class)

package com.boardgamegeek.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import coil3.annotation.ExperimentalCoilApi
import com.boardgamegeek.R
import com.boardgamegeek.extensions.startActivity
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.collectionshelf.AddTextDialog
import com.boardgamegeek.ui.collectionshelf.EditRatingDialog
import com.boardgamegeek.ui.compose.*
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.GameCollectionItemViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class GameCollectionItemActivity : BaseActivity() {
    private var internalId = BggContract.INVALID_ID.toLong()
    private var gameId = BggContract.INVALID_ID
    private var gameName = ""
    private var collectionId = BggContract.INVALID_ID
    private var collectionName = ""
    private var thumbnailUrl = ""
    private var heroImageUrl = ""
    private var gameYearPublished = CollectionItem.YEAR_UNKNOWN
    private var collectionYearPublished = CollectionItem.YEAR_UNKNOWN
    //private var imageUrl: String? = null

    private val viewModel by viewModels<GameCollectionItemViewModel>()

    private enum class DialogType {
        DiscardChanges,
        DeleteItem,
        EditComment,
        EditPrivateComment,
        EditWishlistComment,
        EditCondition,
        EditHasParts,
        EditWantParts,
        EditPrivateInfo,
        EditRating,
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        internalId = intent.getLongExtra(KEY_INTERNAL_ID, BggContract.INVALID_ID.toLong())
        gameId = intent.getIntExtra(KEY_GAME_ID, BggContract.INVALID_ID)
        gameName = intent.getStringExtra(KEY_GAME_NAME).orEmpty()
        collectionId = intent.getIntExtra(KEY_COLLECTION_ID, BggContract.INVALID_ID)
        collectionName = intent.getStringExtra(KEY_COLLECTION_NAME).orEmpty()
        thumbnailUrl = intent.getStringExtra(KEY_THUMBNAIL_URL).orEmpty()
        heroImageUrl = intent.getStringExtra(KEY_HERO_IMAGE_URL).orEmpty()
        gameYearPublished = intent.getIntExtra(KEY_GAME_YEAR_PUBLISHED, CollectionItem.YEAR_UNKNOWN)
        collectionYearPublished = intent.getIntExtra(KEY_COLLECTION_YEAR_PUBLISHED, CollectionItem.YEAR_UNKNOWN)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "GameCollectionItem")
                param(FirebaseAnalytics.Param.ITEM_ID, collectionId.toString())
                param(FirebaseAnalytics.Param.ITEM_NAME, collectionName)
            }
        }

        viewModel.setInternalId(internalId)

        setContent {
            val coroutineScope = rememberCoroutineScope()
            val item by viewModel.item.observeAsState()
            val isEditMode by viewModel.isEditMode.observeAsState(false) // TODO make a var in the UI layer only
            val isRefreshing by viewModel.isRefreshing.observeAsState(false)
            val iconColor by viewModel.iconColor.observeAsState()
            //val isItemUpdated by viewModel.isEdited.observeAsState(false) // TODO respect this value before prompting on discard
            val errorMessage by viewModel.error.observeAsState()

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(errorMessage) {
                errorMessage?.getContentIfNotHandled()?.let {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(it.ifBlank { getString(R.string.error_null_username) })
                    }
                }
            }
            var dialogType by remember { mutableStateOf<DialogType?>(null) }
            BggAppTheme {
                BackHandler(enabled = isEditMode) {
                    dialogType = DialogType.DiscardChanges
                }
                Scaffold(
                    topBar = {
                        CollectionItemTopBar(
                            item?.robustName ?: collectionName,
                            item?.collectionYearPublished ?: collectionYearPublished,
                            item?.gameYearPublished ?: gameYearPublished,
                            isEditMode,
                            onUpClick = {
                                if (gameId != BggContract.INVALID_ID) {
                                    GameActivity.startUp(this, gameId, gameName, thumbnailUrl, heroImageUrl)
                                }
                            },
                            onDeleteClick = { dialogType = DialogType.DeleteItem },
                            onDiscardClick = { dialogType = DialogType.DiscardChanges }
                        )
                    },
                    snackbarHost = { ErrorSnackbarHost(snackbarHostState) },
                    floatingActionButton = {
                        Fab(isEditMode) {
                            if (isEditMode) {
                                viewModel.doneEditing()
                            } else {
                                viewModel.enableEditMode()
                            }
                        }
                    }
                ) { contentPadding ->
                    GameCollectionItemScreen(
                        item,
                        isEditMode,
                        isRefreshing,
                        iconColor,
                        thumbnailUrl,
                        heroImageUrl,
                        contentPadding = contentPadding,
                        onRefresh = { viewModel.refresh() },
                        onEditStatus = { status -> viewModel.toggleStatus(status) },
                        onEditComment = { dialogType = DialogType.EditComment },
                        onEditPrivateComment = { dialogType = DialogType.EditPrivateComment },
                        onEditWishlistPriority = { priority -> viewModel.updateWishlistPriority(priority) },
                        onEditWishlistComment = { dialogType = DialogType.EditWishlistComment },
                        onEditCondition = { dialogType = DialogType.EditCondition },
                        onEditWantParts = { dialogType = DialogType.EditWantParts },
                        onEditHasParts = { dialogType = DialogType.EditHasParts },
                        onEditPrivateInfo = { dialogType = DialogType.EditPrivateInfo },
                        onEditRating = { dialogType = DialogType.EditRating },
                        onPaletteGenerated = { viewModel.updateGameColors(it) },
                    )
                    dialogType?.let {
                        when (it) {
                            DialogType.EditComment -> {
                                AddTextDialog(
                                    stringResource(R.string.comment), item?.robustName.orEmpty(), item?.comment.orEmpty(),
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newComment ->
                                        viewModel.updateComment(newComment)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.EditPrivateComment -> {
                                AddTextDialog(
                                    stringResource(R.string.private_comment), item?.robustName.orEmpty(), item?.privateComment.orEmpty(),
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newComment ->
                                        viewModel.updatePrivateComment(newComment)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.EditWishlistComment -> {
                                AddTextDialog(
                                    stringResource(R.string.wishlist_comment), item?.robustName.orEmpty(), item?.wishListComment.orEmpty(),
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newComment ->
                                        viewModel.updateWishlistComment(newComment)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.EditCondition -> {
                                AddTextDialog(
                                    stringResource(R.string.trade_condition), item?.robustName.orEmpty(), item?.conditionText.orEmpty(),
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newComment ->
                                        viewModel.updateCondition(newComment)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.EditHasParts -> {
                                AddTextDialog(
                                    stringResource(R.string.has_parts_list), item?.robustName.orEmpty(), item?.hasPartsList.orEmpty(),
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newComment ->
                                        viewModel.updateHasParts(newComment)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.EditWantParts -> {
                                AddTextDialog(
                                    stringResource(R.string.want_parts_list), item?.robustName.orEmpty(), item?.wantPartsList.orEmpty(),
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newComment ->
                                        viewModel.updateWantParts(newComment)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.EditPrivateInfo -> {
                                item?.let { item ->
                                    EditPrivateInfo(
                                        item = item,
                                        onDismiss = { dialogType = null },
                                        onConfirmation = { privateInfo ->
                                            viewModel.updatePrivateInfo(privateInfo)
                                            dialogType = null
                                        }
                                    )
                                }
                            }
                            DialogType.EditRating -> {
                                EditRatingDialog(
                                    gameName = item?.robustName.orEmpty(),
                                    rating = item?.rating,
                                    onDismiss = { dialogType = null },
                                    onConfirmation = { newRating ->
                                        viewModel.updateRating(newRating)
                                        dialogType = null
                                    }
                                )
                            }
                            DialogType.DiscardChanges -> {
                                AlertDialog(
                                    onDismissRequest = { dialogType = null },
                                    title = { Text(stringResource(R.string.confirm_discard_title)) },
                                    text = { Text(stringResource(R.string.are_you_sure_discard_collection_item)) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            viewModel.reset()
                                            dialogType = null
                                        }) {
                                            Text(stringResource(R.string.discard))
                                        }
                                    },
                                    dismissButton = {
                                        TextButton(onClick = { dialogType = null }) {
                                            Text(stringResource(R.string.cancel))
                                        }
                                    }
                                )
                            }
                            DialogType.DeleteItem -> {
                                AlertDialog(
                                    onDismissRequest = { dialogType = null },
                                    title = { Text(stringResource(R.string.confirm_delete_item_title)) },
                                    text = { Text(stringResource(R.string.are_you_sure_delete_collection_item)) },
                                    confirmButton = {
                                        TextButton(onClick = {
                                            viewModel.delete()
                                            dialogType = null
                                        }) {
                                            Text(stringResource(R.string.delete))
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
        }
    }

    companion object {
        private const val KEY_INTERNAL_ID = "_ID"
        private const val KEY_GAME_ID = "GAME_ID"
        private const val KEY_GAME_NAME = "GAME_NAME"
        private const val KEY_COLLECTION_ID = "COLLECTION_ID"
        private const val KEY_COLLECTION_NAME = "COLLECTION_NAME"
        private const val KEY_THUMBNAIL_URL = "THUMBNAIL_URL"
        private const val KEY_HERO_IMAGE_URL = "HERO_IMAGE_URL"
        private const val KEY_GAME_YEAR_PUBLISHED = "YEAR_PUBLISHED"
        private const val KEY_COLLECTION_YEAR_PUBLISHED = "COLLECTION_YEAR_PUBLISHED"

        fun start(
            context: Context,
            item: CollectionItem
        ) {
            if (item.internalId == BggContract.INVALID_ID.toLong()) return
            return context.startActivity<GameCollectionItemActivity>(
                KEY_INTERNAL_ID to item.internalId,
                KEY_GAME_ID to item.gameId,
                KEY_GAME_NAME to item.gameName,
                KEY_COLLECTION_ID to item.collectionId,
                KEY_COLLECTION_NAME to item.collectionName,
                KEY_THUMBNAIL_URL to item.thumbnailUrl,
                KEY_HERO_IMAGE_URL to item.heroImageUrl,
                KEY_GAME_YEAR_PUBLISHED to item.yearPublished,
                KEY_COLLECTION_YEAR_PUBLISHED to item.collectionYearPublished,
            )
        }
    }
}

@Composable
private fun Fab(isEditMode: Boolean, onClick: () -> Unit = {}) {
    val text = if (isEditMode) stringResource(R.string.save) else stringResource(R.string.edit)
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = { PlainTooltip { Text(text) } },
        state = rememberTooltipState(),
    ) {
        FloatingActionButton(onClick = onClick) {
            AnimatedContent(
                targetState = isEditMode,
                label = "FabContentAnimation",
            ) {
                if (it) {
                    Icon(
                        painterResource(R.drawable.check_24px),
                        contentDescription = text
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.edit_24px),
                        contentDescription = text
                    )
                }
            }
        }
    }
}

@Composable
private fun CollectionItemTopBar(
    name: String,
    collectionYearPublished: Int,
    gameYearPublished: Int,
    isEditMode: Boolean,
    modifier: Modifier = Modifier,
    isDirty: Boolean = false,
    onUpClick: () -> Unit = {},
    onDeleteClick: () -> Unit = {},
    onDiscardClick: () -> Unit = {},
) {
    val title = if (collectionYearPublished == CollectionItem.YEAR_UNKNOWN || collectionYearPublished == gameYearPublished)
        name
    else
        "$name ($collectionYearPublished)"
    TopAppBar(
        title = { Text(title) },
        subtitle = { Text(stringResource(R.string.collection_item)) },
        modifier = modifier,
        navigationIcon = {
            if (isEditMode)
                CloseAppBarAction { onDiscardClick() }
            else
                UpAppBarAction { onUpClick() }
        },
        actions = {
            if (!isEditMode) {
                var isOverflowMenuExpanded by remember { mutableStateOf(false) }
                OverflowAppBarAction { isOverflowMenuExpanded = !isOverflowMenuExpanded }
                DropdownMenu(
                    expanded = isOverflowMenuExpanded,
                    onDismissRequest = { isOverflowMenuExpanded = false }
                ) {
                    if (isDirty) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_discard_changes)) },
                            onClick = {
                                isOverflowMenuExpanded = false
                                onDiscardClick()
                            },
                            leadingIcon = { Icon(painterResource(R.drawable.undo_24px), null) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.delete)) },
                        onClick = {
                            isOverflowMenuExpanded = false
                            onDeleteClick()
                        },
                        leadingIcon = { Icon(painterResource(R.drawable.delete_24px), null) }
                    )
                }
            }
        }
    )
}

@Preview
@Composable
private fun CollectionItemTopBarPreview() {
    BggAppTheme {
        CollectionItemTopBar(
            "A Game of Thrones",
            2014,
            2011,
            false,
        )
    }
}