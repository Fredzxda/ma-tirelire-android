package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy

@Composable
internal fun BatchCommands(model: DemoViewModel, visible: List<DemoTransaction>, navigate: (Boolean) -> Unit) {
    val ids = visible.mapTo(hashSetOf()) { it.id }
    val marked = visible.count { it.marked }
    FilterChip(model.markingMode, { model.markingMode = !model.markingMode; if (!model.markingMode) model.markedOnly = false },
        label = { Text(stringResource(R.string.batch_mark_mode)) }, modifier = Modifier.testTag("batch-mode"))
    if (model.markingMode) {
        TextButton(onClick = { model.markOperations(ids) }, modifier = Modifier.testTag("batch-select-all")) { Text(stringResource(R.string.batch_select_all)) }
        TextButton(onClick = { model.markOperations(ids, invert = true) }, modifier = Modifier.testTag("batch-invert")) { Text(stringResource(R.string.batch_invert)) }
        TextButton(onClick = { model.markOperations(ids, marked = false) }) { Text(stringResource(R.string.batch_unmark)) }
        FilterChip(model.markedOnly, { model.markedOnly = !model.markedOnly }, label = { Text(stringResource(R.string.batch_only)) })
    }
    if (marked > 0) {
        Text(stringResource(R.string.batch_count, marked))
        TextButton(onClick = { navigate(false) }) { Text(stringResource(R.string.batch_previous)) }
        TextButton(onClick = { navigate(true) }) { Text(stringResource(R.string.batch_next)) }
        AppOutlinedButton(onClick = { model.batchPlan = model.previewBatch(BatchAction.CLEAR, ids) },
            enabled = model.previewBatch(BatchAction.CLEAR, ids) != null,
            modifier = Modifier.testTag("batch-clear")) { Text(stringResource(R.string.batch_clear)) }
        AppOutlinedButton(onClick = { model.batchPlan = model.previewBatch(BatchAction.DELETE, ids) },
            enabled = model.previewBatch(BatchAction.DELETE, ids) != null,
            modifier = Modifier.testTag("batch-delete")) { Text(stringResource(R.string.batch_delete)) }
    }
}

@Composable
internal fun BatchConfirmation(model: DemoViewModel) {
    val plan = model.batchPlan ?: return
    var stale by remember(plan) { mutableStateOf(false) }
    AlertDialog(onDismissRequest = { model.batchPlan = null },
        title = { Text(stringResource(if (plan.action == BatchAction.DELETE) R.string.batch_delete else R.string.batch_clear)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.batch_confirmation, plan.rows.size))
                plan.rows.take(20).forEach {
                    Text(model.accountNames.getOrNull(it.account).orEmpty() + " · " + it.description + " · " + money(it.amount, model.currencyCode(it.account)))
                }
                if (stale) Text(stringResource(R.string.batch_stale), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = {
            if (model.applyBatch(plan)) model.batchPlan = null else stale = true
        }, enabled = !stale, modifier = Modifier.testTag("batch-confirm")) { Text(stringResource(R.string.batch_confirm)) } },
        dismissButton = { TextButton(onClick = { model.batchPlan = null }, modifier = Modifier.testTag("batch-cancel")) { Text(stringResource(R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
}
