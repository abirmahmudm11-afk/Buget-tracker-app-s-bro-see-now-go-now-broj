package com.example.billing

import android.content.Context
import com.example.ai.AiPersona
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Tracks how many times the On-Device Spendly AI has reminded a non-Pro user about Spendly Pro.
 * Strictly capped at [maxReminders] (3..4, configurable from Admin Console) so after dismissal
 * the app runs permanently in distraction-free Free Mode without spamming the user.
 */
object ProNudgeStore {
    private const val PREFS_NAME = "spendly_pro_nudge_prefs"
    private const val KEY_DISMISSED_COUNT = "pro_nudge_dismissed_count"

    private val _version = MutableStateFlow(0)
    val version: StateFlow<Int> = _version.asStateFlow()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun dismissCount(context: Context): Int =
        prefs(context).getInt(KEY_DISMISSED_COUNT, 0).coerceAtLeast(0)

    fun clampedCap(maxReminders: Int): Int = maxReminders.coerceIn(3, 4)

    fun remainingReminders(context: Context, maxReminders: Int = 4): Int {
        val cap = clampedCap(maxReminders)
        return (cap - dismissCount(context)).coerceAtLeast(0)
    }

    fun shouldShowAiReminder(
        context: Context,
        isProActive: Boolean,
        maxReminders: Int = 4,
    ): Boolean {
        if (isProActive) return false
        return remainingReminders(context, maxReminders) > 0
    }

    fun recordReminderDismissed(context: Context, maxReminders: Int = 4): Int {
        val cap = clampedCap(maxReminders)
        val next = (dismissCount(context) + 1).coerceAtMost(cap)
        prefs(context).edit().putInt(KEY_DISMISSED_COUNT, next).apply()
        _version.update { it + 1 }
        return next
    }

    fun resetForTests(context: Context) {
        prefs(context).edit().clear().apply()
        _version.update { it + 1 }
    }

    fun buildPersonaNudgeCopy(
        persona: AiPersona,
        dismissedSoFar: Int,
        maxReminders: Int,
        isBangla: Boolean,
    ): Pair<String, String> {
        val cap = clampedCap(maxReminders)
        val step = (dismissedSoFar + 1).coerceIn(1, cap)
        val remainingText = "AI Reminder $step of $cap"
        val body = if (isBangla) {
            when (persona) {
                AiPersona.STRICT_MOM ->
                    "মা বলছে: চাইলে Spendly Pro নিতে পারো—আনলিমিটেড AI আর লাক্সারি কার্ড আনলক হবে। না চাইলে × চাপো, ফ্রি মোডে সব চলবে ($remainingText)।"
                AiPersona.BUSINESS_PARTNER ->
                    "CFO নোট: Pro নিলে আনলিমিটেড AI অডিট ও প্রো কার্ড ভল্ট খুলবে। এখন না চাইলে × চাপো—ফ্রি প্ল্যানে নির্বিঘ্নে কাজ চলবে ($remainingText)।"
                AiPersona.BEST_FRIEND ->
                    "দোস্ত শোন: Spendly Pro-তে আনলিমিটেড AI আর মেটালিক কার্ড আছে! না চাইলে × দাও—ফ্রিতে সব ফিচার চালু থাকবে ($remainingText)।"
                AiPersona.WEALTH_COACH ->
                    "কোচ টিপস: Pro-তে আনলিমিটেড স্মার্ট অ্যানালাইসিস পাবে। প্রস্তুত না হলে × চাপো—ফ্রি মোডে সম্পূর্ণ ট্র্যাকিং চলবে ($remainingText)।"
            }
        } else {
            when (persona) {
                AiPersona.STRICT_MOM ->
                    "Strict Mom note: Spendly Pro unlocks unlimited AI talks & titanium cards. Tap × anytime to keep cruising free ($remainingText)."
                AiPersona.BUSINESS_PARTNER ->
                    "Partner note: Spendly Pro unlocks unlimited deep P&L audits & Pro card finishes. Dismiss with × to stay in Free Mode ($remainingText)."
                AiPersona.BEST_FRIEND ->
                    "Quick nudge: Pro gives you unlimited AI Partner chats & custom 3D finishes—or tap × and enjoy Free Mode forever ($remainingText)."
                AiPersona.WEALTH_COACH ->
                    "Coach tip: Unlock unlimited On-Device AI coaching with Spendly Pro whenever ready, or close with × ($remainingText)."
            }
        }
        return remainingText to body
    }
}
