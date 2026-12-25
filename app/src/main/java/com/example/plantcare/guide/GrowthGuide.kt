package com.example.plantcare.guide

data class GrowthGuide(val name: String, val summary: String, val care: String)

/** 番茄四個成長階段的照護重點。 */
val GROWTH_GUIDES = listOf(
    GrowthGuide(
        "生長期", "長出枝葉，還沒有花或果實",
        "・放在日照充足的位置\n・表土乾了再澆，澆到盆底出水\n・黃掉的老葉可以剪掉，保持通風"
    ),
    GrowthGuide(
        "開花期", "出現黃色小花",
        "・水分保持穩定，忽乾忽濕容易落花\n・輕輕搖動花序，幫助授粉\n・氮肥過多會只長葉子，改用磷鉀比例較高的肥料"
    ),
    GrowthGuide(
        "未成熟", "結出綠色果實",
        "・維持固定的澆水頻率，減少裂果\n・果實變重時用支架固定枝條\n・檢查葉片背面有沒有蟲"
    ),
    GrowthGuide(
        "成熟", "果實轉紅，可以採收",
        "・果實整顆轉紅就能採收\n・採收前略減澆水，避免裂果\n・熟果盡快採下，留在植株上容易裂開或招蟲"
    )
)
