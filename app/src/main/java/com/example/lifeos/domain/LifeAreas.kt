package com.example.lifeos.domain

import com.example.lifeos.domain.model.Category

/**
 * Sistem yaşam alanları (kategori tablosuna tohumlanır).
 * Kullanıcı özel alan eklemeye devam edebilir.
 */
object LifeAreas {
    data class Seed(
        val name: String,
        val color: Long,
        val icon: String,
    )

    val DEFAULT_SEEDS: List<Seed> = listOf(
        Seed(name = "İş", color = 0xFF1565C0, icon = "💼"),
        Seed(name = "Ev", color = 0xFF6D4C41, icon = "🏠"),
        Seed(name = "Sağlık", color = 0xFF2E7D32, icon = "💚"),
        Seed(name = "İlişkiler", color = 0xFFC2185B, icon = "💞"),
        Seed(name = "Finans", color = 0xFF00838F, icon = "💰"),
        Seed(name = "Kişisel", color = 0xFF5E35B1, icon = "✨"),
    )

    fun missingSeeds(existingNames: Set<String>): List<Category> {
        return DEFAULT_SEEDS
            .filter { seed ->
                existingNames.none { existing ->
                    existing.trim().equals(seed.name, ignoreCase = true)
                }
            }
            .map { seed ->
                Category(
                    name = seed.name,
                    color = seed.color,
                    icon = seed.icon,
                )
            }
    }
}
