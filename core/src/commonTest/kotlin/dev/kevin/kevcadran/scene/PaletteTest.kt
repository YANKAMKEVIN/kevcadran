package dev.kevin.kevcadran.scene

import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.scene.Colorimetry.Vision
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), lisibilité des symboles, et
 * symboles qui restent distincts pour les trois daltonismes (simulation de Machado, 2009).
 */
class PaletteTest {
    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        val pairs =
            listOf(
                "encre sur papier" to (Palette.INK to Palette.PAPER),
                "encre sur ivoire" to (Palette.INK to Palette.IVORY),
                "encre sur ivoire fonce" to (Palette.INK to Palette.IVORY_DEEP),
                "encre sur or" to (Palette.INK to Palette.GOLD),
                "encre douce sur papier" to (Palette.INK_SOFT to Palette.PAPER),
                "encre douce sur ivoire" to (Palette.INK_SOFT to Palette.IVORY),
                "encre douce sur ivoire fonce" to (Palette.INK_SOFT to Palette.IVORY_DEEP),
                "blanc sur le contour du bouton" to (Palette.WHITE to Palette.ACTION_DEEP),
                "blanc sur le bouton" to (Palette.WHITE to Palette.ACTION),
                "blanc sur le voile" to (Palette.WHITE to Palette.SCRIM),
                "encre sur le bois" to (Palette.INK to Palette.WOOD_ALT),
            )
        pairs.forEach { (name, colors) ->
            val ratio = Colorimetry.contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `chaque symbole se lit sur sa pastille et sa pastille sur le bois`() {
        Sym.entries.forEach { sym ->
            val glyph = Colorimetry.contrast(Palette.glyph(sym), Palette.main(sym))
            val rim = Colorimetry.contrast(Palette.dark(sym), Palette.WOOD)
            assertTrue(glyph >= GLYPH_CONTRAST, "$sym : dessin sur pastille $glyph")
            assertTrue(rim >= GLYPH_CONTRAST, "$sym : contour sur bois $rim")
        }
    }

    @Test
    fun `les symboles restent distincts pour les trois daltonismes`() {
        Vision.entries.forEach { vision ->
            for (a in Sym.entries) {
                for (b in Sym.entries) {
                    if (a.ordinal < b.ordinal) {
                        val d = Colorimetry.deltaE(Palette.main(a), Palette.main(b), vision)
                        assertTrue(d >= MIN_DISTANCE, "$vision : $a et $b trop proches ($d)")
                    }
                }
            }
        }
    }

    @Test
    fun `aucun symbole ne ressemble a la couleur d'action ni au danger`() {
        Sym.entries.forEach { sym ->
            assertTrue(Colorimetry.deltaE(Palette.main(sym), Palette.ACTION) >= MIN_DISTANCE, "$sym et action")
        }
        assertTrue(Colorimetry.deltaE(Palette.ACTION, Palette.DANGER) >= MIN_DISTANCE)
    }

    @Test
    fun `les mesures de base sont justes`() {
        assertEquals(21.0, Colorimetry.contrast(Palette.WHITE, 0xFF000000L), 0.01)
        assertEquals(1.0, Colorimetry.contrast(Palette.INK, Palette.INK), 0.0001)
        assertEquals(0.0, Colorimetry.deltaE(Palette.GOLD, Palette.GOLD, Vision.TRITAN), 0.0001)
        assertEquals(100.0, Colorimetry.lab(Palette.WHITE)[0], 0.1)
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val GLYPH_CONTRAST = 3.0
        const val MIN_DISTANCE = 12.0
    }
}
