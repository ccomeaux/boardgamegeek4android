package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asPastDaySpan
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class LastViewedSorter(context: Context) : CollectionSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.LastViewedAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.LastViewedDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_last_viewed

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.lastViewedDate }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.lastViewedDate }

    override fun getHeaderText(item: CollectionItem) = item.lastViewedDate.asPastDaySpan(context).toString()

    override fun getDisplayInfo(item: CollectionItem) = null

    override fun getTimestamp(item: CollectionItem) = item.lastViewedDate
}
