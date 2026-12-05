package com.example.cookinginamoapp.ui

import android.content.Intent
import android.database.sqlite.SQLiteConstraintException
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.PasswordUtils
import com.example.cookinginamoapp.data.UserDatabaseHelper
import java.io.File

class RegisterActivity : AppCompatActivity() {

    private lateinit var database: UserDatabaseHelper

    private lateinit var usernameInput: EditText
    private lateinit var passwordInput: EditText
    private lateinit var confirmPasswordInput: EditText
    private lateinit var strengthText: TextView
    private lateinit var profileImage: ImageView
    private lateinit var enableTotpCheckbox: CheckBox

    private var selectedPhotoUri: Uri? = null
    private var pendingCameraUri: Uri? = null

    private val galleryLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // Image can still be displayed during this session.
                }

                selectedPhotoUri = uri
                profileImage.setImageURI(uri)
            }
        }

    private val cameraLauncher =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success && pendingCameraUri != null) {
                selectedPhotoUri = pendingCameraUri
                profileImage.setImageURI(pendingCameraUri)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        findViewById<View>(R.id.screenRoot).applySystemBarInsets()

        database = UserDatabaseHelper(this)

        usernameInput = findViewById(R.id.registerUsername)
        passwordInput = findViewById(R.id.registerPassword)
        confirmPasswordInput = findViewById(R.id.confirmPassword)
        strengthText = findViewById(R.id.passwordStrength)
        profileImage = findViewById(R.id.registerProfileImage)

        enableTotpCheckbox =
            findViewById(R.id.enableTotpCheckbox)

        findViewById<Button>(R.id.uploadPhotoButton)
            .setOnClickListener {
                galleryLauncher.launch(arrayOf("image/*"))
            }

        findViewById<Button>(R.id.takePhotoButton)
            .setOnClickListener {
                openCamera()
            }

        findViewById<Button>(R.id.createAccountButton)
            .setOnClickListener {
                register()
            }

        findViewById<Button>(R.id.cancelRegistrationButton)
            .setOnClickListener {
                finish()
            }

        passwordInput.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) = Unit

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                updatePasswordStrength(s.toString())
            }

            override fun afterTextChanged(s: Editable?) = Unit
        })
    }

    private fun openCamera() {
        try {
            val directory = getExternalFilesDir(
                Environment.DIRECTORY_PICTURES
            ) ?: filesDir

            val photoFile = File(
                directory,
                "profile_${System.currentTimeMillis()}.jpg"
            )

            val cameraUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                photoFile
            )

            pendingCameraUri = cameraUri
            cameraLauncher.launch(cameraUri)

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Unable to open camera: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun updatePasswordStrength(password: String) {
        val strength = PasswordUtils.getStrength(password)
        strengthText.text = "Password strength: $strength"
    }

    private fun register() {
        val username = usernameInput.text.toString().trim()
        val password = passwordInput.text.toString()
        val confirmPassword = confirmPasswordInput.text.toString()

        if (!username.matches(Regex("^[A-Za-z0-9_]{3,20}$"))) {
            usernameInput.error =
                "Use 3–20 letters, numbers, or underscores."
            return
        }

        if (!PasswordUtils.isAcceptable(password)) {
            passwordInput.error =
                "Use at least 8 characters, including uppercase, lowercase, and a number."
            return
        }

        if (password != confirmPassword) {
            confirmPasswordInput.error = "Passwords do not match."
            return
        }

        try {
            val passwordHash = PasswordUtils.hashPassword(password)

            // Create the account and retrieve its database ID.
            val userId = database.registerUser(
                username = username,
                passwordHash = passwordHash,
                profileImageUri = selectedPhotoUri?.toString()
            )

            if (enableTotpCheckbox.isChecked) {

                // Continue to Google Authenticator setup.
                val setupIntent = Intent(
                    this,
                    TotpSetupActivity::class.java
                ).apply {
                    putExtra("user_id", userId)
                    putExtra("username", username)
                }

                startActivity(setupIntent)
                finish()

            } else {

                // Existing registration flow.
                val loginIntent = Intent(
                    this,
                    LoginActivity::class.java
                ).apply {
                    putExtra(
                        LoginActivity.EXTRA_PREFILL_USERNAME,
                        username
                    )
                    putExtra(
                        LoginActivity.EXTRA_PREFILL_PASSWORD,
                        password
                    )
                    putExtra(
                        LoginActivity.EXTRA_REGISTRATION_SUCCESS,
                        true
                    )

                    addFlags(
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                                Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                }

                startActivity(loginIntent)
                finish()
            }

        } catch (e: SQLiteConstraintException) {
            usernameInput.error = "That username is already taken."

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Registration failed: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
