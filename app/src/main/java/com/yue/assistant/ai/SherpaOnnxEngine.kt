package com.yue.assistant.ai

import android.content.Context
import android.content.res.AssetManager
import com.k2fsa.sherpa.onnx.GeneratedAudio
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import com.yue.assistant.core.AppEvent
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * sherpa-onnx 本地语音引擎（内置开源模型，Apache-2.0）。
 *
 * 该引擎是 YUE 助理 TTS / ASR 的唯一实现，不依赖系统 TextToSpeech，
 * 不依赖任何网络服务，也不要求用户自行导入模型权重。
 * 模型权重随 APK 打包在 assets/sherpa/ 下，由 sherpa-onnx 的
 * AssetManager 接口直接读取并推理，全程在设备本地完成。
 *
 * 内置模型：
 *  - ASR：SenseVoice int8（中/英/日/韩/粤），model.int8.onnx + tokens.txt
 *  - TTS：VITS 中文（vits-zh-ll），model.onnx + tokens.txt + lexicon.txt
 */
@Singleton
class SherpaOnnxEngine @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val logger: AppLogger
) {
    companion object {
        // 模型在 assets 中的根目录（由 GitHub Actions 流水线下载解压后打包）
        const val ASSET_ROOT = "sherpa"

        // SenseVoice int8 ASR
        const val ASR_DIR = "$ASSET_ROOT/asr"
        const val ASR_MODEL = "$ASR_DIR/model.int8.onnx"
        const val ASR_TOKENS = "$ASR_DIR/tokens.txt"

        // VITS 中文 TTS
        const val TTS_DIR = "$ASSET_ROOT/tts"
        const val TTS_MODEL = "$TTS_DIR/model.onnx"
        const val TTS_TOKENS = "$TTS_DIR/tokens.txt"
        const val TTS_LEXICON = "$TTS_DIR/lexicon.txt"

        // 低内存设备使用单线程推理，避免线程竞争导致内存峰值过高
        const val NUM_THREADS_LOW_MEM = 1
        const val NUM_THREADS_NORMAL = 2
    }

    @Volatile private var recognizer: OfflineRecognizer? = null
    @Volatile private var tts: OfflineTts? = null
    @Volatile private var asrInitAttempted = false
    @Volatile private var ttsInitAttempted = false

    private val assetManager: AssetManager get() = context.assets

    /** 判断内置 ASR 模型文件是否齐全 */
    fun asrAssetsExist(): Boolean = assetExists(ASR_MODEL) && assetExists(ASR_TOKENS)

    /** 判断内置 TTS 模型文件是否齐全（lexicon 对部分中文 VITS 模型可选） */
    fun ttsAssetsExist(): Boolean = assetExists(TTS_MODEL) && assetExists(TTS_TOKENS)

    private fun assetExists(path: String): Boolean = try {
        assetManager.open(path).use { true }
    } catch (e: Exception) {
        false
    }

    /** 初始化离线 ASR 识别器（SenseVoice int8），线程安全且幂等 */
    @Synchronized
    fun ensureRecognizer(lowMem: Boolean): OfflineRecognizer? {
        recognizer?.let { return it }
        if (asrInitAttempted) return null
        asrInitAttempted = true
        if (!asrAssetsExist()) {
            logger.e(AppLogger.CAT_SYSTEM, "内置 ASR 模型缺失，请确认 APK 已包含 assets/sherpa/asr/")
            return null
        }
        return try {
            val modelConfig = OfflineModelConfig(
                senseVoice = OfflineSenseVoiceModelConfig(
                    model = ASR_MODEL,
                    language = "",                 // 自动检测：中/英/日/韩/粤
                    useInverseTextNormalization = true
                ),
                tokens = ASR_TOKENS,
                numThreads = if (lowMem) NUM_THREADS_LOW_MEM else NUM_THREADS_NORMAL,
                provider = "cpu"
            )
            val config = OfflineRecognizerConfig(
                modelConfig = modelConfig,
                decodingMethod = "greedy_search"
            )
            OfflineRecognizer(assetManager, config).also {
                recognizer = it
                logger.i(AppLogger.CAT_SYSTEM, "内置离线 ASR 引擎初始化成功（SenseVoice int8）")
            }
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "内置 ASR 引擎初始化失败：${e.message}")
            null
        }
    }

    /** 初始化离线 TTS 引擎（VITS 中文），线程安全且幂等 */
    @Synchronized
    fun ensureTts(lowMem: Boolean): OfflineTts? {
        tts?.let { return it }
        if (ttsInitAttempted) return null
        ttsInitAttempted = true
        if (!ttsAssetsExist()) {
            logger.e(AppLogger.CAT_SYSTEM, "内置 TTS 模型缺失，请确认 APK 已包含 assets/sherpa/tts/")
            return null
        }
        return try {
            // 中文 VITS 模型有的自带 lexicon.txt，有的使用字符级 token。
            // 存在则传入，不存在则留空（sherpa-onnx 支持无 lexicon 的中文 VITS）。
            val lexiconPath = if (assetExists(TTS_LEXICON)) TTS_LEXICON else ""
            val config = OfflineTtsConfig(
                model = OfflineTtsModelConfig(
                    vits = OfflineTtsVitsModelConfig(
                        model = TTS_MODEL,
                        tokens = TTS_TOKENS,
                        lexicon = lexiconPath
                    ),
                    numThreads = if (lowMem) NUM_THREADS_LOW_MEM else NUM_THREADS_NORMAL,
                    provider = "cpu"
                ),
                maxNumSentences = 1,
                silenceScale = 0.2f
            )
            OfflineTts(assetManager, config).also {
                tts = it
                logger.i(AppLogger.CAT_SYSTEM, "内置离线 TTS 引擎初始化成功（VITS 中文）")
            }
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "内置 TTS 引擎初始化失败：${e.message}")
            null
        }
    }

    /** 执行离线语音合成，返回 PCM 浮点采样与采样率 */
    suspend fun synthesize(text: String, speed: Float, lowMem: Boolean): GeneratedAudio? =
        withContext(Dispatchers.IO) {
            val engine = ensureTts(lowMem) ?: return@withContext null
            try {
                engine.generate(text, sid = 0, speed = speed)
            } catch (e: Exception) {
                logger.e(AppLogger.CAT_SYSTEM, "离线 TTS 合成失败：${e.message}")
                null
            }
        }

    /** 执行离线语音识别：16kHz 单声道 16bit PCM -> 文字 */
    suspend fun recognize(pcm: FloatArray, lowMem: Boolean): String = withContext(Dispatchers.IO) {
        val engine = ensureRecognizer(lowMem) ?: return@withContext ""
        try {
            val stream = engine.createStream()
            stream.acceptWaveform(pcm, 16000)
            engine.decode(stream)
            val text = engine.getResult(stream).text
            stream.release()
            text
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "离线 ASR 识别失败：${e.message}")
            ""
        }
    }

    fun emitTtsState(speaking: Boolean) = AppEvent.emit(AppEvent.Event.TtsState(speaking))

    /** 释放引擎（低内存时被守卫调用） */
    fun releaseTts() {
        try { tts?.release() } catch (e: Exception) {}
        tts = null
        ttsInitAttempted = false
    }

    fun releaseAsr() {
        try { recognizer?.release() } catch (e: Exception) {}
        recognizer = null
        asrInitAttempted = false
    }
}
