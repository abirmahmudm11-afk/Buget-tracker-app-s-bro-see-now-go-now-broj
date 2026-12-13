package com.example.data

import android.content.Context
import com.example.model.AccountRecord
import com.example.model.AccountType
import com.example.model.BillingCycle
import com.example.model.BudgetRecord
import com.example.model.BudgetScope
import com.example.model.CategoryRecord
import com.example.model.SubscriptionRecord
import com.example.model.SubscriptionStatus
import com.example.model.TransactionRecord
import com.example.model.TransactionType
import com.example.model.UserProfileRecord
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class GuestLedgerStore private constructor(private val appContext: Context) {

    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val lock = Any()

    private val _profile = MutableStateFlow(loadProfile())
    private val _accounts = MutableStateFlow(loadAccounts())
    private val _transactions = MutableStateFlow(loadTransactions())
    private val _budgets = MutableStateFlow(loadBudgets())
    private val _categories = MutableStateFlow(loadCategories())
    private val _subscriptions = MutableStateFlow(loadSubscriptions())

    init {
        seedGlobalGuestPreviewOnce()
    }

    fun observeProfile(): Flow<UserProfileRecord?> = _profile.asStateFlow()
    fun observeAccounts(): Flow<List<AccountRecord>> = _accounts.asStateFlow()
    fun observeTransactions(): Flow<List<TransactionRecord>> =
        _transactions.map { list -> list.sortedByDescending { it.dateMillis } }
    fun observeBudgets(): Flow<List<BudgetRecord>> = _budgets.asStateFlow()
    fun observeCategories(): Flow<List<CategoryRecord>> = _categories.asStateFlow()
    fun observeSubscriptions(): Flow<List<SubscriptionRecord>> =
        _subscriptions.map { list -> list.sortedBy { it.nextBillingDateMillis } }

    fun ensureProfile(defaultProfile: UserProfileRecord) {
        synchronized(lock) {
            if (_profile.value == null) {
                val created = defaultProfile.copy(
                    userId = GUEST_UID,
                    profileName = defaultProfile.profileName.ifBlank { "Guest Preview" },
                    themeMode = ThemeMode.LIGHT,
                    isPreviewDataActive = _accounts.value.isNotEmpty() || _transactions.value.isNotEmpty(),
                )
                _profile.value = created
                saveProfile(created)
            }
        }
    }

    private fun seedGlobalGuestPreviewOnce() {
        if (prefs.getBoolean(KEY_GUEST_PREVIEW_SEEDED_V2, false)) return
        synchronized(lock) {
            val hasExistingUserRecords = _accounts.value.isNotEmpty() ||
                _transactions.value.isNotEmpty() ||
                _budgets.value.isNotEmpty() ||
                _subscriptions.value.isNotEmpty()
            if (!hasExistingUserRecords) {
                populatePreviewWorkspaceLocked(markOnboardingComplete = true)
            }
            prefs.edit().putBoolean(KEY_GUEST_PREVIEW_SEEDED_V2, true).apply()
        }
    }

    fun restoreGuestPreviewWorkspace() {
        synchronized(lock) {
            populatePreviewWorkspaceLocked(markOnboardingComplete = true)
        }
    }

    private fun populatePreviewWorkspaceLocked(markOnboardingComplete: Boolean) {
        val now = System.currentTimeMillis()
        val cal = java.util.Calendar.getInstance()
        val year = cal.get(java.util.Calendar.YEAR)
        val month = cal.get(java.util.Calendar.MONTH) + 1
        val dayMillis = 86_400_000L

        val existing = _profile.value
        val nextProfile = (existing ?: UserProfileRecord(userId = GUEST_UID)).copy(
            userId = GUEST_UID,
            profileName = existing?.profileName?.takeIf { it.isNotBlank() && it != "Guest" } ?: "Guest Preview",
            defaultCurrencyCode = existing?.defaultCurrencyCode?.ifBlank { "USD" } ?: "USD",
            selectedLanguage = existing?.selectedLanguage?.ifBlank { "English" } ?: "English",
            onboardingComplete = if (markOnboardingComplete) true else (existing?.onboardingComplete ?: true),
            isPreviewDataActive = true,
        )

        val previewAccounts = listOf(
            AccountRecord(
                id = "guest_prev_checking",
                name = "Everyday Checking",
                type = AccountType.BANK_ACCOUNT,
                institutionName = "Global Bank",
                currencyCode = nextProfile.defaultCurrencyCode,
                openingBalanceMinor = 420_000L,
                description = "Primary day-to-day spending & salary account",
            ),
            AccountRecord(
                id = "guest_prev_visa",
                name = "Sapphire Rewards",
                type = AccountType.CREDIT_CARD,
                institutionName = "Chase",
                cardNetwork = "Visa",
                lastFour = "4821",
                currencyCode = nextProfile.defaultCurrencyCode,
                openingBalanceMinor = 38_500L,
                creditLimitMinor = 500_000L,
                description = "Travel & dining rewards card",
            ),
            AccountRecord(
                id = "guest_prev_debit",
                name = "Multi-Currency Travel",
                type = AccountType.DEBIT_CARD,
                institutionName = "Wise",
                cardNetwork = "Mastercard",
                lastFour = "9014",
                currencyCode = nextProfile.defaultCurrencyCode,
                openingBalanceMinor = 145_000L,
                description = "Zero-FX debit card for trips & subscriptions",
            ),
        )

        val previewTransactions = listOf(
            TransactionRecord(
                id = "guest_tx_salary",
                type = TransactionType.INCOME,
                amountMinor = 365_000L,
                currencyCode = nextProfile.defaultCurrencyCode,
                accountId = "guest_prev_checking",
                categoryId = "cat_salary",
                description = "Monthly Payroll Deposit",
                merchant = "Direct Deposit",
                dateMillis = now - 6L * dayMillis,
                notes = "Sample income entry",
            ),
            TransactionRecord(
                id = "guest_tx_groceries",
                type = TransactionType.EXPENSE,
                amountMinor = 14_850L,
                currencyCode = nextProfile.defaultCurrencyCode,
                accountId = "guest_prev_visa",
                categoryId = "cat_groceries",
                description = "Weekly Fresh Groceries",
                merchant = "Fresh Market",
                dateMillis = now - 4L * dayMillis,
            ),
            TransactionRecord(
                id = "guest_tx_coffee",
                type = TransactionType.EXPENSE,
                amountMinor = 1_840L,
                currencyCode = nextProfile.defaultCurrencyCode,
                accountId = "guest_prev_visa",
                categoryId = "cat_dining",
                description = "Artisan Coffee & Lunch",
                merchant = "Roastery Cafe",
                dateMillis = now - 2L * dayMillis,
            ),
            TransactionRecord(
                id = "guest_tx_transit",
                type = TransactionType.EXPENSE,
                amountMinor = 4_200L,
                currencyCode = nextProfile.defaultCurrencyCode,
                accountId = "guest_prev_debit",
                categoryId = "cat_transport",
                description = "City Rail & Transit Pass",
                merchant = "Metro Transit",
                dateMillis = now - 2L * dayMillis,
            ),
            TransactionRecord(
                id = "guest_tx_cloud",
                type = TransactionType.EXPENSE,
                amountMinor = 6_490L,
                currencyCode = nextProfile.defaultCurrencyCode,
                accountId = "guest_prev_checking",
                categoryId = "cat_utilities",
                description = "Home Fiber & Mobile Plan",
                merchant = "FiberNet",
                dateMillis = now - 1L * dayMillis,
            ),
            TransactionRecord(
                id = "guest_tx_freelance",
                type = TransactionType.INCOME,
                amountMinor = 68_000L,
                currencyCode = nextProfile.defaultCurrencyCode,
                accountId = "guest_prev_checking",
                categoryId = "cat_freelance",
                description = "Design Sprint Consulting",
                merchant = "Studio Client",
                dateMillis = now - 1L * dayMillis,
            ),
        )

        val previewBudgets = listOf(
            BudgetRecord(
                id = "guest_bud_overall",
                name = "Monthly Target",
                scope = BudgetScope.OVERALL,
                categoryId = null,
                limitMinor = 220_000L,
                currencyCode = nextProfile.defaultCurrencyCode,
                year = year,
                month = month,
            ),
            BudgetRecord(
                id = "guest_bud_dining",
                name = "Dining & Coffee",
                scope = BudgetScope.CATEGORY,
                categoryId = "cat_dining",
                limitMinor = 35_000L,
                currencyCode = nextProfile.defaultCurrencyCode,
                year = year,
                month = month,
            ),
        )

        val previewSubs = listOf(
            SubscriptionRecord(
                id = "guest_sub_spotify",
                name = "Spotify Duo",
                merchant = "Spotify",
                amountMinor = 1_499L,
                currencyCode = nextProfile.defaultCurrencyCode,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingDateMillis = now + 4L * dayMillis,
                accountId = "guest_prev_visa",
                categoryId = "cat_utilities",
                status = SubscriptionStatus.ACTIVE,
                brandColorHex = "#1DB954",
            ),
            SubscriptionRecord(
                id = "guest_sub_icloud",
                name = "Cloud Storage 200GB",
                merchant = "Cloud+",
                amountMinor = 299L,
                currencyCode = nextProfile.defaultCurrencyCode,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingDateMillis = now + 6L * dayMillis,
                accountId = "guest_prev_debit",
                categoryId = "cat_utilities",
                status = SubscriptionStatus.ACTIVE,
                brandColorHex = "#0A84FF",
            ),
            SubscriptionRecord(
                id = "guest_sub_netflix",
                name = "Netflix 4K",
                merchant = "Netflix",
                amountMinor = 2_299L,
                currencyCode = nextProfile.defaultCurrencyCode,
                billingCycle = BillingCycle.MONTHLY,
                nextBillingDateMillis = now + 13L * dayMillis,
                accountId = "guest_prev_visa",
                categoryId = "cat_utilities",
                status = SubscriptionStatus.ACTIVE,
                brandColorHex = "#E50914",
            ),
        )

        _profile.value = nextProfile
        _accounts.value = previewAccounts
        _transactions.value = previewTransactions
        _budgets.value = previewBudgets
        _subscriptions.value = previewSubs
        saveProfile(nextProfile)
        saveAccounts(previewAccounts)
        saveTransactions(previewTransactions)
        saveBudgets(previewBudgets)
        saveSubscriptions(previewSubs)
    }

    fun updateProfileFields(updates: Map<String, Any>) {
        synchronized(lock) {
            val current = _profile.value ?: UserProfileRecord(
                userId = GUEST_UID,
                profileName = "Guest",
                themeMode = ThemeMode.LIGHT,
            )
            val nextTheme = (updates["themeMode"] as? String)?.let { raw ->
                enumValues<ThemeMode>().firstOrNull { it.name == raw }
            } ?: current.themeMode
            val updated = current.copy(
                profileName = (updates["profileName"] as? String) ?: current.profileName,
                defaultCurrencyCode = (updates["defaultCurrencyCode"] as? String) ?: current.defaultCurrencyCode,
                selectedLanguage = (updates["selectedLanguage"] as? String) ?: current.selectedLanguage,
                themeMode = nextTheme,
                onboardingComplete = (updates["onboardingComplete"] as? Boolean) ?: current.onboardingComplete,
                budgetAlertsEnabled = (updates["budgetAlertsEnabled"] as? Boolean) ?: current.budgetAlertsEnabled,
                weeklyDigestEnabled = (updates["weeklyDigestEnabled"] as? Boolean) ?: current.weeklyDigestEnabled,
                dailyReminderEnabled = (updates["dailyReminderEnabled"] as? Boolean) ?: current.dailyReminderEnabled,
                privacyHideBalances = (updates["privacyHideBalances"] as? Boolean) ?: current.privacyHideBalances,
                isPreviewDataActive = (updates["previewDataActive"] as? Boolean) ?: current.isPreviewDataActive,
            )
            _profile.value = updated
            saveProfile(updated)
        }
    }

    fun saveAccount(account: AccountRecord) {
        synchronized(lock) {
            val next = _accounts.value.filterNot { it.id == account.id } + account
            _accounts.value = next
            saveAccounts(next)
        }
    }

    fun toggleArchiveAccount(accountId: String, archived: Boolean) {
        synchronized(lock) {
            val next = _accounts.value.map { if (it.id == accountId) it.copy(isArchived = archived) else it }
            _accounts.value = next
            saveAccounts(next)
        }
    }

    fun deleteAccountCascade(accountId: String, linkedTransactionIds: List<String>) {
        synchronized(lock) {
            val linkedSet = linkedTransactionIds.toSet()
            val nextAccounts = _accounts.value.filterNot { it.id == accountId }
            val nextTxs = _transactions.value.filterNot {
                it.id in linkedSet || it.accountId == accountId || it.destinationAccountId == accountId
            }
            _accounts.value = nextAccounts
            _transactions.value = nextTxs
            saveAccounts(nextAccounts)
            saveTransactions(nextTxs)
        }
    }

    fun saveTransaction(tx: TransactionRecord) {
        synchronized(lock) {
            val next = _transactions.value.filterNot { it.id == tx.id } + tx
            _transactions.value = next
            saveTransactions(next)
        }
    }

    fun deleteTransaction(txId: String) {
        synchronized(lock) {
            val next = _transactions.value.filterNot { it.id == txId }
            _transactions.value = next
            saveTransactions(next)
        }
    }

    fun saveBudget(budget: BudgetRecord, replacingIds: List<String>) {
        synchronized(lock) {
            val removeSet = replacingIds.toSet() + budget.id
            val next = _budgets.value.filterNot { it.id in removeSet } + budget
            _budgets.value = next
            saveBudgets(next)
        }
    }

    fun deleteBudget(budgetId: String) {
        synchronized(lock) {
            val next = _budgets.value.filterNot { it.id == budgetId }
            _budgets.value = next
            saveBudgets(next)
        }
    }

    fun saveCategory(category: CategoryRecord) {
        synchronized(lock) {
            val next = _categories.value.filterNot { it.id == category.id } + category
            _categories.value = next
            saveCategories(next)
        }
    }

    fun saveSubscription(sub: SubscriptionRecord) {
        synchronized(lock) {
            val next = _subscriptions.value.filterNot { it.id == sub.id } + sub
            _subscriptions.value = next
            saveSubscriptions(next)
        }
    }

    fun deleteSubscription(subId: String) {
        synchronized(lock) {
            val next = _subscriptions.value.filterNot { it.id == subId }
            _subscriptions.value = next
            saveSubscriptions(next)
        }
    }

    fun commitBatchTransactions(transactions: List<TransactionRecord>) {
        synchronized(lock) {
            val incomingIds = transactions.map { it.id }.toSet()
            val next = _transactions.value.filterNot { it.id in incomingIds } + transactions
            _transactions.value = next
            saveTransactions(next)
        }
    }

    fun seedLedgerData(
        accounts: List<AccountRecord>,
        transactions: List<TransactionRecord>,
        budgets: List<BudgetRecord>,
        categories: List<CategoryRecord>,
        previewDataActive: Boolean,
    ) {
        synchronized(lock) {
            val catIds = categories.map { it.id }.toSet()
            val nextCats = _categories.value.filterNot { it.id in catIds } + categories
            val accIds = accounts.map { it.id }.toSet()
            val nextAccs = _accounts.value.filterNot { it.id in accIds } + accounts
            val txIds = transactions.map { it.id }.toSet()
            val nextTxs = _transactions.value.filterNot { it.id in txIds } + transactions
            val budIds = budgets.map { it.id }.toSet()
            val nextBuds = _budgets.value.filterNot { it.id in budIds } + budgets

            _categories.value = nextCats
            _accounts.value = nextAccs
            _transactions.value = nextTxs
            _budgets.value = nextBuds
            saveCategories(nextCats)
            saveAccounts(nextAccs)
            saveTransactions(nextTxs)
            saveBudgets(nextBuds)
            updateProfileFields(mapOf("previewDataActive" to previewDataActive))
        }
    }

    fun clearAllLedgerRecords() {
        synchronized(lock) {
            _accounts.value = emptyList()
            _transactions.value = emptyList()
            _budgets.value = emptyList()
            _subscriptions.value = emptyList()
            saveAccounts(emptyList())
            saveTransactions(emptyList())
            saveBudgets(emptyList())
            saveSubscriptions(emptyList())
            updateProfileFields(mapOf("previewDataActive" to false))
        }
    }

    private fun loadProfile(): UserProfileRecord? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val rawTheme = obj.optString("themeMode", ThemeMode.LIGHT.name)
            val theme = enumValues<ThemeMode>().firstOrNull { it.name == rawTheme } ?: ThemeMode.LIGHT
            UserProfileRecord(
                userId = obj.optString("userId", GUEST_UID),
                profileName = obj.optString("profileName", "Guest"),
                defaultCurrencyCode = obj.optString("defaultCurrencyCode", "USD"),
                selectedLanguage = obj.optString("selectedLanguage", "English"),
                themeMode = theme,
                onboardingComplete = obj.optBoolean("onboardingComplete", false),
                budgetAlertsEnabled = obj.optBoolean("budgetAlertsEnabled", true),
                weeklyDigestEnabled = obj.optBoolean("weeklyDigestEnabled", true),
                dailyReminderEnabled = obj.optBoolean("dailyReminderEnabled", false),
                privacyHideBalances = obj.optBoolean("privacyHideBalances", false),
                isPreviewDataActive = obj.optBoolean("previewDataActive", false),
            )
        }.getOrNull()
    }

    private fun saveProfile(profile: UserProfileRecord) {
        val obj = JSONObject().apply {
            put("userId", profile.userId)
            put("profileName", profile.profileName)
            put("defaultCurrencyCode", profile.defaultCurrencyCode)
            put("selectedLanguage", profile.selectedLanguage)
            put("themeMode", profile.themeMode.name)
            put("onboardingComplete", profile.onboardingComplete)
            put("budgetAlertsEnabled", profile.budgetAlertsEnabled)
            put("weeklyDigestEnabled", profile.weeklyDigestEnabled)
            put("dailyReminderEnabled", profile.dailyReminderEnabled)
            put("privacyHideBalances", profile.privacyHideBalances)
            put("previewDataActive", profile.isPreviewDataActive)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    private fun loadAccounts(): List<AccountRecord> {
        val raw = prefs.getString(KEY_ACCOUNTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val typeName = o.optString("type", AccountType.BANK_ACCOUNT.name)
                    val type = enumValues<AccountType>().firstOrNull { it.name == typeName } ?: AccountType.BANK_ACCOUNT
                    add(
                        AccountRecord(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            type = type,
                            institutionName = o.optString("institutionName", ""),
                            cardNetwork = o.optString("cardNetwork", ""),
                            lastFour = o.optString("lastFour", ""),
                            currencyCode = o.optString("currencyCode", "USD"),
                            openingBalanceMinor = o.optLong("openingBalanceMinor", 0L),
                            creditLimitMinor = if (o.has("creditLimitMinor") && !o.isNull("creditLimitMinor")) o.getLong("creditLimitMinor") else null,
                            description = o.optString("description", ""),
                            isArchived = o.optBoolean("isArchived", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveAccounts(list: List<AccountRecord>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("type", a.type.name)
                    put("institutionName", a.institutionName)
                    put("cardNetwork", a.cardNetwork)
                    put("lastFour", a.lastFour)
                    put("currencyCode", a.currencyCode)
                    put("openingBalanceMinor", a.openingBalanceMinor)
                    if (a.creditLimitMinor != null) put("creditLimitMinor", a.creditLimitMinor)
                    put("description", a.description)
                    put("isArchived", a.isArchived)
                }
            )
        }
        prefs.edit().putString(KEY_ACCOUNTS, arr.toString()).apply()
    }

    private fun loadTransactions(): List<TransactionRecord> {
        val raw = prefs.getString(KEY_TRANSACTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val typeName = o.optString("type", TransactionType.EXPENSE.name)
                    val type = enumValues<TransactionType>().firstOrNull { it.name == typeName } ?: TransactionType.EXPENSE
                    add(
                        TransactionRecord(
                            id = o.getString("id"),
                            type = type,
                            amountMinor = o.optLong("amountMinor", 1L),
                            currencyCode = o.optString("currencyCode", "USD"),
                            accountId = o.optString("accountId", ""),
                            destinationAccountId = o.optString("destinationAccountId", "").takeIf { it.isNotBlank() },
                            categoryId = o.optString("categoryId", "").takeIf { it.isNotBlank() },
                            description = o.optString("description", ""),
                            merchant = o.optString("merchant", ""),
                            dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                            notes = o.optString("notes", ""),
                            isCreditCardRepayment = o.optBoolean("isCreditCardRepayment", false),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveTransactions(list: List<TransactionRecord>) {
        val arr = JSONArray()
        list.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("type", t.type.name)
                    put("amountMinor", t.amountMinor)
                    put("currencyCode", t.currencyCode)
                    put("accountId", t.accountId)
                    if (!t.destinationAccountId.isNullOrBlank()) put("destinationAccountId", t.destinationAccountId)
                    if (!t.categoryId.isNullOrBlank()) put("categoryId", t.categoryId)
                    put("description", t.description)
                    put("merchant", t.merchant)
                    put("dateMillis", t.dateMillis)
                    put("notes", t.notes)
                    put("isCreditCardRepayment", t.isCreditCardRepayment)
                }
            )
        }
        prefs.edit().putString(KEY_TRANSACTIONS, arr.toString()).apply()
    }

    private fun loadBudgets(): List<BudgetRecord> {
        val raw = prefs.getString(KEY_BUDGETS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val scopeName = o.optString("scope", BudgetScope.OVERALL.name)
                    val scope = enumValues<BudgetScope>().firstOrNull { it.name == scopeName } ?: BudgetScope.OVERALL
                    add(
                        BudgetRecord(
                            id = o.getString("id"),
                            name = o.optString("name", "Budget"),
                            scope = scope,
                            categoryId = o.optString("categoryId", "").takeIf { it.isNotBlank() },
                            limitMinor = o.optLong("limitMinor", 0L),
                            currencyCode = o.optString("currencyCode", "USD"),
                            year = o.optInt("year", 2026),
                            month = o.optInt("month", 1),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveBudgets(list: List<BudgetRecord>) {
        val arr = JSONArray()
        list.forEach { b ->
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("scope", b.scope.name)
                    if (!b.categoryId.isNullOrBlank()) put("categoryId", b.categoryId)
                    put("limitMinor", b.limitMinor)
                    put("currencyCode", b.currencyCode)
                    put("year", b.year)
                    put("month", b.month)
                }
            )
        }
        prefs.edit().putString(KEY_BUDGETS, arr.toString()).apply()
    }

    private fun loadCategories(): List<CategoryRecord> {
        val raw = prefs.getString(KEY_CATEGORIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val typeName = o.optString("type", TransactionType.EXPENSE.name)
                    val type = enumValues<TransactionType>().firstOrNull { it.name == typeName } ?: TransactionType.EXPENSE
                    add(
                        CategoryRecord(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            type = type,
                            iconKey = o.optString("iconKey", "shopping"),
                            isDefault = o.optBoolean("isDefault", false),
                            isActive = o.optBoolean("isActive", true),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCategories(list: List<CategoryRecord>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.type.name)
                    put("iconKey", c.iconKey)
                    put("isDefault", c.isDefault)
                    put("isActive", c.isActive)
                }
            )
        }
        prefs.edit().putString(KEY_CATEGORIES, arr.toString()).apply()
    }

    private fun loadSubscriptions(): List<SubscriptionRecord> {
        val raw = prefs.getString(KEY_SUBSCRIPTIONS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cycleName = o.optString("billingCycle", BillingCycle.MONTHLY.name)
                    val cycle = enumValues<BillingCycle>().firstOrNull { it.name == cycleName } ?: BillingCycle.MONTHLY
                    val statusName = o.optString("status", SubscriptionStatus.ACTIVE.name)
                    val status = enumValues<SubscriptionStatus>().firstOrNull { it.name == statusName } ?: SubscriptionStatus.ACTIVE
                    add(
                        SubscriptionRecord(
                            id = o.getString("id"),
                            name = o.optString("name", ""),
                            merchant = o.optString("merchant", ""),
                            amountMinor = o.optLong("amountMinor", 0L),
                            currencyCode = o.optString("currencyCode", "USD"),
                            billingCycle = cycle,
                            nextBillingDateMillis = o.optLong("nextBillingDateMillis", System.currentTimeMillis()),
                            accountId = o.optString("accountId", ""),
                            categoryId = o.optString("categoryId", "").takeIf { it.isNotBlank() },
                            status = status,
                            remindDaysBefore = o.optInt("remindDaysBefore", 2),
                            notes = o.optString("notes", ""),
                            brandColorHex = o.optString("brandColorHex", "#0B4F8A"),
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveSubscriptions(list: List<SubscriptionRecord>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("name", s.name)
                    put("merchant", s.merchant)
                    put("amountMinor", s.amountMinor)
                    put("currencyCode", s.currencyCode)
                    put("billingCycle", s.billingCycle.name)
                    put("nextBillingDateMillis", s.nextBillingDateMillis)
                    put("accountId", s.accountId)
                    if (!s.categoryId.isNullOrBlank()) put("categoryId", s.categoryId)
                    put("status", s.status.name)
                    put("remindDaysBefore", s.remindDaysBefore)
                    put("notes", s.notes)
                    put("brandColorHex", s.brandColorHex)
                }
            )
        }
        prefs.edit().putString(KEY_SUBSCRIPTIONS, arr.toString()).apply()
    }

    companion object {
        const val GUEST_UID = "guest_local_user"
        private const val PREFS_NAME = "spendly_guest_ledger"
        private const val KEY_GUEST_ACTIVE = "guest_session_active"
        private const val KEY_GUEST_PREVIEW_SEEDED_V2 = "guest_preview_seeded_v2"
        private const val KEY_PROFILE = "guest_profile"
        private const val KEY_ACCOUNTS = "guest_accounts"
        private const val KEY_TRANSACTIONS = "guest_transactions"
        private const val KEY_BUDGETS = "guest_budgets"
        private const val KEY_CATEGORIES = "guest_categories"
        private const val KEY_SUBSCRIPTIONS = "guest_subscriptions"

        @Volatile
        private var instance: GuestLedgerStore? = null

        fun getInstance(context: Context): GuestLedgerStore {
            return instance ?: synchronized(this) {
                instance ?: GuestLedgerStore(context.applicationContext).also { instance = it }
            }
        }

        fun isGuestActive(context: Context): Boolean {
            return context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_GUEST_ACTIVE, false)
        }

        fun setGuestActive(context: Context, active: Boolean) {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_GUEST_ACTIVE, active)
                .apply()
        }

        internal fun resetForTests(context: Context) {
            synchronized(this) {
                context.applicationContext
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                    .commit()
                instance = null
            }
        }
    }
}
