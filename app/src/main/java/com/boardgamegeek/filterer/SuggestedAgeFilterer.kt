package com.boardgamegeek.filterer

import android.content.res.Resources
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.IntervalDelegate
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import java.util.Locale

class SuggestedAgeFilterer : CollectionFilterer() {
    var min by IntervalDelegate(LOWER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var max by IntervalDelegate(UPPER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var includeUndefined = false
    var ignoreRange = false

    override val type = CollectionViewFilterType.SuggestedAge.key

    override fun inflate(data: String) {
        data.split(DELIMITER).run {
            min = getOrNull(0)?.toIntOrNull() ?: LOWER_BOUND
            max = getOrNull(1)?.toIntOrNull() ?: UPPER_BOUND
            includeUndefined = getOrNull(2) == "1"
            ignoreRange = getOrNull(3) == "1"
        }
    }

    override fun deflate() = "$min$DELIMITER$max$DELIMITER${if (includeUndefined) "1" else "0"}$DELIMITER${if (ignoreRange) "1" else "0"}"

    override val iconResourceId: Int
        get() = R.drawable.ic_baseline_supervisor_account_24

    override val isValid: Boolean
        get() = (min <= max && min in LOWER_BOUND..UPPER_BOUND && max in LOWER_BOUND..UPPER_BOUND)

    override fun chipText(resources: Resources): String {
        val range = describeRange(resources, R.string.and_up_suffix_abbr)
        return when {
            ignoreRange && includeUndefined -> resources.getString(R.string.unknown_abbr)
            includeUndefined -> "$range (+${resources.getString(R.string.unknown_abbr)})"
            else -> range
        }
    }

    override fun description(resources: Resources): String {
        val range = describeRange(resources, R.string.and_up_suffix_abbr)
        return "${resources.getString(R.string.ages)} " + when {
            ignoreRange && includeUndefined -> resources.getString(R.string.unknown_abbr)
            includeUndefined -> "$range (+${resources.getString(R.string.unknown_abbr)})"
            else -> range
        }
    }

    fun describeRange(resources: Resources, @StringRes andUpResId: Int = R.string.and_up_suffix_abbr, rangeSeparator: String = "-"): String {
        val range = when {
            ignoreRange -> ""
            max == UPPER_BOUND -> resources.getString(andUpResId, min)
            min == max -> String.format(Locale.getDefault(), "%,d", max)
            else -> String.format(Locale.getDefault(), "%,d$rangeSeparator%,d", min, max)
        }
        return range
    }

    override fun filter(item: CollectionItem): Boolean {
        return when {
            ignoreRange -> false
            max == UPPER_BOUND -> item.minimumAge >= min
            else -> item.minimumAge in min..max
        } || includeUndefined && item.minimumAge == 0
    }

    companion object {
        const val LOWER_BOUND = 1
        const val UPPER_BOUND = 21
    }
}
