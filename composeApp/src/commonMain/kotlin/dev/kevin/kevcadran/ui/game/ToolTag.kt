package dev.kevin.kevcadran.ui.game

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import dev.kevin.kevcadran.ui.components.LocalUiFeedback
import dev.kevin.kevcadran.ui.components.Plate
import dev.kevin.kevcadran.ui.components.drawPlate
import dev.kevin.kevcadran.ui.components.pulse
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing

/**
 * Un outil du perceur, pendu à la tringle : une étiquette de laiton découpée, percée en haut, l'outil
 * gravé dessus (le stéthoscope pour l'indice), son nom au pochoir dessous. [urgent] cercle l'étiquette
 * d'émail rouge et la fait battre (impasse : il faut annuler). Cible de 58 dp.
 */
@Composable
fun ToolTag(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val sway by animateFloatAsState(if (pressed) SWAY else 0f)
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        Box(
            Modifier
                .size(Dimens.toolTag)
                .graphicsLayer {
                    rotationZ = sway
                    scaleX = 1f + beat * URGENT_GROW
                    scaleY = 1f + beat * URGENT_GROW
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .drawBehind {
                    drawPlate(Plate.BRASS, cut = Dimens.plateCut.toPx(), frame = if (urgent) CoffreColors.Enamel else null)
                    val hole = Offset(size.width / 2, Dimens.plateCut.toPx())
                    drawCircle(CoffreColors.BrassEdge, Dimens.rivetSmall.toPx() * HOLE_RIM, hole)
                    drawCircle(CoffreColors.Iron, Dimens.rivetSmall.toPx() / 2, hole)
                }.testTag(tag)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.padding(top = Spacing.s, bottom = Dimens.plateDrop),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = CoffreColors.Iron, modifier = Modifier.size(Dimens.icon))
        }
        Text(
            label,
            style = CoffreTheme.type.stencilSmall.copy(color = if (enabled) CoffreColors.Ivory else CoffreColors.IvoryLine),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val SWAY = -6f
private const val URGENT_GROW = 0.1f
private const val DISABLED_ALPHA = 0.45f
private const val HOLE_RIM = 0.8f
