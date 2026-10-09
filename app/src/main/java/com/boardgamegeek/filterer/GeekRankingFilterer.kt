package com.boardgamegeek.filterer

import android.content.res.Resources
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.IntervalDelegate
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import com.boardgamegeek.model.Game
import java.util.Locale

class GeekRankingFilterer : CollectionFilterer() {
    var min by IntervalDelegate(LOWER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var max by IntervalDelegate(UPPER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var includeUnranked = false

    override val type = CollectionViewFilterType.GeekRanking.key

    override fun inflate(data: String) {
        val d = data.split(DELIMITER)
        min = d.getOrNull(0)?.toIntOrNull() ?: LOWER_BOUND
        max = d.getOrNull(1)?.toIntOrNull() ?: UPPER_BOUND
        includeUnranked = d.getOrNull(2) == "1"
    }

    override fun deflate() = "$min$DELIMITER$max$DELIMITER${if (includeUnranked) "1" else "0"}"

    override val iconResourceId: Int
        get() = R.drawable.trophy_24px

    override val isValid: Boolean
        get() = (min <= max && min in LOWER_BOUND..UPPER_BOUND && max in LOWER_BOUND..UPPER_BOUND)

    override fun chipText(resources: Resources) = describe(resources, R.string.unranked_abbr)

    override fun description(resources: Resources) = "${resources.getString(R.string.ranked)} ${describe(resources, R.string.unranked)}"

    private fun describe(resources: Resources, @StringRes unrankedResId: Int): String {
        val unranked = if (includeUnranked) " (+${resources.getString(unrankedResId)})" else ""
        return "${describeRange()}$unranked"
    }

    fun describeRange(): String {
        val format = "#%,d"
        return when {
            max == UPPER_BOUND -> String.format(Locale.getDefault(), "$format+", min)
            min == max -> String.format(Locale.getDefault(), format, max)
            min == LOWER_BOUND -> String.format(Locale.getDefault(), "<$format", max)
            else -> String.format(Locale.getDefault(), "$format-$format", min, max)
        }
    }

    override fun filter(item: CollectionItem): Boolean {
        return when {
            item.rank == Game.RANK_UNKNOWN -> includeUnranked
            max == UPPER_BOUND -> item.rank >= min
            min == LOWER_BOUND -> item.rank <= max
            min == max -> item.rank == min
            else -> item.rank in min..max
        }
    }

    companion object {
        const val LOWER_BOUND = 1
        const val UPPER_BOUND = 2000
    }
}
