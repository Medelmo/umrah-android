package de.elmouddene.umrah.core

import kotlinx.serialization.Serializable

/** Art eines Dokuments. Reihenfolge = Reihenfolge in der App. */
@Serializable
enum class DocCategory { IDENTITY, TRAVEL, STAY, HEALTH, INSURANCE, OTHER }

/**
 * Ein Dokument im Tresor. [fields] und [tags] sind frei belegbar, damit neue Angaben ohne neues Datenformat dazukommen.
 * Die Datei selbst liegt getrennt und verschluesselt unter [id].
 */
@Serializable
data class DocumentEntry(
    val id: String,
    val title: String,
    val person: String = "",
    val category: DocCategory = DocCategory.OTHER,
    val note: String = "",
    val tags: List<String> = emptyList(),
    val fields: Map<String, String> = emptyMap(),
    val mimeType: String,
    val sizeBytes: Long,
    val pinned: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long,
)

/** Gesamter Inhalt des Index. Unbekannte Felder werden beim Lesen ignoriert, fehlende bekommen Standardwerte. */
@Serializable
data class VaultIndex(
    val schema: Int = CURRENT_SCHEMA,
    val documents: List<DocumentEntry> = emptyList(),
    val entries: List<TripEntry> = emptyList(),
) {
    companion object { const val CURRENT_SCHEMA = 1 }
}

object MimeTypes {
    const val PDF = "application/pdf"
    val supported = setOf(PDF, "image/jpeg", "image/png", "image/webp")

    /** Erkennt den Typ am Dateianfang. Der Absender (Mail, WhatsApp) meldet ihn oft falsch. */
    fun sniff(b: ByteArray): String? = when {
        b.startsWith(0x25, 0x50, 0x44, 0x46, 0x2D) -> PDF
        b.startsWith(0xFF, 0xD8, 0xFF) -> "image/jpeg"
        b.startsWith(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> "image/png"
        b.size >= 12 && b.startsWith(0x52, 0x49, 0x46, 0x46) && String(b, 8, 4, Charsets.US_ASCII) == "WEBP" -> "image/webp"
        else -> null
    }

    private fun ByteArray.startsWith(vararg v: Int) = size >= v.size && v.indices.all { this[it] == v[it].toByte() }
}
