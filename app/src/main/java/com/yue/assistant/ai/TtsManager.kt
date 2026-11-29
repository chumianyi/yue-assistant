package com.yue.assistant.ai

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地 TTS 语音合成（内置开源模型，纯离线）。
 *
 * 使用 sherpa-onnx VITS 中文模型直接在本机合成语音，通过 AudioTrack 播放。
 * 不依赖系统 TextToSpeech，不依赖网络，也不需要用户导入模型权重。
 * 智能体输出的所有文字会自动送入此模块播报，可在设置中关闭。
 */
@Singleton
class TtsManager @Inject constructor(
    private val prefs: SettingsDataStore,
    private val engine: SherpaOnnxEngine,
    private val logger: AppLogger
) {
    private val scope = CoroutineScope(Dispatchers.IO + Job())
    @Volatile private var audioTrack: AudioTrack? = null
    @Volatile private var speaking = false
    @Volatile private var currentJob: Job? = null

    /** 播报文字（自动播报开关打开时被调用） */
    fun speak(text: String) {
        val cleaned = cleanForSpeech(text)
        if (cleaned.isBlank()) return
        // 打断上一次播报：新内容到来时立即停止当前播放
        stop()
        currentJob?.cancel()
        currentJob = scope.launch {
            if (!prefs.getOnce(SettingsDataStore.Keys.AUTO_TTS, true)) return@launch
            val lowMem = prefs.getOnce(SettingsDataStore.Keys.AUTO_LOW_MEM, false)
            val speed = prefs.getOnce(SettingsDataStore.Keys.TTS_RATE, 1.0f)
            try {
                val audio = engine.synthesize(cleaned, speed, lowMem)
                if (audio == null) {
                    logger.w(AppLogger.CAT_SYSTEM, "TTS 合成返回空，跳过播报")
                    return@launch
                }
                playPcm(audio.samples, audio.sampleRate)
            } catch (e: Exception) {
                logger.e(AppLogger.CAT_SYSTEM, "本地 TTS 播报失败：${e.message}")
                engine.emitTtsState(false)
            }
        }
    }

    /** 用 AudioTrack 播放浮点 PCM（[-1,1]），全程本地 */
    private fun playPcm(samples: FloatArray, sampleRate: Int) {
        if (samples.isEmpty()) return
        releaseTrack()
        val bufSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val size = maxOf(bufSize, samples.size * 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(size)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        audioTrack = track
        try {
            track.play()
            speaking = true
            engine.emitTtsState(true)
            // Float [-1,1] -> 16bit PCM
            val pcm = ByteArray(samples.size * 2)
            for (i in samples.indices) {
                val s = samples[i].coerceIn(-1f, 1f)
                val v = (s * 32767).toInt()
                pcm[i * 2] = (v and 0xFF).toByte()
                pcm[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
            }
            var offset = 0
            val chunk = 4096
            while (offset < pcm.size && speaking) {
                val len = minOf(chunk, pcm.size - offset)
                track.write(pcm, offset, len)
                offset += len
            }
            track.stop()
        } finally {
            speaking = false
            engine.emitTtsState(false)
            releaseTrack()
        }
    }

    private fun releaseTrack() {
        try { audioTrack?.stop() } catch (e: Exception) {}
        try { audioTrack?.release() } catch (e: Exception) {}
        audioTrack = null
    }

    /** 停止当前播报 */
    fun stop() {
        speaking = false
        releaseTrack()
        engine.emitTtsState(false)
    }

    fun shutdown() {
        currentJob?.cancel()
        stop()
    }

    /** 清理不适合播报的符号与分隔符 */
    private fun cleanForSpeech(text: String): String = text
        .replace("|||", "，")
        .replace(Regex("[#*>`\\[\\]]"), "")
        .replace(Regex("\\(http[^)]*\\)"), "")
        .trim()

    /** 内置模型是否已就绪（模型文件随 APK 打包，存在即就绪） */
    fun isReady(): Boolean = engine.ttsAssetsExist()
}
