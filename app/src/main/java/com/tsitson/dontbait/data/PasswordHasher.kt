package com.tsitson.dontbait.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Хеширование паролей PBKDF2-HMAC-SHA256 с уникальной солью: пароли не хранятся в открытом виде. */
object PasswordHasher {
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private val random = SecureRandom()

    fun newSalt(): String = ByteArray(16).also { random.nextBytes(it) }.b64()

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, KEY_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.b64()
    }

    /** Сравнение за постоянное время, чтобы не давать подсказок по таймингу. */
    fun verify(password: String, salt: String, expected: String): Boolean =
        MessageDigest.isEqual(hash(password, salt).toByteArray(), expected.toByteArray())

    private fun ByteArray.b64(): String = Base64.getEncoder().encodeToString(this)
}
