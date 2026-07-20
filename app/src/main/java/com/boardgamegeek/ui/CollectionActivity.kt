@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.LocalActivity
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.fragment.app.FragmentActivity
import androidx.fragment.compose.AndroidFragment
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.filterer.CollectionFilterer
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionView
import com.boardgamegeek.sorter.CollectionSorter
import com.boardgamegeek.sorter.CollectionSorterFactory
import com.boardgamegeek.ui.collectionview.CollectionFilterBottomSheet
import com.boardgamegeek.ui.collectionview.CollectionSortBottomSheet
import com.boardgamegeek.ui.collectionview.DeleteViewBottomSheet
import com.boardgamegeek.ui.compose.*
import com.boardgamegeek.ui.dialog.CollectionFilterDialogFactory
import com.boardgamegeek.ui.dialog.SaveViewDialogFragment
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.CollectionViewViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.NumberFormat

@AndroidEntryPoint
class CollectionActivity : BaseActivity() {
    private val viewModel by viewModels<CollectionViewViewModel>()

    private enum class BottomSheetType {
        Sort,
        Filter,
        DeleteView,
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
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val snackbarHostState = remember { SnackbarHostState() }

            val loggedPlayResult by viewModel.loggedPlayResult.observeAsState()
            val errorMessage by viewModel.errorMessage.observeAsState()
            val toastMessage by viewModel.toastMessage.observeAsState()

            val initialViewId = intent.getIntExtra(KEY_VIEW_ID, viewModel.defaultViewId.value ?: CollectionViewPrefs.DEFAULT_DEFAULT_ID)
            val views by viewModel.views.observeAsState(emptyList())
            val selectedViewId by viewModel.selectedViewId.observeAsState(initialViewId)
            val selectedViewName by viewModel.selectedViewName.observeAsState()
            selectView(initialViewId, false)

            val sorter by viewModel.effectiveSort.observeAsState()
            val filters by viewModel.effectiveFilters.observeAsState(emptyList())

            val items by viewModel.items.observeAsState(emptyList())
            val syncPlays by viewModel.syncPlays.observeAsState(false)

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
                val activity = LocalActivity.current as? FragmentActivity
                Drawer(
                    drawerState = drawerState,
                    selectedItem = DrawerItem.Collection,
                ) {
                    Scaffold(
                        topBar = {
                            CollectionTopBar(
                                views = views,
                                selectedViewId = selectedViewId,
                                drawerState = drawerState,
                                onViewSelected = {
                                    selectView(it, true)
                                },
                            )
                        },
                        bottomBar = {
                            CollectionBottomAppBar(
                                items,
                                views,
                                sorter,
                                filters,
                                selectedViewId,
                                onSort = { bottomSheet = BottomSheetType.Sort },
                                onFilter = { bottomSheet = BottomSheetType.Filter },
                                onSaveView = {
                                    activity?.supportFragmentManager?.let {
                                        val name = if (selectedViewId <= 0) "" else selectedViewName.orEmpty()
                                        val dialog = SaveViewDialogFragment.newInstance(name, createViewDescription(sorter, filters))
                                        dialog.show(it, "view_save")
                                    }
                                },
                                onDeleteView = { bottomSheet = BottomSheetType.DeleteView },
                                onShareView = {
                                    shareCollection(
                                        selectedViewId,
                                        selectedViewName.orEmpty(),
                                        sorter,
                                        filters,
                                        items,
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
                        AndroidFragment<CollectionFragment>(modifier = Modifier.padding(contentPadding))
                    }
                }
                bottomSheet?.let {
                    val context = LocalContext.current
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
                                CollectionFilterDialogFactory().create(context, type)?.let { dialog ->
                                    dialog.createDialog(this@CollectionActivity, filters.find { filter -> filter.type == type })
                                } ?: Timber.w("Couldn't find a filter dialog of type %s", type)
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

    private fun createViewDescription(sort: Pair<CollectionSorter, Boolean>?, filters: List<CollectionFilterer>): String {
        val text = StringBuilder()
        if (filters.isNotEmpty()) {
            text.append(getString(R.string.filtered_by))
            filters.map { "\n\u2022 ${it.description()}" }.forEach { text.append(it) }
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
            .append(createViewDescription(sorter, filters))
            .append("\n")
            .append("\n")
            .append(getString(R.string.share_collection_complete_footer, "https://www.boardgamegeek.com/collection/user/${username.encodeForUrl()}"))
        this.share(getString(R.string.share_collection_subject, fullName, username), text, R.string.title_share_collection)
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
        actions = {
            Text(
                NumberFormat.getInstance().format(itemCount),
                style = MaterialTheme.typography.titleMedium,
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
            Box(modifier = Modifier.padding(16.dp)) {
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