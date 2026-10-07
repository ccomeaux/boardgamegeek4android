package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class InventoryLocationFilter : CollectionTextFilter() {
    override val type = CollectionViewFilterType.InventoryLocation.key

    override val iconResourceId: Int
        get() = R.drawable.location_24px

    override fun chipText(resources: Resources) = super.chipText(resources.getString(R.string.at))

    override fun description(resources: Resources) = super.description(resources, resources.getString(R.string.inventory_location))

    override fun filter(item: CollectionItem) = super.filterByText(item.inventoryLocation)
}
