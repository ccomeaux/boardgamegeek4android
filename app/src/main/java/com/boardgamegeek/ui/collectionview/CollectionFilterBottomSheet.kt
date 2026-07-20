@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.CollectionFilterer
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlinx.coroutines.launch

private class FilterEntry(
    val nameResId: Int,
    val type: CollectionViewFilterType,
    val checkedIconResId: Int,
)

private data class FilterSection(
    val titleResId: Int,
    val entries: List<FilterEntry>
)

@Composable
fun CollectionFilterBottomSheet(
    filters: List<CollectionFilterer>,
    modifier: Modifier = Modifier,
    onFilter: (filterType: Int) -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        CollectionFilterContent(
            filters = filters.map { it.type },
//            modifier = Modifier.padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
            onFilterClick = {
                onFilter(it.key)
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    if (!sheetState.isVisible) onDismissRequest()
                }
            }
        )
    }
}

@Composable
private fun CollectionFilterContent(
    filters: List<Int>,
    modifier: Modifier = Modifier,
    onFilterClick: (filterType: CollectionViewFilterType) -> Unit = {},
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text(
            stringResource(R.string.title_filter),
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
                    FiltererChip(
                        entry = entry,
                        filters.contains(entry.type.key),
                        onFilter = { onFilterClick(it) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FiltererChip(
    entry: FilterEntry,
    selected: Boolean,
    onFilter: (filterType: CollectionViewFilterType) -> Unit = {},
) {
    InputChip(
        selected = selected,
        onClick = { onFilter(entry.type) },
        label = { Text(stringResource(entry.nameResId)) },
        leadingIcon = { Icon(painterResource(entry.checkedIconResId), stringResource(entry.nameResId)) },
//        trailingIcon = {
//            if (selected)
//                Icon(painterResource(R.drawable.close_24px), null)
//        },
    )
}

private val sections = listOf(
    FilterSection(
        R.string.collection_filter_personal,
        listOf(
            FilterEntry(
                R.string.menu_collection_status,
                CollectionViewFilterType.CollectionStatus,
                R.drawable.ic_baseline_library_books_24,
            ),
            FilterEntry(
                R.string.menu_my_rating,
                CollectionViewFilterType.MyRating,
                R.drawable.star_rate_24px,
            ),
            FilterEntry(
                R.string.menu_comment,
                CollectionViewFilterType.Comment,
                R.drawable.comment_24px,
            ),
            FilterEntry(
                R.string.menu_play_count,
                CollectionViewFilterType.PlayCount,
                R.drawable.log_play_24px,
            ),
        )
    ),
    FilterSection(
        R.string.collection_filter_private_info,
        listOf(
            FilterEntry(
                R.string.menu_acquired_from,
                CollectionViewFilterType.AcquiredFrom,
                R.drawable.shopping_cart_24px,
            ),
            FilterEntry(
                R.string.menu_inventory_location,
                CollectionViewFilterType.InventoryLocation,
                R.drawable.location_24px,
            ),
            FilterEntry(
                R.string.menu_private_comment,
                CollectionViewFilterType.PrivateComment,
                R.drawable.ic_baseline_3p_24, // TODO
            ),
        ),
    ),
    FilterSection(
        R.string.collection_filter_stats,
        listOf(
            FilterEntry(
                R.string.menu_collection_name,
                CollectionViewFilterType.CollectionName,
                R.drawable.ic_baseline_format_quote_24,
            ),
            FilterEntry(
                R.string.menu_expansion_status,
                CollectionViewFilterType.Subtype,
                R.drawable.ic_baseline_flip_to_back_24,
            ),
            FilterEntry(
                R.string.menu_number_of_players,
                CollectionViewFilterType.NumberOfPlayers,
                R.drawable.player_count_24px,
            ),
            FilterEntry(
                R.string.menu_year_published,
                CollectionViewFilterType.YearPublished,
                R.drawable.ic_baseline_calendar_today_24,
            ),
            FilterEntry(
                R.string.menu_play_time,
                CollectionViewFilterType.PlayTime,
                R.drawable.ic_baseline_schedule_24,
            ),
            FilterEntry(
                R.string.menu_suggested_age,
                CollectionViewFilterType.SuggestedAge,
                R.drawable.player_age_24px,
            ),
        ),
    ),
    FilterSection(
        R.string.collection_filter_community,
        listOf(
            FilterEntry(
                R.string.menu_geek_ranking,
                CollectionViewFilterType.GeekRanking,
                R.drawable.ic_baseline_emoji_events_24,
            ),
            FilterEntry(
                R.string.menu_geek_rating,
                CollectionViewFilterType.GeekRating,
                R.drawable.ic_baseline_hotel_class_24,
            ),
            FilterEntry(
                R.string.menu_average_rating,
                CollectionViewFilterType.AverageRating,
                R.drawable.ic_baseline_star_half_24,
            ),
            FilterEntry(
                R.string.menu_recommended_player_count,
                CollectionViewFilterType.RecommendedPlayerCount,
                R.drawable.ic_baseline_group_24,
            ),
            FilterEntry(
                R.string.menu_average_weight,
                CollectionViewFilterType.AverageWeight,
                R.drawable.weight_24px,
            ),
        ),
    ),
    FilterSection(
        R.string.collection_sort_local, // TODO
        listOf(
            FilterEntry(
                R.string.menu_favorite,
                CollectionViewFilterType.Favorite,
                R.drawable.favorite_filled_24px,
            ),
        ),
    ),
)

@Preview(showBackground = true)
@Composable
private fun CollectionSortContentPreview() {
    BggAppTheme {
        CollectionFilterContent(
            filters = listOf(
                CollectionViewFilterType.MyRating.key,
            ),
        )
    }
}
