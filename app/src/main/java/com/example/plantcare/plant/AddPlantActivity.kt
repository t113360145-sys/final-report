package com.example.plantcare.plant

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.NumberPicker
import android.widget.Toast
import com.example.plantcare.R
import com.example.plantcare.data.PlantDatabase

/** 新增植物頁：輸入名稱，選擇幾天澆一次水。 */
class AddPlantActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_add_plant)

        val nameInput = findViewById<EditText>(R.id.editName)
        val intervalPicker = findViewById<NumberPicker>(R.id.pickerInterval)
        intervalPicker.minValue = 1
        intervalPicker.maxValue = 30
        intervalPicker.value = 3

        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.buttonSave).setOnClickListener {
            val name = nameInput.text.toString().trim()
            if (name.isEmpty()) {
                nameInput.error = "請輸入植物名稱"
                return@setOnClickListener
            }
            intervalPicker.clearFocus() // 直接用鍵盤輸入數字時，清除焦點後數值才會更新
            PlantDatabase.get(this).addPlant(name, intervalPicker.value)
            Toast.makeText(this, "已新增「$name」", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}
