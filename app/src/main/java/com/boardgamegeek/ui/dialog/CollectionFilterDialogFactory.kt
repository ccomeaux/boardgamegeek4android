package com.boardgamegeek.ui.dialog

import android.content.Context

class CollectionFilterDialogFactory {
    private val dialogs = mutableListOf<CollectionFilterDialog>()

    init {
        // Community
        dialogs.add(RecommendedPlayerCountFilterDialog())
    }

    fun create(context: Context, type: Int): CollectionFilterDialog? {
        return dialogs.find { it.getType(context) == type }
    }
}
