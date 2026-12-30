package org.matirelire.android

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.*

private data class BookForm(val account: Int, val name: String = "", val first: String = "", val last: String = "", val failed: Boolean = false)

@Composable
internal fun ChequebookSettings(model: DemoViewModel) {
    var open by referenceMemory(model,"chequebooks-open") { false }
    AppOutlinedButton(onClick = { open = true }, modifier = Modifier.testTag("chequebooks-settings")) { Text(stringResource(R.string.books_title)) }
    if(open) ChequebookDialog(model) { open = false }
}
@Composable
internal fun ChequebookDialog(model: DemoViewModel, close: () -> Unit) {
    var form by referenceMemory(model,"chequebooks-form") { BookForm(model.activeAccountIndices().firstOrNull() ?: 0) }
    var info by remember { mutableStateOf(false) }
    if(info) AlertDialog(onDismissRequest={info=false},title={Text(stringResource(R.string.books_title))},
        text={Column(Modifier.verticalScroll(rememberScrollState())) { Text(stringResource(R.string.books_information)) }},
        confirmButton={TextButton(onClick={info=false}) { Text(stringResource(android.R.string.ok)) }},
        properties=DialogProperties(securePolicy=SecureFlagPolicy.SecureOn))
    Dialog(onDismissRequest=close,properties=DialogProperties(usePlatformDefaultWidth=false,securePolicy=SecureFlagPolicy.SecureOn)) {
        // The native dialog already resizes for IME. Do not subtract its height a second time.
        Surface(Modifier.fillMaxWidth().fillMaxHeight(0.94f).padding(4.dp),shape=MaterialTheme.shapes.large) {
            Box(Modifier.padding(8.dp)) {
                // IME resizing must not move focused fields between different compositions.
                val compact = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                if(compact) Row(Modifier.fillMaxSize(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.width(128.dp).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        Text(stringResource(R.string.books_title),style=MaterialTheme.typography.titleMedium)
                        IconButton(onClick={info=true}) { Text("ⓘ") }
                        TextButton(onClick=close,modifier=Modifier.testTag("books-close")) { Text(stringResource(R.string.refs_close)) }
                    }
                    BookFormContent(model,form,{form=it},Modifier.weight(1f).fillMaxHeight())
                } else Column(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Row {
                        Text(stringResource(R.string.books_title),Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                        IconButton(onClick={info=true}) { Text("ⓘ") }
                        TextButton(onClick=close,modifier=Modifier.testTag("books-close")) { Text(stringResource(R.string.refs_close)) }
                    }
                    BookFormContent(model,form,{form=it},Modifier.weight(1f))
                }
            }
        }
    }
}
@Composable
private fun BookFormContent(model: DemoViewModel, form: BookForm, change: (BookForm)->Unit, modifier: Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).testTag("books-body"),verticalArrangement=Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            model.accountNames.forEachIndexed { index,name -> if(!model.isArchived(index)) FilterChip(selected=form.account==index,
                onClick={change(form.copy(account=index,failed=false))},label={Text(name)}) }
        }
        model.chequebooks.filter { it.account==form.account }.forEach { book ->
            Card(Modifier.fillMaxWidth().testTag("book-${book.id}")) { Column(Modifier.padding(12.dp)) {
                Text(book.name,style=MaterialTheme.typography.titleMedium)
                Text("${book.first} – ${book.last}")
                val next=Chequebooks.nextNumber(book,model.transactions+model.deferredForecasts)
                Text(if(next==null) stringResource(R.string.books_exhausted) else stringResource(R.string.books_next,next))
                if(book.active) Text(stringResource(R.string.books_active))
                else TextButton(onClick={model.activateChequebook(book.id)},modifier=Modifier.testTag("book-activate-${book.id}")) { Text(stringResource(R.string.books_use)) }
            } }
        }
        HorizontalDivider()
        PinnedLabelField(form.name,{change(form.copy(name=it,failed=false))},stringResource(R.string.books_name),Modifier.fillMaxWidth().testTag("books-name"),maxLength=60)
        PinnedLabelField(form.first,{change(form.copy(first=it,failed=false))},stringResource(R.string.books_first),Modifier.fillMaxWidth().testTag("books-first"),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),maxLength=12)
        PinnedLabelField(form.last,{change(form.copy(last=it,failed=false))},stringResource(R.string.books_last),Modifier.fillMaxWidth().testTag("books-last"),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),maxLength=12)
        if(form.failed) Text(stringResource(R.string.books_invalid),color=MaterialTheme.colorScheme.error)
        val chequePaymentName = stringResource(R.string.books_payment_name)
        AppButton(onClick={change(if(model.addChequebook(form.account,form.name,form.first,form.last,chequePaymentName)) BookForm(form.account) else form.copy(failed=true))},modifier=Modifier.testTag("books-add")) {
            Text(stringResource(R.string.books_add))
        }
    }
}

@Composable
internal fun EntryChequebook(model: DemoViewModel, draft: EntryDraft) {
    if(draft.income || draft.transferTarget!=null) return
    val books=model.chequebooks.filter { it.account==draft.account }
    if(books.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    val chosen=books.firstOrNull { it.id==draft.bank.chequebookId }
    Box {
        EntryCompactSelector(stringResource(R.string.books_book),chosen?.name ?: stringResource(R.string.books_manual),{expanded=true},Modifier.fillMaxWidth().testTag("entry-chequebook"))
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}) {
            DropdownMenuItem(text={Text(stringResource(R.string.books_manual))},onClick={model.chooseChequebook(null);expanded=false})
            books.forEach { book -> DropdownMenuItem(text={Text(book.name)},modifier=Modifier.testTag("entry-book-${book.id}"),
                onClick={model.chooseChequebook(book.id);expanded=false}) }
        }
    }
    if(chosen!=null && Chequebooks.nextNumber(chosen,model.transactions+model.deferredForecasts)==null && draft.editingId==null)
        Text(stringResource(R.string.books_exhausted),color=MaterialTheme.colorScheme.error)
}

@Composable
internal fun ChequebookPage(model: DemoViewModel) {
    var form by referenceMemory(model, "chequebooks-form") { BookForm(model.activeAccountIndices().firstOrNull() ?: 0) }
    BookFormContent(model, form, { form = it }, Modifier.fillMaxSize().imePadding().padding(16.dp))
}
