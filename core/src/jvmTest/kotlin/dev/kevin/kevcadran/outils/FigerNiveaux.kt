package dev.kevin.kevcadran.outils

import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.campaign.FrozenLevels
import dev.kevin.kevcadran.domain.campaign.LevelCodec
import dev.kevin.kevcadran.domain.generator.LevelGenerator
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Solver
import kotlin.test.Test

/**
 * Outil de conception : tire les coffres 5 à 60 de la route avec `Campaign.params` et `Campaign.seed`
 * (en essayant les graines suivantes si le coffre ne montre pas la nouveauté de son atelier), puis
 * imprime leur écriture figée à recopier dans `FrozenLevels`. À lancer avec `KEV_FIGER=1`.
 */
class FigerNiveaux {
    @Test
    fun `fige les coffres de la route`() {
        if (System.getenv("KEV_FIGER") == null) return
        val handmade = FrozenLevels.ALL.take(HANDMADE)
        handmade.forEachIndexed { i, text ->
            val level = checkNotNull(LevelCodec.decode(text))
            println("niveau ${i + 1} : idéal ${Solver(level).distance(level.start)} (écrit ${level.ideal})")
        }
        val lines = ArrayList<String>()
        for (number in HANDMADE + 1..Campaign.LEVELS) {
            val params = Campaign.params(number)
            val level =
                (0 until SEED_TRIES)
                    .map { LevelGenerator.generate(params, Campaign.seed(number) + it * SEED_SHIFT) }
                    .first { it.ideal == params.ideal && fits(number, it) }
            check(Rules.validate(level) == null)
            lines += "            \"${LevelCodec.encode(level)}\","
            println("niveau $number : ${level.rings.size} disques, idéal ${level.ideal}, permis ${level.maxMoves}")
        }
        println(lines.joinToString("\n"))
    }

    /** Le coffre montre ce que son atelier apprend : lien croisé, disque grippé, deux rayons. */
    private fun fits(
        number: Int,
        level: Level,
    ): Boolean {
        val stage = Campaign.stage(number)
        val reverse = level.links.any { it.reverse }
        val stuck = level.rings.any { !it.handle }
        return (stage < 1 || reverse) && (stage < 2 || stuck) && (stage < 3 || level.rays.size == 2)
    }

    private companion object {
        const val HANDMADE = 4
        const val SEED_TRIES = 40
        const val SEED_SHIFT = 7_919L
    }
}
