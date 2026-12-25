package com.example.plantcare.guide

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import com.example.plantcare.R

/** 成長階段詳細頁：接收 GrowthGuideActivity 傳來的位置並顯示照護重點。 */
class GrowthDetailActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_growth_detail)

        val guide = GROWTH_GUIDES.getOrNull(intent.getIntExtra(EXTRA_INDEX, -1))
        if (guide == null) {
            Toast.makeText(this, "找不到這個階段的資料", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        findViewById<TextView>(R.id.textName).text = guide.name
        findViewById<TextView>(R.id.textSummary).text = guide.summary
        findViewById<TextView>(R.id.textCare).text = guide.care
        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }
    }

    companion object {
        const val EXTRA_INDEX = "stage_index"
    }
}
