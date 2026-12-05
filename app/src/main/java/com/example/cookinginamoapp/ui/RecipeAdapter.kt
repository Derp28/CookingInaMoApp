package com.example.cookinginamoapp.ui

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import coil.dispose
import coil.load
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.Recipe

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

        // Photo thumbnail. Coil downsamples to the view size and loads off the UI thread.
        // With no photo (or a failed load) the restaurant icon behind it shows through.
        val thumb = view.findViewById<ImageView>(R.id.recipeThumb)
        if (recipe.imageUri != null) {
            thumb.load(Uri.parse(recipe.imageUri))
        } else {
            thumb.dispose()
            thumb.setImageDrawable(null)
        }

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
