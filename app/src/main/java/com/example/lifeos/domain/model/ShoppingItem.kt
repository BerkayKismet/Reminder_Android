package com.example.lifeos.domain.model

import java.math.BigDecimal
import java.text.Normalizer
import java.util.Locale

data class ShoppingItem(val amount: BigDecimal, val unit: String, val aisle: String) {
    init {
        require(amount.signum() > 0 && amount.scale() in 0..3 && amount.precision() - amount.scale() <= 9)
        require(unit.isNotBlank() && unit.length <= 40 && aisle.length <= 80)
    }

    fun combinedWith(other: ShoppingItem): ShoppingItem? {
        if (shoppingKey(unit) != shoppingKey(other.unit) || shoppingKey(aisle) != shoppingKey(other.aisle)) {
            return null
        }
        val total = amount + other.amount
        return total.takeIf { it.precision() - it.scale() <= 9 }?.let { copy(amount = it) }
    }

    companion object {
        fun parse(amount: String, unit: String, aisle: String): ShoppingItem? {
            val value = amount.trim().replace(',', '.')
            if (!value.matches(Regex("[0-9]{1,9}([.][0-9]{1,3})?"))) return null
            return runCatching { ShoppingItem(value.toBigDecimal(), unit.trim(), aisle.trim()) }.getOrNull()
        }
    }
}

internal fun shoppingKey(value: String): String =
    Normalizer.normalize(value.trim(), Normalizer.Form.NFC)
        .lowercase(Locale.forLanguageTag("tr"))
