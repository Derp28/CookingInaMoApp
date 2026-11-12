
package com.example.digitalcookbook.data

data class Recipe(
    val id: Long = 0,
    val name: String,
    val description: String = "",
    val ingredients: List<String> = emptyList(),
    val instructions: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val imageUri: String? = null,
    val preparationTime: Int = 0,
    val isFavorite: Boolean = false
)
