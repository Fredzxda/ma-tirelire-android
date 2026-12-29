package org.matirelire.android

import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics

import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription

import androidx.compose.foundation.selection.toggleable

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.WindowManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.isActive
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import org.matirelire.android.domain.Money

class MainActivity : FragmentActivity() {
    private lateinit var vault: VaultController
    private var reminderTarget by mutableStateOf<String?>(null)
    private var reminderVisit by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureSystemBars()
        reminderTarget = restoreReminderTarget(ReminderDelivery.openTarget(intent),
            savedInstanceState?.getString("reminderIntent"), savedInstanceState?.getString("reminderTarget"), savedInstanceState != null)
        reminderVisit = savedInstanceState?.getInt("reminderVisit") ?: 0
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        vault = ViewModelProvider(this)[VaultController::class.java]
        vault.bindModel(ViewModelProvider(this)[DemoViewModel::class.java])
        setContent {
            AppTheme {
                SystemBarFrame {
                    VaultGate(vault, this@MainActivity) { DemoApp(vault, this@MainActivity, reminderTarget, reminderVisit) {
                        reminderTarget = null
                    } }
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        ReminderDelivery.openTarget(intent)?.let { reminderTarget = it; reminderVisit++ }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("reminderTarget", reminderTarget)
        outState.putString("reminderIntent", ReminderDelivery.openTarget(intent))
        outState.putInt("reminderVisit", reminderVisit)
        super.onSaveInstanceState(outState)
    }

    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        if (::vault.isInitialized) {
            if (isTopResumedActivity) vault.onForeground() else vault.onBackground()
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations && ::vault.isInitialized) vault.onBackground()
        super.onStop()
    }
}

internal data class DemoTransaction(
    val id: Long,
    val account: Int,
    val description: String,
    val amount: BigDecimal,
    val category: String,
    val payment: String,
    val date: String,
    val cleared: Boolean = false,
    val peerId: Long? = null,
    val seriesId: String? = null,
    val occurrence: Int? = null,
    val amountConfirmed: Boolean = true,
    val readyToConfirm: Boolean = false,
    val exchangeAmount: BigDecimal? = null,
    val originalCurrency: String? = null,
    val originalAmount: BigDecimal? = null,
    val fxRate: BigDecimal? = null,
    val splits: List<OperationSplit> = emptyList(),
    val bank: BankDetails = BankDetails(),
    val merchant: String = "",
    val marked: Boolean = false,
)

internal data class EntryDraft(
    val account: Int,
    val income: Boolean = false,
    val amount: String = "",
    val description: String = "",
    val category: String = "",
    val payment: String = "",
    val attempted: Boolean = false,
    val addingCategory: Boolean = false,
    val addingPayment: Boolean = false,
    val newCategory: String = "",
    val newPayment: String = "",
    val editingId: Long? = null,
    val transferTarget: Int? = null,
    val repeatFrequency: RepeatFrequency = RepeatFrequency.NONE,
    val repeatUntil: String = "",
    val repeatCount: String = "",
    val applyToSeries: Boolean = false,
    val date: String = "",
    val inputCurrency: String = "",
    val fxRate: String = "",
    val splits: List<SplitDraft> = emptyList(),
    val bank: BankDetails = BankDetails(),
    val merchant: String = "",
    val merchantEdited: Boolean = false,
)

internal data class ReconciliationDraft(val account: Int, val target: String = "", val selected: Set<Long>,
    val original: List<DemoTransaction>, val opening: BigDecimal,
    val criteria: ReconciliationCriteria = ReconciliationCriteria(), val statement: String = "")

internal data class AccountDraft(val index: Int?, val name: String = "", val opening: String = "0", val attempted: Boolean = false, val currency: String = "EUR")

/** Session state; snapshots are persisted only through the encrypted vault callback. */
class DemoViewModel : ViewModel() {
    internal var operationsMenu by mutableStateOf(OperationsMenu.NONE)
    internal var markingMode by mutableStateOf(false)
    internal var markedOnly by mutableStateOf(false)
    internal var batchPlan by mutableStateOf<BatchPlan?>(null)
    internal var accountPeriod by mutableStateOf(AccountPeriod())
    internal var searchQuery by mutableStateOf("")
    internal var clearingFilter by mutableStateOf(ClearingFilter.ANY)
    internal var advancedSearch by mutableStateOf(AdvancedSearch())
    internal var advancedSearchDraft by mutableStateOf<AdvancedSearchDraft?>(null)
    internal var forecastDraft by mutableStateOf<ForecastDraft?>(null)
    internal var statisticsDraft by mutableStateOf<StatisticsPreferences?>(null)
    internal var statisticsExpanded by mutableStateOf<Set<String>>(emptySet())
    internal var statisticsSelectedKey by mutableStateOf<String?>(null)
    internal var settingsSection by mutableStateOf<SettingsSection?>(null)
    internal var accountProjectionDate by mutableStateOf<String?>(null)
        private set
    internal fun setAccountProjectionDate(value: String?) {
        require(value == null || OperationDates.parse(value) != null)
        accountProjectionDate = value; onChange?.invoke()
    }
    internal var statisticsPreferences by mutableStateOf<StatisticsPreferences?>(null)
        private set
    internal fun openStatistics() {
        statisticsDraft = statisticsPreferences ?: StatisticsPreferences(
            accounts = activeAccountIndices().toSet().ifEmpty { openings.indices.toSet() },
            from = calendarToday.withDayOfMonth(1).toString(),
            until = calendarToday.withDayOfMonth(calendarToday.lengthOfMonth()).toString())
    }
    internal fun rewriteStatisticsReference(category: Boolean, old: String, next: String?) {
        fun rewrite(p: StatisticsPreferences) = if (category && p.category == old) p.copy(category = next.orEmpty())
            else if (!category && p.payment == old) p.copy(payment = next.orEmpty()) else p
        statisticsPreferences = statisticsPreferences?.let(::rewrite)
        statisticsDraft = statisticsDraft?.let(::rewrite)
        if (category) {
            fun key(value: String): String? = when (value) {
                "category:$old" -> next?.let { "category:$it" }
                "direct:$old" -> next?.let { "direct:$it" }
                else -> value
            }
            statisticsExpanded = statisticsExpanded.mapNotNull(::key).toSet()
            statisticsSelectedKey = statisticsSelectedKey?.let(::key)
        }
    }
    internal fun saveStatisticsPreferences(): Boolean {
        val value = statisticsDraft ?: return false
        if (runCatching { StatisticsPreferencesCodec.validate(value, openings.indices) }.isFailure) return false
        statisticsPreferences = value
        onChange?.invoke()
        return true
    }
    internal var operationsScrollPosition: (() -> Pair<Int, Int>)? = null
    internal var pendingOperationsScroll: Pair<Int, Int>? = null
    internal val transactions = mutableStateListOf<DemoTransaction>()
    internal val destination = mutableIntStateOf(0)
    internal val account = mutableIntStateOf(0)
    internal var openings by mutableStateOf(listOf(BigDecimal("500.00"), BigDecimal("3000.00")))
        private set
    internal var onChange: (() -> Unit)? = null
    internal val archivedAccounts = androidx.compose.runtime.mutableStateListOf<Int>()
    internal var pendingAccountAction by mutableStateOf<AccountAction?>(null)
    internal var valueDateSettings by mutableStateOf(ValueDateSettings())
    internal var alertSettings by mutableStateOf(AlertSettings())
        private set
    internal fun setAlertSettings(value: AlertSettings): Boolean {
        if (runCatching { value.validate(openings.indices, ::currencyCode) }.isFailure) return false
        alertSettings = value; onChange?.invoke(); return true
    }
    internal val entryTemplates = mutableStateListOf<EntryTemplate>()
    internal var templateUi by mutableStateOf(TemplateUi())
    internal fun setTemplateDraft(value: EntryDraft) { draft = value; onChange?.invoke() }
    internal val chequebooks = mutableStateListOf<Chequebook>()
    internal var chequeProblem by mutableStateOf(false)
        private set
    internal val accountCurrencies = mutableStateListOf<String>()
    internal val localRates = androidx.compose.runtime.mutableStateMapOf<String, String>()
    internal val accountNames = mutableStateListOf<String>()
    internal var accountDraft by mutableStateOf<AccountDraft?>(null)
        private set
    internal fun ensureAccountNames(defaults: List<String>) {
        if (accountNames.isEmpty()) { accountNames.addAll(defaults); onChange?.invoke() }
    }
    internal fun beginAccount(index: Int?, locale: Locale) {
        if (index != null && index !in openings.indices) return
        val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
        accountDraft = AccountDraft(index, index?.let { accountNames[it] }.orEmpty(),
            index?.let { openings[it].toPlainString().replace('.', separator) } ?: "0", currency = index?.let(::currencyCode) ?: "EUR")
    }
    internal fun updateAccountDraft(value: AccountDraft) { accountDraft = value.copy(attempted = false) }
    internal fun cancelAccount() { accountDraft = null }
    internal fun saveAccount(locale: Locale): Boolean {
        val current = accountDraft ?: return false
        if (current.index != null && isArchived(current.index) &&
            (current.currency != currencyCode(current.index) || Money.parseOpening(current.opening, locale, currencyDigits(current.index))?.compareTo(openings[current.index]) != 0)) return false
        val name = current.name.trim()
        val value = if (Fx.valid(current.currency)) Money.parseOpening(current.opening, locale, Fx.digits(current.currency)) else null
        if (name.isEmpty() || name.length > 60 || value == null ||
            (current.index != null && current.currency != currencyCode(current.index) &&
                (current.index in alertSettings.thresholds || entryTemplates.any { it.account == current.index || it.target == current.index } || (transactions + deferredForecasts).any { it.account == current.index } || rules.any { it.account == current.index || it.target == current.index } || openings[current.index].signum() != 0 || draft?.account == current.index || draft?.transferTarget == current.index)) ||
            accountNames.withIndex().any { it.index != current.index && it.value.equals(name, true) } ||
            (current.index == null && accountNames.size >= 50) ||
            (current.index != null && current.index !in openings.indices)) {
            accountDraft = current.copy(attempted = true); return false
        }
        if (current.index == null) {
            if (accountCurrencies.isNotEmpty() || current.currency != "EUR") {
                if (accountCurrencies.isEmpty()) accountCurrencies.addAll(openings.map { "EUR" })
                accountCurrencies.add(current.currency)
            }
            accountNames.add(name); openings = openings + value
        } else {
            if (accountCurrencies.isNotEmpty() || current.currency != "EUR") {
                if (accountCurrencies.isEmpty()) accountCurrencies.addAll(openings.map { "EUR" })
                accountCurrencies[current.index] = current.currency
            }
            accountNames[current.index] = name
            openings = openings.toMutableList().also { it[current.index] = value }
        }
        accountDraft = null
        onChange?.invoke()
        return true
    }
    internal var reconciliation by mutableStateOf<ReconciliationDraft?>(null)
        private set
    internal fun beginReconciliation(index: Int) {
        if (index !in openings.indices || isArchived(index)) return
        val rows = transactions.filter { it.account == index }
        reconciliation = ReconciliationDraft(index, selected = rows.filter { it.cleared }.map { it.id }.toSet(),
            original = rows, opening = openings[index])
    }
    internal fun reconciliationTarget(value: String) { reconciliation = reconciliation?.copy(target = value.take(30)) }
    internal fun updateReconciliation(update: (ReconciliationDraft) -> ReconciliationDraft) {
        reconciliation = reconciliation?.let(update)
    }
    internal fun reconciliationToggle(id: Long) {
        val current = reconciliation ?: return
        if (current.original.none { it.id == id }) return
        reconciliation = current.copy(selected = if (id in current.selected) current.selected - id else current.selected + id)
    }
    internal fun reconciliationBalance(): BigDecimal? = reconciliation?.let { d ->
        d.original.filter { it.id in d.selected }.fold(d.opening) { sum, row -> sum + row.amount }
    }
    internal fun reconciliationDifference(locale: Locale): BigDecimal? {
        val current = reconciliation ?: return null
        val target = Money.parseOpening(current.target, locale, currencyDigits(current.account)) ?: return null
        return target - requireNotNull(reconciliationBalance())
    }
    internal fun cancelReconciliation() { reconciliation = null }
    internal fun confirmReconciliation(locale: Locale): Boolean {
        val current = reconciliation ?: return false
        if (reconciliationDifference(locale)?.signum() != 0 || isArchived(current.account) ||
            !BankDetails(statementNumber = current.statement).valid() ||
            current.original.any { it.id in current.selected && !it.cleared && current.statement.isNotEmpty() &&
                it.bank.statementNumber.isNotEmpty() && it.bank.statementNumber != current.statement } ||
            transactions.filter { it.account == current.account } != current.original ||
            openings.getOrNull(current.account) != current.opening) return false
        // Confirm only the pointed occurrences, atomically with the bank flags.
        val next = transactions.map { row ->
            if (row.account == current.account) row.copy(cleared = row.id in current.selected,
                bank = if (row.id in current.selected && !row.cleared && current.statement.isNotEmpty())
                    row.bank.copy(statementNumber = current.statement) else row.bank) else row
        }
        val data = Pointing.confirmCleared(exportData().copy(transactions = next))
        reconciliation = null
        publishOperationState(data)
        return true
    }
    internal val referenceUiStates = mutableMapOf<String, Any>()
    internal val referenceOptions = androidx.compose.runtime.mutableStateMapOf<String, ReferenceOptions>()
    internal val categories = mutableStateListOf<String>()
    internal var transferPayment by mutableStateOf<String?>(null)
        private set
    internal fun renameTransferPayment(old: String, next: String) { if (transferPayment == old) transferPayment = next }
    internal fun isTransferPayment(value: String) = value == transferPayment
    internal fun ensureTransferPayment(defaultName: String) {
        if (transferPayment != null) return
        val designated = payments.firstOrNull { it.equals("Virement", true) || it.equals("Transfer", true) }
            ?: addPayment(defaultName) ?: return
        transferPayment = designated
        for (i in rules.indices) if (rules[i].target != null) rules[i] = rules[i].copy(payment = designated)
        val migrated = transactions.map { if (it.peerId != null) it.copy(payment = designated) else it }
        transactions.clear(); transactions.addAll(migrated)
        draft = draft?.let { if (it.transferTarget != null) it.copy(payment = designated, addingPayment = false, newPayment = "") else it }
        onChange?.invoke()
    }
    internal fun selectDraftPayment(value: String) {
        val current = draft ?: return
        val linked = transactions.firstOrNull { it.id == current.editingId }?.peerId != null
        if (linked && !isTransferPayment(value)) return
        updateDraft(current.copy(payment = value, transferTarget = if (isTransferPayment(value)) current.transferTarget else null))
    }
    /** All future income/expense and category reports must use this perimeter. */
    internal fun reportingTransactions() = transactions.filter {
        it.peerId == null && !RecurringState.isFutureUnconfirmed(it, calendarToday)
    }
    internal var dateMigrationVersion = 0
        private set
    internal var showCategoryIcons by mutableStateOf(true)
        private set
    internal fun setShowCategoryIcons(value: Boolean) {
        if (showCategoryIcons == value) return
        showCategoryIcons = value; onChange?.invoke()
    }
    internal var transactionOrder by mutableStateOf(TransactionOrder.ORIGINAL)
        private set
    internal fun setTransactionOrder(value: TransactionOrder) {
        if (transactionOrder == value) return
        transactionOrder = value; onChange?.invoke()
    }
    internal var anticipation by mutableStateOf(Anticipation.DUE)
        private set
    internal var calendarToday by mutableStateOf(java.time.LocalDate.now())
        private set
    internal val deferredForecasts = mutableStateListOf<DemoTransaction>()
    internal fun setAnticipation(value: Anticipation) {
        if (anticipation == value) return
        val next = AnticipationForecasts.adjust(exportData().copy(anticipation = value), calendarToday)
        SnapshotCodec.encode(next).fill(0)
        anticipation = value
        transactions.clear(); transactions.addAll(next.transactions)
        deferredForecasts.clear(); deferredForecasts.addAll(next.deferredForecasts)
        recurrenceEpoch++; onChange?.invoke()
    }
    internal val rules = mutableStateListOf<RecurringRule>()
    internal var recurrenceEpoch by mutableIntStateOf(0)
        private set
    internal var recurrenceBlocked by mutableStateOf(false)
        private set
    internal fun generateDue(today: java.time.LocalDate = java.time.LocalDate.now()): Boolean {
        calendarToday = today
        val result = Recurrences.generate(exportData(), today)
        recurrenceBlocked = result.blocked
        if (!result.changed) return false
        val checked = try { SnapshotCodec.encode(result.data) }
        catch (_: IllegalArgumentException) { recurrenceBlocked = true; return false }
        checked.fill(0)
        transactions.clear(); transactions.addAll(result.data.transactions)
        deferredForecasts.clear(); deferredForecasts.addAll(result.data.deferredForecasts)
        rules.clear(); rules.addAll(result.data.rules)
        recurrenceEpoch++
        onChange?.invoke()
        return true
    }
    internal fun notifySeriesScheduleChanged() { recurrenceEpoch++; onChange?.invoke() }
    internal fun setSeriesActive(id: String, active: Boolean) {
        val index = rules.indexOfFirst { it.id == id }
        if (index < 0) return
        if (active && (isArchived(rules[index].account) || rules[index].target?.let(::isArchived) == true)) return
        val next = rules[index].copy(active = active)
        if (active && next.nextDate() == null) return
        rules[index] = next; recurrenceEpoch++; onChange?.invoke()
    }
    internal val payments = mutableStateListOf<String>()
    internal var draft by mutableStateOf<EntryDraft?>(null)
        private set
    internal var limitReached by mutableStateOf(false)
        private set
    private var initialized = false

