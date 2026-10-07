package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class CommentFilter : CollectionTextFilter() {
    override val type = CollectionViewFilterType.Comment.key

    override val iconResourceId: Int
        get() = R.drawable.comment_24px

    override fun chipText(resources: Resources) = super.chipText("")

    override fun description(resources: Resources) = super.description(resources, resources.getString(R.string.comment))

    override fun filter(item: CollectionItem) = super.filterByText(item.comment)
}
