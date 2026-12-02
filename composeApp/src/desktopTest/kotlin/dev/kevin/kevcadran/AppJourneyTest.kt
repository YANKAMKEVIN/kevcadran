package dev.kevin.kevcadran

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevcadran.di.appModules
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.campaign.Daily
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Progress
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.repository.ProgressRepository
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.session.SavedRun
import dev.kevin.kevcadran.domain.solver.Move
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.domain.usecase.TodayUseCase
import dev.kevin.kevcadran.presentation.AppConfig
import dev.kevin.kevcadran.presentation.home.HomeViewModel
import dev.kevin.kevcadran.scene.DialGeometry
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * Parcours de l'interface complète (bureau, écran de téléphone en portrait) : du premier lancement au
 * premier coffre-trésor, avec échec annulé, pause, reprise, indice, coffre du jour, carnet et réglages.
 * Les disques se tournent par l'action d'accessibilité « Tourner d'un cran » (un toucher = un cran),
 * comme le ferait un lecteur d'écran ; le glisser du doigt n'est pas simulé ici.
 * Puis les contrôles d'ergonomie de la grille QA : écrans avant de jouer, taille des cibles, place du
 * bouton principal, aucun toucher sans effet.
 */
@OptIn(ExperimentalTestApi::class)
class AppJourneyTest {
    @BeforeTest
    fun start() {
        stopKoin()
        startKoin {
            modules(
                appModules(
                    PlatformServices(frenchStore(), NoHaptics, NoSounds, edgeSwipeBack = false),
                    AppConfig(fast = true, version = "test"),
                ),
            )
        }
    }

    @AfterTest
    fun stop() = stopKoin()