    internal fun initialize(samples: List<DemoTransaction>) {
        if (!initialized) {
            transactions.addAll(samples)
            samples.forEach { addCategory(it.category); addPayment(it.payment) }
            initialized = true
            onChange?.invoke()
        }
    }

    internal fun balance(account: Int, clearedOnly: Boolean = false): BigDecimal =
        transactions.filter { it.account == account && (!clearedOnly || it.cleared) }
            .fold(openings[account]) { total, tx -> total + tx.amount }

    internal fun toggleCleared(id: Long) {
        val index = transactions.indexOfFirst { it.id == id }
        if (index >= 0 && !isArchived(transactions[index].account)) {
            publishOperationState(Pointing.set(exportData(), setOf(id), !transactions[index].cleared))
        }
    }

    private fun addReference(items: MutableList<String>, text: String): String? {
        val name = text.trim().take(60)
        if (name.isBlank()) return null
        val existing = items.firstOrNull { it.equals(name, ignoreCase = true) }
        if (existing != null) return existing
        if (items.size >= 500) { limitReached = true; return null }
        items.add(name)
        if (initialized) onChange?.invoke()
        return name
    }

    internal fun addCategory(text: String): String? = addReference(categories, text)
    internal fun addPayment(text: String): String? = addReference(payments, text)
    internal fun reportReferenceLimit() { limitReached = true }

    internal fun beginEntry(today: java.time.LocalDate = java.time.LocalDate.now()) {
        if (draft == null) {
            chequeProblem = false
            if (isArchived(account.intValue)) return
            referenceUiStates.keys.removeAll { it.startsWith("entry-category") }
            val choices = referenceChoices(false, account.intValue, false)
            val payment = EntryPaymentDefaults.latest(transactions, choices, account.intValue, false)
            draft = Chequebooks.propose(EntryDraft(account = account.intValue, date = today.toString(),
                payment = payment), chequebooks, transactions + deferredForecasts)
            onChange?.invoke()
        }
    }

    internal fun editEntry(id: Long, locale: Locale) {
        if (draft != null) return
        val row = transactions.firstOrNull { it.id == id } ?: return
        if (!canEditTransaction(row)) return
        val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
        draft = EntryDraft(account = row.account, income = row.amount.signum() > 0,
            amount = (row.originalAmount ?: row.amount).abs().toPlainString().replace('.', separator),
            inputCurrency = row.originalCurrency.orEmpty(),
            fxRate = (row.fxRate ?: row.exchangeAmount?.let { Fx.quotient(it.abs(), row.amount.abs()) })?.stripTrailingZeros()?.toPlainString()?.replace('.', separator).orEmpty(),
            description = row.description, category = row.category, payment = row.payment, editingId = id, bank = row.bank, merchant = if (row.peerId == null) row.merchant else "",
            splits = row.splits.map { SplitDraft(it.category, it.description, it.amount.toPlainString().replace('.', separator)) },
            repeatFrequency = rules.firstOrNull { it.id == row.seriesId }?.frequency ?: RepeatFrequency.NONE,
            repeatUntil = rules.firstOrNull { it.id == row.seriesId }?.until.orEmpty(),
            repeatCount = rules.firstOrNull { it.id == row.seriesId }?.let { r -> r.count?.let { (it - r.next).coerceAtLeast(0).toString() } }.orEmpty(),
            transferTarget = row.peerId?.let { peer -> transactions.firstOrNull { it.id == peer }?.account }, date = if (OperationDates.parse(row.date) != null) row.date else "")
        onChange?.invoke()
    }

