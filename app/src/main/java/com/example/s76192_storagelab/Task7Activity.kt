package com.example.s76192_storagelab

import android.content.ContentValues
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.s76192_storagelab.databinding.ActivityTask7Binding

class Task7Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask7Binding
    private val helper by lazy { DbHelper(this) }
    private val db by lazy { helper.writableDatabase }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun showAllStudents(clearFirst: Boolean = true) {
        if (clearFirst) b.tvOutput.text = ""
        db.rawQuery("SELECT id, name, email FROM students ORDER BY id", null).use { c ->
            show("--- ${c.count} rows ---")
            while (c.moveToNext()) {
                show("${c.getInt(0)} | ${c.getString(1)} | ${c.getString(2)}")
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask7Binding.inflate(layoutInflater)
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

        // Step 3 + Make phase rules: validate name/email, prevent duplicate email, refresh list
        b.btnInsert.setOnClickListener {
            val name = b.etName.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            if (name.isBlank()) {
                show("Name cannot be blank")
                return@setOnClickListener
            }
            if (!email.contains("@")) {
                show("Email must contain '@'")
                return@setOnClickListener
            }

            val duplicate = db.rawQuery(
                "SELECT id FROM students WHERE email = ?",
                arrayOf(email)
            ).use { it.count > 0 }
            if (duplicate) {
                show("Email '$email' already exists")
                return@setOnClickListener
            }

            val cv = ContentValues().apply {
                put("name", name)
                put("email", email)
            }
            val rowId = db.insert("students", null, cv)
            b.tvOutput.text = ""
            show(if (rowId == -1L) "Insert failed" else "New row, id = $rowId")
            showAllStudents(clearFirst = false)
        }

        // Step 4: List all students
        b.btnList.setOnClickListener {
            showAllStudents(clearFirst = true)
        }

        // Step 5: Update email by id + refresh list
        b.btnUpdate.setOnClickListener {
            val idStr = b.etId.text.toString().trim()
            val email = b.etEmail.text.toString().trim()
            if (idStr.isBlank()) {
                show("Enter an ID to update")
                return@setOnClickListener
            }
            if (!email.contains("@")) {
                show("Email must contain '@'")
                return@setOnClickListener
            }
            val cv = ContentValues().apply { put("email", email) }
            val n = db.update("students", cv, "id = ?", arrayOf(idStr))
            b.tvOutput.text = ""
            show("$n rows updated")
            showAllStudents(clearFirst = false)
        }

        // Step 5 + Make phase: Confirm delete with AlertDialog + refresh list
        b.btnDelete.setOnClickListener {
            val idStr = b.etId.text.toString().trim()
            if (idStr.isBlank()) {
                show("Enter an ID to delete")
                return@setOnClickListener
            }
            AlertDialog.Builder(this)
                .setTitle("Delete Student")
                .setMessage("Delete student with ID $idStr?")
                .setPositiveButton("Delete") { _, _ ->
                    val n = db.delete("students", "id = ?", arrayOf(idStr))
                    b.tvOutput.text = ""
                    show("$n rows deleted")
                    showAllStudents(clearFirst = false)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Investigation 3: SQL injection comparison
        b.btnSearchUnsafe.setOnClickListener {
            val q = b.etName.text.toString()
            db.rawQuery("SELECT id, name FROM students WHERE name = '" + q + "'", null).use { c ->
                show("[unsafe] ${c.count} results")
            }
        }

        b.btnSearchSafe.setOnClickListener {
            val q = b.etName.text.toString()
            db.rawQuery("SELECT id, name FROM students WHERE name = ?", arrayOf(q)).use { c ->
                show("[safe] ${c.count} results")
            }
        }
    }

    override fun onDestroy() {
        helper.close()
        super.onDestroy()
    }
}
