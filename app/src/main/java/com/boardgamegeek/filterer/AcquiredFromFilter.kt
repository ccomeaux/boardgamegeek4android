package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class AcquiredFromFilter : CollectionTextFilter() {
    override val type = CollectionViewFilterType.AcquiredFrom.key

    override val iconResourceId: Int
        get() = R.drawable.shopping_cart_24px

    override fun chipText(resources: Resources) = chipText(resources.getString(R.string.from))

    override fun description(resources: Resources) = description(resources, resources.getString(R.string.acquired_from))

    override fun filter(item: CollectionItem) = filterByText(item.acquiredFrom)
}
