package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.provider.BggContract.Collection

class MyRatingFilterer : RatingFilterer() {
    override val type = CollectionViewFilterType.MyRating.key

    override val columnName = Collection.Columns.RATING

    override val iconResourceId: Int
        get() = R.drawable.star_rate_24px

    override fun chipText(resources: Resources) = super.describe(resources, R.string.unrated_abbr, R.string.my_rating)

    override fun description(resources: Resources) = super.describe(resources, R.string.unrated, R.string.my_rating)

    override fun filter(item: CollectionItem) = super.filter(item.rating)
}
