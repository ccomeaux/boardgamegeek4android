package com.boardgamegeek.filterer

import android.content.Context
import com.boardgamegeek.model.CollectionViewFilterType

class CollectionFiltererFactory(private val context: Context) {
    fun create(type: Int, data: String): CollectionFilterer? {
        val filter = when (type) {
            CollectionViewFilterType.CollectionStatus.key -> CollectionStatusFilterer(context)
            CollectionViewFilterType.CollectionName.key -> CollectionNameFilter(context)
            CollectionViewFilterType.NumberOfPlayers.key -> PlayerNumberFilterer(context)
            CollectionViewFilterType.PlayTime.key -> PlayTimeFilterer(context)
            CollectionViewFilterType.SuggestedAge.key -> SuggestedAgeFilterer(context)
            CollectionViewFilterType.AverageWeight.key -> AverageWeightFilterer(context)
            CollectionViewFilterType.YearPublished.key -> YearPublishedFilterer(context)
            CollectionViewFilterType.AverageRating.key -> AverageRatingFilterer(context)
            CollectionViewFilterType.GeekRating.key -> GeekRatingFilterer(context)
            CollectionViewFilterType.GeekRanking.key -> GeekRankingFilterer(context)
            CollectionViewFilterType.Subtype.key -> ExpansionStatusFilterer(context)
            CollectionViewFilterType.PlayCount.key -> PlayCountFilterer(context)
            CollectionViewFilterType.MyRating.key -> MyRatingFilterer(context)
            CollectionViewFilterType.RecommendedPlayerCount.key -> RecommendedPlayerCountFilterer(context)
            CollectionViewFilterType.Favorite.key -> FavoriteFilterer(context)
            CollectionViewFilterType.AcquiredFrom.key -> AcquiredFromFilter(context)
            CollectionViewFilterType.InventoryLocation.key -> InventoryLocationFilter(context)
            CollectionViewFilterType.PrivateComment.key -> PrivateCommentFilter(context)
            CollectionViewFilterType.Comment.key -> CommentFilter(context)
            else -> null
        } ?: return null

        filter.inflate(data)
        return if (filter.isValid) filter else null
    }

    companion object {
        const val TYPE_UNKNOWN = -1
        const val TYPE_STATUS = 1
    }
}
