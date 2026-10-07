package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.provider.BggContract.Games

class GeekRatingFilterer : RatingFilterer() {
    override val type = CollectionViewFilterType.GeekRating.key

    override val columnName = Games.Columns.STATS_BAYES_AVERAGE

    override val iconResourceId: Int
        get() = R.drawable.geek_rating_24px

    override fun chipText(resources: Resources) = super.describe(resources, R.string.unrated_abbr, R.string.geek_rating)

    override fun description(resources: Resources) = super.describe(resources, R.string.unrated, R.string.geek_rating)

    override fun filter(item: CollectionItem) = super.filter(item.geekRating)
}
