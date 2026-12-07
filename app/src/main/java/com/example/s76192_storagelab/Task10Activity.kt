package com.example.s76192_storagelab

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.s76192_storagelab.databinding.ActivityTask10Binding
import com.example.s76192_storagelab.room.AppDb
import com.example.s76192_storagelab.room.Course
import com.example.s76192_storagelab.room.Student
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class Task10Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask10Binding
    private val db by lazy { AppDb.get(this) }
    private val dao by lazy { db.students() }
    private val courseDao by lazy { db.courses() }

    private val searchQuery = MutableStateFlow("")
    private val creditFilter = MutableStateFlow<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask10Binding.inflate(layoutInflater)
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

        // Step 4 + Modification C: Observe students with live search via flatMapLatest
        b.etSearch.doAfterTextChanged { text ->
            searchQuery.value = text?.toString().orEmpty()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                searchQuery
                    .flatMapLatest { term ->
                        if (term.isBlank()) dao.all() else dao.search(term)
                    }
                    .collect { list ->
                        b.tvOutput.text = if (list.isEmpty()) {
                            "(no students)"
                        } else {
                            list.joinToString("\n") { "${it.id} | ${it.name} | ${it.email}" }
                        }
                    }
            }
        }

        b.btnInsert.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            if (name.isBlank()) return@setOnClickListener
            lifecycleScope.launch {
                dao.insert(Student(name = name, email = email))
            }
        }

        b.btnUpdate.setOnClickListener {
            val id = b.etId.text.toString().toIntOrNull() ?: return@setOnClickListener
            lifecycleScope.launch {
                dao.update(
                    Student(
                        id = id,
                        name = b.etName.text.toString().trim(),
                        email = b.etEmail.text.toString().trim()
                    )
                )
            }
        }

        b.btnDelete.setOnClickListener {
            val id = b.etId.text.toString().toIntOrNull() ?: return@setOnClickListener
            lifecycleScope.launch {
                dao.delete(Student(id = id, name = "", email = ""))
            }
        }

        // Investigation 3 (fixed): suspend countNow() called off the main thread
        b.btnCountMain.setOnClickListener {
            lifecycleScope.launch {
                val count = dao.countNow()
                Toast.makeText(this@Task10Activity, "Count: $count", Toast.LENGTH_SHORT).show()
            }
        }

        // Make phase: Course Manager with Flow credit filter
        b.etFilterCredit.doAfterTextChanged { text ->
            creditFilter.value = text?.toString()?.trim()?.toIntOrNull()
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                creditFilter
                    .flatMapLatest { credit ->
                        if (credit == null) courseDao.all() else courseDao.byCredit(credit)
                    }
                    .collect { courses ->
                        b.tvCourses.text = if (courses.isEmpty()) {
                            "(no courses)"
                        } else {
                            courses.joinToString("\n") {
                                "${it.code} | ${it.title} | ${it.credit} cr" +
                                    (it.lecturer?.let { l -> " | $l" } ?: "")
                            }
                        }
                    }
            }
        }

        b.btnSaveCourse.setOnClickListener {
            val code = b.etCourseCode.text.toString().trim()
            val title = b.etCourseTitle.text.toString().trim()
            val credit = b.etCourseCredit.text.toString().toIntOrNull() ?: return@setOnClickListener
            val lecturer = b.etCourseLecturer.text.toString().trim().ifBlank { null }
            if (code.isBlank() || title.isBlank()) return@setOnClickListener
            lifecycleScope.launch {
                courseDao.upsert(Course(code = code, title = title, credit = credit, lecturer = lecturer))
            }
        }

        b.btnDeleteCourse.setOnClickListener {
            val code = b.etCourseCode.text.toString().trim()
            if (code.isBlank()) return@setOnClickListener
            lifecycleScope.launch {
                courseDao.delete(Course(code = code, title = "", credit = 0))
            }
        }
    }
}
