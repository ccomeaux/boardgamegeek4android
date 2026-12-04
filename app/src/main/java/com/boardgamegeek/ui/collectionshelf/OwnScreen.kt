package com.boardgamegeek.ui.collectionshelf

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asPastDaySpan
import com.boardgamegeek.extensions.asPercentage
import com.boardgamegeek.model.CollectionItem

@Composable
fun OwnScreen(
    growthRate: Int?,
    utilization: Double?,
    ownedItems: Pair<List<CollectionItem>, Int>?,
    ownedExpansions: Pair<List<CollectionItem>, Int>?,
    ownedAccessories: Pair<List<CollectionItem>, Int>?,
    recentlyAcquired: Pair<List<CollectionItem>, Int>?,
    hawt: List<CollectionItem>?,
    modifier: Modifier = Modifier,
) {
    val headerModifier = Modifier.padding(horizontal = 16.dp)
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
    ) {
        growthRate?.let {
            item {
                InformationText(stringResource(R.string.msg_growth_rate, it))
            }
        }
        utilization?.let {
            item {
                InformationText(stringResource(R.string.msg_utilization, it.asPercentage()))
            }
        }
        ownedItems?.let {
            item {
                SectionHeader(
                    stringResource(R.string.title_owned_games),
                    count = it.second,
                    modifier = headerModifier,
                )
            }
            item {
                Shelf(it.first)
            }
        }
        ownedExpansions?.let {
            item {
                SectionHeader(
                    stringResource(R.string.title_owned_expansions),
                    count = it.second,
                    modifier = headerModifier,
                )
            }
            item {
                Shelf(it.first)
            }
        }
        ownedAccessories?.let {
            if (it.second > 0) {
                item {
                    SectionHeader(
                        stringResource(R.string.title_owned_accessories),
                        count = it.second,
                        modifier = headerModifier,
                    )
                }
                item {
                    Shelf(it.first)
                }
            }
        }
        recentlyAcquired?.let {
            item {
                SectionHeader(
                    stringResource(R.string.title_recently_acquired),
                    infoText = stringResource(R.string.info_recently_acquired),
                    count = it.second,
                    modifier = headerModifier,
                )
            }
            item {
                Shelf(it.first) { item ->
                    SmallBadge(item.acquisitionDate.asPastDaySpan(LocalContext.current).toString())
                }
            }
        }
        hawt?.let {
            item {
                SectionHeader(
                    stringResource(R.string.title_hawt),
                    infoText = stringResource(R.string.info_hawt),
                    modifier = headerModifier,
                )
            }
            item {
                Shelf(it)
            }
        }
    }
}
