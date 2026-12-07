package com.example.s76192_storagelab

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.s76192_storagelab.databinding.ActivityTask4Binding

class Task4Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask4Binding

    private val prefs by lazy {
        getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    }

    private val rememberPrefs by lazy {
        getSharedPreferences("remember_prefs", Context.MODE_PRIVATE)
    }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask4Binding.inflate(layoutInflater)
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

        // Step 2 + Modification A (boolean) + Modification D (KTX edit { })
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0
            prefs.edit {
                putString("name", name)
                putInt("age", age)
                putBoolean("dark", true)
            }
            show("Saved (apply): $name, $age, dark=true")
        }

        // Step 5: commit() returns Boolean
        b.btnCommit.setOnClickListener {
            val ok = prefs.edit()
                .putString("name", b.etName.text.toString())
                .commit()
            show("commit succeeded = $ok")
        }

        // Step 2 + Step 6: Load and list all keys with Java types
        b.btnLoad.setOnClickListener {
            val name = prefs.getString("name", "")
            val age = prefs.getInt("age", 0)
            show("Loaded: name=$name, age=$age")
            prefs.all.forEach { (k, v) ->
                show("  $k = $v (${v?.javaClass?.simpleName})")
            }
        }

        // Modification A: Clear all and remove single key
        b.btnClear.setOnClickListener {
            prefs.edit { clear() }
            show("Cleared app_prefs")
        }

        b.btnRemoveAge.setOnClickListener {
            prefs.edit { remove("age") }
            show("Removed 'age' from app_prefs")
        }

        // Make phase: Remember Me screen + open counter
        val openCount = rememberPrefs.getInt("open_count", 0) + 1
        rememberPrefs.edit { putInt("open_count", openCount) }
        b.tvOpenCount.text = "Opened: $openCount times"

        val wasRemembered = rememberPrefs.getBoolean("remember", false)
        b.cbRemember.isChecked = wasRemembered
        if (wasRemembered) {
            b.etUsername.setText(rememberPrefs.getString("username", ""))
        }

        b.btnSaveRemember.setOnClickListener {
            val username = b.etUsername.text.toString()
            val remember = b.cbRemember.isChecked
            rememberPrefs.edit {
                putBoolean("remember", remember)
                if (remember) {
                    putString("username", username)
                } else {
                    remove("username")
                }
            }
            show(if (remember) "Remembered username: $username" else "Username removed")
        }
    }
}