    internal fun deleteEntry(id: Long) {
        val row = transactions.firstOrNull { it.id == id } ?: return
        if (!canEditTransaction(row)) return
        val ids = setOfNotNull(row.id, row.peerId)
        if (transactions.removeAll { it.id in ids }) {
            if (draft?.editingId in ids) draft = null
            onChange?.invoke() // one encrypted snapshot deletes both sides
        }
    }

    internal fun changeDraftAccount(index: Int) {
        val current = draft ?: return
        if (isArchived(index)) return
        if (current.editingId != null && current.transferTarget != null) return
        val target = if (current.transferTarget == index) openings.indices.firstOrNull { it != index } else current.transferTarget
        updateDraft(current.copy(account = index, transferTarget = target))
    }

    internal fun updateDraft(next: EntryDraft) {
        val previous = draft ?: return
        chequeProblem = false
        var value = next.copy(attempted = false)
        if (previous.account != next.account || previous.transferTarget != next.transferTarget)
            value = value.copy(inputCurrency = "", fxRate = "")
        if (next.editingId == null && (previous.account != next.account || previous.income != next.income)) {
            val categoryChoices = referenceChoices(true, next.account, next.income)
            val paymentChoices = referenceChoices(false, next.account, next.income)
            val previousDefault = EntryPaymentDefaults.latest(transactions,
                referenceChoices(false, previous.account, previous.income), previous.account, previous.income)
            val followsDefault = next.payment == previous.payment &&
                (previous.payment.isBlank() || previous.payment == previousDefault)
            val nextPayment = if (followsDefault) EntryPaymentDefaults.latest(transactions, paymentChoices, next.account, next.income)
                else next.payment.takeIf { it in paymentChoices }.orEmpty()
            value = value.copy(category = next.category.takeIf { it in categoryChoices }.orEmpty(),
                payment = nextPayment)
            if (!isTransferPayment(value.payment)) value = value.copy(transferTarget = null)
        }
        if (value.bank.chequebookId != null && (previous.account != value.account || value.income || value.transferTarget != null || !isChequePayment(value.payment)))
            value = value.copy(bank = value.bank.copy(chequebookId = null, chequeNumber = if(previous.account != value.account) "" else value.bank.chequeNumber))
        if (value.bank.chequeNumber.isBlank() && (previous.payment != value.payment || previous.account != value.account || previous.income != value.income))
            value = Chequebooks.propose(value, chequebooks, transactions + deferredForecasts)
        if (value.transferTarget != null) value = value.copy(merchant = "", merchantEdited = false)
        draft = value; onChange?.invoke()
    }
    internal fun selectRepeatEnd(value: String?): Boolean {
        val current = draft ?: return false
        if (value != null) {
            val date = OperationDates.parse(value) ?: return false
            val start = OperationDates.parse(current.date) ?: return false
            if (date < start) return false
        }
        updateDraft(current.copy(repeatUntil = value.orEmpty(), repeatCount = if (value == null) current.repeatCount else ""))
        return true
    }
    internal fun cancelEntry() { templateUi = TemplateUi(); chequeProblem = false; draft = null; onChange?.invoke() }

    internal fun exportData() = LedgerData(transactions.toList(), categories.toList(), payments.toList(), openings.toList(), draft, accountNames.toList(), transferPayment, rules.toList(), anticipation, transactionOrder, dateMigrationVersion, referenceOptions.toMap(), accountCurrencies.toList(), localRates.toMap(), archivedAccounts.toSet(), deferredForecasts = deferredForecasts.toList(), showCategoryIcons = showCategoryIcons, chequebooks = chequebooks.toList(), valueDateSettings = valueDateSettings, entryTemplates = entryTemplates.toList(), alertSettings = alertSettings, statisticsPreferences = statisticsPreferences, accountProjectionDate = accountProjectionDate)

    /** Apply an already persisted cleanup without resetting the current navigation. */
    internal fun applyPartyCleanup(data: LedgerData) {
        transactions.clear(); transactions.addAll(data.transactions)
        deferredForecasts.clear(); deferredForecasts.addAll(data.deferredForecasts)
        rules.clear(); rules.addAll(data.rules)
        draft = data.draft
    }

    internal fun restoreData(input: LedgerData) {
        val data = Pointing.confirmCleared(input)
        markingMode = false; markedOnly = false; batchPlan = null
        pendingAccountAction = null
        referenceUiStates.clear()
        alertSettings = data.alertSettings
        statisticsPreferences = data.statisticsPreferences
        statisticsDraft = null
        statisticsExpanded = emptySet(); statisticsSelectedKey = null; settingsSection = null
        accountProjectionDate = data.accountProjectionDate
        templateUi = TemplateUi()
        entryTemplates.clear(); entryTemplates.addAll(data.entryTemplates)
        valueDateSettings = data.valueDateSettings
        chequebooks.clear(); chequebooks.addAll(data.chequebooks); chequeProblem = false
        transactions.clear(); transactions.addAll(data.transactions)
        deferredForecasts.clear(); deferredForecasts.addAll(data.deferredForecasts)
        archivedAccounts.clear(); archivedAccounts.addAll(data.archivedAccounts.sorted())
        accountCurrencies.clear(); accountCurrencies.addAll(data.accountCurrencies)
        localRates.clear(); localRates.putAll(data.localRates)
        referenceOptions.clear(); referenceOptions.putAll(data.referenceOptions)
        categories.clear(); categories.addAll(data.categories)
        payments.clear(); payments.addAll(data.payments)
        transferPayment = data.transferPayment
        dateMigrationVersion = data.dateMigrationVersion
        transactionOrder = data.transactionOrder
        showCategoryIcons = data.showCategoryIcons
        anticipation = data.anticipation; calendarToday = java.time.LocalDate.now()
        rules.clear(); rules.addAll(data.rules); recurrenceEpoch++; recurrenceBlocked = false
        openings = data.openings.toList()
        accountNames.clear(); accountNames.addAll(data.accountNames)
        reconciliation = null
        accountDraft = null
        draft = data.draft?.let {
            if (it.date.isEmpty() && it.editingId == null) it.copy(date = java.time.LocalDate.now().toString()) else it
        }
        initialized = true
        account.intValue = data.draft?.account ?: 0
    }

    internal fun clearSensitive() {
        markingMode = false; markedOnly = false; batchPlan = null
        operationsScrollPosition = null
        pendingOperationsScroll = null
        alertSettings = AlertSettings()
        statisticsPreferences = null; statisticsDraft = null
        statisticsExpanded = emptySet(); statisticsSelectedKey = null; settingsSection = null
        accountProjectionDate = null
        templateUi = TemplateUi(); entryTemplates.clear()
        valueDateSettings = ValueDateSettings()
        chequebooks.clear(); chequeProblem = false
        searchQuery = ""
        advancedSearch = AdvancedSearch(); advancedSearchDraft = null
        forecastDraft = null
        clearingFilter = ClearingFilter.ANY
        accountPeriod = AccountPeriod()
        operationsMenu = OperationsMenu.NONE
        transactionOrder = TransactionOrder.ORIGINAL
        showCategoryIcons = true
        dateMigrationVersion = 0
        onChange = null
        rules.clear(); recurrenceEpoch++; recurrenceBlocked = false
        anticipation = Anticipation.DUE; calendarToday = java.time.LocalDate.now()
        accountNames.clear(); accountDraft = null; reconciliation = null
        archivedAccounts.clear(); pendingAccountAction = null
        accountCurrencies.clear(); localRates.clear()
        referenceUiStates.clear()
        referenceOptions.clear()
        transactions.clear(); deferredForecasts.clear(); categories.clear(); payments.clear(); draft = null; transferPayment = null
        openings = listOf(BigDecimal("500.00"), BigDecimal("3000.00"))
        destination.intValue = 0; account.intValue = 0; initialized = false; limitReached = false
    }

    internal fun operationFieldsChanged(locale: Locale, includeBank: Boolean = true): Boolean {
        val current = draft ?: return false
        val row = transactions.firstOrNull { it.id == current.editingId } ?: return true
        val amount = nativeAmount(current, locale) ?: return true
        val signed = if (current.income) amount else amount.negate()
        val target = row.peerId?.let { id -> transactions.firstOrNull { it.id == id }?.account }
        return (includeBank && current.bank.normalized() != row.bank) || current.account != row.account || signed.compareTo(row.amount) != 0 ||
            current.inputCurrency.ifBlank { currencyCode(current.account) } != (row.originalCurrency ?: currencyCode(row.account)) ||
            (row.originalCurrency != null && row.fxRate?.let { oldRate -> entryRate(current, row.originalCurrency, currencyCode(current.account), locale)?.compareTo(oldRate) } != 0) ||
            (row.originalAmount != null && Money.parseAmount(current.amount, locale, Fx.digits(requireNotNull(row.originalCurrency)))?.compareTo(row.originalAmount.abs()) != 0) ||
            (row.exchangeAmount != null && targetAmount(current, locale)?.compareTo(row.exchangeAmount.abs()) != 0) ||
            current.description.trim() != row.description || (current.transferTarget == null && current.merchant.trim() != row.merchant) || current.category != row.category || current.payment != row.payment ||
            current.date.ifEmpty { row.date } != row.date || current.transferTarget != target || current.addingCategory || current.addingPayment ||
            Splits.parse(current.splits, amount, currencyCode(current.account), locale, categories) != row.splits
    }

    internal fun needsSeriesScope(locale: Locale): Boolean {
        val row = transactions.firstOrNull { it.id == draft?.editingId } ?: return false
        return row.seriesId != null && operationFieldsChanged(locale, includeBank = false)
    }

