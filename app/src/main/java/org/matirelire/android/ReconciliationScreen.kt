package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import kotlinx.coroutines.*

@Composable
internal fun ReconciliationDialog(model: DemoViewModel, names: List<String>) {
    val draft = model.reconciliation ?: return
    val locale = LocalConfiguration.current.locales[0]
    val difference = model.reconciliationDifference(locale)
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    var busy by remember(draft) { mutableStateOf(false) }
    var result by remember(draft) { mutableStateOf<ReconciliationResult?>(null) }
    var approval by remember { mutableStateOf<ReconciliationDraft?>(null) }
    var failed by remember(draft) { mutableStateOf(false) }
    DisposableEffect(draft) { onDispose { job?.cancel() } }
    Dialog(onDismissRequest = model::cancelReconciliation,
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn,
            usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp),
            shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("reconcile-scroll"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        InformationHeader(R.string.reconcile_advanced_title, listOf(R.string.reconcile_advanced_help))
                        Text(stringResource(R.string.reconcile_title, names[draft.account]))
                        PinnedLabelField(draft.target, model::reconciliationTarget, stringResource(R.string.reconcile_target),
                            Modifier.fillMaxWidth().testTag("reconcile-target"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), maxLength = 30)
                        PinnedLabelField(draft.statement, { value -> model.updateReconciliation { it.copy(statement = value.trim()) } },
                            stringResource(R.string.reconcile_statement), Modifier.fillMaxWidth().testTag("reconcile-statement"), maxLength = 40)
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.weight(1f)) { SearchDateField(R.string.advanced_from, draft.criteria.from, "reconcile-from") { value ->
                                model.updateReconciliation { it.copy(criteria = it.criteria.copy(from = value)) } } }
                            Box(Modifier.weight(1f)) { SearchDateField(R.string.advanced_until, draft.criteria.through, "reconcile-through") { value ->
                                model.updateReconciliation { it.copy(criteria = it.criteria.copy(through = value)) } } }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PinnedLabelField(draft.criteria.minimum, { value -> model.updateReconciliation { it.copy(criteria = it.criteria.copy(minimum = value)) } },
                                stringResource(R.string.reconcile_minimum), Modifier.weight(1f).testTag("reconcile-minimum"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), maxLength = 3)
                            PinnedLabelField(draft.criteria.maximum, { value -> model.updateReconciliation { it.copy(criteria = it.criteria.copy(maximum = value)) } },
                                stringResource(R.string.reconcile_maximum), Modifier.weight(1f).testTag("reconcile-maximum"),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), maxLength = 3)
                        }
                        TextButton(onClick = { model.updateReconciliation { it.copy(criteria = ReconciliationCriteria()) } },
                            modifier = Modifier.testTag("reconcile-reset")) { Text(stringResource(R.string.search_clear)) }
                        AppButton(onClick = {
                            busy = true
                            job = scope.launch {
                                val found = withContext(Dispatchers.Default) {
                                    val context = currentCoroutineContext()
                                    ReconciliationSearch.find(draft.original, draft.selected, requireNotNull(difference), draft.criteria) { context.ensureActive() }
                                }
                                if (model.reconciliation == draft) { result = found; busy = false }
                            }
                        }, enabled = !busy && difference != null && draft.criteria.valid(),
                            modifier = Modifier.testTag("reconcile-find")) { Text(stringResource(R.string.reconcile_find)) }
                        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                        result?.let { found ->
                            Text(stringResource(if (found.tooMany) R.string.reconcile_too_many else if (found.limited)
                                R.string.reconcile_limited else if (found.choices.isEmpty()) R.string.reconcile_no_match else R.string.reconcile_proposals))
                            found.choices.forEachIndexed { index, ids ->
                                AppOutlinedButton(onClick = { model.updateReconciliation { it.copy(selected = it.selected + ids) } },
                                    modifier = Modifier.fillMaxWidth().testTag("reconcile-choice-$index")) {
                                    Column { draft.original.filter { it.id in ids }.forEach { row ->
                                        Text(row.description + " · " + money(row.amount, model.currencyCode(draft.account)))
                                    } }
                                }
                            }
                        }
                    }
                    item {
                        Text(stringResource(R.string.reconcile_selected, money(requireNotNull(model.reconciliationBalance()), model.currencyCode(draft.account))))
                        Text(if (difference == null) stringResource(R.string.reconcile_invalid) else
                            stringResource(R.string.reconcile_difference, money(difference, model.currencyCode(draft.account))),
                            color = if (difference?.signum() == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        if (failed) Text(stringResource(R.string.reconcile_conflict), color = MaterialTheme.colorScheme.error)
                    }
                    items(draft.original, key = { it.id }) { row ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("reconcile-row-${row.id}")
                            .toggleable(row.id in draft.selected, role = Role.Checkbox, onValueChange = { model.reconciliationToggle(row.id) })
                            .padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(row.id in draft.selected, onCheckedChange = null)
                            Column(Modifier.weight(1f)) {
                                Text(row.description)
                                Text(OperationDates.display(row.date, locale), style = MaterialTheme.typography.bodySmall)
                                if (row.bank.statementNumber.isNotEmpty()) Text(row.bank.statementNumber, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(money(row.amount, model.currencyCode(row.account)))
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = model::cancelReconciliation, modifier = Modifier.testTag("reconcile-cancel")) { Text(stringResource(R.string.cancel)) }
                    AppButton(onClick = { approval = draft }, enabled = difference?.signum() == 0,
                        modifier = Modifier.testTag("reconcile-review")) { Text(stringResource(R.string.reconcile_confirm)) }
                }
            }
        }
        approval?.let { captured ->
            AlertDialog(onDismissRequest = { approval = null },
                title = { Text(stringResource(R.string.reconcile_review)) },
                text = { Text(stringResource(R.string.reconcile_review_detail,
                    captured.original.count { !it.cleared && it.id in captured.selected },
                    captured.original.count { it.cleared && it.id !in captured.selected },
                    captured.statement.ifEmpty { "—" })) },
                confirmButton = { TextButton(onClick = {
                    approval = null
                    if (model.reconciliation != captured || !model.confirmReconciliation(locale)) failed = true
                }, modifier = Modifier.testTag("reconcile-commit")) { Text(stringResource(R.string.batch_confirm)) } },
                dismissButton = { TextButton(onClick = { approval = null }) { Text(stringResource(R.string.cancel)) } },
                properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
        }
    }
}
