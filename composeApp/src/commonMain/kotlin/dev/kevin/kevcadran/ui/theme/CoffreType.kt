package dev.kevin.kevcadran.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.nunito_bold
import dev.kevin.kevcadran.resources.nunito_extrabold
import dev.kevin.kevcadran.resources.nunito_regular
import dev.kevin.kevcadran.resources.stardos_stencil_bold
import dev.kevin.kevcadran.resources.stardos_stencil_regular
import dev.kevin.kit.ui.i18n.scriptAware
import org.jetbrains.compose.resources.Font

/**
 * Typographie du coffre :
 *  - Stardos Stencil, les lettres au pochoir qu'on frappe dans le laiton d'une plaque de coffre : le titre,
 *    les libellés des plaques, les titres et les chiffres des compteurs ;
 *  - Nunito pour le texte courant des plaques d'ivoire (lisible en petit).
 * Hors écriture latine, la police du système prend le relais (scriptAware), sauf pour le nom du jeu qui
 * s'écrit toujours en français ([plate]). Échelle courte.
 */
@Immutable
data class CoffreTypography(
    /** Titres d'émotion (victoire, échec) : gravés dans le laiton. */
    val display: TextStyle,
    val title: TextStyle,
    val heading: TextStyle,
    val button: TextStyle,
    val number: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    /** Le nom du jeu frappé sur la plaque (toujours au pochoir, quelle que soit la langue). */
    val plate: TextStyle,
    /** Les chiffres frappés des molettes et des compteurs (toujours au pochoir : ce sont des chiffres). */
    val digits: TextStyle,
    /** Petite mention au pochoir sous le libellé d'une plaque, ou sur le velours. */
    val stencilSmall: TextStyle,
)

@Suppress("LongMethod")
@Composable
fun coffreTypography(): CoffreTypography {
    val stencilLatin =
        FontFamily(
            Font(Res.font.stardos_stencil_regular, FontWeight.Normal),
            Font(Res.font.stardos_stencil_bold, FontWeight.Bold),
        )
    val sansLatin =
        FontFamily(
            Font(Res.font.nunito_regular, FontWeight.Normal),
            Font(Res.font.nunito_bold, FontWeight.Bold),
            Font(Res.font.nunito_extrabold, FontWeight.ExtraBold),
        )
    val stencil = scriptAware(stencilLatin)
    val sans = scriptAware(sansLatin)
    return CoffreTypography(
        display =
            TextStyle(
                fontFamily = stencil,
                fontWeight = FontWeight.Bold,
                fontSize = 38.sp,
                lineHeight = 44.sp,
                color = CoffreColors.BrassLight,
            ),
        title =
            TextStyle(
                fontFamily = stencil,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                color = CoffreColors.Ink,
            ),
        heading =
            TextStyle(
                fontFamily = stencil,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                lineHeight = 23.sp,
                color = CoffreColors.Ink,
            ),
        button =
            TextStyle(
                fontFamily = stencil,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 24.sp,
                color = CoffreColors.Iron,
            ),
        number =
            TextStyle(
                fontFamily = stencil,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                lineHeight = 22.sp,
                color = CoffreColors.Ivory,
            ),
        body = TextStyle(fontFamily = sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp, color = CoffreColors.Ink),
        bodyStrong =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                color = CoffreColors.Ink,
            ),
        label =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                lineHeight = 16.sp,
                color = CoffreColors.InkSoft,
            ),
        caption =
            TextStyle(
                fontFamily = sans,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = CoffreColors.InkSoft,
            ),
        plate =
            TextStyle(
                fontFamily = stencilLatin,
                fontWeight = FontWeight.Bold,
                fontSize = 46.sp,
                lineHeight = 48.sp,
                letterSpacing = 2.sp,
                color = CoffreColors.Iron,
            ),
        digits =
            TextStyle(
                fontFamily = stencilLatin,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                lineHeight = 28.sp,
                color = CoffreColors.Ivory,
            ),
        stencilSmall =
            TextStyle(
                fontFamily = stencil,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.5.sp,
                color = CoffreColors.Ivory,
            ),
    )
}

val LocalCoffreTypography = staticCompositionLocalOf<CoffreTypography> { error("CoffreTheme absent") }
