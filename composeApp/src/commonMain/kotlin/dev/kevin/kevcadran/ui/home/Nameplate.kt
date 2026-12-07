package dev.kevin.kevcadran.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.sp
import dev.kevin.kevcadran.ui.components.EngravedText
import dev.kevin.kevcadran.ui.components.Plate
import dev.kevin.kevcadran.ui.components.drawPlate
import dev.kevin.kevcadran.ui.components.drawRivet
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing

/**
 * La plaque du fabricant, rivetée sur la porte : le nom du jeu frappé au pochoir dans le laiton brossé.
 * La première ligne en grand, la suite plus petite et espacée, comme sur une plaque de coffre-fort.
 * Le nom se lit d'un seul tenant pour les lecteurs d'écran.
 */
@Composable
fun Nameplate(
    title: String,
    modifier: Modifier = Modifier,
) {
    val lines = title.split('\n').map { it.trim().uppercase() }.filter { it.isNotEmpty() }
    val spoken = title.replace('\n', ' ')
    val plate = CoffreTheme.type.plate
    Column(
        modifier
            .clearAndSetSemantics {
                contentDescription = spoken
                heading()
            }.drawBehind { drawNameplate() }
            .padding(horizontal = Spacing.xxl, vertical = Spacing.l)
            .padding(bottom = Dimens.plateDrop),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        lines.forEachIndexed { i, line ->
            val style = if (i == 0) plate else plate.copy(fontSize = SUB_SIZE, lineHeight = SUB_LINE, letterSpacing = SUB_SPACING)
            EngravedText(
                line,
                style,
                CoffreColors.EngraveLight,
                Modifier.fillMaxWidth(),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = MIN_SIZE, maxFontSize = style.fontSize),
            )
        }
    }
}

/** La plaque et ses quatre rivets. */
private fun DrawScope.drawNameplate() {
    drawPlate(Plate.BRASS)
    val face = size.height - Dimens.plateDrop.toPx()
    val inset = Dimens.plateCut.toPx() + Dimens.rivet.toPx() / 2
    val r = Dimens.rivet.toPx() / 2
    val right = size.width - inset
    val bottom = face - inset
    listOf(Offset(inset, inset), Offset(right, inset), Offset(inset, bottom), Offset(right, bottom)).forEach { drawRivet(it, r) }
}

private val SUB_SIZE = 24.sp
private val SUB_LINE = 28.sp
private val SUB_SPACING = 5.sp
private val MIN_SIZE = 14.sp
