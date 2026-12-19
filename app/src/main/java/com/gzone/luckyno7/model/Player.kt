package com.gzone.luckyno7.model

import com.gzone.luckyno7.Card

data class Player(
    val id: Int,
    val name: String,
    val hand: List<Card>,
    val penalty: Int = 0
) {
    fun calculateScore() = hand.sumOf(Card::getGameValue)
}
