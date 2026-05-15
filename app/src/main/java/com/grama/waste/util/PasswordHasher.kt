package com.grama.waste.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {
    private val random = SecureRandom()

    fun newSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hash(phone: String, password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$phone:$password".toByteArray(Charsets.UTF_8)
        val bytes = digest.digest(input)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}
