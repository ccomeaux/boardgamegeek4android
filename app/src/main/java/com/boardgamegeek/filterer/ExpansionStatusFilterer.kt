package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.model.Game

class ExpansionStatusFilterer : CollectionFilterer() {
    var selectedSubtype = ALL

    override val type = CollectionViewFilterType.Subtype.key

    override fun inflate(data: String) {
        selectedSubtype = data.toIntOrNull() ?: ALL
    }

    override fun deflate() = selectedSubtype.toString()

    override val iconResourceId: Int
        get() = R.drawable.expansion_24px

    override val isValid: Boolean
        get() = true

    override fun chipText(resources: Resources): String {
        return mapToDescription(resources, selectedSubtype)
    }

    fun getDescriptions(resources: Resources): List<String> {
        return (0..3).map { mapToDescription(resources, it) }
    }

    override fun filter(item: CollectionItem): Boolean {
        val subtypeDatabaseValue = when (selectedSubtype) {
            0 -> Game.Subtype.Unknown
            1 -> Game.Subtype.BoardGame
            2 -> Game.Subtype.BoardGameExpansion
            3 -> Game.Subtype.BoardGameAccessory
            else -> Game.Subtype.Unknown
        }.databaseValue
        return subtypeDatabaseValue.isEmpty() || (item.subtype == null) || (item.subtype.databaseValue == subtypeDatabaseValue)
    }

    private fun mapToDescription(resources: Resources, subtype: Int): String {
        return when (subtype) {
            0 -> resources.getString(R.string.all)
            1 -> resources.getString(R.string.base_games)
            2 -> resources.getString(R.string.expansions)
            3 -> resources.getString(R.string.accessories)
            else -> ""
        }
    }

    companion object {
        private const val ALL = 0
    }
}
