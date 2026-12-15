package com.portre.studio

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.provider.MediaStore
import android.view.Gravity
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import java.io.File

class MainActivity : AppCompatActivity() {
    private lateinit var preview: PreviewView
    private lateinit var result: ImageView
    private lateinit var status: TextView
    private var capture: ImageCapture? = null
    private var front = false

    private val perm = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) startCamera() else status.text = "Kamera izni gerekli"
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        preview = PreviewView(this); root.addView(preview)
        result = ImageView(this).apply {
            setBackgroundColor(Color.BLACK); scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = android.view.View.GONE
            setOnClickListener { visibility = android.view.View.GONE }
        }
        root.addView(result)
        status = TextView(this).apply { setTextColor(Color.WHITE); gravity = Gravity.CENTER; textSize = 14f }
        root.addView(status, FrameLayout.LayoutParams(-1, -2, Gravity.TOP).apply { topMargin = dp(40) })
        val shutter = Button(this).apply { text = "ÇEK"; setOnClickListener { shoot() } }
        root.addView(shutter, FrameLayout.LayoutParams(dp(110), dp(110), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(40) })
        val flip = Button(this).apply { text = "ÖN/ARKA"; setOnClickListener { front = !front; startCamera() } }
        root.addView(flip, FrameLayout.LayoutParams(-2, dp(56), Gravity.BOTTOM or Gravity.END).apply { bottomMargin = dp(65); rightMargin = dp(16) })
        setContentView(root)
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) startCamera()
        else perm.launch(Manifest.permission.CAMERA)
    }

    private fun startCamera() {
        val f = ProcessCameraProvider.getInstance(this)
        f.addListener({
            val p = f.get()
            val pv = Preview.Builder().build().also { it.setSurfaceProvider(preview.surfaceProvider) }
            capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build()
            val sel = if (front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
            p.unbindAll()
            p.bindToLifecycle(this, sel, pv, capture)
        }, ContextCompat.getMainExecutor(this))
    }

    private fun shoot() {
        val file = File(cacheDir, "raw.jpg")
        status.text = "Çekiliyor..."
        capture?.takePicture(ImageCapture.OutputFileOptions.Builder(file).build(),
            ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(o: ImageCapture.OutputFileResults) {
                    status.text = "DSLR portre işleniyor..."
                    val bmp = decode(file)
                    PortraitProcessor.process(bmp) { out ->
                        save(out)
                        runOnUiThread {
                            result.setImageBitmap(out); result.visibility = android.view.View.VISIBLE
                            status.text = "Galeriye kaydedildi (Pictures/PortreStudio)"
                        }
                    }
                }
                override fun onError(e: ImageCaptureException) { status.text = "Hata: ${e.message}" }
            })
    }

    private fun decode(f: File): Bitmap {
        val b = BitmapFactory.decodeFile(f.path)
        val deg = when (ExifInterface(f.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (deg == 0f) return b
        return Bitmap.createBitmap(b, 0, 0, b.width, b.height, Matrix().apply { postRotate(deg) }, true)
    }

    private fun save(b: Bitmap) {
        val v = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "portre_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/PortreStudio")
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v) ?: return
        contentResolver.openOutputStream(uri)?.use { b.compress(Bitmap.CompressFormat.JPEG, 95, it) }
    }
}
