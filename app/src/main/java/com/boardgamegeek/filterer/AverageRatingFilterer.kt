package com.boardgamegeek.filterer

import android.content.Context
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.provider.BggContract.Games

class AverageRatingFilterer(context: Context) : RatingFilterer(context) {
    override val type = CollectionViewFilterType.AverageRating.key

    override val columnName = Games.Columns.STATS_AVERAGE

    override val iconResourceId: Int
        get() = R.drawable.ic_baseline_star_half_24

    override fun chipText() = describe(R.string.unrated_abbr)

    override fun description() = describe(R.string.unrated, R.string.average_rating)

    override fun filter(item: CollectionItem) = filter(item.averageRating)
}
