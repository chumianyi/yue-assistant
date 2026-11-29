package com.yue.assistant.core

/** 统一的本地操作结果封装 */
sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Failure(val error: Throwable, val message: String = error.message ?: "未知错误") : Result<Nothing>()
    object Loading : Result<Nothing>()

    inline fun <R> map(transform: (T) -> R): Result<R> = when (this) {
        is Success -> Success(transform(data))
        is Failure -> this
        is Loading -> Loading
    }

    fun getOrNull(): T? = if (this is Success) data else null
}

inline fun <T> safeCall(block: () -> T): Result<T> = try {
    Result.Success(block())
} catch (e: Throwable) {
    Result.Failure(e)
}
