package com.example.lifeos.domain

import com.example.lifeos.domain.model.SharedListTemplate

/**
 * Yerleşik alışveriş / checklist madde başlıkları.
 * Domain Android resource’a bağlanmaz.
 */
object SharedListTemplates {
    /** Test / yedek için düz Türkçe başlıklar (resource bağımsız). */
    fun defaultTurkishTitles(template: SharedListTemplate): List<String> = when (template) {
        SharedListTemplate.NONE -> emptyList()
        SharedListTemplate.SHOPPING -> listOf(
            "Süt",
            "Ekmek",
            "Yumurta",
            "Meyve",
            "Sebze",
        )
        SharedListTemplate.CHECKLIST -> listOf(
            "Çanta hazırla",
            "Anahtarlar",
            "Şarj aleti",
            "Belgeler",
        )
    }
}
