package dev.kevin.kevcadran.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Link
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.scene.DialGeometry
import dev.kevin.kevcadran.scene.DialScene
import dev.kevin.kevcadran.scene.Pt
import dev.kevin.kevcadran.ui.theme.CoffreColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Disque saisi par le doigt et avance montrée (en crans, fractionnaire). */
data class DragPreview(
    val ring: Int,
    val shown: Float,
)

/** Ce que le dessin d'une image doit savoir en plus de la scène. */
class DialMarks(
    val preview: DragPreview?,
    /** Disque conseillé par l'indice (ou montré par le tutoriel) et sens conseillé. */
    val advised: Int?,
    val advisedSteps: Int,
    /** Disque qu'on vient d'essayer de tourner en vain, et force du flash (0..1). */
    val flashRing: Int?,
    val flash: Float,
    /** Pulsation de l'indice (0..1). */
    val beat: Float,
    /** Le tutoriel assombrit tout sauf le disque à tourner. */
    val spotlight: Boolean,
)

/** Le coffre entier à l'instant [t] : porte, pênes, cadran, rayons, liens, moyeu et mises en avant. */
fun DrawScope.drawDial(
    g: DialGeometry,
    game: GameState,
    scene: DialScene,
    t: Long,
    marks: DialMarks,
) {
    val level = game.level
    val opening = scene.opening(t)
    val shown = FloatArray(level.rings.size) { shownRotation(level, scene, it, t, marks.preview) }
    drawDoor(g, opening)
    drawCircle(CoffreColors.SunDeep, g.radius + g.band * RIM, Offset(g.cx, g.cy))
    drawCircle(CoffreColors.Brass, g.radius + g.band * RIM * 0.55f, Offset(g.cx, g.cy))
    level.rings.indices.forEach { drawRing(g, level, it, shown[it]) }
    level.rays.forEach { ray -> drawRayWedge(g, g.rayDegrees(ray)) }
    level.rings.indices.forEach { ring ->
        level.rings[ring].symbols.forEachIndexed { sector, sym ->
            val p = g.symbol(ring, sector, shown[ring])
            drawSymbol(sym, Offset(p.x, p.y), g.symbolSize(ring))
        }
    }
    aligned(game, scene, t, marks.preview).forEach { ring -> ringOutline(g, ring, CoffreColors.Sun, g.band * ALIGNED_LINE) }
    drawMarks(g, level, marks)
    level.links.forEachIndexed { index, link -> drawLink(g, link, g.laneDegrees(index), marks.preview?.ring == link.from) }
    drawHub(g, opening)
    level.rays.forEach { ray ->
        val p = g.plate(ray)
        val s = g.plateSize
        drawRoundRect(CoffreColors.SunDeep, Offset(p.x - s / 2, p.y - s / 2), Size(s, s), CornerRadius(s * 0.22f))
        drawRoundRect(CoffreColors.Brass, Offset(p.x - s * 0.44f, p.y - s * 0.44f), Size(s * 0.88f, s * 0.88f), CornerRadius(s * 0.18f))
        drawSymbol(ray.symbol, Offset(p.x, p.y), s * 0.72f)
    }
    if (opening >
        0f
    ) {
        drawCircle(
            CoffreColors.Sun.copy(alpha = opening * GLOW),
            g.radius + g.band * RIM,
            Offset(g.cx, g.cy),
            style =
                Stroke(g.band * 0.3f),
        )
    }
    if (marks.spotlight && marks.advised != null) drawSpotlight(g, marks.advised)
}

/** Rotation affichée : celle de la scène, plus l'aperçu du doigt sur le disque saisi et ceux qu'il entraîne. */
private fun shownRotation(
    level: Level,
    scene: DialScene,
    ring: Int,
    t: Long,
    preview: DragPreview?,
): Float {
    val base = scene.angle(ring, t)
    if (preview == null) return base
    val drive = Rules.effect(level, preview.ring).firstOrNull { it.ring == ring } ?: return base
    return base + drive.steps * preview.shown
}

