package com.schoolhelp.app.feature.electricity.data

/**
 * 从接口返回的 errmsg 文案里提取余额数值——逐字对照
 * 电费查询接口说明.md 第 3 节的取值规则，和随附 查电费.py 的 balance_of() 保持一致：
 * 先匹配"剩余电量(\d+\.\d+)"，失败再匹配"(\d+\.\d+)度"，都不中就只有错误文案。
 */
object ElectricityParser {

    private val primaryPattern = Regex("""剩余电量(\d+\.\d+)""")
    private val fallbackPattern = Regex("""(\d+\.\d+)度""")

    fun extractBalance(errMsg: String): Double? {
        primaryPattern.find(errMsg)?.let { return it.groupValues[1].toDoubleOrNull() }
        fallbackPattern.find(errMsg)?.let { return it.groupValues[1].toDoubleOrNull() }
        return null
    }
}
