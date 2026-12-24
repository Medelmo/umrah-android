package de.elmouddene.umrah.core

import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Daten sind beschaedigt, wurden veraendert oder gehoeren nicht zu diesem Schluessel. */
class SealBrokenException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * AES-256-GCM. Format: Magic "UMS1", 12 Byte Zufalls-IV, Chiffrat mit Tag.
 * [context] wird mitgeprueft, aber nicht gespeichert: Eine Datei laesst sich nicht unbemerkt gegen eine andere tauschen.
 */
class Sealer(private val key: SecretKey) {
    fun seal(plain: ByteArray, context: String): ByteArray {
        val iv = ByteArray(IV).also(random::nextBytes)
        val cipher = Cipher.getInstance(ALG).apply {
            init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            updateAAD(context.toByteArray())
        }
        return MAGIC + iv + cipher.doFinal(plain)
    }

    fun open(sealed: ByteArray, context: String): ByteArray {
        if (sealed.size < MAGIC.size + IV + TAG_BITS / 8 || !sealed.copyOf(MAGIC.size).contentEquals(MAGIC)) {
            throw SealBrokenException("not a sealed file")
        }
        try {
            val cipher = Cipher.getInstance(ALG).apply {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, sealed, MAGIC.size, IV))
                updateAAD(context.toByteArray())
            }
            val start = MAGIC.size + IV
            return cipher.doFinal(sealed, start, sealed.size - start)
        } catch (e: GeneralSecurityException) {
            throw SealBrokenException("wrong key or damaged data", e)
        }
    }

    companion object {
        private const val ALG = "AES/GCM/NoPadding"
        private const val IV = 12
        private const val TAG_BITS = 128
        private val MAGIC = "UMS1".toByteArray(Charsets.US_ASCII)
        private val random = SecureRandom()

        fun newKeyBytes(): ByteArray = ByteArray(32).also(random::nextBytes)
        fun fromBytes(raw: ByteArray): Sealer {
            require(raw.size == 32)
            return Sealer(SecretKeySpec(raw, "AES"))
        }
    }
}
