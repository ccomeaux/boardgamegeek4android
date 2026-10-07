package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.provider.BggContract.Games

class AverageRatingFilterer : RatingFilterer() {
    override val type = CollectionViewFilterType.AverageRating.key

    override val columnName = Games.Columns.STATS_AVERAGE

    override val iconResourceId: Int
        get() = R.drawable.average_rating_24px

    override fun chipText(resources: Resources) = super.describe(resources, R.string.unrated_abbr, R.string.average_rating)

    override fun description(resources: Resources) = super.describe(resources, R.string.unrated, R.string.average_rating)

    override fun filter(item: CollectionItem) = super.filter(item.averageRating)
}
