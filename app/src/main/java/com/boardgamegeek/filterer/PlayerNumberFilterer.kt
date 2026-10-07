package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.extensions.IntervalDelegate
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import java.util.Locale

class PlayerNumberFilterer : CollectionFilterer() {
    var min by IntervalDelegate(LOWER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var max by IntervalDelegate(UPPER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var isExact = false

    override val type = CollectionViewFilterType.NumberOfPlayers.key

    override fun inflate(data: String) {
        val d = data.split(DELIMITER)
        min = d.getOrNull(0)?.toIntOrNull() ?: LOWER_BOUND
        max = d.getOrNull(1)?.toIntOrNull() ?: UPPER_BOUND
        isExact = d.getOrNull(2) == "1"
    }

    override fun deflate() = "$min$DELIMITER$max$DELIMITER${if (isExact) "1" else "0"}"

    override val iconResourceId: Int
        get() = R.drawable.player_count_24px

    override val isValid: Boolean
        get() = (min <= max && min in LOWER_BOUND..UPPER_BOUND && max in LOWER_BOUND..UPPER_BOUND)

    override fun chipText(resources: Resources): String {
        return "${if (isExact) "${resources.getString(R.string.exactly)} " else ""}${describeRange()}"
    }

    override fun description(resources: Resources): String {
        return "${chipText(resources)} ${resources.getString(R.string.players)}"
    }

    fun describeRange(rangeDelimiter: String = "-") = when (min) {
        max -> String.format(Locale.getDefault(), "%,d", max)
        else -> String.format(Locale.getDefault(), "%,d$rangeDelimiter%,d", min, max)
    }

    override fun filter(item: CollectionItem): Boolean {
        return when {
            item.minPlayerCount == 0 -> false
            isExact -> item.minPlayerCount == min && item.maxPlayerCount == max
            else -> item.minPlayerCount <= min && (item.maxPlayerCount >= max || item.maxPlayerCount == 0)
        }
    }

    companion object {
        const val LOWER_BOUND = 1
        const val UPPER_BOUND = 12
    }
}
