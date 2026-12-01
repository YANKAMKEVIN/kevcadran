package dev.kevin.kevcadran.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.scene.Palette

/**
 * Couleurs du jeu, tirées de la palette du moteur (`scene/Palette`, vérifiée par ses tests) : ivoire et
 * encre café pour le décor, acier et laiton pour le coffre, un seul bleu roi pour agir. Les six symboles
 * restent distincts pour les trois daltonismes et portent chacun une silhouette.
 */
object CoffreColors {
    val Sand = Color(Palette.IVORY)
    val SandDeep = Color(Palette.IVORY_DEEP)
    val SandLine = Color(Palette.IVORY_LINE)
    val Paper = Color(Palette.PAPER)
    val Ink = Color(Palette.INK)
    val InkSoft = Color(Palette.INK_SOFT)
    val InkFaint = Color(Palette.INK_SOFT).copy(alpha = 0.4f)
    val Action = Color(Palette.ACTION)
    val ActionLight = Color(Palette.ACTION_LIGHT)
    val ActionDeep = Color(Palette.ACTION_DEEP)
    val Sun = Color(Palette.GOLD)
    val SunDeep = Color(Palette.BRASS_DEEP)
    val Brass = Color(Palette.BRASS)
    val Danger = Color(Palette.DANGER)
    val Steel = Color(Palette.STEEL)
    val SteelDeep = Color(Palette.STEEL_DEEP)
    val SteelLight = Color(Palette.STEEL_LIGHT)
    val Wood = Color(Palette.WOOD)
    val WoodAlt = Color(Palette.WOOD_ALT)
    val WoodLine = Color(Palette.WOOD_LINE)
    val White = Color(Palette.WHITE)
    val Shadow = Color(0x33301808)
    val Scrim = Color(Palette.SCRIM).copy(alpha = 0.74f)
}

/** Couleur d'un symbole et sa nuance sombre (pastille, contour). */
data class SymColors(
    val main: Color,
    val dark: Color,
    /** Couleur du dessin posé sur la pastille (blanc ou encre, selon le contraste). */
    val glyph: Color,
)

val Sym.colors: SymColors
    get() = SymColors(Color(Palette.main(this)), Color(Palette.dark(this)), Color(Palette.glyph(this)))
