package com.example.plantcare.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** lastWatered 是最後一次澆水的時間（毫秒），還沒澆過就是 null。 */
data class Plant(
    val id: Long,
    val name: String,
    val intervalDays: Int,
    val lastWatered: Long?
)

enum class CareType(val label: String) {
    WATER("澆水"),
    FERTILIZE("施肥"),
    PRUNE("修剪")
}

data class CareRecord(val type: CareType, val note: String, val time: Long)

data class Notice(val id: Long, val title: String, val message: String, val time: Long)

/**
 * 距離下次澆水還有幾天：0 是今天，負數是已經晚了幾天。
 * 用日期比較，所以昨天晚上澆水、今天早上看也算過了一天。
 * 還沒澆過水的植物回傳 null。
 */
fun daysUntilWater(
    plant: Plant,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): Int? {
    val last = plant.lastWatered ?: return null
    val nextDate = Instant.ofEpochMilli(last).atZone(zone).toLocalDate()
        .plusDays(plant.intervalDays.toLong())
    return ChronoUnit.DAYS.between(today, nextDate).toInt()
}

fun waterStatus(days: Int?): String = when {
    days == null -> "還沒有澆水紀錄"
    days < 0 -> "已經晚了 ${-days} 天"
    days == 0 -> "今天要澆水"
    else -> "$days 天後澆水"
}
