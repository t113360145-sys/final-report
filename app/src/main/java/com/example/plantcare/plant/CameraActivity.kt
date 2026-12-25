package com.example.plantcare.plant

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import com.example.plantcare.R

/** 拍照頁：用 CameraX 顯示預覽並拍下植物照片。 */
class CameraActivity : ComponentActivity() { // CameraX 需要 LifecycleOwner，所以用 ComponentActivity

    private var imageCapture: ImageCapture? = null
    private lateinit var captureButton: Button

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startCamera() else closeWith("沒有相機權限，無法拍照")
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        captureButton = findViewById<Button>(R.id.buttonCapture)
        captureButton.isEnabled = false
        captureButton.setOnClickListener { takePhoto() }
        findViewById<Button>(R.id.buttonBack).setOnClickListener { finish() }

        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            if (isDestroyed) return@addListener
            try {
                val provider = future.get()
                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(
                    findViewById<PreviewView>(R.id.previewView).surfaceProvider
                )
                val capture = ImageCapture.Builder().build()

                provider.unbindAll()
                provider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture
                )
                imageCapture = capture
                captureButton.isEnabled = true
            } catch (error: Exception) {
                Log.e("CameraActivity", "相機啟動失敗", error)
                closeWith("無法開啟相機")
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun takePhoto() {
        val capture = imageCapture ?: return
        captureButton.isEnabled = false // 避免連續點擊

        val plantId = intent.getLongExtra(PlantDetailActivity.EXTRA_PLANT_ID, -1L)
        val output = ImageCapture.OutputFileOptions
            .Builder(PlantPhoto.file(this, plantId)).build()

        capture.takePicture(
            output,
            ContextCompat.getMainExecutor(this),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(results: ImageCapture.OutputFileResults) {
                    closeWith("照片已儲存")
                }

                override fun onError(error: ImageCaptureException) {
                    Log.e("CameraActivity", "拍照失敗", error)
                    captureButton.isEnabled = true
                    Toast.makeText(this@CameraActivity, "拍照失敗，請再試一次", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    private fun closeWith(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        finish()
    }
}
