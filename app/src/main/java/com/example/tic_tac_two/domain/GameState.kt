package com.example.tic_tac_two.domain

import kotlinx.serialization.Serializable

@Serializable
data class GameState(
    val smallGrid: Array<Array<String>>,
    val bigGrid: Array<Array<String>>,
    val currentPlayer: String,
    val smallGridCenter: Pair<Int, Int>,
    val xPieceCount: Int,
    val oPieceCount: Int,
    val dt: Long = System.currentTimeMillis() / 1000,
    val gameWith: String,
    val xWins: Int,
    val oWins: Int
) {
    override fun toString(): String {
        return "GameState(smallGrid=${smallGrid.contentDeepToString()}, bigGrid=${bigGrid.contentDeepToString()}, currentPlayer='$currentPlayer', smallGridCenter=$smallGridCenter, xPieceCount=$xPieceCount, oPieceCount=$oPieceCount, dt=$dt)"
    }
}
