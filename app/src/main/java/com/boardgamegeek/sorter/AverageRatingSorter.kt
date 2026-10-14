package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType
import java.text.DecimalFormat

class AverageRatingSorter(context: Context) : RatingSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.AverageRatingAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.AverageRatingDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_average_rating

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.averageRating }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.averageRating }

    override val displayFormat = DecimalFormat("0.00")

    override fun getRating(item: CollectionItem) = item.averageRating
}
