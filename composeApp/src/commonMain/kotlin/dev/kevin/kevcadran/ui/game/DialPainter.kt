package dev.kevin.kevcadran.ui.game

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.scene.DialGeometry
import dev.kevin.kevcadran.scene.DialScene
import dev.kevin.kevcadran.ui.theme.CoffreColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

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

/** Épaisseur du cerclage de laiton autour du cadran, en épaisseurs de disque. */
internal const val RIM = 0.22f
private const val KNURL_PER_SECTOR = 5
private const val WEDGE = 0.26f
private const val WEDGE_EDGE = 0.55f
private const val ALIGNED_LINE = 0.08f
private const val BEAT_MIN = 0.35f
private const val ARROW_SPAN = 0.8f
internal const val QUARTER = 90f
private const val HALF_TURN = 180f
private const val GLOW = 0.7f
