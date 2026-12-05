package com.example.cookinginamoapp.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.cookinginamoapp.R
import com.example.cookinginamoapp.data.UserDatabaseHelper
import com.example.cookinginamoapp.utils.TotpHelper
import com.example.cookinginamoapp.utils.TotpSecretManager

class TotpSetupActivity : AppCompatActivity() {

    private lateinit var database: UserDatabaseHelper

    private var userId: Long = -1L
    private lateinit var username: String
    private lateinit var secret: String

    private lateinit var qrCodeImage: ImageView
    private lateinit var codeInput: EditText
    private lateinit var verifyButton: Button
    private lateinit var cancelButton: Button
    private lateinit var secretText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_totp_setup)

        database = UserDatabaseHelper(this)

        qrCodeImage = findViewById(R.id.totpQrCode)
        codeInput = findViewById(R.id.totpCodeInput)
        verifyButton = findViewById(R.id.verifyTotpButton)
        cancelButton = findViewById(R.id.cancelTotpButton)
        secretText = findViewById(R.id.totpSecretText)

        userId = intent.getLongExtra("user_id", -1L)
        username = intent.getStringExtra("username") ?: ""

        if (userId == -1L || username.isBlank()) {
            Toast.makeText(
                this,
                "Unable to load account information.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        try {
            val user = database.getUserById(userId)

            if (user == null) {
                Toast.makeText(
                    this,
                    "User account not found.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
                return
            }

            if (user.totpEnabled) {
                Toast.makeText(
                    this,
                    "Authenticator is already enabled.",
                    Toast.LENGTH_LONG
                ).show()
                finish()
                return
            }

            // Reuse a pending secret if setup was previously started.
            // Otherwise, generate and save a new encrypted secret.
            secret = if (
                savedInstanceState != null &&
                savedInstanceState.containsKey("totp_secret")
            ) {
                savedInstanceState.getString("totp_secret")!!
            } else if (!user.totpSecretEncrypted.isNullOrBlank()) {
                TotpSecretManager.decryptSecret(
                    user.totpSecretEncrypted
                )
            } else {
                val newSecret = TotpHelper.generateSecretKey()

                val encryptedSecret =
                    TotpSecretManager.encryptSecret(newSecret)

                database.saveTotpSecret(
                    userId,
                    encryptedSecret
                )

                newSecret
            }

            displayQrCode()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Could not prepare authenticator setup. Please try again.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        verifyButton.setOnClickListener {
            verifyFirstCode()
        }

        cancelButton.setOnClickListener {
            // The secret may remain saved, but TOTP stays disabled.
            finish()
        }
    }

    private fun displayQrCode() {
        val qrUrl = TotpHelper.getQrCodeUrl(
            username,
            secret
        )

        val bitmap = TotpHelper.generateQrCodeBitmap(
            qrUrl,
            600
        )

        qrCodeImage.setImageBitmap(bitmap)

        // Display this only while the user is setting up the account.
        secretText.text = "Manual setup key:\n$secret"
    }

    private fun verifyFirstCode() {
        val enteredCode = codeInput.text.toString().trim()

        if (!enteredCode.matches(Regex("\\d{6}"))) {
            codeInput.error = "Enter a valid 6-digit code."
            return
        }

        val isValid = TotpHelper.verifyTotpCode(
            secret,
            enteredCode
        )

        if (isValid) {
            try {
                database.enableTotp(userId)

                Toast.makeText(
                    this,
                    "Google Authenticator enabled successfully!",
                    Toast.LENGTH_LONG
                ).show()

                finish()

            } catch (e: Exception) {
                Toast.makeText(
                    this,
                    "Could not enable authenticator. Please try again.",
                    Toast.LENGTH_LONG
                ).show()
            }

        } else {
            codeInput.error = "Incorrect code. Check Google Authenticator."
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("totp_secret", secret)
        super.onSaveInstanceState(outState)
    }
}
