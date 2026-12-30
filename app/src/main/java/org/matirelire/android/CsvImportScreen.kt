package org.matirelire.android

import android.app.DatePickerDialog
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import java.time.LocalDate

@Composable
internal fun CsvImportFileHost(vault: VaultController) {
    val c = vault.imports
    val input = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument(), c::selectInput)
    if (!vault.unlocked || vault.concealed) return
    if (c.active) CsvImportDialog(c, vault.importData(), vault::backupNow, vault::commitCsvImport,
        onChoose = { if (c.prepareInput()) input.launch(arrayOf("text/*", "application/octet-stream")) })
}

@Composable
internal fun CsvImportDialog(c: CsvImportCoordinator, data: LedgerData, onBackup: () -> Unit,
    onCommit: (CsvImportPlan, Map<Int, CsvImportDecision>) -> Unit, onChoose: () -> Unit = {}) {
    var information by remember { mutableStateOf(false) }
    var review by remember(c.plan) { mutableStateOf(false) }
    val previewPeriod = remember(c.plan) { c.start to c.end }
    Dialog(onDismissRequest = c::clear, properties = DialogProperties(usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false, securePolicy = SecureFlagPolicy.SecureOn)) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()) {
            Column {
                AppScreenHeader(stringResource(R.string.import_title), onBack = c::clear, onInfo = { information = true })
                LazyColumn(Modifier.fillMaxSize().testTag("import-scroll"), contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        AppOutlinedButton(onClick = onChoose, enabled = !c.busy, modifier = Modifier.testTag("import-file")) {
                            Text(stringResource(R.string.import_file))
                        }
                    }
                    item {
                        ImportChoice(stringResource(R.string.import_account), c.account,
                            data.openings.indices.filter { it !in data.archivedAccounts },
                            { data.accountNames.getOrNull(it) ?: (it + 1).toString() }, "import-account") { c.account = it }
                        PinnedLabelField(c.profile.name, { c.profile = c.profile.copy(name = it) },
                            stringResource(R.string.import_profile), Modifier.fillMaxWidth().testTag("import-profile"), maxLength = 60)
                        data.csvImportState.profiles.forEach { profile ->
                            AppOutlinedButton(onClick = { c.profile = profile }) { Text(profile.name) }
                        }
                    }
                    item {
                        ImportChoice(stringResource(R.string.import_separator), c.profile.separator, listOf(";", ",", "\t"),
                            { if (it == "\t") "TAB" else it }, "import-separator") { c.profile = c.profile.copy(separator = it) }
                        ImportChoice(stringResource(R.string.import_encoding), c.profile.encoding,
                            listOf("UTF-8", "windows-1252", "ISO-8859-1"), { it }, "import-encoding") { c.profile = c.profile.copy(encoding = it) }
                        ImportChoice(stringResource(R.string.import_decimal), c.profile.decimal, listOf(",", "."), { it },
                            "import-decimal") { c.profile = c.profile.copy(decimal = it) }
                        ImportChoice(stringResource(R.string.import_date_format), c.profile.datePattern,
                            listOf("dd/MM/uuuu", "MM/dd/uuuu", "uuuu-MM-dd", "dd.MM.uuuu"), { it },
                            "import-date-format") { c.profile = c.profile.copy(datePattern = it) }
                        Row { Checkbox(c.profile.header, { c.profile = c.profile.copy(header = it) }); Text(stringResource(R.string.import_header)) }
                        AppSegments(listOf(true, false), c.profile.amount >= 0,
                            { stringResource(if (it) R.string.import_signed else R.string.import_split) }, "import-amount-mode") {
                            c.profile = if (it) c.profile.copy(amount = 2, debit = -1, credit = -1)
                                else c.profile.copy(amount = -1, debit = 2, credit = 3)
                        }
                    }
                    item {
                        ImportColumn(R.string.import_date, c.profile.date, false) { c.profile = c.profile.copy(date = it) }
                        ImportColumn(R.string.import_description, c.profile.description, false) { c.profile = c.profile.copy(description = it) }
                        if (c.profile.amount >= 0) ImportColumn(R.string.import_amount, c.profile.amount, false) { c.profile = c.profile.copy(amount = it) }
                        else {
                            ImportColumn(R.string.import_debit, c.profile.debit, false) { c.profile = c.profile.copy(debit = it) }
                            ImportColumn(R.string.import_credit, c.profile.credit, false) { c.profile = c.profile.copy(credit = it) }
                        }
                        ImportColumn(R.string.import_value_date, c.profile.valueDate, true) { c.profile = c.profile.copy(valueDate = it) }
                        ImportColumn(R.string.import_reference, c.profile.reference, true) { c.profile = c.profile.copy(reference = it) }
                    }
                    item {
                        ImportDate(stringResource(R.string.import_from), c.start, "import-from") { c.start = requireNotNull(it) }
                        ImportDate(stringResource(R.string.import_until), c.end, "import-until") { c.end = it }
                        if (c.end != null) TextButton(onClick = { c.end = null }) { Text(stringResource(R.string.import_none)) }
                        AppButton(onClick = { c.preview(data) }, enabled = c.bytes != null && !c.busy,
                            modifier = Modifier.testTag("import-preview")) { Text(stringResource(R.string.import_preview)) }
                        c.error?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("import-error")) }
                        if (c.busy) CircularProgressIndicator()
                    }
                    c.result?.let { result -> item {
                        Text(stringResource(R.string.import_success), Modifier.testTag("import-success"))
                        Text(stringResource(R.string.import_summary, result.added, result.associated,
                            result.ignored, result.rejected, result.outside))
                    } }
                    c.plan?.let { plan ->
                        items(plan.lines, key = { it.index }) { line ->
                            Column(Modifier.fillMaxWidth().testTag("import-line-${line.index}")) {
                                Text("${line.index + 1} · ${line.date ?: ""} · ${line.description} · ${line.amount ?: ""}")
                                if (line.reference.isNotEmpty()) Text(line.reference)
                                when {
                                    line.error -> Text(stringResource(R.string.import_error))
                                    line.outside -> Text(stringResource(R.string.import_outside))
                                    line.already -> Text(stringResource(R.string.import_already))
                                    else -> {
                                        if (c.decisions[line.index] == null) Text(stringResource(R.string.import_choose_action))
                                        AppSegments(listOf<CsvImportAction?>(CsvImportAction.ADD, CsvImportAction.IGNORE),
                                            c.decisions[line.index]?.action,
                                            { stringResource(if (it == CsvImportAction.ADD) R.string.import_add else R.string.import_ignore) },
                                            "import-decision-${line.index}") { action ->
                                            action?.let { c.mark(line.index, CsvImportDecision(it)) }
                                        }
                                        c.decisions[line.index]?.takeIf { it.action == CsvImportAction.ADD }?.let { decision ->
                                            val income = requireNotNull(line.amount).signum() > 0
                                            ImportChoice(stringResource(R.string.category), decision.category,
                                                CsvImport.choices(plan.before, plan.account, income, true), { it },
                                                "import-category-${line.index}") {
                                                c.mark(line.index, decision.copy(category = it))
                                            }
                                            ImportChoice(stringResource(R.string.payment), decision.payment,
                                                CsvImport.choices(plan.before, plan.account, income, false), { it },
                                                "import-payment-${line.index}") {
                                                c.mark(line.index, decision.copy(payment = it))
                                            }
                                        }
                                        if (line.candidateCount > 100) Text(stringResource(R.string.import_candidates_limited, line.candidateCount))
                                        line.candidates.forEach { candidate ->
                                            Text(stringResource(R.string.import_existing) + " · ${candidate.date} · ${candidate.description} · ${candidate.amount} · " +
                                                stringResource(if (candidate.cleared) R.string.marked else R.string.unmarked) + " · " +
                                                stringResource(if (candidate.seriesId == null) R.string.import_ordinary else if (candidate.amountConfirmed) R.string.import_confirmed else R.string.import_forecast))
                                            AppOutlinedButton(onClick = { c.mark(line.index, CsvImportDecision(CsvImportAction.ASSOCIATE, candidate.id)) },
                                                modifier = Modifier.testTag("import-associate-${line.index}-${candidate.id}")) {
                                                Text(stringResource(R.string.import_associate) + if (c.decisions[line.index]?.transactionId == candidate.id) " ✓" else "")
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider()
                            }
                        }
                        item {
                            Text(stringResource(R.string.import_repreview))
                            val valid = plan.lines.filter { !it.error && !it.outside && !it.already }
                            val selected = valid.map { c.decisions[it.index] }
                            Text(stringResource(R.string.import_summary, selected.count { it?.action == CsvImportAction.ADD },
                                selected.count { it?.action == CsvImportAction.ASSOCIATE },
                                selected.count { it?.action == CsvImportAction.IGNORE } + plan.lines.count { it.already },
                                plan.lines.count { it.error }, plan.lines.count { it.outside }), Modifier.testTag("import-summary"))
                            AppOutlinedButton(onClick = onBackup, modifier = Modifier.testTag("import-backup")) { Text(stringResource(R.string.import_backup)) }
                            AppButton(onClick = { review = true }, enabled = selected.all { it != null && (it.action != CsvImportAction.ADD || (it.category.isNotEmpty() && it.payment.isNotEmpty())) } && !c.busy && plan.profile == c.profile && plan.account == c.account && previewPeriod == (c.start to c.end),
                                modifier = Modifier.testTag("import-commit")) { Text(stringResource(R.string.import_commit)) }
                        }
                    }
                }
            }
        }
    }
    if (information) AlertDialog(onDismissRequest = { information = false },
        text = { Text(stringResource(R.string.import_information), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { information = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    if (review) AlertDialog(onDismissRequest = { review = false },
        title = { Text(stringResource(R.string.import_commit)) },
        text = { Text(stringResource(R.string.import_backup_required)) },
        confirmButton = { TextButton(onClick = { review = false; c.plan?.let { onCommit(it, c.decisions) } },
            modifier = Modifier.testTag("import-confirm")) { Text(stringResource(android.R.string.ok)) } },
        dismissButton = { TextButton(onClick = { review = false }) { Text(stringResource(android.R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
}

@Composable
private fun ImportColumn(label: Int, value: Int, optional: Boolean, change: (Int) -> Unit) {
    ImportChoice(stringResource(label), value, if (optional) (-1..99).toList() else (0..99).toList(),
        { if (it < 0) stringResource(R.string.import_none) else (it + 1).toString() }, "import-column-$label", change)
}
@Composable
private fun <T> ImportChoice(label: String, value: T, values: List<T>, text: @Composable (T) -> String, tag: String, change: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        EntryCompactSelector(label, text(value), { expanded = true }, Modifier.fillMaxWidth().testTag(tag))
        DropdownMenu(expanded, { expanded = false }) {
            values.forEach { choice -> DropdownMenuItem(text = { Text(text(choice)) }, onClick = { expanded = false; change(choice) }) }
        }
    }
}
@Composable
private fun ImportDate(label: String, value: LocalDate?, tag: String, change: (LocalDate?) -> Unit) {
    val context = LocalContext.current
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    EntryCompactSelector(label, value?.toString() ?: "—", {
        val selected = value ?: LocalDate.now()
        picker = DatePickerDialog(context, { _, y, m, d -> change(LocalDate.of(y, m + 1, d)) },
            selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
            show(); window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }, Modifier.fillMaxWidth().testTag(tag))
}