/** Disques alignés à montrer : posés sur leur cran, ou, pendant l'aperçu, ceux que le geste alignerait. */
private fun aligned(
    game: GameState,
    scene: DialScene,
    t: Long,
    preview: DragPreview?,
): List<Int> {
    val level = game.level
    val rotations =
        if (preview == null) game.rotations else Rules.apply(level, game.rotations, preview.ring, preview.shown.roundToInt())
    return level.rings.indices.filter { Rules.isAligned(level, it, rotations[it]) && (preview != null || scene.settled(it, t)) }
}

/** Porte d'acier rivetée, et quatre pênes de laiton qui rentrent quand le coffre s'ouvre. */
private fun DrawScope.drawDoor(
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

/** Un disque : couronne de bois (acier s'il est grippé), crans entre les secteurs, bord moleté s'il a sa poignée. */
private fun DrawScope.drawRing(
    g: DialGeometry,
    level: Level,
    ring: Int,
    rotation: Float,
) {
    val center = Offset(g.cx, g.cy)
    val handle = level.rings[ring].handle
    val fill =
        when {
            !handle -> CoffreColors.SteelLight
            ring % 2 == 0 -> CoffreColors.Wood
            else -> CoffreColors.WoodAlt
        }
    val line = if (handle) CoffreColors.WoodLine else CoffreColors.SteelDeep
    drawCircle(fill, g.mid(ring), center, style = Stroke(g.band))
    for (k in 0 until level.sectors) {
        val deg = (k + 0.5f + rotation) * g.sectorDegrees
        val a = g.point(g.inner(ring) + g.band * 0.08f, deg)
        val b = g.point(g.outer(ring) - g.band * 0.08f, deg)
        drawLine(line, Offset(a.x, a.y), Offset(b.x, b.y), g.band * 0.04f)
    }
    if (handle) {
        // Le bord moleté : on voit qu'il se saisit, et il tourne avec le disque.
        val ticks = (level.sectors * KNURL_PER_SECTOR)
        for (j in 0 until ticks) {
            val deg = (rotation + j.toFloat() / KNURL_PER_SECTOR) * g.sectorDegrees
            val a = g.point(g.outer(ring) - g.band * 0.13f, deg)
            val b = g.point(g.outer(ring) - g.band * 0.02f, deg)
            drawLine(line, Offset(a.x, a.y), Offset(b.x, b.y), g.band * 0.035f)
        }
    } else {
        val dash = g.band * 0.18f
        drawCircle(
            CoffreColors.SteelDeep,
            g.outer(ring) - g.band * 0.08f,
            center,
            style = Stroke(g.band * 0.05f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash, dash * 0.7f))),
        )
    }
    drawCircle(CoffreColors.WoodLine, g.outer(ring), center, style = Stroke(g.band * 0.03f))
}

/** Rayon doré : un coin translucide qui traverse les disques jusqu'à sa plaque. */
private fun DrawScope.drawRayWedge(
    g: DialGeometry,
    degrees: Float,
) {
    val sd = g.sectorDegrees
    val r = g.radius
    drawArc(
        CoffreColors.Sun.copy(alpha = WEDGE),
        degrees - QUARTER - sd / 2,
        sd,
        true,
        Offset(g.cx - r, g.cy - r),
        Size(2 * r, 2 * r),
    )
    for (side in listOf(-0.5f, 0.5f)) {
        val a = g.point(g.hub, degrees + side * sd)
        val b = g.point(r, degrees + side * sd)
        drawLine(CoffreColors.SunDeep.copy(alpha = WEDGE_EDGE), Offset(a.x, a.y), Offset(b.x, b.y), g.band * 0.04f)
    }
}

