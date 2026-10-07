package com.boardgamegeek.filterer

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.boardgamegeek.model.CollectionItem

abstract class CollectionFilterer {
    open val type: Int = CollectionFiltererFactory.TYPE_UNKNOWN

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

    override fun equals(other: Any?): Boolean {
        return !(other == null || other !is CollectionFilterer) && other.type == this.type
    }

    override fun hashCode() = type

    companion object {
        const val DELIMITER = ":"
        const val INVALID_ICON = ResourcesCompat.ID_NULL
    }
}
