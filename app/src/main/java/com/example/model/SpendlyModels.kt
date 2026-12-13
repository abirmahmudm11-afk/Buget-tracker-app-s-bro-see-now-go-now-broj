package com.example.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.example.ui.theme.ThemeMode
import java.util.Calendar

enum class AccountType(
    val displayName: String,
    val isLiability: Boolean = false,
    val supportsCardDetails: Boolean = false,
) {
    BANK_ACCOUNT("Bank Account", isLiability = false, supportsCardDetails = false),
    DEBIT_CARD("Debit Card", isLiability = false, supportsCardDetails = true),
    CREDIT_CARD("Credit Card", isLiability = true, supportsCardDetails = true),
    PREPAID_CARD("Prepaid Card", isLiability = false, supportsCardDetails = true),
    CASH_WALLET("Cash Wallet", isLiability = false, supportsCardDetails = false),
    DIGITAL_WALLET("Digital Wallet", isLiability = false, supportsCardDetails = false),
    SAVINGS_ACCOUNT("Savings Account", isLiability = false, supportsCardDetails = false),
    CUSTOM("Custom Account", isLiability = false, supportsCardDetails = false),
}

enum class TransactionType(val label: String) {
    EXPENSE("Expense"),
    INCOME("Income"),
    TRANSFER("Transfer"),
}

enum class HomeTransactionFilter(val label: String) {
    ALL("All"),
    INCOME("Income"),
    EXPENSE("Expense"),
}

enum class BudgetScope(val label: String) {
    OVERALL("Overall Monthly"),
    CATEGORY("Category Budget"),
}

enum class SortOption(val label: String) {
    NEWEST("Newest"),
    OLDEST("Oldest"),
    HIGHEST("Highest Amount"),
    LOWEST("Lowest Amount"),
}

enum class ReportPeriod(val label: String, val monthsCount: Int) {
    THIS_MONTH("This Month", 1),
    LAST_MONTH("Last Month", 1),
    LAST_3_MONTHS("Last 3 Months", 3),
}

enum class BillingCycle(
    val label: String,
    val shortLabel: String,
    val monthlyMultiplier: Double,
) {
    WEEKLY("Weekly", "/wk", 52.0 / 12.0),
    MONTHLY("Monthly", "/mo", 1.0),
    QUARTERLY("Quarterly", "/qtr", 1.0 / 3.0),
    YEARLY("Yearly", "/yr", 1.0 / 12.0),
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
}

@Immutable
data class CurrencySpec(
    val code: String,
    val symbol: String,
    val displayName: String,
    val minorDecimals: Int = 2,
    val rateToUsd: Double? = null,
    val rateSource: String? = null,
    val rateDate: String? = null,
)

@Immutable
@Keep
data class UserProfileRecord(
    val userId: String = "",
    val profileName: String = "Spendly User",
    val defaultCurrencyCode: String = "USD",
    val selectedLanguage: String = "English",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val onboardingComplete: Boolean = false,
    val budgetAlertsEnabled: Boolean = true,
    val weeklyDigestEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val privacyHideBalances: Boolean = false,
    val isPreviewDataActive: Boolean = false,
)

@Immutable
@Keep
data class AccountRecord(
    val id: String = "",
    val name: String = "",
    val type: AccountType = AccountType.BANK_ACCOUNT,
    val institutionName: String = "",
    val cardNetwork: String = "",
    val lastFour: String = "",
    val currencyCode: String = "USD",
    val openingBalanceMinor: Long = 0L,
    val creditLimitMinor: Long? = null,
    val description: String = "",
    val isArchived: Boolean = false,
)

@Immutable
@Keep
data class CategoryRecord(
    val id: String = "",
    val name: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val iconKey: String = "shopping",
    val isDefault: Boolean = true,
    val isActive: Boolean = true,
)

