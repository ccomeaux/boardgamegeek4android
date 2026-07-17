package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class LastPlayDateSorter(context: Context) : CollectionDateSorter(context) {
    override val ascendingSortType: Int
        get() = CollectionViewSortType.PlayDateAscending.key

    override val descendingSortType: Int
        get() = CollectionViewSortType.PlayTimeDescending.key

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_play_date

    override val defaultValueResId = R.string.never

    override fun getTimestamp(item: CollectionItem) = item.lastPlayDate

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.lastPlayDate }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.lastPlayDate }
}
