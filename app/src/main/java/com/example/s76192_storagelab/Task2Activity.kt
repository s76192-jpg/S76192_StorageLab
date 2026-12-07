package com.example.s76192_storagelab

import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.s76192_storagelab.databinding.ActivityTask2Binding
import java.io.File
import java.io.FileNotFoundException
import java.util.Scanner

class Task2Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask2Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    /** Returns a validated non-blank file name without path separators, or null after showing an error. */
    private fun requireValidFileName(): String? {
        val name = b.etFileName.text.toString().trim()
        if (name.isBlank()) {
            show("Error: file name cannot be blank")
            return null
        }
        if (name.contains('/') || name.contains('\\')) {
            show("Error: file name cannot contain path separators")
            return null
        }
        return name
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask2Binding.inflate(layoutInflater)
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

        // Modification A: Append timestamped line to note.txt
        b.btnWrite.setOnClickListener {
            val text = b.etInput.text.toString()
            openFileOutput("note.txt", MODE_APPEND).use {
                it.write(("${System.currentTimeMillis()}: $text\n").toByteArray())
            }
            show("Written: $text")
        }

        // Modification B: Read line by line with line numbers
        b.btnRead.setOnClickListener {
            try {
                openFileInput("note.txt").bufferedReader().use { br ->
                    var n = 1
                    br.forEachLine { show("${n++}. $it") }
                }
            } catch (e: FileNotFoundException) {
                show("note.txt does not exist yet")
            }
        }

        // Step 5: Info
        b.btnInfo.setOnClickListener {
            val f = File(filesDir, "note.txt")
            show("filesDir = ${filesDir.absolutePath}")
            show("cacheDir = ${cacheDir.absolutePath}")
            show("exists = ${f.exists()}")
            show("length = ${f.length()} bytes")
        }

        // Step 6: Cache & External
        b.btnCache.setOnClickListener {
            File(cacheDir, "temp.txt").writeText("temporary data")
            show("Written to cacheDir")
        }

        b.btnExternal.setOnClickListener {
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                val dir = getExternalFilesDir(null)
                File(dir, "ext.txt").writeText("external app-specific data")
                show("Written to: ${dir?.absolutePath}")
            } else {
                show("External storage is not available")
            }
        }

        // Modification C: Read res/raw/sample.txt with Scanner
        b.btnRaw.setOnClickListener {
            Scanner(resources.openRawResource(R.raw.sample)).use { sc ->
                while (sc.hasNextLine()) show(sc.nextLine())
            }
        }

        // Make phase: Mini Note Manager
        b.btnSaveNote.setOnClickListener {
            val name = requireValidFileName() ?: return@setOnClickListener
            val content = b.etNoteContent.text.toString()
            openFileOutput(name, MODE_PRIVATE).use {
                it.write(content.toByteArray())
            }
            show("Saved '$name' to filesDir")
        }

        b.btnList.setOnClickListener {
            val files = fileList()
            if (files.isEmpty()) {
                show("filesDir is empty")
            } else {
                show("Files (${files.size}): ${files.joinToString(", ")}")
            }
        }

        b.btnDelete.setOnClickListener {
            val name = requireValidFileName() ?: return@setOnClickListener
            val deleted = deleteFile(name)
            show(if (deleted) "Deleted '$name'" else "Failed to delete '$name' (not found)")
        }
    }
}
