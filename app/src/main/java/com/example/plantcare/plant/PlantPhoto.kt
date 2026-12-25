package com.example.plantcare.plant

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File

/** 每棵植物保留一張最新照片，存在 App 的私有資料夾，不需要儲存空間權限。 */
object PlantPhoto {

    fun file(context: Context, plantId: Long): File {
        val folder = File(context.filesDir, "photos")
        folder.mkdirs()
        return File(folder, "plant_$plantId.jpg")
    }

    /** 縮小後再載入，避免整張原圖佔滿記憶體；沒有照片時回傳 null。 */
    fun load(context: Context, plantId: Long, targetSize: Int = 600): Bitmap? {
        val file = file(context, plantId)
        if (!file.exists()) return null

        val options = BitmapFactory.Options()
        options.inJustDecodeBounds = true
        BitmapFactory.decodeFile(file.path, options)
        var sample = 1
        while (minOf(options.outWidth, options.outHeight) / (sample * 2) >= targetSize) sample *= 2
        options.inJustDecodeBounds = false
        options.inSampleSize = sample

        val bitmap = BitmapFactory.decodeFile(file.path, options) ?: return null
        val degrees = rotation(file)
        if (degrees == 0f) return bitmap
        val matrix = Matrix()
        matrix.postRotate(degrees)
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /** 相機把拍攝方向寫在 EXIF，顯示時要自己轉正。 */
    private fun rotation(file: File): Float =
        when (ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
}
