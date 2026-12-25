package com.example.plantcare.history

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import com.example.plantcare.R
import com.example.plantcare.data.Notice
import com.example.plantcare.data.PlantDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 通知紀錄頁：點一下看內容（Toast），長按刪除單筆，右上角清空全部。 */
class NotificationHistoryActivity : Activity() {

    private lateinit var adapter: RecordAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notification_history)

        adapter = RecordAdapter()
        val listView = findViewById<ListView>(R.id.listNotifications)
        listView.adapter = adapter
        listView.emptyView = findViewById<View>(R.id.textEmpty)

        listView.setOnItemClickListener { _, _, position, _ ->
            val record = adapter.getItem(position) ?: return@setOnItemClickListener
            Toast.makeText(this, record.message, Toast.LENGTH_LONG).show()
        }
        listView.setOnItemLongClickListener { _, _, position, _ ->
            adapter.getItem(position)?.let { confirmDelete(it) }
            true
        }

        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.buttonClear).setOnClickListener { confirmClear() }
    }

    /** 每次回到畫面都重新讀取，背景期間新增的通知才會出現。 */
    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        adapter.clear()
        adapter.addAll(PlantDatabase.get(this).notices())
    }

    private fun confirmDelete(record: Notice) {
        AlertDialog.Builder(this)
            .setTitle("刪除這筆通知？")
            .setMessage(record.title)
            .setPositiveButton("刪除") { _, _ ->
                PlantDatabase.get(this).deleteNotice(record.id)
                refresh()
                Toast.makeText(this, "已刪除", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun confirmClear() {
        if (adapter.isEmpty) {
            Toast.makeText(this, "目前沒有通知", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setTitle("清空所有通知紀錄？")
            .setPositiveButton("清空") { _, _ ->
                PlantDatabase.get(this).clearNotices()
                refresh()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private inner class RecordAdapter :
        ArrayAdapter<Notice>(this, R.layout.item_notification) {

        private val timeFormat = SimpleDateFormat("MM/dd HH:mm", Locale.TAIWAN)

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: LayoutInflater.from(context)
                .inflate(R.layout.item_notification, parent, false)
            val record = getItem(position) ?: return view
            view.findViewById<TextView>(R.id.textTitle).text = record.title
            view.findViewById<TextView>(R.id.textMessage).text = record.message
            view.findViewById<TextView>(R.id.textTime).text = timeFormat.format(Date(record.time))
            return view
        }
    }
}
