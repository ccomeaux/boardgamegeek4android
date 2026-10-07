package com.boardgamegeek.filterer

import android.content.res.Resources
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.extensions.IntervalDelegate
import com.boardgamegeek.extensions.andLess
import com.boardgamegeek.extensions.andMore
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewFilterType
import java.util.Calendar

class YearPublishedFilterer : CollectionFilterer() {
    var min by IntervalDelegate(LOWER_BOUND, LOWER_BOUND, upperBound)
    var max by IntervalDelegate(upperBound, LOWER_BOUND, upperBound)

    override val type = CollectionViewFilterType.YearPublished.key

    override val iconResourceId: Int
        get() = R.drawable.year_24px

    override fun inflate(data: String) {
        data.split(DELIMITER).run {
            min = getOrNull(0)?.toIntOrNull() ?: LOWER_BOUND
            max = getOrNull(1)?.toIntOrNull() ?: upperBound
        }
    }

    override fun deflate() = "$min$DELIMITER$max"

    override val isValid: Boolean
        get() = (min <= max && min in LOWER_BOUND..upperBound && max in LOWER_BOUND..upperBound)

    override fun chipText(resources: Resources): String {
        val year = describeRange("-")
        return when {
            min == LOWER_BOUND && max == upperBound -> ""
            min == LOWER_BOUND -> year.andLess()
            max == upperBound -> year.andMore()
            else -> year
        }
    }

    override fun description(resources: Resources): String {
        val year: String = describeRange(" - ")
        @StringRes val prepositionResId: Int = when {
            min == LOWER_BOUND && max == upperBound -> return ""
            min == LOWER_BOUND -> R.string.before
            max == upperBound -> R.string.after
            min == max -> R.string.`in`
            else -> R.string.`in`
        }
        return resources.getString(R.string.published_prefix, resources.getString(prepositionResId), year)
    }

    private fun describeRange(rangeSeparator: String): String {
        return when {
            min == LOWER_BOUND && max == upperBound -> ""
            min == LOWER_BOUND -> max.toString()
            max == upperBound -> min.toString()
            min == max -> max.toString()
            else -> "$min$rangeSeparator$max"
        }
    }

    override fun filter(item: CollectionItem): Boolean {
        return when {
            min == LOWER_BOUND && max == upperBound -> true
            min == LOWER_BOUND -> item.collectionYearPublished <= max
            max == upperBound -> item.collectionYearPublished >= min
            min == max -> item.collectionYearPublished == min
            else -> item.collectionYearPublished in min..max
        }
    }

    companion object {
        const val LOWER_BOUND = 1970
        val upperBound = Calendar.getInstance().get(Calendar.YEAR) + 1
    }
}