    internal fun seriesOnlyEdit(locale: Locale, includeBank: Boolean = true): Boolean {
        val current = draft ?: return false
        val row = transactions.firstOrNull { it.id == current.editingId } ?: return false
        val rule = rules.firstOrNull { it.id == row.seriesId } ?: return false
        val remaining = rule.count?.let { (it - rule.next).coerceAtLeast(0) }
        val countChanged = if (current.repeatCount.isBlank()) remaining != null else current.repeatCount.toIntOrNull() == null || current.repeatCount.toIntOrNull() != remaining
        return !operationFieldsChanged(locale, includeBank) && (current.repeatFrequency != rule.frequency || current.repeatUntil != rule.until.orEmpty() || countChanged)
    }

    private fun saveSeriesOnly(today: java.time.LocalDate): Boolean {
        val current = draft ?: return false
        val row = transactions.firstOrNull { it.id == current.editingId } ?: return false
        val index = rules.indexOfFirst { it.id == row.seriesId }
        if (index < 0) return false
        val revised = SeriesRevision.updateSettings(rules[index], current, row, transactions.toList(), today) ?: run {
            draft = current.copy(attempted = true); return false
        }
        val nextRules = rules.toMutableList().also { it[index] = archiveSafeRule(revised) }
        val checked = SnapshotCodec.encode(exportData().copy(rules = nextRules, draft = null)); checked.fill(0)
        rules.clear(); rules.addAll(nextRules)
        draft = null; recurrenceEpoch++; onChange?.invoke()
        return true
    }

    internal fun saveEntry(locale: Locale, date: String, scope: SeriesEditScope = SeriesEditScope.CURRENT,
        today: java.time.LocalDate = java.time.LocalDate.now()): Boolean {
        chequeProblem = false
        val initial = draft ?: return false
        val completed = completedDescriptionDraft(initial)
        val current = if (completed.payment != initial.payment) Chequebooks.propose(completed, chequebooks, transactions + deferredForecasts) else completed
        if (isArchived(current.account) || current.transferTarget?.let(::isArchived) == true) return false
        if (current == draft && seriesOnlyEdit(locale)) return saveSeriesOnly(today)
        val old = transactions.firstOrNull { it.id == current.editingId }
        val additional = if (current.editingId == null) (if (current.transferTarget == null) 1 else 2)
            else if (current.transferTarget != null && old?.peerId == null) 1 else 0
        if (transactions.size + deferredForecasts.size + additional > LedgerLimits.MAX_TRANSACTIONS) { limitReached = true; return false }
        val amount = nativeAmount(current, locale)
        val splitLines = amount?.let { Splits.parse(current.splits, it, currencyCode(current.account), locale, categories) }
        val storedCategory = if (!splitLines.isNullOrEmpty()) splitLines.first().category
            else if (current.transferTarget != null) current.category.takeIf { it in categories } ?: categories.firstOrNull().orEmpty()
            else current.category
        if (current.merchant.length > 100 || !current.bank.valid(draft = true) || !current.bank.normalized().valid() || amount == null || current.description.isBlank() || current.account !in openings.indices ||
            storedCategory !in categories || current.payment !in payments ||
            (old == null && ((current.splits.isEmpty() && current.transferTarget == null && storedCategory !in referenceChoices(true, current.account, current.income)) ||
                current.payment !in referenceChoices(false, current.account, current.income))) || current.addingCategory || current.addingPayment ||
            (current.date.isNotEmpty() && OperationDates.parse(current.date) == null)) {
            draft = current.copy(attempted = true)
            return false
        }
        if (splitLines == null || (current.transferTarget != null && splitLines.isNotEmpty())) {
            draft = current.copy(attempted = true); return false
        }
        val index = current.editingId?.let { id -> transactions.indexOfFirst { it.id == id } }
        // A missing target must never turn an edit into a new operation.
        if (index != null && index < 0) return false
        val previous = index?.let { transactions[it] }
        val preparing = previous?.let { RecurringState.of(it, calendarToday) == RecurringState.FORECAST } == true
        val peer = previous?.peerId?.let { peerId -> transactions.firstOrNull { it.id == peerId } }
        val target = current.transferTarget
        if (previous?.peerId != null && target == null) return false
        if (target != null && transferPayment != null && !isTransferPayment(current.payment)) return false
        if (target != null && (target !in openings.indices || target == current.account ||
                (previous?.peerId != null && (peer == null || previous.account != current.account || peer.account != target || current.income != (previous.amount.signum() > 0))))) {
            draft = current.copy(attempted = true); return false
        }
        val targetValue = if (target != null) targetAmount(current, locale) ?: run { draft = current.copy(attempted = true); return false } else null
        val different = target != null && currencyCode(target) != currencyCode(current.account)
        val inputCode = current.inputCurrency.ifBlank { currencyCode(current.account) }
        val foreignOriginal = target == null && inputCode != currencyCode(current.account)
        val original = if (foreignOriginal) Money.parseAmount(current.amount, locale, Fx.digits(inputCode)) else null
        val originalRate = if (foreignOriginal) entryRate(current, inputCode, currencyCode(current.account), locale) else null
        val nextId = ((transactions + deferredForecasts).maxOfOrNull { it.id } ?: 0) + 1
        if (previous == null && (nextId <= 0 || nextId >= Long.MAX_VALUE - 1)) return false
        if (previous != null && target != null && peer == null && (nextId <= 0 || nextId == Long.MAX_VALUE)) return false
        val rowId = previous?.id ?: nextId
        val peerId = if (target == null) null else peer?.id ?: (if (previous == null) nextId + 1 else nextId)
        val reservation = Chequebooks.reserve(chequebooks.toList(), transactions + deferredForecasts, current, previous) ?: run {
            chequeProblem = true; draft = current.copy(attempted = true); return false
        }
        var row = DemoTransaction(rowId,
            current.account, current.description.trim(), if (current.income) amount else amount.negate(),
            storedCategory, current.payment,
            current.date.ifEmpty { previous?.date ?: OperationDates.parse(date)?.toString() ?: return false },
            previous?.cleared ?: false, peerId, previous?.seriesId, previous?.occurrence, !preparing, preparing || previous?.readyToConfirm == true,
            exchangeAmount = if (different) (if (current.income) requireNotNull(targetValue).negate() else targetValue) else null,
            originalCurrency = if (foreignOriginal) inputCode else null,
            originalAmount = original?.let { if (current.income) it else it.negate() }, fxRate = originalRate, splits = splitLines, bank = reservation.bank, merchant = if (target == null) current.merchant.trim() else previous?.merchant.orEmpty(),
            marked = previous?.marked ?: false)
        val nextRules = rules.toMutableList()
        val oldRule = previous?.seriesId?.let { id -> nextRules.firstOrNull { it.id == id } }
        if (oldRule == null && current.repeatFrequency != RepeatFrequency.NONE) {
            val anchor = OperationDates.parse(row.date)
            val until = current.repeatUntil.takeIf { it.isNotBlank() }?.let(OperationDates::parse)
            val count = current.repeatCount.takeIf { it.isNotBlank() }?.toIntOrNull()
            if (anchor == null || (current.repeatUntil.isNotBlank() && (until == null || until < anchor)) ||
                (current.repeatCount.isNotBlank() && (count == null || count !in 1..10_000)) ||
                (current.repeatUntil.isNotBlank() && current.repeatCount.isNotBlank()) || nextRules.size >= 500) {
                draft = current.copy(attempted = true); return false
            }
            val id = java.util.UUID.randomUUID().toString()
            nextRules.add(RecurringRule(id, row.date, current.repeatFrequency, row.account, target, row.amount,
                row.description, row.category, row.payment, until = until?.toString(), count = count,
                targetAmount = row.exchangeAmount, originalCurrency = row.originalCurrency, originalAmount = row.originalAmount, fxRate = row.fxRate, splits = row.splits, merchant = row.merchant))
            row = row.copy(seriesId = id, occurrence = 0)
        } else if (oldRule != null) {
            var revised = oldRule
            if (scope == SeriesEditScope.SERIES) {
                revised = SeriesRevision.update(oldRule, current, row, transactions.toList(), today) ?: run {
                    draft = current.copy(attempted = true); return false
                }
            }
            if (scope == SeriesEditScope.CURRENT && seriesOnlyEdit(locale, includeBank = false)) {
                revised = SeriesRevision.updateSettings(revised, current, row, transactions.toList(), today) ?: run {
                    draft = current.copy(attempted = true); return false
                }
            }
            if (row.amountConfirmed) revised = revised.copy(confirmedThrough = maxOf(revised.confirmedThrough, requireNotNull(row.occurrence)))
            nextRules[nextRules.indexOf(oldRule)] = archiveSafeRule(revised)
        }
        val nextRows = transactions.toMutableList()
        if (index == null) nextRows.add(row) else nextRows[index] = row
        if (target != null) {
            val counterpart = row.copy(id = requireNotNull(peerId), account = target, amount = row.exchangeAmount ?: row.amount.negate(),
                exchangeAmount = if (different) row.amount else null, originalCurrency = null, originalAmount = null, fxRate = null,
                cleared = peer?.cleared ?: false, peerId = row.id,
                bank = (peer?.bank ?: BankDetails()).copy(time = row.bank.time))
            val peerIndex = peer?.let { old -> nextRows.indexOfFirst { it.id == old.id } }
            if (peerIndex == null) nextRows.add(counterpart) else nextRows[peerIndex] = counterpart
        }
        // Validate the complete pair before exposing it or invoking persistence.
        val checked = SnapshotCodec.encode(exportData().copy(transactions = nextRows, draft = null, rules = nextRules, chequebooks = reservation.books))
        checked.fill(0)
        chequebooks.clear(); chequebooks.addAll(reservation.books)
        transactions.clear(); transactions.addAll(nextRows)
        rules.clear(); rules.addAll(nextRules); recurrenceEpoch++
        account.intValue = current.account
        destination.intValue = 1
        draft = null
        onChange?.invoke()
        return true
    }
}

@Composable
internal fun money(amount: BigDecimal, currencyCode: String = "EUR"): String = NumberFormat.getCurrencyInstance(LocalConfiguration.current.locales[0]).apply {
    currency = Currency.getInstance(currencyCode)
    minimumFractionDigits = Fx.digits(currencyCode); maximumFractionDigits = Fx.digits(currencyCode)
}.format(amount)

@Composable
private fun DemoApp(vault: VaultController, activity: FragmentActivity, reminderTarget: String?, reminderVisit: Int, closeReminders: () -> Unit) {
    val model: DemoViewModel = viewModel()
    var reminderEditing by referenceMemory(model, "notification-editing-$reminderVisit-$reminderTarget") { false }
    val reminderPanel = reminderTarget != null && !(reminderEditing && (model.draft != null || model.accountDraft != null || model.reconciliation != null))
    val accountNames = model.accountNames
    val salary = stringResource(R.string.sample_salary)
    val groceries = stringResource(R.string.sample_groceries)
    val cafe = stringResource(R.string.sample_cafe)
    val deposit = stringResource(R.string.sample_savings)
    val foodCategory = stringResource(R.string.category_food)
    val salaryCategory = stringResource(R.string.category_salary)
    val leisureCategory = stringResource(R.string.category_leisure)
    val savingsCategory = stringResource(R.string.category_savings)
    val card = stringResource(R.string.payment_card)
    val transfer = stringResource(R.string.payment_transfer)
    val date = stringResource(R.string.sample_date)
    model.initialize(
        listOf(
            DemoTransaction(1, 0, salary, BigDecimal("2400.00"), salaryCategory, transfer, date, true),
            DemoTransaction(2, 0, groceries, BigDecimal("-46.80"), foodCategory, card, date, true),
            DemoTransaction(3, 0, cafe, BigDecimal("-3.50"), leisureCategory, card, date),
            DemoTransaction(4, 1, deposit, BigDecimal("250.00"), savingsCategory, transfer, date, true),
        )
    )
    model.ensureAccountNames(listOf(stringResource(R.string.current_account), stringResource(R.string.savings_account)))
    model.ensureTransferPayment(transfer)
    model.ensureChequebookPayment(stringResource(R.string.books_payment_name))
    LaunchedEffect(model.recurrenceEpoch) {
        while (kotlinx.coroutines.currentCoroutineContext().isActive) {
            if (!vault.busy && model.reconciliation == null && model.draft == null) model.generateDue()
            kotlinx.coroutines.delay(60_000)
        }
    }
    val transactions = model.transactions
    var destination by model.destination
    var accountsInformation by remember { mutableStateOf(false) }
    if (accountsInformation) AlertDialog(onDismissRequest = { accountsInformation = false },
        title = { Text(stringResource(R.string.accounts)) },
        text = { Text(stringResource(R.string.account_balances_information), Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { accountsInformation = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    var account by model.account
    val balances = accountNames.indices.map { model.balance(it) }
    val clearedBalances = accountNames.indices.map { model.balance(it, clearedOnly = true) }
    val labels = listOf(stringResource(R.string.accounts), stringResource(R.string.transactions), stringResource(R.string.visual_statistics_nav), stringResource(R.string.settings))
    fun navigate(index: Int) {
        model.operationsMenu = OperationsMenu.NONE
        if (index == 2 && model.statisticsDraft == null) model.openStatistics()
        destination = index
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 720.dp || LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (wide) {
                NavigationRail(containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.background(MaterialTheme.colorScheme.surface).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    Column(Modifier.width(112.dp).background(Color(0xFF142D36)).padding(horizontal = 8.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.brand), style = MaterialTheme.typography.labelLarge, color = Color.White)
                        TextButton(onClick = vault::openReleaseNotes) {
                            Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.labelSmall, color = Color(0xFFB9CEC8))
                        }
                    }
                    labels.forEachIndexed { index, label ->
                        AppNavigationItem(index, label, destination == index, { navigate(index) }, Modifier.width(112.dp))
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (!wide) NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                        labels.forEachIndexed { index, label ->
                            AppNavigationItem(index, label, destination == index, { navigate(index) }, Modifier.weight(1f))
                        }
                    }
                },
            ) { padding ->
                Column(Modifier.padding(padding).consumeWindowInsets(padding).fillMaxSize()) {
                    if (!wide && destination == 0) BrandHeader { accountsInformation = true }
                    when (destination) {
                        0 -> AccountsScreen(accountNames, balances, clearedBalances, model,
                            onConfigure = { model.beginAccount(it, activity.resources.configuration.locales[0]) },
                            onAdd = { model.beginAccount(null, activity.resources.configuration.locales[0]) },
                            onAccount = { selected -> account = selected; destination = 1 })
                        1 -> TransactionsScreen(accountNames, account, balances[account], clearedBalances[account], model.transactionOrder.arrange(transactions.filter { it.account == account }),
                            onAccount = { account = it }, onToggle = model::toggleCleared,
                            onReconcile = { model.beginReconciliation(account) },
                            onEdit = { model.editEntry(it, activity.resources.configuration.locales[0]) },
                            onNew = { model.beginEntry() },
                            onExport = { rows -> if (!vault.busy) vault.exports.open(ExportSource.Operations(model.exportData(), rows)) })
                        2 -> StatisticsScreen(model, onExport = { if (!vault.busy) vault.exports.open(it) })
                        else -> SettingsScreen(vault, activity)
                    }
                }
            }
        }
    }
    if (model.draft != null && !reminderPanel) EntryDialog(accountNames, model)
    if (model.accountDraft != null && !reminderPanel) AccountDialog(model)
    if (!reminderPanel) AccountActionConfirmation(model)
    if (model.reconciliation != null && !reminderPanel) ReconciliationDialog(model, accountNames)
    if (reminderPanel) {
        val links = remember(reminderTarget, vault.unlockGeneration, model.exportData()) { vault.reminderLinks(requireNotNull(reminderTarget)) }
        NotificationReminders(model, links, closeReminders) { reminderEditing = true }
    } else if (reminderTarget == null && vault.showReleaseNotes && vault.feedback == null) ReleaseNotesDialog(vault)
}

@Composable
private fun BrandHeader(onVersion: () -> Unit) {
    AppScreenHeader(stringResource(R.string.brand), onInfo = onVersion)
}

@Composable
internal fun AccountsScreen(names: List<String>, balances: List<BigDecimal>, clearedBalances: List<BigDecimal>, model: DemoViewModel, onConfigure: (Int) -> Unit, onAdd: () -> Unit, onAccount: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("accounts-list"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 90.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(R.string.accounts), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF206859)), modifier = Modifier.fillMaxWidth()) {
                BoxWithConstraints(Modifier.padding(16.dp)) {
                    val stacked = maxWidth < 300.dp || LocalDensity.current.fontScale > 1.3f
                    val totals: @Composable (Modifier) -> Unit = { modifier ->
                        Column(modifier) {
                            Text(stringResource(R.string.account_active_total), color = AppPalette.Sage,
                                style = MaterialTheme.typography.titleMedium)
                            Text(model.consolidated()?.let { money(it) } ?: stringResource(R.string.currency_missing_rates),
                                style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(stringResource(R.string.consolidated_cleared, model.consolidated(true)?.let { money(it) }
                                ?: stringResource(R.string.currency_missing_rates)), color = AppPalette.Sage,
                                modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                    if (stacked) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        totals(Modifier.fillMaxWidth())
                        AccountProjectionValue(model)
                    } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        totals(Modifier.weight(1f))
                        Box(Modifier.weight(1f)) { AccountProjectionValue(model) }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.your_accounts), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                FilledIconButton(onClick = onAdd, enabled = names.size < 50, shape = AppControlShape) { Icon(painterResource(R.drawable.ic_ui_plus), stringResource(R.string.account_add)) }
            }
        }
        item { Text(stringResource(R.string.account_swipe_hint), style = MaterialTheme.typography.bodySmall) }
        items(model.activeAccountIndices()) { index ->
            AccountSwipeActions(model, index) {
            Card(Modifier.fillMaxWidth().clickable { onAccount(index) }, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.background(AppPalette.Sage, RoundedCornerShape(6.dp)).padding(6.dp)) { AppAccountIcon() }
                    Column(Modifier.weight(1f)) {
                        Text(names[index], style = MaterialTheme.typography.titleMedium)
                        Text(model.currencyCode(index), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.total_short, money(balances[index], model.currencyCode(index))), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.cleared_short, money(clearedBalances[index], model.currencyCode(index))), style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onConfigure(index) }) {
                        Icon(painterResource(R.drawable.ic_edit_account), contentDescription = stringResource(R.string.account_configure, names[index]))
                    }
                }
            }
        }
        }
        if (model.archivedAccounts.isNotEmpty()) item {
            Text(stringResource(R.string.account_archived_section), style = MaterialTheme.typography.titleMedium)
        }
        items(model.archivedAccounts.sorted()) { index ->
            AccountSwipeActions(model, index) {
                Card(Modifier.fillMaxWidth().clickable { onAccount(index) }, border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(names[index], style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.account_archived_readonly), style = MaterialTheme.typography.bodySmall)
                            Text(money(balances[index], model.currencyCode(index)))
                            TextButton(onClick = { model.unarchiveAccount(index) }, modifier = Modifier.testTag("unarchive-account-$index")) {
                                Text(stringResource(R.string.account_unarchive_short))
                            }
                        }
                        IconButton(onClick = { onConfigure(index) }) {
                            Icon(painterResource(R.drawable.ic_edit_account), contentDescription = stringResource(R.string.account_configure, names[index]))
                        }
                    }
                }
            }
        }
        item { Text(stringResource(R.string.account_hint), color = MaterialTheme.colorScheme.secondary) }
    }
}

