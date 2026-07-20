package com.boardgamegeek.filterer

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.boardgamegeek.model.CollectionItem

abstract class CollectionFilterer(protected val context: Context) {
    open val type: Int = CollectionFiltererFactory.TYPE_UNKNOWN

    @get:DrawableRes
    open val iconResourceId: Int
        get() = INVALID_ICON

    abstract fun chipText(): String

    open fun description(): String = chipText()

    open fun filter(item: CollectionItem): Boolean = true

    val isValid: Boolean
        get() = chipText().isNotEmpty()

    abstract fun inflate(data: String)

    abstract fun deflate(): String

    override fun equals(other: Any?): Boolean {
        if (other == null || other !is CollectionFilterer) {
            return false
        }
        return other.type == this.type
    }

    override fun hashCode() = type

    companion object {
        const val DELIMITER = ":"
        const val INVALID_ICON = ResourcesCompat.ID_NULL
    }
}
