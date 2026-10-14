package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class InventoryLocationSorter(context: Context) : CollectionSorter(context) {
    private val nowhere = context.getString(R.string.nowhere_in_angle_brackets)

    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.InventoryLocationAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.InventoryLocationDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_inventory_location

    override fun sortAscending(items: Iterable<CollectionItem>) = items.sortedBy { it.inventoryLocation }

    override fun sortDescending(items: Iterable<CollectionItem>) = items.sortedByDescending { it.inventoryLocation }

    override fun getHeaderText(item: CollectionItem) = item.inventoryLocation.ifBlank { nowhere }
}
