package com.boardgamegeek.filterer

import android.content.Context
import com.boardgamegeek.R
import com.boardgamegeek.extensions.DoubleIntervalDelegate
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import java.util.Locale

class AverageWeightFilterer(context: Context) : CollectionFilterer(context) {
    var min by DoubleIntervalDelegate(LOWER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var max by DoubleIntervalDelegate(UPPER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var includeUndefined = false
    var ignoreRange = false

    override val type = CollectionViewFilterType.AverageWeight.key

    override fun inflate(data: String) {
        data.split(DELIMITER).run {
            min = getOrNull(0)?.toDoubleOrNull() ?: LOWER_BOUND
            max = getOrNull(1)?.toDoubleOrNull() ?: UPPER_BOUND
            includeUndefined = getOrNull(2) == "1"
            ignoreRange = getOrNull(3) == "1"
        }
    }

    override fun deflate() = "$min$DELIMITER$max$DELIMITER${if (includeUndefined) "1" else "0"}$DELIMITER${if (ignoreRange) "1" else "0"}"

    override val iconResourceId: Int
        get() = R.drawable.ic_baseline_scale_24

    override fun chipText(): String {
        return when {
            ignoreRange && includeUndefined -> context.getString(R.string.undefined_weight_abbr)
            includeUndefined -> "${describeRange()} (+${context.getString(R.string.undefined_weight_abbr)})"
            else -> describeRange()
        }
    }

    override fun description() = "${context.getString(R.string.average_weight)} " + when {
        ignoreRange && includeUndefined -> context.getString(R.string.undefined)
        includeUndefined -> "${describeRange()} (+${context.getString(R.string.undefined)})"
        else -> describeRange()
    }

    fun describeRange(rangeDelimiter: String = "-") = when {
        ignoreRange -> ""
        min == max -> String.format(Locale.getDefault(), "%.1f", max)
        else -> String.format(Locale.getDefault(), "%.1f$rangeDelimiter%.1f", min, max)
    }

    override fun filter(item: CollectionItem): Boolean {
        return when {
            item.averageWeight == 0.0 -> includeUndefined
            ignoreRange -> false
            min == max -> item.averageWeight == min
            else -> item.averageWeight in min..max
        }
    }

    companion object {
        const val LOWER_BOUND = 1.0
        const val UPPER_BOUND = 5.0
    }
}
