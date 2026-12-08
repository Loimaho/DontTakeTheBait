package com.tsitson.hexlore.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import kotlin.math.log2
import kotlin.math.pow

/** Учебные криптографические инструменты для раздела «Лаборатория». */
object LabTools {

    data class PasswordReport(
        val entropyBits: Double,
        val score: Int,          // 0..4
        val verdict: String,
        val crackTime: String,
        val checks: List<Pair<String, Boolean>>
    )

    private val common = setOf(
        "123456", "password", "qwerty", "123456789", "12345678", "111111", "admin",
        "qwerty123", "1q2w3e4r", "iloveyou", "000000", "пароль", "йцукен", "abc123"
    )

    fun analyzePassword(p: String): PasswordReport {
        val hasLower = p.any { it.isLowerCase() }
        val hasUpper = p.any { it.isUpperCase() }
        val hasDigit = p.any { it.isDigit() }
        val hasSymbol = p.any { !it.isLetterOrDigit() }
        val hasCyr = p.any { it in 'а'..'я' || it in 'А'..'Я' || it == 'ё' || it == 'Ё' }
        var pool = 0
        if (hasLower) pool += 26
        if (hasUpper) pool += 26
        if (hasCyr) pool += 33
        if (hasDigit) pool += 10
        if (hasSymbol) pool += 32
        val isCommon = p.lowercase() in common
        val repeats = Regex("(.)\\1{2,}").containsMatchIn(p)
        var entropy = if (pool == 0) 0.0 else p.length * log2(pool.toDouble())
        if (isCommon) entropy = minOf(entropy, 5.0)
        if (repeats) entropy *= 0.8

        val score = when {
            entropy < 28 -> 0
            entropy < 40 -> 1
            entropy < 60 -> 2
            entropy < 80 -> 3
            else -> 4
        }
        val verdict = listOf("Очень слабый", "Слабый", "Средний", "Надёжный", "Отличный")[score]
        // Офлайн-перебор на мощной GPU-ферме: ~10^11 вариантов в секунду, в среднем нужна половина пространства.
        val seconds = 2.0.pow(entropy) / 2 / 1e11
        val checks = listOf(
            "Не короче 12 символов" to (p.length >= 12),
            "Строчные и заглавные буквы" to (hasLower && hasUpper),
            "Есть цифры" to hasDigit,
            "Есть спецсимволы" to hasSymbol,
            "Не из списка популярных" to (!isCommon && p.isNotEmpty()),
            "Нет повторов вида «aaa»" to (!repeats && p.isNotEmpty()),
        )
        return PasswordReport(entropy, score, verdict, humanTime(seconds), checks)
    }

    private fun humanTime(s: Double): String = when {
        s < 1 -> "мгновенно"
        s < 60 -> "${s.toInt()} сек"
        s < 3600 -> "${(s / 60).toInt()} мин"
        s < 86400 -> "${(s / 3600).toInt()} ч"
        s < 31_536_000 -> "${(s / 86400).toInt()} дн"
        s < 31_536_000.0 * 1000 -> "${(s / 31_536_000).toInt()} лет"
        s < 31_536_000.0 * 1e6 -> "${(s / 31_536_000 / 1000).toInt()} тыс. лет"
        s < 31_536_000.0 * 1e9 -> "${(s / 31_536_000 / 1e6).toInt()} млн лет"
        else -> "больше возраста Вселенной"
    }

    private const val LAT = "abcdefghijklmnopqrstuvwxyz"
    private const val CYR = "абвгдеёжзийклмнопрстуфхцчшщъыьэюя"

    private fun shiftChar(c: Char, k: Int): Char {
        for (alpha in listOf(LAT, CYR)) {
            val i = alpha.indexOf(c.lowercaseChar())
            if (i >= 0) {
                val n = alpha.length
                val r = alpha[((i + k) % n + n) % n]
                return if (c.isUpperCase()) r.uppercaseChar() else r
            }
        }
        return c
    }

    fun caesar(text: String, shift: Int, decrypt: Boolean = false): String =
        text.map { shiftChar(it, if (decrypt) -shift else shift) }.joinToString("")

    fun vigenere(text: String, key: String, decrypt: Boolean = false): String {
        val shifts = key.lowercase().mapNotNull { ch ->
            LAT.indexOf(ch).takeIf { it >= 0 } ?: CYR.indexOf(ch).takeIf { it >= 0 }
        }
        if (shifts.isEmpty()) return text
        var j = 0
        return text.map { c ->
            if (c.isLetter() && (LAT.contains(c.lowercaseChar()) || CYR.contains(c.lowercaseChar()))) {
                val k = shifts[j++ % shifts.size]
                shiftChar(c, if (decrypt) -k else k)
            } else c
        }.joinToString("")
    }

    fun hash(text: String, algorithm: String): String =
        MessageDigest.getInstance(algorithm).digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    fun base64Encode(text: String): String = Base64.getEncoder().encodeToString(text.toByteArray())

    fun base64Decode(text: String): String =
        runCatching { String(Base64.getDecoder().decode(text.trim())) }.getOrElse { "⚠ Некорректная строка Base64" }

    private val rng = SecureRandom()

    fun generatePassword(length: Int, upper: Boolean, digits: Boolean, symbols: Boolean): String {
        val sets = buildList {
            add(LAT)
            if (upper) add(LAT.uppercase())
            if (digits) add("0123456789")
            if (symbols) add("!@#%^&*()-_=+[]{};:,.?")
        }
        val all = sets.joinToString("")
        // Гарантируем хотя бы один символ из каждого выбранного набора.
        val chars = MutableList(length) { all[rng.nextInt(all.length)] }
        sets.forEachIndexed { i, s -> if (i < length) chars[i] = s[rng.nextInt(s.length)] }
        chars.shuffle(rng)
        return chars.joinToString("")
    }
}
