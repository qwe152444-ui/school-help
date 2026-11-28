package com.schoolhelp.app.core.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 检查更新——调用 GitHub Release API，匿名可用但要求仓库是公开的（私有仓库这个
 * 接口会直接拒绝匿名请求），这一点在项目迁移到 GitHub 后已经确认过仓库是公开的。
 *
 * 只做"查有没有新版本"，不做自动下载安装——新版本的下载安装交给用户自己去
 * GitHub Release 页面操作，这个 App 不会请求任何安装未知来源应用的权限。
 */
class UpdateChecker(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build(),
) {
    companion object {
        private const val LATEST_RELEASE_URL = "https://api.github.com/repos/qwe152444-ui/school-help/releases/latest"
        const val RELEASES_PAGE_URL = "https://github.com/qwe152444-ui/school-help/releases"
    }

    sealed interface Result {
        data class UpdateAvailable(val latestVersion: String, val releaseUrl: String) : Result
        data object UpToDate : Result
        /** 仓库还没有发布过任何 Release 时 GitHub 会返回 404，这不是错误，是正常的"还没有新版本"状态。 */
        data object NoReleaseYet : Result
        data class Error(val message: String) : Result
    }

    suspend fun checkForUpdate(currentVersion: String): Result = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(LATEST_RELEASE_URL)
                .header("Accept", "application/vnd.github+json")
                .build()

            client.newCall(request).execute().use { response ->
                if (response.code == 404) return@withContext Result.NoReleaseYet
                if (!response.isSuccessful) return@withContext Result.Error("HTTP ${response.code}")

                val body = response.body?.string().orEmpty()
                val root = JSONObject(body)
                val tagName = root.optString("tag_name", "")
                if (tagName.isBlank()) return@withContext Result.Error("接口返回数据里没有版本号")

                if (VersionComparator.isNewerThan(remote = tagName, current = currentVersion)) {
                    val htmlUrl = root.optString("html_url", RELEASES_PAGE_URL)
                    Result.UpdateAvailable(latestVersion = tagName, releaseUrl = htmlUrl)
                } else {
                    Result.UpToDate
                }
            }
        } catch (io: IOException) {
            Result.Error(io.message ?: "网络请求失败")
        } catch (e: Exception) {
            Result.Error(e.message ?: "解析响应失败")
        }
    }
}
