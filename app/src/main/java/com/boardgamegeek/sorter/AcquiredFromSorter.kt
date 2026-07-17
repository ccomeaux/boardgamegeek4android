package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class AcquiredFromSorter(context: Context) : CollectionSorter(context) {
    private val nowhere = context.getString(R.string.nowhere_in_angle_brackets)

    override val ascendingSortType: Int
        get() = CollectionViewSortType.AcquiredFromAscending.key

    override val descendingSortType: Int
        get() = CollectionViewSortType.AcquiredFromDescending.key

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_acquired_from

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.acquiredFrom }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.acquiredFrom }

    override fun getHeaderText(item: CollectionItem) = item.acquiredFrom.ifBlank { nowhere }
}
