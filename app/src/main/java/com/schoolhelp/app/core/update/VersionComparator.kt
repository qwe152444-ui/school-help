package com.schoolhelp.app.core.update

/**
 * 语义化版本号比较——纯函数，和网络/JSON解析解耦。GitHub Release 的 tag 名允许带
 * "v" 前缀（如 "v0.2.0"），解析失败的片段按 0 处理，不让检查更新这个非核心功能
 * 因为一个格式不规范的 tag 名就崩掉。
 */
object VersionComparator {

    /** @return 负数表示 a < b，0 表示相等，正数表示 a > b（和 Comparator 约定一致）。 */
    fun compare(a: String, b: String): Int {
        val partsA = parse(a)
        val partsB = parse(b)
        for (i in 0 until 3) {
            val diff = partsA[i] - partsB[i]
            if (diff != 0) return diff
        }
        return 0
    }

    /** 语义化包装——"远端版本是否比当前版本更新"，调用方不用自己记 compare() 的返回值约定。 */
    fun isNewerThan(remote: String, current: String): Boolean = compare(remote, current) > 0

    private fun parse(version: String): IntArray {
        val stripped = version.trimStart('v', 'V')
        val segments = stripped.split(".").map { it.toIntOrNull() ?: 0 }
        return IntArray(3) { index -> segments.getOrElse(index) { 0 } }
    }
}