    private val progress: Progress
        get() =
            GlobalContext
                .get()
                .get<ProgressRepository>()
                .progress.value

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.waitGone(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { !exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun solution(level: Level): List<Move> = Solver(level).solve(Rules.initial(level)).moves

    /** Tourne le disque [ring] de [steps] crans, un cran par action (deux gestes de suite : un seul coup). */
    private fun ComposeUiTest.turn(
        ring: Int,
        steps: Int,
        sectors: Int,
    ) {
        waitTag("disque-$ring")
        repeat(Rules.norm(steps, sectors)) {
            onNodeWithTag("disque-$ring").performSemanticsAction(SemanticsActions.OnClick)
            waitForIdle()
        }
    }

    /** Fait glisser le doigt le long du disque [ring], de [steps] crans dans le sens des aiguilles d'une montre. */
    private fun ComposeUiTest.drag(
        level: Level,
        ring: Int,
        steps: Int,
    ) {
        waitTag("plateau")
        val size = onNodeWithTag("plateau").fetchSemanticsNode().size
        val g = DialGeometry(size.width.toFloat(), size.height.toFloat(), level)
        onNodeWithTag("plateau").performTouchInput {
            fun at(deg: Float) = g.point(g.mid(ring), deg).let { Offset(it.x, it.y) }
            down(at(DRAG_FROM))
            for (i in 1..DRAG_STEPS) moveTo(at(DRAG_FROM + steps * g.sectorDegrees * i / DRAG_STEPS))
            up()
        }
        waitForIdle()
    }

    private fun ComposeUiTest.play(
        level: Level,
        moves: List<Move>,
    ) = moves.forEach { turn(it.ring, it.steps, level.sectors) }

    /**
     * Une suite de coups d'un cran qui use le ressort sans ouvrir le coffre, en changeant de disque à
     * chaque fois (chaque cran compte), jusqu'à l'échec ; `null` s'il n'y en a pas de courte.
     */
    private fun losingLine(level: Level): List<Move>? {
        val rings = level.rings.indices.filter { level.rings[it].handle }
        if (rings.size < 2) return null
        var state = Rules.initial(level)
        val line = ArrayList<Move>()
        while (state.status == Status.PLAYING && line.size < LOSS_DEPTH) {
            val next =
                rings
                    .filter { it != state.last?.ring }
                    .firstNotNullOfOrNull { ring ->
                        (Rules.turn(state, ring, 1) as? MoveResult.Moved)?.takeIf { it.state.status != Status.WON }
                    } ?: return null
            line += Move(next.turn.ring, 1)
            state = next.state
        }
        return line.takeIf { state.status == Status.LOST }
    }

    private fun ComposeUiTest.win(
        level: Level,
        moves: List<Move> = solution(level),
    ) {
        play(level, moves)
        waitTag("victoire")
    }

    @Test
    fun `du premier lancement au premier coffre-tresor puis coffre du jour carnet et reglages`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            firstLevels()
            failThenUndo()
            pauseThenResume()
            reachFirstChest()
            dailyRun()
            albumAndSettings()
        }

    /** Un écran, un bouton : le premier coffre s'ouvre en un geste, sous la main du tutoriel. */
    private fun ComposeUiTest.firstLevels() {
        waitTag("ecran-accueil")
        assertFalse(exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        assertTrue(exists("conseil"))
        drag(Campaign.level(1), 0, 1)
        waitTag("victoire")
        assertEquals(2, progress.level)
        assertEquals(listOf(3), progress.stars)
        next()
        assertTrue(exists("conseil"))
        assertNull(progress.run)
        for (n in 2..LAST_LESSON) {
            win(Campaign.level(n))
            next()
        }
    }

    /** Niveau 5 : le ressort lâche, l'échec s'explique et s'annule d'un toucher ; puis on recommence et on gagne. */
    private fun ComposeUiTest.failThenUndo() {
        val five = Campaign.level(LAST_LESSON + 1)
        play(five, assertNotNull(losingLine(five)))
        waitTag("echec")
        tap("annuler-dernier")
        waitGone("echec")
        tap("recommencer")
        assertNull(progress.run)
        win(five)
        next()
    }

    /** Niveau 6 : un coup, pause, accueil ; la partie est gardée et reprend là où elle en était. */
    private fun ComposeUiTest.pauseThenResume() {
        val level = Campaign.level(LAST_LESSON + 2)
        val moves = solution(level)
        val first = moves.first()
        turn(first.ring, first.steps, level.sectors)
        tap("pause")
        waitTag("pause-fenetre")
        tap("reprendre")
        waitGone("pause-fenetre")
        tap("pause")
        tap("accueil")
        waitTag("ecran-accueil")
        assertEquals(listOf(SavedRun.encode(first.ring, Rules.norm(first.steps, level.sectors))), progress.run?.moves)
        assertEquals(progress.level > HomeViewModel.DAILY_FROM, exists("jour"))
        tap("jouer")
        waitTag("ecran-partie")
        tap("indice")
        waitUntil(timeoutMillis = TIMEOUT) { progress.run?.hints == 1 }
        win(level, moves.drop(1))
        // Le nombre idéal de coups, mais avec un indice : deux étoiles.
        assertEquals(2, progress.stars.last())
        next()
    }

    /** Jusqu'au niveau 10 : le coffre-trésor du premier atelier s'ouvre. */
    private fun ComposeUiTest.reachFirstChest() {
        for (n in LAST_LESSON + 3..Campaign.STAGE) {
            win(Campaign.level(n))
            if (n < Campaign.STAGE) next()
        }
        assertTrue(exists("coffre"))
        assertEquals(Campaign.STAGE + 1, progress.level)
        tap("victoire-accueil")
        waitTag("ecran-accueil")
    }

    /** Coffre du jour : une victoire fait naître la série, puis il se ferme jusqu'à demain. */
    private fun ComposeUiTest.dailyRun() {
        val day = GlobalContext.get().get<TodayUseCase>()()
        tap("jour")
        waitTag("ecran-partie")
        win(Daily.level(day))
        assertEquals(1, progress.daily.streak)
        tap("suivant")
        waitTag("ecran-accueil")
        tap("jour")
        assertTrue(exists("ecran-accueil"))
    }

    private fun ComposeUiTest.albumAndSettings() {
        tap("carnet")
        waitTag("ecran-carnet")
        assertTrue(exists("atelier-0"))
        tap("retour")
        waitTag("ecran-accueil")
        tap("reglages")
        waitTag("ecran-reglages")
        tap("vibrations")
        assertFalse(progress.settings.haptics)
        tap("retour")
        waitTag("ecran-accueil")
    }

    private fun ComposeUiTest.next() {
        tap("suivant")
        waitGone("victoire")
    }

    @Test
    fun `ergonomie - un seul ecran avant de jouer - bouton principal sous le pouce - cibles d'au moins 44 dp`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")

            // Le bouton principal : au moins 240 x 52 dp, centré entre 72 et 79 % de la hauteur.
            val play = onNodeWithTag("jouer").fetchSemanticsNode()
            assertTrue(play.size.width >= MAIN_WIDTH && play.size.height >= MAIN_HEIGHT, "bouton principal : ${play.size}")
            val center = play.boundsInRoot.center.y / PHONE_HEIGHT
            assertTrue(center in MAIN_FROM..MAIN_TO, "bouton principal à ${center * PERCENT} % de la hauteur")
            assertTargets("accueil")

            // Un toucher, et on joue : le coffre est le deuxième écran.
            tap("jouer")
            waitTag("ecran-partie")
            assertTrue(exists("disque-0"))
            assertTargets("niveau 1")
            tap("pause")
            waitTag("pause-fenetre")
            assertTargets("pause")
            tap("reprendre")
            turn(0, 1, Campaign.level(1).sectors)
            waitTag("victoire")
            assertTargets("victoire")
        }

    @Test
    fun `ergonomie - les cibles restent assez grandes sur les coffres les plus charges`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            for (level in listOf(Campaign.STAGE * 2, Campaign.STAGE * 4, Campaign.LEVELS)) {
                GlobalContext.get().get<ProgressRepository>().update { Progress(level = level, stars = List(level - 1) { 1 }) }
                waitForIdle()
                tap("jouer")
                waitTag("ecran-partie")
                assertTargets("niveau $level")
                val vault = Campaign.level(level)
                val lost = losingLine(vault)
                if (lost != null) {
                    play(vault, lost)
                    waitTag("echec")
                    assertTargets("échec du niveau $level")
                    tap("rejouer")
                    waitGone("echec")
                }
                tap("pause")
                tap("accueil")
                waitTag("ecran-accueil")
            }
        }

