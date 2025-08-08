package com.example.tic_tac_two

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.preference.PreferenceManager
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    private lateinit var themeSwitch: MaterialSwitch
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var loadGameButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_settings)

        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
        themeSwitch = findViewById(R.id.switchLightDarkMode)
        loadGameButton = findViewById(R.id.buttonLoadGame)

        val isDarkTheme = sharedPreferences.getBoolean("is_dark_theme", false)
        themeSwitch.isChecked = isDarkTheme

        applyTheme(isDarkTheme)

        themeSwitch.setOnCheckedChangeListener { _, isChecked ->
            applyTheme(isChecked)
            saveThemePreference(isChecked)
        }
    }

    private fun applyTheme(isDarkTheme: Boolean) {
        when (isDarkTheme) {
            true -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            false -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }

    private fun saveThemePreference(isDarkTheme: Boolean) {
        val editor = sharedPreferences.edit()
        editor.putBoolean("is_dark_theme", isDarkTheme)
        editor.apply()
    }

    fun buttonBackFromSettings(view: android.view.View) {
        finish()
    }

    fun loadGameOnClick(view: android.view.View) {
        startActivity(Intent(this, GameSelectionActivity::class.java))
    }
}
