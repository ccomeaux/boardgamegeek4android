package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType
import java.text.DecimalFormat

class GeekRatingSorter(context: Context) : RatingSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.GeekRatingAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.GeekRatingDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_geek_rating

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.geekRating }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.geekRating }

    override val displayFormat = DecimalFormat("0.000")

    override fun getRating(item: CollectionItem) = item.geekRating
}
