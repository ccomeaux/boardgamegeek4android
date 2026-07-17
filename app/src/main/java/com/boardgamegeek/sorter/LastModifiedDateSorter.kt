package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class LastModifiedDateSorter(context: Context) : CollectionDateSorter(context) {
    override val ascendingSortType: Int
        get() = CollectionViewSortType.LastModifiedAscending.key

    override val descendingSortType: Int
        get() = CollectionViewSortType.LastModifiedDescending.key

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_last_modified

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.lastModifiedDate }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.lastModifiedDate }

    override fun getTimestamp(item: CollectionItem) = item.lastModifiedDate
}
