package dev.kevin.kevcadran.domain

import dev.kevin.kevcadran.domain.generator.GenParams
import dev.kevin.kevcadran.domain.generator.LevelGenerator
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GeneratorTest {
    private val params = GenParams(rings = 4, sectors = 8, symbols = 5, rays = 2, links = 3, reverse = 0.5, stuck = 1, ideal = 3, slack = 1)

    @Test
    fun `meme graine meme coffre - et chaque coffre est valide au nombre de coups vise`() {
        assertEquals(LevelGenerator.generate(params, 42), LevelGenerator.generate(params, 42))
        for (seed in 1L..12L) {
            val level = LevelGenerator.generate(params, seed)
            assertNull(Rules.validate(level), "graine $seed")
            assertEquals(3, level.ideal)
            assertEquals(4, level.maxMoves)
            assertEquals(level.ideal, Solver(level).distance(level.start))
            assertTrue(level.links.first().reverse)
            assertEquals(1, level.rings.count { !it.handle })
            assertTrue(level.links.any { l -> !level.rings[l.to].handle && level.rings[l.from].handle })
            level.rings.forEach { ring ->
                ring.symbols.indices.forEach { i -> assertTrue(ring.symbols[i] != ring.symbols[(i + 1) % 8], "$ring") }
            }
        }
    }

    @Test
    fun `un seul rayon - le symbole n'apparait qu'une fois par disque`() {
        val one = GenParams(rings = 3, sectors = 6, symbols = 4, rays = 1, links = 2, ideal = 2, slack = 2)
        val level = LevelGenerator.generate(one, 7)
        val sym = level.rays.single().symbol
        level.rings.forEach { r -> assertEquals(1, r.symbols.count { it == sym }) }
        assertTrue(level.links.none { it.reverse })
    }

    @Test
    fun `un ideal trop ambitieux se rabat sur le plus difficile possible`() {
        val greedy = GenParams(rings = 2, sectors = 6, symbols = 4, rays = 1, links = 1, ideal = 5, slack = 1)
        val level = LevelGenerator.generate(greedy, 3)
        assertEquals(2, level.ideal)
        assertNull(Rules.validate(level))
    }

    @Test
    fun `des parametres impossibles sont refuses`() {
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(rings = 6), 1) }
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(sectors = 9), 1) }
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(rays = 3), 1) }
        assertFailsWith<IllegalArgumentException> { LevelGenerator.generate(params.copy(stuck = 4), 1) }
        assertFailsWith<IllegalStateException> {
            LevelGenerator.generate(GenParams(rings = 1, sectors = 4, symbols = 2, rays = 1, links = 0, ideal = 1, slack = 0), 1)
        }
    }

    @Test
    fun `le melange garde tous les elements`() {
        val list = (1..20).toList()
        assertEquals(list, LevelGenerator.shuffled(list, Mulberry32(5)).sorted())
    }
}
