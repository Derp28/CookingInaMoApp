
package com.example.digitalcookbook.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import com.example.digitalcookbook.R
import com.example.digitalcookbook.data.DatabaseHelper
import com.example.digitalcookbook.data.Recipe

class RecipeListActivity : Activity() {

    private lateinit var database: DatabaseHelper
    private lateinit var adapter: RecipeAdapter
    private lateinit var recipeList: ListView
    private lateinit var tagSpinner: Spinner
    private lateinit var searchInput: EditText

    private var selectedTag = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_recipe_list)

        database = DatabaseHelper(this)

        recipeList = findViewById(R.id.recipeList)
        tagSpinner = findViewById(R.id.tagSpinner)
        searchInput = findViewById(R.id.searchInput)

        adapter = RecipeAdapter(
            mutableListOf(),
            { recipe -> openDetails(recipe) },
            { recipe ->
                database.setFavorite(recipe.id, !recipe.isFavorite)
                refreshRecipes()
            }
        )

        recipeList.adapter = adapter

        recipeList.setOnItemClickListener { _, _, position, _ ->
            openDetails(adapter.getItem(position))
        }

        findViewById<Button>(R.id.addRecipeButton)
            .setOnClickListener {
                startActivity(
                    Intent(this, RecipeFormActivity::class.java)
                )
            }

        setupSearch()
        setupTagFilter()
        refreshRecipes()
    }

    override fun onResume() {
        super.onResume()

        if (::database.isInitialized) {
            setupTagFilter()
            refreshRecipes()
        }
    }

    private fun setupSearch() {
        searchInput.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                refreshRecipes()
            }

            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupTagFilter() {
        val tags = listOf("All tags") + database.getAllTags()

        tagSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            tags
        )

        tagSpinner.setSelection(
            tags.indexOf(selectedTag).coerceAtLeast(0),
            false
        )

        tagSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onNothingSelected(parent: AdapterView<*>?) {}

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedTag =
                        if (position == 0) "" else tags[position]

                    refreshRecipes()
                }
            }
    }

    private fun refreshRecipes() {
        val results = database.getAllRecipes(
            search = searchInput.text.toString(),
            tag = selectedTag
        )

        adapter.updateRecipes(results)

        findViewById<TextView>(R.id.emptyMessage).visibility =
            if (results.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun openDetails(recipe: Recipe) {
        startActivity(
            Intent(this, RecipeDetailsActivity::class.java)
                .putExtra(RecipeDetailsActivity.EXTRA_RECIPE_ID, recipe.id)
        )
    }
}
