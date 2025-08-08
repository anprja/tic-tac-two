package com.example.tic_tac_two.domain

data class Game (
    val id: Int = 0,
    val name: String,
    val dt: Long = 0,
    val state: String
    )