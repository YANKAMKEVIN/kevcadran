package dev.kevin.kevcadran.ecrans

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import dev.kevin.kevcadran.App
import dev.kevin.kevcadran.di.appModules
import dev.kevin.kevcadran.domain.model.Progress
import dev.kevin.kevcadran.domain.repository.ProgressRepository
import dev.kevin.kevcadran.presentation.AppConfig
import dev.kevin.kevcadran.presentation.home.HomeUiState
import dev.kevin.kevcadran.ui.components.Crank
import dev.kevin.kevcadran.ui.components.LocalAnimated
import dev.kevin.kevcadran.ui.home.Combination
import dev.kevin.kevcadran.ui.home.HomeScreenContent
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.awt.image.BufferedImage
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * L'identité « laiton gravé et velours » : le verbe et les entrées de l'accueil, l'accessibilité des
 * nouvelles commandes (plaques, molettes, étiquettes d'outils), et le mouvement signature (la molette
 * qui cranote au repos, sans redessin entre deux crans, immobile quand les animations sont coupées).
 */
@OptIn(ExperimentalTestApi::class)
class IdentiteTest {
    @BeforeTest
    fun start() {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(AppLanguage.FRENCH) }
        startKoin {
            modules(appModules(PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true, version = "t")))
        }
        GlobalContext.get().get<ProgressRepository>().update { Progress(level = LEVEL, stars = List(LEVEL - 1) { 2 }) }
    }

    @AfterTest
    fun stop() = stopKoin()

    @Test
    fun `l accueil dit Composer le code et n offre que ses quatre entrees`() =
        runDesktopComposeUiTest(WIDTH * 2, HEIGHT * 2) {
            setContent { Phone(WIDTH, HEIGHT) { App() } }
            waitTag("ecran-accueil")
            onNodeWithTag("jouer").assert(hasText("Composer le code", substring = true))
            onNodeWithTag("jouer").assert(hasText("Niveau $LEVEL", substring = true))
            val entries =
                onAllNodes(hasClickAction())
                    .fetchSemanticsNodes()
                    .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
                    .toSet()
            assertEquals(setOf("jouer", "jour", "carnet", "reglages"), entries)
            // La plaque du fabricant est le titre de l'écran, lue d'un seul tenant ; la combinaison dit le niveau.
            assertTrue(onAllNodes(isHeading() and hasContentDescriptionText("Coffre à cadrans")).fetchSemanticsNodes().isNotEmpty())
            val combination = onNodeWithTag("combinaison").fetchSemanticsNode().config.getOrNull(SemanticsProperties.ContentDescription)
            assertEquals(listOf("Niveau $LEVEL"), combination)
        }

    @Test
    fun `plaques molettes et outils sont des boutons nommes d au moins 48 dp`() =
        runDesktopComposeUiTest(WIDTH * 2, HEIGHT * 2) {
            setContent { Phone(WIDTH, HEIGHT) { App() } }
            waitTag("ecran-accueil")
            listOf("jouer", "jour", "carnet", "reglages").forEach { assertNamedButton(it) }
            onNodeWithTag("jouer").performClick()
            waitTag("ecran-partie")
            listOf("pause", "annuler", "indice", "recommencer").forEach { assertNamedButton(it) }
        }

    @Test
    fun `sans animations l accueil ne bouge pas du tout`() =
        runDesktopComposeUiTest(WIDTH * 2, HEIGHT * 2) {
            mainClock.autoAdvance = false
            home(animated = false)
            settleFonts()
            val first = shot()
            mainClock.advanceTimeBy(Crank.PAUSE_MS * 3)
            assertTrue(same(first, shot()), "l'accueil bouge alors que les animations sont coupées")
        }

    @Test
    fun `la molette cranote d un chiffre au repos et rien ne bouge entre deux crans`() =
        runDesktopComposeUiTest(WIDTH * 2, HEIGHT * 2) {
            mainClock.autoAdvance = false
            home(animated = true)
            settleFonts()
            // Les molettes de la combinaison ont fini de rouler, la molette du bouton n'a pas encore cranté.
            mainClock.advanceTimeBy(Combination.settledMs(Combination.MIN_WHEELS) + MARGIN_MS)
            val rested = shot()
            mainClock.advanceTimeBy(MARGIN_MS)
            assertTrue(same(rested, shot()), "l'accueil se redessine entre deux crans")
            // Le cran passe.
            mainClock.advanceTimeBy(Crank.PAUSE_MS + Crank.STEP_MS)
            val cranked = shot()
            assertFalse(same(rested, cranked), "la molette n'a pas cranté")
            mainClock.advanceTimeBy(MARGIN_MS)
            assertTrue(same(cranked, shot()), "la molette ne s'arrête pas après son cran")
        }

    private fun ComposeUiTest.home(animated: Boolean) {
        setContent {
            Phone(WIDTH, HEIGHT) {
                CoffreTheme {
                    CompositionLocalProvider(LocalAnimated provides animated) {
                        HomeScreenContent(HomeUiState(level = LEVEL, stars = 5, toChest = 3, dailyOpen = true), {})
                    }
                }
            }
        }
    }

    /** Laisse aux polices le temps d'arriver (chargement hors du fil de l'horloge de test). */
    private fun ComposeUiTest.settleFonts() {
        repeat(WARM_FRAMES) {
            Thread.sleep(WARM_SLEEP_MS)
            mainClock.advanceTimeByFrame()
        }
    }

    private fun ComposeUiTest.assertNamedButton(tag: String) {
        val node = onNodeWithTag(tag)
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        node.assertWidthIsAtLeast(MIN_TARGET.dp).assertHeightIsAtLeast(MIN_TARGET.dp)
        val config = node.fetchSemanticsNode().config
        val named =
            config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it.isNotBlank() } ||
                config.getOrNull(SemanticsProperties.Text).orEmpty().any { it.isNotBlank() }
        assertTrue(named, "$tag : bouton sans nom")
    }

    private fun hasContentDescriptionText(value: String) =
        SemanticsMatcher("description « $value »") {
            it.config
                .getOrNull(SemanticsProperties.ContentDescription)
                .orEmpty()
                .contains(value)
        }

    private fun ComposeUiTest.waitTag(tag: String) =
        waitUntil(timeoutMillis = TIMEOUT) { onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    private fun ComposeUiTest.shot(): BufferedImage = onRoot().captureToImage().toAwtImage()

    private fun same(
        a: BufferedImage,
        b: BufferedImage,
    ): Boolean =
        a.width == b.width &&
            a.height == b.height &&
            (0 until a.width).all { x -> (0 until a.height).all { y -> a.getRGB(x, y) == b.getRGB(x, y) } }

    private companion object {
        const val WIDTH = 360
        const val HEIGHT = 800
        const val LEVEL = 8
        const val MIN_TARGET = 48
        const val TIMEOUT = 20_000L
        const val MARGIN_MS = 600L
        const val WARM_FRAMES = 20
        const val WARM_SLEEP_MS = 50L
    }
}
