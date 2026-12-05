package com.example.cookinginamoapp.ui

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.DatabaseHelper
import com.example.cookinginamoapp.data.Recipe

class RecipeListActivity : AppCompatActivity() {

    private lateinit var database: DatabaseHelper
    private lateinit var adapter: RecipeAdapter
    private lateinit var recipeList: ListView
    private lateinit var tagChips: ChipGroup
    private lateinit var searchInput: EditText

    private var selectedTag = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_recipe_list)
        findViewById<View>(R.id.headerPanel).applySystemBarInsets(top = true, bottom = false)
        findViewById<View>(R.id.bottomBar).applySystemBarInsets(top = false, bottom = true)

        database = DatabaseHelper(this)

        recipeList = findViewById(R.id.recipeList)
        tagChips = findViewById(R.id.tagChips)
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
        val allLabel = "All tags"
        val tags = listOf(allLabel) + database.getAllTags()

        // If the selected tag no longer exists (e.g. its last recipe was deleted), fall back to "All tags"
        if (selectedTag !in tags) selectedTag = ""

        tagChips.setOnCheckedStateChangeListener(null)
        tagChips.removeAllViews()

        tags.forEach { tag ->
            val chip = layoutInflater.inflate(R.layout.item_chip, tagChips, false) as Chip
            chip.id = View.generateViewId()
            chip.text = tag
            chip.isChecked =
                if (selectedTag.isEmpty()) tag == allLabel else tag == selectedTag
            tagChips.addView(chip)
        }

        tagChips.setOnCheckedStateChangeListener { group, checkedIds ->
            val chip = checkedIds.firstOrNull()?.let { group.findViewById<Chip>(it) }

            selectedTag =
                if (chip == null || chip.text.toString() == allLabel) ""
                else chip.text.toString()

            refreshRecipes()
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
