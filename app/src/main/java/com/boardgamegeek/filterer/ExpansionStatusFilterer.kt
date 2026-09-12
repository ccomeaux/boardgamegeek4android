package com.boardgamegeek.filterer

import android.content.Context
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.model.Game

class ExpansionStatusFilterer(context: Context) : CollectionFilterer(context) {
    var selectedSubtype = ALL

    override val type = CollectionViewFilterType.Subtype.key

    override fun inflate(data: String) {
        selectedSubtype = data.toIntOrNull() ?: ALL
    }

    override fun deflate() = selectedSubtype.toString()

    override val iconResourceId: Int
        get() = R.drawable.expansion_24px

    override fun chipText(): String {
        return mapToDescription(selectedSubtype)
    }

    override fun filter(item: CollectionItem): Boolean {
        val subtypeDatabaseValue = when (selectedSubtype) {
            0 -> Game.Subtype.Unknown
            1 -> Game.Subtype.BoardGame
            2 -> Game.Subtype.BoardGameExpansion
            3 -> Game.Subtype.BoardGameAccessory
            else -> Game.Subtype.Unknown
        }.databaseValue
        return if (subtypeDatabaseValue.isNotEmpty()) {
            (item.subtype == null) || (item.subtype.databaseValue == subtypeDatabaseValue)
        } else true
    }

    fun getDescriptions(): List<String> {
        return (0..3).map { mapToDescription(it) }
    }

    private fun mapToDescription(subtype: Int): String {
        return when (subtype) {
            0 -> context.getString(R.string.all)
            1 -> context.getString(R.string.base_games)
            2 -> context.getString(R.string.expansions)
            3 -> context.getString(R.string.accessories)
            else -> ""
        }
    }

    companion object {
        private const val ALL = 0
    }
}
