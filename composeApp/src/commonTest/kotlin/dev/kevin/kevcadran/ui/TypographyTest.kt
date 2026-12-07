package dev.kevin.kevcadran.ui

import dev.kevin.kevcadran.ui.text.keepPunctuation
import kotlin.test.Test
import kotlin.test.assertEquals

class TypographyTest {
    @Test
    fun `le point d exclamation reste colle au dernier mot`() {
        assertEquals("Le compte est bon !", keepPunctuation("Le compte est bon !"))
        assertEquals("Clic, clac !", keepPunctuation("Clic, clac !"))
        assertEquals("Well done!", keepPunctuation("Well done!"))
    }
}
