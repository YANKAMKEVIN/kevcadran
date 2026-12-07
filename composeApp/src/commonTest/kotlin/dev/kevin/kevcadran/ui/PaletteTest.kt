package dev.kevin.kevcadran.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.scene.Colorimetry
import dev.kevin.kevcadran.scene.Palette
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.colors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Les contrastes et les daltonismes du plateau sont vérifiés dans le moteur (core, PaletteTest) : ici, on
 * vérifie que l'interface peint bien avec cette palette-là, et que les matières de l'habillage (velours,
 * laiton, acier noirci, ivoire) gardent leurs textes lisibles (WCAG AA) et leurs signes visibles.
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

    @Test
    fun `les textes de l habillage se lisent sur le velours le laiton l acier et l ivoire`() {
        val scrim = CoffreColors.VelvetScrim.compositeOver(CoffreColors.Velvet)
        val pairs =
            listOf(
                "ivoire sur le velours" to (CoffreColors.Ivory to CoffreColors.Velvet),
                "ivoire sur le velours sous la lampe" to (CoffreColors.Ivory to CoffreColors.VelvetLight),
                "ivoire sur le velours dans les coins" to (CoffreColors.Ivory to CoffreColors.VelvetDeep),
                "ivoire ombre sur le velours" to (CoffreColors.IvoryDeep to CoffreColors.Velvet),
                "ivoire ombre sur le velours sous la lampe" to (CoffreColors.IvoryDeep to CoffreColors.VelvetLight),
                "gravure sur le laiton clair" to (CoffreColors.Iron to CoffreColors.BrassLight),
                "gravure sur le laiton" to (CoffreColors.Iron to CoffreColors.BrassFace),
                "gravure sur le laiton ombre" to (CoffreColors.Iron to CoffreColors.BrassShade),
                "chiffres frappes sur l acier" to (CoffreColors.Ivory to CoffreColors.Iron),
                "chiffres frappes sur le biseau" to (CoffreColors.Ivory to CoffreColors.IronBevel),
                "mention sur l acier" to (CoffreColors.IvoryDeep to CoffreColors.Iron),
                "mention sur le biseau" to (CoffreColors.IvoryDeep to CoffreColors.IronBevel),
                "encre sur l ivoire" to (CoffreColors.Ink to CoffreColors.Ivory),
                "encre sur l ivoire ombre" to (CoffreColors.Ink to CoffreColors.IvoryDeep),
                "encre douce sur l ivoire" to (CoffreColors.InkSoft to CoffreColors.Ivory),
                "encre douce sur l ivoire ombre" to (CoffreColors.InkSoft to CoffreColors.IvoryDeep),
                "titre de laiton sur le voile" to (CoffreColors.BrassLight to scrim),
                "ivoire sur le voile" to (CoffreColors.Ivory to scrim),
            )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les plaques les cerclages et les signes se detachent de leur fond`() {
        val pairs =
            listOf(
                "plaque de laiton sur le velours" to (CoffreColors.BrassFace to CoffreColors.Velvet),
                "cerclage d email sur l acier" to (CoffreColors.Enamel to CoffreColors.Iron),
                "signe de laiton sur l acier" to (CoffreColors.BrassLight to CoffreColors.Iron),
                "commande de laiton sur l ivoire" to (CoffreColors.BrassEdge to CoffreColors.Ivory),
                "commande de laiton sur l ivoire ombre" to (CoffreColors.BrassEdge to CoffreColors.IvoryDeep),
                "goupille sur la barrette" to (CoffreColors.BrassFace to CoffreColors.Iron),
            )
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= SYMBOL_CONTRAST, "$name : $ratio")
        }
    }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double = Colorimetry.contrast(a.argb(), b.argb())

    private fun Color.argb(): Long = toArgb().toLong() and ARGB_MASK

    private companion object {
        const val MIN_GLYPH = 3.0
        const val TEXT_CONTRAST = 4.5
        const val SYMBOL_CONTRAST = 3.0
        const val ARGB_MASK = 0xFFFFFFFFL
    }
}
