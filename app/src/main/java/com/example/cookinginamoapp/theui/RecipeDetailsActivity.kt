
package com.example.digitalcookbook.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.example.digitalcookbook.R
import com.example.digitalcookbook.data.DatabaseHelper

class RecipeDetailsActivity : Activity() {

    private lateinit var database: DatabaseHelper
    private var recipeId = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_recipe_details)

        database = DatabaseHelper(this)

        recipeId = intent.getLongExtra(EXTRA_RECIPE_ID, 0L)

        findViewById<Button>(R.id.editRecipeButton)
            .setOnClickListener {

                startActivity(
                    Intent(this, RecipeFormActivity::class.java)
                        .putExtra(EXTRA_RECIPE_ID, recipeId)
                )
            }

        findViewById<Button>(R.id.deleteRecipeButton)
            .setOnClickListener {
                confirmDelete()
            }
    }

    override fun onResume() {
        super.onResume()

        if (::database.isInitialized) {
            displayRecipe()
        }
    }

    private fun displayRecipe() {

        val recipe = database.getRecipe(recipeId)

        if (recipe == null) {
            finish()
            return
        }

        findViewById<TextView>(R.id.detailRecipeName)
            .text = recipe.name

        findViewById<TextView>(R.id.detailDescription)
            .text = recipe.description

        findViewById<TextView>(R.id.detailTags)
            .text = recipe.tags.joinToString(" • ")

        findViewById<TextView>(R.id.detailPrepTime)
            .text = "Preparation time: ${recipe.preparationTime} minutes"

        findViewById<TextView>(R.id.detailIngredients)
            .text = recipe.ingredients.joinToString("\n") { "• $it" }

        findViewById<TextView>(R.id.detailInstructions)
            .text = recipe.instructions.mapIndexed { index, step ->
            "${index + 1}. $step"
        }.joinToString("\n\n")

        val photo = findViewById<ImageView>(R.id.detailRecipePhoto)

        if (recipe.imageUri != null) {
            photo.setImageURI(Uri.parse(recipe.imageUri))
        } else {
            photo.setImageResource(android.R.drawable.ic_menu_gallery)
        }
    }

    private fun confirmDelete() {

        AlertDialog.Builder(this)
            .setTitle("Delete recipe?")
            .setMessage(
                "Are you sure you want to permanently delete this recipe?"
            )
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Delete") { _, _ ->

                database.deleteRecipe(recipeId)
                finish()
            }
            .show()
    }

    companion object {
        const val EXTRA_RECIPE_ID = "recipe_id"
    }
}
