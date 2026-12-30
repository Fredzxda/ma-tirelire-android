package org.matirelire.android

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.launch
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import androidx.lifecycle.viewmodel.compose.viewModel
import java.math.BigDecimal
import java.time.format.DateTimeFormatter

internal enum class OperationsMenu { NONE, ACCOUNT, FILTER, SEARCH, FUNCTIONS }

@Composable
internal fun TransactionsScreen(names: List<String>, account: Int, balance: BigDecimal,
    clearedBalance: BigDecimal, transactions: List<DemoTransaction>, onAccount: (Int) -> Unit,
    onToggle: (Long) -> Unit, onReconcile: () -> Unit, onEdit: (Long) -> Unit,
    onNew: () -> Unit, model: DemoViewModel = viewModel(),
    onExport: ((List<DemoTransaction>) -> Unit)? = null,
    onImport: (() -> Unit)? = null) {
    var showUpcoming by rememberSaveable { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val closeMenu = { model.operationsMenu = OperationsMenu.NONE; focus.clearFocus(); keyboard?.hide(); Unit }
    val currentClose by rememberUpdatedState(closeMenu)
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var menuBounds by remember { mutableStateOf(Rect.Zero) }
    var panelBounds by remember { mutableStateOf(Rect.Zero) }
    val period = model.accountPeriod
    val periodTitle = when (period.scope) {
        PeriodScope.MONTH -> period.effectiveMonth(model.calendarToday).format(
            DateTimeFormatter.ofPattern("LLL uuuu", LocalConfiguration.current.locales[0]))
        PeriodScope.ALL -> stringResource(R.string.period_all)
        PeriodScope.UNDATED -> stringResource(R.string.date_needs_review)
        PeriodScope.RANGE -> stringResource(R.string.advanced_period, OperationDates.display(period.from.toString(), LocalConfiguration.current.locales[0]), OperationDates.display(period.until.toString(), LocalConfiguration.current.locales[0]))
    }
    val periodCaption = when (period.scope) {
        PeriodScope.ALL -> stringResource(R.string.operations_history_short)
        PeriodScope.UNDATED -> stringResource(R.string.operations_undated_short)
        PeriodScope.MONTH -> periodTitle
        PeriodScope.RANGE -> stringResource(R.string.advanced_dates_short)
    }
    val searched = AdvancedTransactionSearch.filter(period.filter(transactions, model.calendarToday), model.searchQuery,
        model.clearingFilter, model.advancedSearch, if (model.advancedSearch.descendants && model.advancedSearch.category.isNotEmpty())
            model.categoryDescendants(model.advancedSearch.category) else emptySet())
    val visible = if (model.markedOnly) searched.filter { it.marked } else searched
    val coroutineScope = rememberCoroutineScope()
    val listState = remember(account, period, model.searchQuery, model.clearingFilter, model.advancedSearch, model.markedOnly) {
        val pending = model.pendingOperationsScroll
        model.pendingOperationsScroll = null
        LazyListState(pending?.first ?: 0, pending?.second ?: 0)
    }
    DisposableEffect(model, listState) {
        val provider = { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
        model.operationsScrollPosition = provider
        onDispose { if (model.operationsScrollPosition === provider) model.operationsScrollPosition = null }
    }
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    if (showUpcoming) UpcomingDialog(model, account, names) { showUpcoming = false }
    AdvancedSearchDialog(model)
    ForecastBalancesDialog(model)
    BatchConfirmation(model)
    if (showInfo) AlertDialog(onDismissRequest = { showInfo = false },
        title = { Text(stringResource(R.string.balance_info)) },
        text = { Text(stringResource(R.string.operations_information), modifier = Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton(onClick = { showInfo = false }) { Text(stringResource(android.R.string.ok)) } },
        properties = DialogProperties(securePolicy = SecureFlagPolicy.SecureOn))

    Column(Modifier.fillMaxSize().testTag("operations-root")
        .onGloballyPositioned { rootOrigin = it.positionInRoot() }
        .pointerInput(Unit) {
            // Observe after child controls have handled the release. Never consume it
            // or remove the panel on DOWN, which would shift the target before UP.
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val release = event.changes.firstOrNull { it.changedToUpIgnoreConsumed() }
                    if (release != null && model.operationsMenu != OperationsMenu.NONE) {
                        val point = release.position + rootOrigin
                        if (!menuBounds.contains(point) && !panelBounds.contains(point)) currentClose()
                    }
                }
            }
        }) {
        OperationsHeaderTheme {
        Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).testTag("operations-fixed-header")) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, contentColor = Color.White) {
            if (landscape && LocalConfiguration.current.fontScale <= 1.3f) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_ui_bank), null, modifier = Modifier.size(24.dp))
                    Text(names[account] + if (model.isArchived(account)) " · " + stringResource(R.string.account_archived_badge) else "", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 24.sp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    BalanceValue(R.string.balance, balance, Modifier.weight(1f), currencyCode = model.currencyCode(account))
                    VerticalDivider(Modifier.height(40.dp), color = Color.White.copy(alpha = .7f))
                    BalanceValue(R.string.cleared_balance, clearedBalance, Modifier.weight(1f), currencyCode = model.currencyCode(account))
                    HeaderActions(onInfo = { closeMenu(); showInfo = true }, onNew = { closeMenu(); onNew() }, enabled = !model.isArchived(account))
                }
            } else Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(painterResource(R.drawable.ic_ui_bank), null, modifier = Modifier.size(24.dp))
                    Text(names[account] + if (model.isArchived(account)) " · " + stringResource(R.string.account_archived_badge) else "", style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp, lineHeight = 24.sp), fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    HeaderActions(onInfo = { closeMenu(); showInfo = true }, onNew = { closeMenu(); onNew() }, enabled = !model.isArchived(account))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.height(IntrinsicSize.Min).padding(bottom = 6.dp)) {
                    BalanceValue(R.string.balance, balance, Modifier.weight(1f), currencyCode = model.currencyCode(account))
                    VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 2.dp), color = Color.White.copy(alpha = .7f))
                    BalanceValue(R.string.cleared_balance, clearedBalance, Modifier.weight(1f), currencyCode = model.currencyCode(account))
                }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = .8f))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(MaterialTheme.colorScheme.surface).testTag("operations-menu")
            .onGloballyPositioned { menuBounds = it.boundsInRoot() }, verticalAlignment = Alignment.CenterVertically) {
            val currentOrder = stringResource(R.string.operations_sort_action, stringResource(orderResource(model.transactionOrder)))
            IconButton(onClick = {
                closeMenu()
                model.setTransactionOrder(when (model.transactionOrder) {
                    TransactionOrder.ORIGINAL -> TransactionOrder.NEWEST
                    TransactionOrder.NEWEST -> TransactionOrder.OLDEST
                    TransactionOrder.OLDEST -> TransactionOrder.ORIGINAL
                })
            }, modifier = Modifier.testTag("menu-sort").semantics {
                contentDescription = currentOrder
            }) { Text(when (model.transactionOrder) {
                TransactionOrder.ORIGINAL -> "↕"; TransactionOrder.NEWEST -> "↓"; TransactionOrder.OLDEST -> "↑"
            }, style = MaterialTheme.typography.titleLarge) }
            listOf(OperationsMenu.ACCOUNT, OperationsMenu.FILTER, OperationsMenu.SEARCH, OperationsMenu.FUNCTIONS).forEach { entry ->
                VerticalDivider(Modifier.fillMaxHeight().padding(vertical = 8.dp), color = Color.White.copy(alpha = .65f))
                val selected = model.operationsMenu == entry
                TextButton(onClick = {
                    if (selected) closeMenu() else {
                        focus.clearFocus(); keyboard?.hide(); model.operationsMenu = entry
                    }
                }, modifier = Modifier.weight(1f).padding(horizontal = 3.dp, vertical = 4.dp).heightIn(min = 48.dp).testTag("menu-${entry.name.lowercase()}")
                    .background(if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent, RoundedCornerShape(6.dp))
                    .semantics { if (entry == OperationsMenu.FILTER) stateDescription = periodTitle },
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(when (entry) {
                            OperationsMenu.ACCOUNT -> R.string.operations_account
                            OperationsMenu.FILTER -> R.string.operations_filter
                            OperationsMenu.SEARCH -> R.string.operations_search
                            else -> R.string.operations_functions
                        }), style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp, lineHeight = 18.sp), color = Color.White)
                        if (entry == OperationsMenu.FILTER) Text(periodCaption,
                            style = MaterialTheme.typography.labelSmall, maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("menu-filter-caption"))
                        if (entry == OperationsMenu.SEARCH && !selected && (model.searchQuery.isNotBlank() || model.clearingFilter != ClearingFilter.ANY || model.advancedSearch.active))
                            Text(stringResource(R.string.operations_search_active), style = MaterialTheme.typography.labelSmall,
                                maxLines = 1, modifier = Modifier.testTag("menu-search-active")
                                    .semantics { contentDescription = model.searchQuery })
                    }
                }
            }
        }
        HorizontalDivider(color = Color.White.copy(alpha = .8f))
        if (model.operationsMenu != OperationsMenu.NONE) {
            OperationsPanelTheme {
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()
                .testTag("operations-panel").onGloballyPositioned { panelBounds = it.boundsInRoot() }) {
                when (model.operationsMenu) {
                    OperationsMenu.SEARCH -> Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        BasicTextField(value = model.searchQuery, onValueChange = { model.searchQuery = it.take(200) },
                            modifier = Modifier.width(220.dp).heightIn(min = 48.dp).testTag("operations-query").padding(vertical = 4.dp)
                                .background(AppPalette.Ivory, RoundedCornerShape(6.dp))
                                .border(1.dp, AppPalette.Teal, RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 9.dp),
                            singleLine = true, textStyle = MaterialTheme.typography.bodyMedium.copy(color = AppPalette.Ink),
                            cursorBrush = SolidColor(AppPalette.Teal), decorationBox = { field ->
                                Box {
                                    if (model.searchQuery.isEmpty()) Text(stringResource(R.string.operations_search_placeholder),
                                        style = MaterialTheme.typography.bodyMedium, color = AppPalette.Ink.copy(alpha = .7f))
                                    field()
                                }
                            })
                        IconButton(onClick = { focus.clearFocus(); keyboard?.hide(); model.beginAdvancedSearch(java.util.Locale.getDefault()) },
                            modifier = Modifier.testTag("operations-advanced")) {
                            Icon(painterResource(R.drawable.ic_search_options), contentDescription = stringResource(R.string.advanced_open))
                        }
                        IconButton(onClick = { model.searchQuery = "" }, modifier = Modifier.testTag("operations-clear-query")) {
                            Icon(painterResource(R.drawable.ic_clear_text), contentDescription = stringResource(R.string.search_clear))
                        }
                        ClearingFilterSelector(model)
                    }
                    else -> Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        when (model.operationsMenu) {
                            OperationsMenu.ACCOUNT -> names.forEachIndexed { index, name ->
                                if (!model.isArchived(index) || index == account) FilterChip(shape = RoundedCornerShape(6.dp), colors = FilterChipDefaults.filterChipColors(containerColor = AppPalette.Ivory, selectedContainerColor = AppPalette.Teal, selectedLabelColor = Color.White), selected = account == index, onClick = { onAccount(index) }, label = { Text(name) })
                            }
                            OperationsMenu.FILTER -> {
                                val previous = period.move(-1, model.calendarToday)
                                val next = period.move(1, model.calendarToday)
                                val previousLabel = stringResource(R.string.period_previous)
                                val nextLabel = stringResource(R.string.period_next)
                                IconButton(onClick = { previous?.let { model.accountPeriod = it } }, enabled = previous != null,
                                    modifier = Modifier.semantics { contentDescription = previousLabel }) { Text("‹", style = MaterialTheme.typography.headlineSmall) }
                                Text(periodTitle, style = MaterialTheme.typography.labelLarge)
                                IconButton(onClick = { next?.let { model.accountPeriod = it } }, enabled = next != null,
                                    modifier = Modifier.semantics { contentDescription = nextLabel }) { Text("›", style = MaterialTheme.typography.headlineSmall) }
                                FilterChip(shape = RoundedCornerShape(6.dp), colors = FilterChipDefaults.filterChipColors(containerColor = AppPalette.Ivory, selectedContainerColor = AppPalette.Teal, selectedLabelColor = Color.White), selected = period.scope == PeriodScope.MONTH && period.followsCurrent,
                                    onClick = { model.accountPeriod = AccountPeriod() }, label = { Text(stringResource(R.string.period_current)) })
                                FilterChip(shape = RoundedCornerShape(6.dp), colors = FilterChipDefaults.filterChipColors(containerColor = AppPalette.Ivory, selectedContainerColor = AppPalette.Teal, selectedLabelColor = Color.White), selected = period.scope == PeriodScope.ALL,
                                    onClick = { model.accountPeriod = period.copy(scope = PeriodScope.ALL) },
                                    modifier = Modifier.testTag("period-all"), label = { Text(stringResource(R.string.period_all)) })
                                AppOutlinedButton(shape = RoundedCornerShape(6.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Ivory, contentColor = AppPalette.Ink), onClick = { model.beginAdvancedSearch(java.util.Locale.getDefault()) }, modifier = Modifier.testTag("period-custom")) {
                                    Text(stringResource(R.string.advanced_custom_dates))
                                }
                                val undated = transactions.count { OperationDates.forOrdering(it.date) == null }
                                if (undated > 0) FilterChip(shape = RoundedCornerShape(6.dp), colors = FilterChipDefaults.filterChipColors(containerColor = AppPalette.Ivory, selectedContainerColor = AppPalette.Teal, selectedLabelColor = Color.White), selected = period.scope == PeriodScope.UNDATED,
                                    onClick = { model.accountPeriod = period.copy(scope = PeriodScope.UNDATED) },
                                    label = { Text(stringResource(R.string.period_undated, undated)) })
                            }
                            OperationsMenu.FUNCTIONS -> {
                            if (onImport != null) AppOutlinedButton(onClick = { closeMenu(); onImport() },
                                modifier = Modifier.testTag("operations-import")) { Text(stringResource(R.string.import_title)) }
                                if (onExport != null) AppOutlinedButton(shape = AppControlShape,
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Ivory, contentColor = AppPalette.Ink),
                                    onClick = { closeMenu(); onExport(visible.toList()) }, enabled = visible.isNotEmpty(),
                                    modifier = Modifier.testTag("operations-export")) { Text(stringResource(R.string.operations_export_list)) }
                                BatchCommands(model, visible) { forward ->
                                    val indexes = visible.indices.filter { visible[it].marked }
                                    val current = listState.firstVisibleItemIndex
                                    val target = if (forward) indexes.firstOrNull { it > current } ?: indexes.firstOrNull()
                                        else indexes.lastOrNull { it < current } ?: indexes.lastOrNull()
                                    if (target != null) coroutineScope.launch { listState.animateScrollToItem(target) }
                                }
                                AppOutlinedButton(shape = RoundedCornerShape(6.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Ivory, contentColor = AppPalette.Ink), onClick = { closeMenu(); onReconcile() }, enabled = !model.isArchived(account)) { Text(stringResource(R.string.reconcile_open)) }
                                AppOutlinedButton(shape = RoundedCornerShape(6.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Ivory, contentColor = AppPalette.Ink), onClick = { closeMenu(); model.forecastDraft = ForecastDraft(setOf(account)) },
                                    modifier = Modifier.testTag("forecast-open")) { Text(stringResource(R.string.forecast_title)) }
                                AppOutlinedButton(shape = RoundedCornerShape(6.dp), colors = ButtonDefaults.outlinedButtonColors(containerColor = AppPalette.Ivory, contentColor = AppPalette.Ink), onClick = { closeMenu(); showUpcoming = true }) { Text(stringResource(R.string.upcoming_open)) }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
        }
        HorizontalDivider(color = Color.White.copy(alpha = .8f))
        }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("operations-list"), state = listState,
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (visible.isEmpty()) item {
                Text(stringResource(R.string.operations_empty), modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
            items(visible, key = { it.id }) { row ->
                OperationCard(row, model.calendarToday, onEdit = { closeMenu(); onEdit(row.id) },
                    onToggle = { closeMenu(); onToggle(row.id) }, currencyCode = model.currencyCode(row.account), editable = model.canEditTransaction(row), pointingEnabled = !model.isArchived(row.account), model = model)
            }
        }
    }
}

