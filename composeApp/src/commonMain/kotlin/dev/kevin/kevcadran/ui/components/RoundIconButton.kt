package dev.kevin.kevcadran.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.Dimens

/**
 * Bouton à icône (pause, réglages, carnet, retour) : une molette crantée de laiton, l'icône gravée à
 * l'acier noirci sur sa face. Sous le doigt, la molette tourne d'un cran. Cible de 48 dp au moins.
 * [background] change la face (émail rouge pour un outil qui presse).
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = Dimens.knob,
    background: Color = CoffreColors.BrassFace,
    tint: Color = CoffreColors.Iron,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val turn by animateFloatAsState(if (pressed) Crank.NOTCH_DEGREES else 0f)
    Box(
        modifier =
            modifier
                .size(size)
                .alpha(if (enabled) 1f else DISABLED_ALPHA)
                .drawBehind {
                    val r = this.size.minDimension / 2 - Dimens.knurlDepth.toPx() / 2
                    drawKnurledDial(Offset(this.size.width / 2, this.size.height / 2), r, turn, face = background, showIndex = false)
                }.clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier =
                Modifier.size(Dimens.icon).graphicsLayer {
                    scaleX = if (pressed) PRESSED_SCALE else 1f
                    scaleY = if (pressed) PRESSED_SCALE else 1f
                },
        )
    }
}

private const val PRESSED_SCALE = 0.92f
private const val DISABLED_ALPHA = 0.45f
