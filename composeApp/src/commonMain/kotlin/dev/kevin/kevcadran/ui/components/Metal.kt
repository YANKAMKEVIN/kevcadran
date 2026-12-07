package dev.kevin.kevcadran.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.Dimens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Les trois matières des plaques : laiton brossé, ivoire gravé, acier noirci. */
enum class Plate(
    val top: Color,
    val bottom: Color,
    val edge: Color,
    val streak: Color,
) {
    BRASS(CoffreColors.BrassLight, CoffreColors.BrassShade, CoffreColors.BrassEdge, CoffreColors.BrassStreak),
    IVORY(CoffreColors.Ivory, CoffreColors.IvoryDeep, CoffreColors.IvoryLine, Color.Transparent),
    IRON(CoffreColors.IronBevel, CoffreColors.Iron, CoffreColors.Iron, Color(0x0DFFFFFF)),
}

/** Rectangle aux quatre coins coupés en biais : la découpe d'une plaque de coffre. */
fun cutCorners(
    topLeft: Offset,
    size: Size,
    cut: Float,
): Path =
    Path().apply {
        val (x, y) = topLeft
        val c = cut.coerceAtMost(minOf(size.width, size.height) / 2)
        moveTo(x + c, y)
        lineTo(x + size.width - c, y)
        lineTo(x + size.width, y + c)
        lineTo(x + size.width, y + size.height - c)
        lineTo(x + size.width - c, y + size.height)
        lineTo(x + c, y + size.height)
        lineTo(x, y + size.height - c)
        lineTo(x, y + c)
        close()
    }

/**
 * Une plaque posée sur le velours : ombre portée, tranche, face (dégradé de la matière, traits de
 * brossage pour le métal), biseau clair en haut. [sink] l'enfonce (plaque pressée).
 */
fun DrawScope.drawPlate(
    plate: Plate,
    cut: Float = Dimens.plateCut.toPx(),
    sink: Float = 0f,
    frame: Color? = null,
) {
    val drop = Dimens.plateDrop.toPx()
    val bevel = Dimens.plateBevel.toPx()
    val face = Size(size.width, size.height - drop)
    drawPath(cutCorners(Offset(0f, drop), face, cut), PLATE_SHADOW)
    drawPath(cutCorners(Offset(0f, sink), face, cut), plate.edge)
    val inner = Size(face.width - 2 * bevel, face.height - 2 * bevel)
    val innerPath = cutCorners(Offset(bevel, sink + bevel), inner, cut * INNER_CUT)
    drawPath(innerPath, Brush.verticalGradient(listOf(plate.top, plate.bottom), startY = sink, endY = sink + face.height))
    if (plate.streak.alpha > 0f) drawBrushing(innerPath, plate.streak)
    drawLine(BEVEL_LIGHT, Offset(cut, sink + bevel), Offset(size.width - cut, sink + bevel), bevel / 2)
    if (frame != null) drawPath(innerPath, frame, style = Stroke(Dimens.plateFrame.toPx()))
}

/** Traits de brossage horizontaux, limités à la face. */
private fun DrawScope.drawBrushing(
    face: Path,
    streak: Color,
) {
    val step = Dimens.brushStep.toPx()
    val bounds = face.getBounds()
    var y = bounds.top + step / 2
    var i = 0
    while (y < bounds.bottom) {
        val inset = bounds.width * BRUSH_INSETS[i % BRUSH_INSETS.size]
        drawLine(streak, Offset(bounds.left + inset, y), Offset(bounds.right - inset / 2, y), 1f)
        y += step
        i++
    }
}

/** Un rivet de laiton à tête bombée. */
fun DrawScope.drawRivet(
    center: Offset,
    radius: Float,
) {
    drawCircle(PLATE_SHADOW, radius, center + Offset(0f, radius * RIVET_DROP))
    drawCircle(CoffreColors.BrassEdge, radius, center)
    val shine = center - Offset(radius / 3, radius / 3)
    drawCircle(
        Brush.radialGradient(listOf(CoffreColors.BrassLight, CoffreColors.BrassShade), shine, radius * RIVET_SPREAD),
        radius * RIVET_HEAD,
        center,
    )
}

