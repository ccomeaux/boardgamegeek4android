package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class WishlistPrioritySorter(context: Context) : CollectionSorter(context) {
    private val priorityDescriptions = context.resources.getStringArray(R.array.wishlist_priority)

    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.WishlistPriorityAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.WishlistPriorityDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_wishlist_priority

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.wishListPriority }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.wishListPriority }

    override fun getHeaderText(item: CollectionItem): String {
        return priorityDescriptions.getOrNull(item.wishListPriority) ?: priorityDescriptions[0]
    }
}
