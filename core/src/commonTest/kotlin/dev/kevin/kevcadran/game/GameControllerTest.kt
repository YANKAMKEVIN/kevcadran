package dev.kevin.kevcadran.game

import dev.kevin.kevcadran.FakeProgressRepository
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.campaign.Daily
import dev.kevin.kevcadran.domain.campaign.Feature
import dev.kevin.kevcadran.domain.campaign.Lesson
import dev.kevin.kevcadran.domain.model.Blocker
import dev.kevin.kevcadran.domain.model.DailyProgress
import dev.kevin.kevcadran.domain.model.LossReason
import dev.kevin.kevcadran.domain.model.Progress
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.session.Hint
import dev.kevin.kevcadran.domain.session.HintReason
import dev.kevin.kevcadran.domain.session.SavedRun
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcadran.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevcadran.domain.usecase.RecordWinUseCase
import dev.kevin.kevcadran.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevcadran.domain.usecase.SaveRunUseCase
import dev.kevin.kevcadran.scene.Timing
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Enregistre les sons demandés, dans l'ordre. */
private class RecordingFeedback : BoardFeedback {
    val log = ArrayList<String>()

    override fun turn() = log.add("turn").let { }

    override fun notch() = log.add("notch").let { }

    override fun drive() = log.add("drive").let { }

    override fun align(ring: Int) = log.add("align$ring").let { }

    override fun open() = log.add("open").let { }

    override fun blocked() = log.add("blocked").let { }

    override fun undo() = log.add("undo").let { }

    override fun hint() = log.add("hint").let { }

    override fun win() = log.add("win").let { }