/** Une vis à tête fendue (fente de biais, chaque vis tournée autrement : [angle] en degrés). */
fun DrawScope.drawScrew(
    center: Offset,
    radius: Float,
    angle: Float,
) {
    drawRivet(center, radius)
    val a = angle * PI.toFloat() / HALF_TURN
    val d = Offset(cos(a), sin(a)) * radius * SLOT
    drawLine(CoffreColors.BrassEdge, center - d, center + d, radius * SLOT_WIDTH)
}

/**
 * Molette crantée vue de face : couronne de [teeth] dents de laiton, face brossée en rond, et un index
 * gravé (la face tourne de [rotation] degrés). [face] change la couleur du centre.
 */
fun DrawScope.drawKnurledDial(
    center: Offset,
    radius: Float,
    rotation: Float,
    teeth: Int = KNURL_TEETH,
    face: Color = CoffreColors.BrassFace,
    index: Color = CoffreColors.Iron,
    showIndex: Boolean = true,
) {
    val depth = Dimens.knurlDepth.toPx()
    drawCircle(PLATE_SHADOW, radius, center + Offset(0f, depth))
    rotate(rotation, center) {
        drawPath(knurl(center, radius, radius - depth, teeth), CoffreColors.BrassEdge)
        drawCircle(CoffreColors.BrassShade, radius - depth, center)
        drawCircle(
            Brush.radialGradient(listOf(CoffreColors.BrassLight, face), center - Offset(radius / 4, radius / 3), radius),
            radius - depth * 2,
            center,
        )
        drawCircle(CoffreColors.BrassEdge, radius - depth * 2, center, style = Stroke(1f))
        if (showIndex) {
            val top = center - Offset(0f, radius - depth * 2.5f)
            drawLine(index, top, top + Offset(0f, radius * INDEX_LENGTH), radius * INDEX_WIDTH)
        }
    }
}

/** La couronne dentée : alternance de pointes ([outer]) et de creux ([inner]). */
private fun knurl(
    center: Offset,
    outer: Float,
    inner: Float,
    teeth: Int,
): Path =
    Path().apply {
        val step = 2 * PI / teeth
        for (i in 0 until teeth) {
            val a0 = i * step
            val p0 = polar(center, a0, inner)
            val p1 = polar(center, a0 + step * TOOTH_RISE, outer)
            val p2 = polar(center, a0 + step * TOOTH_FALL, outer)
            if (i == 0) moveTo(p0.x, p0.y) else lineTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
            lineTo(p2.x, p2.y)
        }
        close()
    }

/** Le point à l'angle [a] (radians) et à la distance [r] de [center]. */
private fun polar(
    center: Offset,
    a: Double,
    r: Float,
): Offset = Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat())

private val PLATE_SHADOW = Color(0x59000000)
private val BEVEL_LIGHT = Color(0x66FFFFFF)
private const val INNER_CUT = 0.8f
private const val RIVET_DROP = 0.35f
private const val RIVET_HEAD = 0.78f
private const val RIVET_SPREAD = 1.4f
private const val SLOT = 0.62f
private const val SLOT_WIDTH = 0.28f
private const val HALF_TURN = 180f
private const val KNURL_TEETH = 28
private const val TOOTH_RISE = 0.25
private const val TOOTH_FALL = 0.6
private const val INDEX_LENGTH = 0.42f
private const val INDEX_WIDTH = 0.12f

/** Décalages des traits de brossage (en part de la largeur) : le brossage n'est pas une grille. */
private val BRUSH_INSETS = floatArrayOf(0.02f, 0.12f, 0.05f, 0.2f, 0.08f, 0.0f, 0.15f)
