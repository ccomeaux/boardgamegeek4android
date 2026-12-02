package com.boardgamegeek.ui.collectionshelf

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.ui.compose.SmallRating

@Composable
fun BrowseScreen(
    recentlyViewedItems: List<CollectionItem>?,
    friendlessFavorites: List<CollectionItem>?,
    friendless: Int?,
    underratedItems: List<CollectionItem>?,
    modifier: Modifier = Modifier,
) {
    val headerModifier = Modifier.padding(horizontal = 16.dp)
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(top = 8.dp, bottom = 24.dp),
    ) {
        recentlyViewedItems?.let {
            if (it.isNotEmpty()) {
                item {
                    SectionHeader(
                        stringResource(R.string.title_recently_viewed),
                        modifier = headerModifier,
                    )
                }
                item {
                    Shelf(it)
                }
            }
        }

        friendlessFavorites?.let {
            item {
                SectionHeader(
                    stringResource(R.string.title_friendless_favorites),
                    infoText = stringResource(R.string.play_stat_friendless_info),
                    count = friendless,
                    modifier = headerModifier,
                )
            }
            item {
                Shelf(
                    it,
                    badgeContent = { item -> SmallRating(item.rating) },
                )
            }
        }

        underratedItems?.let {
            item {
                SectionHeader(
                    stringResource(R.string.title_hidden_gems),
                    infoText = stringResource(R.string.info_hidden_gems),
                    modifier = headerModifier,
                )
            }
            item {
                Shelf(
                    it,
                    badgeContent = { item -> SmallRating(item.rating) },
                )
            }
        }
    }
}
