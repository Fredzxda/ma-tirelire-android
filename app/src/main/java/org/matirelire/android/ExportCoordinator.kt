package org.matirelire.android

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import org.matirelire.android.security.VaultCrypto
import java.util.Locale

internal sealed interface ExportSource {
    data class Operations(val data: LedgerData, val rows: List<DemoTransaction>) : ExportSource
    data class Report(val data: LedgerData, val result: StatisticsResult, val preferences: StatisticsPreferences) : ExportSource
    data object EncryptedFile : ExportSource
}

/** Session-only state. The vault clears it on every lock, including picker timeouts. */
internal class ExportCoordinator(private val context: Context, private val scope: CoroutineScope) {
    var source by mutableStateOf<ExportSource?>(null); private set
    var busy by mutableStateOf(false); private set
    var feedback by mutableStateOf<Int?>(null); private set
    var outputName by mutableStateOf<String?>(null); private set
    var destination by mutableStateOf<Uri?>(null); private set
    var inputRequested by mutableStateOf(false); private set
    var settingsRead by mutableStateOf(false); private set
    private var bytes: ByteArray? = null
    private var job: Job? = null
    private var generation = 0L
    private var inputPassword: CharArray? = null

    fun open(value: ExportSource) { clear(); source = value }
    fun dismissFeedback() { feedback = null }
    fun clear() {
        generation++
        job?.cancel(); job = null
        source = null; busy = false; outputName = null; destination = null; feedback = null
        inputRequested = false; settingsRead = false
        bytes?.fill(0); bytes = null
        inputPassword?.fill('\u0000'); inputPassword = null
    }
    /** The permanent file host owns SAF, even while the gate hides the page. */
    fun requestSettingsInput(password: String): Boolean {
        if (busy || password.isEmpty()) return false
        open(ExportSource.EncryptedFile)
        if (!prepareInput(password)) return false
        settingsRead = true; inputRequested = true
        return true
    }
    fun consumeInputRequest() { inputRequested = false }
    fun leaveSettingsRead() { if (settingsRead) clear() }
    fun consumeOutputName() { outputName = null }
    fun selectDestination(uri: Uri?) {
        if (bytes == null) {
            if (uri != null) feedback = R.string.export_cancelled
            return
        }
        if (uri == null) { bytes?.fill(0); bytes = null; return }
        destination = uri
    }
    private fun local(uri: Uri) {
        require(uri.scheme == "content" && uri.authority in setOf(
            "com.android.externalstorage.documents", "com.android.providers.downloads.documents"))
    }
    fun prepare(encrypted: Boolean, password: String, locale: Locale) {
        val selection = source ?: return
        if (busy || selection == ExportSource.EncryptedFile) return
        val chars = password.toCharArray()
        busy = true; feedback = null
        val started = generation
        job = scope.launch {
            try {
                val prepared = withContext(Dispatchers.Default) {
                    val csv = when (selection) {
                        is ExportSource.Operations -> LedgerCsvExport.operations(selection.data, selection.rows, locale)
                        is ExportSource.Report -> LedgerCsvExport.statistics(selection.data, selection.result, selection.preferences, locale)
                        ExportSource.EncryptedFile -> error("Invalid export source")
                    }
                    try {
                        require(csv.size <= VaultCrypto.MAX_BACKUP_PAYLOAD_BYTES)
                        if (encrypted) ExportArchive.encrypt(csv, chars) else csv.copyOf()
                    } finally { csv.fill(0) }
                }
                bytes?.fill(0); bytes = prepared
                outputName = "ma-tirelire-${if (selection is ExportSource.Report) "statistiques" else "operations"}-${java.time.LocalDate.now()}${if (encrypted) ".mtcsv" else ".csv"}"
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: IllegalArgumentException) { feedback = if (encrypted) R.string.export_password_or_size else R.string.export_failed }
            catch (_: Exception) { feedback = R.string.export_failed }
            finally { chars.fill('\u0000'); if (generation == started) busy = false }
        }
    }
    fun prepareInput(password: String): Boolean {
        if (busy || source != ExportSource.EncryptedFile || password.isEmpty()) return false
        inputPassword?.fill('\u0000'); inputPassword = password.toCharArray()
        return true
    }
    fun selectInput(uri: Uri?) {
        val chars = inputPassword ?: return
        inputPassword = null
        if (uri == null) { chars.fill('\u0000'); return }
        busy = true; feedback = null
        val started = generation
        job = scope.launch {
            try {
                val plain = withContext(Dispatchers.IO) {
                    local(uri)
                    val archive = requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        try {
                            while (true) {
                                ensureActive()
                                val count = input.read(buffer)
                                if (count < 0) break
                                require(output.size().toLong() + count <= VaultCrypto.MAX_ARCHIVE_BYTES)
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } finally { buffer.fill(0) }
                    }
                    try { ExportArchive.decrypt(archive, chars) } finally { archive.fill(0) }
                }
                bytes?.fill(0); bytes = plain
                outputName = "ma-tirelire-export-${java.time.LocalDate.now()}.csv"
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { feedback = R.string.export_read_failed }
            finally { chars.fill('\u0000'); if (generation == started) busy = false }
        }
    }
    /** Called only after the gate has resumed an authenticated, visible session. */
    fun writeDestination() {
        val uri = destination ?: return
        val payload = bytes ?: return
        destination = null; bytes = null; busy = true
        val started = generation
        job = scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    local(uri)
                        requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { output ->
                            var offset = 0
                            while (offset < payload.size) {
                                ensureActive()
                                val count = minOf(8192, payload.size - offset)
                                output.write(payload, offset, count); offset += count
                            }
                            output.flush()
                        }
                        requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                            val buffer = ByteArray(8192)
                            try {
                                var offset = 0
                                while (true) {
                                    ensureActive()
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    check(offset.toLong() + count <= payload.size)
                                    check((0 until count).all { buffer[it] == payload[offset + it] })
                                    offset += count
                                }
                                check(offset == payload.size)
                            } finally { buffer.fill(0) }
                        }
                    // Keep the destination on failure; never delete a provider document automatically.
                }
                source = null; feedback = R.string.export_success
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { feedback = R.string.export_failed }
            finally { payload.fill(0); if (generation == started) busy = false }
        }
    }
}
