@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.graphics.drawable.IconCompat
import com.boardgamegeek.R
import com.boardgamegeek.auth.Authenticator
import com.boardgamegeek.extensions.*
import com.boardgamegeek.filterer.*
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionView
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.pref.SettingsActivity
import com.boardgamegeek.pref.SyncPrefs
import com.boardgamegeek.pref.SyncPrefs.Companion.TIMESTAMP_COLLECTION_COMPLETE
import com.boardgamegeek.sorter.CollectionSorter
import com.boardgamegeek.sorter.CollectionSorterFactory
import com.boardgamegeek.ui.collectionview.*
import com.boardgamegeek.ui.compose.*
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.CollectionViewViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.text.NumberFormat

@AndroidEntryPoint
class CollectionActivity : BaseActivity() {
    private val viewModel by viewModels<CollectionViewViewModel>()

    private enum class BottomSheetType {
        Sort,
        Filter,
        DeleteView,
    }

    private enum class DialogType {
        SaveView,
        ExpansionFilter,
        CollectionStatusFilter,
        FavoriteFilter,
        MyRatingFilter,
        AverageRatingFilter,
        GeekRatingFilter,
        PlayCountFilter,
        AverageWeightFilter,
        GeekRankingFilter,
        PlayTimeFilter,
        PlayerNumberFilter,
        SuggestedAgeFilter,
        YearPublishedFilter,
        CommentFilter,
        PrivateCommentFilter,
        AcquiredFromFilter,
        InventoryLocationFilter,
        CollectionNameFilter,
        RecommendedPlayerCountFilter,
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM_LIST) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "Collection")
            }
        }

        setContent {
            var bottomSheet by remember { mutableStateOf<BottomSheetType?>(null) }
            var dialogType by remember { mutableStateOf<DialogType?>(null) }
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val snackbarHostState = remember { SnackbarHostState() }
            val scrollBehavior = BottomAppBarDefaults.exitAlwaysScrollBehavior()
            val selectedItemIds = remember { mutableStateSetOf<Long>() }
            val inSelectionMode by remember { derivedStateOf { selectedItemIds.isNotEmpty() } }

            val loggedPlayResult by viewModel.loggedPlayResult.observeAsState()
            val errorMessage by viewModel.errorMessage.observeAsState()
            val toastMessage by viewModel.toastMessage.observeAsState()

            val acquiredFromList by viewModel.acquiredFrom.observeAsState(emptyList())
            val inventoryLocationList by viewModel.inventoryLocation.observeAsState(emptyList())

            val initialViewId = intent.getIntExtra(KEY_VIEW_ID, viewModel.defaultViewId.value ?: CollectionViewPrefs.DEFAULT_DEFAULT_ID)
            val views by viewModel.views.observeAsState(emptyList())
            val selectedViewId by viewModel.selectedViewId.observeAsState(initialViewId)
            val selectedViewName by viewModel.selectedViewName.observeAsState()

            val isRefreshing by viewModel.isRefreshing.observeAsState(false)
            val isFiltering by viewModel.isFiltering.observeAsState(false)
            val sorter by viewModel.effectiveSort.observeAsState()
            val effectiveFilters by viewModel.effectiveFilters.observeAsState(emptyList())
            val filters = remember { mutableStateListOf<CollectionFilterer>() }
            LaunchedEffect(effectiveFilters) {
                filters.clear()
                filters.addAll(effectiveFilters)
            }
            val items by viewModel.items.observeAsState(emptyList())
            val syncPlays by viewModel.syncPlays.observeAsState(false)

            LaunchedEffect(Unit) {
                selectView(initialViewId, false)
                viewModel.refresh()
            }

            LaunchedEffect(toastMessage) {
                toastMessage?.getContentIfNotHandled()?.let { toast(it) }
            }
            LaunchedEffect(errorMessage) {
                errorMessage?.getContentIfNotHandled()?.let {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(it)
                    }
                }
            }
            LaunchedEffect(loggedPlayResult) {
                loggedPlayResult?.getContentIfNotHandled()?.let {
                    context.notifyLoggedPlay(it)
                }
            }

            BggAppTheme {
                Drawer(
                    drawerState = drawerState,
                    selectedItem = DrawerItem.Collection,
                ) {
                    Scaffold(
                        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                        topBar = {
                            if (inSelectionMode) {
                                val selectedCollectionItems = items.filter { selectedItemIds.contains(it.internalId) }
                                val quickLogPlayMessage = pluralStringResource(R.plurals.msg_logging_plays, selectedItemIds.size)
                                MultiSelectionTopAppBar(
                                    selectedCount = selectedItemIds.size,
                                    isAuthenticated = Authenticator.isSignedIn(context),
                                    onClear = { selectedItemIds.clear() },
                                    onLogPlay = {
                                        selectedCollectionItems.firstOrNull()?.let {
                                            LogPlayActivity.logPlay(
                                                this@CollectionActivity,
                                                it.gameId,
                                                it.gameName,
                                                it.robustHeroImageUrl,
                                                it.arePlayersCustomSorted,
                                            )
                                        }
                                        selectedItemIds.clear()
                                    },
                                    onLogPlayWizard = {
                                        selectedCollectionItems.firstOrNull()?.let {
                                            NewPlayActivity.start(this@CollectionActivity, it.gameId, it.gameName)
                                        }
                                        selectedItemIds.clear()
                                    },
                                    onQuickLogPlay = {
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(quickLogPlayMessage)
                                        }
                                        selectedCollectionItems.forEach {
                                            viewModel.logQuickPlay(it.gameId, it.gameName)
                                        }
                                        toast(resources.getQuantityString(R.plurals.msg_logging_plays, selectedCollectionItems.size))
                                        selectedItemIds.clear()
                                    },
                                    onShare = {
                                        val shareMethod = "Collection"
                                        if (selectedCollectionItems.size == 1) {
                                            selectedCollectionItems.firstOrNull()?.let {
                                                shareGame(it.gameId, it.gameName, shareMethod, Firebase.analytics)
                                            }
                                        } else {
                                            shareGames(selectedCollectionItems.map { it.gameId to it.gameName }, shareMethod, Firebase.analytics)
                                        }
                                        selectedItemIds.clear()
                                    },
                                    onView = {
                                        selectedCollectionItems.firstOrNull()?.gameId?.let {
                                            linkBgg(it)
                                        }
                                        selectedItemIds.clear()
                                    },
                                )
                            } else {
                                CollectionTopBar(
                                    views = views,
                                    selectedViewId = selectedViewId,
                                    drawerState = drawerState,
                                    onViewSelected = {
                                        selectView(it, true)
                                    },
                                )
                            }
                        },
                        bottomBar = {
                            CollectionBottomAppBar(
                                items,
                                views,
                                sorter,
                                filters,
                                selectedViewId,
                                scrollBehavior = scrollBehavior,
                                onSort = { bottomSheet = BottomSheetType.Sort },
                                onFilter = { bottomSheet = BottomSheetType.Filter },
                                onSaveView = {
                                    dialogType = DialogType.SaveView
                                },
                                onDeleteView = { bottomSheet = BottomSheetType.DeleteView },
                                onShareView = {
                                    shareCollection(
                                        selectedViewId,
                                        selectedViewName.orEmpty(),
                                        sorter,
                                        filters,
                                        items,
                                        context,
                                    )
                                },
                                onRandomGame = {
                                    Firebase.analytics.logEvent("RandomGame", null)
                                    items.random().let {
                                        GameActivity.start(context, it.gameId, it.gameName, it.thumbnailUrl, it.heroImageUrl)
                                    }
                                },
                                onCreateShortcut = {
                                    viewModel.createShortcut()
                                }
                            )
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { contentPadding ->
                        CollectionScreen(
                            items = items,
                            isRefreshing = isRefreshing,
                            isFiltering = isFiltering,
                            sorter = sorter,
                            filters = filters,
                            selectedItemIds = selectedItemIds,
                            onRefresh = { viewModel.refresh() },
                            onItemClick = { item ->
                                if (inSelectionMode) {
                                    selectedItemIds.toggle(item.internalId)
                                } else {
                                    GameActivity.start(
                                        this@CollectionActivity,
                                        item.gameId,
                                        item.gameName,
                                        item.thumbnailUrl,
                                        item.heroImageUrl
                                    )
                                }
                            },
                            onItemLongClick = { item ->
                                selectedItemIds.toggle(item.internalId)
                            },
                            onSortClick = { viewModel.reverseSort() },
                            onFilterClick = { filterType ->
                                dialogType = when (filterType) {
                                    CollectionViewFilterType.Subtype.key -> DialogType.ExpansionFilter
                                    CollectionViewFilterType.CollectionStatus.key -> DialogType.CollectionStatusFilter
                                    CollectionViewFilterType.Favorite.key -> DialogType.FavoriteFilter
                                    CollectionViewFilterType.MyRating.key -> DialogType.MyRatingFilter
                                    CollectionViewFilterType.AverageRating.key -> DialogType.AverageRatingFilter
                                    CollectionViewFilterType.GeekRating.key -> DialogType.GeekRatingFilter
                                    CollectionViewFilterType.PlayCount.key -> DialogType.PlayCountFilter
                                    CollectionViewFilterType.AverageWeight.key -> DialogType.AverageWeightFilter
                                    CollectionViewFilterType.GeekRanking.key -> DialogType.GeekRankingFilter
                                    CollectionViewFilterType.PlayTime.key -> DialogType.PlayTimeFilter
                                    CollectionViewFilterType.NumberOfPlayers.key -> DialogType.PlayerNumberFilter
                                    CollectionViewFilterType.SuggestedAge.key -> DialogType.SuggestedAgeFilter
                                    CollectionViewFilterType.YearPublished.key -> DialogType.YearPublishedFilter
                                    CollectionViewFilterType.Comment.key -> DialogType.CommentFilter
                                    CollectionViewFilterType.PrivateComment.key -> DialogType.PrivateCommentFilter
                                    CollectionViewFilterType.AcquiredFrom.key -> DialogType.AcquiredFromFilter
                                    CollectionViewFilterType.InventoryLocation.key -> DialogType.InventoryLocationFilter
                                    CollectionViewFilterType.CollectionName.key -> DialogType.CollectionNameFilter
                                    CollectionViewFilterType.RecommendedPlayerCount.key -> DialogType.RecommendedPlayerCountFilter
                                    else -> null
                                }
                            },
                            onFilterLongClick = { filterType -> viewModel.removeFilter(filterType) },
                            emptyState = getEmptyStateInfo(filters),
                            onEmptyButtonClick = {
                                startActivity(Intent(this@CollectionActivity, SettingsActivity::class.java))
                            },
                            modifier = Modifier.padding(contentPadding)
                        )
                    }
                }
                bottomSheet?.let {
                    when (it) {
                        BottomSheetType.Sort -> CollectionSortBottomSheet(
                            selectedSort = sorter?.first?.getType(sorter?.second ?: false) ?: CollectionSorterFactory.TYPE_UNKNOWN,
                            playsAreSynced = syncPlays,
                            onSort = { type -> viewModel.setSort(type) },
                            onDismissRequest = { bottomSheet = null },
                        )
                        BottomSheetType.Filter -> CollectionFilterBottomSheet(
                            filters = filters,
                            onFilter = { type ->
                                when (type) {
                                    CollectionViewFilterType.Subtype.key -> {
                                        dialogType = DialogType.ExpansionFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.CollectionStatus.key -> {
                                        dialogType = DialogType.CollectionStatusFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.Favorite.key -> {
                                        dialogType = DialogType.FavoriteFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.MyRating.key -> {
                                        dialogType = DialogType.MyRatingFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.AverageRating.key -> {
                                        dialogType = DialogType.AverageRatingFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.GeekRating.key -> {
                                        dialogType = DialogType.GeekRatingFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.PlayCount.key -> {
                                        dialogType = DialogType.PlayCountFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.AverageWeight.key -> {
                                        dialogType = DialogType.AverageWeightFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.GeekRanking.key -> {
                                        dialogType = DialogType.GeekRankingFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.PlayTime.key -> {
                                        dialogType = DialogType.PlayTimeFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.NumberOfPlayers.key -> {
                                        dialogType = DialogType.PlayerNumberFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.SuggestedAge.key -> {
                                        dialogType = DialogType.SuggestedAgeFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.YearPublished.key -> {
                                        dialogType = DialogType.YearPublishedFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.Comment.key -> {
                                        dialogType = DialogType.CommentFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.PrivateComment.key -> {
                                        dialogType = DialogType.PrivateCommentFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.AcquiredFrom.key -> {
                                        dialogType = DialogType.AcquiredFromFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.InventoryLocation.key -> {
                                        dialogType = DialogType.InventoryLocationFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.CollectionName.key -> {
                                        dialogType = DialogType.CollectionNameFilter
                                        bottomSheet = null
                                    }
                                    CollectionViewFilterType.RecommendedPlayerCount.key -> {
                                        dialogType = DialogType.RecommendedPlayerCountFilter
                                        bottomSheet = null
                                    }
                                    else -> { }
                                }
                            },
                            onDismissRequest = { bottomSheet = null }
                        )
                        BottomSheetType.DeleteView -> DeleteViewBottomSheet(
                            views = views,
                            onDelete = { view -> viewModel.deleteView(view.id, view.name) },
                            onDismissRequest = { bottomSheet = null }
                        )
                    }
                }
                dialogType?.let {
                    when (it) {
                        DialogType.SaveView -> {
                            val initialName = if (selectedViewId <= 0) "" else selectedViewName.orEmpty()
                            val description = createViewDescription(sorter, filters, context)
                            val defaultViewId by viewModel.defaultViewId.observeAsState(CollectionViewPrefs.DEFAULT_DEFAULT_ID)

                            SaveViewDialog(
                                initialName = initialName,
                                description = description,
                                isDefault = (defaultViewId != CollectionViewPrefs.DEFAULT_DEFAULT_ID) && (viewModel.findViewId(initialName) == defaultViewId),
                                findViewId = { name -> viewModel.findViewId(name) },
                                onSave = { name, isDefault ->
                                    viewModel.insert(name, isDefault)
                                },
                                onUpdate = { name, isDefault ->
                                    viewModel.update(name, isDefault)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.ExpansionFilter -> {
                            val filter = filters.filterIsInstance<ExpansionStatusFilterer>().firstOrNull()
                            ExpansionStatusFilterDialog(
                                selectedSubtype = filter?.selectedSubtype ?: 0,
                                onSetSubtype = { selectedSubtype ->
                                    if (selectedSubtype == 0) {
                                        viewModel.removeFilter(CollectionViewFilterType.Subtype.key)
                                    } else {
                                        viewModel.addFilter(ExpansionStatusFilterer().apply {
                                            this.selectedSubtype = selectedSubtype
                                        })
                                    }
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.CollectionStatusFilter -> {
                            val filter = filters.filterIsInstance<CollectionStatusFilterer>().firstOrNull()
                            CollectionStatusFilterDialog(
                                selectedStatuses = filter?.selectedStatuses ?: BooleanArray(0),
                                onSetFilter = { selectedStatuses, shouldJoinWithOr ->
                                    viewModel.addFilter(CollectionStatusFilterer().apply {
                                        this.selectedStatuses = selectedStatuses
                                        this.shouldJoinWithOr = shouldJoinWithOr
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.CollectionStatus.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.FavoriteFilter -> {
                            val filter = filters.filterIsInstance<FavoriteFilterer>().firstOrNull()
                            FavoriteFilterDialog(
                                isFavorite = filter?.isFavorite ?: true,
                                onSetFilter = { isFavorite ->
                                    viewModel.addFilter(FavoriteFilterer().apply {
                                        this.isFavorite = isFavorite
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.Favorite.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.MyRatingFilter -> {
                            val filter = filters.filterIsInstance<MyRatingFilterer>().firstOrNull()
                            RatingFilterDialog(
                                title = stringResource(R.string.menu_my_rating),
                                min = filter?.min ?: RatingFilterer.LOWER_BOUND,
                                max = filter?.max ?: RatingFilterer.UPPER_BOUND,
                                includeUndefined = filter?.includeUndefined ?: false,
                                ignoreRange = filter?.ignoreRange ?: false,
                                onSetFilter = { min, max, includeUndefined, ignoreRange ->
                                    if (!ignoreRange && min == RatingFilterer.LOWER_BOUND && max == RatingFilterer.UPPER_BOUND && !includeUndefined) {
                                        viewModel.removeFilter(CollectionViewFilterType.MyRating.key)
                                    } else {
                                        viewModel.addFilter(MyRatingFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUndefined = includeUndefined
                                            this.ignoreRange = ignoreRange
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.MyRating.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.AverageRatingFilter -> {
                            val filter = filters.filterIsInstance<AverageRatingFilterer>().firstOrNull()
                            RatingFilterDialog(
                                title = stringResource(R.string.menu_average_rating),
                                min = filter?.min ?: RatingFilterer.LOWER_BOUND,
                                max = filter?.max ?: RatingFilterer.UPPER_BOUND,
                                includeUndefined = filter?.includeUndefined ?: false,
                                ignoreRange = filter?.ignoreRange ?: false,
                                onSetFilter = { min, max, includeUndefined, ignoreRange ->
                                    if (!ignoreRange && min == RatingFilterer.LOWER_BOUND && max == RatingFilterer.UPPER_BOUND && !includeUndefined) {
                                        viewModel.removeFilter(CollectionViewFilterType.AverageRating.key)
                                    } else {
                                        viewModel.addFilter(AverageRatingFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUndefined = includeUndefined
                                            this.ignoreRange = ignoreRange
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.AverageRating.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.GeekRatingFilter -> {
                            val filter = filters.filterIsInstance<GeekRatingFilterer>().firstOrNull()
                            RatingFilterDialog(
                                title = stringResource(R.string.menu_geek_rating),
                                min = filter?.min ?: RatingFilterer.LOWER_BOUND,
                                max = filter?.max ?: RatingFilterer.UPPER_BOUND,
                                includeUndefined = filter?.includeUndefined ?: false,
                                ignoreRange = filter?.ignoreRange ?: false,
                                onSetFilter = { min, max, includeUndefined, ignoreRange ->
                                    if (!ignoreRange && min == RatingFilterer.LOWER_BOUND && max == RatingFilterer.UPPER_BOUND && !includeUndefined) {
                                        viewModel.removeFilter(CollectionViewFilterType.GeekRating.key)
                                    } else {
                                        viewModel.addFilter(GeekRatingFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUndefined = includeUndefined
                                            this.ignoreRange = ignoreRange
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.MyRating.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.PlayCountFilter -> {
                            val filter = filters.filterIsInstance<PlayCountFilterer>().firstOrNull()
                            PlayCountFilterDialog(
                                title = stringResource(R.string.menu_play_count),
                                min = filter?.min ?: PlayCountFilterer.LOWER_BOUND,
                                max = filter?.max ?: PlayCountFilterer.UPPER_BOUND,
                                onSetFilter = { min, max ->
                                    if (min == PlayCountFilterer.LOWER_BOUND && max == PlayCountFilterer.UPPER_BOUND) {
                                        viewModel.removeFilter(CollectionViewFilterType.PlayCount.key)
                                    } else {
                                        viewModel.addFilter(PlayCountFilterer().apply {
                                            this.min = min
                                            this.max = max
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.PlayCount.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.AverageWeightFilter -> {
                            val filter = filters.filterIsInstance<AverageWeightFilterer>().firstOrNull()
                            AverageWeightFilterDialog(
                                title = stringResource(R.string.menu_average_weight),
                                min = filter?.min ?: AverageWeightFilterer.LOWER_BOUND,
                                max = filter?.max ?: AverageWeightFilterer.UPPER_BOUND,
                                includeUndefined = filter?.includeUndefined ?: false,
                                ignoreRange = filter?.ignoreRange ?: false,
                                onSetFilter = { min, max, includeUndefined, ignoreRange ->
                                    if (!ignoreRange && min == AverageWeightFilterer.LOWER_BOUND && max == AverageWeightFilterer.UPPER_BOUND && !includeUndefined) {
                                        viewModel.removeFilter(CollectionViewFilterType.AverageWeight.key)
                                    } else {
                                        viewModel.addFilter(AverageWeightFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUndefined = includeUndefined
                                            this.ignoreRange = ignoreRange
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.AverageWeight.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.GeekRankingFilter -> {
                            val filter = filters.filterIsInstance<GeekRankingFilterer>().firstOrNull()
                            GeekRankingFilterDialog(
                                title = stringResource(R.string.menu_geek_ranking),
                                min = filter?.min ?: GeekRankingFilterer.LOWER_BOUND,
                                max = filter?.max ?: GeekRankingFilterer.UPPER_BOUND,
                                includeUnranked = filter?.includeUnranked ?: false,
                                onSetFilter = { min, max, includeUnranked ->
                                    if (min == GeekRankingFilterer.LOWER_BOUND && max == GeekRankingFilterer.UPPER_BOUND && !includeUnranked) {
                                        viewModel.removeFilter(CollectionViewFilterType.GeekRanking.key)
                                    } else {
                                        viewModel.addFilter(GeekRankingFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUnranked = includeUnranked
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.GeekRanking.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.PlayTimeFilter -> {
                            val filter = filters.filterIsInstance<PlayTimeFilterer>().firstOrNull()
                            PlayTimeFilterDialog(
                                title = stringResource(R.string.menu_play_time),
                                min = filter?.min ?: PlayTimeFilterer.LOWER_BOUND,
                                max = filter?.max ?: PlayTimeFilterer.UPPER_BOUND,
                                includeUndefined = filter?.includeUndefined ?: false,
                                onSetFilter = { min, max, includeUndefined ->
                                    if (min == PlayTimeFilterer.LOWER_BOUND && max == PlayTimeFilterer.UPPER_BOUND && !includeUndefined) {
                                        viewModel.removeFilter(CollectionViewFilterType.PlayTime.key)
                                    } else {
                                        viewModel.addFilter(PlayTimeFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUndefined = includeUndefined
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.PlayTime.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.PlayerNumberFilter -> {
                            val filter = filters.filterIsInstance<PlayerNumberFilterer>().firstOrNull()
                            PlayerNumberFilterDialog(
                                title = stringResource(R.string.menu_number_of_players),
                                min = filter?.min ?: 4,
                                max = filter?.max ?: 4,
                                isExact = filter?.isExact ?: false,
                                onSetFilter = { min, max, isExact ->
                                    if (min == PlayerNumberFilterer.LOWER_BOUND && max == PlayerNumberFilterer.UPPER_BOUND && !isExact) {
                                        viewModel.removeFilter(CollectionViewFilterType.NumberOfPlayers.key)
                                    } else {
                                        viewModel.addFilter(PlayerNumberFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.isExact = isExact
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.NumberOfPlayers.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.SuggestedAgeFilter -> {
                            val filter = filters.filterIsInstance<SuggestedAgeFilterer>().firstOrNull()
                            SuggestedAgeFilterDialog(
                                title = stringResource(R.string.menu_suggested_age),
                                min = filter?.min ?: SuggestedAgeFilterer.LOWER_BOUND,
                                max = filter?.max ?: SuggestedAgeFilterer.UPPER_BOUND,
                                includeUndefined = filter?.includeUndefined ?: false,
                                ignoreRange = filter?.ignoreRange ?: false,
                                onSetFilter = { min, max, includeUndefined, ignoreRange ->
                                    if (!ignoreRange && min == SuggestedAgeFilterer.LOWER_BOUND && max == SuggestedAgeFilterer.UPPER_BOUND && !includeUndefined) {
                                        viewModel.removeFilter(CollectionViewFilterType.SuggestedAge.key)
                                    } else {
                                        viewModel.addFilter(SuggestedAgeFilterer().apply {
                                            this.min = min
                                            this.max = max
                                            this.includeUndefined = includeUndefined
                                            this.ignoreRange = ignoreRange
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.SuggestedAge.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.YearPublishedFilter -> {
                            val filter = filters.filterIsInstance<YearPublishedFilterer>().firstOrNull()
                            YearPublishedFilterDialog(
                                title = stringResource(R.string.menu_year_published),
                                min = filter?.min ?: YearPublishedFilterer.LOWER_BOUND,
                                max = filter?.max ?: YearPublishedFilterer.upperBound,
                                onSetFilter = { min, max ->
                                    if (min == YearPublishedFilterer.LOWER_BOUND && max == YearPublishedFilterer.upperBound) {
                                        viewModel.removeFilter(CollectionViewFilterType.YearPublished.key)
                                    } else {
                                        viewModel.addFilter(YearPublishedFilterer().apply {
                                            this.min = min
                                            this.max = max
                                        })
                                    }
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.YearPublished.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.CommentFilter -> {
                            val filter = filters.filterIsInstance<CommentFilter>().firstOrNull()
                            CommentFilterDialog(
                                title = stringResource(R.string.menu_comment),
                                textOperator = filter?.textOperator ?: TextOperator.default,
                                filterText = filter?.filterText.orEmpty(),
                                ignoreCase = filter?.ignoreCase ?: true,
                                onSetFilter = { textOperator, filterText, ignoreCase ->
                                    viewModel.addFilter(CommentFilter().apply {
                                        this.textOperator = textOperator
                                        this.filterText = filterText
                                        this.ignoreCase = ignoreCase
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.Comment.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.PrivateCommentFilter -> {
                            val filter = filters.filterIsInstance<PrivateCommentFilter>().firstOrNull()
                            PrivateCommentFilterDialog(
                                title = stringResource(R.string.menu_private_comment),
                                textOperator = filter?.textOperator ?: TextOperator.default,
                                filterText = filter?.filterText.orEmpty(),
                                ignoreCase = filter?.ignoreCase ?: true,
                                onSetFilter = { textOperator, filterText, ignoreCase ->
                                    viewModel.addFilter(PrivateCommentFilter().apply {
                                        this.textOperator = textOperator
                                        this.filterText = filterText
                                        this.ignoreCase = ignoreCase
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.PrivateComment.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.AcquiredFromFilter -> {
                            val filter = filters.filterIsInstance<AcquiredFromFilter>().firstOrNull()
                            AcquiredFromFilterDialog(
                                title = stringResource(R.string.menu_acquired_from),
                                textOperator = filter?.textOperator ?: TextOperator.default,
                                filterText = filter?.filterText.orEmpty(),
                                ignoreCase = filter?.ignoreCase ?: true,
                                suggestions = acquiredFromList,
                                onSetFilter = { textOperator, filterText, ignoreCase ->
                                    viewModel.addFilter(AcquiredFromFilter().apply {
                                        this.textOperator = textOperator
                                        this.filterText = filterText
                                        this.ignoreCase = ignoreCase
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.AcquiredFrom.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.InventoryLocationFilter -> {
                            val filter = filters.filterIsInstance<InventoryLocationFilter>().firstOrNull()
                            InventoryLocationFilterDialog(
                                title = stringResource(R.string.menu_inventory_location),
                                textOperator = filter?.textOperator ?: TextOperator.default,
                                filterText = filter?.filterText.orEmpty(),
                                ignoreCase = filter?.ignoreCase ?: true,
                                suggestions = inventoryLocationList,
                                onSetFilter = { textOperator, filterText, ignoreCase ->
                                    viewModel.addFilter(InventoryLocationFilter().apply {
                                        this.textOperator = textOperator
                                        this.filterText = filterText
                                        this.ignoreCase = ignoreCase
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.InventoryLocation.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.CollectionNameFilter -> {
                            val filter = filters.filterIsInstance<CollectionNameFilter>().firstOrNull()
                            CollectionNameFilterDialog(
                                title = stringResource(R.string.menu_collection_name),
                                filterText = filter?.filterText.orEmpty(),
                                startsWith = filter?.startsWith ?: false,
                                onSetFilter = { filterText, startsWith ->
                                    viewModel.addFilter(CollectionNameFilter().apply {
                                        this.filterText = filterText
                                        this.startsWith = startsWith
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.CollectionName.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                        DialogType.RecommendedPlayerCountFilter -> {
                            val filter = filters.filterIsInstance<RecommendedPlayerCountFilterer>().firstOrNull()
                            RecommendedPlayerCountFilterDialog(
                                title = stringResource(R.string.menu_recommended_player_count),
                                playerCount = filter?.playerCount ?: 4,
                                recommendation = filter?.recommendation ?: RecommendedPlayerCountFilterer.RECOMMENDED,
                                onSetFilter = { playerCount, recommendation ->
                                    viewModel.addFilter(RecommendedPlayerCountFilterer().apply {
                                        this.playerCount = playerCount
                                        this.recommendation = recommendation
                                    })
                                },
                                onClearFilter = {
                                    viewModel.removeFilter(CollectionViewFilterType.RecommendedPlayerCount.key)
                                },
                                onDismissRequest = { dialogType = null }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun selectView(id: Int, logEvent: Boolean = true) {
        viewModel.selectView(id)
        if (logEvent) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.SELECT_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "CollectionView")
            }
        }
    }

    private fun createViewDescription(sort: Pair<CollectionSorter, Boolean>?, filters: List<CollectionFilterer>, context: Context): String {
        val text = StringBuilder()
        if (filters.isNotEmpty()) {
            text.append(getString(R.string.filtered_by))
            filters.map { "\n\u2022 ${it.description(context.resources)}" }.forEach { text.append(it) }
        }
        text.append("\n\n")
        sort?.let {
            if (it.first.getType(it.second) != CollectionSorterFactory.TYPE_DEFAULT) text.append(
                getString(
                    R.string.sort_description,
                    it.first.description
                )
            )
        }
        return text.trim().toString()
    }

    private fun shareCollection(
        viewId: Int, viewName: String,
        sorter: Pair<CollectionSorter, Boolean>?,
        filters: List<CollectionFilterer>,
        items: List<CollectionItem>,
        context: Context,
    ) {
        val description: String = when {
            viewId > 0 && viewName.isNotEmpty() -> viewName
            filters.isNotEmpty() -> getString(R.string.title_filtered_collection)
            else -> getString(R.string.title_collection)
        }
        val text = StringBuilder(description)
            .append("\n")
            .append("-".repeat(description.length))
            .append("\n")

        val maxGames = 10
        items.take(maxGames).forEach { text.append("\u2022 ${formatGameLink(it.gameId, it.collectionName)}") }
        val leftOverCount = items.size - maxGames
        if (leftOverCount > 0) text.append(getString(R.string.and_more, leftOverCount)).append("\n")

        val username = preferences()[AccountPreferences.KEY_USERNAME, ""]
        val fullName = preferences()[AccountPreferences.KEY_FULL_NAME, ""]
        text.append("\n")
            .append(createViewDescription(sorter, filters, context))
            .append("\n")
            .append("\n")
            .append(getString(R.string.share_collection_complete_footer, "https://www.boardgamegeek.com/collection/user/${username.encodeForUrl()}"))
        this.share(getString(R.string.share_collection_subject, fullName, username), text, R.string.title_share_collection)
    }

    private fun getEmptyStateInfo(filters: List<CollectionFilterer>): CollectionEmptyStateInfo {
        val syncedStatuses = preferences().getSyncStatusesOrDefault()
        return if (syncedStatuses.isEmpty()) {
            CollectionEmptyStateInfo(R.string.empty_collection_sync_off, true)
        } else {
            val lastSyncTimestamp = SyncPrefs.getPrefs(this).getLong(TIMESTAMP_COLLECTION_COMPLETE, 0L)
            if (lastSyncTimestamp == 0L) {
                CollectionEmptyStateInfo(R.string.empty_collection_sync_never, false)
            } else if (filters.isNotEmpty()) {
                val appliedStatuses = filters.filterIsInstance<CollectionStatusFilterer>().firstOrNull()?.getSelectedStatusesSet(resources).orEmpty()
                if (syncedStatuses.containsAll(appliedStatuses)) {
                    CollectionEmptyStateInfo(R.string.empty_collection_filter_on, false)
                } else {
                    CollectionEmptyStateInfo(R.string.empty_collection_filter_on_sync_partial, true)
                }
            } else {
                CollectionEmptyStateInfo(R.string.empty_collection, true)
            }
        }
    }

    companion object {
        private const val KEY_VIEW_ID = "VIEW_ID"

        fun createShortcutInfo(context: Context, viewId: Int, viewName: String): ShortcutInfoCompat {
            val intent = context.intentFor<CollectionActivity>(KEY_VIEW_ID to viewId)
                .clearTask()
                .newTask()
                .apply { action = Intent.ACTION_VIEW }
            return ShortcutInfoCompat.Builder(context, createShortcutName(viewId))
                .setShortLabel(viewName.toShortLabel())
                .setLongLabel(viewName.toLongLabel())
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_shortcut_ic_collection))
                .setIntent(intent)
                .build()
        }

        fun createShortcutName(viewId: Int) = "collection_view-$viewId"
    }
}

@Composable
private fun MultiSelectionTopAppBar(
    selectedCount: Int,
    isAuthenticated: Boolean,
    onClear: () -> Unit = {},
    onLogPlay: () -> Unit = {},
    onLogPlayWizard: () -> Unit = {},
    onQuickLogPlay: () -> Unit = {},
    onShare: () -> Unit = {},
    onView: () -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(pluralStringResource(R.plurals.msg_games_selected, selectedCount, selectedCount))
        },
        modifier = Modifier,
        navigationIcon = {
            IconButton(onClick = { onClear() }) {
                Icon(painterResource(R.drawable.arrow_back_24px), contentDescription = stringResource(R.string.cancel))
            }
        },
        actions = {
            if (isAuthenticated) {
                if (selectedCount == 1) {
                    LogPlayAppBarExpandableActions(onLogPlay, onLogPlayWizard, onQuickLogPlay)
                } else {
                    LogPlayQuickAppBarAction(onQuickLogPlay)
                }
            }
            ShareAppBarAction(onShare)
            if (selectedCount == 1) {
                ViewAppBarAction(onView)
            }
        }
    )
}

@Composable
private fun CollectionTopBar(
    views: List<CollectionView>,
    selectedViewId: Int,
    modifier: Modifier = Modifier,
    drawerState: DrawerState = rememberDrawerState(DrawerValue.Closed),
    onViewSelected: (Int) -> Unit = {},
) {
    val coroutineScope = rememberCoroutineScope()
    var isMenuExpanded by remember { mutableStateOf(false) }
    TopAppBar(
        title = {
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable { isMenuExpanded = !isMenuExpanded }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = views.find { it.id == selectedViewId }?.name ?: stringResource(R.string.title_collection),
                        style = MaterialTheme.typography.titleLarge
                    )
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = isMenuExpanded)
                }
                DropdownMenu(
                    expanded = isMenuExpanded,
                    onDismissRequest = { isMenuExpanded = false }
                ) {
                    views.forEach { view ->
                        DropdownMenuItem(
                            text = { Text(text = view.name) },
                            onClick = {
                                onViewSelected(view.id)
                                isMenuExpanded = false
                            }
                        )
                    }
                }
            }
        },
        modifier = modifier,
        scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState()),
        navigationIcon = { MenuAppBarAction { coroutineScope.launch { drawerState.open() } } },
    )
}

@Preview
@Composable
private fun CollectionTopBarPreview() {
    BggAppTheme {
        CollectionTopBar(
            listOf(
                CollectionView(42, "View Name")
            ),
            42
        )
    }
}

@Composable
private fun CollectionBottomAppBar(
    items: List<CollectionItem>,
    views: List<CollectionView>,
    sorter: Pair<CollectionSorter, Boolean>?,
    filters: List<CollectionFilterer>,
    selectedViewId: Int,
    modifier: Modifier = Modifier,
    scrollBehavior: BottomAppBarScrollBehavior? = null,
    onSort: () -> Unit = {},
    onFilter: () -> Unit = {},
    onSaveView: () -> Unit = {},
    onDeleteView: () -> Unit = {},
    onShareView: () -> Unit = {},
    onRandomGame: () -> Unit = {},
    onCreateShortcut: () -> Unit = {},
) {
    val itemCount by remember(items) { derivedStateOf { items.size } }
    val hasFiltersApplied = filters.isNotEmpty()
    val hasSortApplied = sorter?.let { it.first.getType(it.second) != CollectionSorterFactory.TYPE_DEFAULT } ?: false
    BottomAppBar(
        modifier = modifier,
        scrollBehavior = scrollBehavior,
        actions = {
            Text(
                NumberFormat.getInstance().format(itemCount),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .padding(start = dimensionResource(R.dimen.material_margin_horizontal))
                    .weight(1f)
            )
            SortAppBarAction { onSort() }
            IconButton(onFilter) {
                Icon(
                    painterResource(R.drawable.filter_list_24px),
                    contentDescription = stringResource(R.string.menu_collection_filter_add),
                )
            }
            var showMenu by remember { mutableStateOf(false) }
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                OverflowAppBarAction { showMenu = !showMenu }
                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.save)) },
                        enabled = hasSortApplied || hasFiltersApplied,
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.save_24px),
                                contentDescription = stringResource(R.string.save)
                            )
                        },
                        onClick = {
                            onSaveView()
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.title_delete_view)) },
                        enabled = views.isNotEmpty(),
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.delete_24px),
                                contentDescription = stringResource(R.string.title_delete_view)
                            )
                        },
                        onClick = {
                            onDeleteView()
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_share)) },
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.share_24px),
                                contentDescription = stringResource(R.string.menu_share)
                            )
                        },
                        onClick = {
                            onShareView()
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_collection_random_game)) },
                        enabled = itemCount > 0,
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.random_24px),
                                contentDescription = stringResource(R.string.menu_collection_random_game)
                            )
                        },
                        onClick = {
                            onRandomGame()
                            showMenu = false
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_create_shortcut)) },
                        enabled = selectedViewId != CollectionViewPrefs.DEFAULT_DEFAULT_ID,
                        leadingIcon = {
                            Icon(
                                painterResource(R.drawable.pin_shortcut_24px),
                                contentDescription = stringResource(R.string.menu_create_shortcut)
                            )
                        },
                        onClick = {
                            onCreateShortcut()
                            showMenu = false
                        },
                    )
                }
            }
        }
    )
}

@Preview
@Composable
private fun CollectionBottomAppBarPreview() {
    BggAppTheme {
        CollectionBottomAppBar(
            listOf(CollectionItem(), CollectionItem()),
            emptyList(),
            null,
            emptyList(),
            42,
        )
    }
}
