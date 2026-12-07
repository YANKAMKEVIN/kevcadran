package dev.kevin.kevcadran.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Le mouvement signature : un cran à la fois, et l'écran au repos l'essentiel du temps. */
class CrankTest {
    @Test
    fun `la molette avance d un chiffre a chaque cran`() {
        assertEquals(0f, Crank.angle(0))
        assertEquals(Crank.NOTCH_DEGREES, Crank.angle(1))
        assertEquals(360f, Crank.angle(Crank.NOTCHES))
    }

    @Test
    fun `un cran est bref et rare - la molette est immobile plus de neuf dixiemes du temps`() {
        assertTrue(Crank.STEP_MS < Crank.PAUSE_MS / 10, "cran trop long")
        assertTrue(Crank.stillShare > STILL, "immobile ${Crank.stillShare}")
    }

    private companion object {
        const val STILL = 0.9f
    }
}