    override fun lose() = log.add("lose").let { }
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameControllerTest {
    private val feedback = RecordingFeedback()

    private fun TestScope.controller(
        mode: GameMode,
        repo: FakeProgressRepository = FakeProgressRepository(),
        timing: Timing = Timing.INSTANT,
    ): GameController {
        val deps =
            GameDeps(
                ObserveProgressUseCase(repo),
                SaveRunUseCase(repo),
                SaveDailyRunUseCase(repo),
                RecordWinUseCase(repo),
                RecordDailyWinUseCase(repo),
                feedback,
                timing,
                clock = { currentTime },
                solver = StandardTestDispatcher(testScheduler),
            )
        return GameController(mode, deps, backgroundScope).also { settle() }
    }

    /** Laisse passer assez de temps pour la préparation du coffre et toutes les animations. */
    private fun TestScope.settle() {
        advanceTimeBy(60_000)
        runCurrent()
    }

    private fun TestScope.turn(
        c: GameController,
        vararg moves: Pair<Int, Int>,
    ) {
        moves.forEach { (ring, steps) -> c.onEvent(GameEvent.Turned(ring, steps)) }
        settle()
    }

    private fun at(level: Int) = FakeProgressRepository(Progress(level = level, stars = List(level - 1) { 3 }))

    @Test
    fun `le premier coffre montre le disque a tourner et s'ouvre en un geste`() =
        runTest {
            val repo = FakeProgressRepository()
            val c = controller(GameMode.Route(1), repo)
            assertNotNull(c.state.value.scene)
            assertEquals(Lesson.TURN, c.state.value.lesson)
            assertEquals(Pointer(0, 1), c.state.value.pointAt)
            assertEquals(Feature.REVERSE, c.state.value.upcoming)
            turn(c, 0 to 1)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(3, won.stars)
            assertEquals(1, won.moves)
            assertEquals(1, won.ideal)
            assertEquals(9, won.toChest)
            assertEquals(-1, won.chest)
            assertEquals(2, repo.progress.value.level)
            assertNull(repo.progress.value.run)
            assertEquals(listOf("turn", "align0", "open", "win"), feedback.log)
        }

    @Test
    fun `rien ne bouge tant que le coffre se prepare`() =
        runTest {
            val deps =
                GameDeps(
                    ObserveProgressUseCase(FakeProgressRepository()),
                    SaveRunUseCase(FakeProgressRepository()),
                    SaveDailyRunUseCase(FakeProgressRepository()),
                    RecordWinUseCase(FakeProgressRepository()),
                    RecordDailyWinUseCase(FakeProgressRepository()),
                    feedback,
                    Timing.INSTANT,
                    clock = { currentTime },
                    solver = StandardTestDispatcher(testScheduler),
                )
            val c = GameController(GameMode.Route(1), deps, backgroundScope)
            assertNull(c.state.value.game)
            c.onEvent(GameEvent.Turned(0, 1))
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            settle()
            assertEquals(
                Status.PLAYING,
                c.state.value.game
                    ?.status,
            )
        }

    @Test
    fun `un disque grippe le dit et rien ne change`() =
        runTest {
            val number = (21..30).first { n -> Campaign.level(n).rings.any { !it.handle } }
            val stuck = Campaign.level(number).rings.indexOfFirst { !it.handle }
            val c = controller(GameMode.Route(number), at(number))
            turn(c, stuck to 1)
            assertEquals(BlockedTap(stuck, Blocker.NO_HANDLE, 1), c.state.value.blocked)
            turn(c, stuck to 1)
            assertEquals(
                2,
                c.state.value.blocked
                    ?.stamp,
            )
            assertEquals(listOf("blocked", "blocked"), feedback.log)
            assertFalse(c.state.value.canUndo)
        }

    @Test
    fun `le doigt qui passe un cran fait son petit bruit`() =
        runTest {
            val c = controller(GameMode.Route(2))
            c.onEvent(GameEvent.Notched)
            assertEquals(listOf("notch"), feedback.log)
        }

    @Test
    fun `chaque coup est sauvegarde et la partie reprend`() =
        runTest {
            val repo = at(2)
            val c = controller(GameMode.Route(2), repo)
            turn(c, 0 to 1, 0 to 1)
            assertEquals(SavedRun(listOf(SavedRun.encode(0, 2))), repo.progress.value.run)
            assertEquals(
                1,
                c.state.value.game
                    ?.moves,
            )
            val again = controller(GameMode.Route(2), repo)
            assertEquals(
                listOf(0, 1),
                again.state.value.game
                    ?.rotations,
            )
            assertTrue(again.state.value.canUndo)
            assertEquals(
                0f,
                again.state.value.scene
                    ?.angle(0, currentTime),
            )
        }

    @Test
    fun `la partie en cours d'un autre niveau n'est pas reprise`() =
        runTest {
            val repo = FakeProgressRepository(Progress(level = 3, stars = listOf(3, 3), run = SavedRun(listOf(SavedRun.encode(0, 1)))))
            val c = controller(GameMode.Route(2), repo)
            assertEquals(
                0,
                c.state.value.game
                    ?.moves,
            )
        }

    @Test
    fun `un echec s'affiche puis s'annule gratuitement`() =
        runTest {
            val repo = at(4)
            val c = controller(GameMode.Route(4), repo)
            turn(c, 0 to 1, 1 to 1, 0 to 1)
            assertEquals(Overlay.Lost(LossReason.OUT_OF_MOVES, 3), c.state.value.overlay)
            assertEquals("lose", feedback.log.last())
            // Les gestes sous la fenêtre sont ignorés.
            turn(c, 2 to 1)
            assertEquals(
                Status.LOST,
                c.state.value.game
                    ?.status,
            )
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(
                Status.PLAYING,
                c.state.value.game
                    ?.status,
            )
            assertEquals(SavedRun(listOf(SavedRun.encode(0, 1), SavedRun.encode(1, 1)), undos = 1), repo.progress.value.run)
        }

    @Test
    fun `une partie perdue sauvegardee se rouvre sur l'echec`() =
        runTest {
            val lost = listOf(SavedRun.encode(0, 1), SavedRun.encode(1, 1), SavedRun.encode(0, 1))
            val repo = FakeProgressRepository(Progress(level = 4, stars = listOf(3, 3, 3), run = SavedRun(lost)))
            val c = controller(GameMode.Route(4), repo)
            assertIs<Overlay.Lost>(c.state.value.overlay)
            c.onEvent(GameEvent.RestartClicked)
            settle()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertNull(repo.progress.value.run)
            assertEquals(
                0,
                c.state.value.game
                    ?.moves,
            )
        }

    @Test
    fun `une impasse est signalee des qu'elle se cree et l'indice dit d'annuler`() =
        runTest {
            val c = controller(GameMode.Route(4), at(4))
            assertFalse(c.state.value.deadEnd)
            turn(c, 0 to 2, 1 to 2)
            assertEquals(
                Status.PLAYING,
                c.state.value.game
                    ?.status,
            )
            assertTrue(c.state.value.deadEnd)
            c.onEvent(GameEvent.HintClicked)
            assertEquals(Hint.Undo, c.state.value.hint)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertFalse(c.state.value.deadEnd)
            assertNull(c.state.value.hint)
        }

    @Test
    fun `l'indice explique un disque - se compte - et s'efface au coup suivant`() =
        runTest {
            val repo = at(4)
            val c = controller(GameMode.Route(4), repo)
            c.onEvent(GameEvent.HintClicked)
            assertEquals(Hint.Play(2, 1, HintReason.ALIGNS_SEVERAL, listOf(1)), c.state.value.hint)
            c.onEvent(GameEvent.HintDismissed)
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.HintClicked)
            turn(c, 2 to 1)
            assertNull(c.state.value.hint)
            assertEquals(
                2,
                repo.progress.value.run
                    ?.hints,
            )
            turn(c, 0 to -1)
            assertEquals(2, assertIs<Overlay.Won>(c.state.value.overlay).stars)
            assertEquals(listOf(3, 3, 3, 2), repo.progress.value.stars)
        }

