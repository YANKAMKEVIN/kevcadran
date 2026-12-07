package dev.kevin.kevcadran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.Dimens

/**
 * Le chemin vers le prochain coffre-trésor : une barrette d'acier percée de [of] logements, où chaque
 * niveau gagné libère une goupille de laiton ([released]). La phrase qui l'accompagne dit la même chose
 * aux lecteurs d'écran : la barrette est muette.
 */
@Composable
fun PinRow(
    released: Int,
    of: Int,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.height(Dimens.pinRail).clearAndSetSemantics {}) {
        drawPlate(Plate.IRON, cut = Dimens.plateCutSmall.toPx())
        val face = size.height - Dimens.plateDrop.toPx()
        val margin = Dimens.plateCutSmall.toPx() + Dimens.pin.toPx() / 2
        val step = if (of > 1) (size.width - 2 * margin) / (of - 1) else 0f
        val r = Dimens.pin.toPx() / 2
        repeat(of) { i ->
            // Les goupilles se libèrent dans le sens de la lecture.
            val slot = if (rtl) of - 1 - i else i
            val c = Offset(margin + slot * step, face / 2)
            if (i < released.coerceIn(0, of)) drawReleasedPin(c, r) else drawEmptySocket(c, r)
        }
    }
}

/** Goupille libérée : la tête de laiton qui dépasse, avec son reflet. */
private fun DrawScope.drawReleasedPin(
    c: Offset,
    r: Float,
) {
    drawCircle(CoffreColors.BrassEdge, r, c)
    drawCircle(Brush.radialGradient(listOf(CoffreColors.BrassLight, CoffreColors.BrassShade), c - Offset(r / 3, r / 3), r), r * HEAD, c)
}

/** Logement encore fermé : un trou sombre, la goupille au fond. */
private fun DrawScope.drawEmptySocket(
    c: Offset,
    r: Float,
) {
    drawCircle(CoffreColors.IronLight, r, c)
    drawCircle(SOCKET, r * HEAD, c + Offset(0f, r * DEPTH))
}

private val SOCKET = Color(0xFF0A0A0A)
private const val HEAD = 0.78f
private const val DEPTH = 0.08f
