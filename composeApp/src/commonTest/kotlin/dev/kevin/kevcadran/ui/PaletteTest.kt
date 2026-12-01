package dev.kevin.kevcadran.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.scene.Colorimetry
import dev.kevin.kevcadran.scene.Palette
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.colors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Les contrastes et les daltonismes sont vérifiés dans le moteur (core, PaletteTest) : ici, on vérifie
 * que l'interface peint bien avec cette palette-là, et pas une copie qui aurait divergé.
 */
class PaletteTest {
    @Test
    fun `les couleurs de l interface reprennent la palette verifiee`() {
        assertEquals(Color(Palette.INK), CoffreColors.Ink)
        assertEquals(Color(Palette.PAPER), CoffreColors.Paper)
        assertEquals(Color(Palette.IVORY), CoffreColors.Sand)
        assertEquals(Color(Palette.ACTION), CoffreColors.Action)
        assertEquals(Color(Palette.BRASS), CoffreColors.Brass)
        assertEquals(Color(Palette.GOLD), CoffreColors.Sun)
        assertEquals(Color(Palette.DANGER), CoffreColors.Danger)
    }

    @Test
    fun `chaque symbole garde sa couleur sa nuance et son dessin lisible`() {
        Sym.entries.forEach { sym ->
            assertEquals(Color(Palette.main(sym)), sym.colors.main)
            assertEquals(Color(Palette.dark(sym)), sym.colors.dark)
            assertEquals(Color(Palette.glyph(sym)), sym.colors.glyph)
            assertTrue(Colorimetry.contrast(Palette.glyph(sym), Palette.main(sym)) >= MIN_GLYPH, "$sym")
        }
    }

    private companion object {
        const val MIN_GLYPH = 3.0
    }
}
