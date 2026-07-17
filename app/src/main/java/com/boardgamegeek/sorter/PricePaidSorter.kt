package com.boardgamegeek.sorter

import android.content.Context
import androidx.annotation.StringRes
import com.boardgamegeek.R
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionViewSortType

class PricePaidSorter(context: Context) : MoneySorter(context) {
    override val ascendingSortType: Int
        get() = CollectionViewSortType.PricePaidAscending.key

    override val descendingSortType: Int
        get() = CollectionViewSortType.PricePaidDescending.key

    override val descriptionResId: Int
        @StringRes
        get() = R.string.collection_sort_price_paid

    override fun amount(item: CollectionItem) = item.pricePaid ?: 0.0

    override fun currency(item: CollectionItem) = item.pricePaidCurrency
}
