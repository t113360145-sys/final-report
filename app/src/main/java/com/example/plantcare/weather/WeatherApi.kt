package com.example.plantcare.weather

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

data class City(val name: String, val latitude: Double, val longitude: Double) {
    override fun toString() = name // Spinner 會直接顯示這個文字
}

val CITIES = listOf(
    City("虎尾", 23.708, 120.432),
    City("台北", 25.033, 121.565),
    City("台中", 24.148, 120.674),
    City("台南", 22.999, 120.227),
    City("高雄", 22.627, 120.301),
    City("花蓮", 23.987, 121.601)
)

data class Weather(
    val temperature: Double,
    val humidity: Int,
    val code: Int,
    val rainChance: Int
)

/** 外部 API：Open-Meteo 天氣預報（非商業使用免金鑰）。 */
object WeatherApi {

    /** 會連網，只能在背景執行緒呼叫。 */
    fun fetch(city: City): Weather {
        val url = URL(
            "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current=temperature_2m,relative_humidity_2m,weather_code" +
                "&daily=precipitation_probability_max" +
                "&timezone=Asia%2FTaipei&forecast_days=1"
        )
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        try {
            val status = connection.responseCode
            if (status != HttpURLConnection.HTTP_OK) throw IOException("HTTP $status")
            return parse(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    fun parse(json: String): Weather {
        val root = JSONObject(json)
        val current = root.getJSONObject("current")
        val daily = root.getJSONObject("daily")
        return Weather(
            temperature = current.getDouble("temperature_2m"),
            humidity = current.getInt("relative_humidity_2m"),
            code = current.getInt("weather_code"),
            rainChance = daily.getJSONArray("precipitation_probability_max").getInt(0)
        )
    }
}

/** 把 WMO 天氣代碼轉成中文。 */
fun weatherName(code: Int): String = when (code) {
    0 -> "晴天"
    1, 2 -> "晴時多雲"
    3 -> "陰天"
    45, 48 -> "有霧"
    in 51..57 -> "毛毛雨"
    in 61..67 -> "下雨"
    in 71..77 -> "下雪"
    in 80..82 -> "陣雨"
    85, 86 -> "陣雪"
    in 95..99 -> "雷雨"
    else -> "未知天氣"
}

/** 依天氣給照護建議，由最需要注意的情況開始判斷。 */
fun careAdvice(weather: Weather): String = when {
    weather.rainChance >= 70 -> "可能會下雨，戶外盆栽今天先不用急著澆水。"
    weather.temperature >= 33 -> "天氣很熱，清晨或傍晚澆水，避開中午。"
    weather.temperature <= 12 -> "氣溫偏低，把怕冷的植物移到室內。"
    weather.humidity >= 85 -> "濕度很高，注意通風，避免發霉。"
    else -> "天氣穩定，照平常的步調照顧就好。"
}
