package com.example.lifeos.domain

import java.security.SecureRandom

/**
 * Davet kodu kuralları (G2). Belirsiz karakterler (0/O, 1/I) yok.
 */
object SharedListInviteCode {
    const val LENGTH = 8

    private val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray()
    private val allowed = alphabet.toSet()

    fun generate(random: SecureRandom = SecureRandom()): String {
        val chars = CharArray(LENGTH) { alphabet[random.nextInt(alphabet.size)] }
        return String(chars)
    }

    /**
     * Boşluk / tire temizler, büyük harfe çevirir; geçersizse null.
     */
    fun normalize(raw: String): String? {
        val cleaned = raw.trim()
            .replace("-", "")
            .replace(" ", "")
            .uppercase()
        if (cleaned.length != LENGTH) return null
        if (cleaned.any { it !in allowed }) return null
        return cleaned
    }
}
