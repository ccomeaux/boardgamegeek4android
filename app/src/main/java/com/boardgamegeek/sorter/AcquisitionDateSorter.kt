package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class AcquisitionDateSorter(context: Context) : CollectionDateSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.AcquisitionDateAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.AcquisitionDateDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_acquisition_date

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.acquisitionDate }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.acquisitionDate }

    override fun getTimestamp(item: CollectionItem) = item.acquisitionDate
}
