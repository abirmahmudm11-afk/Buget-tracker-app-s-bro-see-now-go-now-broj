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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.billing.ProNudgeStore
import com.example.ai.AiActionProposal
import com.example.ai.AiAuditState
import com.example.ai.AiChatMessage
import com.example.ai.AiConversationMood
import com.example.ai.AiGenerationState
import com.example.ai.AiPersona
import com.example.ai.AiQuotaState
import com.example.ai.AiResponseLanguage
import com.example.ai.SpendlyAiUiState
import com.example.ai.SpendlyTutorialTopic
import com.example.ai.spendlyInteractiveTutorials
import com.example.ui.components.pressBounce
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState

enum class AiCoachTab(val label: String, val tag: String) {
    CHAT("Chat & Control", "ai_tab_chat"),
    TUTORIALS("Tutorials", "ai_tab_tutorials"),
    AUDIT("AI Audit", "ai_tab_audit"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCoachScreen(
    ledgerState: SpendlyUiState,
    aiState: SpendlyAiUiState,
    isProActive: Boolean,
    onNavigateBack: () -> Unit,
    onSelectPersona: (AiPersona) -> Unit,
    onSelectMood: (AiConversationMood) -> Unit,
    onSelectLanguage: (AiResponseLanguage) -> Unit,
    onSendPrompt: (String) -> Unit,
    onRetryLastPrompt: () -> Unit,
    onClearHistory: () -> Unit,
    onRunLedgerAudit: () -> Unit,
    onAskTutorial: (SpendlyTutorialTopic) -> Unit,
    onOpenDestination: (String) -> Unit,
    onExecuteAction: (messageId: String, proposal: AiActionProposal) -> Unit,
    onOpenProMembership: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val context = LocalContext.current
    val nudgeVersion by ProNudgeStore.version.collectAsStateWithLifecycle()
    val nudgeMax = ledgerState.publicAppConfig.proReminderMaxCount
    val showAiProNudge = remember(nudgeVersion, isProActive, nudgeMax) {
        ProNudgeStore.shouldShowAiReminder(
            context = context,
            isProActive = isProActive,
            maxReminders = nudgeMax,
        )
    }
    val nudgeDismissedCount = remember(nudgeVersion) {
        ProNudgeStore.dismissCount(context)
    }
    var activeTab by rememberSaveable { mutableStateOf(AiCoachTab.CHAT) }
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    val chatListState = rememberLazyListState()

    LaunchedEffect(aiState.messages.size) {
        if (activeTab == AiCoachTab.CHAT && aiState.messages.isNotEmpty()) {
            chatListState.animateScrollToItem(aiState.messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                title = {
                    Column {
                        Text(
                            text = "AI Partners",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${aiState.selectedPersona.displayName} · ${aiState.selectedMood.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .pressBounce()
                            .testTag("ai_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    QuotaPill(
                        quotaState = aiState.quotaState,
                        isProActive = isProActive,
                        onClick = onOpenProMembership,
                    )
                    if (aiState.messages.isNotEmpty()) {
                        IconButton(
                            onClick = onClearHistory,
                            modifier = Modifier.testTag("ai_clear_history_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear conversation history",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (activeTab == AiCoachTab.CHAT) {
                AiPromptComposerBar(
                    draft = draftPrompt,
                    onDraftChange = { draftPrompt = it },
                    isBusy = aiState.generationState is AiGenerationState.Loading ||
                        aiState.generationState is AiGenerationState.Streaming,
                    canSendQuota = aiState.quotaState.canSendPrompt,
                    onSend = {
                        val toSend = draftPrompt.trim()
                        if (toSend.isNotEmpty()) {
                            draftPrompt = ""
                            onSendPrompt(toSend)
                        }
                    },
                    onUpgradeClick = onOpenProMembership,
                )
            }
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            val maxContentWidth = if (maxWidth >= 760.dp) 960.dp else 860.dp

            Column(
                modifier = Modifier
                    .widthIn(max = maxContentWidth)
                    .fillMaxSize(),
            ) {
                // Segmented Tab Bar
                AiHubTabBar(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )

                // Persona & Mood Control Strip (shown on Chat & Audit)
                if (activeTab != AiCoachTab.TUTORIALS) {
                    AiPersonaAndMoodBar(
                        selectedPersona = aiState.selectedPersona,
                        selectedMood = aiState.selectedMood,
                        selectedLanguage = aiState.selectedLanguage,
                        onSelectPersona = onSelectPersona,
                        onSelectMood = onSelectMood,
                        onSelectLanguage = onSelectLanguage,
                    )
                }

                when (activeTab) {
                    AiCoachTab.CHAT -> {
                        LazyColumn(
                            state = chatListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("ai_chat_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (showAiProNudge) {
                                item(key = "ai_pro_nudge_card") {
                                    val isBangla = aiState.selectedLanguage == AiResponseLanguage.BANGLA ||
                                        ledgerState.selectedLanguage.contains("বাংলা", ignoreCase = true)
                                    val (stepLabel, nudgeBody) = ProNudgeStore.buildPersonaNudgeCopy(
                                        persona = aiState.selectedPersona,
                                        dismissedSoFar = nudgeDismissedCount,
                                        maxReminders = nudgeMax,
                                        isBangla = isBangla,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("ai_pro_nudge_card"),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.WorkspacePremium,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                    Text(
                                                        text = stepLabel,
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { ProNudgeStore.recordReminderDismissed(context, nudgeMax) },
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .testTag("ai_pro_nudge_dismiss"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = "Dismiss AI Pro reminder",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = nudgeBody,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                            ) {
                                                Surface(
                                                    onClick = onOpenProMembership,
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("ai_pro_nudge_upgrade"),
                                                ) {
                                                    Text(
                                                        text = "Explore Pro",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (aiState.messages.isEmpty()) {
                                item(key = "welcome_card") {
                                    AiWelcomePersonaCard(
                                        persona = aiState.selectedPersona,
                                        mood = aiState.selectedMood,
                                        ledgerState = ledgerState,
                                        onPromptClick = { prompt ->
                                            onSendPrompt(prompt)
                                        },
                                        onOpenTutorials = { activeTab = AiCoachTab.TUTORIALS },
                                    )
                                }
                            } else {
                                aiState.messages.forEach { msg ->
                                    item(key = msg.id) {
                                        AiChatBubbleCard(
                                            message = msg,
                                            defaultCurrencyCode = ledgerState.defaultCurrencyCode,
                                            onExecuteAction = {},
                                            includeActionInline = false,
                                        )
                                    }
                                    val proposal = msg.actionProposal
                                    if (proposal != null) {
                                        item(key = "${msg.id}_action") {
                                            AiActionProposalCard(
                                                messageId = msg.id,
                                                proposal = proposal,
                                                executed = msg.actionExecuted,
                                                defaultCurrencyCode = ledgerState.defaultCurrencyCode,
                                                onExecute = { onExecuteAction(msg.id, proposal) },
                                            )
                                        }
                                    }
                                }
                            }

                            when (val gen = aiState.generationState) {
                                is AiGenerationState.Loading, is AiGenerationState.Streaming -> {
                                    item(key = "streaming_indicator") {
                                        AiTypingIndicatorCard(
                                            persona = aiState.selectedPersona,
                                            isStreaming = gen is AiGenerationState.Streaming,
                                        )
                                    }
                                }
                                is AiGenerationState.Error -> {
                                    item(key = "error_banner") {
                                        AiErrorBanner(
                                            message = gen.message,
                                            canRetry = aiState.lastFailedPrompt != null && aiState.quotaState.canSendPrompt,
                                            isQuotaExhausted = !aiState.quotaState.canSendPrompt,
                                            onRetry = onRetryLastPrompt,
                                            onUpgradePro = onOpenProMembership,
                                        )
                                    }
                                }
                                else -> Unit
                            }
                        }
                    }

                    AiCoachTab.TUTORIALS -> {
                        AiTutorialsList(
                            tutorials = spendlyInteractiveTutorials,
                            onAskAiTutor = { topic ->
                                activeTab = AiCoachTab.CHAT
                                onAskTutorial(topic)
                            },
                            onOpenScreen = { route ->
                                if (route == "ai_coach") {
                                    activeTab = AiCoachTab.CHAT
                                } else {
                                    onOpenDestination(route)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }

                    AiCoachTab.AUDIT -> {
                        AiAuditPanel(
                            ledgerState = ledgerState,
                            persona = aiState.selectedPersona,
                            mood = aiState.selectedMood,
                            auditState = aiState.auditState,
                            quotaState = aiState.quotaState,
                            onRunAudit = onRunLedgerAudit,
                            onExecuteAction = { proposal ->
                                onExecuteAction("audit_${System.currentTimeMillis()}", proposal)
                            },
                            onUpgradePro = onOpenProMembership,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotaPill(
    quotaState: AiQuotaState,
    isProActive: Boolean,
    onClick: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isProActive) semantic.incomeContainer else MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(
            1.dp,
            if (isProActive) semantic.income.copy(alpha = 0.35f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
        ),
        modifier = Modifier
            .padding(end = 6.dp)
            .testTag("ai_quota_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isProActive) Icons.Rounded.WorkspacePremium else Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = if (isProActive) semantic.income else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (isProActive) "Pro Unlimited" else "${quotaState.remainingFree}/${quotaState.dailyFreeLimit} Free",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isProActive) semantic.income else MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AiHubTabBar(
    activeTab: AiCoachTab,
    onSelectTab: (AiCoachTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, semantic.surfaceBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AiCoachTab.entries.forEach { tab ->
                val active = tab == activeTab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
                    border = if (active) BorderStroke(1.dp, semantic.surfaceBorder) else null,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .testTag(tab.tag),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiPersonaAndMoodBar(
    selectedPersona: AiPersona,
    selectedMood: AiConversationMood,
    selectedLanguage: AiResponseLanguage,
    onSelectPersona: (AiPersona) -> Unit,
    onSelectMood: (AiConversationMood) -> Unit,
    onSelectLanguage: (AiResponseLanguage) -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AiPersona.entries.forEach { persona ->
                val selected = persona == selectedPersona
                val accent = personaColor(persona, semantic.isDark)
                Surface(
                    onClick = { onSelectPersona(persona) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 1.6.dp else 1.dp,
                        color = if (selected) accent else semantic.surfaceBorder,
                    ),
                    modifier = Modifier
                        .pressBounce(pressScale = 0.96f)
                        .testTag("ai_persona_${persona.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = accent.copy(alpha = 0.18f),
                            modifier = Modifier.size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = personaIcon(persona),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = persona.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = persona.roleTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        // Mood + Language selector row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Mood,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
            AiConversationMood.entries.forEach { mood ->
                val selected = mood == selectedMood
                Surface(
                    onClick = { onSelectMood(mood) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else semantic.surfaceBorder,
                    ),
                    modifier = Modifier.testTag("ai_mood_${mood.id}"),
                ) {
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            AiResponseLanguage.entries.forEach { lang ->
                val selected = lang == selectedLanguage
                Surface(
                    onClick = { onSelectLanguage(lang) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.secondary else semantic.surfaceBorder,
                    ),
                    modifier = Modifier.testTag("ai_lang_${lang.id}"),
                ) {
                    Text(
                        text = lang.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AiPromptComposerBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    isBusy: Boolean,
    canSendQuota: Boolean,
    onSend: () -> Unit,
    onUpgradeClick: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.surfaceBorder),
        shadowElevation = 6.dp,
    ) {
        if (!canSendQuota) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Free daily AI chats used up",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onUpgradeClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("ai_composer_upgrade_button"),
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Unlock Pro")
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ai_prompt_input"),
                    placeholder = {
                        Text("Ask anything, scold my spend, log $12 lunch...")
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = { if (!isBusy && draft.isNotBlank()) onSend() },
                    ),
                )
                Button(
                    onClick = onSend,
                    enabled = !isBusy && draft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("ai_send_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send prompt",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

fun personaColor(persona: AiPersona, isDark: Boolean): Color = when (persona) {
    AiPersona.BUSINESS_PARTNER -> if (isDark) Color(0xFF66A6DC) else Color(0xFF0B4F8A)
    AiPersona.BEST_FRIEND -> if (isDark) Color(0xFF34D399) else Color(0xFF0B7A5C)
    AiPersona.STRICT_MOM -> if (isDark) Color(0xFFF87171) else Color(0xFFDC2626)
    AiPersona.WEALTH_COACH -> if (isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
}

fun personaIcon(persona: AiPersona): ImageVector = when (persona) {
    AiPersona.BUSINESS_PARTNER -> Icons.Rounded.BusinessCenter
    AiPersona.BEST_FRIEND -> Icons.Rounded.Mood
    AiPersona.STRICT_MOM -> Icons.Rounded.Favorite
    AiPersona.WEALTH_COACH -> Icons.AutoMirrored.Rounded.TrendingUp
}
