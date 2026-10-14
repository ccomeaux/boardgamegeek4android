package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asYear
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class YearPublishedSorter(context: Context) : CollectionSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.YearPublishedAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.YearPublishedDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_year_published

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.gameYearPublished }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.gameYearPublished }

    override fun getHeaderText(item: CollectionItem) = item.gameYearPublished.asYear(context)
}
