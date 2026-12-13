package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiActionProposal
import com.example.ai.AiAuditState
import com.example.ai.AiChatMessage
import com.example.ai.AiConversationMood
import com.example.ai.AiPersona
import com.example.ai.AiQuotaState
import com.example.ai.SpendlyTutorialTopic
import com.example.ui.components.LedgerGroupCard
import com.example.ui.components.pressBounce
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SpendlyTheme
import com.example.ui.theme.SpendlyTokens
import com.example.util.MoneyFormatter
import com.example.viewmodel.SpendlyUiState

@Composable
fun AiWelcomePersonaCard(
    persona: AiPersona,
    mood: AiConversationMood,
    ledgerState: SpendlyUiState,
    onPromptClick: (String) -> Unit,
    onOpenTutorials: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val accent = personaColor(persona, semantic.isDark)
    Surface(
        shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
        color = semantic.heroSurface,
        border = BorderStroke(1.dp, semantic.heroBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_welcome_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.2f),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = personaIcon(persona),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${persona.displayName} · ${mood.label}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = semantic.onHeroSurface,
                    )
                    Text(
                        text = persona.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onHeroSurfaceMuted,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = semantic.onHeroWell,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Live Ledger Context Connected: ${ledgerState.activeAccounts.size} cards · ${ledgerState.transactions.size} entries · ${ledgerState.subscriptions.size} subs · Net ${MoneyFormatter.formatMinor(ledgerState.totalNetBalanceBaseMinor, ledgerState.defaultCurrencyCode)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = semantic.onHeroSurface,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            Text(
                text = "Tap a starter prompt or ask naturally:",
                style = MaterialTheme.typography.labelMedium,
                color = semantic.onHeroSurfaceMuted,
            )

            persona.samplePrompts.forEachIndexed { idx, prompt ->
                Surface(
                    onClick = { onPromptClick(prompt) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, semantic.surfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_quick_prompt_$idx"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Ask prompt",
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenTutorials,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ai_welcome_tutorials_button"),
            ) {
                Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Explore Everything Tutorials")
            }
        }
    }
}

@Composable
fun AiChatBubbleCard(
    message: AiChatMessage,
    defaultCurrencyCode: String,
    onExecuteAction: (AiActionProposal) -> Unit,
    includeActionInline: Boolean = true,
) {
    val semantic = SpendlyTheme.semantic
    val accent = personaColor(message.persona, semantic.isDark)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_message_${message.id}"),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (message.isUser) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            border = BorderStroke(
                1.dp,
                if (message.isUser) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else semantic.surfaceBorder,
            ),
            modifier = Modifier.fillMaxWidth(if (message.isUser) 0.84f else 0.94f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!message.isUser) {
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
                                imageVector = personaIcon(message.persona),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = message.persona.displayName,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = accent,
                            )
                        }
                        if (message.moodTag.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = accent.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = message.moodTag,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isUser) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )

                if (message.tips.isNotEmpty()) {
                    HorizontalDivider(color = semantic.surfaceBorder)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        message.tips.forEach { tip ->
                            Text(
                                text = "• $tip",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (includeActionInline) {
                    val proposal = message.actionProposal
                    if (proposal != null) {
                        AiActionProposalCard(
                            messageId = message.id,
                            proposal = proposal,
                            executed = message.actionExecuted,
                            defaultCurrencyCode = defaultCurrencyCode,
                            onExecute = { onExecuteAction(proposal) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AiActionProposalCard(
    messageId: String,
    proposal: AiActionProposal,
    executed: Boolean,
    defaultCurrencyCode: String,
    onExecute: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    val code = proposal.currencyCode.ifBlank { defaultCurrencyCode }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (executed) semantic.incomeContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (executed) semantic.income.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = proposal.title.ifBlank { proposal.buttonLabel },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (proposal.amountMinor > 0L) {
                    Text(
                        text = MoneyFormatter.formatMinor(proposal.amountMinor, code),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onExecute,
                enabled = !executed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = semantic.incomeContainer,
                    disabledContentColor = semantic.income,
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("ai_execute_action_$messageId"),
            ) {
                Icon(
                    imageVector = if (executed) Icons.Rounded.CheckCircle else Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(if (executed) "Done" else proposal.buttonLabel)
            }
        }
    }
}

@Composable
fun AiTypingIndicatorCard(
    persona: AiPersona,
    isStreaming: Boolean,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.surfaceBorder),
        modifier = Modifier.testTag("ai_loading_indicator"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.2.dp,
                color = personaColor(persona, semantic.isDark),
            )
            Text(
                text = if (isStreaming) "${persona.displayName} is replying..." else "${persona.displayName} is thinking...",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun AiErrorBanner(
    message: String,
    canRetry: Boolean,
    isQuotaExhausted: Boolean,
    onRetry: () -> Unit,
    onUpgradePro: () -> Unit,
) {
    val semantic = SpendlyTheme.semantic
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = semantic.expenseContainer,
        border = BorderStroke(1.dp, semantic.expense.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_error_banner"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = semantic.expense,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            if (isQuotaExhausted) {
                Button(
                    onClick = onUpgradePro,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_error_upgrade_button"),
                ) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Upgrade to Spendly Pro")
                }
            } else if (canRetry) {
                OutlinedButton(
                    onClick = onRetry,
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("ai_retry_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry AI Analysis")
                }
            }
        }
    }
}

@Composable
fun AiTutorialsList(
    tutorials: List<SpendlyTutorialTopic>,
    onAskAiTutor: (SpendlyTutorialTopic) -> Unit,
    onOpenScreen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    LazyColumn(
        modifier = modifier.testTag("ai_tutorials_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tutorials, key = { it.id }) { topic ->
            LedgerGroupCard(modifier = Modifier.testTag("ai_tutorial_card_${topic.id}")) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = topic.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = topic.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(color = semantic.surfaceBorder)
                    topic.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onAskAiTutor(topic) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressBounce()
                                .testTag("ai_tutorial_ask_${topic.id}"),
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Ask AI Tutor", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onOpenScreen(topic.destinationRoute) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("ai_tutorial_open_${topic.id}"),
                        ) {
                            Text(topic.destinationLabel, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AiAuditPanel(
    ledgerState: SpendlyUiState,
    persona: AiPersona,
    mood: AiConversationMood,
    auditState: AiAuditState,
    quotaState: AiQuotaState,
    onRunAudit: () -> Unit,
    onExecuteAction: (AiActionProposal) -> Unit,
    onUpgradePro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = SpendlyTheme.semantic
    LazyColumn(
        modifier = modifier.testTag("ai_audit_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(SpendlyTokens.HeroRadius),
                color = semantic.heroSurface,
                border = BorderStroke(1.dp, semantic.heroBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Live Ledger AI Audit",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = semantic.onHeroSurface,
                    )
                    Text(
                        text = "Analyze ${ledgerState.activeAccounts.size} cards, ${ledgerState.transactions.size} entries, and ${ledgerState.subscriptions.size} subscriptions in ${persona.displayName}'s ${mood.label} mood.",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.onHeroSurfaceMuted,
                    )
                    Button(
                        onClick = onRunAudit,
                        enabled = auditState !is AiAuditState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .pressBounce()
                            .testTag("ai_run_audit_button"),
                    ) {
                        if (auditState is AiAuditState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Auditing live ledger...")
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Run Live Financial Audit")
                        }
                    }
                }
            }
        }

        when (auditState) {
            is AiAuditState.Success -> {
                item {
                    LedgerGroupCard(modifier = Modifier.testTag("ai_audit_result_card")) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${auditState.persona.displayName} Verdict",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = personaColor(auditState.persona, semantic.isDark),
                                )
                                if (auditState.result.moodTag.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            text = auditState.result.moodTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = auditState.result.reply,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (auditState.result.tips.isNotEmpty()) {
                                HorizontalDivider(color = semantic.surfaceBorder)
                                auditState.result.tips.forEach { tip ->
                                    Text(
                                        text = "• $tip",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            auditState.result.actionProposal?.let { proposal ->
                                AiActionProposalCard(
                                    messageId = "audit_action",
                                    proposal = proposal,
                                    executed = false,
                                    defaultCurrencyCode = ledgerState.defaultCurrencyCode,
                                    onExecute = { onExecuteAction(proposal) },
                                )
                            }
                        }
                    }
                }
            }

            is AiAuditState.Error -> {
                item {
                    AiErrorBanner(
                        message = auditState.message,
                        canRetry = quotaState.canSendPrompt,
                        isQuotaExhausted = !quotaState.canSendPrompt,
                        onRetry = onRunAudit,
                        onUpgradePro = onUpgradePro,
                    )
                }
            }

            else -> Unit
        }
    }
}
