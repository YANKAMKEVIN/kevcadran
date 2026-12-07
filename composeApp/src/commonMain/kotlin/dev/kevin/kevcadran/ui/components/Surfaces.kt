package dev.kevin.kevcadran.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing

/**
 * Plaque d'ivoire gravé, cerclée de laiton et vissée aux quatre coins : le support des textes hors du
 * coffre (réglages, carnet, fenêtres). On y écrit à l'encre café. [frame] change le cerclage (laiton
 * clair pour l'atelier en cours, par exemple).
 */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    frame: Color = CoffreColors.BrassShade,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .drawBehind { drawIvoryPlaque(frame) }
            .padding(horizontal = Spacing.xl, vertical = Spacing.l)
            .padding(bottom = Dimens.plateDrop),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
        content = content,
    )
}

/** La plaque d'ivoire et ses quatre vis. */
fun DrawScope.drawIvoryPlaque(frame: Color) {
    drawPlate(Plate.IVORY, frame = frame)
    val face = size.height - Dimens.plateDrop.toPx()
    val inset = Dimens.plateCut.toPx() + Dimens.plateFrame.toPx()
    val r = Dimens.rivetSmall.toPx() / 2 + 1f
    drawScrew(Offset(inset, inset), r, SCREWS[0])
    drawScrew(Offset(size.width - inset, inset), r, SCREWS[1])
    drawScrew(Offset(inset, face - inset), r, SCREWS[2])
    drawScrew(Offset(size.width - inset, face - inset), r, SCREWS[3])
}

/**
 * Écran secondaire (réglages, carnet) : la molette de retour, le titre au pochoir ivoire sur le velours,
 * contenu centré de largeur bornée.
 */
@Composable
fun MenuScaffold(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    tag: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    ScreenBackground(Modifier.testTag(tag)) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.l)) {
            Row(Modifier.fillMaxWidth().height(Dimens.topBar), verticalAlignment = Alignment.CenterVertically) {
                RoundIconButton(CoffreIcons.Back, backLabel, onBack, Modifier.testTag("retour"))
                EngravedText(
                    title,
                    CoffreTheme.type.title.copy(color = CoffreColors.Ivory),
                    CoffreColors.VelvetDeep,
                    Modifier.padding(start = Spacing.m).weight(1f).semantics { heading() },
                    textAlign = TextAlign.Start,
                    maxLines = 1,
                    depth = Dimens.plateBevel,
                )
            }
            Column(
                Modifier.widthIn(max = Dimens.contentMaxWidth).fillMaxWidth().align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
                content = content,
            )
        }
    }
}

/** Rangée d'étoiles : [count] pleines sur [of]. La couleur n'est pas seule à parler : les vides sont creuses. */
@Composable
fun StarRow(
    count: Int,
    modifier: Modifier = Modifier,
    of: Int = MAX_STARS,
    size: Dp = Dimens.star,
) {
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
        repeat(of) { i ->
            Icon(
                CoffreIcons.Star,
                contentDescription = null,
                tint = if (i < count) CoffreColors.BrassLight else CoffreColors.InkFaint,
                modifier = Modifier.size(size),
            )
        }
    }
}

const val MAX_STARS = 3

/** Les vis des quatre coins ne sont pas toutes serrées dans le même sens. */
private val SCREWS = floatArrayOf(30f, -45f, 80f, 10f)
