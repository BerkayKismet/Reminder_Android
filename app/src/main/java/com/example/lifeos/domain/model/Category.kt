package com.example.lifeos.domain.model

/**
 * Domain model for a task category.
 * Independent of Room / persistence annotations.
 */
data class Category(
    val id: Long = 0,
    val name: String,
    val color: Long,
    val icon: String = "📋"
)
