package org.matirelire.android

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.*
import kotlinx.coroutines.*
import java.time.LocalDate

/** Financial input exists only in this authenticated session; never in saved instance state. */
internal class CsvImportCoordinator(private val context: Context, private val scope: CoroutineScope) {
    var active by mutableStateOf(false); private set
    var bytes by mutableStateOf<ByteArray?>(null); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<Int?>(null); private set
    var plan by mutableStateOf<CsvImportPlan?>(null); private set
    var profile by mutableStateOf(CsvImportProfile())
    var account by mutableIntStateOf(0)
    var start by mutableStateOf(LocalDate.now().withDayOfMonth(1))
    var end by mutableStateOf<LocalDate?>(null)
    var decisions by mutableStateOf<Map<Int, CsvImportDecision>>(emptyMap()); private set
    var result by mutableStateOf<CsvImportResult?>(null); private set
    private var job: Job? = null
    private var generation = 0L
    private var pendingInput: Long? = null
    val sessionToken: Long get() = generation
    fun prepareInput(): Boolean {
        if (!active || busy) return false
        pendingInput = generation; return true
    }
    fun beginCommit(): Boolean {
        if (!active || busy || plan == null) return false
        busy = true; return true
    }
    fun endCommit(token: Long) { if (token == generation) busy = false }
    fun open(data: LedgerData, selectedAccount: Int) {
        clear(); active = true; account = selectedAccount
        profile = data.csvImportState.profiles.firstOrNull() ?: CsvImportProfile()
    }
    fun clear() {
        generation++; pendingInput = null; job?.cancel(); job = null; bytes?.fill(0); bytes = null
        plan = null; decisions = emptyMap(); result = null; error = null; busy = false; active = false
        profile = CsvImportProfile(); account = 0; start = LocalDate.now().withDayOfMonth(1); end = null
    }
    fun failure() { error = R.string.import_failed }
    fun completed(value: CsvImportResult) { result = value; plan = null; bytes?.fill(0); bytes = null; decisions = emptyMap() }
    fun mark(index: Int, decision: CsvImportDecision) {
        decisions = decisions + (index to decision)
    }
    internal fun acceptContent(content: ByteArray) {
        require(active && !busy && content.size in 1..CsvImport.MAX_BYTES)
        bytes?.fill(0); bytes = content.copyOf(); plan = null; decisions = emptyMap(); result = null
    }
    fun selectInput(uri: Uri?) {
        val selectedGeneration = pendingInput
        pendingInput = null
        if (!active || selectedGeneration != generation || uri == null || busy) return
        val ticket = generation; busy = true; error = null
        job = scope.launch {
            try {
                val input = withContext(Dispatchers.IO) {
                    require(uri.scheme == "content" && uri.authority in setOf(
                        "com.android.externalstorage.documents", "com.android.providers.downloads.documents"))
                    requireNotNull(context.contentResolver.openInputStream(uri)).use { stream ->
                        val output = java.io.ByteArrayOutputStream(); val buffer = ByteArray(8192)
                        try {
                            while (true) {
                                ensureActive(); val count = stream.read(buffer); if (count < 0) break
                                require(output.size().toLong() + count <= CsvImport.MAX_BYTES)
                                output.write(buffer, 0, count)
                            }
                            output.toByteArray()
                        } finally { buffer.fill(0) }
                    }
                }
                if (ticket == generation && active) { bytes?.fill(0); bytes = input; plan = null; decisions = emptyMap() }
                else input.fill(0)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { if (ticket == generation) failure() }
            finally { if (ticket == generation) busy = false }
        }
    }
    fun preview(data: LedgerData) {
        val content = bytes?.copyOf() ?: return
        if (busy) { content.fill(0); return }
        val ticket = generation; val p = profile; val a = account; val from = start; val until = end
        busy = true; error = null
        job = scope.launch {
            try {
                val value = withContext(Dispatchers.Default) {
                    val context = coroutineContext
                    CsvImport.preview(content, p, data, a, from, until) { context.ensureActive() }
                }
                if (ticket == generation && active) { plan = value; decisions = emptyMap(); result = null }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { if (ticket == generation) { plan = null; failure() } }
            finally { content.fill(0); if (ticket == generation) busy = false }
        }
    }
}