    @Test
    fun `la pause s'ouvre et se referme sans toucher au coffre`() =
        runTest {
            val c = controller(GameMode.Route(2))
            c.onEvent(GameEvent.PauseClicked)
            assertEquals(Overlay.Pause, c.state.value.overlay)
            turn(c, 0 to 1)
            assertEquals(
                0,
                c.state.value.game
                    ?.moves,
            )
            c.onEvent(GameEvent.HintClicked)
            assertNull(c.state.value.hint)
            c.onEvent(GameEvent.Notched)
            assertTrue(feedback.log.isEmpty())
            c.onEvent(GameEvent.ResumeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
            c.onEvent(GameEvent.ResumeClicked)
            c.onEvent(GameEvent.NextClicked)
            c.onEvent(GameEvent.HomeClicked)
            assertEquals(Overlay.None, c.state.value.overlay)
        }

    @Test
    fun `le dixieme niveau ouvre le coffre-tresor et annonce la nouveaute`() =
        runTest {
            val repo = at(10)
            val c = controller(GameMode.Route(10), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.pointAt)
            win(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(0, won.chest)
            assertEquals(0, won.toChest)
            assertEquals(Feature.REVERSE, won.unlocks)
            assertEquals(11, repo.progress.value.level)
        }

    private fun TestScope.win(c: GameController) {
        val game = checkNotNull(c.state.value.game)
        turn(
            c,
            *Solver(game.level)
                .solve(game)
                .moves
                .map { it.ring to it.steps }
                .toTypedArray(),
        )
    }

    @Test
    fun `apres la route il n'y a plus de coffre-tresor ni de nouveaute`() =
        runTest {
            val repo = at(70)
            val c = controller(GameMode.Route(70), repo)
            assertNull(c.state.value.upcoming)
            win(c)
            val won = assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals(-1, won.chest)
            assertEquals(0, won.toChest)
        }

    @Test
    fun `le coffre du jour garde sa partie et fait avancer la serie`() =
        runTest {
            val day = 20_800L
            val repo = FakeProgressRepository(Progress(daily = DailyProgress(lastWin = day - 1, streak = 2, bestStreak = 2)))
            val c = controller(GameMode.Daily(day), repo)
            assertNull(c.state.value.lesson)
            assertNull(c.state.value.upcoming)
            val moves = Solver(Daily.level(day)).solve(Rules.initial(Daily.level(day))).moves
            turn(c, moves.first().ring to moves.first().steps)
            assertEquals(day, repo.progress.value.daily.runDay)
            assertEquals(
                1,
                repo.progress.value.daily.run
                    ?.moves
                    ?.size,
            )
            val again = controller(GameMode.Daily(day), repo)
            assertTrue(again.state.value.canUndo)
            turn(again, *moves.drop(1).map { it.ring to it.steps }.toTypedArray())
            val won = assertIs<Overlay.Won>(again.state.value.overlay)
            assertEquals(3, won.streak)
            assertEquals(3, repo.progress.value.daily.streak)
            assertNull(repo.progress.value.daily.run)
            assertEquals(1, repo.progress.value.level)
            // La partie d'hier n'est pas reprise aujourd'hui.
            val stale =
                FakeProgressRepository(Progress(daily = DailyProgress(runDay = day - 1, run = SavedRun(listOf(SavedRun.encode(0, 1))))))
            assertFalse(controller(GameMode.Daily(day), stale).state.value.canUndo)
        }

    @Test
    fun `la victoire attend que le coffre s'ouvre et les sons suivent la scene`() =
        runTest {
            val c = controller(GameMode.Route(1), timing = Timing())
            c.onEvent(GameEvent.Turned(0, 1, released = 0.8f))
            advanceTimeBy(100)
            assertEquals(
                Status.WON,
                c.state.value.game
                    ?.status,
            )
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(listOf("turn"), feedback.log)
            val scene = checkNotNull(c.state.value.scene)
            assertTrue(scene.animating(currentTime))
            advanceTimeBy(scene.settleAt - currentTime)
            // Animations finies : la grille résolue reste seule à l'écran un moment.
            advanceTimeBy(Timing().solvedHoldMs - 1)
            assertEquals(Overlay.None, c.state.value.overlay)
            assertEquals(listOf("turn", "align0", "open"), feedback.log)
            advanceTimeBy(2)
            runCurrent()
            assertIs<Overlay.Won>(c.state.value.overlay)
            assertEquals("win", feedback.log.last())
        }

    @Test
    fun `annuler pendant l'animation d'un echec annule aussi la fenetre`() =
        runTest {
            val c = controller(GameMode.Route(4), at(4), Timing())
            c.onEvent(GameEvent.Turned(0, 1))
            c.onEvent(GameEvent.Turned(1, 1))
            c.onEvent(GameEvent.Turned(0, 1))
            advanceTimeBy(50)
            c.onEvent(GameEvent.UndoClicked)
            settle()
            assertEquals(Overlay.None, c.state.value.overlay)
            assertFalse("lose" in feedback.log)
            assertEquals("undo", feedback.log.last())
        }

    @Test
    fun `le lien entraine un disque avec son bruit`() =
        runTest {
            val c = controller(GameMode.Route(3), at(3))
            assertEquals(Pointer(1, 1), c.state.value.pointAt)
            turn(c, 1 to 1)
            assertTrue("drive" in feedback.log)
            assertIs<Overlay.Won>(c.state.value.overlay)
        }
}