/** Aperçu (bleu), indice (doré pulsé) et toucher refusé (rouge). */
private fun DrawScope.drawMarks(
    g: DialGeometry,
    level: Level,
    marks: DialMarks,
) {
    val arrowLane = g.laneDegrees(level.links.size)
    marks.preview?.let { p ->
        Rules.effect(level, p.ring).forEach { drive ->
            val width = if (drive.ring == p.ring) g.band * 0.1f else g.band * 0.07f
            ringOutline(g, drive.ring, CoffreColors.Action, width)
            val steps = drive.steps * p.shown.roundToInt()
            if (steps != 0) drawTurnArrow(g, drive.ring, steps, CoffreColors.Action, arrowLane)
        }
    }
    marks.advised?.let { ring ->
        val color = CoffreColors.Sun.copy(alpha = BEAT_MIN + (1f - BEAT_MIN) * marks.beat)
        ringOutline(g, ring, color, g.band * 0.12f)
        if (marks.preview == null && marks.advisedSteps != 0) drawTurnArrow(g, ring, marks.advisedSteps, CoffreColors.SunDeep, arrowLane)
    }
    val flashRing = marks.flashRing
    if (flashRing != null && marks.flash > 0f) ringOutline(g, flashRing, CoffreColors.Danger.copy(alpha = marks.flash), g.band * 0.12f)
}

/** Contour d'un disque : un trait sur chacun de ses deux bords. */
private fun DrawScope.ringOutline(
    g: DialGeometry,
    ring: Int,
    color: Color,
    width: Float,
) {
    val center = Offset(g.cx, g.cy)
    drawCircle(color, g.outer(ring) - width / 2, center, style = Stroke(width))
    drawCircle(color, g.inner(ring) + width / 2, center, style = Stroke(width))
}

/** Flèche courbe le long du disque [ring], dans le sens de [steps], centrée sur la voie [lane]. */
private fun DrawScope.drawTurnArrow(
    g: DialGeometry,
    ring: Int,
    steps: Int,
    color: Color,
    lane: Float,
) {
    val sign = if (steps > 0) 1f else -1f
    val span = g.sectorDegrees * ARROW_SPAN
    val start = lane - sign * span / 2
    val r = g.mid(ring)
    val width = g.band * 0.13f
    drawArc(
        color,
        start - QUARTER,
        sign * span,
        false,
        Offset(g.cx - r, g.cy - r),
        Size(2 * r, 2 * r),
        style = Stroke(width, cap = StrokeCap.Round),
    )
    val end = lane + sign * span / 2
    val rad = end * PI.toFloat() / HALF_TURN
    val tip = g.point(r, end)
    val dir = Offset(cos(rad) * sign, sin(rad) * sign)
    val out = Offset(sin(rad), -cos(rad))
    val h = g.band * 0.3f
    val head =
        Path().apply {
            moveTo(tip.x + dir.x * h, tip.y + dir.y * h)
            lineTo(tip.x + out.x * h * 0.6f, tip.y + out.y * h * 0.6f)
            lineTo(tip.x - out.x * h * 0.6f, tip.y - out.y * h * 0.6f)
            close()
        }
    drawPath(head, color)
}

/**
 * Un lien : tige de laiton sur sa voie, goupille côté disque qui entraîne, pointe côté disque entraîné.
 * Un lien croisé (qui tourne à l'envers) est en pointillé et porte un X : on le reconnaît sans couleur.
 */
private fun DrawScope.drawLink(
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
private fun DrawScope.drawHub(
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
private fun DrawScope.drawSpotlight(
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

private const val RIM = 0.22f
private const val CORNERS = 4
private const val BOLT_TRAVEL = 0.1f
private const val KNURL_PER_SECTOR = 5
private const val WEDGE = 0.26f
private const val WEDGE_EDGE = 0.55f
private const val ALIGNED_LINE = 0.08f
private const val BEAT_MIN = 0.35f
private const val ARROW_SPAN = 0.8f
private const val QUARTER = 90f
private const val HALF_TURN = 180f
private const val GLOW = 0.7f
private const val SPOT_DIM = 0.42f