    @Test
    fun `aucun toucher sans effet a l'accueil - chaque bouton mene quelque part`() =
        runComposeUiTest(testTimeout = TEST_TIMEOUT) {
            GlobalContext.get().get<ProgressRepository>().update { Progress(level = 8, stars = List(7) { 2 }) }
            setContent { Phone { App() } }
            waitTag("ecran-accueil")
            val clickable = onAllNodes(hasClickAction()).fetchSemanticsNodes().size
            val destinations =
                listOf("jouer" to "ecran-partie", "jour" to "ecran-partie", "carnet" to "ecran-carnet", "reglages" to "ecran-reglages")
            assertEquals(destinations.size, clickable)
            destinations.forEach { (button, screen) ->
                tap(button)
                waitTag(screen)
                if (screen == "ecran-partie") {
                    tap("pause")
                    tap("accueil")
                } else {
                    tap("retour")
                }
                waitTag("ecran-accueil")
            }
        }

    /** Toute cible tactile à l'écran mesure au moins 44 dp dans ses deux dimensions. */
    private fun ComposeUiTest.assertTargets(where: String) {
        waitForIdle()
        val nodes = onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty(), "$where : aucune cible")
        nodes.forEach { node ->
            val size = node.size
            assertTrue(size.width >= MIN_TARGET && size.height >= MIN_TARGET, "$where : cible de ${size.width} x ${size.height} dp")
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val LOSS_DEPTH = 16
        const val DRAG_FROM = 100f
        const val DRAG_STEPS = 12
        const val LAST_LESSON = 4
        const val MIN_TARGET = 44
        const val MAIN_WIDTH = 240
        const val MAIN_HEIGHT = 52
        const val MAIN_FROM = 0.72f
        const val MAIN_TO = 0.79f
        const val PERCENT = 100
        val TEST_TIMEOUT = 5.minutes
    }
}

private const val PHONE_WIDTH = 360
private const val PHONE_HEIGHT = 800

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** L'appli dans un petit écran de téléphone en portrait, 360 x 800 dp (densité 1 : un pixel vaut un dp). */
@Composable
private fun Phone(content: @Composable () -> Unit) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner) {
        Box(Modifier.size(PHONE_WIDTH.dp, PHONE_HEIGHT.dp)) { content() }
    }
}

/** La CI tourne en anglais : les parcours se jouent en français, la langue d'origine du jeu. */
private fun frenchStore(): MemoryStore = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
