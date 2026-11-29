package com.yue.assistant.ai

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.yue.assistant.core.Result
import com.yue.assistant.data.db.entity.SearchCacheEntity
import com.yue.assistant.data.prefs.SettingsDataStore
import com.yue.assistant.data.repository.MiscRepository
import com.yue.assistant.util.AppLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 联网搜索：调用必应（Bing）搜索 API，检索资料后整理为简洁口语化内容，
 * 搜索结果缓存至本地数据库。
 */
@Singleton
class SearchClient @Inject constructor(
    private val prefs: SettingsDataStore,
    private val misc: MiscRepository,
    private val logger: AppLogger
) {
    private val gson = Gson()

    suspend fun search(query: String): Result<String> = withContext(Dispatchers.IO) {
        // 先查本地缓存
        val hash = hash(query)
        misc.searchCache(hash)?.let { cache ->
            misc.hitSearch(hash)
            return@withContext Result.Success(cache.resultJson)
        }
        val apiKey = prefs.getOnce(SettingsDataStore.Keys.BING_SUBSCRIPTION_KEY, "")
        if (apiKey.isBlank()) {
            return@withContext Result.Failure(IllegalArgumentException("未配置 Bing 搜索 API Key，请到设置页填写"))
        }
        try {
            val url = "https://api.bing.microsoft.com/v7.0/search?q=${URLEncoder.encode(query, "UTF-8")}&count=5&setLang=zh-CN"
            val req = Request.Builder().url(url).header("Ocp-Apim-Subscription-Key", apiKey).build()
            val client = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS).build()
            val resp = client.newCall(req).execute()
            if (!resp.isSuccessful) return@withContext Result.Failure(java.io.IOException("Bing 搜索错误：HTTP ${resp.code}"))
            val raw = resp.body?.string().orEmpty()
            val obj = gson.fromJson(raw, JsonObject::class.java)
            val pages = obj?.getAsJsonObject("webPages")?.getAsJsonArray("value")
            val summary = StringBuilder("搜索「$query」的结果：\n")
            if (pages != null && pages.size() > 0) {
                for (i in 0 until minOf(pages.size(), 5)) {
                    val item = pages[i].asJsonObject
                    val name = item.get("name")?.asString.orEmpty()
                    val snippet = item.get("snippet")?.asString.orEmpty()
                    val link = item.get("url")?.asString.orEmpty()
                    summary.append("${i + 1}. $name：$snippet（$link）\n")
                }
            } else summary.append("未找到相关结果。")
            val result = summary.toString()
            misc.saveSearchCache(SearchCacheEntity(queryHash = hash, query = query, resultJson = result))
            logger.i(AppLogger.CAT_API, "Bing 搜索完成并缓存：${query.take(30)}")
            Result.Success(result)
        } catch (e: Exception) { logger.e(AppLogger.CAT_API, "Bing 搜索失败：${e.message}"); Result.Failure(e) }
    }

    private fun hash(s: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(s.toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
