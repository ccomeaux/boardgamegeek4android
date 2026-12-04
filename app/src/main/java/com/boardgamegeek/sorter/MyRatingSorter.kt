package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asPersonalRating
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType
import java.text.DecimalFormat

class MyRatingSorter(context: Context) : RatingSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.MyRatingAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.MyRatingDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_my_rating

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.rating }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.rating }

    override val displayFormat = DecimalFormat("0.0")

    override fun getRating(item: CollectionItem) = item.rating

    override fun getRatingText(item: CollectionItem) = getRating(item).asPersonalRating(context)
}
