package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class CurrentValueSorter(context: Context) : MoneySorter(context) {
    override val ascendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.CurrentValueAscending

    override val descendingSortType: CollectionViewSortType
        get() = CollectionViewSortType.CurrentValueDescending

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_current_value

    override fun amount(item: CollectionItem) = item.currentValue ?: 0.0

    override fun currency(item: CollectionItem) = item.currentValueCurrency
}
