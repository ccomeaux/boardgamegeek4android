package com.boardgamegeek.filterer

import com.boardgamegeek.model.CollectionViewFilterType

class CollectionFiltererFactory {
    fun create(type: Int, data: String): CollectionFilterer? {
        return CollectionViewFilterType.entries.find { it.key == type }?.let {
            val filter = when (it) {
                CollectionViewFilterType.CollectionStatus -> CollectionStatusFilterer()
                CollectionViewFilterType.CollectionName -> CollectionNameFilter()
                CollectionViewFilterType.NumberOfPlayers -> PlayerNumberFilterer()
                CollectionViewFilterType.PlayTime -> PlayTimeFilterer()
                CollectionViewFilterType.SuggestedAge -> SuggestedAgeFilterer()
                CollectionViewFilterType.AverageWeight -> AverageWeightFilterer()
                CollectionViewFilterType.YearPublished -> YearPublishedFilterer()
                CollectionViewFilterType.AverageRating -> AverageRatingFilterer()
                CollectionViewFilterType.GeekRating -> GeekRatingFilterer()
                CollectionViewFilterType.GeekRanking -> GeekRankingFilterer()
                CollectionViewFilterType.Subtype -> ExpansionStatusFilterer()
                CollectionViewFilterType.PlayCount -> PlayCountFilterer()
                CollectionViewFilterType.MyRating -> MyRatingFilterer()
                CollectionViewFilterType.RecommendedPlayerCount -> RecommendedPlayerCountFilterer()
                CollectionViewFilterType.Favorite -> FavoriteFilterer()
                CollectionViewFilterType.AcquiredFrom -> AcquiredFromFilter()
                CollectionViewFilterType.InventoryLocation -> InventoryLocationFilter()
                CollectionViewFilterType.PrivateComment -> PrivateCommentFilter()
                CollectionViewFilterType.Comment -> CommentFilter()
            }

            filter.inflate(data)
            return if (filter.isValid) filter else null
        }
    }
}
