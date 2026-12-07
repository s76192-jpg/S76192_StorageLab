package com.example.s76192_storagelab

import android.content.ContentValues
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.s76192_storagelab.databinding.ActivityTask8Binding

class Task8Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask8Binding
    private val helper by lazy { DbHelper(this) }
    private val db by lazy { helper.writableDatabase }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun seedIfEmpty() {
        val empty = db.rawQuery("SELECT COUNT(*) FROM students", null).use {
            it.moveToFirst() && it.getInt(0) == 0
        }
        if (!empty) return
        listOf(
            "Bart" to "bart@fox.com",
            "Milhouse" to "milhouse@fox.com",
            "Lisa" to "lisa@fox.com",
            "Ralph" to "ralph@fox.com"
        ).forEach { (n, e) ->
            db.insert("students", null, ContentValues().apply {
                put("name", n)
                put("email", e)
            })
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask8Binding.inflate(layoutInflater)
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

        seedIfEmpty()

        // Step 2: Standard Cursor loop
        b.btnLoop.setOnClickListener {
            val cr = db.rawQuery("SELECT id, email FROM students", null)
            cr.use {
                if (it.moveToFirst()) {
                    do {
                        val id = it.getInt(it.getColumnIndexOrThrow("id"))
                        val email = it.getString(it.getColumnIndexOrThrow("email"))
                        show("$id: $email")
                    } while (it.moveToNext())
                } else {
                    show("No rows")
                }
            }
        }

        // Step 3: Trace Cursor position
        b.btnTrace.setOnClickListener {
            db.rawQuery("SELECT id, email FROM students", null).use { c ->
                show("count=${c.count} pos=${c.position} beforeFirst=${c.isBeforeFirst}")
                show("moveToFirst=${c.moveToFirst()} pos=${c.position} isFirst=${c.isFirst}")
                show("moveToLast=${c.moveToLast()} pos=${c.position} isLast=${c.isLast}")
                show("moveToPosition(2)=${c.moveToPosition(2)} email=${c.getString(1)}")
                show("moveToPosition(99)=${c.moveToPosition(99)} pos=${c.position}")
                show("column 0 name = ${c.getColumnName(0)}")
            }
        }

        // Step 4: Deliberate Cursor errors caught safely
        b.btnCrash.setOnClickListener {
            db.rawQuery("SELECT id, email FROM students", null).use { c ->
                try {
                    show(c.getString(1))
                } catch (e: Exception) {
                    show("${e.javaClass.simpleName}: ${e.message}")
                }
                try {
                    c.getColumnIndexOrThrow("nama")
                } catch (e: Exception) {
                    show("${e.javaClass.simpleName}: ${e.message}")
                }
            }
        }

        // Make phase: Search students -> List<Student> -> ListView
        b.btnSearch.setOnClickListener {
            val term = b.etSearch.text.toString().trim()
            val results = helper.search(term)
            val items = if (results.isEmpty()) {
                show("No results (count = 0)")
                emptyList()
            } else {
                show("Found ${results.size} student(s)")
                results.map { "${it.name} (${it.email})" }
            }
            b.lvStudents.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        }
    }

    override fun onDestroy() {
        helper.close()
        super.onDestroy()
    }
}
