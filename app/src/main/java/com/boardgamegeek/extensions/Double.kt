package com.boardgamegeek.extensions

import android.content.Context
import android.content.res.Resources
import androidx.annotation.ArrayRes
import androidx.annotation.StringRes
import androidx.core.content.res.ResourcesCompat
import com.boardgamegeek.R
import java.text.DecimalFormat
import java.text.NumberFormat
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.reflect.KProperty

fun Double.asPersonalRating(resources: Resources?, @StringRes defaultResId: Int = R.string.unrated_abbr): String {
    return asBoundedRating(resources, DecimalFormat("#0.#"), defaultResId)
}

fun Double.asPersonalRating(context: Context?, @StringRes defaultResId: Int = R.string.unrated_abbr): String {
    return asPersonalRating(context?.resources, defaultResId)
}

fun Double.asBoundedRating(resources: Resources?, format: DecimalFormat, @StringRes defaultResId: Int = ResourcesCompat.ID_NULL): String {
    return when {
        this in 1.0..10.0 -> asScore(resources, defaultResId, format)
        defaultResId != ResourcesCompat.ID_NULL && resources != null -> resources.getString(defaultResId)
        else -> ""
    }
}

fun Double.asBoundedRating(context: Context?, format: DecimalFormat, @StringRes defaultResId: Int = ResourcesCompat.ID_NULL): String {
    return asBoundedRating(context?.resources, format, defaultResId)
}

fun Double?.asScore(resources: Resources? = null, @StringRes defaultResId: Int = ResourcesCompat.ID_NULL, format: DecimalFormat = DecimalFormat("#,##0.#")): String {
    return when {
        this != null -> format.format(this)
        defaultResId != ResourcesCompat.ID_NULL && resources != null -> resources.getString(defaultResId)
        else -> ""
    }
}

fun Double?.asScore(context: Context?, @StringRes defaultResId: Int = ResourcesCompat.ID_NULL, format: DecimalFormat = DecimalFormat("#,##0.#")): String {
    return asScore(context?.resources, defaultResId, format)
}

fun Double.asPercentage(format: DecimalFormat = DecimalFormat("0.0")): String {
    return format.format(this * 100) + "%"
}

fun Double.toDescription(context: Context, @ArrayRes arrayResId: Int, @StringRes zeroStringResId: Int = R.string.unknown): CharSequence {
    if (this == 0.0) return context.getString(zeroStringResId)
    val array = context.resources.getStringArray(arrayResId)
    val index = this.roundToInt() - 1
    return array.getOrElse(index) { context.getString(zeroStringResId) }
}

// exponential distribution cumulative distribution function
fun Double.cdf(lambda: Double): Double {
    return 1.0 - exp(-1.0 * lambda * this)
}

// inverse exponential distribution cumulative distribution function
fun Double.inverseCdf(lambda: Double): Double {
    return -ln(1.0 - this) / lambda
}

fun Double.asMoney(currency: String, format: DecimalFormat = MONEY_FORMAT): String {
    return currency.asCurrency() + format.format(this)
}

private val MONEY_FORMAT: DecimalFormat
    get() = setUpMoneyFormatter()

private fun setUpMoneyFormatter(): DecimalFormat {
    val format = NumberFormat.getCurrencyInstance() as DecimalFormat
    val symbols = format.decimalFormatSymbols
    symbols.currencySymbol = ""
    format.decimalFormatSymbols = symbols
    return format
}

class DoubleIntervalDelegate(var value: Double, private val minValue: Double, private val maxValue: Double) {
    @SuppressWarnings("unused")
    operator fun getValue(thisRef: Any, property: KProperty<*>): Double {
        return value
    }

    @SuppressWarnings("unused")
    operator fun setValue(thisRef: Any?, property: KProperty<*>, value: Double) {
        this.value = value.coerceIn(minValue, maxValue)
    }
}
