package com.finnenglish.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.finnenglish.app.data.prefs.AI_PROVIDER_PRESETS
import com.finnenglish.app.data.prefs.AppSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    ttsStatus: String,
    aiTestResult: String?,
    onBack: () -> Unit,
    onSetOfflineOnly: (Boolean) -> Unit,
    onSetDailyGoal: (Int) -> Unit,
    onSetStudyFocus: (String) -> Unit,
    onSetSpeech: (accent: String, rate: Float) -> Unit,
    onSetDarkMode: (String) -> Unit,
    onSaveAi: (baseUrl: String, model: String, apiKey: String) -> Unit,
    onTestAi: (baseUrl: String, model: String, apiKey: String) -> Unit,
    onSpeakSample: () -> Unit,
    onOpenInstallTts: () -> Unit
) {
    var baseUrl by remember(settings.aiBaseUrl) { mutableStateOf(settings.aiBaseUrl) }
    var model by remember(settings.aiModel) { mutableStateOf(settings.aiModel) }
    var apiKey by remember(settings.aiApiKey) { mutableStateOf(settings.aiApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var goalSlider by remember(settings.dailyNewGoal) { mutableFloatStateOf(settings.dailyNewGoal.toFloat()) }
    var rateSlider by remember(settings.speechRate) { mutableFloatStateOf(settings.speechRate) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置与 AI 配置", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("纯离线模式", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "开启后禁用一切网络请求，仅使用本地 7,150 词库、24 场景与离线引擎。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(checked = settings.offlineOnly, onCheckedChange = onSetOfflineOnly)
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("学习目标与节奏", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "每日新词目标：${goalSlider.toInt()} 词/天（推荐 20–25 词以在 1 年稳拿下六级）",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Slider(
                            value = goalSlider,
                            onValueChange = { goalSlider = it },
                            valueRange = 10f..80f,
                            steps = 13,
                            onValueChangeFinished = { onSetDailyGoal(goalSlider.toInt()) }
                        )
                        Text("学习重心", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("speaking" to "交流优先", "balanced" to "均衡推进", "cet6" to "六级冲刺").forEach { (k, label) ->
                                FilterChip(
                                    selected = settings.studyFocus == k,
                                    onClick = { onSetStudyFocus(k) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Text("外观主题", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("system" to "跟随系统", "light" to "浅色", "dark" to "深色").forEach { (k, label) ->
                                FilterChip(
                                    selected = settings.darkMode == k,
                                    onClick = { onSetDarkMode(k) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("在线 AI 服务（OpenAI 兼容接口）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "API Key 通过 Android Keystore AES-GCM 加密保存在本机，仅直连你填入的地址。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AI_PROVIDER_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = baseUrl.trim().equals(preset.baseUrl, ignoreCase = true),
                                    onClick = {
                                        baseUrl = preset.baseUrl
                                        model = preset.defaultModel
                                    },
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = baseUrl,
                            onValueChange = { baseUrl = it },
                            label = { Text("Base URL") },
                            placeholder = { Text("https://api.deepseek.com/v1") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = model,
                            onValueChange = { model = it },
                            label = { Text("模型名称 (Model)") },
                            placeholder = { Text("deepseek-chat") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = { apiKey = it },
                            label = { Text("API Key（本地加密存储）") },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "显示或隐藏"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!aiTestResult.isNullOrBlank()) {
                            Text(
                                text = aiTestResult,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (aiTestResult.startsWith("连接成功")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { onTestAi(baseUrl, model, apiKey) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("测试连接")
                            }
                            Button(
                                onClick = { onSaveAi(baseUrl, model, apiKey) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("保存配置")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("离线发音（系统 TTS）", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(ttsStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = settings.accent == "us",
                                onClick = { onSetSpeech("us", rateSlider) },
                                label = { Text("美式发音 (US)") }
                            )
                            FilterChip(
                                selected = settings.accent == "uk",
                                onClick = { onSetSpeech("uk", rateSlider) },
                                label = { Text("英式发音 (UK)") }
                            )
                        }
                        Text("朗读语速：${"%.2f".format(rateSlider)}x", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = rateSlider,
                            onValueChange = { rateSlider = it },
                            valueRange = 0.65f..1.35f,
                            onValueChangeFinished = { onSetSpeech(settings.accent, rateSlider) }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onSpeakSample,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("试听发音")
                            }
                            OutlinedButton(
                                onClick = onOpenInstallTts,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("下载离线语音包")
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("关于 Finn学英语 v1.0.0", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "专为「半年日常交流无障碍 + 一年六级词汇量」设计的离线优先学习工具。无广告、无账号强制登录，所有学习进度本地保存。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "开源词库致谢：内置词条、音标、搭配与双语例句整理自 KyleBing/english-vocabulary（BSD 3-Clause License），感谢开源社区贡献。",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
