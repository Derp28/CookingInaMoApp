package com.example.cookinginamoapp.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.DatabaseHelper
import com.example.cookinginamoapp.data.Recipe

class RecipeFormActivity : AppCompatActivity() {

    private lateinit var database: DatabaseHelper

    private var recipeId = 0L
    private var imageUri: String? = null

    private val imagePicker = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_recipe_form)
        findViewById<View>(R.id.screenRoot).applySystemBarInsets()

        database = DatabaseHelper(this)

        recipeId = intent.getLongExtra(
            RecipeDetailsActivity.EXTRA_RECIPE_ID,
            0L
        )

        if (recipeId != 0L) {
            loadRecipe()
        }

        findViewById<Button>(R.id.choosePhotoButton)
            .setOnClickListener {
                choosePhoto()
            }

        findViewById<Button>(R.id.saveRecipeButton)
            .setOnClickListener {
                saveRecipe()
            }

        findViewById<Button>(R.id.cancelButton)
            .setOnClickListener {
                finish()
            }
    }

    private fun choosePhoto() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "image/*"
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
            )
        }

        startActivityForResult(intent, imagePicker)
    }

    @Deprecated("Use Activity Result API when upgrading this implementation")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == imagePicker && resultCode == RESULT_OK) {

            data?.data?.let { uri ->

                imageUri = uri.toString()

                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                }

                findViewById<ImageView>(R.id.recipePhoto)
                    .setImageURI(uri)
            }
        }
    }

    private fun loadRecipe() {
        val recipe = database.getRecipe(recipeId) ?: return

        findViewById<EditText>(R.id.recipeNameInput)
            .setText(recipe.name)

        findViewById<EditText>(R.id.descriptionInput)
            .setText(recipe.description)

        findViewById<EditText>(R.id.ingredientsInput)
            .setText(recipe.ingredients.joinToString("\n"))

        findViewById<EditText>(R.id.instructionsInput)
            .setText(recipe.instructions.joinToString("\n"))

        findViewById<EditText>(R.id.tagsInput)
            .setText(recipe.tags.joinToString(", "))

        findViewById<EditText>(R.id.prepTimeInput)
            .setText(recipe.preparationTime.toString())

        imageUri = recipe.imageUri

        imageUri?.let {
            findViewById<ImageView>(R.id.recipePhoto)
                .setImageURI(Uri.parse(it))
        }
    }

    private fun saveRecipe() {

        val name = findViewById<EditText>(R.id.recipeNameInput)
            .text.toString().trim()

        val description = findViewById<EditText>(R.id.descriptionInput)
            .text.toString().trim()

        val ingredients = findViewById<EditText>(R.id.ingredientsInput)
            .text.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val instructions = findViewById<EditText>(R.id.instructionsInput)
            .text.toString()
            .lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val tags = findViewById<EditText>(R.id.tagsInput)
            .text.toString()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val prepTime = findViewById<EditText>(R.id.prepTimeInput)
            .text.toString().toIntOrNull() ?: 0

        if (name.isBlank() || ingredients.isEmpty() ||
            instructions.isEmpty()
        ) {
            Toast.makeText(
                this,
                "Enter a name, ingredients, and instructions.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        val recipe = Recipe(
            id = recipeId,
            name = name,
            description = description,
            ingredients = ingredients,
            instructions = instructions,
            tags = tags,
            imageUri = imageUri,
            preparationTime = prepTime
        )

        database.saveRecipe(recipe)

        Toast.makeText(
            this,
            "Recipe saved!",
            Toast.LENGTH_SHORT
        ).show()

        finish()
    }
}
