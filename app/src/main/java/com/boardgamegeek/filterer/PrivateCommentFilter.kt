package com.boardgamegeek.filterer

import android.content.Context
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class PrivateCommentFilter(context: Context) : CollectionTextFilter(context) {
    override val type = CollectionViewFilterType.PrivateComment.key

    override val iconResourceId: Int
        get() = R.drawable.private_comment_24px

    override fun chipText() = chipText("")

    override fun description() = description(context.getString(R.string.private_comment))

    override fun filter(item: CollectionItem) = filterByText(item.privateComment)
}
