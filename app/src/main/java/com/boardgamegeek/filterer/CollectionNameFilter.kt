package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class CollectionNameFilter : CollectionFilterer() {
    var filterText = ""
    var startsWith = false

    override val type = CollectionViewFilterType.CollectionName.key

    override fun inflate(data: String) {
        filterText = data.substringBeforeLast(DELIMITER)
        startsWith = data.substringAfterLast(DELIMITER) == "1"
    }

    override fun deflate() = "$filterText$DELIMITER${if (startsWith) "1" else "0"}"

    override val iconResourceId: Int
        get() = R.drawable.quote_24px

    override val isValid: Boolean
        get() = true

    override fun chipText(resources: Resources) = if (startsWith) "$filterText*" else "*$filterText*"

    override fun description(resources: Resources) = resources.getString(if (startsWith) R.string.starts_with_prefix else R.string.named_prefix, filterText)

    override fun filter(item: CollectionItem): Boolean {
        return if (startsWith) {
            item.collectionName.startsWith(filterText, true)
        } else {
            item.collectionName.contains(filterText, true)
        }
    }
}