@Composable
internal fun SettingsScreen(vault: VaultController, activity: FragmentActivity) {
    val model: DemoViewModel = viewModel()
    var info by remember { mutableStateOf(false) }
    var references by remember { mutableStateOf(false) }
    var rules by remember { mutableStateOf(false) }
    if (references) ReferenceManagementDialog(model) { model.referenceUiStates.clear(); references = false }
    if (rules) RecurringRulesDialog(model) { rules = false }
    if (info) AlertDialog(onDismissRequest = { info = false },
        title = { Text(stringResource(R.string.settings)) },
        text = { Text(listOf(R.string.security_detail, R.string.privacy_detail, R.string.language_hint)
            .joinToString("\n\n") { activity.getString(it) }, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { info = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    val section = model.settingsSection
    if (section == null) {
        SettingsOverview(onSelect = { model.settingsSection = it }, onInfo = { info = true })
        return
    }
    androidx.activity.compose.BackHandler { model.settingsSection = null }
    Column(Modifier.fillMaxSize()) {
        AppScreenHeader(stringResource(section.titleRes), onBack = { model.settingsSection = null }, onInfo = { info = true })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
            .testTag("settings-page"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            when (section) {
                SettingsSection.REFERENCES -> {
                    AppOutlinedButton(onClick = { references = true }, enabled = !vault.busy) { Text(stringResource(R.string.refs_title)) }
                    CurrencySettings(model)
                    ChequebookSettings(model)
                }
                SettingsSection.PLANNING -> {
                    AppOutlinedButton(onClick = { rules = true }) { Text(stringResource(R.string.repeat_manage)) }
                    if (model.recurrenceBlocked) Text(stringResource(R.string.repeat_blocked), color = MaterialTheme.colorScheme.error)
                    AnticipationSettings(model, enabled = !vault.busy)
                    AlertsButton(model, vault)
                }
                SettingsSection.VALUE_DATES -> ValueDateSettingsButton(model)
                SettingsSection.DISPLAY -> {
                    Text(stringResource(R.string.order_title), style = MaterialTheme.typography.titleMedium)
                    TransactionOrder.entries.forEach { order ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = model.transactionOrder == order,
                            enabled = !vault.busy, role = androidx.compose.ui.semantics.Role.RadioButton,
                            onValueChange = { model.setTransactionOrder(order) }), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = model.transactionOrder == order, onClick = null, enabled = !vault.busy)
                            Text(stringResource(orderResource(order)))
                        }
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = model.showCategoryIcons,
                        onValueChange = model::setShowCategoryIcons), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(model.showCategoryIcons, null)
                        Text(stringResource(R.string.icons_show))
                    }
                }
                SettingsSection.SECURITY, SettingsSection.BACKUPS, SettingsSection.ABOUT -> {
                    VaultSettings(vault, activity, section)
                    if (section == SettingsSection.BACKUPS) AppOutlinedButton(
                        onClick = { vault.exports.open(ExportSource.EncryptedFile) }, enabled = !vault.busy,
                        modifier = Modifier.testTag("export-read")) { Text(stringResource(R.string.export_read)) }
                    if (section == SettingsSection.ABOUT) TextButton(onClick = vault::openReleaseNotes) {
                        Text(stringResource(R.string.version, BuildConfig.VERSION_NAME))
                    }
                }
                SettingsSection.MAINTENANCE -> {
                    InformationHeader(R.string.date_migration_title, listOf(R.string.date_migration_hint))
                    val unresolved = model.transactions.count { OperationDates.parse(it.date) == null && OperationDates.forOrdering(it.date) == null }
                    if (unresolved > 0) Text(stringResource(R.string.date_migration_unresolved, unresolved), color = MaterialTheme.colorScheme.error)
                    AppOutlinedButton(onClick = vault::migrateDates, enabled = !vault.busy) { Text(stringResource(R.string.date_migration_action)) }
                }
            }
        }
    }
}

