package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R
import com.boardgamegeek.extensions.IntervalDelegate
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import java.util.Locale

class PlayCountFilterer : CollectionFilterer() {
    var min by IntervalDelegate(LOWER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var max by IntervalDelegate(UPPER_BOUND, LOWER_BOUND, UPPER_BOUND)

    override val type = CollectionViewFilterType.PlayCount.key

    override fun inflate(data: String) {
        data.split(DELIMITER).run {
            min = getOrNull(0)?.toIntOrNull() ?: LOWER_BOUND
            max = getOrNull(1)?.toIntOrNull() ?: UPPER_BOUND
        }
    }

    override fun deflate() = "$min$DELIMITER$max"

    override val iconResourceId: Int
        get() = R.drawable.log_play_24px

    override val isValid: Boolean
        get() = (min <= max && min in LOWER_BOUND..UPPER_BOUND && max in LOWER_BOUND..UPPER_BOUND)

    override fun chipText(resources: Resources): String {
        return describeRange()
    }

    override fun description(resources: Resources): String {
        return "${describeRange(" - ")} ${resources.getString(R.string.plays)}"
    }

    fun describeRange(rangeDelimiter: String = "-") = when {
        max >= UPPER_BOUND -> String.format(Locale.getDefault(), "%,d+", min)
        min == max -> String.format(Locale.getDefault(), "%,d", max)
        min <= LOWER_BOUND -> String.format(Locale.getDefault(), "<%,d", max)
        else -> String.format(Locale.getDefault(), "%,d$rangeDelimiter%,d", min, max)
    }

    override fun filter(item: CollectionItem): Boolean {
        return when {
            max >= UPPER_BOUND -> item.numberOfPlays >= min
            else -> item.numberOfPlays in min..max
        }
    }

    companion object {
        const val LOWER_BOUND = 0
        const val UPPER_BOUND = 25
    }
}
