package dev.kevin.kevcadran.scene

import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.model.Turn
import kotlin.math.PI
import kotlin.math.sin

/** Durées des animations, en millisecondes. Tout à zéro en mode rapide (parcours automatisés). */
data class Timing(
    val turnMs: Long = 260,
    val driveDelayMs: Long = 70,
    val bumpMs: Long = 320,
    val openDelayMs: Long = 140,
    val openMs: Long = 680,
    /** Grille résolue laissée à l'écran, animations finies, avant la fenêtre de victoire. */
    val solvedHoldMs: Long = 900,
) {
    companion object {
        val INSTANT = Timing(0, 0, 0, 0, 0, 0)
    }
}

enum class CueKind { TURN, DRIVE, ALIGN, OPEN }

/** Un son à jouer à l'instant [at] ; pour ALIGN, [step] est le disque qui s'aligne (chaque disque a sa note). */
data class Cue(
    val at: Long,
    val kind: CueKind,
    val step: Int = 0,
)

/**
 * La scène animée du coffre, en Kotlin pur : chaque disque glisse d'un cran à l'autre avec un léger
 * dépassement (le cran « claque »), les disques entraînés suivent un instant après, puis les pênes se
 * retirent quand le coffre s'ouvre. L'écran la lit à chaque image ; au repos il ne redessine rien.
 */
class DialScene(
    level: Level,
    private val timing: Timing = Timing(),
) {
    private val count = level.rings.size
    private val from = FloatArray(count)
    private val to = FloatArray(count)
    private val startAt = LongArray(count) { PAST }
    private val bumpAt = LongArray(count) { NEVER }
    private var openAt = NEVER

    /** Instant où toutes les animations lancées seront finies. */
    var settleAt: Long = PAST
        private set

    /** Remet la scène dans l'état [state], sans animation (reprise, annulation, nouveau coffre). */
    fun reset(state: GameState) {
        state.rotations.forEachIndexed { i, r ->
            from[i] = r.toFloat()
            to[i] = r.toFloat()
        }
        startAt.fill(PAST)
        bumpAt.fill(NEVER)
        openAt = if (state.status == Status.WON) PAST else NEVER
        settleAt = PAST
    }

    /**
     * Programme les animations d'un coup joué à l'instant [now]. [released] est l'avance (en crans) que le
     * doigt avait déjà donnée au disque en le lâchant : l'animation repart de là, sans saut en arrière.
     * Renvoie les sons à jouer, dans l'ordre.
     */
    fun apply(
        turn: Turn,
        won: Boolean,
        now: Long,
        released: Float = 0f,
    ): List<Cue> {
        val cues = ArrayList<Cue>()
        animate(turn.ring, turn.steps, now, released)
        cues += Cue(now, CueKind.TURN)
        val driveAt = now + timing.driveDelayMs
        turn.driven.forEach { animate(it.ring, it.steps, driveAt, if (turn.steps == 0) 0f else released * it.steps / turn.steps) }
        if (turn.driven.isNotEmpty()) cues += Cue(driveAt, CueKind.DRIVE)
        turn.aligned.forEach { ring -> cues += Cue(startAt[ring] + timing.turnMs, CueKind.ALIGN, ring) }
        if (won) {
            openAt = settleAt + timing.openDelayMs
            settle(openAt + timing.openMs)
            cues += Cue(openAt, CueKind.OPEN)
        }
        return cues.sortedBy { it.at }
    }

    private fun animate(
        ring: Int,
        steps: Int,
        at: Long,
        released: Float,
    ) {
        from[ring] = angle(ring, at) + released
        to[ring] += steps.toFloat()
        startAt[ring] = at
        settle(at + timing.turnMs)
    }

    /** Le disque [ring], grippé ou bloqué, tremble à l'instant [now]. */
    fun bump(
        ring: Int,
        now: Long,
    ) {
        bumpAt[ring] = now
        settle(now + timing.bumpMs)
    }

    private fun settle(at: Long) {
        if (at > settleAt) settleAt = at
    }

    fun animating(now: Long): Boolean = now < settleAt

    /** Rotation affichée du disque [ring] à l'instant [now], en crans (fractionnaire pendant un mouvement). */
    fun angle(
        ring: Int,
        now: Long,
    ): Float {
        val base =
            when {
                now < startAt[ring] -> from[ring]
                timing.turnMs <= 0 || now >= startAt[ring] + timing.turnMs -> to[ring]
                else -> from[ring] + (to[ring] - from[ring]) * snap(ratio(now, startAt[ring], timing.turnMs))
            }
        return base + wobble(ring, now)
    }

    /** Vrai quand le disque [ring] est posé sur son cran (pour allumer un disque aligné au bon moment). */
    fun settled(
        ring: Int,
        now: Long,
    ): Boolean = now >= startAt[ring] + timing.turnMs

    /** Avancement de l'ouverture du coffre (0 : fermé, 1 : pênes retirés). */
    fun opening(now: Long): Float =
        when {
            openAt == NEVER || now < openAt -> 0f
            else -> ratio(now, openAt, timing.openMs)
        }

    private fun wobble(
        ring: Int,
        now: Long,
    ): Float {
        val at = bumpAt[ring]
        if (at == NEVER || now < at || now >= at + timing.bumpMs) return 0f
        val t = ratio(now, at, timing.bumpMs)
        return sin(t * PI.toFloat() * SHAKES) * SHAKE * (1f - t)
    }

    private fun ratio(
        now: Long,
        start: Long,
        duration: Long,
    ): Float = if (duration <= 0) 1f else ((now - start).toFloat() / duration).coerceIn(0f, 1f)

    companion object {
        private const val NEVER = Long.MAX_VALUE
        private const val PAST = Long.MIN_VALUE / 4
        private const val SHAKES = 4f
        private const val SHAKE = 0.12f
        private const val OVERSHOOT = 1.2f

        /** Courbe d'un cran qui claque : on dépasse un peu la cible puis on s'y pose. */
        fun snap(t: Float): Float {
            val u = t - 1f
            return 1f + (OVERSHOOT + 1f) * u * u * u + OVERSHOOT * u * u
        }
    }
}
