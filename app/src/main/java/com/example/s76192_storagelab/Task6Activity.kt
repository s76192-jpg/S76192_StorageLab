package com.example.s76192_storagelab

import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.s76192_storagelab.databinding.ActivityTask6Binding

class Task6Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask6Binding
    private var db: SQLiteDatabase? = null

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun requireDb(): SQLiteDatabase {
        val current = db
        if (current != null && current.isOpen) return current
        return openOrCreateDatabase("school", MODE_PRIVATE, null).also { db = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask6Binding.inflate(layoutInflater)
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

        db = openOrCreateDatabase("school", MODE_PRIVATE, null)

        // Step 2: Create students table
        b.btnCreate.setOnClickListener {
            requireDb().execSQL(
                "CREATE TABLE IF NOT EXISTS students (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "name TEXT, email TEXT)"
            )
            show("Table students is ready")
        }

        // Step 3 + Modification B: Insert four rows inside a transaction
        b.btnInsert.setOnClickListener {
            val database = requireDb()
            database.beginTransaction()
            try {
                database.execSQL("INSERT INTO students (name, email) VALUES ('Bart', 'bart@fox.com')")
                database.execSQL("INSERT INTO students (name, email) VALUES ('Milhouse', 'milhouse@fox.com')")
                database.execSQL("INSERT INTO students (name, email) VALUES ('Lisa', 'lisa@fox.com')")
                database.execSQL("INSERT INTO students (name, email) VALUES ('Ralph', 'ralph@fox.com')")
                database.setTransactionSuccessful()
                show("4 rows inserted (transaction)")
            } catch (e: SQLiteException) {
                show("Insert failed: ${e.message}")
            } finally {
                database.endTransaction()
            }
        }

        // Step 4: Count rows with rawQuery
        b.btnCount.setOnClickListener {
            try {
                requireDb().rawQuery("SELECT COUNT(*) FROM students", null).use { c ->
                    if (c.moveToFirst()) show("Row count: ${c.getInt(0)}")
                }
            } catch (e: SQLiteException) {
                show("Count error: ${e.message}")
            }
        }

        // Modification A: Broken SQL caught with SQLiteException
        b.btnBad.setOnClickListener {
            try {
                requireDb().execSQL("CREAT TABLE x (id INTEGER)")
            } catch (e: SQLiteException) {
                show("SQLiteException: ${e.message}")
            }
        }

        // Modification C: Close and delete database
        b.btnDrop.setOnClickListener {
            db?.close()
            db = null
            val deleted = deleteDatabase("school")
            show("Database 'school' deleted = $deleted")
        }

        // Make phase: courses table + 3 courses + parameterized count query
        b.btnCourses.setOnClickListener {
            val database = requireDb()
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS courses (" +
                    "code TEXT PRIMARY KEY, title TEXT, credit INTEGER)"
            )
            database.beginTransaction()
            try {
                database.execSQL("INSERT OR IGNORE INTO courses VALUES ('CSM3123', 'Mobile Computing', 3)")
                database.execSQL("INSERT OR IGNORE INTO courses VALUES ('CSM3113', 'Web Engineering', 3)")
                database.execSQL("INSERT OR IGNORE INTO courses VALUES ('CSM4996', 'Final Year Project', 6)")
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
            database.rawQuery("SELECT COUNT(*) FROM courses WHERE credit = ?", arrayOf("3")).use { c ->
                if (c.moveToFirst()) {
                    show("3-credit courses count: ${c.getInt(0)}")
                }
            }
        }
    }

    override fun onDestroy() {
        db?.close()
        super.onDestroy()
    }
}
