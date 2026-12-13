package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MonthPeriod
import com.example.model.SortOption
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.ui.components.EmptyLedgerState
import com.example.ui.components.LedgerGroupCard
import com.example.ui.components.groupedTransactionItems
import com.example.ui.components.pressBounce
import com.example.ui.theme.MoneyHeroStyle
import com.example.ui.theme.MoneyRowStyle
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.util.ConversionResult
import com.example.util.DateFormatters
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState

@Composable
fun ActivityScreen(
    uiState: SpendlyUiState,
    onSearchChange: (String) -> Unit,
    onUpdateFilters: (
        period: MonthPeriod?,
        type: TransactionType?,
        accountId: String?,
        categoryId: String?,
        sort: SortOption,
    ) -> Unit,
    onClearFilters: () -> Unit,
    onAddTransaction: () -> Unit,
    onEditTransaction: (TransactionRecord) -> Unit,
    onDeleteTransaction: (TransactionRecord) -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val baseCode = uiState.defaultCurrencyCode
    val hide = uiState.privacyHideBalances

    var showSortMenu by remember { mutableStateOf(false) }
    var showAccountMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showMonthMenu by remember { mutableStateOf(false) }
    var selectedTxForDetail by remember { mutableStateOf<TransactionRecord?>(null) }
    var txPendingDelete by remember { mutableStateOf<TransactionRecord?>(null) }

    val filtered = remember(
        uiState.transactions,
        uiState.activitySearchQuery,
        uiState.activityFilterPeriod,
        uiState.activityFilterType,
        uiState.activityFilterAccountId,
        uiState.activityFilterCategoryId,
        uiState.activitySortOption,
    ) {
        val q = uiState.activitySearchQuery.trim().lowercase()
        val list = uiState.transactions.filter { tx ->
            val matchesQuery = q.isEmpty() ||
                tx.description.lowercase().contains(q) ||
                tx.merchant.lowercase().contains(q) ||
                tx.notes.lowercase().contains(q) ||
                (uiState.categoryById(tx.categoryId)?.name?.lowercase()?.contains(q) == true)
            val matchesPeriod = uiState.activityFilterPeriod == null ||
                DateFormatters.monthPeriodOf(tx.dateMillis) == uiState.activityFilterPeriod
            val matchesType = uiState.activityFilterType == null || tx.type == uiState.activityFilterType
            val matchesAccount = uiState.activityFilterAccountId == null ||
                tx.accountId == uiState.activityFilterAccountId ||
                tx.destinationAccountId == uiState.activityFilterAccountId
            val matchesCategory = uiState.activityFilterCategoryId == null ||
                tx.categoryId == uiState.activityFilterCategoryId
            matchesQuery && matchesPeriod && matchesType && matchesAccount && matchesCategory
        }

        when (uiState.activitySortOption) {
            SortOption.NEWEST -> list.sortedByDescending { it.dateMillis }
            SortOption.OLDEST -> list.sortedBy { it.dateMillis }
            SortOption.HIGHEST -> list.sortedByDescending { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: it.amountMinor }
            SortOption.LOWEST -> list.sortedBy { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: it.amountMinor }
        }
    }

    val filteredIncomeBase = remember(filtered, baseCode) {
        filtered.filter { it.type == TransactionType.INCOME }
            .sumOf { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L }
    }
    val filteredExpenseBase = remember(filtered, baseCode) {
        filtered.filter { it.type == TransactionType.EXPENSE }
            .sumOf { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L }
    }
    val filteredTransferBase = remember(filtered, baseCode) {
        filtered.filter { it.type == TransactionType.TRANSFER }
            .sumOf { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L }
    }
    val averageEntryBase = remember(filtered, baseCode) {
        if (filtered.isEmpty()) 0L
        else filtered.sumOf { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L } / filtered.size
    }
    val largestExpenseBase = remember(filtered, baseCode) {
        filtered.filter { it.type == TransactionType.EXPENSE }
            .maxOfOrNull { uiState.convertToBase(it.amountMinor, it.currencyCode) ?: 0L } ?: 0L
    }

    val groupedByDate = remember(filtered, uiState.activitySortOption) {
        if (uiState.activitySortOption == SortOption.NEWEST || uiState.activitySortOption == SortOption.OLDEST) {
            filtered.groupBy { DateFormatters.formatDateGroupHeader(it.dateMillis) }
        } else {
            mapOf("Sorted results (${filtered.size})" to filtered)
        }
    }

    val hasActiveFilter = uiState.activityFilterPeriod != null ||
        uiState.activityFilterType != null ||
        uiState.activityFilterAccountId != null ||
        uiState.activityFilterCategoryId != null ||
        uiState.activitySearchQuery.isNotBlank()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isListDetail = maxWidth >= 840.dp

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = if (isListDetail) 1180.dp else 860.dp)
                    .fillMaxSize()
                    .padding(horizontal = if (isListDetail) 20.dp else 0.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("activity_list"),
                    contentPadding = PaddingValues(
                        start = if (isListDetail) 0.dp else 16.dp,
                        end = if (isListDetail) 0.dp else 16.dp,
                        top = 14.dp,
                        bottom = 92.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "activity_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Activity", style = MaterialTheme.typography.headlineMedium)
                                Text(
                                    text = "${filtered.size} ${if (filtered.size == 1) "entry" else "entries"} in ledger",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (hasActiveFilter) {
                                TextButton(
                                    onClick = onClearFilters,
                                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("activity_clear_filters"),
                                ) {
                                    Text("Reset all")
                                }
                            }
                        }
                    }

                    if (filtered.isNotEmpty()) {
                        val netFiltered = filteredIncomeBase - filteredExpenseBase
                        val totalFlow = (filteredIncomeBase + filteredExpenseBase + filteredTransferBase).coerceAtLeast(1L)
                        item(key = "activity_summary_strip") {
                            LedgerGroupCard {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                "INFLOW",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = if (hide) "••••" else MoneyFormatter.formatMinor(filteredIncomeBase, baseCode),
                                                style = MoneyRowStyle.copy(fontSize = 13.5.sp),
                                                color = semantic.income,
                                                maxLines = 1,
                                            )
                                        }
                                        VerticalDivider(
                                            modifier = Modifier.height(34.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                "OUTFLOW",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = if (hide) "••••" else MoneyFormatter.formatMinor(filteredExpenseBase, baseCode),
                                                style = MoneyRowStyle.copy(fontSize = 13.5.sp),
                                                color = semantic.expense,
                                                maxLines = 1,
                                            )
                                        }
                                        VerticalDivider(
                                            modifier = Modifier.height(34.dp),
                                            thickness = 0.5.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Text(
                                                "NET FLOW",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 0.9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = if (hide) "••••" else MoneyFormatter.formatMinor(netFiltered, baseCode, showPositivePlus = true),
                                                style = MoneyRowStyle.copy(fontSize = 13.5.sp, fontWeight = FontWeight.Bold),
                                                color = if (netFiltered >= 0L) semantic.income else semantic.expense,
                                                maxLines = 1,
                                            )
                                        }
                                    }

                                    // Proportional flow composition bar (Income / Expense / Transfer)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp)
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (filteredIncomeBase > 0L) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((filteredIncomeBase.toFloat() / totalFlow.toFloat()).coerceAtLeast(0.04f))
                                                    .fillMaxHeight()
                                                    .background(semantic.income),
                                            )
                                        }
                                        if (filteredExpenseBase > 0L) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((filteredExpenseBase.toFloat() / totalFlow.toFloat()).coerceAtLeast(0.04f))
                                                    .fillMaxHeight()
                                                    .background(semantic.expense),
                                            )
                                        }
                                        if (filteredTransferBase > 0L) {
                                            Box(
                                                modifier = Modifier
                                                    .weight((filteredTransferBase.toFloat() / totalFlow.toFloat()).coerceAtLeast(0.04f))
                                                    .fillMaxHeight()
                                                    .background(semantic.transfer),
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = if (hide) "Avg entry ••••" else "Avg entry ${MoneyFormatter.formatMinor(averageEntryBase, baseCode)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = if (hide) "Max outflow ••••"
                                            else if (largestExpenseBase > 0L) "Largest outflow ${MoneyFormatter.formatMinor(largestExpenseBase, baseCode)}"
                                            else "${filtered.size} entries",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "activity_search") {
                        OutlinedTextField(
                            value = uiState.activitySearchQuery,
                            onValueChange = onSearchChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("activity_search_input"),
                            placeholder = { Text("Search merchant, note, or category") },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            trailingIcon = {
                                if (uiState.activitySearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(SpendlyTokens.InputRadius),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedBorderColor = semantic.surfaceBorder,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                        )
                    }

                    item(key = "activity_filter_chips") {
                        val chipColors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        val chipBorder = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = false,
                            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                        )
                        val chipShape = RoundedCornerShape(10.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box {
                                FilterChip(
                                    selected = uiState.activityFilterPeriod != null,
                                    onClick = { showMonthMenu = true },
                                    label = {
                                        Text(
                                            uiState.activityFilterPeriod?.let { DateFormatters.formatShortMonth(it) }
                                                ?: "All Months"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.FilterList, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    shape = chipShape,
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("filter_month_chip"),
                                )
                                DropdownMenu(expanded = showMonthMenu, onDismissRequest = { showMonthMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("All Months") },
                                        onClick = {
                                            onUpdateFilters(null, uiState.activityFilterType, uiState.activityFilterAccountId, uiState.activityFilterCategoryId, uiState.activitySortOption)
                                            showMonthMenu = false
                                        },
                                    )
                                    uiState.availablePeriods.forEach { p ->
                                        DropdownMenuItem(
                                            text = { Text(DateFormatters.formatMonthPeriod(p)) },
                                            onClick = {
                                                onUpdateFilters(p, uiState.activityFilterType, uiState.activityFilterAccountId, uiState.activityFilterCategoryId, uiState.activitySortOption)
                                                showMonthMenu = false
                                            },
                                        )
                                    }
                                }
                            }

                            TransactionType.entries.forEach { type ->
                                val active = uiState.activityFilterType == type
                                FilterChip(
                                    selected = active,
                                    onClick = {
                                        onUpdateFilters(
                                            uiState.activityFilterPeriod,
                                            if (active) null else type,
                                            uiState.activityFilterAccountId,
                                            uiState.activityFilterCategoryId,
                                            uiState.activitySortOption,
                                        )
                                    },
                                    label = { Text(type.label) },
                                    shape = chipShape,
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("filter_type_${type.name.lowercase()}"),
                                )
                            }

                            Box {
                                val selectedAcc = uiState.activityFilterAccountId?.let { uiState.accountById(it) }
                                FilterChip(
                                    selected = selectedAcc != null,
                                    onClick = { showAccountMenu = true },
                                    label = { Text(selectedAcc?.name ?: "Account") },
                                    shape = chipShape,
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("filter_account_chip"),
                                )
                                DropdownMenu(expanded = showAccountMenu, onDismissRequest = { showAccountMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("All Accounts") },
                                        onClick = {
                                            onUpdateFilters(uiState.activityFilterPeriod, uiState.activityFilterType, null, uiState.activityFilterCategoryId, uiState.activitySortOption)
                                            showAccountMenu = false
                                        },
                                    )
                                    uiState.accounts.forEach { acc ->
                                        DropdownMenuItem(
                                            text = { Text(acc.name) },
                                            onClick = {
                                                onUpdateFilters(uiState.activityFilterPeriod, uiState.activityFilterType, acc.id, uiState.activityFilterCategoryId, uiState.activitySortOption)
                                                showAccountMenu = false
                                            },
                                        )
                                    }
                                }
                            }

                            Box {
                                val selectedCat = uiState.categoryById(uiState.activityFilterCategoryId)
                                FilterChip(
                                    selected = selectedCat != null,
                                    onClick = { showCategoryMenu = true },
                                    label = { Text(selectedCat?.name ?: "Category") },
                                    shape = chipShape,
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("filter_category_chip"),
                                )
                                DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text("All Categories") },
                                        onClick = {
                                            onUpdateFilters(uiState.activityFilterPeriod, uiState.activityFilterType, uiState.activityFilterAccountId, null, uiState.activitySortOption)
                                            showCategoryMenu = false
                                        },
                                    )
                                    uiState.categories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat.name) },
                                            onClick = {
                                                onUpdateFilters(uiState.activityFilterPeriod, uiState.activityFilterType, uiState.activityFilterAccountId, cat.id, uiState.activitySortOption)
                                                showCategoryMenu = false
                                            },
                                        )
                                    }
                                }
                            }

                            Box {
                                FilterChip(
                                    selected = uiState.activitySortOption != SortOption.NEWEST,
                                    onClick = { showSortMenu = true },
                                    label = { Text("Sort: ${uiState.activitySortOption.label}") },
                                    leadingIcon = { Icon(Icons.Rounded.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    shape = chipShape,
                                    colors = chipColors,
                                    border = chipBorder,
                                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("filter_sort_chip"),
                                )
                                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                    SortOption.entries.forEach { opt ->
                                        DropdownMenuItem(
                                            text = { Text(opt.label) },
                                            onClick = {
                                                onUpdateFilters(uiState.activityFilterPeriod, uiState.activityFilterType, uiState.activityFilterAccountId, uiState.activityFilterCategoryId, opt)
                                                showSortMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "activity_empty") {
                            EmptyLedgerState(
                                title = if (hasActiveFilter) "No matching transactions" else "No activity recorded yet",
                                subtitle = if (hasActiveFilter) {
                                    "Try clearing filters or broadening your search term."
                                } else {
                                    "Record an expense, income, or transfer to track cash flow."
                                },
                                actionLabel = if (hasActiveFilter) "Clear Filters" else "Add Transaction",
                                onActionClick = { if (hasActiveFilter) onClearFilters() else onAddTransaction() },
                            )
                        }
                    } else {
                        groupedTransactionItems(
                            groupedByDate = groupedByDate,
                            categoryLookup = uiState::categoryById,
                            accountLookup = uiState::accountById,
                            defaultCurrencyCode = baseCode,
                            convertToBase = uiState::convertToBase,
                            hideBalances = hide,
                            onTransactionClick = { selectedTxForDetail = it },
                        )
                    }

                    item(key = "activity_bottom_spacer") { Spacer(Modifier.height(16.dp)) }
                }

                if (isListDetail) {
                    Column(
                        modifier = Modifier
                            .width(348.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 14.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val activeTx = selectedTxForDetail
                        if (activeTx != null) {
                            LedgerGroupCard {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "ENTRY INSPECTOR",
                                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                        IconButton(
                                            onClick = { selectedTxForDetail = null },
                                            modifier = Modifier.size(32.dp),
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Close inspector",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    TransactionDetailContent(
                                        transaction = activeTx,
                                        uiState = uiState,
                                        onEdit = {
                                            selectedTxForDetail = null
                                            onEditTransaction(activeTx)
                                        },
                                        onRequestDelete = {
                                            selectedTxForDetail = null
                                            txPendingDelete = activeTx
                                        },
                                    )
                                }
                            }
                        } else {
                            LedgerGroupCard {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Surface(
                                        modifier = Modifier.size(44.dp),
                                        shape = RoundedCornerShape(11.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.ReceiptLong,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Ledger Inspector",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = "Select any entry in the ledger to inspect currency conversions, notes, and edit or remove it.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                    val netFiltered = filteredIncomeBase - filteredExpenseBase
                                    DetailKeyValue(
                                        "Net filtered flow",
                                        if (hide) "••••" else MoneyFormatter.formatMinor(netFiltered, baseCode, showPositivePlus = true),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddTransaction,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(14.dp),
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .pressBounce(pressScale = 0.88f)
                .testTag("nav_add_button"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add transaction")
        }

        if (!isListDetail) {
            selectedTxForDetail?.let { tx ->
                TransactionDetailSheet(
                    transaction = tx,
                    uiState = uiState,
                    onDismiss = { selectedTxForDetail = null },
                    onEdit = {
                        selectedTxForDetail = null
                        onEditTransaction(tx)
                    },
                    onRequestDelete = {
                        selectedTxForDetail = null
                        txPendingDelete = tx
                    },
                )
            }
        }
    }

    txPendingDelete?.let { tx ->
        AlertDialog(
            onDismissRequest = { txPendingDelete = null },
            title = { Text("Delete Transaction?") },
            text = {
                Text(
                    "Remove \"${tx.description}\" (${MoneyFormatter.formatMinor(tx.amountMinor, tx.currencyCode)})? Account balances and budgets recalculate immediately."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTransaction(tx)
                        txPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.pressBounce(pressScale = 0.94f).testTag("confirm_delete_tx_button"),
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { txPendingDelete = null },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.pressBounce(pressScale = 0.94f),
                ) {
                    Text("Cancel")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
    transaction: TransactionRecord,
    uiState: SpendlyUiState,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            TransactionDetailContent(
                transaction = transaction,
                uiState = uiState,
                onEdit = onEdit,
                onRequestDelete = onRequestDelete,
            )
        }
    }
}

@Composable
private fun TransactionDetailContent(
    transaction: TransactionRecord,
    uiState: SpendlyUiState,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val acc = uiState.accountById(transaction.accountId)
    val dest = transaction.destinationAccountId?.let { uiState.accountById(it) }
    val cat = uiState.categoryById(transaction.categoryId)
    val conversion = MoneyFormatter.convertMinor(
        transaction.amountMinor,
        transaction.currencyCode,
        uiState.defaultCurrencyCode,
    )
    val (typeTint, typeBg) = when (transaction.type) {
        TransactionType.EXPENSE -> semantic.expense to semantic.expenseContainer
        TransactionType.INCOME -> semantic.income to semantic.incomeContainer
        TransactionType.TRANSFER -> semantic.transfer to semantic.transferContainer
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            shape = RoundedCornerShape(SpendlyTokens.CardRadius),
            color = typeBg.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, typeTint.copy(alpha = 0.24f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = transaction.type.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.9.sp),
                        color = typeTint,
                    )
                    Text(
                        text = DateFormatters.formatDateGroupHeader(transaction.dateMillis),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = MoneyFormatter.formatMinor(transaction.amountMinor, transaction.currencyCode),
                    style = MoneyHeroStyle,
                    color = typeTint,
                )
                if (transaction.currencyCode != uiState.defaultCurrencyCode) {
                    val convText = when (conversion) {
                        is ConversionResult.Available ->
                            "≈ ${MoneyFormatter.formatMinor(conversion.convertedMinor, conversion.baseCurrencyCode)} (1 ${transaction.currencyCode} = ${conversion.rateText} ${conversion.baseCurrencyCode})"
                        is ConversionResult.Unavailable -> conversion.reason
                    }
                    Text(
                        text = convText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(SpendlyTokens.CardRadius),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, semantic.surfaceBorder),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DetailKeyValue("Description", transaction.description.ifBlank { "—" })
                if (transaction.merchant.isNotBlank()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    DetailKeyValue("Merchant", transaction.merchant)
                }
                HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                if (transaction.type == TransactionType.TRANSFER) {
                    DetailKeyValue("From account", acc?.name ?: "Account")
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    DetailKeyValue("To account", dest?.name ?: "Account")
                    if (transaction.isCreditCardRepayment) {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        DetailKeyValue("Accounting", "Credit card repayment (excluded from spend)")
                    }
                } else {
                    DetailKeyValue("Category", cat?.name ?: "Uncategorized")
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    DetailKeyValue("Account", acc?.name ?: "Account")
                }
                if (transaction.notes.isNotBlank()) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    DetailKeyValue("Notes", transaction.notes)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = onRequestDelete,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .pressBounce(pressScale = 0.95f)
                    .testTag("tx_detail_delete_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = semantic.expenseContainer.copy(alpha = 0.4f),
                    contentColor = MaterialTheme.colorScheme.error,
                ),
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.padding(4.dp))
                Text("Delete")
            }

            Button(
                onClick = onEdit,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .pressBounce(pressScale = 0.95f)
                    .testTag("tx_detail_edit_button"),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.padding(4.dp))
                Text("Edit")
            }
        }
    }
}

@Composable
private fun DetailKeyValue(key: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f),
        )
    }
}
