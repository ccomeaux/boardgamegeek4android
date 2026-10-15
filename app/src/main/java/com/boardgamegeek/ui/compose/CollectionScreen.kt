package com.boardgamegeek.ui.compose

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.AndroidUiModes.UI_MODE_NIGHT_YES
import androidx.compose.ui.tooling.preview.AndroidUiModes.UI_MODE_TYPE_NORMAL
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.AverageRatingFilterer
import com.boardgamegeek.filterer.CollectionFilterer
import com.boardgamegeek.filterer.ExpansionStatusFilterer
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.sorter.CollectionSorter
import com.boardgamegeek.sorter.CollectionSorterFactory
import com.boardgamegeek.sorter.PlayCountSorter
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun CollectionScreen(
    items: List<CollectionItem>,
    isRefreshing: Boolean,
    isFiltering: Boolean,
    sorter: Pair<CollectionSorter, Boolean>?,
    filters: List<CollectionFilterer>,
    selectedItemIds: Set<Long>,
    onRefresh: () -> Unit,
    onItemClick: (CollectionItem) -> Unit,
    onItemLongClick: (CollectionItem) -> Unit,
    onSortClick: () -> Unit,
    onFilterClick: (CollectionViewFilterType) -> Unit,
    onFilterLongClick: (CollectionViewFilterType) -> Unit,
    emptyState: CollectionEmptyStateInfo,
    onEmptyButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (items.isEmpty()) {
                        CollectionEmptyState(
                            info = emptyState,
                            onButtonClick = onEmptyButtonClick,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        CollectionList(
                            items = items,
                            sorter = sorter?.first,
                            selectedItemIds = selectedItemIds,
                            onItemClick = onItemClick,
                            onItemLongClick = onItemLongClick,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                AnimatedVisibility(
                    visible = filters.any { it.isValid } || (sorter != null && sorter.first.getType(sorter.second) != CollectionSorterFactory.TYPE_DEFAULT),
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    CollectionFilterSortChips(
                        sorter = sorter,
                        filters = filters,
                        modifier = Modifier.fillMaxWidth(),
                        onSortClick = onSortClick,
                        onFilterClick = onFilterClick,
                        onFilterLongClick = onFilterLongClick,
                    )
                }
            }
        }

        if (isFiltering) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun CollectionList(
    items: List<CollectionItem>,
    sorter: CollectionSorter?,
    selectedItemIds: Set<Long>,
    onItemClick: (CollectionItem) -> Unit,
    onItemLongClick: (CollectionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    // TODO move this into the viewmodel
    val groupedItems = remember(items, sorter) {
        if (sorter == null) {
            mapOf("" to items)
        } else {
            items.groupBy { sorter.getHeaderText(it) ?: "" }
        }
    }

    LazyColumn(modifier = modifier.fillMaxSize()) {
        groupedItems.forEach { (header, sectionItems) ->
            if (header.isNotEmpty()) {
                stickyHeader {
                    ListHeader(
                        headerText = header,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            items(
                items = sectionItems,
                key = { it.internalId }
            ) { item ->
                CollectionItemListItem(
                    name = item.collectionName,
                    thumbnailUrl = item.thumbnailUrl,
                    yearPublished = item.yearPublished,
                    isFavorite = item.isFavorite,
                    infoText = sorter?.getDisplayInfo(item),
                    rating = sorter?.getRating(item),
                    timestamp = sorter?.getTimestamp(item),
                    isSelected = selectedItemIds.contains(item.internalId),
                    onClick = { onItemClick(item) },
                    onLongClick = { onItemLongClick(item) }
                )
            }
        }
    }
}

@Composable
private fun CollectionFilterSortChips(
    sorter: Pair<CollectionSorter, Boolean>?,
    filters: List<CollectionFilterer>,
    modifier: Modifier = Modifier,
    onSortClick: () -> Unit = {},
    onFilterClick: (CollectionViewFilterType) -> Unit = {},
    onFilterLongClick: (CollectionViewFilterType) -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier,
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            sorter?.let { (sorterObj, ascending) ->
                if (sorterObj.getType(ascending) != CollectionSorterFactory.TYPE_DEFAULT) {
                    item(key = "sorter_${sorterObj.getType(ascending)}") {
                        FilterChip(
                            selected = true,
                            onClick = onSortClick,
                            label = { Text(sorterObj.description) },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(if (ascending) R.drawable.arrow_downward_24px else R.drawable.arrow_upward_24px),
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }
            }

            items(
                items = filters.filter { it.isValid },
                key = { filter -> "${filter.type}_${filter.deflate()}" }
            ) { filter ->
                FilterChip(
                    selected = true,
                    onClick = { onFilterClick(filter.type) },
                    label = { Text(filter.chipText(LocalResources.current)) },
                    leadingIcon = if (filter.iconResourceId != CollectionFilterer.INVALID_ICON) {
                        {
                            Icon(
                                painter = painterResource(filter.iconResourceId),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    trailingIcon = {
                        IconButton(
                            onClick = { onFilterLongClick(filter.type) },
                            modifier = Modifier.size(18.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.close_24px),
                                contentDescription = stringResource(R.string.close),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Chip Row Light")
@Preview(showBackground = true, name = "Chip Row Dark", uiMode = UI_MODE_NIGHT_YES or UI_MODE_TYPE_NORMAL) //, widthDp = 400, heightDp = 100)
@Composable
private fun CollectionFilterSortChipsPreview() {
    BggAppTheme {
        CollectionFilterSortChips(
            PlayCountSorter(LocalContext.current) to true,
            listOf(
                AverageRatingFilterer(),
                ExpansionStatusFilterer(),
            ),
        )
    }
}

data class CollectionEmptyStateInfo(
    @param:StringRes val textResId: Int,
    val showButton: Boolean
)

@Composable
private fun CollectionEmptyState(
    info: CollectionEmptyStateInfo,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyContent(
        text = stringResource(info.textResId),
        iconPainter = painterResource(R.drawable.game_24px),
        modifier = modifier.padding(16.dp)
    ) {
        if (info.showButton) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onButtonClick) {
                Text(stringResource(R.string.title_settings))
            }
        }
    }
}

@Preview(showBackground = true, name = "Empty State")
@Composable
private fun CollectionScreenEmptyPreview() {
    BggAppTheme {
        CollectionScreen(
            items = emptyList(),
            isRefreshing = false,
            isFiltering = false,
            sorter = null,
            filters = emptyList(),
            selectedItemIds = emptySet(),
            onRefresh = {},
            onItemClick = {},
            onItemLongClick = {},
            onSortClick = {},
            onFilterClick = {},
            onFilterLongClick = {},
            emptyState = CollectionEmptyStateInfo(R.string.empty_collection, true),
            onEmptyButtonClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Empty State With Filters")
@Composable
private fun CollectionScreenEmptyWithFiltersPreview() {
    BggAppTheme {
        CollectionScreen(
            items = emptyList(),
            isRefreshing = false,
            isFiltering = false,
            sorter = PlayCountSorter(LocalContext.current) to true,
            filters = listOf(AverageRatingFilterer()),
            selectedItemIds = emptySet(),
            onRefresh = {},
            onItemClick = {},
            onItemLongClick = {},
            onSortClick = {},
            onFilterClick = {},
            onFilterLongClick = {},
            emptyState = CollectionEmptyStateInfo(R.string.empty_collection_filter_on, false),
            onEmptyButtonClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Data State")
@Composable
private fun CollectionScreenPreview_WithData() {
    val sampleItems = listOf(
        CollectionItem(internalId = 1, collectionName = "Wingspan", gameYearPublished = 2019, rating = 8.1),
        CollectionItem(internalId = 2, collectionName = "Gloomhaven", gameYearPublished = 2017, rating = 8.7),
        CollectionItem(internalId = 3, collectionName = "Terraforming Mars", gameYearPublished = 2016, rating = 8.4)
    )
    BggAppTheme {
        CollectionScreen(
            items = sampleItems,
            isRefreshing = false,
            isFiltering = false,
            sorter = null,
            filters = emptyList(),
            selectedItemIds = emptySet(),
            onRefresh = {},
            onItemClick = {},
            onItemLongClick = {},
            onSortClick = {},
            onFilterClick = {},
            onFilterLongClick = {},
            emptyState = CollectionEmptyStateInfo(R.string.empty_collection, true),
            onEmptyButtonClick = {}
        )
    }
}

@Preview(showBackground = true, name = "Filtering State")
@Composable
private fun CollectionScreenPreview_Filtering() {
    val sampleItems = listOf(
        CollectionItem(internalId = 1, collectionName = "Wingspan", gameYearPublished = 2019, rating = 8.1),
    )
    BggAppTheme {
        CollectionScreen(
            items = sampleItems,
            isRefreshing = false,
            isFiltering = true,
            sorter = null,
            filters = emptyList(),
            selectedItemIds = emptySet(),
            onRefresh = {},
            onItemClick = {},
            onItemLongClick = {},
            onSortClick = {},
            onFilterClick = {},
            onFilterLongClick = {},
            emptyState = CollectionEmptyStateInfo(R.string.empty_collection, true),
            onEmptyButtonClick = {}
        )
    }
}
