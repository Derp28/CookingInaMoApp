
package com.example.cookinginamoapp.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.net.URLEncoder
import java.security.SecureRandom
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import androidx.core.graphics.createBitmap
import androidx.core.graphics.set

object TotpHelper {

    fun verifyTotpCode(
        secretKey: String,
        userInputCode: String,
        window: Int = 1
    ): Boolean {
        val cleanInput = userInputCode.trim()

        if (!cleanInput.matches(Regex("\\d{6}"))) {
            return false
        }

        if (window < 0) return false

        return try {
            val currentStep = (System.currentTimeMillis() / 1000L) / 30L

            for (i in -window..window) {
                if (generateTotpForStep(secretKey, currentStep + i) == cleanInput) {
                    return true
                }
            }

            false
        } catch (e: Exception) {
            false
        }
    }

    private fun generateTotpForStep(
        secretKey: String,
        step: Long
    ): String {
        val keyBytes = base32Decode(secretKey)
        val data = ByteBuffer.allocate(8).putLong(step).array()

        val mac = Mac.getInstance("HmacSHA1").apply {
            init(SecretKeySpec(keyBytes, "HmacSHA1"))
        }

        val hash = mac.doFinal(data)

        // Dynamic truncation offset.
        val offset = hash[hash.size - 1].toInt() and 0x0F

        // Extract a positive 31-bit integer.
        val truncated =
            ((hash[offset].toInt() and 0x7F) shl 24) or
                    ((hash[offset + 1].toInt() and 0xFF) shl 16) or
                    ((hash[offset + 2].toInt() and 0xFF) shl 8) or
                    (hash[offset + 3].toInt() and 0xFF)

        // Convert to a six-digit code.
        val otp = truncated % 1_000_000

        return String.format(java.util.Locale.US, "%06d", otp)
    }

    private fun base32Decode(input: String): ByteArray {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val cleanInput = input
            .uppercase(java.util.Locale.US)
            .replace("=", "")
            .replace(" ", "")

        require(cleanInput.isNotEmpty()) {
            "Secret key cannot be empty"
        }

        val output = ArrayList<Byte>()
        var buffer = 0
        var bitsLeft = 0

        for (char in cleanInput) {
            val value = alphabet.indexOf(char)

            require(value >= 0) {
                "Invalid Base32 character"
            }

            buffer = (buffer shl 5) or value
            bitsLeft += 5

            if (bitsLeft >= 8) {
                output.add(
                    ((buffer shr (bitsLeft - 8)) and 0xFF).toByte()
                )
                bitsLeft -= 8
            }
        }

        return output.toByteArray()
    }


    private const val ISSUER = "CookingInaMoApp"

    // Generate a 16-character Base32 secret (80 bits).
    fun generateSecretKey(): String {
        val bytes = ByteArray(10)
        SecureRandom().nextBytes(bytes)
        return base32Encode(bytes)
    }

    // Create the Google Authenticator provisioning URI.
    fun getQrCodeUrl(
        username: String,
        secretKey: String
    ): String {
        val encodedIssuer = URLEncoder.encode(ISSUER, "UTF-8")
        val encodedUsername = URLEncoder.encode(username, "UTF-8")
        val label = "$encodedIssuer:$encodedUsername"

        return "otpauth://totp/$label" +
                "?secret=$secretKey" +
                "&issuer=$encodedIssuer" +
                "&algorithm=SHA1&digits=6&period=30"
    }

    // Render the provisioning URI as a QR code.
    fun generateQrCodeBitmap(
        content: String,
        width: Int = 500
    ): Bitmap {
        val bitMatrix = QRCodeWriter().encode(
            content,
            BarcodeFormat.QR_CODE,
            width,
            width
        )

        val bitmap = createBitmap(width, width, Bitmap.Config.RGB_565)

        for (x in 0 until width) {
            for (y in 0 until width) {
                bitmap[x, y] = if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }

        return bitmap
    }

    // Base32 encoding helper.
    private fun base32Encode(input: ByteArray): String {
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
        val output = StringBuilder()
        var buffer = 0
        var bitsLeft = 0

        for (byte in input) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bitsLeft += 8

            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                output.append(alphabet[index])
                bitsLeft -= 5
            }
        }

        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            output.append(alphabet[index])
        }

        return output.toString()

    }
}
