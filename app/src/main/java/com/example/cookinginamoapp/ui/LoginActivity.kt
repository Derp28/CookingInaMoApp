package com.example.cookinginamoapp.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.UserDatabaseHelper
import com.example.cookinginamoapp.data.UserSessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var database: UserDatabaseHelper
    private lateinit var sessionManager: UserSessionManager

    private lateinit var usernameInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var rememberMe: CheckBox
    private lateinit var registerButton: Button

    private lateinit var rememberedProfile: View
    private lateinit var rememberedImage: ImageView
    private lateinit var rememberedName: TextView
    private lateinit var switchAccountText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        findViewById<View>(R.id.screenRoot).applySystemBarInsets()

        database = UserDatabaseHelper(this)
        sessionManager = UserSessionManager(this)

        usernameInput = findViewById(R.id.loginUsername)
        passwordInput = findViewById(R.id.loginPassword)
        rememberMe = findViewById(R.id.rememberMe)
        registerButton = findViewById(R.id.registerButton)

        rememberedProfile = findViewById(R.id.rememberedProfile)
        rememberedImage = findViewById(R.id.rememberedProfileImage)
        rememberedName = findViewById(R.id.rememberedProfileName)
        switchAccountText = findViewById(R.id.switchAccountText)

        showRememberedProfile()
        applyPrefill(intent)

        findViewById<Button>(R.id.loginButton).setOnClickListener {
            login()
        }

        registerButton.setOnClickListener {
            startActivity(
                Intent(this, RegisterActivity::class.java)
            )
        }

        // Open the password recovery screen.
        findViewById<TextView>(R.id.forgotPasswordText)
            .setOnClickListener {
                startActivity(
                    Intent(this, ForgotPasswordActivity::class.java)
                )
            }

        rememberedProfile.setOnClickListener {
            usernameInput.setText(rememberedName.text)
            passwordInput.text.clear()
            passwordInput.requestFocus()
        }

        switchAccountText.setOnClickListener {
            usernameInput.text.clear()
            passwordInput.text.clear()
            usernameInput.requestFocus()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyPrefill(intent)
    }

    private fun showRememberedProfile() {
        val userId = sessionManager.getRememberedUserId()

        if (userId == null) {
            rememberedProfile.visibility = View.GONE
            switchAccountText.visibility = View.GONE
            return
        }

        val user = database.getUserById(userId)

        if (user == null) {
            sessionManager.clearRememberedUser()
            rememberedProfile.visibility = View.GONE
            switchAccountText.visibility = View.GONE
            return
        }

        rememberedProfile.visibility = View.VISIBLE
        switchAccountText.visibility = View.VISIBLE

        rememberedName.text = user.username

        if (user.profileImageUri != null) {
            try {
                rememberedImage.setImageURI(
                    android.net.Uri.parse(user.profileImageUri)
                )
            } catch (_: Exception) {
                rememberedImage.setImageResource(
                    android.R.drawable.ic_menu_myplaces
                )
            }
        } else {
            rememberedImage.setImageResource(
                android.R.drawable.ic_menu_myplaces
            )
        }
    }

    private fun applyPrefill(source: Intent?) {
        val username = source?.getStringExtra(EXTRA_PREFILL_USERNAME)
        val password = source?.getStringExtra(EXTRA_PREFILL_PASSWORD)

        if (!username.isNullOrBlank()) {
            usernameInput.setText(username)
        }

        if (!password.isNullOrBlank()) {
            passwordInput.setText(password)
            passwordInput.setSelection(passwordInput.text.length)
        }

        if (
            source?.getBooleanExtra(
                EXTRA_REGISTRATION_SUCCESS,
                false
            ) == true
        ) {
            Toast.makeText(
                this,
                "Registration successful! You can now log in.",
                Toast.LENGTH_LONG
            ).show()
        }

        // Remove temporary credentials after prefill.
        source?.removeExtra(EXTRA_PREFILL_PASSWORD)
        source?.removeExtra(EXTRA_REGISTRATION_SUCCESS)
    }

    private fun login() {
        val username = usernameInput.text.toString().trim()
        val password = passwordInput.text.toString()

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(
                this,
                "Please enter your username and password.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val user = database.authenticate(username, password)

        if (user == null) {
            passwordInput.error = "Incorrect username or password"

            registerButton.backgroundTintList =
                ColorStateList.valueOf(
                    Color.parseColor("#B3261E")
                )

            registerButton.text = "Register — Create an account"

            Toast.makeText(
                this,
                "Login unsuccessful. Please check your credentials or register.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        if (rememberMe.isChecked) {
            sessionManager.rememberUser(user.id)
        } else {
            sessionManager.clearRememberedUser()
        }

        val intent = Intent(this, RecipeListActivity::class.java)
        intent.putExtra("logged_in_user_id", user.id)

        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_PREFILL_USERNAME = "prefill_username"
        const val EXTRA_PREFILL_PASSWORD = "prefill_password"
        const val EXTRA_REGISTRATION_SUCCESS = "registration_success"
    }
}
