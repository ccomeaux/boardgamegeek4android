package com.boardgamegeek.filterer

import android.content.res.Resources
import com.boardgamegeek.R

abstract class CollectionTextFilter : CollectionFilterer() {
    var textOperator = TextOperator.default
    var filterText = ""
    var ignoreCase = true

    override fun inflate(data: String) {
        val d = data.split(DELIMITER)
        // val version = d.getOrNull(0)?.toIntOrNull() ?: 1
        textOperator = d.getOrNull(1)?.toIntOrNull()?.let {
            TextOperator.getByKey(it)
        } ?: TextOperator.default
        filterText = d.getOrNull(2).orEmpty()
        ignoreCase = d.getOrNull(3) == "1"
    }

    override fun deflate() = "1$DELIMITER${textOperator.key}$DELIMITER$filterText$DELIMITER" + if (ignoreCase) "1" else "0"

    override val isValid: Boolean
        get() = true

    protected fun chipText(prefix: String): String {
        val ignoreCaseText = if (ignoreCase) "~" else ""
        return "$prefix $ignoreCaseText" + when (textOperator) {
            TextOperator.Is -> "'$filterText'"
            TextOperator.IsNot -> "!'$filterText'"
            TextOperator.Contains -> "'*$filterText*'"
            TextOperator.DoesNotContain -> "!'*$filterText*'"
            TextOperator.StartsWith -> "'$filterText*'"
            TextOperator.EndsWith -> "'*$filterText'"
            TextOperator.IsEmpty -> "''"
            TextOperator.IsNotEmpty -> "!''"
        }
    }

    protected fun description(resources: Resources, prefix: String): String {
        val ignoreCaseText = if (ignoreCase) "~" else ""
        return "$prefix $ignoreCaseText" + when (textOperator) {
            TextOperator.Is -> resources.getString(R.string.is_prefix, filterText)
            TextOperator.IsNot -> resources.getString(R.string.is_not_prefix, filterText)
            TextOperator.Contains -> resources.getString(R.string.contains_prefix, filterText)
            TextOperator.DoesNotContain -> resources.getString(R.string.does_not_contain_prefix, filterText)
            TextOperator.StartsWith -> resources.getString(R.string.starts_with_prefix, filterText)
            TextOperator.EndsWith -> resources.getString(R.string.ends_with_prefix, filterText)
            TextOperator.IsEmpty -> resources.getString(R.string.is_empty)
            TextOperator.IsNotEmpty -> resources.getString(R.string.is_not_empty)
        }
    }

    protected fun filterByText(filterField: String): Boolean {
        return when (textOperator) {
            TextOperator.Is -> filterField.equals(filterText, ignoreCase)
            TextOperator.IsNot -> !filterField.equals(filterText, ignoreCase)
            TextOperator.Contains -> filterField.contains(filterText, ignoreCase)
            TextOperator.DoesNotContain -> !filterField.contains(filterText, ignoreCase)
            TextOperator.StartsWith -> filterField.startsWith(filterText, ignoreCase)
            TextOperator.EndsWith -> filterField.endsWith(filterText, ignoreCase)
            TextOperator.IsEmpty -> filterField.isBlank()
            TextOperator.IsNotEmpty -> filterField.isNotBlank()
        }
    }
}
