package com.example.ai

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.viewmodel.SpendlyUiState
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AiGenerationState {
    data object Idle : AiGenerationState
    data object Loading : AiGenerationState
    data class Streaming(val rawChars: Int) : AiGenerationState
    data object Success : AiGenerationState
    data class Error(val message: String) : AiGenerationState
}

sealed interface AiAuditState {
    data object Idle : AiAuditState
    data object Loading : AiAuditState
    data class Success(
        val persona: AiPersona,
        val mood: AiConversationMood,
        val result: AiStructuredReply,
        val generatedAtMillis: Long = System.currentTimeMillis(),
    ) : AiAuditState
    data class Error(val message: String) : AiAuditState
}

@Immutable
data class SpendlyAiUiState(
    val selectedPersona: AiPersona = AiPersona.BUSINESS_PARTNER,
    val selectedMood: AiConversationMood = AiConversationMood.HUMAN_CHAT,
    val selectedLanguage: AiResponseLanguage = AiResponseLanguage.AUTO,
    val messages: List<AiChatMessage> = emptyList(),
    val generationState: AiGenerationState = AiGenerationState.Idle,
    val auditState: AiAuditState = AiAuditState.Idle,
    val quotaState: AiQuotaState = AiQuotaState(),
    val lastFailedPrompt: String? = null,
    val lastDiagnostics: AiEngineDiagnostics? = null,
)

class SpendlyAiViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private var conversationMemory = AiConversationMemory()

    private val _uiState = MutableStateFlow(
        SpendlyAiUiState(
            quotaState = AiUsageQuotaStore.readState(application, isProActive = false),
        ),
    )
    val uiState: StateFlow<SpendlyAiUiState> = _uiState.asStateFlow()

    fun syncProStatus(isProActive: Boolean, freeDailyAiLimit: Int = AiQuotaState.FREE_DAILY_AI_LIMIT) {
        val updatedQuota = AiUsageQuotaStore.readState(
            context = getApplication(),
            isProActive = isProActive,
            dailyFreeLimit = freeDailyAiLimit,
        )
        _uiState.update { it.copy(quotaState = updatedQuota) }
    }

    fun selectPersona(persona: AiPersona) {
        _uiState.update {
            it.copy(
                selectedPersona = persona,
                generationState = AiGenerationState.Idle,
            )
        }
    }

    fun selectMood(mood: AiConversationMood) {
        _uiState.update { it.copy(selectedMood = mood) }
    }

    fun selectLanguage(language: AiResponseLanguage) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun clearHistory() {
        conversationMemory = AiConversationMemory()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                generationState = AiGenerationState.Idle,
                lastFailedPrompt = null,
                lastDiagnostics = null,
            )
        }
    }

    fun markActionExecuted(messageId: String) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { msg ->
                    if (msg.id == messageId) msg.copy(actionExecuted = true) else msg
                },
            )
        }
    }

    fun retryLastPrompt(ledgerState: SpendlyUiState, isProActive: Boolean) {
        val prompt = _uiState.value.lastFailedPrompt ?: return
        sendMessage(prompt, ledgerState, isProActive)
    }

    fun askTutorial(
        topic: SpendlyTutorialTopic,
        ledgerState: SpendlyUiState,
        isProActive: Boolean,
    ) {
        _uiState.update {
            it.copy(selectedMood = AiConversationMood.TUTOR_GUIDE)
        }
        sendMessage(topic.tutorPrompt, ledgerState, isProActive)
    }

    fun sendMessage(
        rawPrompt: String,
        ledgerState: SpendlyUiState,
        isProActive: Boolean,
    ) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return

        val dailyLimit = ledgerState.publicAppConfig.freeDailyAiLimit.coerceIn(3, 30)
        val quota = AiUsageQuotaStore.readState(getApplication(), isProActive = isProActive, dailyFreeLimit = dailyLimit)
        if (!quota.canSendPrompt) {
            _uiState.update {
                it.copy(
                    quotaState = quota,
                    generationState = AiGenerationState.Error(
                        "Daily Free limit (${quota.dailyFreeLimit} AI messages) reached. Upgrade to Spendly Pro for unlimited Spendly AI Partner chats.",
                    ),
                )
            }
            return
        }

        val currentSnapshot = _uiState.value
        val persona = currentSnapshot.selectedPersona
        val mood = currentSnapshot.selectedMood
        val language = currentSnapshot.selectedLanguage
        val activeMemory = conversationMemory

        val userMessage = AiChatMessage(
            id = "msg_u_${UUID.randomUUID().toString().take(8)}",
            isUser = true,
            text = prompt,
            persona = persona,
            mood = mood,
        )

        _uiState.update {
            it.copy(
                messages = it.messages + userMessage,
                generationState = AiGenerationState.Loading,
                quotaState = quota,
                lastFailedPrompt = null,
            )
        }

        viewModelScope.launch {
            try {
                // Compute Naive Bayes habit learner + TF-IDF cosine NLU + dynamic persona NLG off main thread
                val output = withContext(Dispatchers.Default) {
                    val intelligence = SpendlyHabitLearner.analyze(ledgerState)
                    SpendlyPersonaNlgEngine.generateReply(
                        prompt = prompt,
                        uiState = ledgerState,
                        persona = persona,
                        mood = mood,
                        language = language,
                        memory = activeMemory,
                        snapshot = intelligence,
                    )
                }

                // Natural progressive typing feedback
                val totalChars = output.structuredReply.reply.length.coerceAtLeast(24)
                _uiState.update { it.copy(generationState = AiGenerationState.Streaming(totalChars / 3)) }
                delay(140L)
                _uiState.update { it.copy(generationState = AiGenerationState.Streaming((totalChars * 2) / 3)) }
                delay(120L)

                conversationMemory = output.updatedMemory
                val updatedQuota = AiUsageQuotaStore.incrementUsage(
                    context = getApplication(),
                    isProActive = isProActive,
                    dailyFreeLimit = dailyLimit,
                )
                val structured = output.structuredReply

                val aiMessage = AiChatMessage(
                    id = "msg_ai_${UUID.randomUUID().toString().take(8)}",
                    isUser = false,
                    text = structured.reply,
                    persona = persona,
                    mood = mood,
                    moodTag = structured.moodTag,
                    tips = structured.tips,
                    actionProposal = structured.actionProposal,
                )

                _uiState.update {
                    it.copy(
                        messages = it.messages + aiMessage,
                        generationState = AiGenerationState.Success,
                        quotaState = updatedQuota,
                        lastFailedPrompt = null,
                        lastDiagnostics = structured.diagnostics,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        generationState = AiGenerationState.Error(
                            e.localizedMessage ?: "Spendly AI analysis hit an unexpected error.",
                        ),
                        lastFailedPrompt = prompt,
                    )
                }
            }
        }
    }

    fun runFullLedgerAudit(
        ledgerState: SpendlyUiState,
        isProActive: Boolean,
    ) {
        val dailyLimit = ledgerState.publicAppConfig.freeDailyAiLimit.coerceIn(3, 30)
        val quota = AiUsageQuotaStore.readState(getApplication(), isProActive = isProActive, dailyFreeLimit = dailyLimit)
        if (!quota.canSendPrompt) {
            _uiState.update {
                it.copy(
                    quotaState = quota,
                    auditState = AiAuditState.Error(
                        "Daily Free AI limit reached (${quota.dailyFreeLimit}/day). Upgrade to Spendly Pro for unlimited Deep Ledger Audits.",
                    ),
                )
            }
            return
        }

        val snapshot = _uiState.value
        val persona = snapshot.selectedPersona
        val mood = snapshot.selectedMood
        val language = snapshot.selectedLanguage

        _uiState.update {
            it.copy(
                auditState = AiAuditState.Loading,
                quotaState = quota,
            )
        }

        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.Default) {
                    delay(180L)
                    SpendlyPersonaNlgEngine.generateFullAudit(
                        uiState = ledgerState,
                        persona = persona,
                        mood = mood,
                        language = language,
                    )
                }
                val updatedQuota = AiUsageQuotaStore.incrementUsage(
                    context = getApplication(),
                    isProActive = isProActive,
                    dailyFreeLimit = dailyLimit,
                )

                _uiState.update {
                    it.copy(
                        quotaState = updatedQuota,
                        auditState = AiAuditState.Success(
                            persona = persona,
                            mood = mood,
                            result = parsed,
                        ),
                        lastDiagnostics = parsed.diagnostics,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        auditState = AiAuditState.Error(
                            e.localizedMessage ?: "Audit failed.",
                        ),
                    )
                }
            }
        }
    }
}