@Composable
private fun PauseScreen(onResume: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = Color(0xFFF7F7F0)) {
        Column(Modifier.padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.pause_title), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.pause_detail))
            Spacer(Modifier.height(24.dp))
            AppButton(onClick = onResume) { Text(stringResource(R.string.resume)) }
        }
    }
}

@Composable
internal fun EntryDialog(names: List<String>, model: DemoViewModel) {
    val draft = model.draft ?: return
    val locale = LocalConfiguration.current.locales[0]
    var detach by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val toDelete = model.transactions.firstOrNull { it.id == draft.editingId }
    if (detach && toDelete != null) AlertDialog(onDismissRequest = { detach = false },
        title = { Text(stringResource(R.string.currency_detach)) },
        text = { Text(stringResource(R.string.currency_detach_warning)) },
        confirmButton = { TextButton(onClick = { detach = false; model.detachTransfer(toDelete.id) }) { Text(stringResource(R.string.currency_detach)) } },
        dismissButton = { TextButton(onClick = { detach = false }) { Text(stringResource(R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    Dialog(
        onDismissRequest = model::cancelEntry,
        properties = DialogProperties(
            securePolicy = SecureFlagPolicy.SecureOn,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Own the available window, including IME insets, instead of the narrow
        // platform alert width. Re-evaluated on rotation and window resizing.
        BoxWithConstraints(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val twoColumns = maxWidth >= 600.dp
            Surface(
                modifier = Modifier.widthIn(max = 1200.dp).fillMaxSize(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().background(AppPalette.Teal).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(if (draft.editingId == null) R.string.new_transaction else R.string.edit_transaction),
                            modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        EntryTemplateButton(model, tint = Color.White)
                        EntryHelp(draft, linked = toDelete?.peerId != null)
                        if (toDelete?.peerId != null) TextButton(onClick = { detach = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.White)) { Text(stringResource(R.string.currency_detach)) }
                        if (draft.editingId != null) IconButton(onClick = { confirmDelete = true }) {
                            Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.delete_action),
                                tint = Color.White)
                        }
                        if (twoColumns) EntryActions(model, draft, locale, onHeader = true)
                    }
                    HorizontalDivider()
                    // Account navigation stays narrow; the form owns the remaining width.
                    if (twoColumns) {
                        Row(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.width(144.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.accounts), style = MaterialTheme.typography.labelLarge)
                                EntryAccounts(names, model, draft)
                            }
                            VerticalDivider()
                            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                EntryDirection(model, draft)
                                EntryDate(model, draft)
                                EntryFinancialFields(model, draft)
                                EntryCategory(model, draft)
                                EntrySplits(model, draft)
                                EntryBankFields(model, draft)
                                EntryRepeat(model, draft)
                                if (model.limitReached) Text(stringResource(R.string.vault_data_limit), color = MaterialTheme.colorScheme.error)
                                if (draft.attempted && !model.chequeProblem) Text(stringResource(if (draft.repeatFrequency == RepeatFrequency.NONE) R.string.invalid_amount else R.string.repeat_invalid), color = MaterialTheme.colorScheme.error)
                            }
                        }
                    } else {
                        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            EntryBasics(names, model, draft)
                            EntryCategory(model, draft)
                            EntrySplits(model, draft)
                                EntryBankFields(model, draft)
                            EntryRepeat(model, draft)
                            if (model.limitReached) Text(stringResource(R.string.vault_data_limit), color = MaterialTheme.colorScheme.error)
                            if (draft.attempted && !model.chequeProblem) Text(stringResource(if (draft.repeatFrequency == RepeatFrequency.NONE) R.string.invalid_amount else R.string.repeat_invalid), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    if (!twoColumns) {
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                            EntryActions(model, draft, locale)
                        }
                    }
                }
            }
        }
    }
    EntryTemplateDialog(model)
    if (confirmDelete && toDelete != null) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.delete_transaction)) },
        text = {
            Column {
                Text(stringResource(if (toDelete.peerId == null) R.string.delete_transaction_warning else R.string.transfer_delete_warning, toDelete.description, money(toDelete.amount, model.currencyCode(toDelete.account))))
                if (toDelete.seriesId != null) Text(stringResource(R.string.repeat_delete_hint))
            }
        },
        confirmButton = { TextButton(onClick = { model.deleteEntry(toDelete.id) }) { Text(stringResource(R.string.delete_action)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
    )
}

@Composable
private fun EntryAccounts(names: List<String>, model: DemoViewModel, draft: EntryDraft) {
    var expanded by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth()) {
        AppRectangle(names[draft.account], Modifier.fillMaxWidth().testTag("entry-account"),
            leadingIcon = R.drawable.ic_ui_bank, dropdown = true) { expanded = true }
        DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
            names.forEachIndexed { index, name ->
                if (!model.isArchived(index) || draft.account == index) DropdownMenuItem(
                    text = { Text(name) }, enabled = draft.editingId == null || draft.transferTarget == null,
                    onClick = { model.changeDraftAccount(index); expanded = false })
            }
        }
    }
}

@Composable
private fun EntryDirection(model: DemoViewModel, draft: EntryDraft) {
    if (draft.transferTarget != null) {
        Text(stringResource(if (draft.income) R.string.transfer_received else R.string.transfer_sent))
        return
    }
    AppSegments(listOf(false, true), draft.income,
        { stringResource(if (it) R.string.income else R.string.expense) }, "entry-direction") {
        model.updateDraft(draft.copy(income = it))
    }
}

/** Compact rows, stacked only when available width or enlarged text requires it. */
@Composable
internal fun EntryFinancialFields(model: DemoViewModel, draft: EntryDraft) {
    val linked = model.transactions.firstOrNull { it.id == draft.editingId }?.peerId != null
    val transfer = model.isTransferPayment(draft.payment)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val stacked = maxWidth < 320.dp || LocalDensity.current.fontScale > 1.3f
        EntrySuggestionHost {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (stacked) {
                EntryAmount(model, draft, Modifier.fillMaxWidth())
                EntryAmountCurrency(model, draft, Modifier.fillMaxWidth())
                EntryPayment(model, draft, Modifier.fillMaxWidth())
                if (transfer) TransferTargetPicker(model, draft, linked)
                EntryDescriptionSuggestions(model, draft, Modifier.fillMaxWidth())
                if (draft.transferTarget == null) EntryParty(model, draft, Modifier.fillMaxWidth())
            } else {
                Row(Modifier.fillMaxWidth().testTag("amount-currency-row"), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    EntryAmount(model, draft, Modifier.weight(1f))
                    EntryAmountCurrency(model, draft, Modifier.width(80.dp))
                }
                Row(Modifier.fillMaxWidth().testTag("payment-target-row"), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    EntryPayment(model, draft, Modifier.weight(1f))
                    if (transfer) Box(Modifier.weight(1f)) { TransferTargetPicker(model, draft, linked) }
                }
                Row(Modifier.fillMaxWidth().testTag("description-party-row"), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    EntryDescriptionSuggestions(model, draft, Modifier.weight(1f))
                    if (draft.transferTarget == null) EntryParty(model, draft, Modifier.weight(0.8f))
                }
            }
            EntryCurrencyFields(model, draft, showSelector = false)
        }
        }
    }
}

@Composable
private fun EntryAmount(model: DemoViewModel, draft: EntryDraft, modifier: Modifier) {
    PinnedLabelField(draft.amount, { model.updateDraft(draft.copy(amount = it)) }, stringResource(R.string.amount),
        modifier.testTag("entry-amount"), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), maxLength = 30)
}

@Composable
private fun EntryAmountCurrency(model: DemoViewModel, draft: EntryDraft, modifier: Modifier) {
    val native = model.currencyCode(draft.account)
    val code = if (draft.transferTarget == null) draft.inputCurrency.ifBlank { native } else native
    CurrencySelector(code, { model.updateDraft(draft.copy(inputCurrency = if (it == native) "" else it, fxRate = "")) },
        enabled = draft.transferTarget == null, model = model, stateKey = "entry-original-currency", compact = true, modifier = modifier)
}

