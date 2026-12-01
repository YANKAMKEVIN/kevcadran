package dev.kevin.kevcadran.domain

import dev.kevin.kevcadran.TRIO
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Move
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.domain.solver.Verdict
import dev.kevin.kevcadran.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SolverTest {
    private val solver = Solver(TRIO)
    private val start = Rules.initial(TRIO)

    @Test
    fun `le parcours en largeur donne le nombre de coups ideal`() {
        assertEquals(listOf(0, 0, 0), solver.goal)
        assertEquals(0, solver.distance(listOf(0, 0, 0)))
        assertEquals(2, solver.distance(start.rotations))
        assertEquals(1, solver.distance(listOf(1, 0, 0)))
        assertEquals(2, solver.distance(listOf(1, 1, 1)))
        assertEquals(6 * 6 * 6, solver.reachable)
        assertTrue(solver.positionsAt(1).all { solver.distance(it) == 1 })
        assertTrue(listOf(1, 0, 0) in solver.positionsAt(1))
    }

    @Test
    fun `la solution proposee ouvre le coffre au nombre de coups ideal`() {
        val solution = solver.solve(start)
        assertEquals(Verdict.WINNABLE, solution.verdict)
        assertEquals(listOf(Move(2, 1), Move(0, -1)), solution.moves)
        var state = start
        solution.moves.forEach { state = state.play(it.ring to it.steps) }
        assertEquals(Status.WON, state.status)
        assertEquals(TRIO.ideal, state.moves)
    }

    @Test
    fun `une position qui demande plus de coups que le ressort n'en laisse est une impasse`() {
        val wasted = start.play(0 to 2, 1 to 2)
        assertEquals(1, wasted.movesLeft)
        assertEquals(Verdict.DEAD, solver.verdict(wasted))
        assertEquals(Verdict.DEAD, solver.solve(wasted).verdict)
        assertTrue(solver.solve(wasted).moves.isEmpty())
        val lost = Rules.initial(TRIO.copy(maxMoves = 1)).play(1 to 1)
        assertEquals(Verdict.DEAD, Solver(lost.level).verdict(lost))
        assertNull(Solver(lost.level).bestMove(lost))
    }

    @Test
    fun `retoucher le dernier disque est gratuit et le solveur le sait`() {
        val off = start.play(2 to 2)
        assertEquals(1, off.moves)
        assertEquals(1, solver.remaining(off))
        assertTrue(solver.distance(off.rotations) > 1)
        assertEquals(Move(2, -1), solver.bestMove(off))
        val solution = solver.solve(off)
        var state = off
        solution.moves.forEach { state = state.play(it.ring to it.steps) }
        assertEquals(Status.WON, state.status)
        assertEquals(2, state.moves)
    }

    @Test
    fun `un coffre ouvert n'a plus rien a jouer`() {
        val won = start.play(2 to 1, 0 to -1)
        assertEquals(Verdict.WINNABLE, solver.verdict(won))
        assertEquals(0, solver.remaining(won))
        assertNull(solver.bestMove(won))
        assertTrue(solver.solve(won).moves.isEmpty())
    }
}
