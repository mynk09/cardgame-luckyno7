package com.gzone.luckyno7

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.gzone.luckyno7.model.Player

enum class Phase { PASS, PLAY, REVIEW, RESULTS }

data class Result(val player: Player, val added: Int, val won: Boolean)

fun scoreDeal(players: List<Player>, caller: Player): List<Result> {
    val lowest = players.minOf(Player::calculateScore)
    val correct = players.none { it.id != caller.id && it.calculateScore() <= caller.calculateScore() }
    return players.map { player ->
        val won = player.calculateScore() == lowest && (player.id != caller.id || correct)
        val added = when {
            won -> 0
            player.id == caller.id -> 50
            else -> player.calculateScore()
        }
        Result(player.copy(penalty = player.penalty + added), added, won)
    }
}

class GameViewModel : ViewModel() {
    private val deck = Deck()
    private val older = mutableListOf<Card>()
    var players by mutableStateOf(emptyList<Player>())
        private set
    var current by mutableIntStateOf(0)
        private set
    val active get() = players[current]
    var phase by mutableStateOf(Phase.PLAY)
        private set
    var round by mutableIntStateOf(1)
        private set
    var deal by mutableIntStateOf(1)
        private set
    var available by mutableStateOf(emptyList<Card>())
        private set
    var drawn by mutableStateOf(emptyList<Card>())
        private set
    var remaining by mutableIntStateOf(0)
        private set
    var results by mutableStateOf(emptyList<Result>())
        private set
    var count by mutableIntStateOf(4)
        private set
    var testMode by mutableStateOf(false)
        private set
    val canCheck get() = round >= 4 && phase == Phase.PLAY
    val survivors get() = results.map { it.player }.filter { it.penalty < 100 }

    init { resetGame() }

    fun resetGame(size: Int = count, showAllHands: Boolean = testMode) {
        require(size in 4..5)
        testMode = showAllHands
        count = size
        deal = 1
        val seats = List(size) { Player(it, "Player ${it + 1}", emptyList()) }
        startDeal(seats, seats.random())
    }

    private fun startDeal(seats: List<Player>, dealer: Player) {
        val index = seats.indexOf(dealer)
        val order = seats.drop(index) + seats.take(index)
        deck.reset()
        val hands = deck.dealToPlayers(seats.size, 5)
        players = order.mapIndexed { i, p -> p.copy(hand = hands[i]) }
        remaining = deck.remainingCards()
        current = 0
        round = 1
        older.clear()
        results = emptyList()
        available = emptyList()
        drawn = emptyList()
        phase = if (deal == 1 || testMode) Phase.PLAY else Phase.PASS
    }

    fun reveal() {
        if (phase == Phase.PASS) phase = Phase.PLAY
    }

    fun discardAndDraw(cards: Set<Card>, fromDeck: Boolean) {
        if (phase != Phase.PLAY || cards.isEmpty()) return
        if (cards != active.hand.filter { it.value == cards.first().value }.toSet()) return
        if (!fromDeck && available.isEmpty()) return
        drawn = if (fromDeck) {
            val fresh = deck.drawCard() ?: return
            older.addAll(available)
            listOf(fresh)
        } else available
        players = players.map { p ->
            if (p == active) p.copy(hand = (p.hand - cards) + drawn) else p
        }
        available = cards.toList()
        if (deck.remainingCards() == 0 && older.isNotEmpty()) {
            deck.refill(older)
            older.clear()
        }
        remaining = deck.remainingCards()
        phase = Phase.REVIEW
    }

    fun pass() {
        if (phase != Phase.REVIEW) return
        drawn = emptyList()
        current = (current + 1) % players.size
        if (current == 0) round++
        phase = if (testMode) Phase.PLAY else Phase.PASS
    }

    fun callCheck() {
        if (!canCheck) return
        results = scoreDeal(players, active)
        phase = Phase.RESULTS
    }

    fun nextDeal() {
        if (phase != Phase.RESULTS || survivors.size < 2) return
        val seats = survivors
        deal++
        startDeal(seats, results.first { it.won }.player)
    }
}
