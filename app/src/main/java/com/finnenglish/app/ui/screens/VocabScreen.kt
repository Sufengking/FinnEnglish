package com.finnenglish.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.finnenglish.app.data.db.WordEntity
import com.finnenglish.app.domain.QuizMode
import com.finnenglish.app.ui.components.LevelBadge
import com.finnenglish.app.ui.components.MetricPill
import com.finnenglish.app.ui.components.SectionHeader
import com.finnenglish.app.ui.components.levelDisplayName
import com.finnenglish.app.ui.viewmodel.VocabCounts

@Composable
fun VocabScreen(
    counts: VocabCounts,
    selectedLevel: String,
    searchQuery: String,
    words: List<WordEntity>,
    favorites: List<WordEntity>,
    wrongWords: List<WordEntity>,
    isAiReady: Boolean,
    accent: String,
    onSelectLevel: (String) -> Unit,
    onQueryChange: (String) -> Unit,
    onStartStudy: (level: String, title: String) -> Unit,
    onStartOfflineQuiz: (level: String, mode: QuizMode) -> Unit,
    onStartAiQuiz: (level: String) -> Unit,
    onSpeak: (String) -> Unit,
    onToggleFavorite: (WordEntity) -> Unit
) {
    var specialTab by remember { mutableStateOf("browse") } // browse | fav | wrong
    val displayedWords = when (specialTab) {
        "fav" -> favorites
        "wrong" -> wrongWords
        else -> words
    }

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
                    text = "词汇实验室",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "离线精选 ${counts.total} 词（日常 + 四级 + 六级完整分层）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricPill(
                    label = "已掌握",
                    value = "${counts.mastered}",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "待复习",
                    value = "${counts.due}",
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = "AI/定制",
                    value = "${counts.customTotal}",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("daily", "cet4", "cet6", "custom", "all").forEach { lvl ->
                    FilterChip(
                        selected = specialTab == "browse" && selectedLevel == lvl,
                        onClick = {
                            specialTab = "browse"
                            onSelectLevel(lvl)
                        },
                        label = { Text(levelDisplayName(lvl)) }
                    )
                }
                FilterChip(
                    selected = specialTab == "fav",
                    onClick = { specialTab = "fav" },
                    label = { Text("收藏(${favorites.size})") }
                )
                FilterChip(
                    selected = specialTab == "wrong",
                    onClick = { specialTab = "wrong" },
                    label = { Text("错词(${wrongWords.size})") }
                )
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "当前词库：${levelDisplayName(selectedLevel)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onStartStudy(selectedLevel, levelDisplayName(selectedLevel)) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("开始背词")
                        }
                        OutlinedButton(
                            onClick = { onStartAiQuiz(selectedLevel) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isAiReady) "AI 语境检验" else "语境填空测")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuizMode.entries.forEach { mode ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        val quizLvl = if (specialTab == "wrong") "weak" else selectedLevel
                                        onStartOfflineQuiz(quizLvl, mode)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Rounded.Quiz,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(mode.label, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (specialTab == "browse") {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    placeholder = { Text("搜索英文单词或中文释义…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            SectionHeader(
                title = when (specialTab) {
                    "fav" -> "收藏词本（${displayedWords.size}）"
                    "wrong" -> "高频错词（${displayedWords.size}）"
                    else -> "词表预览（前 ${displayedWords.size} 词）"
                }
            )
        }

        if (displayedWords.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (specialTab) {
                            "fav" -> "还没有收藏的单词，背词时点击书签即可收藏。"
                            "wrong" -> "太棒了！目前还没有错词记录。"
                            else -> "没有找到匹配的单词，换个关键词试试。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(displayedWords, key = { it.id }) { word ->
                WordListRow(
                    word = word,
                    accent = accent,
                    onSpeak = { onSpeak(word.word) },
                    onToggleFav = { onToggleFavorite(word) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

@Composable
private fun WordListRow(
    word: WordEntity,
    accent: String,
    onSpeak: () -> Unit,
    onToggleFav: () -> Unit
) {
    val phonetic = if (accent == "uk") word.phoneticUk.ifBlank { word.phoneticUs } else word.phoneticUs.ifBlank { word.phoneticUk }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onSpeak)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = word.word,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LevelBadge(word.level)
                    if (word.status == "mastered") {
                        Text(
                            text = "已掌握",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (word.wrongCount > 0) {
                        Text(
                            text = "错 ${word.wrongCount} 次",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
                if (phonetic.isNotBlank()) {
                    Text(
                        text = "/$phonetic/",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = word.meaning,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            IconButton(onClick = onSpeak) {
                Icon(
                    Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = "朗读",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onToggleFav) {
                Icon(
                    imageVector = if (word.isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = "收藏",
                    tint = if (word.isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
