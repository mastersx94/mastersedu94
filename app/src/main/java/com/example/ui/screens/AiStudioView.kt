package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AiHistoryEntry
import com.example.data.AiMode
import com.example.data.UserRole
import com.example.ui.components.Clay3DButton
import com.example.ui.components.Clay3DCard
import com.example.ui.components.Clay3DIconBadge
import com.example.ui.components.Clay3DTextField
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.HairlineSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SuccessDeep
import com.example.ui.theme.SuccessSoft
import com.example.ui.viewmodel.AiConsoleState

@Composable
fun AiStudioSection(
    role: UserRole,
    aiState: AiConsoleState,
    aiHistory: List<AiHistoryEntry>,
    onModeChange: (AiMode) -> Unit,
    onPromptChange: (String) -> Unit,
    onSubmit: (String?) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val starterPrompts = rememberStarterPrompts(role, aiState.mode)

    val modePrimary = if (aiState.mode == AiMode.SEARCH) Color(0xFF0284C7) else Color(0xFF7C3AED)
    val modeAccent = if (aiState.mode == AiMode.SEARCH) Color(0xFF38BDF8) else Color(0xFFA78BFA)
    val modeDeep = if (aiState.mode == AiMode.SEARCH) Color(0xFF0369A1) else Color(0xFF5B21B6)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // AI Studio Header Card
        Clay3DCard(
            cornerRadius = 26.dp,
            depth = 5.dp,
            faceColor = Color.White,
            shadowColor = modePrimary.copy(alpha = 0.22f),
            contentPadding = PaddingValues(18.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Clay3DIconBadge(
                        icon = if (aiState.mode == AiMode.SEARCH) Icons.Filled.Language else Icons.Filled.Psychology,
                        primaryColor = modePrimary,
                        accentColor = modeAccent,
                        deepColor = modeDeep,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Masters AI Studio",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = if (aiState.mode == AiMode.SEARCH) {
                                "Live Google Search Grounding • gemini-helium"
                            } else {
                                "Deep Reasoning Mode • gemini-4-carbon (HIGH)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = modePrimary
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 3D Mode Switcher
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF1F5FF))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AiModeTab(
                        label = "Web Search",
                        icon = Icons.Filled.Language,
                        selected = aiState.mode == AiMode.SEARCH,
                        accent = Color(0xFF0284C7),
                        onClick = { onModeChange(AiMode.SEARCH) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_mode_search")
                    )
                    AiModeTab(
                        label = "Deep Think",
                        icon = Icons.Filled.Psychology,
                        selected = aiState.mode == AiMode.THINK,
                        accent = Color(0xFF7C3AED),
                        onClick = { onModeChange(AiMode.THINK) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_mode_think")
                    )
                }

                Spacer(Modifier.height(14.dp))

                Clay3DTextField(
                    value = aiState.prompt,
                    onValueChange = onPromptChange,
                    label = if (aiState.mode == AiMode.SEARCH) "Search latest education info..." else "Ask a complex problem or plan...",
                    placeholder = starterPrompts.first(),
                    leadingIcon = Icons.Filled.AutoAwesome,
                    singleLine = false,
                    maxLength = 500,
                    accentColor = modePrimary,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    testTag = "ai_prompt_input"
                )

                Spacer(Modifier.height(10.dp))

                // Starter Prompt Pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    starterPrompts.forEach { sample ->
                        Surface(
                            onClick = { onSubmit(sample) },
                            shape = RoundedCornerShape(14.dp),
                            color = modePrimary.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, modePrimary.copy(alpha = 0.2f))
                        ) {
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelSmall,
                                color = modePrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Clay3DButton(
                    text = if (aiState.mode == AiMode.SEARCH) "Search with Google Grounding" else "Think Deeply & Solve",
                    icon = Icons.AutoMirrored.Filled.Send,
                    primaryColor = modePrimary,
                    accentColor = modeAccent,
                    deepColor = modeDeep,
                    isLoading = aiState.isLoading,
                    onClick = { onSubmit(null) },
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "ai_submit_button"
                )
            }
        }

        // Error Card
        AnimatedVisibility(visible = aiState.errorMessage != null) {
            Clay3DCard(
                cornerRadius = 20.dp,
                depth = 4.dp,
                faceColor = ErrorSoft,
                shadowColor = ErrorCoral.copy(alpha = 0.22f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Text(
                    text = aiState.errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorCoral
                )
            }
        }

        // Loading / Streaming Indicator
        AnimatedVisibility(visible = aiState.isLoading) {
            Clay3DCard(
                cornerRadius = 22.dp,
                depth = 4.dp,
                faceColor = Color.White,
                shadowColor = modePrimary.copy(alpha = 0.16f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = modePrimary,
                        strokeWidth = 2.5.dp
                    )
                    Column {
                        Text(
                            text = if (aiState.mode == AiMode.SEARCH) {
                                "Searching live web sources..."
                            } else {
                                "Thinking deeply step-by-step..."
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary
                        )
                        Text(
                            text = aiState.modelUsed,
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }
        }

        // Grounded / Deep Think Response Card
        AnimatedVisibility(visible = aiState.responseText.isNotBlank()) {
            Clay3DCard(
                cornerRadius = 24.dp,
                depth = 5.dp,
                faceColor = Color.White,
                shadowColor = modePrimary.copy(alpha = 0.2f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = modePrimary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = aiState.modelUsed,
                                style = MaterialTheme.typography.labelSmall,
                                color = modePrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (aiState.savedBanner != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessSoft
                            ) {
                                Text(
                                    text = "Cloud Saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessDeep,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = aiState.responseText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary
                    )

                    if (aiState.sources.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Verified Web Sources",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            aiState.sources.take(5).forEach { source ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFF0F9FF),
                                    border = BorderStroke(1.dp, Color(0xFFBAE6FD)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching { uriHandler.openUri(source.url) }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF0284C7)))
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "Open source",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = source.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF0369A1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Cloud Saved History
        if (aiHistory.isNotEmpty()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = InkSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Recent Cloud AI History",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary
                )
            }
            aiHistory.take(4).forEach { entry ->
                Clay3DCard(
                    cornerRadius = 18.dp,
                    depth = 3.dp,
                    faceColor = Color.White,
                    shadowColor = HairlineSoft,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.resolvedMode().label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.resolvedMode() == AiMode.SEARCH) Color(0xFF0284C7) else Color(0xFF7C3AED),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = entry.role,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = entry.prompt,
                            style = MaterialTheme.typography.titleSmall,
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entry.response,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiModeTab(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else InkMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) accent else InkMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

private fun rememberStarterPrompts(role: UserRole, mode: AiMode): List<String> {
    return if (mode == AiMode.SEARCH) {
        when (role) {
            UserRole.ADMIN -> listOf(
                "Latest school accreditation updates",
                "Top education policy trends this year"
            )
            UserRole.SUBADMIN -> listOf(
                "Best attendance tracking standards for schools",
                "Campus digital safety guidelines"
            )
            UserRole.TEACHER -> listOf(
                "Recent STEM discovery examples for class",
                "New formative assessment strategies"
            )
            UserRole.STUDENT -> listOf(
                "Recent space exploration milestones",
                "Tips for upcoming science olympiads"
            )
            UserRole.PARENT -> listOf(
                "Active scholarships for high school students",
                "Healthy screen time guidelines for learners"
            )
        }
    } else {
        when (role) {
            UserRole.ADMIN -> listOf(
                "Design a 5-year campus growth roadmap",
                "Build a fair teacher evaluation rubric"
            )
            UserRole.SUBADMIN -> listOf(
                "Optimize weekly timetable for 12 sections",
                "Draft an exam-day contingency checklist"
            )
            UserRole.TEACHER -> listOf(
                "Create a differentiated algebra lesson plan",
                "Write a rubric for a physics lab report"
            )
            UserRole.STUDENT -> listOf(
                "Solve and prove the quadratic formula step by step",
                "Build a 14-day exam revision timetable"
            )
            UserRole.PARENT -> listOf(
                "Plan a supportive home study routine",
                "How to boost reading comprehension gently"
            )
        }
    }
}
