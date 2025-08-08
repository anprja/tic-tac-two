package com.example.tic_tac_two

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.preference.PreferenceManager
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.gridlayout.widget.GridLayout
import androidx.lifecycle.lifecycleScope
import com.example.tic_tac_two.domain.GameRepository
import com.example.tic_tac_two.domain.GameState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class GameActivity : AppCompatActivity() {
    private lateinit var gameRepo: GameRepository

    private var smallGrid = Array(3) { Array(3) { "" } }
    private var bigGrid = Array(5) { Array(5) { "" } }
    private var currentPlayer = "X"
    private var smallGridCenter = Pair(3, 3)
    private var movePieceMode = false
    private var selectedPiece: Pair<Int, Int>? = null
    private var xPieceCount = 0
    private var oPieceCount = 0
    private var gameWith = ""
    private var xWins = 0
    private var oWins = 0

    private var isDarkTheme = false
    private var gridColor = 0
    private var highlightColor = 0

    private lateinit var textViewTurn: TextView
    private lateinit var textViewStats: TextView
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_game)

        textViewTurn = findViewById(R.id.textViewTurn)
        textViewStats = findViewById(R.id.textViewStats)

        textViewStats.text = "X: 0 O: 0"

        gameRepo = GameRepository(this)

        val gameType = intent.getStringExtra("GAME_TYPE")
        gameWith = intent.getStringExtra("GAME_WITH") ?: ""

        initializeGameBoard(gameType)

        updateTurnText()

        findViewById<ImageButton>(R.id.buttonBack).setOnClickListener { buttonBack(it) }
        findViewById<Button>(R.id.buttonMoveGrid).setOnClickListener { buttonMoveGridOnClick(it) }
        findViewById<Button>(R.id.buttonMovePiece).setOnClickListener { initiateMovePieceMode() }
    }

    private fun initializeGameBoard(gameType: String?) {
        when (gameType) {
            "LOAD" -> {
                val savedGameId = intent.getStringExtra("SAVED_GAME_ID")
                Log.d("GameActivity", "Retrieved savedGameId: $savedGameId")

                if (savedGameId != null) {
                    sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
                    isDarkTheme = sharedPreferences.getBoolean("is_dark_theme", false)

                    gridColor = if (isDarkTheme) {
                        ContextCompat.getColor(this, R.color.grid_dark)
                    } else {
                        ContextCompat.getColor(this, R.color.grid_light)
                    }

                    highlightColor = if (isDarkTheme) {
                        ContextCompat.getColor(this, R.color.big_grid_button_dark)
                    } else {
                        ContextCompat.getColor(this, R.color.big_grid_button_light)
                    }

                    val gameId = savedGameId.toIntOrNull()
                    if (gameId != null) {
                        gameRepo.open()
                        val savedGame = gameRepo.getGameById(gameId)
                        savedGame?.let {
                            try {
                                val gameState = Json.decodeFromString<GameState>(it.state)
                                loadGameState(gameState)
                                updateTurnText()
                                moveSmallGrid()
                            } catch (e: Exception) {
                                Log.e("GameActivity", "Error decoding game state: ${e.message}")
                            }
                        } ?: Log.e("GameActivity", "No game found with ID: $gameId")
                        gameRepo.close()
                    } else {
                        Log.e("GameActivity", "Invalid game ID: $savedGameId")
                    }
                } else {
                    Log.e("GameActivity", "Saved game ID is null")
                }

            }

            else -> {
                sharedPreferences = PreferenceManager.getDefaultSharedPreferences(this)
                isDarkTheme = sharedPreferences.getBoolean("is_dark_theme", false)

                val buttonMoveGrid = findViewById<Button>(R.id.buttonMoveGrid)
                buttonMoveGrid.isEnabled = false

                val buttonMovePiece = findViewById<Button>(R.id.buttonMovePiece)
                buttonMovePiece.isEnabled = false

                gridColor = if (isDarkTheme) {
                    ContextCompat.getColor(this, R.color.grid_dark)
                } else {
                    ContextCompat.getColor(this, R.color.grid_light)
                }

                highlightColor = if (isDarkTheme) {
                    ContextCompat.getColor(this, R.color.big_grid_button_dark)
                } else {
                    ContextCompat.getColor(this, R.color.big_grid_button_light)
                }

                for (row in 1..3) {
                    for (col in 1..3) {
                        val buttonId = getSmallButtonIdWithReflection(row, col)
                        val button = findViewById<Button>(buttonId)
                        button.isClickable = false
                    }
                }

                for (row in 1..5) {
                    for (col in 1..5) {
                        val buttonId = getBigButtonIdWithReflection(row, col)
                        val button = findViewById<Button>(buttonId)
                        button.setBackgroundColor(gridColor)
                        button.backgroundTintList = ColorStateList.valueOf(gridColor)
                        findViewById<Button>(buttonId).setOnClickListener {
                            onCellClicked(
                                row,
                                col
                            )
                        }
                    }
                }
            }
        }
    }

    private fun getBigButtonIdWithReflection(row: Int, col: Int): Int {
        val fieldName = "bigButton${row}${col}"
        val field = R.id::class.java.getDeclaredField(fieldName)
        return field.getInt(null)
    }

    private fun getSmallButtonIdWithReflection(row: Int, col: Int): Int {
        val fieldName = "smallButton${row}${col}"
        val field = R.id::class.java.getDeclaredField(fieldName)
        return field.getInt(null)
    }

    private fun loadGameState(gameState: GameState) {
        Log.d("GameActivity", "Loading GameState: $gameState")

        smallGrid = gameState.smallGrid
        bigGrid = gameState.bigGrid
        currentPlayer = gameState.currentPlayer
        smallGridCenter = gameState.smallGridCenter
        xPieceCount = gameState.xPieceCount
        oPieceCount = gameState.oPieceCount
        gameWith = gameState.gameWith
        xWins = gameState.xWins
        oWins = gameState.oWins

        textViewStats.text = "X: $xWins O: $oWins"

        for (row in 1..3) {
            for (col in 1..3) {
                val buttonId = getSmallButtonIdWithReflection(row, col)
                val button = findViewById<Button>(buttonId)
                button.isClickable = false
            }
        }

        for (row in 1..5) {
            for (col in 1..5) {
                val buttonId = getBigButtonIdWithReflection(row, col)
                val button = findViewById<Button>(buttonId)
                button.text = bigGrid[row - 1][col - 1]
                button.setTextColor(
                    if (bigGrid[row - 1][col - 1] == "X") ContextCompat.getColor(
                        this,
                        R.color.cross
                    ) else ContextCompat.getColor(this, R.color.zero)
                )
                button.setBackgroundColor(gridColor)
                button.backgroundTintList = ColorStateList.valueOf(gridColor)
                findViewById<Button>(buttonId).setOnClickListener { onCellClicked(row, col) }
            }
        }
    }

    private fun moveSmallGrid() {
        val smallGridLayout = findViewById<GridLayout>(R.id.smallGrid)
        val density = resources.displayMetrics.density
        val buttonSize = (65 * density).toInt()

        val displayMetrics = resources.displayMetrics
        val targetScreenWidth = displayMetrics.widthPixels
        val targetScreenHeight = displayMetrics.heightPixels


        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels

        val offsetX = (smallGridCenter.second - 3) * buttonSize * (screenWidth / targetScreenWidth)
        val offsetY = (smallGridCenter.first - 3) * buttonSize * (screenHeight / targetScreenHeight)

        ObjectAnimator.ofFloat(smallGridLayout, "translationX", offsetX.toFloat()).apply {
            duration = 300
            start()
        }
        ObjectAnimator.ofFloat(smallGridLayout, "translationY", offsetY.toFloat()).apply {
            duration = 300
            start()
        }
    }

    private fun onCellClicked(row: Int, col: Int) {
        if (movePieceMode) {
            handlePieceMove(row, col)
        } else {
            val adjustedRow = row - 1
            val adjustedCol = col - 1

            if (clickedCellIsInTheSmallGrid(row, col)) {
                if (bigGrid[adjustedRow][adjustedCol].isEmpty()) {
                    placePiece(row, col)
                    if (checkWin()) {
                        animateWinningPiece(row, col)
                    } else if (isTie()) {
                        showToast("It's a tie!")
                        resetGame()
                    } else {
                        switchPlayer()
                        updateTurnText()
                    }
                }
            }
        }
    }

    private fun showWhereToMoveGrid() {
        val directions = arrayOf(
            Pair(0, 0), Pair(0, 1), Pair(0, 2),
            Pair(1, 0), Pair(1, 1), Pair(1, 2),
            Pair(2, 0), Pair(2, 1), Pair(2, 2)
        )

        for ((dx, dy) in directions) {
            val row = smallGridCenter.first + dx - 1
            val col = smallGridCenter.second + dy - 1

            if (smallGridCenter.first == 3 && smallGridCenter.second == 3) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 1 && dy == 1)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 2 && smallGridCenter.second == 2) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 0) && !(dx == 0 && dy == 1) && !(dx == 1 && dy == 0)
                    && !(dx == 2 && dy == 0) && !(dx == 1 && dy == 1) && !(dx == 0 && dy == 2)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 2 && smallGridCenter.second == 3) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 0) && !(dx == 0 && dy == 1) && !(dx == 0 && dy == 2)
                    && !(dx == 1 && dy == 1)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 2 && smallGridCenter.second == 4) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 0) && !(dx == 0 && dy == 1) && !(dx == 0 && dy == 2)
                    && !(dx == 1 && dy == 1) && !(dx == 1 && dy == 2) && !(dx == 2 && dy == 2)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 3 && smallGridCenter.second == 2) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 0) && !(dx == 1 && dy == 0) && !(dx == 1 && dy == 1)
                    && !(dx == 2 && dy == 0)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 3 && smallGridCenter.second == 4) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 2) && !(dx == 1 && dy == 1) && !(dx == 1 && dy == 2)
                    && !(dx == 2 && dy == 2)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 4 && smallGridCenter.second == 2) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 0) && !(dx == 1 && dy == 0) && !(dx == 1 && dy == 1)
                    && !(dx == 2 && dy == 0) && !(dx == 2 && dy == 1) && !(dx == 2 && dy == 2)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 4 && smallGridCenter.second == 3) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 1 && dy == 1)
                    && !(dx == 2 && dy == 0) && !(dx == 2 && dy == 1) && !(dx == 2 && dy == 2)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            } else if (smallGridCenter.first == 4 && smallGridCenter.second == 4) {
                if (row in 0 until 5 && col in 0 until 5
                    && !(dx == 0 && dy == 2) && !(dx == 1 && dy == 1) && !(dx == 1 && dy == 2)
                    && !(dx == 2 && dy == 0) && !(dx == 2 && dy == 1) && !(dx == 2 && dy == 2)
                ) {
                    val buttonId =
                        getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)

                    button.setBackgroundColor(highlightColor)
                    button.backgroundTintList = ColorStateList.valueOf(highlightColor)
                    button.setOnClickListener { highlightedCellOnClick(row, col) }
                }
            }
        }
    }

    private fun placePiece(row: Int, col: Int) {
        bigGrid[row - 1][col - 1] = currentPlayer
        val buttonId = getBigButtonIdWithReflection(row, col)
        val button = findViewById<Button>(buttonId)

        button.text = currentPlayer
        button.setTextColor(
            if (currentPlayer == "X") ContextCompat.getColor(
                this,
                R.color.cross
            ) else ContextCompat.getColor(this, R.color.zero)
        )

        if (currentPlayer == "X") xPieceCount++ else oPieceCount++

        updateSmallGrid()
    }

    private fun initiateMovePieceMode() {
        movePieceMode = true
        selectedPiece = null
        highlightPlacesToMovePiece()
    }

    private fun highlightPlacesToMovePiece() {
        for (row in 1..5) {
            for (col in 1..5) {
                if (bigGrid[row - 1][col - 1] == currentPlayer) {
                    val buttonId = getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)
                    button.setBackgroundColor(
                        ContextCompat.getColor(
                            this,
                            R.color.big_grid_button_light
                        )
                    )
                    button.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(
                            this,
                            R.color.big_grid_button_light
                        )
                    )  // Highlight selectable pieces
                } else {
                    val buttonId = getBigButtonIdWithReflection(row, col)
                    val button = findViewById<Button>(buttonId)
                    button.setBackgroundColor(gridColor)
                    button.backgroundTintList = ColorStateList.valueOf(gridColor)
                }
            }
        }
    }

    private fun highlightPossiblePiecesToMove() {
        for (moveRow in 1..5) {
            for (moveCol in 1..5) {
                if (clickedCellIsInTheSmallGrid(
                        moveRow,
                        moveCol
                    ) && bigGrid[moveRow - 1][moveCol - 1].isEmpty()
                ) {
                    val moveButtonId = getBigButtonIdWithReflection(moveRow, moveCol)
                    val moveButton = findViewById<Button>(moveButtonId)
                    moveButton.setBackgroundColor(
                        ContextCompat.getColor(
                            this,
                            R.color.big_grid_button_light
                        )
                    )
                    moveButton.backgroundTintList = ColorStateList.valueOf(
                        ContextCompat.getColor(
                            this,
                            R.color.big_grid_button_light
                        )
                    )
                }
            }
        }
    }

    private fun handlePieceMove(row: Int, col: Int) {
        if (selectedPiece == null) {
            if (bigGrid[row - 1][col - 1] == currentPlayer) {
                selectedPiece = Pair(row, col)
                clearHighlightsAndDisableClicks()
                highlightPossiblePiecesToMove()
            }
        } else {
            if (clickedCellIsInTheSmallGrid(row, col) && bigGrid[row - 1][col - 1].isEmpty()) {
                movePiece(selectedPiece!!.first, selectedPiece!!.second, row, col)
                movePieceMode = false
                selectedPiece = null
                clearHighlightsAndDisableClicks()

                if (checkWin()) {
                    animateWinningPiece(row, col)
                } else {
                    switchPlayer()
                    updateTurnText()
                }
            }
        }
    }

    private fun clickedCellIsInTheSmallGrid(row: Int, col: Int): Boolean {
        return (smallGridCenter.first == row || smallGridCenter.first == row - 1 || smallGridCenter.first == row + 1) &&
                (smallGridCenter.second == col || smallGridCenter.second == col - 1 || smallGridCenter.second == col + 1)
    }

    private fun movePiece(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int) {
        bigGrid[fromRow - 1][fromCol - 1] = ""
        bigGrid[toRow - 1][toCol - 1] = currentPlayer
        val fromButtonId = getBigButtonIdWithReflection(fromRow, fromCol)
        val toButtonId = getBigButtonIdWithReflection(toRow, toCol)

        findViewById<Button>(fromButtonId).text = ""
        val toButton = findViewById<Button>(toButtonId)
        toButton.text = currentPlayer
        toButton.setTextColor(
            if (currentPlayer == "X") ContextCompat.getColor(
                this,
                R.color.cross
            ) else ContextCompat.getColor(this, R.color.zero)
        )

        updateSmallGrid()
    }

    private fun highlightedCellOnClick(row: Int, col: Int) {
        smallGridCenter = Pair(row, col)
        updateSmallGrid()
        moveSmallGrid()
        clearHighlightsAndDisableClicks()
        switchPlayer()
        updateTurnText()
    }

    private fun clearHighlightsAndDisableClicks() {
        for (row in 1..5) {
            for (col in 1..5) {
                val buttonId = getBigButtonIdWithReflection(row, col)
                val button = findViewById<Button>(buttonId)
                button.setBackgroundColor(gridColor)
                button.backgroundTintList = ColorStateList.valueOf(gridColor)
                button.setOnClickListener { onCellClicked(row, col) }
            }
        }
    }

    private fun checkWin(): Boolean {
        return hasThreeInARow(currentPlayer).also { if (it) showToast("$currentPlayer wins!") }
    }

    private fun updateSmallGrid() {
        for (dx in 0..2) {
            for (dy in 0..2) {
                val bigRow = smallGridCenter.first + dx - 2
                val bigCol = smallGridCenter.second + dy - 2
                smallGrid[dx][dy] = bigGrid[bigRow][bigCol]
            }
        }
    }

    private fun hasThreeInARow(player: String): Boolean {
        for (i in 0 until 3) {
            if ((smallGrid[i].all { it == player }) || (smallGrid.all { it[i] == player })) {
                return true
            }
        }
        return (smallGrid[0][0] == player && smallGrid[1][1] == player && smallGrid[2][2] == player) ||
                (smallGrid[0][2] == player && smallGrid[1][1] == player && smallGrid[2][0] == player)
    }

    private fun isTie(): Boolean {
        for (row in smallGrid) {
            if (row.any { it.isEmpty() }) return false
        }
        return true
    }

    private fun animateWinningPiece(row: Int, col: Int) {
        val buttonId = getBigButtonIdWithReflection(row, col)
        val winningButton = findViewById<Button>(buttonId)

        val rotate = ObjectAnimator.ofFloat(winningButton, "rotation", 0f, 360f)

        val scaleX = ObjectAnimator.ofFloat(winningButton, "scaleX", 1f, 1.5f, 1f)
        val scaleY = ObjectAnimator.ofFloat(winningButton, "scaleY", 1f, 1.5f, 1f)

        rotate.duration = 500
        scaleX.duration = 500
        scaleY.duration = 500

        AnimatorSet().apply {
            play(rotate).with(scaleX).with(scaleY)
            start()
        }

        lifecycleScope.launch {
            delay(1500)
            resetGame()
        }
    }

    private fun resetGame() {
        if (currentPlayer == "X") {
            xWins++
        } else {
            oWins++
        }

        textViewStats.text = "X: $xWins O: $oWins"

        xPieceCount = 0
        oPieceCount = 0

        for (row in 0 until 3) {
            for (col in 0 until 3) {
                smallGrid[row][col] = ""
                val buttonId = getSmallButtonIdWithReflection(row + 1, col + 1)
                val button = findViewById<Button>(buttonId)
                button.text = ""
                button.setTextColor(Color.GRAY)
            }
        }

        for (row in 0 until 5) {
            for (col in 0 until 5) {
                bigGrid[row][col] = ""
                val buttonId = getBigButtonIdWithReflection(row + 1, col + 1)
                val button = findViewById<Button>(buttonId)
                button.text = ""
                button.setTextColor(Color.BLACK)
            }
        }

        smallGridCenter = Pair(3, 3)

        val smallGridLayout = findViewById<GridLayout>(R.id.smallGrid)
        smallGridLayout.translationX = 0f
        smallGridLayout.translationY = 0f

        currentPlayer = "X"
        updateTurnText()
    }

    private fun botMoveGrid() {
        moveSmallGridRandomly()

        switchPlayer()
        updateTurnText()
    }

    private fun moveSmallGridRandomly() {
        val direction = (0..3).random()
        when (direction) {
            0 -> moveSmallGridToLeft()
            1 -> moveSmallGridToRight()
            2 -> moveSmallGridUp()
            3 -> moveSmallGridDown()
        }
    }

    private fun moveSmallGridToLeft() {
        if (smallGridCenter.second > 0) {
            smallGridCenter = Pair(smallGridCenter.first, smallGridCenter.second - 1)
            moveSmallGrid()
        }
    }

    private fun moveSmallGridToRight() {
        if (smallGridCenter.second < 4) {
            smallGridCenter = Pair(smallGridCenter.first, smallGridCenter.second + 1)
            moveSmallGrid()
        }
    }

    private fun moveSmallGridUp() {
        if (smallGridCenter.first > 0) {
            smallGridCenter = Pair(smallGridCenter.first - 1, smallGridCenter.second)
            moveSmallGrid()
        }
    }

    private fun moveSmallGridDown() {
        if (smallGridCenter.first < 4) {
            smallGridCenter = Pair(smallGridCenter.first + 1, smallGridCenter.second)
            moveSmallGrid()
        }
    }

    private fun botPlacePiece() {
        var row = 0
        var col = 0

        val buttonMoveGrid = findViewById<Button>(R.id.buttonMoveGrid)

        if (buttonMoveGrid.isEnabled && Math.random() < 0.5) {
            botMoveGrid()
        } else {
            for (i in 1..10) {
                row = (smallGridCenter.first - 2) + (Math.random() * 3).toInt()
                col = (smallGridCenter.second - 2) + (Math.random() * 3).toInt()

                if (row in 0 until 5 && col in 0 until 5 && bigGrid[row][col].isEmpty() && clickedCellIsInTheSmallGrid(
                        row + 1,
                        col + 1
                    )
                ) {
                    break
                }
            }
            placePiece(row + 1, col + 1)

            if (checkWin()) {
                animateWinningPiece(row + 1, col + 1)
            } else if (isTie()) {
                showToast("It's a tie!")
                resetGame()
            } else {
                switchPlayer()
                updateTurnText()
            }
        }
    }

    private fun switchPlayer() {
        currentPlayer = if (currentPlayer == "X") "O" else "X"
        updateTurnText()

        if (gameWith == "BOT" && currentPlayer == "O") {
            textViewTurn.text = "Bot's turn"

            lifecycleScope.launch {
                delay(500)
                botPlacePiece()
            }
        }
    }

    private fun updateTurnText() {
        if (gameWith == "BOT" && currentPlayer == "O") {
            textViewTurn.text = "Bot's turn"
        } else {
            textViewTurn.text = "Player $currentPlayer's turn"
        }

        val buttonMoveGrid = findViewById<Button>(R.id.buttonMoveGrid)
        buttonMoveGrid.isEnabled = xPieceCount >= 2 && oPieceCount >= 2

        if (isDarkTheme && buttonMoveGrid.isEnabled) {
            buttonMoveGrid.setTextColor(ContextCompat.getColor(this, R.color.text_dark))
        } else if (isDarkTheme && !buttonMoveGrid.isEnabled) {
            buttonMoveGrid.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.button_disabled_dark_text_color
                )
            )
        }

        val buttonMovePiece = findViewById<Button>(R.id.buttonMovePiece)
        buttonMovePiece.isEnabled = xPieceCount >= 2 && oPieceCount >= 2

        if (isDarkTheme && buttonMovePiece.isEnabled) {
            buttonMovePiece.setTextColor(ContextCompat.getColor(this, R.color.text_dark))
        } else if (isDarkTheme && !buttonMovePiece.isEnabled) {
            buttonMovePiece.setTextColor(
                ContextCompat.getColor(
                    this,
                    R.color.button_disabled_dark_text_color
                )
            )
        }

        tryToChangeButtonsColor(buttonMoveGrid, buttonMovePiece)
    }

    private fun tryToChangeButtonsColor(buttonMoveGrid: Button, buttonMovePiece: Button) {
        if (buttonMoveGrid.isEnabled) {
            buttonMoveGrid.setBackgroundColor(ContextCompat.getColor(this, R.color.button_light))
            buttonMoveGrid.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.button_light))
        } else {
            buttonMoveGrid.setBackgroundColor(ContextCompat.getColor(this, R.color.disabled_button))
            buttonMoveGrid.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.disabled_button))
        }

        if (buttonMovePiece.isEnabled) {
            buttonMovePiece.setBackgroundColor(ContextCompat.getColor(this, R.color.button_light))
            buttonMovePiece.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.button_light))
        } else {
            buttonMovePiece.setBackgroundColor(
                ContextCompat.getColor(
                    this,
                    R.color.disabled_button
                )
            )
            buttonMovePiece.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(this, R.color.disabled_button))
        }
    }

    private fun showToast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    fun buttonBack(view: View) {
        finish()
    }

    fun buttonMoveGridOnClick(view: View) {
        for (row in 1..5) {
            for (col in 1..5) {
                val buttonId = getBigButtonIdWithReflection(row, col)
                val button = findViewById<Button>(buttonId)
                button.setBackgroundColor(gridColor)
                button.backgroundTintList = ColorStateList.valueOf(gridColor)
                button.isClickable = false
            }
        }
        showWhereToMoveGrid()
    }

    fun saveGameOnClick(view: View) {
        gameRepo.saveGameState(
            this, smallGrid, bigGrid, currentPlayer, smallGridCenter,
            xPieceCount, oPieceCount, gameWith, xWins, oWins
        )
    }

}
