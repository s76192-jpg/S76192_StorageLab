package com.example.s76192_storagelab

import android.os.Bundle
import android.util.Log
import android.util.TypedValue
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.s76192_storagelab.databinding.ActivityTask5Binding
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.IOException

class Task5Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask5Binding
    private var initialPrefillDone = false
    private var updatingUiFromFlow = false

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    private fun selectedFontSizeCode(): Int = when (b.rgFontSize.checkedRadioButtonId) {
        R.id.rbSmall -> 0
        R.id.rbLarge -> 2
        else -> 1
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        b = ActivityTask5Binding.inflate(layoutInflater)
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

        // Step 2: Save name, age, and font size
        b.btnSave.setOnClickListener {
            val name = b.etName.text.toString()
            val age = b.etAge.text.toString().toIntOrNull() ?: 0
            val fontSize = selectedFontSizeCode()
            lifecycleScope.launch {
                dataStore.edit { prefs ->
                    prefs[Keys.NAME] = name
                    prefs[Keys.AGE] = age
                    prefs[Keys.FONT_SIZE] = fontSize
                }
                show("Saved: $name, $age, fontSize=$fontSize")
            }
        }

        // Step 3: Read once
        b.btnRead.setOnClickListener {
            lifecycleScope.launch {
                val prefs = dataStore.data
                    .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                    .first()
                show(
                    "Read: ${prefs[Keys.NAME] ?: ""}, ${prefs[Keys.AGE] ?: 0}, " +
                        "dark=${prefs[Keys.DARK] ?: false}, font=${prefs[Keys.FONT_SIZE] ?: 1}"
                )
            }
        }

        // Modification A: Dark mode switch
        b.swDark.setOnCheckedChangeListener { _, isChecked ->
            if (updatingUiFromFlow) return@setOnCheckedChangeListener
            lifecycleScope.launch {
                dataStore.edit { prefs -> prefs[Keys.DARK] = isChecked }
            }
        }

        // Make phase: Font size radio group updates DataStore immediately
        b.rgFontSize.setOnCheckedChangeListener { _, _ ->
            if (updatingUiFromFlow) return@setOnCheckedChangeListener
            val code = selectedFontSizeCode()
            lifecycleScope.launch {
                dataStore.edit { prefs -> prefs[Keys.FONT_SIZE] = code }
            }
        }

        // Step 4 + Modification A & B + Make phase: Observe DataStore reactively
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dataStore.data
                    .catch { e ->
                        if (e is IOException) emit(emptyPreferences()) else throw e
                    }
                    .collect { prefs ->
                        val name = prefs[Keys.NAME] ?: "(none yet)"
                        val age = prefs[Keys.AGE] ?: 0
                        val dark = prefs[Keys.DARK] ?: false
                        val fontSize = prefs[Keys.FONT_SIZE] ?: 1

                        Log.d("LAB", "collect: name=$name dark=$dark font=$fontSize")

                        val sizeLabel = when (fontSize) {
                            0 -> "Small"
                            2 -> "Large"
                            else -> "Medium"
                        }
                        val sp = when (fontSize) {
                            0 -> 13f
                            2 -> 20f
                            else -> 16f
                        }
                        b.tvLive.text = "Current name: $name | Dark: $dark | Font: $sizeLabel"
                        b.tvLive.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
                        b.tvOutput.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)

                        updatingUiFromFlow = true
                        if (!initialPrefillDone) {
                            initialPrefillDone = true
                            prefs[Keys.NAME]?.let { b.etName.setText(it) }
                            prefs[Keys.AGE]?.let { b.etAge.setText(it.toString()) }
                        }
                        b.swDark.isChecked = dark
                        val targetRadioId = when (fontSize) {
                            0 -> R.id.rbSmall
                            2 -> R.id.rbLarge
                            else -> R.id.rbMedium
                        }
                        if (b.rgFontSize.checkedRadioButtonId != targetRadioId) {
                            b.rgFontSize.check(targetRadioId)
                        }
                        updatingUiFromFlow = false

                        val desiredMode = if (dark) {
                            AppCompatDelegate.MODE_NIGHT_YES
                        } else {
                            AppCompatDelegate.MODE_NIGHT_NO
                        }
                        if (AppCompatDelegate.getDefaultNightMode() != desiredMode) {
                            AppCompatDelegate.setDefaultNightMode(desiredMode)
                        }
                    }
            }
        }
    }
}
