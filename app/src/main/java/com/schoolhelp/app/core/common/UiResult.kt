package com.schoolhelp.app.core.common

/**
 * 统一的异步结果包装——UI 层只认这三种状态，不自己判断业务逻辑。
 */
sealed interface UiResult<out T> {
    data object Loading : UiResult<Nothing>
    data class Success<T>(val data: T) : UiResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiResult<Nothing>
}

inline fun <T> UiResult<T>.onSuccess(action: (T) -> Unit): UiResult<T> {
    if (this is UiResult.Success) action(data)
    return this
}
