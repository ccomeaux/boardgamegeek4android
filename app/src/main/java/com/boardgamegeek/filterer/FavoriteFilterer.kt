package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class FavoriteFilterer : CollectionFilterer() {
    var isFavorite = false

    override val type = CollectionViewFilterType.Favorite.key

    override fun inflate(data: String) {
        isFavorite = data == FAVORITE
    }

    override fun deflate() = if (isFavorite) FAVORITE else NOT_FAVORITE

    override val iconResourceId: Int
        get() = R.drawable.favorite_filled_24px

    override val isValid: Boolean
        get() = true

    override fun chipText(resources: Resources) = resources.getString(if (isFavorite) R.string.favorites else R.string.not_favorites)

    override fun filter(item: CollectionItem): Boolean {
        return item.isFavorite == isFavorite
    }

    companion object {
        private const val FAVORITE = "1"
        private const val NOT_FAVORITE = "0"
    }
}
