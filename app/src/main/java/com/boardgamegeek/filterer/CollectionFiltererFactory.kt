package com.boardgamegeek.filterer

import com.boardgamegeek.model.CollectionViewFilterType

class CollectionFiltererFactory {
    fun create(type: Int, data: String): CollectionFilterer? {
        val filter = when (type) {
            CollectionViewFilterType.CollectionStatus.key -> CollectionStatusFilterer()
            CollectionViewFilterType.CollectionName.key -> CollectionNameFilter()
            CollectionViewFilterType.NumberOfPlayers.key -> PlayerNumberFilterer()
            CollectionViewFilterType.PlayTime.key -> PlayTimeFilterer()
            CollectionViewFilterType.SuggestedAge.key -> SuggestedAgeFilterer()
            CollectionViewFilterType.AverageWeight.key -> AverageWeightFilterer()
            CollectionViewFilterType.YearPublished.key -> YearPublishedFilterer()
            CollectionViewFilterType.AverageRating.key -> AverageRatingFilterer()
            CollectionViewFilterType.GeekRating.key -> GeekRatingFilterer()
            CollectionViewFilterType.GeekRanking.key -> GeekRankingFilterer()
            CollectionViewFilterType.Subtype.key -> ExpansionStatusFilterer()
            CollectionViewFilterType.PlayCount.key -> PlayCountFilterer()
            CollectionViewFilterType.MyRating.key -> MyRatingFilterer()
            CollectionViewFilterType.RecommendedPlayerCount.key -> RecommendedPlayerCountFilterer()
            CollectionViewFilterType.Favorite.key -> FavoriteFilterer()
            CollectionViewFilterType.AcquiredFrom.key -> AcquiredFromFilter()
            CollectionViewFilterType.InventoryLocation.key -> InventoryLocationFilter()
            CollectionViewFilterType.PrivateComment.key -> PrivateCommentFilter()
            CollectionViewFilterType.Comment.key -> CommentFilter()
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
