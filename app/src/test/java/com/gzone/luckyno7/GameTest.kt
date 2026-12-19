package com.gzone.luckyno7

import com.gzone.luckyno7.model.Player
import org.junit.Assert.*
import org.junit.Test

class GameTest {
    @Test fun testModeSkipsHandoffsAcrossTurnsAndDeals() {
        with(GameViewModel()) {
            resetGame(4, showAllHands = true)
            repeat(12) {
                val rank = active.hand.first().value
                discardAndDraw(active.hand.filter { it.value == rank }.toSet(), true)
                assertEquals(Phase.REVIEW, phase)
                pass()
                assertEquals(Phase.PLAY, phase)
            }
            callCheck()
            nextDeal()
            assertTrue(testMode)
            assertEquals(Phase.PLAY, phase)
            resetGame(showAllHands = false)
            move(true)
        }
    }

    private fun score(vararg ranks: Value): List<Int> {
        val players = ranks.mapIndexed { i, rank ->
            Player(i, "P$i", listOf(Card(Suit.entries[i], rank)))
        }
        return scoreDeal(players, players.first()).map { it.added }
    }

    @Test fun checkScoring() {
        assertEquals(listOf(50, 0, 0, 9), score(Value.FIVE, Value.FIVE, Value.FIVE, Value.NINE))
        assertEquals(listOf(50, 0, 5, 0), score(Value.EIGHT, Value.THREE, Value.FIVE, Value.THREE))
        assertEquals(listOf(0, 1, 11, 13), score(Value.SEVEN, Value.ACE, Value.JACK, Value.KING))
    }

    private fun GameViewModel.move(deck: Boolean) {
        val group = active.hand.filter { it.value == active.hand.first().value }.toSet()
        val previous = available
        discardAndDraw(group, deck)
        assertEquals(Phase.REVIEW, phase)
        assertEquals(group, available.toSet())
        if (!deck) assertEquals(previous, drawn)
        val visible = players.flatMap { it.hand } + available
        assertEquals(visible.size, visible.distinct().size)
        pass()
        assertEquals(Phase.PASS, phase)
        reveal()
    }

    @Test fun turnOrderAndRecycling() {
        val game = GameViewModel()
        with(game) {
            resetGame(5)
            assertEquals(27, remaining)
            discardAndDraw(active.hand.toSet(), true)
            discardAndDraw(active.hand.toSet(), false)
            assertEquals(Phase.PLAY, phase)
            repeat(15) {
                callCheck()
                assertFalse(canCheck)
                move(it % 2 == 0)
            }
            assertEquals(4, round)
            assertTrue(canCheck)
            repeat(60) { move(true) }
            assertTrue(remaining > 0)
        }
    }

    @Test fun winnerStartsAndLosersAreEliminated() {
        with(GameViewModel()) {
            repeat(100) {
                repeat(players.size * 3) { move(true) }
                callCheck()
                assertEquals(Phase.RESULTS, phase)
                if (survivors.size == 1) return
                val winner = results.first { it.won }.player.id
                val totals = survivors.associate { it.id to it.penalty }
                nextDeal()
                assertEquals(winner, active.id)
                assertEquals(totals, players.associate { it.id to it.penalty })
                assertEquals(1, round)
                reveal()
            }
            fail("Game did not finish")
        }
    }
}
