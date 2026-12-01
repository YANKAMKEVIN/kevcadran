package dev.kevin.kevcadran.domain

import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.campaign.Daily
import dev.kevin.kevcadran.domain.campaign.Feature
import dev.kevin.kevcadran.domain.campaign.FrozenLevels
import dev.kevin.kevcadran.domain.campaign.Lesson
import dev.kevin.kevcadran.domain.campaign.LevelCodec
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.domain.solver.Verdict
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CampaignTest {
    private val levels: List<Level> = (1..Campaign.LEVELS).map(Campaign::level)

    @Test
    fun `les 60 coffres de la route sont figes - valides - et ouvrables au nombre de coups ideal`() {
        assertEquals(Campaign.LEVELS, FrozenLevels.ALL.size)
        levels.forEachIndexed { i, level ->
            val n = i + 1
            assertNull(Rules.validate(level), "niveau $n : ${Rules.validate(level)}")
            val solver = Solver(level)
            assertEquals(level.ideal, solver.distance(level.start), "niveau $n : idéal")
            val start = Rules.initial(level)
            assertEquals(Status.PLAYING, start.status, "niveau $n déjà ouvert")
            assertEquals(Verdict.WINNABLE, solver.verdict(start), "niveau $n")
            val moves = solver.solve(start).moves
            var state = start
            moves.forEach { state = (Rules.turn(state, it.ring, it.steps) as dev.kevin.kevcadran.domain.model.MoveResult.Moved).state }
            assertEquals(Status.WON, state.status, "niveau $n : la solution du solveur ouvre le coffre")
            assertEquals(level.ideal, state.moves, "niveau $n")
        }
    }

    @Test
    fun `l'ecriture figee se relit a l'identique et refuse un texte abime`() {
        levels.forEach { assertEquals(it, LevelCodec.decode(LevelCodec.encode(it))) }
        assertNull(LevelCodec.decode("6/SLC"))
        assertNull(LevelCodec.decode("6/SXCFLC/0S/-/5/1/3"))
        assertNull(LevelCodec.decode("six/SLCFLC/0S/-/5/1/3"))
    }

    @Test
    fun `les quatre premiers niveaux apprennent une regle a la fois et le premier se gagne en un geste`() {
        assertEquals(listOf(Lesson.TURN, Lesson.NOTCHES, Lesson.LINK, Lesson.UNDO), (1..4).map { Campaign.lesson(it) })
        assertNull(Campaign.lesson(5))
        val first = levels[0]
        assertEquals(1, first.rings.size)
        assertEquals(1, first.ideal)
        assertEquals(
            1,
            kotlin.math.abs(
                Solver(first)
                    .solve(Rules.initial(first))
                    .moves
                    .single()
                    .steps,
            ),
        )
        assertTrue(levels[1].links.isEmpty())
        assertEquals(1, levels[2].links.size)
        assertEquals(1, levels[2].ideal)
    }

    @Test
    fun `chaque nouveaute apparait a son niveau et reste ensuite`() {
        val reverse = levels.indexOfFirst { l -> l.links.any { it.reverse } } + 1
        val stuck = levels.indexOfFirst { l -> l.rings.any { !it.handle } } + 1
        val rays = levels.indexOfFirst { it.rays.size == 2 } + 1
        assertEquals(Feature.REVERSE.level, reverse)
        assertEquals(Feature.STUCK.level, stuck)
        assertEquals(Feature.TWO_RAYS.level, rays)
        assertEquals(Feature.STUCK, Campaign.unlockedAt(21))
        assertNull(Campaign.unlockedAt(22))
    }

    @Test
    fun `la difficulte monte d'atelier en atelier`() {
        val perStage = levels.chunked(Campaign.STAGE).map { stage -> stage.sumOf { it.ideal * it.rings.size * it.sectors } }
        perStage.zipWithNext().forEach { (a, b) -> assertTrue(b >= a, "$perStage") }
        val slack = levels.chunked(Campaign.STAGE).map { stage -> stage.sumOf { it.maxMoves - it.ideal } }
        assertTrue(slack.first() > slack.last(), "$slack")
        assertTrue(levels.all { it.rings.size <= Level.MAX_RINGS })
    }

    @Test
    fun `ateliers - niveaux corses et coffres-tresors`() {
        assertEquals(0, Campaign.stage(1))
        assertEquals(5, Campaign.stage(60))
        assertEquals(5, Campaign.stage(400))
        assertTrue(Campaign.isHard(10))
        assertTrue(Campaign.isHard(15))
        assertFalse(Campaign.isHard(5))
        assertFalse(Campaign.isHard(11))
        assertEquals(10, Campaign.toNextChest(0))
        assertEquals(1, Campaign.toNextChest(9))
        assertEquals(10, Campaign.toNextChest(10))
        assertEquals(2, Campaign.chests(25))
        assertEquals(Campaign.STAGES, Campaign.chests(500))
        assertFalse(Campaign.isGenerated(60))
        assertTrue(Campaign.isGenerated(61))
    }

    @Test
    fun `au-dela de la route les coffres se generent sans fin et restent ouvrables`() {
        for (n in listOf(61, 75, 120)) {
            val level = Campaign.level(n)
            assertNull(Rules.validate(level))
            assertEquals(level.ideal, Solver(level).distance(level.start))
            assertEquals(level, Campaign.level(n))
        }
    }

    @Test
    fun `le coffre du jour est le meme pour tous et change chaque jour`() {
        val today = Daily.level(20_000)
        assertEquals(today, Daily.level(20_000))
        assertTrue(today != Daily.level(20_001))
        assertNull(Rules.validate(today))
        assertEquals(today.ideal, Solver(today).distance(today.start))
        assertEquals(2, today.rays.size)
    }

    @Test
    fun `la serie du jour avance - tient - ou retombe`() {
        assertEquals(1, Daily.nextStreak(10, -1, 0))
        assertEquals(4, Daily.nextStreak(10, 9, 3))
        assertEquals(3, Daily.nextStreak(10, 10, 3))
        assertEquals(1, Daily.nextStreak(10, 7, 3))
        assertEquals(3, Daily.liveStreak(10, 9, 3))
        assertEquals(0, Daily.liveStreak(10, 8, 3))
    }
}
