package com.boardgamegeek.filterer

import android.content.Context
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class CommentFilter(context: Context) : CollectionTextFilter(context) {
    override val type = CollectionViewFilterType.Comment.key

    override val iconResourceId: Int
        get() = R.drawable.ic_twotone_comment_48

    override fun chipText() = chipText("")

    override fun description() = description(context.getString(R.string.comment))

    override fun filter(item: CollectionItem) = filterByText(item.comment)
}
