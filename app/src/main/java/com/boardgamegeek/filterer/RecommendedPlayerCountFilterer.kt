package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType

class RecommendedPlayerCountFilterer : CollectionFilterer() {
    var playerCount = 4
    var recommendation = RECOMMENDED

    override val type = CollectionViewFilterType.RecommendedPlayerCount.key

    override fun inflate(data: String) {
        val d = data.split(DELIMITER)
        playerCount = d.getOrNull(0)?.toInt() ?: 4
        recommendation = d.getOrNull(1)?.toInt() ?: RECOMMENDED
    }

    override fun deflate() = "$playerCount$DELIMITER$recommendation"

    override val iconResourceId: Int
        get() = R.drawable.recommended_player_count_24px

    override val isValid: Boolean
        get() = true

    override fun chipText(resources: Resources): String {
        return resources.getString(
            R.string.recommended_player_count_description_abbr,
            when (recommendation) {
                BEST -> resources.getString(R.string.best)
                else -> resources.getString(R.string.good)
            },
            playerCount
        )
    }

    override fun description(resources: Resources): String {
        return resources.getQuantityString(
            R.plurals.recommended_player_count_description,
            playerCount,
            resources.getString(
                when (recommendation) {
                    BEST -> R.string.best
                    else -> R.string.recommended
                }
            ),
            playerCount
        )
    }

    override fun filter(item: CollectionItem): Boolean {
        return when (recommendation) {
            BEST -> item.bestPlayerCounts.orEmpty().contains(playerCount)
            RECOMMENDED -> (item.bestPlayerCounts.orEmpty() + item.recommendedPlayerCounts.orEmpty()).contains(playerCount)
            else -> true
        }
    }

    companion object {
        const val RECOMMENDED = 1
        const val BEST = 2
    }
}
