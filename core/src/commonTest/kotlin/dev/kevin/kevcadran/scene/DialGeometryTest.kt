package dev.kevin.kevcadran.scene

import dev.kevin.kevcadran.TRIO
import dev.kevin.kevcadran.domain.model.Ray
import dev.kevin.kevcadran.domain.model.Sym
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DialGeometryTest {
    private val g = DialGeometry(400f, 600f, TRIO)

    private fun near(
        a: Float,
        b: Float,
    ) = assertTrue(abs(a - b) < 0.01f, "$a ≠ $b")

    @Test
    fun `le cadran est centre et ses disques se partagent l'epaisseur`() {
        assertEquals(400f, g.side)
        near(200f, g.cx)
        near(300f, g.cy)
        near(g.radius, g.outer(2))
        near(g.hub, g.inner(0))
        near(g.inner(1), g.outer(0))
        near((g.inner(1) + g.outer(1)) / 2, g.mid(1))
        near(60f, g.sectorDegrees)
        assertTrue(g.door > 2 * g.radius)
    }

    @Test
    fun `les angles partent du haut dans le sens des aiguilles d'une montre`() {
        val top = g.point(100f, 0f)
        near(200f, top.x)
        near(200f, top.y)
        val right = g.point(100f, 90f)
        near(300f, right.x)
        near(300f, right.y)
        near(90f, g.angleAt(300f, 300f))
        near(270f, g.angleAt(100f, 300f))
        near(180f, g.angleAt(200f, 400f))
    }

    @Test
    fun `on trouve le disque sous le doigt - jamais dans le moyeu ni loin du cadran`() {
        for (ring in 0..2) {
            val p = g.point(g.mid(ring), 37f)
            assertEquals(ring, g.ringAt(p.x, p.y))
        }
        assertNull(g.ringAt(200f, 300f))
        assertNull(g.ringAt(200f, 300f - g.radius - g.band))
        val edge = g.point(g.radius + g.band * 0.5f, 10f)
        assertEquals(2, g.ringAt(edge.x, edge.y))
    }

    @Test
    fun `symboles - plaques et voies des liens sont bien places`() {
        val s = g.symbol(1, 0, 1f)
        val expected = g.point(g.mid(1), 60f)
        near(expected.x, s.x)
        near(expected.y, s.y)
        assertTrue(g.symbolSize(0) <= g.band)
        val plate = g.plate(Ray(0, Sym.SOLEIL))
        near(200f, plate.x)
        assertTrue(plate.y < g.cy - g.radius)
        near(0f, g.rayDegrees(Ray(0, Sym.SOLEIL)))
        val lanes = (0 until 6).map { g.laneDegrees(it) }
        assertEquals(6, lanes.toSet().size)
        assertEquals(150f, lanes.first())
        assertTrue(lanes.all { (it / 30f).toInt() % 2 == 1 })
        assertEquals(lanes[0], g.laneDegrees(6))
    }

    @Test
    fun `le doigt qui tourne compte les crans - meme au-dela d'un tour`() {
        val t = DragTracker(g)
        val r = g.mid(2)
        val a = g.point(r, 10f)
        assertEquals(2, t.start(a.x, a.y))
        for (deg in listOf(40f, 80f, 120f, 160f, 200f, 240f, 280f, 320f, 360f, 400f, 440f)) {
            val p = g.point(r, deg)
            t.move(p.x, p.y)
        }
        assertEquals(7, t.notches)
        assertTrue(abs(t.shown - 7f) < 0.3f)
        val back = g.point(r, 380f)
        t.move(back.x, back.y)
        assertEquals(6, t.notches)
        t.cancel()
        assertNull(t.ring)
        t.move(a.x, a.y)
        assertEquals(0, t.notches)
        assertNull(t.start(200f, 300f))
    }
}
