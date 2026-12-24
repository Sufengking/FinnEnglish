package com.finnenglish.app.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class SpeechManager(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var currentAccent: String = "us"
    private var currentRate: Float = 0.95f

    private var speechRecognizer: SpeechRecognizer? = null

    private val _ttsStatus = MutableStateFlow("正在初始化离线发音…")
    val ttsStatus: StateFlow<String> = _ttsStatus.asStateFlow()

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    init {
        initTts()
    }

    private fun initTts() {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    applyLocale(currentAccent)
                } else {
                    isTtsReady = false
                    _ttsStatus.value = "系统未检测到可用语音引擎"
                }
            }
        }.onFailure {
            _ttsStatus.value = "初始化发音引擎失败"
        }
    }

    fun updateConfig(accent: String, rate: Float) {
        currentAccent = accent
        currentRate = rate.coerceIn(0.6f, 1.5f)
        if (isTtsReady) {
            applyLocale(accent)
            tts?.setSpeechRate(currentRate)
        }
    }

    private fun applyLocale(accent: String) {
        val engine = tts ?: return
        val locale = if (accent == "uk") Locale.UK else Locale.US
        val result = engine.setLanguage(locale)
        engine.setSpeechRate(currentRate)
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            val fallback = engine.setLanguage(Locale.ENGLISH)
            _ttsStatus.value = if (fallback == TextToSpeech.LANG_MISSING_DATA || fallback == TextToSpeech.LANG_NOT_SUPPORTED) {
                "缺少英语离线语音包，可在设置中一键下载"
            } else {
                "已就绪（使用系统英语语音）"
            }
        } else {
            val offlineReady = engine.voices?.any {
                it.locale.language == "en" && !it.isNetworkConnectionRequired
            } ?: false
            _ttsStatus.value = if (offlineReady) {
                "离线${if (accent == "uk") "英音" else "美音"}已就绪"
            } else {
                "已就绪（建议下载离线英语语音包）"
            }
        }
    }

    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (!isTtsReady) {
            initTts()
            return
        }
        runCatching {
            tts?.setSpeechRate(currentRate)
            tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "finn_${System.currentTimeMillis()}")
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    fun openInstallTtsData() {
        runCatching {
            val intent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                val fallback = Intent("com.android.settings.TTS_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            }
        }
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("当前设备未提供系统语音识别服务，可直接输入英文。")
            return
        }
        stopListening()
        runCatching {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _isListening.value = true
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {
                    _isListening.value = false
                }

                override fun onError(error: Int) {
                    _isListening.value = false
                    val msg = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "麦克风采集异常"
                        SpeechRecognizer.ERROR_NO_MATCH -> "没有听清，请再说一遍"
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "未检测到说话"
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "请先允许麦克风权限"
                        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "语音识别需要网络或下载系统离线英语识别包"
                        else -> "语音识别暂时不可用，可直接输入英文"
                    }
                    onError(msg)
                }

                override fun onResults(results: Bundle?) {
                    _isListening.value = false
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = list?.firstOrNull().orEmpty().trim()
                    if (text.isNotBlank()) onResult(text) else onError("未识别到内容")
                }

                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (currentAccent == "uk") "en-GB" else "en-US")
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            recognizer.startListening(intent)
        }.onFailure {
            _isListening.value = false
            onError("启动语音识别失败，可直接打字练习。")
        }
    }

    fun stopListening() {
        _isListening.value = false
        runCatching {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
        speechRecognizer = null
    }

    fun shutdown() {
        stopListening()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        isTtsReady = false
    }
}
