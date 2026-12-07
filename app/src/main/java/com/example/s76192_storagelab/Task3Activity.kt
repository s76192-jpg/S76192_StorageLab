package com.example.s76192_storagelab

import android.Manifest
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.io.OutputStream
import com.example.s76192_storagelab.databinding.ActivityTask3Binding

class Task3Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask3Binding
    private var pendingCopySummary: String = ""

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // Step 1: Photo Picker (no permission)
    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            b.ivPreview.setImageURI(uri)
            show("Picked: $uri")
        } else {
            show("No image picked")
        }
    }

    // Step 2: SAF save and open a document
    private val createDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let {
            contentResolver.openOutputStream(it)?.use { os ->
                os.write("Receipt #001\nTotal: RM25.00\n".toByteArray())
            }
            show("Saved: $it")
        }
    }

    private val openDoc = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            val text = contentResolver.openInputStream(it)
                ?.bufferedReader()?.use { r -> r.readText() }
            show(text ?: "Could not be read")
        }
    }

    // Step 5: READ_MEDIA_IMAGES permission request
    private val askPerm = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        show("READ_MEDIA_IMAGES granted = $granted")
        listImages()
    }

    // Make phase: Pick image -> copy to Pictures/StorageLab -> export summary via SAF
    private val exportSummary = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        uri?.let {
            contentResolver.openOutputStream(it)?.use { os ->
                os.write(pendingCopySummary.toByteArray())
            }
            show("Exported summary: $it")
        }
    }

    private val pickImageForCopy = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            show("Copy cancelled: no image picked")
            return@registerForActivityResult
        }
        b.ivPreview.setImageURI(uri)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            copyPickedImageToGallery(uri)
        } else {
            show("Requires Android 10 or higher")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask3Binding.inflate(layoutInflater)
        setContentView(b.root)

        val pad = (16 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(b.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left + pad,
                systemBars.top + pad,
                systemBars.right + pad,
                systemBars.bottom + pad
            )
            insets
        }

        // Step 1
        b.btnPick.setOnClickListener {
            pickImage.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        // Step 2
        b.btnSaveDoc.setOnClickListener { createDoc.launch("receipt.txt") }
        b.btnOpenDoc.setOnClickListener { openDoc.launch(arrayOf("text/plain")) }

        // Step 3
        b.btnSaveMedia.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) saveBitmapToPictures()
            else show("Requires Android 10 or higher")
        }

        // Step 4
        b.btnQueryMedia.setOnClickListener { listImages() }

        // Step 5
        b.btnPermission.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                askPerm.launch(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                show("READ_MEDIA_IMAGES requires Android 13 (API 33) or higher")
            }
        }

        // Make phase: Copy to gallery
        b.btnCopyGallery.setOnClickListener {
            if (b.etCopyName.text.toString().isBlank()) {
                show("Enter a file name before copying")
                return@setOnClickListener
            }
            pickImageForCopy.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }
    }

    // Shared MediaStore helper for writing an image to Pictures/StorageLab with IS_PENDING
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToPictures(
        displayName: String,
        mimeType: String,
        writer: (OutputStream) -> Unit
    ): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/StorageLab")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null

        contentResolver.openOutputStream(uri)?.use(writer)
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        contentResolver.update(uri, values, null, null)
        return uri
    }

    // Step 3: MediaStore insert
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveBitmapToPictures() {
        val bmp = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawColor(Color.CYAN)

        val uri = saveToPictures("task3_${System.currentTimeMillis()}.png", "image/png") { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        if (uri == null) {
            show("Failed to create MediaStore entry")
            return
        }
        show("Saved: $uri")
    }

    // Step 4: Query MediaStore
    private fun listImages() {
        val proj = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME
        )
        contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj, null, null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { c ->
            show("Visible images: ${c.count}")
            val nameIdx = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            var n = 0
            while (c.moveToNext() && n < 5) {
                show(" - ${c.getString(nameIdx)}")
                n++
            }
        }
    }

    // Make phase helper: copy picked image bytes into Pictures/StorageLab and export summary
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun copyPickedImageToGallery(sourceUri: Uri) {
        val rawName = b.etCopyName.text.toString().trim()
        val mimeType = contentResolver.getType(sourceUri) ?: "image/jpeg"
        val ext = when {
            mimeType.endsWith("png") -> "png"
            mimeType.endsWith("webp") -> "webp"
            else -> "jpg"
        }
        val displayName = if (rawName.contains('.')) rawName else "$rawName.$ext"

        var copiedBytes = 0L
        val destUri = saveToPictures(displayName, mimeType) { output ->
            contentResolver.openInputStream(sourceUri)?.use { input ->
                copiedBytes = input.copyTo(output)
            }
        }
        if (destUri == null) {
            show("Failed to create MediaStore entry for copy")
            return
        }

        show("Copied '$displayName' ($copiedBytes bytes) to Pictures/StorageLab")
        pendingCopySummary = "File name: $displayName\nSize: $copiedBytes bytes\n"
        val summaryBase = displayName.substringBeforeLast('.')
        exportSummary.launch("${summaryBase}_summary.txt")
    }
}
