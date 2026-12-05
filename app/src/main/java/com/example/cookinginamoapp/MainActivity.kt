package com.example.cookinginamoapp

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.example.cookinginamoapp.ui.LoginActivity
import com.example.cookinginamoapp.ui.applySystemBarInsets

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)
        findViewById<View>(R.id.screenRoot).applySystemBarInsets()

        findViewById<Button>(R.id.continueButton)
            .setOnClickListener {
                startActivity(
                    Intent(this, LoginActivity::class.java)
                )
            }
    }
}