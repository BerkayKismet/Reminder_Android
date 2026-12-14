package com.example.lifeos.domain.model

enum class MoreTool {
    BACKUP, TRASH, TEMPLATES, SHARED_LISTS, PEOPLE, PLACES, ASSETS, PROJECTS, GOALS, FINANCE, AREAS, SETTINGS;

    companion object {
        const val MAX_FAVORITES = 3
        val defaultFavorites = listOf(BACKUP, SHARED_LISTS, PEOPLE)

        fun decodeFavorites(value: String?): List<MoreTool> =
            value?.split(',')?.mapNotNull { name -> entries.find { it.name == name } }
                ?.distinct()?.take(MAX_FAVORITES) ?: defaultFavorites
    }
}
