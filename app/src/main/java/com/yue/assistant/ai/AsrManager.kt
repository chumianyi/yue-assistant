package com.yue.assistant.ai

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.yue.assistant.core.Result
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地 ASR 语音识别（内置开源模型，纯离线）。
 *
 * 点击语音按钮后麦克风录音，采集的语音交给内置 sherpa-onnx SenseVoice
 * 模型转文字。音频数据全程只在设备本地处理，不上传任何服务器。
 * 模型权重随 APK 打包，断网可用，无需用户导入。
 */
@Singleton
class AsrManager @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context,
    private val prefs: SettingsDataStore,
    private val engine: SherpaOnnxEngine,
    private val logger: AppLogger
) {
    companion object {
        const val SAMPLE_RATE = 16000
    }

    private var recorder: AudioRecord? = null
    private var writeThread: Thread? = null
    @Volatile private var recording = false

    fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /** 内置识别模型是否就绪 */
    fun isReady(): Boolean = engine.asrAssetsExist()

    /** 开始录音，原始 16bit PCM 仅写入本机私有目录 */
    fun startRecording(outputFile: File): Boolean {
        if (!hasPermission()) return false
        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return false
        recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "录音初始化失败：${e.message}")
            return false
        }
        return try {
            recorder?.startRecording()
            recording = true
            val buffer = ByteArray(minBuf * 2)
            writeThread = Thread {
                outputFile.outputStream().use { out ->
                    while (recording) {
                        val read = recorder?.read(buffer, 0, buffer.size) ?: 0
                        if (read > 0) out.write(buffer, 0, read)
                    }
                }
            }.also { it.start() }
            true
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "录音启动失败：${e.message}")
            false
        }
    }

    /** 停止录音并本地识别，返回文字 */
    suspend fun stopAndRecognize(recordedFile: File): Result<String> = withContext(Dispatchers.IO) {
        recording = false
        try { recorder?.stop() } catch (e: Exception) {}
        try { recorder?.release() } catch (e: Exception) {}
        recorder = null
        try { writeThread?.join(1000) } catch (e: Exception) {}
        writeThread = null

        if (!recordedFile.exists() || recordedFile.length() < 640) {
            return@withContext Result.Success("")
        }
        val lowMem = prefs.getOnce(SettingsDataStore.Keys.AUTO_LOW_MEM, false)
        val samples = readPcmAsFloat(recordedFile)
        if (samples.isEmpty()) return@withContext Result.Success("")
        try {
            val text = engine.recognize(samples, lowMem)
            logger.i(AppLogger.CAT_SYSTEM, "本地 ASR 识别完成：${text.take(40)}")
            Result.Success(text)
        } catch (e: Exception) {
            logger.e(AppLogger.CAT_SYSTEM, "本地 ASR 失败：${e.message}")
            Result.Failure(e)
        }
    }

    /** 16bit 小端 PCM -> FloatArray [-1,1] */
    private fun readPcmAsFloat(file: File): FloatArray {
        val bytes = file.readBytes()
        val count = bytes.size / 2
        if (count == 0) return FloatArray(0)
        val out = FloatArray(count)
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).use { buf ->
            for (i in 0 until count) {
                out[i] = buf.short / 32768f
            }
        }
        return out
    }

    fun isRecording() = recording

    fun release() {
        recording = false
        try { recorder?.stop() } catch (e: Exception) {}
        try { recorder?.release() } catch (e: Exception) {}
        recorder = null
    }
}
