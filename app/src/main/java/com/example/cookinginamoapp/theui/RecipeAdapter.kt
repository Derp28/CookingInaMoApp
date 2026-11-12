
package com.example.digitalcookbook.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.TextView
import com.example.digitalcookbook.R
import com.example.digitalcookbook.data.Recipe

class RecipeAdapter(
    private val recipes: MutableList<Recipe>,
    private val onRecipeClick: (Recipe) -> Unit,
    private val onFavoriteClick: (Recipe) -> Unit
) : BaseAdapter() {

    override fun getCount() = recipes.size

    override fun getItem(position: Int) = recipes[position]

    override fun getItemId(position: Int) = recipes[position].id

    override fun getView(
        position: Int,
        convertView: View?,
        parent: ViewGroup
    ): View {

        val view = convertView ?: LayoutInflater.from(parent.context)
            .inflate(R.layout.item_recipe, parent, false)

        val recipe = getItem(position)

        view.findViewById<TextView>(R.id.recipeName).text =
            recipe.name

        view.findViewById<TextView>(R.id.recipeDescription).text =
            recipe.description

        view.findViewById<TextView>(R.id.recipeTags).text =
            recipe.tags.joinToString(" • ")

        val favoriteButton =
            view.findViewById<Button>(R.id.favoriteButton)

        favoriteButton.text =
            if (recipe.isFavorite) "♥" else "♡"

        view.setOnClickListener {
            onRecipeClick(recipe)
        }

        favoriteButton.setOnClickListener {
            onFavoriteClick(recipe)
        }

        return view
    }

    fun updateRecipes(newRecipes: List<Recipe>) {
        recipes.clear()
        recipes.addAll(newRecipes)
        notifyDataSetChanged()
    }
}
