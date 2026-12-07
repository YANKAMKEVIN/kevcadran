package dev.kevin.kevcadran.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Texte gravé ou frappé : le trait (couleur du style) et, décalé de [depth] vers le bas, le reflet de la
 * matière sur le bord de la gravure ([highlight]). Sur le laiton, le reflet est clair ; sur le velours
 * ou l'acier, sombre (ombre portée des lettres frappées). Le reflet est muet pour les lecteurs d'écran.
 */
@Composable
fun EngravedText(
    text: String,
    style: TextStyle,
    highlight: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    maxLines: Int = Int.MAX_VALUE,
    depth: Dp = 1.dp,
    autoSize: TextAutoSize? = null,
) {
    val aligned = style.copy(textAlign = textAlign)
    val place =
        when (textAlign) {
            TextAlign.Center -> Alignment.TopCenter
            TextAlign.End, TextAlign.Right -> Alignment.TopEnd
            else -> Alignment.TopStart
        }
    Box(modifier, contentAlignment = place) {
        BasicText(
            text,
            style = aligned.copy(color = highlight),
            maxLines = maxLines,
            overflow = TextOverflow.Clip,
            autoSize = autoSize,
            modifier = Modifier.offset(y = depth).clearAndSetSemantics {},
        )
        BasicText(text, style = aligned, maxLines = maxLines, overflow = TextOverflow.Clip, autoSize = autoSize)
    }
}
