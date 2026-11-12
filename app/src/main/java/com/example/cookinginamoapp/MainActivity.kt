
package com.example.digitalcookbook

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import com.example.digitalcookbook.ui.RecipeListActivity

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_welcome)

        findViewById<Button>(R.id.continueButton)
            .setOnClickListener {

                startActivity(
                    Intent(this, RecipeListActivity::class.java)
                )
            }
    }
}
