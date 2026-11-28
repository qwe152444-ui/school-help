package com.schoolhelp.app.core.update

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 版本号比较——纯函数，不碰网络/JSON解析，独立测试所有边界情况。
 * 只支持语义化版本号（x.y.z 形式），GitHub tag 名允许带 "v" 前缀（如 "v0.2.0"）。
 */
class VersionComparatorTest {

    @Test
    fun `identical versions are equal`() {
        assertEquals(0, VersionComparator.compare("0.1.0", "0.1.0"))
    }

    @Test
    fun `v prefix is stripped before comparing`() {
        assertEquals(0, VersionComparator.compare("v0.1.0", "0.1.0"))
    }

    @Test
    fun `higher patch version is newer`() {
        assertEquals(1, VersionComparator.compare("0.1.1", "0.1.0").coerceIn(-1, 1))
        assertEquals(-1, VersionComparator.compare("0.1.0", "0.1.1").coerceIn(-1, 1))
    }

    @Test
    fun `higher minor version outranks any patch difference`() {
        assertEquals(1, VersionComparator.compare("0.2.0", "0.1.9").coerceIn(-1, 1))
    }

    @Test
    fun `higher major version outranks everything else`() {
        assertEquals(1, VersionComparator.compare("1.0.0", "0.99.99").coerceIn(-1, 1))
    }

    @Test
    fun `missing segments are treated as zero, not crashing`() {
        assertEquals(0, VersionComparator.compare("1.0", "1.0.0"))
    }

    @Test
    fun `non-numeric garbage falls back to treating the segment as zero instead of crashing`() {
        // 防御性：GitHub tag 名格式不一定严格遵守约定，解析不出来不应该让检查更新崩掉。
        assertEquals(0, VersionComparator.compare("abc", "0.0.0"))
    }

    // ---- isNewerThan（给调用方用的语义化包装） ----

    @Test
    fun `isNewerThan is true when remote is ahead`() {
        assert(VersionComparator.isNewerThan(remote = "0.2.0", current = "0.1.0"))
    }

    @Test
    fun `isNewerThan is false when remote is the same`() {
        assert(!VersionComparator.isNewerThan(remote = "0.1.0", current = "0.1.0"))
    }

    @Test
    fun `isNewerThan is false when remote is behind`() {
        assert(!VersionComparator.isNewerThan(remote = "0.1.0", current = "0.2.0"))
    }
}
