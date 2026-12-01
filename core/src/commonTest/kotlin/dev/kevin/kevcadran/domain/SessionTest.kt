package dev.kevin.kevcadran.domain

import dev.kevin.kevcadran.TRIO
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.session.GameSession
import dev.kevin.kevcadran.domain.session.Hint
import dev.kevin.kevcadran.domain.session.HintReason
import dev.kevin.kevcadran.domain.session.Hints
import dev.kevin.kevcadran.domain.session.SavedRun
import dev.kevin.kevcadran.domain.session.Stars
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun `annuler defait un coup entier meme fait en plusieurs gestes`() {
        val s = GameSession(TRIO)
        assertFalse(s.canUndo)
        assertFalse(s.undo())
        s.turn(1, 1)
        s.turn(1, 1)
        assertEquals(1, s.state.moves)
        assertEquals(SavedRun(listOf(SavedRun.encode(1, 2))), s.snapshot())
        s.turn(0, 1)
        assertEquals(2, s.state.moves)
        assertTrue(s.undo())
        assertTrue(s.undo())
        assertEquals(TRIO.start, s.state.rotations)
        assertEquals(2, s.undos)
        assertEquals(SavedRun(undos = 2), s.snapshot())
    }

    @Test
    fun `un geste qui ramene le disque a sa place efface le coup`() {
        val s = GameSession(TRIO)
        s.turn(2, 2)
        s.turn(2, -2)
        assertEquals(0, s.state.moves)
        assertFalse(s.canUndo)
        assertTrue(s.snapshot().moves.isEmpty())
        assertIs<MoveResult.Blocked>(GameSession(TRIO.copy(rings = TRIO.rings.map { it.copy(handle = false) })).turn(0, 1))
    }

    @Test
    fun `la partie sauvegardee se rejoue et une sauvegarde abimee s'arrete au premier coup impossible`() {
        val saved = SavedRun(listOf(SavedRun.encode(2, 1)), undos = 1, hints = 1)
        val s = GameSession(TRIO, Solver(TRIO), saved)
        assertEquals(listOf(1, 0, 0), s.state.rotations)
        assertEquals(1, s.undos)
        assertEquals(1, s.hints)
        assertTrue(s.canUndo)
        val broken = GameSession(TRIO, saved = SavedRun(listOf(SavedRun.encode(2, 1), SavedRun.encode(4, 1), SavedRun.encode(0, 5))))
        assertEquals(1, broken.state.moves)
        assertEquals(2, SavedRun.ring(SavedRun.encode(2, 5)))
        assertEquals(5, SavedRun.steps(SavedRun.encode(2, 5)))
    }

    @Test
    fun `recommencer remet tout a zero et gagner ferme l'annulation`() {
        val s = GameSession(TRIO)
        s.turn(2, 1)
        s.useHint()
        s.restart()
        assertEquals(TRIO.start, s.state.rotations)
        assertEquals(0, s.hints)
        s.turn(2, 1)
        s.turn(0, -1)
        assertEquals(Status.WON, s.state.status)
        assertFalse(s.canUndo)
        assertEquals(3, s.stars())
    }

    @Test
    fun `les etoiles suivent les coups et l'aide`() {
        assertEquals(3, Stars.of(2, 2, 0))
        assertEquals(2, Stars.of(3, 2, 0))
        assertEquals(1, Stars.of(4, 2, 0))
        assertEquals(2, Stars.of(2, 2, 1))
        assertEquals(1, Stars.of(5, 2, 3))
    }

    @Test
    fun `quand le disque conseille ne s'aligne pas encore l'indice dit qu'il prepare la suite`() {
        val found =
            (5..Campaign.LEVELS)
                .asSequence()
                .mapNotNull { n ->
                    val level = Campaign.level(n)
                    val solver = Solver(level)
                    (2..level.ideal)
                        .asSequence()
                        .flatMap { solver.positionsAt(it).asSequence() }
                        .map { Rules.initial(level.copy(start = it)) }
                        .firstOrNull { (Hints.hintFor(it, solver) as? Hint.Play)?.reason == HintReason.SETS_UP }
                        ?.let { it to solver }
                }.first()
        val (state, solver) = found
        val hint = Hints.hintFor(state, solver) as Hint.Play
        val after = Rules.apply(state.level, state.rotations, hint.ring, hint.steps)
        assertFalse(Rules.isAligned(state.level, hint.ring, after[hint.ring]))
        assertEquals(solver.distance(state.rotations) - 1, solver.distance(after))
    }

    @Test
    fun `l'indice explique pourquoi ce disque`() {
        val solver = Solver(TRIO)
        val start = GameSession(TRIO).state
        assertEquals(Hint.Play(2, 1, HintReason.ALIGNS_SEVERAL, listOf(1)), Hints.hintFor(start, solver))
        val one = start.play(2 to 1)
        assertEquals(Hint.Play(0, -1, HintReason.ALIGNS, emptyList()), Hints.hintFor(one, solver))
        val off = start.play(2 to 2)
        assertEquals(HintReason.FREE_FIX, (Hints.hintFor(off, solver) as Hint.Play).reason)
        val dead = start.play(0 to 2, 1 to 2)
        assertEquals(Hint.Undo, Hints.hintFor(dead, solver))
        assertEquals(Hint.None, Hints.hintFor(one.play(0 to -1), solver))
    }
}
