package com.finnenglish.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finnenglish.app.data.db.ScenarioEntity
import com.finnenglish.app.ui.components.SectionHeader

@Composable
fun SpeakingScreen(
    scenarios: List<ScenarioEntity>,
    phraseCount: Int,
    isAiReady: Boolean,
    onOpenScenario: (ScenarioEntity) -> Unit,
    onOpenPhrases: () -> Unit,
    onOpenFreeAiChat: () -> Unit
) {
    var phaseFilter by remember { mutableIntStateOf(0) } // 0 = all, 1/2/3 = phase
    val filtered = if (phaseFilter == 0) scenarios else scenarios.filter { it.phase == phaseFilter }
    val completedCount = scenarios.count { it.completedCount > 0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = "半年交流实战",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "已通关 $completedCount / ${scenarios.size} 个情景 · 离线可练 + 在线 AI 陪练",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF3F51B5), Color(0xFF0F766E))
                        )
                    )
                    .padding(18.dp)
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (isAiReady) Icons.Rounded.AutoAwesome else Icons.Rounded.Forum,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAiReady) "AI 实时口语互动陪练" else "互动对话模拟器（离线可用）",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isAiReady) {
                            "支持语音输入、语法纠错、更地道替换表达，并把新词一键保存到离线词本。"
                        } else {
                            "当前处于离线模式，仍可进行关键词对话模拟；配置 AI API 后解锁真人感陪练与纠错。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenFreeAiChat,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1E2B75)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("立即开口聊", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = onOpenPhrases,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("${phraseCount}句金句")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "全部(${scenarios.size})",
                    1 to "阶段一·生存",
                    2 to "阶段二·生活旅行",
                    3 to "阶段三·职场表达"
                ).forEach { (phase, label) ->
                    FilterChip(
                        selected = phaseFilter == phase,
                        onClick = { phaseFilter = phase },
                        label = { Text(label) }
                    )
                }
            }
        }

        item {
            SectionHeader(title = "离线情景课程")
        }

        items(filtered, key = { it.id }) { sc ->
            ScenarioCard(scenario = sc, onClick = { onOpenScenario(sc) })
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun ScenarioCard(
    scenario: ScenarioEntity,
    onClick: () -> Unit
) {
    val done = scenario.completedCount > 0
    val phaseColor = when (scenario.phase) {
        1 -> Color(0xFF0D9488)
        2 -> Color(0xFF3F51B5)
        else -> Color(0xFFD97706)
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(phaseColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = "已通关", tint = Color(0xFF15803D))
                } else {
                    Text(
                        text = "D${scenario.targetDay}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = phaseColor
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = scenario.titleZh,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = phaseColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = scenario.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = phaseColor,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = scenario.titleEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = scenario.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
                if (done) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "已练 ${scenario.completedCount} 次 · 最高评分 ${scenario.bestScore}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF15803D)
                    )
                }
            }
        }
    }
}
