package com.example.plantcare.plant

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.airbnb.lottie.LottieAnimationView
import com.example.plantcare.R
import com.example.plantcare.data.CareRecord
import com.example.plantcare.data.CareType
import com.example.plantcare.data.PlantDatabase
import com.example.plantcare.data.daysUntilWater
import com.example.plantcare.data.waterStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 植物詳細頁：照片、下次澆水時間、照護紀錄，澆水時播放 Lottie 動畫。 */
class PlantDetailActivity : Activity() {

    private var plantId = -1L
    private lateinit var adapter: CareAdapter
    private lateinit var animation: LottieAnimationView
    private lateinit var noteInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plant_detail)

        plantId = intent.getLongExtra(EXTRA_PLANT_ID, -1L)
        noteInput = findViewById<EditText>(R.id.editNote)
        animation = findViewById<LottieAnimationView>(R.id.animationWatering)
        animation.setAnimation("watering.json") // app/src/main/assets/watering.json

        adapter = CareAdapter()
        val listView = findViewById<ListView>(R.id.listCare)
        listView.adapter = adapter
        listView.emptyView = findViewById<View>(R.id.textEmpty)

        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.buttonPhoto).setOnClickListener {
            val intent = Intent(this, CameraActivity::class.java)
            intent.putExtra(EXTRA_PLANT_ID, plantId)
            startActivity(intent)
        }
        findViewById<Button>(R.id.buttonWater).setOnClickListener { record(CareType.WATER) }
        findViewById<Button>(R.id.buttonFertilize).setOnClickListener { record(CareType.FERTILIZE) }
        findViewById<Button>(R.id.buttonPrune).setOnClickListener { record(CareType.PRUNE) }
    }

    /** 從相機頁回來時也會執行，所以新照片會馬上顯示。 */
    override fun onResume() {
        super.onResume()
        refresh()
        val photo = PlantPhoto.load(this, plantId)
        if (photo != null) findViewById<ImageView>(R.id.imagePhoto).setImageBitmap(photo)
    }

    private fun record(type: CareType) {
        PlantDatabase.get(this).addCare(plantId, type, noteInput.text.toString().trim())
        noteInput.text.clear()
        refresh()
        if (type == CareType.WATER) animation.playAnimation()
        Toast.makeText(this, "已記錄：${type.label}", Toast.LENGTH_SHORT).show()
    }

    private fun refresh() {
        val database = PlantDatabase.get(this)
        val plant = database.plant(plantId)
        if (plant == null) {
            Toast.makeText(this, "找不到這棵植物", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        findViewById<TextView>(R.id.textName).text = plant.name
        findViewById<TextView>(R.id.textStatus).text =
            "每 ${plant.intervalDays} 天澆水・${waterStatus(daysUntilWater(plant))}"
        adapter.clear()
        adapter.addAll(database.cares(plantId))
    }

    private inner class CareAdapter : ArrayAdapter<CareRecord>(this, R.layout.item_care) {

        private val timeFormat = SimpleDateFormat("MM/dd HH:mm", Locale.TAIWAN)

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_care, parent, false)
            val record = getItem(position) ?: return view
            view.findViewById<TextView>(R.id.textType).text = record.type.label
            view.findViewById<TextView>(R.id.textTime).text = timeFormat.format(Date(record.time))
            val note = view.findViewById<TextView>(R.id.textNote)
            note.text = record.note
            note.visibility = if (record.note.isEmpty()) View.GONE else View.VISIBLE
            return view
        }
    }

    companion object {
        const val EXTRA_PLANT_ID = "plant_id"
    }
}
