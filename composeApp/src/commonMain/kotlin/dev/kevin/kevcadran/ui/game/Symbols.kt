package dev.kevin.kevcadran.ui.game

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.ui.theme.colors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Un symbole complet : pastille ronde à sa couleur, liseré sombre, et sa silhouette dessus. La règle ne
 * repose jamais sur la couleur seule : chaque symbole a une forme qu'on reconnaît en gris.
 */
fun DrawScope.drawSymbol(
    sym: Sym,
    center: Offset,
    diameter: Float,
    alpha: Float = 1f,
) {
    val c = sym.colors
    val r = diameter / 2
    drawCircle(c.dark.copy(alpha = alpha), r, center)
    drawCircle(c.main.copy(alpha = alpha), r * 0.86f, center)
    drawGlyph(sym, center, diameter * 0.62f, c.glyph.copy(alpha = alpha), c.main.copy(alpha = alpha))
}

/**
 * Silhouette d'un symbole dans un carré de côté [size] centré sur [center]. [hole] est la couleur du
 * fond, pour les jours (œil du poisson, anneau de la clé).
 */
fun DrawScope.drawGlyph(
    sym: Sym,
    center: Offset,
    size: Float,
    color: Color,
    hole: Color,
) {
    when (sym) {
        Sym.SOLEIL -> sun(center, size, color)
        Sym.LUNE -> moon(center, size, color, hole)
        Sym.CAURI -> cowrie(center, size, color, hole)
        Sym.POISSON -> fish(center, size, color, hole)
        Sym.FEUILLE -> leaf(center, size, color, hole)
        Sym.CLE -> key(center, size, color, hole)
    }
}

/** Soleil : un disque et huit rayons courts. */
private fun DrawScope.sun(
    center: Offset,
    size: Float,
    color: Color,
) {
    val h = size / 2
    drawCircle(color, h * 0.46f, center)
    val ray = Stroke(width = size * 0.12f, cap = StrokeCap.Round)
    for (i in 0 until SUN_RAYS) {
        val a = i * 2 * PI.toFloat() / SUN_RAYS
        val from = Offset(center.x + sin(a) * h * 0.68f, center.y - cos(a) * h * 0.68f)
        val to = Offset(center.x + sin(a) * h * 0.96f, center.y - cos(a) * h * 0.96f)
        drawLine(color, from, to, strokeWidth = ray.width, cap = StrokeCap.Round)
    }
}

/** Lune : un croissant, ouvert vers la droite. */
private fun DrawScope.moon(
    center: Offset,
    size: Float,
    color: Color,
    hole: Color,
) {
    val h = size / 2
    drawCircle(color, h * 0.9f, center)
    drawCircle(hole, h * 0.74f, Offset(center.x + h * 0.42f, center.y - h * 0.22f))
}

/** Cauri : coquillage ovale, fente dentelée au milieu. */
private fun DrawScope.cowrie(
    center: Offset,
    size: Float,
    color: Color,
    hole: Color,
) {
    val h = size / 2
    drawOval(color, Offset(center.x - h * 0.62f, center.y - h * 0.95f), Size(h * 1.24f, h * 1.9f))
    val slit = Stroke(width = size * 0.08f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path =
        Path().apply {
            moveTo(center.x, center.y - h * 0.66f)
            for (i in 1..COWRIE_TEETH) {
                val y = center.y - h * 0.66f + i * h * 1.32f / COWRIE_TEETH
                val x = center.x + if (i % 2 == 0) -h * 0.1f else h * 0.1f
                lineTo(x, y)
            }
        }
    drawPath(path, hole, style = slit)
}

/** Poisson : corps en amande, queue en V, œil. */
private fun DrawScope.fish(
    center: Offset,
    size: Float,
    color: Color,
    hole: Color,
) {
    val h = size / 2
    val body =
        Path().apply {
            moveTo(center.x - h * 0.95f, center.y)
            quadraticTo(center.x - h * 0.1f, center.y - h * 0.9f, center.x + h * 0.55f, center.y - h * 0.05f)
            lineTo(center.x + h * 0.95f, center.y - h * 0.55f)
            lineTo(center.x + h * 0.95f, center.y + h * 0.55f)
            lineTo(center.x + h * 0.55f, center.y + h * 0.05f)
            quadraticTo(center.x - h * 0.1f, center.y + h * 0.9f, center.x - h * 0.95f, center.y)
            close()
        }
    drawPath(body, color)
    drawCircle(hole, h * 0.12f, Offset(center.x - h * 0.45f, center.y - h * 0.1f))
}

/** Feuille : deux arcs en pointe, nervure au milieu. */
private fun DrawScope.leaf(
    center: Offset,
    size: Float,
    color: Color,
    hole: Color,
) {
    val h = size / 2
    val tip = Offset(center.x + h * 0.7f, center.y - h * 0.7f)
    val stem = Offset(center.x - h * 0.7f, center.y + h * 0.7f)
    val blade =
        Path().apply {
            moveTo(stem.x, stem.y)
            quadraticTo(center.x - h * 0.85f, center.y - h * 0.85f, tip.x, tip.y)
            quadraticTo(center.x + h * 0.85f, center.y + h * 0.85f, stem.x, stem.y)
            close()
        }
    drawPath(blade, color)
    drawLine(
        hole,
        Offset(stem.x + h * 0.2f, stem.y - h * 0.2f),
        Offset(tip.x - h * 0.25f, tip.y + h * 0.25f),
        size * 0.07f,
        StrokeCap.Round,
    )
    drawLine(color, stem, Offset(stem.x - h * 0.22f, stem.y + h * 0.22f), size * 0.1f, StrokeCap.Round)
}

/** Clé : anneau percé, tige, deux dents. */
private fun DrawScope.key(
    center: Offset,
    size: Float,
    color: Color,
    hole: Color,
) {
    val h = size / 2
    val ring = Offset(center.x - h * 0.5f, center.y)
    drawCircle(color, h * 0.45f, ring)
    drawCircle(hole, h * 0.2f, ring)
    val w = size * 0.15f
    drawLine(color, Offset(ring.x + h * 0.4f, center.y), Offset(center.x + h * 0.95f, center.y), w, StrokeCap.Round)
    drawLine(color, Offset(center.x + h * 0.55f, center.y), Offset(center.x + h * 0.55f, center.y + h * 0.4f), w, StrokeCap.Round)
    drawLine(color, Offset(center.x + h * 0.85f, center.y), Offset(center.x + h * 0.85f, center.y + h * 0.3f), w, StrokeCap.Round)
}

private const val SUN_RAYS = 8
private const val COWRIE_TEETH = 6
