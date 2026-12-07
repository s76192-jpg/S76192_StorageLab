package com.example.s76192_storagelab

import android.database.SQLException
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.s76192_storagelab.databinding.ActivityTask9Binding
import java.util.Scanner

class Task9Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask9Binding
    private var db: SQLiteDatabase? = null

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun requireDb(): SQLiteDatabase {
        val current = db
        if (current != null && current.isOpen) return current
        return openOrCreateDatabase("import_demo", MODE_PRIVATE, null).also { db = it }
    }

    // Step 2 + Modification C: skip comments/blank lines and accumulate with StringBuilder
    private fun importSql(database: SQLiteDatabase, resId: Int): Int {
        var count = 0
        val query = StringBuilder()
        Scanner(resources.openRawResource(resId)).use { scan ->
            while (scan.hasNextLine()) {
                val line = scan.nextLine()
                if (line.isBlank() || line.trimStart().startsWith("--")) continue
                query.append(line).append('\n')
                if (query.toString().trim().endsWith(";")) {
                    database.execSQL(query.toString())
                    count++
                    query.setLength(0)
                }
            }
        }
        return count
    }

    // Modification A: transactional import + Make-phase row count reporting
    private fun runTransactionalImport() {
        val database = requireDb()
        database.beginTransaction()
        try {
            val n = importSql(database, R.raw.school_seed)
            database.setTransactionSuccessful()
            show("$n statements executed")
        } catch (e: SQLException) {
            show("Import cancelled: ${e.message}")
        } finally {
            database.endTransaction()
        }
        showTableCounts()
    }

    private fun showTableCounts() {
        val database = requireDb()
        val lecturersCount = database.rawQuery("SELECT COUNT(*) FROM lecturers", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        val coursesCount = database.rawQuery("SELECT COUNT(*) FROM courses", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }
        show("Row counts -> lecturers: $lecturersCount, courses: $coursesCount")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask9Binding.inflate(layoutInflater)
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

        db = openOrCreateDatabase("import_demo", MODE_PRIVATE, null)

        b.btnImport.setOnClickListener {
            runTransactionalImport()
        }

        b.btnList.setOnClickListener {
            try {
                val database = requireDb()
                database.rawQuery("SELECT id, name FROM lecturers ORDER BY id", null).use { c ->
                    show("--- ${c.count} lecturers ---")
                    while (c.moveToNext()) show("${c.getInt(0)} | ${c.getString(1)}")
                }
                database.rawQuery(
                    "SELECT code, title, credit, lecturer_id FROM courses ORDER BY code",
                    null
                ).use { c ->
                    show("--- ${c.count} courses ---")
                    while (c.moveToNext()) {
                        show("${c.getString(0)} | ${c.getString(1)} | ${c.getInt(2)} cr | lec=${c.getInt(3)}")
                    }
                }
            } catch (e: SQLException) {
                show("List error (run Import first): ${e.message}")
            }
        }

        b.btnReset.setOnClickListener {
            db?.close()
            db = null
            val deleted = deleteDatabase("import_demo")
            show("Reset database (deleted=$deleted), re-importing...")
            runTransactionalImport()
        }
    }

    override fun onDestroy() {
        db?.close()
        super.onDestroy()
    }
}
