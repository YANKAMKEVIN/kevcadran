package dev.kevin.kevcadran.ui.home

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** La combinaison du titre : le numéro du niveau sur trois molettes au moins, qui roulent puis s'arrêtent. */
class CombinationTest {
    @Test
    fun `le numero se lit sur trois molettes au moins`() {
        assertEquals(listOf(0, 0, 3), Combination.digits(3))
        assertEquals(listOf(0, 6, 0), Combination.digits(60))
        assertEquals(listOf(1, 2, 3, 4), Combination.digits(1234))
        assertEquals(listOf(0, 0, 0), Combination.digits(-1))
    }

    @Test
    fun `chaque molette part de plus loin et s arrete apres celle de gauche`() {
        assertTrue(Combination.start(5, 0) < 5)
        assertTrue(Combination.start(5, 1) < Combination.start(5, 0))
        assertTrue(Combination.rollMs(1) > Combination.rollMs(0))
        assertEquals(Combination.rollMs(2), Combination.settledMs(3))
    }
}
