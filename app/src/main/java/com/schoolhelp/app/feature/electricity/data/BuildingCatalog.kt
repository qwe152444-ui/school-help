package com.schoolhelp.app.feature.electricity.data

/**
 * 楼栋名称 -> buildingId 对照表，来自 APK 反编译出的常量
 * （见 电费查询接口说明.md 第 2.4 节），不是猜测或编造的数据。
 * 没有在表里的楼栋，用户可以在设置里手动填 buildingId。
 */
object BuildingCatalog {

    data class Building(val id: String, val name: String)

    val knownBuildings: List<Building> = listOf(
        Building("6", "辰25#楼"),
        Building("4", "辰22#楼"),
        Building("2", "辰21#楼"),
        Building("8", "辰20#楼"),
        Building("10", "辰19#楼"),
        Building("12", "辰18#楼"),
        Building("14", "辰17#楼"),
        Building("52", "辰16#楼"),
        Building("50", "辰15#楼"),
        Building("49", "辰14#楼"),
        Building("46", "辰13#楼"),
        Building("44", "辰12#楼"),
        Building("42", "辰11#楼"),
        Building("21", "辰06#楼"),
        Building("25", "辰05#楼"),
        Building("61", "新13#楼"),
        Building("60", "新12#楼"),
        Building("19", "新11#楼"),
        Building("38", "新10#楼"),
        Building("57", "新09#楼"),
        Building("17", "新08#楼"),
        Building("36", "新07#楼"),
        Building("56", "新06#楼"),
        Building("34", "新05#楼"),
        Building("32", "新04#楼"),
        Building("30", "新03#楼"),
        Building("28", "新02#楼"),
        Building("26", "新01#楼"),
        Building("63", "滨05#楼"),
        Building("16", "滨04#楼"),
        Building("15", "滨03#楼"),
        Building("37", "滨01#楼"),
        Building("65", "梦溪7-1栋"),
        Building("66", "梦溪7-2栋"),
        Building("67", "梦溪7-3栋"),
        Building("68", "梦溪7-4栋"),
        Building("69", "梦溪7-5栋"),
        Building("70", "梦溪7-6栋"),
        Building("71", "梦溪7-7栋"),
        Building("72", "梦溪7-8栋"),
        Building("74", "梦溪7-9-A栋"),
        Building("73", "梦溪7-9-B栋"),
        Building("75", "梦溪7-9-C栋"),
    )

    fun findById(buildingId: String): Building? = knownBuildings.firstOrNull { it.id == buildingId }
}
