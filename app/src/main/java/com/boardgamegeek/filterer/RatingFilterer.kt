package com.boardgamegeek.filterer

import android.content.res.Resources
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.DoubleIntervalDelegate
import com.boardgamegeek.extensions.andLess
import com.boardgamegeek.extensions.andMore
import com.boardgamegeek.extensions.asPersonalRating
import java.util.Locale

abstract class RatingFilterer : CollectionFilterer() {
    var min by DoubleIntervalDelegate(LOWER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var max by DoubleIntervalDelegate(UPPER_BOUND, LOWER_BOUND, UPPER_BOUND)
    var includeUndefined = false
    var ignoreRange = false

    abstract val columnName: String

    override fun inflate(data: String) {
        data.split(DELIMITER).run {
            min = getOrNull(0)?.toDoubleOrNull() ?: LOWER_BOUND
            max = getOrNull(1)?.toDoubleOrNull() ?: UPPER_BOUND
            includeUndefined = getOrNull(2) == "1"
            ignoreRange = getOrNull(3) == "1"
        }
    }

    override fun deflate() = "$min$DELIMITER$max$DELIMITER${if (includeUndefined) "1" else "0"}$DELIMITER${if (ignoreRange) "1" else "0"}"

    override val isValid: Boolean
        get() = (min <= max && min in LOWER_BOUND..UPPER_BOUND && max in LOWER_BOUND..UPPER_BOUND)

    protected fun describe(resources: Resources, @StringRes unratedResId: Int, @StringRes prefixResId: Int = -1): String {
        val range = when {
            ignoreRange -> ""
            max == LOWER_BOUND -> formatRating(resources, max)
            min == UPPER_BOUND -> formatRating(resources, min)
            min == LOWER_BOUND -> formatRating(resources, max).andLess()
            max == UPPER_BOUND -> formatRating(resources, min).andMore()
            min == max -> formatRating(resources, max)
            else -> String.format(Locale.getDefault(), "%.1f - %.1f", min, max)
        }
        val prefix = if (prefixResId == -1) "" else "${resources.getString(prefixResId)} "
        return prefix + when {
            ignoreRange && includeUndefined -> resources.getString(unratedResId)
            includeUndefined -> "$range (+${resources.getString(unratedResId)})"
            else -> range
        }
    }

    private fun formatRating(resources: Resources, rating: Double) = rating.asPersonalRating(resources, R.string.unrated)

    fun filter(rating: Double): Boolean {
        return when {
            rating == 0.0 -> includeUndefined
            ignoreRange -> false
            min == max -> rating == min
            else -> rating in min..max
        }
    }

    companion object {
        const val LOWER_BOUND = 1.0
        const val UPPER_BOUND = 10.0
    }
}
