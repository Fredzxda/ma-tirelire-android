package org.matirelire.android

import org.junit.Assert.*
import org.junit.Test
import org.matirelire.android.security.VaultCrypto

class ExportArchiveTest {
    private val password get() = "Une phrase locale 2026!".toCharArray()
    @Test fun encryptedCsvRoundTripsAndDoesNotMutateInput() {
        val csv = "\uFEFFCompte;Montant\r\nCourant;-12,34\r\n".toByteArray()
        val before = csv.copyOf()
        val chars = password
        val archive = ExportArchive.encrypt(csv, chars)
        assertFalse(archive.toString(Charsets.UTF_8).contains("Courant"))
        assertArrayEquals(before, csv)
        assertArrayEquals(csv, ExportArchive.decrypt(archive, chars))
        chars.fill('\u0000')
    }
    @Test fun ledgerBackupIsNotAcceptedAsAnExport() {
        val chars = password
        val material = VaultCrypto.newBackupKey(chars)
        val archive = try { VaultCrypto.encryptBackup("{}".toByteArray(), material) } finally { material.clear() }
        assertThrows(IllegalArgumentException::class.java) { ExportArchive.decrypt(archive, chars) }
        chars.fill('\u0000')
    }
    @Test fun wrongPasswordCannotReadAnExport() {
        val chars = password
        val archive = ExportArchive.encrypt("CSV".toByteArray(), chars)
        assertThrows(java.security.GeneralSecurityException::class.java) {
            ExportArchive.decrypt(archive, "Une autre phrase locale!".toCharArray())
        }
        chars.fill('\u0000')
    }
}
