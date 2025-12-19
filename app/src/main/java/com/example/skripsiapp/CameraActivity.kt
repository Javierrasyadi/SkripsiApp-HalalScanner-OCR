package com.example.skripsiapp

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.ImageButton
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.yalantis.ucrop.UCrop
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var captureButton: MaterialButton
    private lateinit var flashlightButton: ImageButton
    private lateinit var switchCameraButton: ImageButton
    private lateinit var galleryButton: ImageButton
    private lateinit var cameraExecutor: ExecutorService

    private var imageCapture: ImageCapture? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var cameraSelector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
    private var isFlashEnabled = false
    private var isFrontCamera = false

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { startCropActivity(it) }
    }

    // Deklarasi ActivityResultLauncher untuk meminta izin kamera
    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted: Boolean ->
            if (isGranted) {
                // Izin diberikan, mulai kamera
                startCamera()
            } else {
                // Izin ditolak, beri tahu pengguna dan tutup activity
                Toast.makeText(this, "Camera permission is required to use this app.", Toast.LENGTH_LONG).show()
                finish()
            }
        }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera)

        previewView = findViewById(R.id.previewView)
        captureButton = findViewById(R.id.captureButton)
        flashlightButton = findViewById(R.id.flashlightButton)
        switchCameraButton = findViewById(R.id.switchCameraButton)
        galleryButton = findViewById(R.id.galleryButton)

        cameraExecutor = Executors.newSingleThreadExecutor()

        // Periksa izin dan mulai kamera jika sudah ada, atau minta izin jika belum
        if (allPermissionsGranted()) {
            startCamera()
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        // --- Atur listener untuk tombol ---
        captureButton.setOnClickListener { takePhoto() }
        flashlightButton.setOnClickListener { toggleFlashlight() }
        switchCameraButton.setOnClickListener { switchCamera() }
        galleryButton.setOnClickListener { pickImageFromGallery() }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            cameraProvider = cameraProviderFuture.get()
            bindCameraUseCases() // Pisahkan logic binding ke fungsi baru
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases() {
        val preview = Preview.Builder().build().also {
            it.setSurfaceProvider(previewView.surfaceProvider)
        }

        imageCapture = ImageCapture.Builder()
            .setFlashMode(if (isFlashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
            .build()

        cameraSelector = if (isFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA

        // UNBIND terlebih dahulu sebelum BIND
        cameraProvider?.unbindAll()

        try {
            // Bind use cases ke kamera
            val camera = cameraProvider?.bindToLifecycle(this, cameraSelector, preview, imageCapture)

            // Perbarui status flash (tergantung ketersediaan flash di kamera)
            if (camera?.cameraInfo?.hasFlashUnit() == true) {
                flashlightButton.visibility = View.VISIBLE
            } else {
                flashlightButton.visibility = View.GONE
            }
        } catch (e: Exception) {
            Log.e(TAG, "Use case binding failed", e)
        }
    }

    private fun takePhoto() {
        val photoFile = File(externalCacheDir, "photo_${System.currentTimeMillis()}.jpg")
        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture?.takePicture(outputOptions, ContextCompat.getMainExecutor(this), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                startCropActivity(Uri.fromFile(photoFile))
            }

            override fun onError(exception: ImageCaptureException) {
                Toast.makeText(this@CameraActivity, "Error capturing photo: ${exception.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun startCropActivity(uri: Uri) {
        val destinationUri = Uri.fromFile(File(cacheDir, "cropped_${System.currentTimeMillis()}.jpg"))
        UCrop.of(uri, destinationUri)
            .withMaxResultSize(1000, 1000)
            .start(this)
    }

    private fun pickImageFromGallery() {
        galleryLauncher.launch("image/*")
    }

    private fun toggleFlashlight() {
        isFlashEnabled = !isFlashEnabled

        // Perbarui ikon flash
        flashlightButton.setImageResource(if (isFlashEnabled) R.drawable.ic_flash_on else R.drawable.ic_flash_off)

        // Cukup panggil bindCameraUseCases() untuk mengikat ulang dengan mode flash yang baru
        bindCameraUseCases()
    }

    private fun switchCamera() {
        isFrontCamera = !isFrontCamera
        // Cukup panggil bindCameraUseCases() untuk mengikat ulang dengan kamera yang baru
        bindCameraUseCases()
    }


    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == UCrop.REQUEST_CROP) {
            val resultUri = UCrop.getOutput(data!!)
            resultUri?.let {
                val intent = Intent(this, ResultActivity::class.java)
                intent.putExtra("cropped_image_uri", it.toString())
                startActivity(intent)
            }
        }
    }

    private fun allPermissionsGranted() = ContextCompat.checkSelfPermission(baseContext, REQUIRED_PERMISSIONS[0]) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val TAG = "CameraActivity"
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = arrayOf(Manifest.permission.CAMERA)
    }
}


