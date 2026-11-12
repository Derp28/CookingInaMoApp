
package com.example.digitalcookbook.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, "digital_cookbook.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL("""
            CREATE TABLE recipes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                description TEXT,
                image_uri TEXT,
                preparation_time INTEGER DEFAULT 0,
                is_favorite INTEGER DEFAULT 0
            )
        """)

        db.execSQL("""
            CREATE TABLE ingredients (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                recipe_id INTEGER,
                position INTEGER,
                ingredient_text TEXT,
                FOREIGN KEY(recipe_id)
                REFERENCES recipes(id) ON DELETE CASCADE
            )
        """)

        db.execSQL("""
            CREATE TABLE instructions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                recipe_id INTEGER,
                position INTEGER,
                instruction_text TEXT,
                FOREIGN KEY(recipe_id)
                REFERENCES recipes(id) ON DELETE CASCADE
            )
        """)

        db.execSQL("""
            CREATE TABLE tags (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT UNIQUE NOT NULL
            )
        """)

        db.execSQL("""
            CREATE TABLE recipe_tags (
                recipe_id INTEGER,
                tag_id INTEGER,
                PRIMARY KEY(recipe_id, tag_id),
                FOREIGN KEY(recipe_id)
                REFERENCES recipes(id) ON DELETE CASCADE,
                FOREIGN KEY(tag_id)
                REFERENCES tags(id) ON DELETE CASCADE
            )
        """)
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // Add database migrations here when the schema changes.
    }

    fun saveRecipe(recipe: Recipe): Long {
        val db = writableDatabase
        db.beginTransaction()

        try {
            val values = ContentValues().apply {
                put("name", recipe.name)
                put("description", recipe.description)
                put("image_uri", recipe.imageUri)
                put("preparation_time", recipe.preparationTime)
                put("is_favorite", if (recipe.isFavorite) 1 else 0)
            }

            val recipeId = if (recipe.id == 0L) {
                db.insertOrThrow("recipes", null, values)
            } else {
                db.update(
                    "recipes",
                    values,
                    "id = ?",
                    arrayOf(recipe.id.toString())
                )
                recipe.id
            }

            db.delete(
                "ingredients",
                "recipe_id = ?",
                arrayOf(recipeId.toString())
            )

            db.delete(
                "instructions",
                "recipe_id = ?",
                arrayOf(recipeId.toString())
            )

            db.delete(
                "recipe_tags",
                "recipe_id = ?",
                arrayOf(recipeId.toString())
            )

            recipe.ingredients.forEachIndexed { index, item ->
                db.insert("ingredients", null, ContentValues().apply {
                    put("recipe_id", recipeId)
                    put("position", index)
                    put("ingredient_text", item)
                })
            }

            recipe.instructions.forEachIndexed { index, item ->
                db.insert("instructions", null, ContentValues().apply {
                    put("recipe_id", recipeId)
                    put("position", index)
                    put("instruction_text", item)
                })
            }

            recipe.tags.map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .forEach { tag ->

                    db.insertWithOnConflict(
                        "tags",
                        null,
                        ContentValues().apply {
                            put("name", tag)
                        },
                        SQLiteDatabase.CONFLICT_IGNORE
                    )

                    val tagId = db.rawQuery(
                        "SELECT id FROM tags WHERE name = ?",
                        arrayOf(tag)
                    ).use { cursor ->
                        if (cursor.moveToFirst()) {
                            cursor.getLong(0)
                        } else {
                            -1L
                        }
                    }

                    if (tagId != -1L) {
                        db.insert(
                            "recipe_tags",
                            null,
                            ContentValues().apply {
                                put("recipe_id", recipeId)
                                put("tag_id", tagId)
                            }
                        )
                    }
                }

            db.setTransactionSuccessful()
            return recipeId

        } finally {
            db.endTransaction()
        }
    }

    fun getAllRecipes(
        search: String = "",
        tag: String = ""
    ): List<Recipe> {

        val recipes = mutableListOf<Recipe>()

        val sql = StringBuilder("""
            SELECT DISTINCT r.*
            FROM recipes r
            LEFT JOIN recipe_tags rt
                ON r.id = rt.recipe_id
            LEFT JOIN tags t
                ON rt.tag_id = t.id
            WHERE (
                r.name LIKE ?
                OR r.description LIKE ?
                OR EXISTS (
                    SELECT 1 FROM ingredients i
                    WHERE i.recipe_id = r.id
                    AND i.ingredient_text LIKE ?
                )
            )
        """)

        val args = mutableListOf(
            "%$search%",
            "%$search%",
            "%$search%"
        )

        if (tag.isNotBlank()) {
            sql.append(" AND t.name = ?")
            args.add(tag)
        }

        sql.append(" ORDER BY r.name COLLATE NOCASE")

        readableDatabase.rawQuery(
            sql.toString(),
            args.toTypedArray()
        ).use { cursor ->

            while (cursor.moveToNext()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow("id"))

                recipes.add(
                    Recipe(
                        id = id,
                        name = cursor.getString(
                            cursor.getColumnIndexOrThrow("name")
                        ),
                        description = cursor.getString(
                            cursor.getColumnIndexOrThrow("description")
                        ) ?: "",
                        imageUri = cursor.getString(
                            cursor.getColumnIndexOrThrow("image_uri")
                        ),
                        preparationTime = cursor.getInt(
                            cursor.getColumnIndexOrThrow("preparation_time")
                        ),
                        isFavorite = cursor.getInt(
                            cursor.getColumnIndexOrThrow("is_favorite")
                        ) == 1,
                        ingredients = getIngredients(id),
                        instructions = getInstructions(id),
                        tags = getTags(id)
                    )
                )
            }
        }

        return recipes
    }

    fun getRecipe(id: Long): Recipe? {
        return getAllRecipes().firstOrNull { it.id == id }
    }

    fun getAllTags(): List<String> {
        val tags = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT name FROM tags ORDER BY name",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                tags.add(cursor.getString(0))
            }
        }

        return tags
    }

    fun deleteRecipe(id: Long) {
        writableDatabase.delete(
            "recipes",
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun setFavorite(id: Long, favorite: Boolean) {
        writableDatabase.update(
            "recipes",
            ContentValues().apply {
                put("is_favorite", if (favorite) 1 else 0)
            },
            "id = ?",
            arrayOf(id.toString())
        )
    }

    private fun getIngredients(id: Long): List<String> {
        return getChildItems(
            "ingredients",
            "ingredient_text",
            id
        )
    }

    private fun getInstructions(id: Long): List<String> {
        return getChildItems(
            "instructions",
            "instruction_text",
            id
        )
    }

    private fun getChildItems(
        table: String,
        column: String,
        id: Long
    ): List<String> {

        val items = mutableListOf<String>()

        readableDatabase.rawQuery(
            "SELECT $column FROM $table WHERE recipe_id = ? ORDER BY position",
            arrayOf(id.toString())
        ).use { cursor ->

            while (cursor.moveToNext()) {
                items.add(cursor.getString(0))
            }
        }

        return items
    }

    private fun getTags(id: Long): List<String> {
        val tags = mutableListOf<String>()

        readableDatabase.rawQuery("""
            SELECT t.name
            FROM tags t
            INNER JOIN recipe_tags rt ON t.id = rt.tag_id
            WHERE rt.recipe_id = ?
            ORDER BY t.name
        """, arrayOf(id.toString())).use { cursor ->

            while (cursor.moveToNext()) {
                tags.add(cursor.getString(0))
            }
        }

        return tags
    }
}
