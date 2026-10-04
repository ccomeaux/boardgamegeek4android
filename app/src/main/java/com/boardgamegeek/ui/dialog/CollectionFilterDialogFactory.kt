package com.boardgamegeek.ui.dialog

import android.content.Context

class CollectionFilterDialogFactory {
    private val dialogs = mutableListOf<CollectionFilterDialog>()

    init {
        // Collection
        dialogs.add(CommentFilterDialog())

        // Private Info
        dialogs.add(AcquiredFromFilterDialog())
        dialogs.add(InventoryLocationFilterDialog())
        dialogs.add(PrivateCommentFilterDialog())

        /// Info
        dialogs.add(CollectionNameFilterDialog())

        // Community
        dialogs.add(RecommendedPlayerCountFilterDialog())
    }

    fun create(context: Context, type: Int): CollectionFilterDialog? {
        return dialogs.find { it.getType(context) == type }
    }
}
