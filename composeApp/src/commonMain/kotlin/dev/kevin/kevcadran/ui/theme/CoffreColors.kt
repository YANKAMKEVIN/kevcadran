package dev.kevin.kevcadran.ui.theme

import androidx.compose.ui.graphics.Color
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.scene.Palette

/**
 * Couleurs du jeu. Le plateau tire les siennes de la palette du moteur (`scene/Palette`, vérifiée par
 * ses tests) ; l'habillage « laiton gravé et velours » a les siennes, vérifiées dans `PaletteTest` :
 *  - le velours bordeaux du fond (plus clair sous la lampe, plus sombre dans les coins, avec son lustre) ;
 *  - le laiton brossé des plaques et des molettes, où l'on grave en acier noirci ;
 *  - l'acier noirci des bandeaux et des compteurs, où l'on frappe les chiffres en ivoire ;
 *  - l'ivoire gravé des plaques de texte (réglages, carnet, fenêtres), écrit à l'encre café.
 * Les six symboles restent distincts pour les trois daltonismes et portent chacun une silhouette.
 */
object CoffreColors {
    /** Le velours bordeaux, son cœur éclairé, ses coins dans l'ombre, son lustre et son voile. */
    val Velvet = Color(0xFF5A1522)
    val VelvetLight = Color(0xFF6E1C2B)
    val VelvetDeep = Color(0xFF380B14)
    val VelvetSheen = Color(0x0EFFE8EC)
    val VelvetVignette = Color(0x7A16040A)
    val VelvetScrim = Color(0xE01C060B)

    /** Le laiton : sa face brossée (claire, moyenne, sombre), ses traits de brossage, sa gravure. */
    val BrassLight = Color(0xFFE6C766)
    val BrassFace = Color(0xFFC9A227)
    val BrassShade = Color(0xFFB08A1C)
    val BrassEdge = Color(0xFF6F5410)
    val BrassStreak = Color(0x1FFFFFFF)

    /** Le reflet clair au bord d'une gravure dans le laiton ou l'ivoire. */
    val EngraveLight = Color(0x8CFFF6D8)

    /** L'acier noirci, son biseau clair et ses vis. */
    val Iron = Color(0xFF1B1B1B)
    val IronBevel = Color(0xFF3C3A38)
    val IronLight = Color(0xFF5A5652)

    /** L'ivoire gravé : sa face, son ombre, son liseré. */
    val Ivory = Color(0xFFEFE6D0)
    val IvoryDeep = Color(0xFFE0D3B4)
    val IvoryLine = Color(0xFFB9A77E)

    /** L'émail rouge d'une alerte (cadre d'un avertissement, compteur au dernier coup). */
    val Enamel = Color(0xFFD9543F)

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
