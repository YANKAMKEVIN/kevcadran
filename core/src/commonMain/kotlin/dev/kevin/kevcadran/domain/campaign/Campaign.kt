package dev.kevin.kevcadran.domain.campaign

import dev.kevin.kevcadran.domain.generator.GenParams
import dev.kevin.kevcadran.domain.generator.LevelGenerator
import dev.kevin.kevcadran.domain.model.Level

/** Une nouveauté de la route, annoncée à l'avance puis débloquée à son niveau. */
enum class Feature(
    val level: Int,
) {
    /** Liens croisés : le disque entraîné tourne dans l'autre sens. */
    REVERSE(11),

    /** Disques grippés : sans poignée, ils ne bougent que par un lien. */
    STUCK(21),

    /** Deux rayons à aligner en même temps. */
    TWO_RAYS(31),
}

/** Ce que le premier passage d'un niveau apprend au joueur (une règle à la fois, par l'action). */
enum class Lesson { TURN, NOTCHES, LINK, UNDO }

/**
 * La route : 60 coffres en 6 ateliers de 10. Les quatre premiers sont faits main (ils apprennent les
 * règles), les autres sont sortis du générateur puis figés dans [FrozenLevels] (tous revérifiés par le
 * solveur dans les tests). Après le niveau 60, la route continue sans fin avec des coffres générés à la
 * volée (hors du fil principal) : pas de mur.
 */
object Campaign {
    const val LEVELS = 60
    const val STAGE = 10
    const val STAGES = LEVELS / STAGE

    fun level(number: Int): Level {
        require(number >= 1) { "Les niveaux commencent à 1" }
        FrozenLevels.ALL.getOrNull(number - 1)?.let { return checkNotNull(LevelCodec.decode(it)) { "Niveau $number abîmé" } }
        return LevelGenerator.generate(params(number), seed(number))
    }

    /** Vrai si le niveau doit être généré (au-delà de la route) : à faire hors du fil principal. */
    fun isGenerated(number: Int): Boolean = number > FrozenLevels.ALL.size

    fun lesson(number: Int): Lesson? = Lesson.entries.getOrNull(number - 1)

    /** Atelier (0..5) du niveau ; au-delà de la route, le dernier. */
    fun stage(number: Int): Int = ((number - 1) / STAGE).coerceIn(0, STAGES - 1)

    /** Niveaux corsés : le 5e et le 10e de chaque atelier. */
    fun isHard(number: Int): Boolean = number > STAGE / 2 && number % (STAGE / 2) == 0

    /** Nouveauté qui apparaît exactement à ce niveau. */
    fun unlockedAt(number: Int): Feature? = Feature.entries.firstOrNull { it.level == number }

    /** Niveaux qu'il reste à gagner avant le prochain coffre-trésor, une fois [won] niveaux gagnés (1..10). */
    fun toNextChest(won: Int): Int = STAGE - won % STAGE

    /** Coffres-trésors ouverts après [won] niveaux gagnés. */
    fun chests(won: Int): Int = (won / STAGE).coerceAtMost(STAGES)

    fun seed(number: Int): Long = BASE_SEED + number * SEED_STEP

    /**
     * Paramètres du générateur : les coffres grossissent d'atelier en atelier, le nombre de coups idéal
     * monte au fil des dix niveaux, et les niveaux corsés laissent moins de marge.
     */
    fun params(number: Int): GenParams {
        val stage = stage(number)
        val step = if (number > LEVELS) STAGE - 1 else (number - 1) % STAGE
        val hard = isHard(number) || number > LEVELS
        val base = STAGE_PARAMS[stage]
        val rings = (base.rings + if (step >= RING_STEP || hard) 1 else 0).coerceAtMost(Level.MAX_RINGS)
        val handles = rings - base.stuck
        val ideal = (base.ideal + (if (step >= IDEAL_STEP) 1 else 0) + (if (hard) 1 else 0)).coerceAtMost(handles)
        return base.copy(
            rings = rings,
            links = base.links + step / LINK_STEP,
            ideal = ideal,
            slack = if (hard) (base.slack - 1).coerceAtLeast(MIN_HARD_SLACK) else base.slack,
        )
    }

    private const val BASE_SEED = 17_000L
    private const val SEED_STEP = 101L
    private const val RING_STEP = 6
    private const val IDEAL_STEP = 4
    private const val LINK_STEP = 4
    private const val MIN_HARD_SLACK = 0

    private val STAGE_PARAMS =
        listOf(
            GenParams(rings = 2, sectors = 6, symbols = 4, rays = 1, links = 1, ideal = 1, slack = 3),
            GenParams(rings = 3, sectors = 6, symbols = 4, rays = 1, links = 2, reverse = 0.5, ideal = 2, slack = 2),
            GenParams(rings = 4, sectors = 6, symbols = 5, rays = 1, links = 3, reverse = 0.4, stuck = 1, ideal = 2, slack = 2),
            GenParams(rings = 4, sectors = 8, symbols = 5, rays = 2, links = 3, reverse = 0.4, stuck = 1, ideal = 2, slack = 1),
            GenParams(rings = 4, sectors = 8, symbols = 6, rays = 2, links = 3, reverse = 0.4, stuck = 1, ideal = 3, slack = 1),
            GenParams(rings = 4, sectors = 8, symbols = 6, rays = 2, links = 4, reverse = 0.5, stuck = 1, ideal = 3, slack = 1),
        )
}
