package com.example.lifeos.domain.model

/**
 * Enerji / bağlam etiketi (Faz I). Serbest metin de olabilir; bilinen değerler burada.
 */
object ContextTags {
    const val ENERGY_LOW = "energy_low"
    const val ENERGY_MEDIUM = "energy_medium"
    const val ENERGY_HIGH = "energy_high"

    val energyEntries: List<String> = listOf(ENERGY_LOW, ENERGY_MEDIUM, ENERGY_HIGH)

    fun normalize(value: String?): String? =
        value?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
}
