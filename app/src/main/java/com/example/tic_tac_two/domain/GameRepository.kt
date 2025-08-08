package com.example.tic_tac_two.domain

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import android.widget.Toast
import com.example.tic_tac_two.dal.DbHelper
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class GameRepository(val context: Context) {

    private lateinit var dbHelper: DbHelper
    private lateinit var db: SQLiteDatabase

    fun open(): GameRepository {
        dbHelper = DbHelper(context)
        db = dbHelper.writableDatabase
        return this
    }

    fun close() {
        dbHelper.close()
    }

    fun add(game: Game) {
        val contentValues = ContentValues()
        contentValues.put(DbHelper.GAME_NAME, game.name)
        contentValues.put(DbHelper.GAME_DT, System.currentTimeMillis() / 1000)
        contentValues.put(DbHelper.GAME_STATE, game.state)

        db.insert(DbHelper.GAME_TABLE_NAME, null, contentValues)
    }

    fun getAll(): List<Game> {
        val cursor = db.query(
            DbHelper.GAME_TABLE_NAME,
            null,
            null, null, null, null, null
        )

        val res = ArrayList<Game>()

        cursor.use {
            if (cursor.moveToFirst()) {
                do {
                    res.add(
                        Game(
                            id = cursor.getInt(cursor.getColumnIndexOrThrow(DbHelper.GAME_ID)),
                            name = cursor.getString(cursor.getColumnIndexOrThrow(DbHelper.GAME_NAME)),
                            dt = cursor.getLong(cursor.getColumnIndexOrThrow(DbHelper.GAME_DT)),
                            state = cursor.getString(cursor.getColumnIndexOrThrow(DbHelper.GAME_STATE)),
                        )
                    )
                } while (cursor.moveToNext())
            }
        }

        return res
    }

    fun getGameById(id: Int): Game? {
        val cursor = db.query(
            DbHelper.GAME_TABLE_NAME,
            null,
            "${DbHelper.GAME_ID} = ?", arrayOf(id.toString()),
            null, null, null
        )

        return cursor.use {
            if (cursor.moveToFirst()) {
                Game(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(DbHelper.GAME_ID)),
                    name = cursor.getString(cursor.getColumnIndexOrThrow(DbHelper.GAME_NAME)),
                    dt = cursor.getLong(cursor.getColumnIndexOrThrow(DbHelper.GAME_DT)),
                    state = cursor.getString(cursor.getColumnIndexOrThrow(DbHelper.GAME_STATE))
                )
            } else {
                null
            }
        }
    }

    fun deleteAll() {
        db.delete(DbHelper.GAME_TABLE_NAME, null, null)
    }

    @SuppressLint("NewApi")
    fun saveGameState(
        ctx: Context, smallGrid: Array<Array<String>>, bigGrid: Array<Array<String>>,
        currentPlayer: String, smallGridCenter: Pair<Int, Int>,
        xPieceCount: Int, oPieceCount: Int, gameWith: String,
        xWins: Int, oWins: Int
    ) {
        val gameState = GameState(
            smallGrid = smallGrid,
            bigGrid = bigGrid,
            currentPlayer = currentPlayer,
            smallGridCenter = smallGridCenter,
            xPieceCount = xPieceCount,
            oPieceCount = oPieceCount,
            gameWith = gameWith,
            xWins = xWins,
            oWins = oWins
        )

        val repo = GameRepository(ctx).open()
        try {
            val day = LocalDateTime.now().dayOfMonth
            val month = LocalDateTime.now().monthValue
            val year = LocalDateTime.now().year
            val currentDateTime = LocalDateTime.now()
            val formatter = DateTimeFormatter.ofPattern("HH:mm:ss")
            val formattedTime = currentDateTime.format(formatter)

            val player = if (gameWith == "") "player" else "bot"

            repo.add(
                Game(
                    name = "$day.$month.$year at $formattedTime with $player",
                    state = Json.encodeToString(gameState)
                )
            )
            Log.d("GameRepository", "Game state saved successfully.")
        } catch (e: Exception) {
            Log.e("GameRepository", "Error saving game state: ${e.message}")
            Toast.makeText(ctx, "Failed to save game state.", Toast.LENGTH_SHORT).show()
        } finally {
            val savedGames = repo.getAll()
            Log.d(
                "GameRepository",
                "All saved games: ${savedGames.map { it.name }}, state: ${savedGames.map { it.state }}"
            )

            Toast.makeText(ctx, "Total saved games: ${savedGames.size}", Toast.LENGTH_SHORT).show()

            repo.close()
        }
    }

}
