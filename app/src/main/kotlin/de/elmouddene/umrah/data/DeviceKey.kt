package de.elmouddene.umrah.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import de.elmouddene.umrah.core.SealBrokenException
import de.elmouddene.umrah.core.Sealer
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Der Tresorschluessel liegt nur verschluesselt auf dem Handy. Der Schluessel dafuer steckt im Android Keystore und
 * kann das Geraet nicht verlassen. Er ist absichtlich nicht an Fingerabdruck oder Displaysperre gebunden: Sonst waeren
 * nach dem Aendern der Displaysperre alle Dokumente verloren. Die App-Sperre prueft das Entsperren getrennt.
 */
class DeviceKey(private val file: File, private val alias: String = "umrah_vault") {

    /** Liest den Schluessel. Legt nur dann einen neuen an, wenn [mayCreate] sagt, dass noch kein Tresor existiert. */
    fun open(mayCreate: Boolean): Sealer {
        if (file.isFile) return Sealer.fromBytes(unwrap(file.readBytes()))
        if (!mayCreate) throw SealBrokenException("vault key missing")
        val raw = Sealer.newKeyBytes()
        val wrapped = wrap(raw)
        val tmp = File(file.parentFile, file.name + ".tmp")
        FileOutputStream(tmp).use { it.write(wrapped); it.fd.sync() }
        if (!tmp.renameTo(file)) throw IOException("cannot store vault key")
        return Sealer.fromBytes(raw)
    }

    private fun wrap(raw: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(ALG).apply { init(Cipher.ENCRYPT_MODE, existingKey() ?: createKey()) }
        return cipher.iv + cipher.doFinal(raw)
    }

    private fun unwrap(b: ByteArray): ByteArray {
        val key = existingKey() ?: throw SealBrokenException("device key missing")
        if (b.size <= IV) throw SealBrokenException("vault key damaged")
        try {
            val cipher = Cipher.getInstance(ALG).apply { init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, b, 0, IV)) }
            return cipher.doFinal(b, IV, b.size - IV)
        } catch (e: GeneralSecurityException) {
            throw SealBrokenException("vault key damaged", e)
        }
    }

    private fun existingKey(): SecretKey? =
        KeyStore.getInstance(STORE).apply { load(null) }.getKey(alias, null) as SecretKey?

    private fun createKey(): SecretKey = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE).apply {
        init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
    }.generateKey()

    private companion object {
        const val STORE = "AndroidKeyStore"
        const val ALG = "AES/GCM/NoPadding"
        const val IV = 12
    }
}
