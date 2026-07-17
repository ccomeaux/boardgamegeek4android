@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionViewSortType
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlinx.coroutines.launch

private enum class SortOrder {
    Ascending,
    Descending,
}

private class SortEntry(
    val nameResId: Int,
    val ascendingType: CollectionViewSortType,
    val descendingType: CollectionViewSortType,
    val defaultSortOrder: SortOrder,
) {
    fun toggleSort(currentSortKey: Int): CollectionViewSortType {
        return when (currentSortKey) {
            ascendingType.key -> descendingType
            descendingType.key -> ascendingType
            else -> if (defaultSortOrder == SortOrder.Ascending) ascendingType else descendingType
        }
    }
}

private data class SortSection(
    val titleResId: Int,
    val entries: List<SortEntry>
)

@Composable
fun CollectionSortBottomSheet(
    selectedSort: Int,
    modifier: Modifier = Modifier,
    playsAreSynced: Boolean = false,
    onSort: (sortType: Int) -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    val sections = remember {
        listOf(
            SortSection(
                R.string.collection_sort_personal,
                buildList {
                    add(
                        SortEntry(
                            R.string.collection_sort_my_rating,
                            CollectionViewSortType.MyRatingAscending,
                            CollectionViewSortType.MyRatingDescending,
                            SortOrder.Descending,
                        )
                    )
                    add(
                        SortEntry(
                            R.string.collection_sort_wishlist_priority,
                            CollectionViewSortType.WishlistPriorityAscending,
                            CollectionViewSortType.WishlistPriorityDescending,
                            SortOrder.Descending,
                        )
                    )
                    add(
                        SortEntry(
                            nameResId = R.string.collection_sort_play_count,
                            CollectionViewSortType.PlayCountAscending,
                            CollectionViewSortType.PlayCountDescending,
                            SortOrder.Descending,
                        )
                    )
                    if (playsAreSynced) add(
                        SortEntry(
                            nameResId = R.string.collection_sort_play_date,
                            CollectionViewSortType.PlayDateAscending,
                            CollectionViewSortType.PlayDateDescending,
                            SortOrder.Descending,
                        )
                    )
                    add(
                        SortEntry(
                            nameResId = R.string.collection_sort_last_modified,
                            CollectionViewSortType.LastModifiedAscending,
                            CollectionViewSortType.LastModifiedDescending,
                            SortOrder.Descending,
                        )
                    )
                }
            ),
            SortSection(
                R.string.collection_sort_private_info,
                listOf(
                    SortEntry(
                        R.string.acquisition_date,
                        CollectionViewSortType.AcquisitionDateAscending,
                        CollectionViewSortType.AcquisitionDateDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.acquired_from,
                        CollectionViewSortType.AcquiredFromAscending,
                        CollectionViewSortType.AcquiredFromDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_inventory_location,
                        CollectionViewSortType.InventoryLocationAscending,
                        CollectionViewSortType.InventoryLocationDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_price_paid,
                        CollectionViewSortType.PricePaidAscending,
                        CollectionViewSortType.PricePaidDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_current_value,
                        CollectionViewSortType.CurrentValueAscending,
                        CollectionViewSortType.CurrentValueDescending,
                        SortOrder.Descending,
                    ),
                )
            ),
            SortSection(
                R.string.collection_sort_stats,
                listOf(
                    SortEntry(
                        R.string.collection_sort_collection_name,
                        CollectionViewSortType.NameAscending,
                        CollectionViewSortType.NameDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_year_published,
                        CollectionViewSortType.YearPublishedAscending,
                        CollectionViewSortType.YearPublishedDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_play_time,
                        CollectionViewSortType.PlayTimeAscending,
                        CollectionViewSortType.PlayTimeDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        nameResId = R.string.collection_sort_suggested_age,
                        ascendingType = CollectionViewSortType.SuggestedAgeAscending,
                        descendingType = CollectionViewSortType.SuggestedAgeDescending,
                        defaultSortOrder = SortOrder.Ascending,
                    ),
                )
            ),
            SortSection(
                R.string.collection_sort_community,
                listOf(
                    SortEntry(
                        R.string.collection_sort_rank,
                        CollectionViewSortType.RankAscending,
                        CollectionViewSortType.RankDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_geek_rating,
                        CollectionViewSortType.GeekRatingAscending,
                        CollectionViewSortType.GeekRatingDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        R.string.collection_sort_average_rating,
                        CollectionViewSortType.AverageRatingAscending,
                        CollectionViewSortType.AverageRatingDescending,
                        SortOrder.Descending,
                    ),
                    SortEntry(
                        nameResId = R.string.collection_sort_average_weight,
                        ascendingType = CollectionViewSortType.AverageWeightAscending,
                        descendingType = CollectionViewSortType.AverageWeightDescending,
                        defaultSortOrder = SortOrder.Ascending,
                    ),
                )
            ),
            SortSection(
                R.string.collection_sort_local,
                listOf(
                    SortEntry(
                        R.string.collection_sort_last_viewed,
                        CollectionViewSortType.LastViewedAscending,
                        CollectionViewSortType.LastViewedDescending,
                        SortOrder.Descending,
                    )
                )
            )
        )
    }

    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        CollectionSortContent(
            sections = sections,
            selectedSort = selectedSort,
            modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
            onSortClick = {
                onSort(it)
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) onDismissRequest()
                }
            }
        )
    }
}

@Composable
private fun CollectionSortContent(
    sections: List<SortSection>,
    selectedSort: Int,
    modifier: Modifier = Modifier,
    onSortClick: (sortType: Int) -> Unit,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.title_sort_by),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp)
        )
        sections.forEach { section ->
            Text(
                stringResource(section.titleResId),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .heightIn(40.dp)
                    .wrapContentHeight(Alignment.Bottom),
            )
            FlowRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                section.entries.forEach { entry ->
                    SortChip(
                        entry = entry,
                        selectedSort = selectedSort,
                        onSort = onSortClick
                    )
                }
            }
        }
    }
}

@Composable
private fun SortChip(
    entry: SortEntry,
    selectedSort: Int,
    onSort: (sortType: Int) -> Unit,
) {
    AssistChip(
        onClick = { onSort(entry.toggleSort(selectedSort).key) },
        label = { Text(stringResource(entry.nameResId)) },
        leadingIcon = {
            val iconRes = when (selectedSort) {
                entry.ascendingType.key -> R.drawable.ascending_24px
                entry.descendingType.key -> R.drawable.descending_24px
                else -> null
            }
            if (iconRes != null) {
                val contentDescription = if (selectedSort == entry.ascendingType.key) {
                    R.string.ascending
                } else {
                    R.string.descending
                }
                Icon(painterResource(iconRes), stringResource(contentDescription))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun CollectionSortContentPreview() {
    BggAppTheme {
        CollectionSortContent(
            sections = listOf(
                SortSection(
                    R.string.collection_sort_personal,
                    listOf(
                        SortEntry(
                            R.string.collection_sort_my_rating,
                            CollectionViewSortType.MyRatingAscending,
                            CollectionViewSortType.MyRatingDescending,
                            SortOrder.Descending,
                        )
                    )
                )
            ),
            selectedSort = CollectionViewSortType.MyRatingDescending.key,
            onSortClick = {}
        )
    }
}
