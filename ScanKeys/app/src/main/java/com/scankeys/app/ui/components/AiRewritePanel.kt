package com.scankeys.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.data.AiTone
import com.scankeys.app.ui.theme.SBoardTheme

/**
 * Inline AI Tone & Rewrite panel triggered from TopUtilityBar when enableAiAssistant is true.
 * Never initiates network traffic unless the user explicitly taps a tone or Retry.
 */
@Composable
fun AiRewritePanel(
    hasApiKey: Boolean,
    originalText: String?,
    selectedTone: AiTone?,
    rewrittenText: String?,
    isLoading: Boolean,
    errorMessage: String?,
    onSelectTone: (AiTone) -> Unit,
    onRetry: () -> Unit,
    onReplace: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors

    if (!hasApiKey) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .height(235.dp)
                .background(colors.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.keySurface,
                border = BorderStroke(1.dp, colors.chipBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Add a free Gemini or OpenRouter API key in Settings",
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AiPillButton(
                            label = "Close",
                            containerColor = colors.secondaryKey,
                            textColor = colors.textPrimary,
                            enabled = true,
                            onClick = onClose
                        )
                        AiPillButton(
                            label = "Open Settings",
                            containerColor = colors.accent,
                            textColor = colors.onAccent,
                            enabled = true,
                            onClick = onOpenSettings
                        )
                    }
                }
            }
        }
        return
    }

    val canRewrite = !originalText.isNullOrBlank()
    val canRetry = !isLoading && selectedTone != null && canRewrite
    val canReplace = !isLoading && !rewrittenText.isNullOrBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(235.dp)
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Tone chips row
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(AiTone.entries, key = { it.name }) { tone ->
                val selected = selectedTone == tone
                Surface(
                    onClick = { onSelectTone(tone) },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(50),
                    color = if (selected) colors.keyPressed else colors.keySurface,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selected) colors.accent else colors.chipBorder
                    ),
                    modifier = Modifier.height(32.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tone.label,
                            color = if (selected) colors.textPrimary else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Scrollable original / rewritten / error preview box
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = colors.keySurface,
            border = BorderStroke(1.dp, colors.chipBorder),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                contentAlignment = if (isLoading || !canRewrite && errorMessage == null) {
                    Alignment.Center
                } else {
                    Alignment.TopStart
                }
            ) {
                when {
                    isLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                color = colors.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Rewriting (${selectedTone?.label ?: "AI"})...",
                                color = colors.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }

                    errorMessage != null -> {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFEF4444),
                            fontSize = 12.sp
                        )
                    }

                    !rewrittenText.isNullOrBlank() -> {
                        Text(
                            text = rewrittenText,
                            color = colors.textPrimary,
                            fontSize = 13.sp
                        )
                    }

                    !canRewrite -> {
                        Text(
                            text = "Type or select text in the input field, then tap a tone chip above.",
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    else -> {
                        Text(
                            text = originalText.orEmpty(),
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        // Bottom action row: Close | Retry | Replace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AiPillButton(
                label = "Close",
                containerColor = colors.secondaryKey,
                textColor = colors.textPrimary,
                enabled = true,
                onClick = onClose
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiPillButton(
                    label = "Retry",
                    containerColor = colors.secondaryKey,
                    textColor = if (canRetry) colors.textPrimary else colors.textSecondary,
                    enabled = canRetry,
                    onClick = onRetry
                )
                AiPillButton(
                    label = "Replace",
                    containerColor = if (canReplace) colors.accent else colors.secondaryKey,
                    textColor = if (canReplace) colors.onAccent else colors.textSecondary,
                    enabled = canReplace,
                    onClick = onReplace
                )
            }
        }
    }
}

@Composable
private fun AiPillButton(
    label: String,
    containerColor: Color,
    textColor: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = containerColor,
        modifier = Modifier.height(34.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
