package com.example.plantcare

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import com.example.plantcare.data.Plant
import com.example.plantcare.data.PlantDatabase
import com.example.plantcare.data.daysUntilWater
import com.example.plantcare.data.waterStatus
import com.example.plantcare.guide.GrowthGuideActivity
import com.example.plantcare.history.NotificationHistoryActivity
import com.example.plantcare.plant.AddPlantActivity
import com.example.plantcare.plant.PlantDetailActivity
import com.example.plantcare.plant.PlantPhoto
import com.example.plantcare.reminder.ReminderService
import com.example.plantcare.weather.CITIES
import com.example.plantcare.weather.City
import com.example.plantcare.weather.WeatherApi
import com.example.plantcare.weather.careAdvice
import com.example.plantcare.weather.weatherName
import java.util.concurrent.Executors
import kotlin.math.roundToInt

/** 首頁：天氣卡、植物列表、提醒開關，以及前往其他頁面的入口。 */
class MainActivity : Activity() {

    private val networkExecutor = Executors.newSingleThreadExecutor()
    private var weatherRequest = 0

    private lateinit var adapter: PlantAdapter
    private lateinit var citySpinner: Spinner
    private lateinit var weatherText: TextView
    private lateinit var adviceText: TextView
    private lateinit var reminderButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        weatherText = findViewById<TextView>(R.id.textWeather)
        adviceText = findViewById<TextView>(R.id.textAdvice)
        reminderButton = findViewById<Button>(R.id.buttonReminder)

        setUpPlantList()
        setUpCitySpinner()

        findViewById<View>(R.id.cardWeather).setOnClickListener { loadWeather() }
        findViewById<Button>(R.id.buttonAdd).setOnClickListener {
            startActivity(Intent(this, AddPlantActivity::class.java))
        }
        findViewById<Button>(R.id.buttonHistory).setOnClickListener {
            startActivity(Intent(this, NotificationHistoryActivity::class.java))
        }
        findViewById<Button>(R.id.buttonGuide).setOnClickListener {
            startActivity(Intent(this, GrowthGuideActivity::class.java))
        }
        reminderButton.setOnClickListener { toggleReminder() }
    }

    override fun onResume() {
        super.onResume()
        refreshPlants()
        showReminderState(ReminderService.isRunning)
    }

    override fun onDestroy() {
        networkExecutor.shutdownNow()
        super.onDestroy()
    }

    // ---- 植物列表 ----

    private fun setUpPlantList() {
        adapter = PlantAdapter()
        val listView = findViewById<ListView>(R.id.listPlants)
        listView.adapter = adapter
        listView.emptyView = findViewById<View>(R.id.textEmpty)
        listView.setOnItemClickListener { _, _, position, _ ->
            adapter.getItem(position)?.let { plant ->
                val intent = Intent(this, PlantDetailActivity::class.java)
                intent.putExtra(PlantDetailActivity.EXTRA_PLANT_ID, plant.id)
                startActivity(intent)
            }
        }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            adapter.getItem(position)?.let { confirmDelete(it) }
            true
        }
    }

    private fun refreshPlants() {
        adapter.clear()
        adapter.addAll(PlantDatabase.get(this).plants())
    }

    private fun confirmDelete(plant: Plant) {
        AlertDialog.Builder(this)
            .setTitle("刪除「${plant.name}」？")
            .setMessage("照護紀錄和照片會一起刪除，無法復原。")
            .setPositiveButton("刪除") { _, _ ->
                PlantDatabase.get(this).deletePlant(plant.id)
                PlantPhoto.file(this, plant.id).delete()
                refreshPlants()
                Toast.makeText(this, "已刪除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    // ---- 天氣 ----

    private fun setUpCitySpinner() {
        val prefs = getSharedPreferences("settings", MODE_PRIVATE)
        citySpinner = findViewById<Spinner>(R.id.spinnerCity)
        citySpinner.adapter =
            ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, CITIES)
        citySpinner.setSelection(prefs.getInt("city", 0).coerceIn(CITIES.indices))
        // 畫面第一次顯示時也會觸發 onItemSelected，所以不用另外載入天氣
        citySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                prefs.edit().putInt("city", position).apply()
                loadWeather()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
    }

    private fun loadWeather() {
        val city: City = CITIES[citySpinner.selectedItemPosition.coerceIn(CITIES.indices)]
        val request = ++weatherRequest
        weatherText.text = "讀取天氣中…"
        adviceText.text = ""

        networkExecutor.execute {
            val result = runCatching { WeatherApi.fetch(city) }
            runOnUiThread {
                // 切換城市後，舊的回應就不要再顯示
                if (isDestroyed || request != weatherRequest) return@runOnUiThread
                result.onSuccess { weather ->
                    weatherText.text = "${weatherName(weather.code)}　" +
                        "${weather.temperature.roundToInt()}°C　" +
                        "濕度 ${weather.humidity}%　降雨 ${weather.rainChance}%"
                    adviceText.text = careAdvice(weather)
                }.onFailure { error ->
                    Log.w("MainActivity", "天氣讀取失敗", error)
                    weatherText.text = "天氣讀取失敗"
                    adviceText.text = "請確認網路，再點一下這裡重試。"
                }
            }
        }
    }

    // ---- 澆水提醒 ----

    private fun toggleReminder() {
        if (ReminderService.isRunning) {
            ReminderService.stop(this)
            showReminderState(false)
            Toast.makeText(this, "已關閉澆水提醒", Toast.LENGTH_SHORT).show()
        } else if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
        } else {
            startReminder()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_NOTIFICATIONS) return
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            startReminder()
        } else {
            Toast.makeText(this, "沒有通知權限，請到系統設定開啟", Toast.LENGTH_LONG).show()
        }
    }

    private fun startReminder() {
        ReminderService.start(this)
        showReminderState(true)
        Toast.makeText(this, "已開啟澆水提醒", Toast.LENGTH_SHORT).show()
    }

    private fun showReminderState(running: Boolean) {
        reminderButton.text = if (running) "關閉提醒" else "開啟提醒"
    }

    private inner class PlantAdapter : ArrayAdapter<Plant>(this, R.layout.item_plant) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_plant, parent, false)
            val plant = getItem(position) ?: return view
            view.findViewById<TextView>(R.id.textName).text = plant.name
            view.findViewById<TextView>(R.id.textStatus).text = waterStatus(daysUntilWater(plant))
            return view
        }
    }

    companion object {
        private const val POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"
        private const val REQUEST_NOTIFICATIONS = 1
    }
}
