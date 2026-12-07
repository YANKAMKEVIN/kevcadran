package dev.kevin.kevcadran.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing

/**
 * Les trois rangs de bouton : l'action (plaque de laiton à molette, une seule par écran), le secondaire
 * (plaque d'ivoire vissée), le discret (mention au pochoir sur le velours).
 */
enum class ButtonStyle { PRIMARY, SECONDARY, GHOST }

/**
 * Le bouton du coffre : une plaque découpée, vissée sur le velours.
 *  - PRIMARY : plaque de laiton brossé, une molette crantée à sa tête (à droite en arabe), le libellé gravé
 *    au pochoir et, dessous, une mention ([note]) ; la molette tourne de [dialRotation] degrés ;
 *  - SECONDARY : plaque d'ivoire tenue par deux vis, libellé gravé ;
 *  - GHOST : le libellé au pochoir sur le velours, souligné d'un trait de laiton.
 * Il s'enfonce sous le doigt, joue le son d'interface et un effleurement haptique.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    enabled: Boolean = true,
    small: Boolean = false,
    note: String? = null,
    dialRotation: Float = 0f,
) {
    val feedback = LocalUiFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val height = buttonHeight(style, small)
    val drop = Dimens.plateDrop
    Box(
        modifier =
            modifier
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }.alpha(if (enabled) 1f else DISABLED_ALPHA)
                .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button) {
                    feedback()
                    onClick()
                }.drawBehind {
                    val sink = if (pressed) drop.toPx() / 2 else 0f
                    when (style) {
                        ButtonStyle.PRIMARY -> drawDialPlate(sink, rtl, dialRotation)
                        ButtonStyle.SECONDARY -> drawScrewedIvory(sink)
                        ButtonStyle.GHOST -> drawUnderline()
                    }
                }.defaultMinSize(minHeight = height)
                .padding(contentPadding(style, height, rtl)),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, note, style, small)
    }
}

@Composable
private fun Label(
    text: String,
    note: String?,
    style: ButtonStyle,
    small: Boolean,
) {
    val type = CoffreTheme.type
    val labelStyle =
        when (style) {
            ButtonStyle.PRIMARY -> type.button.copy(fontSize = if (small) SMALL_LABEL else type.button.fontSize)
            ButtonStyle.SECONDARY -> type.button.copy(fontSize = SECONDARY_LABEL, lineHeight = SECONDARY_LINE)
            ButtonStyle.GHOST -> type.stencilSmall.copy(fontSize = GHOST_LABEL)
        }
    val highlight = if (style == ButtonStyle.GHOST) CoffreColors.VelvetDeep else CoffreColors.EngraveLight
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        EngravedText(
            text,
            labelStyle,
            highlight,
            maxLines = 1,
            textAlign = TextAlign.Center,
            autoSize = TextAutoSize.StepBased(minFontSize = MIN_LABEL, maxFontSize = labelStyle.fontSize),
        )
        if (note != null) {
            EngravedText(
                note,
                type.stencilSmall.copy(color = CoffreColors.Iron),
                CoffreColors.EngraveLight,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = MIN_LABEL, maxFontSize = type.stencilSmall.fontSize),
            )
        }
    }
}

private fun buttonHeight(
    style: ButtonStyle,
    small: Boolean,
): Dp =
    when {
        small -> Dimens.buttonHeightSmall
        style == ButtonStyle.PRIMARY -> Dimens.dialButton
        else -> Dimens.buttonHeight
    }

private fun contentPadding(
    style: ButtonStyle,
    height: Dp,
    rtl: Boolean,
): PaddingValues {
    val bottom = Dimens.plateDrop + Spacing.xs
    return when (style) {
        ButtonStyle.PRIMARY -> {
            val start = height - Dimens.plateDrop + Spacing.xs
            val end = Spacing.l + Dimens.rivet
            PaddingValues(start = if (rtl) end else start, end = if (rtl) start else end, top = Spacing.xs, bottom = bottom)
        }
        ButtonStyle.SECONDARY -> PaddingValues(start = SIDE, end = SIDE, top = Spacing.xs, bottom = bottom)
        ButtonStyle.GHOST -> PaddingValues(horizontal = Spacing.l, vertical = Spacing.s)
    }
}

/** Plaque de laiton, molette crantée à sa tête (index gravé), deux rivets à l'autre bout. */
private fun DrawScope.drawDialPlate(
    sink: Float,
    rtl: Boolean,
    rotation: Float,
) {
    drawPlate(Plate.BRASS, sink = sink)
    val face = size.height - Dimens.plateDrop.toPx()
    val radius = face / 2 - Dimens.dialInset.toPx()
    val dialX = if (rtl) size.width - face / 2 else face / 2
    drawKnurledDial(Offset(dialX, sink + face / 2), radius, rotation, face = CoffreColors.BrassFace)
    val fromEdge = Dimens.plateCut.toPx() + Dimens.rivet.toPx()
    val rivetX = if (rtl) fromEdge else size.width - fromEdge
    val r = Dimens.rivet.toPx() / 2
    drawRivet(Offset(rivetX, sink + face * RIVET_HIGH), r)
    drawRivet(Offset(rivetX, sink + face * RIVET_LOW), r)
}

/** Plaque d'ivoire tenue par deux vis à fente, une à chaque bout. */
private fun DrawScope.drawScrewedIvory(sink: Float) {
    drawPlate(Plate.IVORY, cut = Dimens.plateCutSmall.toPx(), sink = sink)
    val face = size.height - Dimens.plateDrop.toPx()
    val r = Dimens.rivetSmall.toPx() / 2 + 1f
    val inset = Dimens.plateCutSmall.toPx() + Dimens.rivet.toPx()
    drawScrew(Offset(inset, sink + face / 2), r, SCREW_A)
    drawScrew(Offset(size.width - inset, sink + face / 2), r, SCREW_B)
}

/** Le trait de laiton sous une mention discrète. */
private fun DrawScope.drawUnderline() {
    val y = size.height - Spacing.s.toPx()
    val inset = size.width * UNDERLINE_INSET
    drawLine(CoffreColors.BrassFace, Offset(inset, y), Offset(size.width - inset, y), Dimens.plateBevel.toPx())
}

private const val PRESSED_SCALE = 0.96f
private const val DISABLED_ALPHA = 0.5f
private const val RIVET_HIGH = 0.28f
private const val RIVET_LOW = 0.72f
private const val SCREW_A = 35f
private const val SCREW_B = -20f
private const val UNDERLINE_INSET = 0.18f
private val SMALL_LABEL = 18.sp
private val SECONDARY_LABEL = 18.sp
private val SECONDARY_LINE = 21.sp
private val GHOST_LABEL = 17.sp
private val MIN_LABEL = 11.sp
private val SIDE = Spacing.xl + Dimens.rivet
