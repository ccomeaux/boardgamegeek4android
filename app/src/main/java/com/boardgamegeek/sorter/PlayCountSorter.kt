package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType
import java.text.NumberFormat

class PlayCountSorter(context: Context) : CollectionSorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.PlayCountAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.PlayCountDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_play_count

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.numberOfPlays }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.numberOfPlays }

    override fun getHeaderText(item: CollectionItem): String = NumberFormat.getIntegerInstance().format(item.numberOfPlays)

    override fun getDisplayInfo(item: CollectionItem) =
        context.resources.getQuantityString(R.plurals.plays, item.numberOfPlays, getHeaderText(item))
}
