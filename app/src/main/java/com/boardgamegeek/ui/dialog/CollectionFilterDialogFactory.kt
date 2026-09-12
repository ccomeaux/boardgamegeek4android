package com.boardgamegeek.ui.dialog

import android.content.Context

class CollectionFilterDialogFactory {
    private val dialogs = mutableListOf<CollectionFilterDialog>()

    init {
        // Collection
        dialogs.add(MyRatingFilterDialog())
        dialogs.add(CommentFilterDialog())
        dialogs.add(PlayCountFilterDialog())

        // Private Info
        dialogs.add(AcquiredFromFilterDialog())
        dialogs.add(InventoryLocationFilterDialog())
        dialogs.add(PrivateCommentFilterDialog())

        /// Info
        dialogs.add(CollectionNameFilterDialog())
        dialogs.add(PlayerNumberFilterDialog())
        dialogs.add(YearPublishedFilterDialog())
        dialogs.add(PlayTimeFilterDialog())
        dialogs.add(SuggestedAgeFilterDialog())

        // Community
        dialogs.add(GeekRankingFilterDialog())
        dialogs.add(GeekRatingFilterDialog())
        dialogs.add(AverageRatingFilterDialog())
        dialogs.add(RecommendedPlayerCountFilterDialog())
        dialogs.add(AverageWeightFilterDialog())

        // Local
        dialogs.add(FavoriteFilterDialog())
    }

    fun create(context: Context, type: Int): CollectionFilterDialog? {
        return dialogs.find { it.getType(context) == type }
    }
}
