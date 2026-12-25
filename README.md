# 植栽小幫手

應用軟體實習 期末專題，第 ＿＿ 組

| 姓名 | 學號 | 負責功能 | branch |
|---|---|---|---|
| ＿＿＿（組長） | ＿＿＿ | 首頁、天氣、澆水提醒、通知紀錄 | `feature/home-reminder` |
| ＿＿＿ | ＿＿＿ | 新增植物、照護紀錄、拍照、成長圖鑑 | `feature/plant-guide` |

- YouTube 影片：＿＿＿
- 投影片：＿＿＿

## 功能

- 首頁顯示所選城市的天氣和照護建議
- 新增植物並設定幾天澆一次水，列表顯示下次澆水時間
- 記錄澆水、施肥、修剪，澆水時播放動畫
- 幫每棵植物拍照
- 背景服務每 30 分鐘檢查一次，該澆水時發通知，每棵植物一天最多提醒一次
- 查看、刪除通知紀錄
- 番茄成長圖鑑

## 執行方式

用 Android Studio 開啟這個資料夾，等 Gradle Sync 完成後按 Run。需要 Android 8.0 以上，第一次 Sync 要連網。

想立刻看到澆水通知：新增一棵植物，不要按澆水，再回首頁按「開啟提醒」。同一棵植物當天只會提醒一次，要再示範就新增另一棵。

## 使用技術

| 評分項目 | 技術 | 程式位置 |
|---|---|---|
| 外部 API | Open-Meteo 天氣 API（免金鑰） | `weather/WeatherApi.kt` |
| 課堂技術一 | Service（前景服務） | `reminder/ReminderService.kt` |
| 課堂技術二 | ListView + ArrayAdapter | `MainActivity.kt`、`history/NotificationHistoryActivity.kt` |
| 課堂技術三 | Activity + Intent 傳值 | `guide/GrowthGuideActivity.kt`、`guide/GrowthDetailActivity.kt` |
| 課外技術一 | Lottie 動畫 | `plant/PlantDetailActivity.kt`、`assets/watering.json` |
| 課外技術二 | CameraX 拍照 | `plant/CameraActivity.kt` |

另外也用到 Toast、AlertDialog、Spinner、SQLite。

天氣資料來源：[Open-Meteo](https://open-meteo.com/)（CC BY 4.0）

## 分工與合併順序

1. 組長先把共用部分推上 `master`：Gradle 設定、`AndroidManifest.xml`、`data/`、`res/values`、`res/drawable`、`res/mipmap-anydpi-v26`。
2. 兩人各自從 `master` 開 branch，放入並修改自己負責的檔案，用自己的帳號分次 commit。
3. 先合併 `feature/plant-guide`，再合併 `feature/home-reminder`，因為首頁會用到植物頁面的類別。

| branch | Kotlin | Layout |
|---|---|---|
| `feature/home-reminder` | `MainActivity`、`weather/`、`reminder/`、`history/` | `activity_main`、`item_plant`、`activity_notification_history`、`item_notification` |
| `feature/plant-guide` | `plant/`、`guide/`、`assets/watering.json` | `activity_add_plant`、`activity_plant_detail`、`item_care`、`activity_camera`、`activity_growth_guide`、`item_growth_stage`、`activity_growth_detail` |
