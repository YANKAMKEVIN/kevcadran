package dev.kevin.kevcadran.domain.campaign

import dev.kevin.kevcadran.domain.generator.GenParams
import dev.kevin.kevcadran.domain.generator.LevelGenerator
import dev.kevin.kevcadran.domain.model.Level

/** Le coffre du jour : un par jour, le même pour tout le monde (la graine est le jour). Généré hors du fil principal. */
object Daily {
    private val PARAMS =
        GenParams(rings = 4, sectors = 8, symbols = 5, rays = 2, links = 3, reverse = 0.4, stuck = 1, ideal = 3, slack = 1)

    fun level(day: Long): Level = LevelGenerator.generate(PARAMS, DAY_SEED + day)

    /** Série après une victoire le jour [day], sachant la dernière victoire [lastDay] et la série [streak]. */
    fun nextStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int =
        when (day) {
            lastDay -> streak
            lastDay + 1 -> streak + 1
            else -> 1
        }

    /** Série encore vivante le jour [day] (elle tombe si un jour entier a été sauté). */
    fun liveStreak(
        day: Long,
        lastDay: Long,
        streak: Int,
    ): Int = if (day - lastDay <= 1) streak else 0

    private const val DAY_SEED = 900_000L
}
