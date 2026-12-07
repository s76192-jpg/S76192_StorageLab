package com.example.s76192_storagelab

import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.s76192_storagelab.campus.CampusDb
import com.example.s76192_storagelab.campus.Note
import com.example.s76192_storagelab.databinding.ActivityTask11Binding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class Task11Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask11Binding
    private val dao by lazy { CampusDb.get(this).notes() }

    private val searchQuery = MutableStateFlow("")
    private var currentNotes: List<Note> = emptyList()
    private var selectedNote: Note? = null
    private var pendingPickedUri: Uri? = null
    private var exportContent: String = ""
    private var updatingSettingsUi = false
    private var settingsPrefilled = false

    private val pickAttachment = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        pendingPickedUri = uri
        lifecycleScope.launch {
            val previewFile = withContext(Dispatchers.IO) { copyPreviewToCache(uri) }
            b.ivAttachment.setImageURI(Uri.fromFile(previewFile))
        }
    }

    private val exportNoteDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri == null) return@registerForActivityResult
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(exportContent.toByteArray())
                }
            }
            toast("Note exported")
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    // M3: Copy temporary preview image into cacheDir on Dispatchers.IO
    private fun copyPreviewToCache(uri: Uri): File {
        val preview = File(cacheDir, "preview_note.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            preview.outputStream().use { output -> input.copyTo(output) }
        }
        return preview
    }

    // M3: Copy attachment permanently into filesDir/attachments on Dispatchers.IO
    private fun copyToPrivate(uri: Uri): String {
        val dir = File(filesDir, "attachments").apply { mkdirs() }
        val out = File(dir, "img_${System.currentTimeMillis()}.jpg")
        contentResolver.openInputStream(uri)?.use { input ->
            out.outputStream().use { output -> input.copyTo(output) }
        }
        return out.absolutePath
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask11Binding.inflate(layoutInflater)
        setContentView(b.root)

        val pad = (12 * resources.displayMetrics.density).toInt()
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

        // M2: Restore and observe DataStore settings
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dataStore.data
                    .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                    .collect { prefs ->
                        val name = prefs[Keys.NAME].orEmpty()
                        val dark = prefs[Keys.DARK] ?: false
                        b.tvWelcome.text = if (name.isBlank()) "CampusNotes" else "CampusNotes ($name)"

                        updatingSettingsUi = true
                        if (!settingsPrefilled) {
                            settingsPrefilled = true
                            b.etDisplayName.setText(name)
                        }
                        b.swDark.isChecked = dark
                        updatingSettingsUi = false

                        val mode = if (dark) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
                        if (AppCompatDelegate.getDefaultNightMode() != mode) {
                            AppCompatDelegate.setDefaultNightMode(mode)
                        }
                    }
            }
        }

        b.btnSaveSettings.setOnClickListener {
            val name = b.etDisplayName.text.toString().trim()
            lifecycleScope.launch {
                dataStore.edit { it[Keys.NAME] = name }
                toast("Display name saved")
            }
        }

        b.swDark.setOnCheckedChangeListener { _, isChecked ->
            if (updatingSettingsUi) return@setOnCheckedChangeListener
            lifecycleScope.launch {
                dataStore.edit { it[Keys.DARK] = isChecked }
            }
        }

        // M1: Observe notes list with live title search
        b.etSearch.doAfterTextChanged { text ->
            searchQuery.value = text?.toString().orEmpty()
        }

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                searchQuery
                    .flatMapLatest { term ->
                        if (term.isBlank()) dao.all() else dao.search(term)
                    }
                    .collect { notes ->
                        currentNotes = notes
                        val labels = notes.map { n ->
                            val att = if (n.attachmentPath != null) " [img]" else ""
                            "${n.title}$att\n${dateFormat.format(Date(n.createdAt))}"
                        }
                        b.lvNotes.adapter = ArrayAdapter(
                            this@Task11Activity,
                            android.R.layout.simple_list_item_1,
                            labels
                        )
                    }
            }
        }

        b.lvNotes.setOnItemClickListener { _, _, position, _ ->
            val note = currentNotes.getOrNull(position) ?: return@setOnItemClickListener
            selectedNote = note
            pendingPickedUri = null
            b.etTitle.setText(note.title)
            b.etBody.setText(note.body)
            val path = note.attachmentPath
            if (path != null && File(path).exists()) {
                b.ivAttachment.setImageURI(Uri.fromFile(File(path)))
            } else {
                b.ivAttachment.setImageDrawable(null)
            }
        }

        b.btnAttach.setOnClickListener {
            pickAttachment.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        b.btnAdd.setOnClickListener {
            val title = b.etTitle.text.toString().trim()
            val body = b.etBody.text.toString().trim()
            if (title.isBlank()) {
                toast("Title cannot be blank")
                return@setOnClickListener
            }
            val uri = pendingPickedUri
            lifecycleScope.launch {
                val path = uri?.let { withContext(Dispatchers.IO) { copyToPrivate(it) } }
                dao.insert(
                    Note(
                        title = title,
                        body = body,
                        createdAt = System.currentTimeMillis(),
                        attachmentPath = path
                    )
                )
                clearEditor()
                toast("Note added")
            }
        }

        b.btnUpdate.setOnClickListener {
            val current = selectedNote ?: run {
                toast("Tap a note in the list first")
                return@setOnClickListener
            }
            val title = b.etTitle.text.toString().trim()
            val body = b.etBody.text.toString().trim()
            if (title.isBlank()) {
                toast("Title cannot be blank")
                return@setOnClickListener
            }
            val uri = pendingPickedUri
            lifecycleScope.launch {
                val newPath = if (uri != null) {
                    withContext(Dispatchers.IO) {
                        current.attachmentPath?.let { File(it).delete() }
                        copyToPrivate(uri)
                    }
                } else {
                    current.attachmentPath
                }
                dao.update(current.copy(title = title, body = body, attachmentPath = newPath))
                clearEditor()
                toast("Note updated")
            }
        }

        b.btnDelete.setOnClickListener {
            val current = selectedNote ?: run {
                toast("Tap a note in the list first")
                return@setOnClickListener
            }
            lifecycleScope.launch {
                current.attachmentPath?.let { path ->
                    withContext(Dispatchers.IO) { File(path).delete() }
                }
                dao.delete(current)
                clearEditor()
                toast("Note deleted")
            }
        }

        b.btnExport.setOnClickListener {
            val title = b.etTitle.text.toString().trim()
            val body = b.etBody.text.toString().trim()
            if (title.isBlank()) {
                toast("Select or enter a note to export")
                return@setOnClickListener
            }
            exportContent = "$title\n\n$body\n"
            val safeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_")
            exportNoteDoc.launch("$safeName.txt")
        }
    }

    private fun clearEditor() {
        selectedNote = null
        pendingPickedUri = null
        b.etTitle.text.clear()
        b.etBody.text.clear()
        b.ivAttachment.setImageDrawable(null)
    }
}
