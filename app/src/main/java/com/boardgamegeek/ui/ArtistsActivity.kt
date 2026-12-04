package com.boardgamegeek.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boardgamegeek.R
import com.boardgamegeek.model.Person
import com.boardgamegeek.ui.compose.*
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.ArtistsViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.util.Date

@AndroidEntryPoint
class ArtistsActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val context = LocalContext.current
            BggAppTheme {
                Drawer {
                    ArtistsScreen(
                        onUpClick = { onBackPressedDispatcher.onBackPressed() },
                        onArtistClick = { id, name -> PersonActivity.startForArtist(context, id, name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistsScreen(
    onUpClick: () -> Unit,
    onArtistClick: (id: Int, name: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ArtistsViewModel = viewModel(),
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    val uiState by viewModel.uiState.collectAsState()

    val successState = uiState as? ArtistsViewModel.UiState.Success
    val artistsCount by remember { derivedStateOf { successState?.artistsByHeader?.values?.sumOf { it.size } ?: 0 } }

    val calculationProgressState = successState?.statsCalculationProgress ?: 0.0f
    val animatedProgress by animateFloatAsState(
        targetValue = calculationProgressState,
        animationSpec = if (calculationProgressState == 0.0f) snap() else ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "StatsCalculationProgress",
    )

    val showProgress by remember {
        derivedStateOf { animatedProgress > 0.0f && animatedProgress < 1.0f }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                ArtistsTopBar(
                    artistsCount = artistsCount,
                    onUpClick = onUpClick,
                    onRefreshClick = { viewModel.calculateStats() },
                    onSortClick = { sortType -> viewModel.sort(sortType) },
                    sortBy = successState?.sortType ?: Person.SortType.Name,
                    scrollBehavior = scrollBehavior,
                )
                if (showProgress) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        strokeCap = StrokeCap.Butt,
                    )
                }
            }
        },
    ) { contentPadding ->
        ArtistsContent(
            uiState = uiState,
            onArtistClick = onArtistClick,
            contentPadding = contentPadding,
        )
    }
}

private enum class ArtistsSort(
    val type: Person.SortType,
    @param:StringRes val labelResId: Int,
) {
    Name(Person.SortType.Name, R.string.menu_sort_name),
    ItemCount(Person.SortType.ItemCount, R.string.menu_sort_item_count),
    Whitmore(Person.SortType.WhitmoreScore, R.string.menu_sort_whitmore_score)
}

@Composable
private fun ArtistsTopBar(
    artistsCount: Int,
    onUpClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSortClick: (Person.SortType) -> Unit,
    sortBy: Person.SortType,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    var expandedMenu by remember { mutableStateOf(false) }
    MediumFlexibleTopAppBar(
        title = { Text(stringResource(id = R.string.title_artists)) },
        subtitle = {
            if (artistsCount > 0) {
                ArtistsSort.entries.find { it.type == sortBy }?.let {
                    Text(stringResource(R.string.count_by_sort, artistsCount, stringResource(it.labelResId)))
                }
            }
        },
        modifier = modifier,
        navigationIcon = { UpAppBarAction { onUpClick() } },
        actions = {
            RefreshAppBarAction(onRefreshClick)
            SortAppBarAction { expandedMenu = true }
            DropdownMenu(
                expanded = expandedMenu,
                onDismissRequest = { expandedMenu = false }
            ) {
                ArtistsSort.entries.forEach { sortItem ->
                    DropdownMenuItem(
                        text = { Text(stringResource(sortItem.labelResId)) },
                        leadingIcon = {
                            RadioButton(
                                selected = (sortItem.type == sortBy),
                                onClick = null
                            )
                        },
                        onClick = {
                            expandedMenu = false
                            onSortClick(sortItem.type)
                        }
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun ArtistsContent(
    uiState: ArtistsViewModel.UiState,
    onArtistClick: (id: Int, name: String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    when (uiState) {
        is ArtistsViewModel.UiState.Loading -> {
            BggLoadingIndicatorBox(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }
        is ArtistsViewModel.UiState.Error -> {
            EmptyFullSizeScrollableContent(
                uiState.message,
                painterResource(R.drawable.artist_24px),
                padding = contentPadding,
            )
        }
        is ArtistsViewModel.UiState.Success -> {
            val artists = uiState.artistsByHeader
            if (artists.isEmpty()) {
                EmptyFullSizeScrollableContent(
                    R.string.empty_artists,
                    painterResource(R.drawable.artist_24px),
                    padding = contentPadding,
                )
            } else {
                LazyColumn(contentPadding = contentPadding) {
                    artists.forEach { (headerText, artistList) ->
                        stickyHeader(key = "header_$headerText") {
                            ListHeader(headerText)
                        }
                        itemsIndexed(
                            items = artistList,
                            key = { _, artist -> artist.id }
                        ) { index, artist ->
                            Column(modifier = Modifier.animateItem()) {
                                PersonListItem(
                                    person = artist,
                                    onClick = { onArtistClick(artist.id, artist.name) },
                                )
                                if (index < artistList.lastIndex) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun ArtistsHeaderPreview() {
    BggAppTheme {
        ArtistsTopBar(
            artistsCount = 1234,
            onUpClick = {},
            onRefreshClick = {},
            onSortClick = {},
            sortBy = Person.SortType.Name,
        )
    }
}

@Preview(heightDp = 256, showBackground = true)
@Composable
private fun ArtistsContentPreview() {
    BggAppTheme {
        ArtistsContent(
            uiState = ArtistsViewModel.UiState.Success(
                sortType = Person.SortType.Name,
                artistsByHeader = mapOf(
                    "A" to listOf(
                        Person(
                            internalId = 42L,
                            id = 1,
                            name = "Chris Comeaux",
                            description = "A dude!",
                            updatedTimestamp = null,
                            thumbnailUrl = "",
                            itemCount = 42,
                            whitmoreScore = 17,
                        ),
                        Person(
                            internalId = 43L,
                            id = 2,
                            name = "Stefan Feld",
                            description = "A dude!",
                            updatedTimestamp = Date(),
                            thumbnailUrl = "",
                            itemCount = 1,
                            whitmoreScore = 0,
                        ),
                    )
                )
            ),
            onArtistClick = { _, _ -> },
        )
    }
}
