package dev.kevin.kevcadran.domain

import dev.kevin.kevcadran.TRIO
import dev.kevin.kevcadran.domain.model.Blocker
import dev.kevin.kevcadran.domain.model.Driven
import dev.kevin.kevcadran.domain.model.LastTurn
import dev.kevin.kevcadran.domain.model.Link
import dev.kevin.kevcadran.domain.model.LossReason
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Ray
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.play
import dev.kevin.kevcadran.ring
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesTest {
    private val start = Rules.initial(TRIO)

    @Test
    fun `les crans se comptent modulo le nombre de secteurs et par le plus court`() {
        assertEquals(5, Rules.norm(-1, 6))
        assertEquals(2, Rules.norm(14, 6))
        assertEquals(-1, Rules.shortest(5, 6))
        assertEquals(3, Rules.shortest(3, 6))
        assertEquals(-3, Rules.shortest(5, 8))
    }

    @Test
    fun `un disque tourne montre le secteur decale sous chaque position`() {
        assertEquals(listOf(1, 5, 5), start.rotations)
        assertEquals(Status.PLAYING, start.status)
        assertEquals(Sym.FEUILLE, Rules.symbolAt(TRIO, 0, 1, 0))
        assertEquals(Sym.SOLEIL, Rules.symbolAt(TRIO, 0, 0, 0))
        assertEquals(listOf(false, false, false), Rules.aligned(start))
        assertEquals(3, start.movesLeft)
    }

    @Test
    fun `tourner un disque entraine ceux qu'il relie - dans le meme sens ou a l'envers`() {
        assertEquals(listOf(Driven(2, 1), Driven(1, 1)), Rules.effect(TRIO, 2))
        assertEquals(listOf(Driven(1, 1), Driven(0, -1)), Rules.effect(TRIO, 1))
        assertEquals(listOf(5, 1, 5), Rules.apply(TRIO, start.rotations, 1, 2))
        val moved = assertIs<MoveResult.Moved>(Rules.turn(start, 2, 1))
        assertEquals(listOf(1, 0, 0), moved.state.rotations)
        assertEquals(1, moved.state.moves)
        assertEquals(LastTurn(2, 1), moved.state.last)
        assertEquals(listOf(Driven(1, 1)), moved.turn.driven)
        assertEquals(listOf(1, 2), moved.turn.aligned)
        val won = assertIs<MoveResult.Moved>(Rules.turn(moved.state, 0, -1))
        assertEquals(Status.WON, won.state.status)
        assertEquals(listOf(0), won.turn.aligned)
        assertEquals(MoveResult.Ignored, Rules.turn(won.state, 0, 1))
    }

    @Test
    fun `tourner deux fois de suite le meme disque ne compte qu'un coup`() {
        val once = start.play(1 to 1)
        val twice = once.play(1 to 1)
        assertEquals(1, twice.moves)
        assertEquals(LastTurn(1, 2), twice.last)
        val back = twice.play(1 to -2)
        assertEquals(0, back.moves)
        assertNull(back.last)
        assertEquals(start.rotations, back.rotations)
        assertEquals(2, once.play(2 to 1).moves)
    }

    @Test
    fun `un geste sans objet est ignore`() {
        assertEquals(MoveResult.Ignored, Rules.turn(start, 0, 0))
        assertEquals(MoveResult.Ignored, Rules.turn(start, 0, 6))
        assertEquals(MoveResult.Ignored, Rules.turn(start, 7, 1))
        assertEquals(MoveResult.Ignored, Rules.turn(start, -1, 1))
    }

    @Test
    fun `un disque grippe ne se tourne pas a la main mais suit son lien`() {
        val level = TRIO.copy(rings = TRIO.rings.mapIndexed { i, r -> if (i == 0) r.copy(handle = false) else r })
        val state = Rules.initial(level)
        assertEquals(MoveResult.Blocked(0, Blocker.NO_HANDLE), Rules.turn(state, 0, 1))
        assertEquals(Blocker.NO_HANDLE, Rules.blocker(state, 0))
        assertEquals(listOf(0, 0, 5), state.play(1 to 1).rotations)
    }

    @Test
    fun `le ressort a bout fait perdre sauf si le dernier disque peut encore finir`() {
        val tight = TRIO.copy(maxMoves = 1)
        val lost = Rules.initial(tight).play(1 to 1)
        assertEquals(Status.LOST, lost.status)
        assertEquals(LossReason.OUT_OF_MOVES, lost.loss)
        assertFalse(Rules.canFinish(lost))
        assertEquals(0, lost.movesLeft)

        val free = TRIO.copy(links = emptyList(), start = listOf(0, 0, 2), ideal = 1, maxMoves = 1)
        val almost = Rules.initial(free).play(2 to 1)
        assertEquals(Status.PLAYING, almost.status)
        assertTrue(Rules.canFinish(almost))
        assertEquals(MoveResult.Blocked(0, Blocker.NO_MOVES_LEFT), Rules.turn(almost, 0, 1))
        assertEquals(Status.WON, almost.play(2 to 3).status)
        assertFalse(Rules.canFinish(start))
    }

    @Test
    fun `un coffre deja ouvert au depart est gagne`() {
        assertEquals(Status.WON, Rules.initial(TRIO.copy(start = listOf(0, 0, 6))).status)
    }

    @Test
    fun `la validation refuse les coffres mal formes ou a plusieurs combinaisons`() {
        assertNull(Rules.validate(TRIO))
        val broken =
            listOf(
                TRIO.copy(sectors = 3),
                TRIO.copy(rings = emptyList()),
                TRIO.copy(rings = TRIO.rings + ring("SLFCL")),
                TRIO.copy(start = listOf(0)),
                TRIO.copy(rays = emptyList()),
                TRIO.copy(rays = listOf(Ray(9, Sym.SOLEIL))),
                TRIO.copy(rays = listOf(Ray(0, Sym.SOLEIL), Ray(0, Sym.LUNE))),
                TRIO.copy(links = listOf(Link(1, 1))),
                TRIO.copy(links = listOf(Link(0, 4))),
                TRIO.copy(links = listOf(Link(0, 1), Link(0, 1, reverse = true))),
                TRIO.copy(rings = listOf(ring("SSLFCL"), TRIO.rings[1], TRIO.rings[2])),
                TRIO.copy(maxMoves = 1),
            )
        broken.forEach { assertNotNull(Rules.validate(it), "$it") }
    }
}
