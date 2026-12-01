package dev.kevin.kevcadran.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevcadran.domain.model.Link
import dev.kevin.kevcadran.scene.DialGeometry
import dev.kevin.kevcadran.scene.Pt
import dev.kevin.kevcadran.ui.theme.CoffreColors
import kotlin.math.sqrt

// La mécanique du coffre autour des disques : porte et pênes, liens d'entraînement, serrure, voile du tutoriel.

/** Porte d'acier rivetée, et quatre pênes de laiton qui rentrent quand le coffre s'ouvre. */
internal fun DrawScope.drawDoor(
    g: DialGeometry,
    opening: Float,
) {
    val d = g.door
    val left = g.cx - d / 2
    val top = g.cy - d / 2
    drawRoundRect(CoffreColors.SteelDeep, Offset(left, top + d * 0.015f), Size(d, d), CornerRadius(d * 0.08f))
    drawRoundRect(CoffreColors.Steel, Offset(left, top), Size(d, d), CornerRadius(d * 0.08f))
    drawRoundRect(
        CoffreColors.SteelLight,
        Offset(left + d * 0.035f, top + d * 0.035f),
        Size(d * 0.93f, d * 0.93f),
        CornerRadius(d * 0.06f),
        style = Stroke(d * 0.008f),
    )
    for (corner in 0 until CORNERS) {
        val deg = 45f + corner * 90f
        val keeper = g.point(g.radius + g.band * RIM + d * BOLT_TRAVEL, deg)
        val start = g.point(g.radius, deg)
        val end = g.point(g.radius + g.band * RIM + d * BOLT_TRAVEL * (1f - opening), deg)
        drawCircle(CoffreColors.SteelDeep, d * 0.03f, Offset(keeper.x, keeper.y))
        drawLine(CoffreColors.SunDeep, Offset(start.x, start.y), Offset(end.x, end.y), d * 0.045f, StrokeCap.Round)
        drawLine(CoffreColors.Brass, Offset(start.x, start.y), Offset(end.x, end.y), d * 0.028f, StrokeCap.Round)
        val rivet = g.point(d * 0.62f, deg)
        drawCircle(CoffreColors.SteelDeep, d * 0.018f, Offset(rivet.x, rivet.y + d * 0.004f))
        drawCircle(CoffreColors.SteelLight, d * 0.015f, Offset(rivet.x, rivet.y))
    }
}

/**
 * Un lien : tige de laiton sur sa voie, goupille côté disque qui entraîne, pointe côté disque entraîné.
 * Un lien croisé (qui tourne à l'envers) est en pointillé et porte un X : on le reconnaît sans couleur.
 */
internal fun DrawScope.drawLink(
    g: DialGeometry,
    link: Link,
    lane: Float,
    active: Boolean,
) {
    val a = g.point(g.mid(link.from), lane)
    val b = g.point(g.mid(link.to), lane)
    val main = if (active) CoffreColors.Action else CoffreColors.Brass
    val edge = if (active) CoffreColors.ActionDeep else CoffreColors.SunDeep
    val w = g.band * 0.16f
    val dx = b.x - a.x
    val dy = b.y - a.y
    val len = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
    val ux = dx / len
    val uy = dy / len
    val head = g.band * 0.3f
    val stop = Offset(b.x - ux * head, b.y - uy * head)
    val effect = if (link.reverse) PathEffect.dashPathEffect(floatArrayOf(w * 1.4f, w)) else null
    drawLine(edge, Offset(a.x, a.y), stop, w * 1.5f, StrokeCap.Round, effect)
    drawLine(main, Offset(a.x, a.y), stop, w, StrokeCap.Round, effect)
    drawCircle(edge, w * 1.15f, Offset(a.x, a.y))
    drawCircle(main, w * 0.75f, Offset(a.x, a.y))
    val tip =
        Path().apply {
            moveTo(b.x, b.y)
            lineTo(stop.x - uy * head * 0.7f, stop.y + ux * head * 0.7f)
            lineTo(stop.x + uy * head * 0.7f, stop.y - ux * head * 0.7f)
            close()
        }
    drawPath(tip, edge)
    if (link.reverse) {
        val m = Offset((a.x + stop.x) / 2, (a.y + stop.y) / 2)
        val s = g.band * 0.2f
        drawCircle(edge, s * 1.3f, m)
        drawCircle(CoffreColors.Paper, s * 1.05f, m)
        drawLine(edge, Offset(m.x - s * 0.6f, m.y - s * 0.6f), Offset(m.x + s * 0.6f, m.y + s * 0.6f), s * 0.35f, StrokeCap.Round)
        drawLine(edge, Offset(m.x - s * 0.6f, m.y + s * 0.6f), Offset(m.x + s * 0.6f, m.y - s * 0.6f), s * 0.35f, StrokeCap.Round)
    }
}

/** Le moyeu : la serrure, dont le trou de clé tourne d'un quart de tour quand le coffre s'ouvre. */
internal fun DrawScope.drawHub(
    g: DialGeometry,
    opening: Float,
) {
    val c = Offset(g.cx, g.cy)
    val h = g.hub
    drawCircle(CoffreColors.SunDeep, h, c)
    drawCircle(CoffreColors.Brass, h * 0.86f, c)
    drawCircle(CoffreColors.Steel, h * 0.62f, c)
    rotate(opening * QUARTER, c) {
        drawCircle(CoffreColors.SteelDeep, h * 0.2f, Offset(c.x, c.y - h * 0.12f))
        val slot =
            Path().apply {
                moveTo(c.x - h * 0.08f, c.y - h * 0.06f)
                lineTo(c.x + h * 0.08f, c.y - h * 0.06f)
                lineTo(c.x + h * 0.14f, c.y + h * 0.36f)
                lineTo(c.x - h * 0.14f, c.y + h * 0.36f)
                close()
            }
        drawPath(slot, CoffreColors.SteelDeep)
    }
}

/** Tutoriel : un voile partout, sauf sur la couronne du disque à tourner. */
internal fun DrawScope.drawSpotlight(
    g: DialGeometry,
    ring: Int,
) {
    val veil =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            addOval(circle(Pt(g.cx, g.cy), g.outer(ring) + g.band * 0.1f))
            addOval(circle(Pt(g.cx, g.cy), (g.inner(ring) - g.band * 0.1f).coerceAtLeast(0f)))
        }
    drawPath(veil, CoffreColors.Scrim.copy(alpha = SPOT_DIM))
}

private fun circle(
    c: Pt,
    r: Float,
): Rect = Rect(c.x - r, c.y - r, c.x + r, c.y + r)

private const val CORNERS = 4
private const val BOLT_TRAVEL = 0.1f
private const val SPOT_DIM = 0.42f
