package com.example.lifeos.domain

import com.example.lifeos.domain.model.AssetType

/** Yapıldıktan [everyDays] gün sonra yeniden açılan bakım işi önerisi. */
data class CareTemplate(val title: String, val everyDays: Int)

object CareTemplates {
    private val pet = listOf(
        CareTemplate("Mama ver", 1),
        CareTemplate("Suyunu tazele", 1),
        CareTemplate("Kum veya kafes temizliği", 3),
        CareTemplate("Tüylerini tara", 7),
        CareTemplate("Parazit uygulaması", 30),
        CareTemplate("Veteriner kontrolü", 365),
    )
    private val plant = listOf(
        CareTemplate("Sula", 3),
        CareTemplate("Toprağını kontrol et", 7),
        CareTemplate("Yapraklarını temizle", 14),
        CareTemplate("Gübrele", 30),
        CareTemplate("Saksı değişimini değerlendir", 365),
    )

    fun forType(type: AssetType): List<CareTemplate> = when (type) {
        AssetType.PET -> pet
        AssetType.PLANT -> plant
        else -> emptyList()
    }

    fun taskTitle(assetName: String, template: CareTemplate): String = "$assetName: ${template.title}"
}
