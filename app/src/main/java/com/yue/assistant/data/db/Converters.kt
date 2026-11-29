package com.yue.assistant.data.db

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Room 类型转换器：把列表、映射等复杂类型序列化为 JSON 字符串存储。
 */
class Converters {
    private val gson = Gson()

    @TypeConverter
    fun stringListToJson(value: List<String>?): String? = value?.let { gson.toJson(it) }

    @TypeConverter
    fun jsonToStringList(value: String?): List<String>? = value?.let {
        try { gson.fromJson(it, object : TypeToken<List<String>>() {}.type) } catch (e: Exception) { null }
    }

    @TypeConverter
    fun mapToJson(value: Map<String, String>?): String? = value?.let { gson.toJson(it) }

    @TypeConverter
    fun jsonToMap(value: String?): Map<String, String>? = value?.let {
        try { gson.fromJson(it, object : TypeToken<Map<String, String>>() {}.type) } catch (e: Exception) { null }
    }

    @TypeConverter
    fun longListToJson(value: List<Long>?): String? = value?.let { gson.toJson(it) }

    @TypeConverter
    fun jsonToLongList(value: String?): List<Long>? = value?.let {
        try { gson.fromJson(it, object : TypeToken<List<Long>>() {}.type) } catch (e: Exception) { null }
    }

    @TypeConverter
    fun stringToLong(value: String?): Long? = value?.toLongOrNull()

    @TypeConverter
    fun longToString(value: Long?): String? = value?.toString()
}
