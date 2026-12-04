package com.boardgamegeek.model

data class PrivateInfo(
    val priceCurrency: String?,
    val pricePaid: Double?,
    val currentValueCurrency: String?,
    val currentValue: Double?,
    val quantity: Int?,
    val acquisitionDate: Long?,
    val acquiredFrom: String?,
    val inventoryLocation: String?
)