@Composable
private fun HeaderActions(onInfo: () -> Unit, onNew: () -> Unit, enabled: Boolean = true) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val info = stringResource(R.string.balance_info)
        val add = stringResource(R.string.enter_transaction)
        IconButton(onClick = onInfo, modifier = Modifier.testTag("operations-info").semantics { contentDescription = info }) { Icon(painterResource(R.drawable.ic_ui_info), null) }
        IconButton(onClick = onNew, enabled = enabled, modifier = Modifier.testTag("operations-add").semantics { contentDescription = add }) {
            Box(Modifier.size(32.dp).background(AppPalette.Ivory, RoundedCornerShape(6.dp)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_ui_plus), null, Modifier.size(24.dp),
                    tint = if (enabled) AppPalette.Teal else AppPalette.Teal.copy(alpha = .4f))
            }
        }
    }
}

@Composable
private fun BalanceValue(label: Int, value: BigDecimal, modifier: Modifier, currencyCode: String = "EUR") {
    Column(modifier) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 18.sp), color = Color.White.copy(alpha = .9f))
        Text(money(value, currencyCode), style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, lineHeight = 28.sp),
            fontWeight = FontWeight.Bold)
    }
}

internal fun orderResource(order: TransactionOrder): Int = when (order) {
    TransactionOrder.ORIGINAL -> R.string.order_original
    TransactionOrder.NEWEST -> R.string.order_newest
    TransactionOrder.OLDEST -> R.string.order_oldest
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OperationCard(row: DemoTransaction, today: java.time.LocalDate, onEdit: () -> Unit, onToggle: () -> Unit, currencyCode: String = "EUR", editable: Boolean = true, pointingEnabled: Boolean = true, model: DemoViewModel) {
    val markLabel = stringResource(R.string.batch_mark)
    val density = LocalDensity.current
    var metadataHeight by remember { mutableIntStateOf(0) }
    var pointingHeight by remember { mutableIntStateOf(with(density) { 24.dp.roundToPx() }) }
    // Keep the existing card height but split the unused pointing-row space
    // above and below its visible content. Toggleable retains Compose's expanded
    // minimum touch target; the adjacent editable row owns its direct hit region.
    val visibleTail = maxOf(metadataHeight, pointingHeight)
    val shift = with(density) { ((48.dp.roundToPx() - visibleTail).coerceAtLeast(0) / 2f).toDp() }
    Card(enabled = editable, onClick = onEdit, modifier = Modifier.fillMaxWidth().testTag("operation-${row.id}"),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp + shift)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (model.markingMode) Row(Modifier.heightIn(min = 48.dp).testTag("marking-${row.id}")
                        .toggleable(value = row.marked, enabled = pointingEnabled, role = Role.Checkbox,
                            onValueChange = { model.markOperations(setOf(row.id), marked = it) }),
                        verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(row.marked, onCheckedChange = null)
                        Text(stringResource(R.string.batch_mark))
                    } else if (row.marked) Text("★", modifier = Modifier.semantics {
                        contentDescription = markLabel
                    })
                    CategoryIconStrip(model, row); RecurringBadge(row, today)
                }
                Text(OperationDates.display(row.date, LocalConfiguration.current.locales[0]),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp).clickable(enabled = editable, onClick = onEdit), verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(row.description, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 22.sp), modifier = Modifier.weight(1f))
                Text(money(row.amount, currencyCode), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 22.sp), textAlign = androidx.compose.ui.text.style.TextAlign.End, fontWeight = FontWeight.Bold, modifier = Modifier.widthIn(max = 200.dp),
                    color = if (row.amount.signum() < 0) Color(0xFF944C3C) else MaterialTheme.colorScheme.primary)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f).onSizeChanged { metadataHeight = it.height }) {
                    val categoryText = Splits.categorySummary(row)
                    Text(if (row.peerId != null) stringResource(R.string.transfer_linked) else "$categoryText · ${row.payment}", style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 20.sp))
                    if (row.originalAmount != null && row.originalCurrency != null) Text(money(row.originalAmount, row.originalCurrency), style = MaterialTheme.typography.bodySmall)
                    if (OperationDates.forOrdering(row.date) == null) Text(stringResource(R.string.date_needs_review),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                }
                Box(Modifier.testTag("pointing-${row.id}")
                    .toggleable(enabled = pointingEnabled, value = row.cleared, role = Role.Checkbox, onValueChange = { onToggle() })) {
                    Row(Modifier.onSizeChanged { pointingHeight = it.height },
                        verticalAlignment = Alignment.Top) {
                        Checkbox(enabled = pointingEnabled, checked = row.cleared, onCheckedChange = null, modifier = Modifier.size(24.dp))
                        Text(stringResource(if (row.cleared) R.string.marked else R.string.unmarked), style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 24.sp))
                    }
                }
            }
        }
    }
}
