package com.boardgamegeek.filterer

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

abstract class CollectionFilterer {
    abstract val type: CollectionViewFilterType

    @get:DrawableRes
    open val iconResourceId: Int
        get() = INVALID_ICON

    abstract fun chipText(resources: Resources): String

    open fun description(resources: Resources): String = chipText(resources)

    open fun filter(item: CollectionItem): Boolean = true

    open val isValid: Boolean
        get() = false

    abstract fun inflate(data: String)

    abstract fun deflate(): String

    companion object {
        const val DELIMITER = ":"
        const val INVALID_ICON = ResourcesCompat.ID_NULL
    }
}
