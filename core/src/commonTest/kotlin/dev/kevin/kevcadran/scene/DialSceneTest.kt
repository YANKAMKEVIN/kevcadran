package dev.kevin.kevcadran.scene

import dev.kevin.kevcadran.TRIO
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.play
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DialSceneTest {
    private val timing = Timing()
    private val start = Rules.initial(TRIO)

    private fun scene() = DialScene(TRIO, timing).also { it.reset(start) }

    @Test
    fun `au repos chaque disque est sur son cran et rien ne bouge`() {
        val s = scene()
        assertEquals(listOf(1f, 5f, 5f), (0..2).map { s.angle(it, 0) })
        assertFalse(s.animating(0))
        assertTrue(s.settled(0, 0))
        assertEquals(0f, s.opening(0))
    }

    @Test
    fun `un coup fait claquer le disque puis ceux qu'il entraine - et les sons suivent`() {
        val s = scene()
        val moved = Rules.turn(start, 2, 1) as MoveResult.Moved
        val cues = s.apply(moved.turn, won = false, now = 1000)
        assertEquals(
            listOf(
                Cue(1000, CueKind.TURN),
                Cue(1000 + timing.driveDelayMs, CueKind.DRIVE),
                Cue(1000 + timing.turnMs, CueKind.ALIGN, 2),
                Cue(1000 + timing.driveDelayMs + timing.turnMs, CueKind.ALIGN, 1),
            ),
            cues,
        )
        assertTrue(s.animating(1100))
        assertEquals(5f, s.angle(1, 1000 + timing.driveDelayMs - 1))
        val mid = s.angle(2, 1000 + timing.turnMs * 3 / 4)
        assertTrue(mid > 6f, "le cran dépasse un peu avant de se poser : $mid")
        assertEquals(6f, s.angle(2, 1000 + timing.turnMs))
        assertEquals(6f, s.angle(1, 1000 + timing.driveDelayMs + timing.turnMs))
        assertFalse(s.settled(1, 1000 + timing.turnMs))
        assertFalse(s.animating(s.settleAt))
    }

    @Test
    fun `lacher un disque deja avance repart de la et le coffre s'ouvre a la victoire`() {
        val s = scene()
        val one = Rules.turn(start, 2, 1) as MoveResult.Moved
        s.apply(one.turn, false, 0, released = 0.9f)
        assertEquals(5.9f, s.angle(2, 0), 0.001f)
        assertEquals(5.9f, s.angle(1, timing.driveDelayMs), 0.001f)
        val two = Rules.turn(one.state, 0, -1) as MoveResult.Moved
        val cues = s.apply(two.turn, true, 1000)
        val open = cues.single { it.kind == CueKind.OPEN }
        assertEquals(1000 + timing.turnMs + timing.openDelayMs, open.at)
        assertEquals(0f, s.opening(open.at - 1))
        assertEquals(1f, s.opening(open.at + timing.openMs))
        assertEquals(open.at + timing.openMs, s.settleAt)
        s.reset(two.state)
        assertEquals(1f, s.opening(0))
    }

    @Test
    fun `un disque grippe tremble puis revient`() {
        val s = scene()
        s.bump(0, 500)
        assertTrue(s.animating(500))
        assertTrue(s.angle(0, 500 + timing.bumpMs / 8) != 1f)
        assertEquals(1f, s.angle(0, 500 + timing.bumpMs))
        assertEquals(1f, s.angle(0, 499))
    }

    @Test
    fun `en mode rapide tout est instantane`() {
        val s = DialScene(TRIO, Timing.INSTANT).also { it.reset(start) }
        val moved = Rules.turn(start, 2, -5) as MoveResult.Moved
        s.apply(moved.turn, false, 10)
        assertEquals(0f, s.angle(2, 10))
        assertFalse(s.animating(10))
        assertEquals(1f, DialScene.snap(1f))
        assertEquals(0f, DialScene.snap(0f))
        assertEquals(listOf(1, 0, 0), start.play(2 to 1).rotations)
    }
}
