package com.example.tic_tac_two

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.preference.PreferenceManager
import android.view.View
import android.widget.Button
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContentView(R.layout.activity_main)

        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)

        val isDarkTheme = sharedPreferences.getBoolean("is_dark_theme", false)

        applyTheme(isDarkTheme)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val buttonPlayWithBot = findViewById<Button>(R.id.buttonPlayWithBot)
        val buttonPlay = findViewById<Button>(R.id.buttonPlay)

        buttonPlayWithBot.setOnClickListener {
            startGameWithBot()
        }

        buttonPlay.setOnClickListener {
            startGameWithPlayer()
        }
    }

    private fun applyTheme(isDarkTheme: Boolean) {
        when (isDarkTheme) {
            true -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            false -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }

    private fun startGameWithBot() {
        val intent = Intent(this, GameActivity::class.java)
        intent.putExtra("GAME_TYPE", "NEW")
        intent.putExtra("GAME_WITH", "BOT")
        startActivity(intent)
    }

    private fun startGameWithPlayer() {
        val intent = Intent(this, GameActivity::class.java)
        intent.putExtra("GAME_TYPE", "NEW")
        startActivity(intent)
    }

    fun settingsOnClick(view: View) {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

}
