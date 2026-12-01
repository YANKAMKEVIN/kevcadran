package dev.kevin.kevcadran.scene

import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Ray
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Pt(
    val x: Float,
    val y: Float,
)

/**
 * Géométrie du coffre pour une surface de [width] x [height] pixels, toujours au même endroit :
 * la porte au centre, le cadran rond dessus (moyeu, puis les disques du centre vers l'extérieur),
 * les plaques des rayons sur le pourtour. Les angles sont en degrés, 0 en haut, dans le sens des
 * aiguilles d'une montre.
 */
class DialGeometry(
    val width: Float,
    val height: Float,
    private val level: Level,
) {
    val side: Float = min(width, height)
    val cx: Float = width / 2
    val cy: Float = height / 2

    /** Rayon extérieur du cadran. */
    val radius: Float = side * DIAL_SHARE

    /** Rayon du moyeu central (la serrure). */
    val hub: Float = radius * HUB_SHARE

    /** Épaisseur d'un disque. */
    val band: Float = (radius - hub) / level.rings.size

    val sectorDegrees: Float = FULL_TURN / level.sectors

    /** Côté de la porte du coffre (carré arrondi). */
    val door: Float = side * DOOR_SHARE

    fun inner(ring: Int): Float = hub + ring * band

    fun outer(ring: Int): Float = hub + (ring + 1) * band

    fun mid(ring: Int): Float = hub + (ring + HALF) * band

    /** Point à la distance [r] du centre, dans la direction [degrees]. */
    fun point(
        r: Float,
        degrees: Float,
    ): Pt {
        val rad = degrees * PI.toFloat() / HALF_TURN
        return Pt(cx + r * sin(rad), cy - r * cos(rad))
    }

    /** Direction du point ([x], [y]) vue du centre, dans [0, 360). */
    fun angleAt(
        x: Float,
        y: Float,
    ): Float {
        val a = atan2(x - cx, cy - y) * HALF_TURN / PI.toFloat()
        return if (a < 0) a + FULL_TURN else a
    }

    /** Disque sous le point ([x], [y]), ou `null` (moyeu, hors du cadran). Un peu de marge au bord extérieur. */
    fun ringAt(
        x: Float,
        y: Float,
    ): Int? {
        val d = sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy))
        if (d < hub * HUB_GRACE || d > radius + band * EDGE_GRACE) return null
        return floor((d - hub) / band).toInt().coerceIn(0, level.rings.lastIndex)
    }

    /** Centre du symbole du secteur [sector] du disque [ring] tourné de [rotation] crans (fractionnaire en mouvement). */
    fun symbol(
        ring: Int,
        sector: Int,
        rotation: Float,
    ): Pt = point(mid(ring), (sector + rotation) * sectorDegrees)

    /** Taille d'un symbole sur le disque [ring] : il tient dans l'épaisseur du disque et dans son secteur. */
    fun symbolSize(ring: Int): Float = min(band * SYMBOL_SHARE, (2 * PI.toFloat() * mid(ring) / level.sectors) * SYMBOL_SHARE)

    fun rayDegrees(ray: Ray): Float = ray.position * sectorDegrees

    /** Centre de la plaque d'un rayon, sur la porte, juste au-delà du cadran. */
    fun plate(ray: Ray): Pt = point(radius + band * PLATE_GAP + plateSize / 2, rayDegrees(ray))

    val plateSize: Float = min(band * PLATE_SHARE, side * MAX_PLATE)

    /**
     * Angle (en degrés) de la voie du lien numéro [index] : les liens passent entre deux secteurs, le plus
     * loin possible des rayons, chacun sur sa propre voie.
     */
    fun laneDegrees(index: Int): Float = lanes[index % lanes.size] * sectorDegrees

    private val lanes: List<Float> =
        (0 until level.sectors)
            .map { it + HALF }
            .sortedByDescending { lane -> level.rays.minOf { ray -> circular(lane, ray.position.toFloat()) } }

    private fun circular(
        a: Float,
        b: Float,
    ): Float {
        val d = kotlin.math.abs(a - b) % level.sectors
        return min(d, level.sectors - d)
    }

    companion object {
        const val FULL_TURN = 360f
        const val HALF_TURN = 180f
        private const val HALF = 0.5f
        private const val DIAL_SHARE = 0.38f
        private const val HUB_SHARE = 0.2f
        private const val DOOR_SHARE = 0.96f
        private const val HUB_GRACE = 0.7f
        private const val EDGE_GRACE = 0.8f
        private const val SYMBOL_SHARE = 0.74f
        private const val PLATE_GAP = 0.2f
        private const val PLATE_SHARE = 0.9f
        private const val MAX_PLATE = 0.1f
    }
}

/**
 * Suit un doigt qui fait tourner un disque : l'angle parcouru s'additionne (on peut faire plus d'un
 * tour), le nombre de crans est l'arrondi, et l'aperçu colle au cran le plus proche en suivant un peu le
 * doigt, pour qu'on sente les crans avant de lâcher.
 */
class DragTracker(
    private val geometry: DialGeometry,
) {
    var ring: Int? = null
        private set
    private var last = 0f
    private var degrees = 0f

    /** Commence un geste en ([x], [y]) ; renvoie le disque saisi, ou `null`. */
    fun start(
        x: Float,
        y: Float,
    ): Int? {
        ring = geometry.ringAt(x, y)
        last = geometry.angleAt(x, y)
        degrees = 0f
        return ring
    }

    fun move(
        x: Float,
        y: Float,
    ) {
        if (ring == null) return
        val a = geometry.angleAt(x, y)
        var d = a - last
        if (d > DialGeometry.HALF_TURN) d -= DialGeometry.FULL_TURN
        if (d < -DialGeometry.HALF_TURN) d += DialGeometry.FULL_TURN
        degrees += d
        last = a
    }

    /** Crans entiers parcourus (signé). */
    val notches: Int get() = kotlin.math.round(degrees / geometry.sectorDegrees).toInt()

    /** Avance montrée pendant le geste, en crans : collée au cran, avec un peu de jeu vers le doigt. */
    val shown: Float get() {
        val n = degrees / geometry.sectorDegrees
        val k = kotlin.math.round(n)
        return k + (n - k) * FOLLOW
    }

    fun cancel() {
        ring = null
        degrees = 0f
    }

    private companion object {
        const val FOLLOW = 0.3f
    }
}
