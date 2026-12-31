package com.aamnnr.duitku.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN disimpan sebagai "pbkdf2:iterasi:salt:hash". Format lama "salt:hash" (SHA-256 sekali) masih diterima
 * dan diganti ke format baru setelah PIN benar ([needsUpgrade]). Hitungannya berat: jangan di main thread.
 */
object PinHasher {
    private const val PREFIX = "pbkdf2"
    private const val ITERATIONS = 120_000

    fun hash(pin: String, salt: String = newSalt(), iterations: Int = ITERATIONS): String {
        val spec = PBEKeySpec(pin.toCharArray(), salt.toByteArray(), iterations, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return "$PREFIX:$iterations:$salt:${key.hex()}"
    }

    fun verify(pin: String, stored: String?): Boolean {
        val parts = stored?.split(':') ?: return false
        val expected = when {
            parts.size == 4 && parts[0] == PREFIX -> hash(pin, parts[2], parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false)
            parts.size == 2 -> legacyHash(pin, parts[0])
            else -> return false
        }
        return MessageDigest.isEqual(expected.toByteArray(), stored.toByteArray())
    }

    fun needsUpgrade(stored: String?): Boolean = stored != null && !stored.startsWith("$PREFIX:$ITERATIONS:")

    internal fun legacyHash(pin: String, salt: String): String =
        "$salt:" + MessageDigest.getInstance("SHA-256").digest("$salt|$pin".toByteArray()).hex()

    private fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.hex()
    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}

/** PIN yang paling mudah ditebak: angka kembar, berurutan, atau pola berulang (121212, 123123, 112233). */
fun isEasyPin(pin: String): Boolean {
    val steps = pin.zipWithNext { a, b -> b - a }
    return steps.distinct().size == 1 && steps.first() in -1..1 ||
        pin.take(2).repeat(3) == pin ||
        pin.take(3).repeat(2) == pin ||
        pin.chunked(2).all { it[0] == it[1] }
}

/**
 * Jeda setelah PIN salah berulang. Memakai waktu sejak HP menyala (elapsedRealtime), bukan jam HP,
 * supaya jeda tidak bisa dilewati dengan memajukan jam.
 */
data class PinLockout(val fails: Int = 0, val since: Long = 0) {
    private val pause: Long
        get() = when {
            fails < FREE_TRIES -> 0
            fails == FREE_TRIES -> 30_000
            fails == FREE_TRIES + 1 -> 60_000
            fails == FREE_TRIES + 2 -> 5 * 60_000
            fails == FREE_TRIES + 3 -> 15 * 60_000
            else -> 60 * 60_000
        }

    fun remaining(now: Long): Long = (pause - (now - since)).coerceIn(0, pause)
    fun failed(now: Long) = PinLockout(fails + 1, now)

    /** HP dinyalakan ulang (hitungan waktu mulai dari nol): jeda diulang dari awal. */
    fun afterReboot(now: Long) = if (now < since) copy(since = now) else this

    fun encode() = "$fails;$since"

    companion object {
        const val FREE_TRIES = 5
        fun decode(s: String?): PinLockout {
            val p = s?.split(';') ?: return PinLockout()
            return PinLockout(p.getOrNull(0)?.toIntOrNull() ?: 0, p.getOrNull(1)?.toLongOrNull() ?: 0)
        }
    }
}
