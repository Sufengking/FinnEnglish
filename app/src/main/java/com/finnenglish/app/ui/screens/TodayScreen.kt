package com.finnenglish.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finnenglish.app.data.model.RoadmapPhaseDto
import com.finnenglish.app.data.prefs.AppSettings
import com.finnenglish.app.domain.StudyMetrics
import com.finnenglish.app.ui.components.CircularGoalRing
import com.finnenglish.app.ui.components.ModeStatusChip
import com.finnenglish.app.ui.components.SectionHeader
import com.finnenglish.app.ui.viewmodel.DashboardState

@Composable
fun TodayScreen(
    dashboard: DashboardState,
    settings: AppSettings,
    onToggleOfflineMode: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartStudy: (level: String, title: String) -> Unit,
    onStartQuiz: () -> Unit,
    onOpenSpeaking: () -> Unit,
    onOpenCoach: () -> Unit,
    onOpenAiChat: () -> Unit
) {
    val c = dashboard.counts
    val speakingPct = StudyMetrics.speakingReadinessPercent(
        dailyMastered = c.dailyMastered,
        dailyTarget = c.dailyTotal.coerceAtLeast(1800),
        scenariosCompleted = dashboard.scenariosCompleted,
        scenariosTarget = dashboard.scenariosTotal
    )
    val cet6Pct = if (c.total > 0) (c.mastered * 100 / c.total) else 0
    val todayStudied = dashboard.todayLog.newWords + dashboard.todayLog.reviewedWords
    val recommendedTier = when {
        c.dailyTotal == 0 || c.dailyMastered < (c.dailyTotal * 0.85).toInt() -> "daily" to "日常核心"
        c.cet4Mastered < (c.cet4Total * 0.85).toInt() -> "cet4" to "四级核心"
        else -> "cet6" to "六级进阶"
    }
    val remainingAll = (c.total - c.mastered).coerceAtLeast(0)
    val etaDays = StudyMetrics.estimatedDaysToGoal(remainingAll, settings.dailyNewGoal)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Finn学英语",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "第 ${dashboard.daysElapsed} 天 · 半年交流 + 一年六级",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ModeStatusChip(
                        offlineOnly = settings.offlineOnly,
                        isAiConfigured = settings.isAiConfigured,
                        onClick = onToggleOfflineMode
                    )
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "设置",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF0F766E), Color(0xFF0D9488), Color(0xFF115E59))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "连续打卡 ${dashboard.streakDays} 天",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = if (c.due > 0) "待复习 ${c.due} 词" else "复习已清空",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFD9F3EE)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (todayStudied >= settings.dailyNewGoal) {
                            "今日目标达成！再练一个对话更稳"
                        } else {
                            "今日推荐：${recommendedTier.second} · 新词 + 复习"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "今日已完成 $todayStudied / ${settings.dailyNewGoal} 词 · 场景 ${dashboard.scenariosCompleted}/${dashboard.scenariosTotal} · 预计 ${etaDays} 天刷完六级词库",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onStartStudy(recommendedTier.first, recommendedTier.second) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFF0F766E)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("开始今日背词", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenAiChat,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.2f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (settings.offlineOnly || !settings.isAiConfigured) "口语模拟" else "AI 陪练")
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "双核心目标进度",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CircularGoalRing(
                            progress = speakingPct / 100f,
                            label = "180天日常交流",
                            valueText = "$speakingPct%",
                            ringColor = Color(0xFF0D9488)
                        )
                        CircularGoalRing(
                            progress = cet6Pct / 100f,
                            label = "365天六级词量",
                            valueText = "$cet6Pct%",
                            ringColor = Color(0xFFD97706)
                        )
                        CircularGoalRing(
                            progress = (dashboard.scenariosCompleted.toFloat() / dashboard.scenariosTotal.coerceAtLeast(1)),
                            label = "交流场景通关",
                            valueText = "${dashboard.scenariosCompleted}/${dashboard.scenariosTotal}",
                            ringColor = Color(0xFF3F51B5)
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TierMiniBar("日常核心", c.dailyMastered, c.dailyTotal, Color(0xFF0D9488))
                    Spacer(modifier = Modifier.height(8.dp))
                    TierMiniBar("四级核心", c.cet4Mastered, c.cet4Total, Color(0xFF3F51B5))
                    Spacer(modifier = Modifier.height(8.dp))
                    TierMiniBar("六级进阶", c.cet6Mastered, c.cet6Total, Color(0xFFD97706))
                }
            }
        }

        item {
            SectionHeader(title = "今日快捷行动")
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard(
                    title = "词汇自测",
                    subtitle = "离线4模式 / AI出题",
                    icon = Icons.Rounded.Quiz,
                    tint = Color(0xFF3F51B5),
                    modifier = Modifier.weight(1f),
                    onClick = onStartQuiz
                )
                QuickActionCard(
                    title = "情景对话",
                    subtitle = "24个离线场景",
                    icon = Icons.Rounded.Style,
                    tint = Color(0xFF0D9488),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSpeaking
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionCard(
                    title = "AI 学习诊断",
                    subtitle = "分析下一步怎么学",
                    icon = Icons.Rounded.AutoAwesome,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCoach
                )
                QuickActionCard(
                    title = "六级词库",
                    subtitle = "共 ${c.total} 词离线可用",
                    icon = Icons.Rounded.MenuBook,
                    tint = Color(0xFF0F766E),
                    modifier = Modifier.weight(1f),
                    onClick = { onStartStudy("cet6", "六级进阶") }
                )
            }
        }

        item {
            SectionHeader(title = "半年交流 + 一年六级路线图")
        }

        items(dashboard.roadmap.phases, key = { it.id }) { phase ->
            RoadmapPhaseCard(
                phase = phase,
                isActive = isPhaseActive(phase, dashboard.daysElapsed),
                isDone = dashboard.daysElapsed > phase.targetDays && c.mastered >= phase.targetWordCount
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

private fun isPhaseActive(phase: RoadmapPhaseDto, daysElapsed: Int): Boolean {
    val start = when (phase.id) {
        1 -> 1
        2 -> 61
        3 -> 121
        4 -> 181
        else -> 271
    }
    return daysElapsed in start..phase.targetDays
}

@Composable
private fun TierMiniBar(label: String, mastered: Int, total: Int, color: Color) {
    val ratio = if (total > 0) (mastered.toFloat() / total).coerceIn(0f, 1f) else 0f
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "$mastered / $total",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RoadmapPhaseCard(
    phase: RoadmapPhaseDto,
    isActive: Boolean,
    isDone: Boolean
) {
    val borderBg = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    Surface(
        color = borderBg,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = if (isActive) 2.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = phase.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isDone) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "已达成",
                        tint = Color(0xFF15803D),
                        modifier = Modifier.size(18.dp)
                    )
                } else if (isActive) {
                    Text(
                        text = "当前阶段",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${phase.monthRange} · 目标 ${phase.targetWordCount} 词 · 建议每日 ${phase.targetDailyNewWords} 新词",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = phase.focus,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "检验标准：${phase.milestoneCheck}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