@Immutable
@Keep
data class TransactionRecord(
    val id: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val amountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val accountId: String = "",
    val destinationAccountId: String? = null,
    val categoryId: String? = null,
    val description: String = "",
    val merchant: String = "",
    val dateMillis: Long = 0L,
    val notes: String = "",
    val isCreditCardRepayment: Boolean = false,
)

@Immutable
@Keep
data class BudgetRecord(
    val id: String = "",
    val name: String = "",
    val scope: BudgetScope = BudgetScope.OVERALL,
    val categoryId: String? = null,
    val limitMinor: Long = 0L,
    val currencyCode: String = "USD",
    val year: Int = 2026,
    val month: Int = 11, // 1..12
)

@Immutable
data class MonthPeriod(
    val year: Int,
    val month: Int, // 1..12
) {
    companion object {
        fun current(): MonthPeriod {
            val cal = Calendar.getInstance()
            return MonthPeriod(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
            )
        }
    }
}

@Immutable
data class AccountSummary(
    val account: AccountRecord,
    val calculatedBalanceMinor: Long,
    val convertedBaseMinor: Long?,
    val transactionCount: Int,
)

@Immutable
data class BudgetSummary(
    val budget: BudgetRecord,
    val category: CategoryRecord?,
    val spentMinor: Long,
    val remainingMinor: Long,
    val progress: Float,
) {
    val isOverspent: Boolean get() = spentMinor > budget.limitMinor
    val isNearLimit: Boolean get() = !isOverspent && progress >= 0.85f
}

data class CsvImportRow(
    val rowNumber: Int,
    val dateText: String,
    val parsedDateMillis: Long?,
    val description: String,
    val amountText: String,
    val parsedAmountMinor: Long?,
    val type: TransactionType,
    val categoryId: String,
    val isDuplicate: Boolean,
    val errorMessage: String? = null,
)

@Immutable
@Keep
data class SubscriptionRecord(
    val id: String = "",
    val name: String = "",
    val merchant: String = "",
    val amountMinor: Long = 0L,
    val currencyCode: String = "USD",
    val billingCycle: BillingCycle = BillingCycle.MONTHLY,
    val nextBillingDateMillis: Long = System.currentTimeMillis(),
    val accountId: String = "",
    val categoryId: String? = null,
    val status: SubscriptionStatus = SubscriptionStatus.ACTIVE,
    val remindDaysBefore: Int = 2,
    val notes: String = "",
    val brandColorHex: String = "#0B4F8A",
)

@Immutable
@Keep
data class PublicAppConfig(
    val announcementEnabled: Boolean = false,
    val announcementTitle: String = "",
    val announcementBody: String = "",
    val guestModeEnabled: Boolean = true,
    val freeDailyAiLimit: Int = 8,
    val proReminderMaxCount: Int = 4,
    val walletBridgeEnabled: Boolean = true,
    val subscriptionsFeatureEnabled: Boolean = true,
    val updatedBy: String = "",
)

@Immutable
@Keep
data class AdminConfigRecord(
    val adminEmails: List<String> = listOf(AdminPolicy.PRIMARY_ADMIN_EMAIL),
    val auditNote: String = "",
    val updatedBy: String = "",
)

object AdminPolicy {
    const val PRIMARY_ADMIN_EMAIL = "abirmahmudm11@gmail.com"

    fun normalizeEmail(email: String?): String = email?.trim()?.lowercase() ?: ""

    fun isAuthorizedAdmin(
        email: String?,
        isEmailVerified: Boolean,
        isGuestMode: Boolean,
        dynamicAdminEmails: List<String> = emptyList(),
    ): Boolean {
        if (isGuestMode || !isEmailVerified) return false
        val normalized = normalizeEmail(email)
        if (normalized.isBlank()) return false
        if (normalized == PRIMARY_ADMIN_EMAIL) return true
        return dynamicAdminEmails.any { normalizeEmail(it) == normalized }
    }
}
