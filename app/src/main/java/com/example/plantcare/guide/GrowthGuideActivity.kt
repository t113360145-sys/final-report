package com.example.plantcare.guide

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import com.example.plantcare.R

/** 成長圖鑑列表：點選階段後，用 Intent 把位置傳給詳細頁。 */
class GrowthGuideActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_growth_guide)

        val listView = findViewById<ListView>(R.id.listStages)
        listView.adapter = StageAdapter()
        listView.setOnItemClickListener { _, _, position, _ ->
            val intent = Intent(this, GrowthDetailActivity::class.java)
            intent.putExtra(GrowthDetailActivity.EXTRA_INDEX, position)
            startActivity(intent)
        }
        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }
    }

    private inner class StageAdapter :
        ArrayAdapter<GrowthGuide>(this, R.layout.item_growth_stage, GROWTH_GUIDES) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_growth_stage, parent, false)
            val guide = GROWTH_GUIDES[position]
            view.findViewById<TextView>(R.id.textName).text = guide.name
            view.findViewById<TextView>(R.id.textSummary).text = guide.summary
            return view
        }
    }
}
