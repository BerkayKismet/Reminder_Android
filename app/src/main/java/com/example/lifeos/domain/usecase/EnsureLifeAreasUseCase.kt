package com.example.lifeos.domain.usecase

import com.example.lifeos.domain.LifeAreas
import com.example.lifeos.domain.repository.CategoryRepository
import javax.inject.Inject

/** Eksik sistem yaşam alanlarını kategori tablosuna ekler. */
class EnsureLifeAreasUseCase @Inject constructor(
    private val categoryRepository: CategoryRepository,
) {
    suspend operator fun invoke() {
        val existing = categoryRepository.getAllCategoriesSync()
        val missing = LifeAreas.missingSeeds(existing.map { it.name }.toSet())
        missing.forEach { categoryRepository.insertCategory(it) }
    }
}
