package com.example.tic_tac_two

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.tic_tac_two.domain.Game
import com.example.tic_tac_two.domain.GameRepository

class GameSelectionActivity : AppCompatActivity() {
    private lateinit var gamesListView: ListView
    private lateinit var gamesAdapter: ArrayAdapter<String>
    private lateinit var savedGames: List<Game>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_game_selection)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        gamesListView = findViewById(R.id.saved_games_list)
        loadSavedGames()

        gamesListView.setOnItemClickListener { _, _, position, _ ->
            val selectedGame = savedGames[position]
            loadGame(selectedGame)
        }

        val buttonDeleteAll = findViewById<Button>(R.id.buttonDelete)
        buttonDeleteAll.setOnClickListener {
            showDeleteConfirmationDialog()
        }
    }

    private fun loadSavedGames() {
        val repo = GameRepository(this).open()
        try {
            savedGames = repo.getAll()
            savedGames.forEach { game ->
                Log.d("GameSelectionActivity", "Loaded game: $game")
            }
            if (savedGames.isEmpty()) {
                Toast.makeText(this, "No saved games found", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error loading saved games: ${e.message}", Toast.LENGTH_SHORT)
                .show()
            Log.e("GameSelectionActivity", "Error loading saved games", e)
        } finally {
            repo.close()
        }

        val gameNames = savedGames.map { it.name }
        gamesAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, gameNames)
        gamesListView.adapter = gamesAdapter
    }

    private fun loadGame(game: Game) {
        val intent = Intent(this, GameActivity::class.java)
        intent.putExtra("SAVED_GAME_ID", game.id.toString())
        Log.d("GameSelectionActivity", "Passing game ID: ${game.id}")
        intent.putExtra("GAME_TYPE", "LOAD")
        startActivity(intent)
    }

    fun buttonBackFromLoad(view: View) {
        finish()
    }

    private fun showDeleteConfirmationDialog() {
        val alertDialog = AlertDialog.Builder(this)
            .setTitle("Delete all saved games")
            .setMessage("Are you sure you want to delete all saved games?")
            .setCancelable(false)  // The dialog can't be dismissed by tapping outside
            .setPositiveButton("Delete") { dialog, _ ->
                deleteAllGames()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .create()

        alertDialog.show()
    }

    private fun deleteAllGames() {
        val repo = GameRepository(this).open()
        try {
            repo.deleteAll()
            loadSavedGames()
        } catch (e: Exception) {
            Toast.makeText(this, "Error deleting saved games: ${e.message}", Toast.LENGTH_SHORT)
                .show()
            Log.e("GameSelectionActivity", "Error deleting all saved games", e)
        } finally {
            repo.close()
        }
    }
}
