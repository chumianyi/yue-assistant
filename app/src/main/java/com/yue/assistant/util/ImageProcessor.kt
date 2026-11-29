package com.yue.assistant.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 本地图片处理：绿幕抠图算法。
 * 自动抠除图片绿色背景，提取主体用于智能体形象展示。运算全部在本地完成，图片不上传。
 */
@Singleton
class ImageProcessor @Inject constructor() {

    /**
     * 绿幕抠图：遍历像素，识别绿色背景（G 明显高于 R/B）并将 alpha 置 0，
     * 边缘做半透明羽化，让主体提取更自然。
     */
    fun removeGreenScreen(file: File): Bitmap {
        val src = BitmapFactory.decodeFile(file.absolutePath) ?: return Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
        val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
        val w = bmp.width
        val h = bmp.height
        val pixels = IntArray(w * h)
        bmp.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val r = Color.red(c)
            val g = Color.green(c)
            val b = Color.blue(c)
            // 绿色判定：G 通道显著高于 R 和 B
            val greenScore = g - (r + b) / 2f
            val alpha = when {
                greenScore > 60 -> 0
                greenScore > 30 -> (((60 - greenScore) / 30f) * 255).toInt()
                else -> 255
            }
            pixels[i] = (alpha shl 24) or (r shl 16) or (g shl 8) or b
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h)
        return bmp
    }

    /** 保存 Bitmap 到本地 PNG 文件 */
    fun saveBitmap(bitmap: Bitmap, out: File): Boolean = try {
        out.parentFile?.mkdirs()
        out.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        true
    } catch (e: Exception) { false }

    /** 按比例压缩图片，用于缓存节省空间（低内存设备友好） */
    fun compress(file: File, maxDim: Int = 1024): Bitmap? {
        val bmp = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
        if (ratio >= 1f) return bmp
        return Bitmap.createScaledBitmap(bmp, (bmp.width * ratio).toInt(), (bmp.height * ratio).toInt(), true)
    }
}
