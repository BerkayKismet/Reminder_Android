package com.example.lifeos.domain

import com.example.lifeos.domain.model.SharedListTemplate

/**
 * Yerleşik alışveriş / checklist madde başlıkları (UI string’e çevrilir).
 * Domain Android resource’a bağlanmaz; anahtar sabitleri döner.
 */
object SharedListTemplates {
    /** string resource anahtarları — ViewModel/UI çözer. */
    data class TemplateItemKeys(
        val titleKeys: List<String>,
    )

    fun itemKeys(template: SharedListTemplate): TemplateItemKeys = when (template) {
        SharedListTemplate.NONE -> TemplateItemKeys(emptyList())
        SharedListTemplate.SHOPPING -> TemplateItemKeys(
            listOf(
                "shared_list_tpl_shopping_milk",
                "shared_list_tpl_shopping_bread",
                "shared_list_tpl_shopping_eggs",
                "shared_list_tpl_shopping_fruit",
                "shared_list_tpl_shopping_veg",
            ),
        )
        SharedListTemplate.CHECKLIST -> TemplateItemKeys(
            listOf(
                "shared_list_tpl_check_pack",
                "shared_list_tpl_check_keys",
                "shared_list_tpl_check_charger",
                "shared_list_tpl_check_docs",
            ),
        )
    }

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