@Composable
private fun EntryBasics(names: List<String>, model: DemoViewModel, draft: EntryDraft) {
    EntryAccounts(names, model, draft)
    EntryDirection(model, draft)
    EntryDate(model, draft)
    EntryFinancialFields(model, draft)
}

@Composable
private fun EntryCategory(model: DemoViewModel, draft: EntryDraft) {
    if (draft.splits.isNotEmpty()) {
        Text(stringResource(R.string.split_categories_summary, draft.splits.map { it.category }.filter { it.isNotBlank() }.distinct().joinToString(" + ")),
            style = MaterialTheme.typography.bodySmall)
        return
    }
    if (draft.transferTarget != null) {
        Text(stringResource(R.string.transfer_category_excluded), style = MaterialTheme.typography.bodySmall)
        return
    }
    var creating by referenceMemory(model, "entry-category-creating") { false }
    CategorySelectorField(model, draft.category,
        model.referenceChoices(true, draft.account, draft.income, if (draft.editingId != null) draft.category else ""),
        "entry-category", { model.updateDraft(draft.copy(category = it, addingCategory = false)) },
        stringResource(R.string.category), onCreate = { creating = true })
    if (creating) ReferenceCreateDialog(model, true, draft.category.takeIf { it.isNotBlank() }, "entry-category-create",
        onCreated = {
            model.updateDraft(draft.copy(category = it, addingCategory = false, newCategory = ""))
            creating = false
            model.referenceUiStates.keys.removeAll { key -> key.startsWith("entry-category-create-") }
        }, onDismiss = {
            creating = false
            model.referenceUiStates.keys.removeAll { key -> key.startsWith("entry-category-create-") }
        })
}

@Composable
private fun EntryPayment(model: DemoViewModel, draft: EntryDraft, modifier: Modifier = Modifier) {
    val linked = model.transactions.firstOrNull { it.id == draft.editingId }?.peerId != null
    var expanded by remember { mutableStateOf(false) }
    var creating by referenceMemory(model, "entry-payment-creating") { false }
    val options = if (linked) model.payments.filter(model::isTransferPayment) else
        model.referenceChoices(false, draft.account, draft.income, if (draft.editingId != null) draft.payment else "")
    Box(modifier) {
        EntryCompactSelector(stringResource(R.string.entry_payment_short), draft.payment,
            { expanded = true }, Modifier.fillMaxWidth().testTag("entry-payment"))
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { value -> DropdownMenuItem(text = { Text(value) }, onClick = {
                model.selectDraftPayment(value); expanded = false
            }) }
            if (!linked) {
                HorizontalDivider()
                DropdownMenuItem(text = { Text(stringResource(R.string.add_reference, stringResource(R.string.payment))) },
                    onClick = { expanded = false; creating = true })
            }
        }
    }
    var newName by referenceMemory(model, "entry-payment-create-name") { "" }
    var creationError by referenceMemory(model, "entry-payment-create-error") { false }
    fun closeCreation() {
        creating = false
        model.referenceUiStates.keys.removeAll { key -> key.startsWith("entry-payment-create-") }
    }
    if (creating) AlertDialog(onDismissRequest = { closeCreation() },
        title = { Text(stringResource(R.string.refs_new_payment)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PinnedLabelField(newName, { newName = it; creationError = false }, stringResource(R.string.reference_name),
                    Modifier.fillMaxWidth().testTag("entry-payment-create-name"), maxLength = 60)
                Text(stringResource(R.string.reference_duplicate_hint), style = MaterialTheme.typography.bodySmall)
                if (creationError) Text(stringResource(R.string.refs_create_error), color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = {
            TextButton(enabled = newName.isNotBlank(), onClick = {
                val selected = model.addPayment(newName)
                if (selected == null) creationError = true else {
                    model.selectDraftPayment(selected); closeCreation()
                }
            }, modifier = Modifier.testTag("entry-payment-create-confirm")) { Text(stringResource(R.string.add_and_select)) }
        }, dismissButton = { TextButton(onClick = { closeCreation() }) { Text(stringResource(R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
}

@Composable
private fun ReleaseNotesDialog(vault: VaultController) {
    AlertDialog(
        onDismissRequest = vault::acknowledgeReleaseNotes,
        title = { Text(stringResource(R.string.release_notes_title, BuildConfig.VERSION_NAME)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.release_notes_changes))
                Text(stringResource(R.string.release_notes_test_title), fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.release_notes_tests))
            }
        },
        confirmButton = { TextButton(onClick = vault::acknowledgeReleaseNotes) { Text(stringResource(R.string.release_notes_understood)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
    )
}

@Composable
private fun EntryActions(model: DemoViewModel, draft: EntryDraft, locale: Locale, onHeader: Boolean = false) {
    val keyboard = LocalSoftwareKeyboardController.current
    var chooseScope by remember { mutableStateOf(false) }
    val row = model.transactions.firstOrNull { it.id == draft.editingId }
    TextButton(onClick = model::cancelEntry, modifier = Modifier.testTag("entry-cancel"),
        colors = ButtonDefaults.textButtonColors(contentColor = if (onHeader) Color.White else MaterialTheme.colorScheme.primary)) { Text(stringResource(R.string.cancel)) }
    AppButton(onClick = {
        keyboard?.hide()
        if (model.needsSeriesScope(locale)) chooseScope = true
        else model.saveEntry(locale, java.time.LocalDate.now().toString())
    }, enabled = !draft.addingCategory && !draft.addingPayment, modifier = Modifier.testTag("entry-save"),
        shape = AppControlShape,
        colors = if (onHeader) ButtonDefaults.buttonColors(containerColor = AppPalette.Sage, contentColor = AppPalette.Ink)
            else ButtonDefaults.buttonColors()) {
        Text(stringResource(if (model.seriesOnlyEdit(locale)) R.string.repeat_save_series
            else if (row?.let { RecurringState.of(it, model.calendarToday) } == RecurringState.FORECAST) R.string.repeat_prepare_occurrence
            else if (row?.let { it.seriesId != null && !it.amountConfirmed } == true) R.string.repeat_confirm_occurrence else R.string.save))
    }
    if (chooseScope) Dialog(onDismissRequest = { chooseScope = false },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn, usePlatformDefaultWidth = false)) {
        Surface(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(16.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.heightIn(max = 600.dp).verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.repeat_scope_title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(R.string.repeat_scope_description))
                val rule = model.rules.firstOrNull { it.id == row?.seriesId }
                val amount = model.nativeAmount(draft, locale)
                val proposed = if (rule != null && row != null && amount != null) SeriesRevision.update(rule, draft,
                    row.copy(date = draft.date.ifEmpty { row.date }, amount = if (draft.income) amount else amount.negate()),
                    model.transactions.toList(), java.time.LocalDate.now()) else null
                Text(stringResource(R.string.repeat_next, proposed?.nextDate()?.let { OperationDates.display(it.toString(), locale) }
                    ?: stringResource(if (proposed == null) R.string.repeat_check_parameters else R.string.repeat_stopped)))
                HorizontalDivider()
                TextButton(onClick = {
                    chooseScope = false
                    model.saveEntry(locale, java.time.LocalDate.now().toString(), SeriesEditScope.SERIES)
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.repeat_scope_series)) }
                TextButton(onClick = {
                    chooseScope = false
                    model.saveEntry(locale, java.time.LocalDate.now().toString(), SeriesEditScope.CURRENT)
                }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.repeat_scope_current)) }
                TextButton(onClick = { chooseScope = false }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
private fun AccountDialog(model: DemoViewModel) {
    val draft = model.accountDraft ?: return
    val locale = LocalConfiguration.current.locales[0]
    AlertDialog(onDismissRequest = model::cancelAccount,
        title = { Text(stringResource(if (draft.index == null) R.string.account_add else R.string.account_edit)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (draft.index != null && model.isArchived(draft.index)) {
                    Text(stringResource(R.string.account_archived_readonly))
                    AppButton(onClick = { model.unarchiveAccount(draft.index) }, modifier = Modifier.testTag("account-unarchive")) { Text(stringResource(R.string.account_unarchive)) }
                }
                CurrencySelector(draft.currency, { model.updateAccountDraft(draft.copy(currency = it)) },
                    enabled = draft.index == null || (!model.isArchived(draft.index) && model.openings[draft.index].signum() == 0 && model.transactions.none { it.account == draft.index } && model.rules.none { it.account == draft.index || it.target == draft.index }), model = model, stateKey = "account-currency-selector")
                if (draft.index != null) Text(stringResource(R.string.currency_account_locked), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = draft.name, onValueChange = { model.updateAccountDraft(draft.copy(name = it.take(60))) },
                    label = { Text(stringResource(R.string.account_name)) }, singleLine = true)
                OutlinedTextField(readOnly = draft.index?.let(model::isArchived) == true, value = draft.opening, onValueChange = { model.updateAccountDraft(draft.copy(opening = it.take(30))) },
                    label = { Text(stringResource(R.string.account_opening)) }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                Text(stringResource(R.string.account_opening_hint))
                if (draft.attempted) Text(stringResource(R.string.account_invalid), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { TextButton(onClick = { model.saveAccount(locale) }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = model::cancelAccount) { Text(stringResource(R.string.cancel)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn),
    )
}

@Composable
private fun EntryDate(model: DemoViewModel, draft: EntryDraft) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    val legacy = model.transactions.firstOrNull { it.id == draft.editingId }?.date
    val shown = draft.date.ifEmpty { legacy.orEmpty() }
    Column {
        EntryCompactSelector(stringResource(R.string.entry_date_label), OperationDates.display(shown, locale), {
            val date = OperationDates.parse(draft.date) ?: java.time.LocalDate.now()
            picker?.dismiss()
            picker = DatePickerDialog(context, { _, year, month, day ->
                val current = model.draft
                if (current != null) model.updateDraft(current.copy(date = java.time.LocalDate.of(year, month + 1, day).toString()))
            }, date.year, date.monthValue - 1, date.dayOfMonth).apply {
                window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                show()
            }
        }, Modifier.fillMaxWidth().testTag("entry-date"))
        if (draft.date.isEmpty() && legacy != null) Text(stringResource(R.string.operation_date_legacy),
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun TransferTargetPicker(model: DemoViewModel, draft: EntryDraft, linked: Boolean) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Box {
            EntryCompactSelector(stringResource(R.string.transfer_target_label),
                draft.transferTarget?.let { model.accountNames[it] } ?: stringResource(R.string.transfer_external),
                { expanded = true }, Modifier.fillMaxWidth().testTag("entry-transfer-target"), enabled = !linked)
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(text = { Text(stringResource(R.string.transfer_external)) }, onClick = {
                    model.updateDraft(draft.copy(transferTarget = null)); expanded = false
                })
                model.accountNames.forEachIndexed { index, name ->
                    if (index != draft.account && !model.isArchived(index)) DropdownMenuItem(text = { Text(name) }, onClick = {
                        model.updateDraft(draft.copy(transferTarget = index)); expanded = false
                    })
                }
            }
        }
    }
}

@Composable
private fun repeatLabel(frequency: RepeatFrequency): String = stringResource(when (frequency) {
    RepeatFrequency.NONE -> R.string.repeat_none
    RepeatFrequency.WEEK -> R.string.repeat_week
    RepeatFrequency.TWO_WEEKS -> R.string.repeat_two_weeks
    RepeatFrequency.MONTH -> R.string.repeat_month
    RepeatFrequency.MONTH_END -> R.string.repeat_month_end
    RepeatFrequency.TWO_MONTHS -> R.string.repeat_two_months
    RepeatFrequency.THREE_MONTHS -> R.string.repeat_three_months
    RepeatFrequency.FOUR_MONTHS -> R.string.repeat_four_months
    RepeatFrequency.SIX_MONTHS -> R.string.repeat_six_months
    RepeatFrequency.YEAR -> R.string.repeat_year
    RepeatFrequency.TWO_YEARS -> R.string.repeat_two_years
})

@Composable
internal fun EntryRepeat(model: DemoViewModel, draft: EntryDraft) {
    val row = model.transactions.firstOrNull { it.id == draft.editingId }
    val rule = model.rules.firstOrNull { it.id == row?.seriesId }
    var expanded by remember { mutableStateOf(false) }
    var information by remember { mutableStateOf(false) }
    if (information) AlertDialog(onDismissRequest = { information = false },
        title = { Text(stringResource(R.string.entry_repeat_information_title)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()).testTag("repeat-information-content"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (rule != null) Text(stringResource(R.string.repeat_scope_hint))
                Text(stringResource(if (rule == null) R.string.repeat_limits_hint else R.string.repeat_remaining_hint))
                Text(stringResource(R.string.repeat_confirm_hint))
            }
        }, confirmButton = { TextButton(onClick = { information = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.repeat_title), Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            val infoLabel = stringResource(R.string.entry_repeat_information_title)
            IconButton(onClick = { information = true }, modifier = Modifier.testTag("repeat-information").semantics { contentDescription = infoLabel }) { Text("ⓘ") }
        }
        Box {
            EntryCompactSelector(stringResource(R.string.repeat_title), repeatLabel(draft.repeatFrequency),
                { expanded = true }, Modifier.fillMaxWidth().testTag("entry-frequency"))
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                RepeatFrequency.entries.forEach { frequency ->
                    DropdownMenuItem(text = { Text(repeatLabel(frequency)) }, onClick = {
                        model.updateDraft(draft.copy(repeatFrequency = frequency)); expanded = false
                    })
                }
            }
        }
        if (draft.repeatFrequency != RepeatFrequency.NONE) {
            BoxWithConstraints {
                val stacked = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.15f
                val countField: @Composable (Modifier) -> Unit = { fieldModifier ->
                    Box(fieldModifier.testTag("repeat-count-frame")) {
                    PinnedLabelField(value = draft.repeatCount,
                        onValueChange = { model.updateDraft(draft.copy(repeatCount = it, repeatUntil = if (it.isNotBlank()) "" else draft.repeatUntil)) },
                        label = stringResource(if (rule == null) R.string.repeat_count else R.string.repeat_remaining),
                        placeholder = stringResource(R.string.repeat_unlimited), maxLength = 5,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth().testTag("repeat-count"))
                    }
                }
                if (stacked) Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    RepeatEndDate(model, draft)
                    countField(Modifier.fillMaxWidth())
                } else Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) { RepeatEndDate(model, draft) }
                    countField(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun RecurringRulesDialog(model: DemoViewModel, onDismiss: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.repeat_manage)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.repeat_resume_hint))
                if (model.recurrenceBlocked) Text(stringResource(R.string.repeat_blocked), color = MaterialTheme.colorScheme.error)
                if (model.rules.isEmpty()) Text(stringResource(R.string.repeat_empty))
                model.rules.forEach { rule ->
                    HorizontalDivider()
                    Text(rule.description, fontWeight = FontWeight.Bold)
                    Text(repeatLabel(rule.frequency))
                    Text(stringResource(R.string.repeat_next, (if (rule.active) model.nextSeriesEditableDate(rule.id) else null)?.let { OperationDates.display(it.toString(), locale) }
                        ?: stringResource(R.string.repeat_stopped)))
                    SeriesNextDateButton(model, rule)
                    TextButton(onClick = { model.setSeriesActive(rule.id, !rule.active) },
                        enabled = rule.active || rule.copy(active = true).nextDate() != null) {
                        Text(stringResource(if (rule.active) R.string.repeat_pause else R.string.repeat_resume))
                    }
                }
            }
        }, confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))
}

@Composable
private fun RepeatEndDate(model: DemoViewModel, draft: EntryDraft) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    var picker by remember { mutableStateOf<DatePickerDialog?>(null) }
    DisposableEffect(Unit) { onDispose { picker?.dismiss() } }
    val label = stringResource(R.string.repeat_end_label)
    val prompt = stringResource(R.string.repeat_choose_date_short)
    val value = draft.repeatUntil.takeIf { it.isNotEmpty() }?.let { OperationDates.display(it, locale) }.orEmpty()
    Column {
        Box(Modifier.fillMaxWidth().testTag("repeat-end")) {
            PinnedLabelField(value = value, onValueChange = {}, label = label, readOnly = true,
                placeholder = prompt, modifier = Modifier.fillMaxWidth().testTag("repeat-end-field").clearAndSetSemantics {})
            Spacer(Modifier.matchParentSize().clickable(role = androidx.compose.ui.semantics.Role.Button,
                onClickLabel = prompt, onClick = {
                    val start = OperationDates.parse(draft.date) ?: java.time.LocalDate.now()
                    val selected = (OperationDates.parse(draft.repeatUntil) ?: start).coerceAtLeast(start)
                    picker?.dismiss()
                    picker = DatePickerDialog(context, { _, year, month, day ->
                        model.selectRepeatEnd(java.time.LocalDate.of(year, month + 1, day).toString())
                    }, selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
                        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        datePicker.minDate = start.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                        show()
                    }
                }).semantics { contentDescription = "$label: ${value.ifEmpty { prompt }}" })
        }
        if (draft.repeatUntil.isNotEmpty()) TextButton(onClick = { model.selectRepeatEnd(null) }) {
            Text(stringResource(R.string.repeat_clear_end))
        }
    }
}

@Composable
internal fun UpcomingDialog(model: DemoViewModel, account: Int, names: List<String>, onDismiss: () -> Unit) {
    var days by rememberSaveable { mutableIntStateOf(90) }
    var today by remember { mutableStateOf(java.time.LocalDate.now()) }
    val locale = LocalConfiguration.current.locales[0]
    LaunchedEffect(Unit) {
        while (kotlinx.coroutines.currentCoroutineContext().isActive) {
            today = java.time.LocalDate.now()
            kotlinx.coroutines.delay(60_000)
        }
    }
    val rules = model.rules.toList()
    val deferred = model.deferredForecasts.toList()
    val upcoming = remember(rules, deferred, account, today, days) { UpcomingOccurrences.project(rules, account, today, days, deferred = deferred) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn,
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(8.dp), shape = MaterialTheme.shapes.large) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.upcoming_title, names[account]), style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.upcoming_close)) }
                }
                Text(stringResource(R.string.upcoming_hint), style = MaterialTheme.typography.bodySmall)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 90, 365).forEach { horizon ->
                        FilterChip(selected = days == horizon, onClick = { days = horizon },
                            label = { Text(stringResource(R.string.upcoming_days, horizon)) })
                    }
                }
                Text(stringResource(R.string.upcoming_until, OperationDates.display(today.plusDays(days.toLong()).toString(), locale)),
                    style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (upcoming.items.isEmpty()) item { Text(stringResource(R.string.upcoming_empty)) }
                    items(upcoming.items, key = { "${it.seriesId}:${it.index}" }) { item ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.description, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
                                    Text(money(item.amount, model.currencyCode(account)), fontWeight = FontWeight.Bold)
                                }
                                Text(OperationDates.display(item.date.toString(), locale))
                                item.otherAccount?.let { other -> Text(stringResource(R.string.upcoming_transfer, names[other]),
                                    style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                    if (upcoming.truncated) item { Text(stringResource(R.string.upcoming_truncated)) }
                }
            }
        }
    }
}

