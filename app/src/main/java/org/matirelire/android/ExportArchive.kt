package org.matirelire.android

import org.matirelire.android.security.VaultCrypto

/** Encrypted CSV, deliberately distinct from a restorable ledger snapshot. */
internal object ExportArchive {
    private val marker = "MaTirelire-CSV-1\n".toByteArray(Charsets.UTF_8)
    fun encrypt(csv: ByteArray, password: CharArray): ByteArray {
        require(csv.size <= VaultCrypto.MAX_BACKUP_PAYLOAD_BYTES - marker.size)
        val material = VaultCrypto.newBackupKey(password)
        val payload = marker + csv
        try { return VaultCrypto.encryptBackup(payload, material) }
        finally { material.clear(); payload.fill(0) }
    }
    fun decrypt(archive: ByteArray, password: CharArray): ByteArray {
        val payload = VaultCrypto.decryptBackup(archive, password)
        try {
            require(payload.size >= marker.size && marker.indices.all { payload[it] == marker[it] })
            return payload.copyOfRange(marker.size, payload.size)
        } finally { payload.fill(0) }
    }
}
