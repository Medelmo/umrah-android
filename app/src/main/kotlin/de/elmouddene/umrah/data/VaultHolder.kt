package de.elmouddene.umrah.data

import de.elmouddene.umrah.core.DocumentVault
import java.io.File
import java.io.IOException

/** Tresorordner und Schluessel gehoeren zusammen und liegen in noBackupFilesDir. */
class VaultHolder(private val base: File, private val alias: String = "umrah_vault") {
    private val dir = File(base, "vault")
    private val keyFile = File(base, "vault.key")

    fun open(): DocumentVault {
        val empty = !dir.exists() || dir.walk().none { it.isFile && it.name.endsWith(".sealed") }
        return DocumentVault(dir, DeviceKey(keyFile, alias).open(mayCreate = empty))
    }

    /** Beginnt einen neuen Tresor. Der unlesbare Stand wird nur zur Seite gelegt, nie geloescht. */
    fun setAsideAndRestart(now: Long): DocumentVault {
        val aside = File(base, "unreadable-$now")
        if (!aside.mkdirs()) throw IOException("cannot create folder")
        for (f in listOf(dir, keyFile)) if (f.exists() && !f.renameTo(File(aside, f.name))) throw IOException("cannot move ${f.name}")
        return open()
    }
}