@Composable
internal fun RecurringBadge(row: DemoTransaction, today: java.time.LocalDate) {
    val state = RecurringState.of(row, today) ?: return
    val (background, foreground) = when (state) {
        RecurringState.FORECAST -> Color(0xFFCFE2FF) to Color(0xFF224F87)
        RecurringState.PENDING -> Color(0xFFFFE9BB) to Color(0xFF5D3C0B)
        RecurringState.CONFIRMED -> Color(0xFFDAEBDF) to Color(0xFF206859)
    }
    val label = when (state) {
        RecurringState.FORECAST -> R.string.recurring_forecast
        RecurringState.PENDING -> R.string.recurring_pending
        RecurringState.CONFIRMED -> R.string.recurring_confirmed
    }
    Surface(color = background, contentColor = foreground, shape = RoundedCornerShape(6.dp)) {
        Text(stringResource(label), modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun AnticipationSettings(model: DemoViewModel, enabled: Boolean) {
    HorizontalDivider()
    InformationHeader(R.string.anticipation_title, listOf(R.string.anticipation_hint))
    Anticipation.entries.forEach { value ->
        val label = when (value) {
            Anticipation.DUE -> R.string.anticipation_due
            Anticipation.MONTH_END -> R.string.anticipation_month_end
            Anticipation.DAYS_15 -> R.string.anticipation_15
            Anticipation.DAYS_30 -> R.string.anticipation_30
        }
        Row(Modifier.fillMaxWidth().clickable(enabled = enabled) { model.setAnticipation(value) },
            verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = model.anticipation == value, onClick = { model.setAnticipation(value) }, enabled = enabled)
            Text(stringResource(label))
        }
    }
}
