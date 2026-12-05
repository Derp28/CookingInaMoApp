package com.example.cookinginamoapp.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.PasswordUtils
import com.example.cookinginamoapp.data.UserDatabaseHelper
import com.example.cookinginamoapp.utils.TotpHelper
import com.example.cookinginamoapp.utils.TotpSecretManager

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var database: UserDatabaseHelper

    private lateinit var usernameInput: EditText
    private lateinit var codeInput: EditText
    private lateinit var newPasswordInput: EditText
    private lateinit var confirmPasswordInput: EditText

    private lateinit var verifyButton: Button
    private lateinit var resetButton: Button

    private lateinit var resetPasswordSection: LinearLayout

    private var verifiedUserId: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_forgot_password)

        database = UserDatabaseHelper(this)

        usernameInput = findViewById(R.id.forgotUsername)
        codeInput = findViewById(R.id.forgotTotpCode)
        newPasswordInput = findViewById(R.id.newPassword)
        confirmPasswordInput = findViewById(R.id.confirmNewPassword)

        verifyButton = findViewById(R.id.verifyRecoveryCodeButton)
        resetButton = findViewById(R.id.resetPasswordButton)

        resetPasswordSection =
            findViewById(R.id.resetPasswordSection)

        resetPasswordSection.visibility = View.GONE

        verifyButton.setOnClickListener {
            verifyAuthenticatorCode()
        }

        resetButton.setOnClickListener {
            resetPassword()
        }
    }

    private fun verifyAuthenticatorCode() {
        val username = usernameInput.text.toString().trim()
        val enteredCode = codeInput.text.toString().trim()

        if (username.isEmpty()) {
            usernameInput.error = "Enter your username."
            return
        }

        if (!enteredCode.matches(Regex("\\d{6}"))) {
            codeInput.error = "Enter a valid 6-digit code."
            return
        }

        val user = database.getUserByUsername(username)

        if (user == null || !user.totpEnabled) {
            Toast.makeText(
                this,
                "Account not found or authenticator is not enabled.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val encryptedSecret = user.totpSecretEncrypted

        if (encryptedSecret.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Authenticator setup is unavailable for this account.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            val secret = TotpSecretManager.decryptSecret(
                encryptedSecret
            )

            val isValid = TotpHelper.verifyTotpCode(
                secret,
                enteredCode
            )

            if (isValid) {
                verifiedUserId = user.id

                usernameInput.isEnabled = false
                codeInput.isEnabled = false
                verifyButton.isEnabled = false

                resetPasswordSection.visibility = View.VISIBLE

                Toast.makeText(
                    this,
                    "Code verified. You may now reset your password.",
                    Toast.LENGTH_LONG
                ).show()

            } else {
                codeInput.error = "Incorrect authenticator code."
            }

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Could not verify your authenticator. Please try setting it up again.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun resetPassword() {
        val userId = verifiedUserId

        if (userId == null) {
            Toast.makeText(
                this,
                "Verify your authenticator code first.",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val newPassword = newPasswordInput.text.toString()
        val confirmPassword = confirmPasswordInput.text.toString()

        if (!PasswordUtils.isAcceptable(newPassword)) {
            newPasswordInput.error =
                "Use at least 8 characters with uppercase, lowercase, and a digit."
            return
        }

        if (newPassword != confirmPassword) {
            confirmPasswordInput.error = "Passwords do not match."
            return
        }

        try {
            val passwordHash = PasswordUtils.hashPassword(newPassword)

            val updated = database.updatePasswordHash(
                userId,
                passwordHash
            )

            if (updated) {
                Toast.makeText(
                    this,
                    "Password reset successfully. Please log in.",
                    Toast.LENGTH_LONG
                ).show()

                finish()

            } else {
                Toast.makeText(
                    this,
                    "Password could not be updated.",
                    Toast.LENGTH_LONG
                ).show()
            }

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "An error occurred while resetting your password.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
