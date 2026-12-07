package dev.kevin.kevcadran.ecrans

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.kevin.kevcadran.App
import dev.kevin.kevcadran.di.appModules
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Progress
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.repository.ProgressRepository
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Move
import dev.kevin.kevcadran.presentation.AppConfig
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
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Captures d'écran de l'appli entière (densité 2, comme un téléphone) : l'accueil dans plusieurs langues,
 * largeurs et en paysage, la partie et son HUD, la pause, la victoire, l'échec, le carnet et les réglages.
 * Les PNG vont dans `build/reports/captures` (la CI les joint à ses rapports) pour qu'on les regarde ; le
 * test vérifie seulement qu'ils ne sont pas vides (une image d'une seule couleur trahit un écran qui ne
 * s'est pas dessiné).
 */
@OptIn(ExperimentalTestApi::class)
class CapturesTest {
    @AfterTest
    fun stop() = stopKoin()

    @Test
    fun `accueil - langues - largeurs et paysage`() {
        capture("accueil", progress = Progress(level = 3, stars = listOf(3, 2)))
        capture("accueil-debut")
        capture("accueil-paysage", width = HEIGHT, height = WIDTH, progress = Progress(level = 3, stars = listOf(3, 2)))
        capture("accueil-320", width = NARROW, progress = Progress(level = 14, stars = List(13) { 2 }))
        capture("accueil-ar", language = AppLanguage.ARABIC, progress = Progress(level = 14, stars = List(13) { 2 }))
        capture("accueil-ru", language = AppLanguage.RUSSIAN, progress = Progress(level = 14, stars = List(13) { 2 }))
        capture("accueil-zh", language = AppLanguage.MANDARIN, progress = Progress(level = 14, stars = List(13) { 3 }))
        capture("accueil-hi", language = AppLanguage.HINDI, progress = Progress(level = 3, stars = listOf(3, 2)))
        capture("accueil-en", language = AppLanguage.ENGLISH, progress = Progress(level = 14, stars = List(13) { 3 }))
    }

    @Test
    fun `partie - indice - pause - paysage`() {
        capture("partie", progress = played()) {
            tap("jouer")
            waitTag("disque-0")
            turnOnce(0)
        }
        capture("partie-indice", progress = played()) {
            tap("jouer")
            waitTag("disque-0")
            tap("indice")
        }
        capture("partie-paysage", width = HEIGHT, height = WIDTH, progress = played()) {
            tap("jouer")
            waitTag("disque-0")
        }
        capture("pause", progress = played()) {
            tap("jouer")
            waitTag("ecran-partie")
            tap("pause")
            waitTag("pause-fenetre")
        }
    }

    @Test
    fun `victoire - echec - carnet - reglages`() {
        capture("victoire") {
            tap("jouer")
            turnOnce(0)
            waitTag("victoire")
        }
        val level = Campaign.level(LOST_LEVEL)
        losingLine(level)?.let { line ->
            capture("echec", progress = Progress(level = LOST_LEVEL, stars = List(LOST_LEVEL - 1) { 2 })) {
                tap("jouer")
                line.forEach { move -> repeat(Rules.norm(move.steps, level.sectors)) { turnOnce(move.ring) } }
                waitTag("echec")
            }
        }
        capture("carnet", progress = Progress(level = 14, stars = List(13) { 2 })) {
            tap("carnet")
            waitTag("ecran-carnet")
        }
        capture("reglages") {
            tap("reglages")
            waitTag("ecran-reglages")
        }
    }

    private fun played() = Progress(level = PLAYED_LEVEL, stars = List(PLAYED_LEVEL - 1) { 2 })

    private fun capture(
        name: String,
        width: Int = WIDTH,
        height: Int = HEIGHT,
        language: AppLanguage = AppLanguage.FRENCH,
        progress: Progress? = null,
        steps: ComposeUiTest.() -> Unit = {},
    ) {
        stopKoin()
        val store = MemoryStore().also { LanguagePreference(it).select(language) }
        startKoin {
            modules(
                appModules(PlatformServices(store, NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(fast = true, version = "1.0")),
            )
        }
        if (progress != null) GlobalContext.get().get<ProgressRepository>().update { progress }
        runDesktopComposeUiTest(width * SCALE, height * SCALE) {
            setContent { Phone(width, height) { App() } }
            waitTag("ecran-accueil")
            steps()
            waitForIdle()
            val image = onRoot().captureToImage().toAwtImage()
            val pixels =
                (0 until image.width step STRIDE).flatMap { x ->
                    (0 until image.height step STRIDE).map { y -> image.getRGB(x, y) }
                }
            assertTrue(pixels.toSet().size > MIN_COLORS, "$name : capture vide")
            ImageIO.write(image, "png", File("build/reports/captures/$name.png").apply { parentFile.mkdirs() })
            if (System.getenv("CI") != null && name in JOURNAL) printToLog(name, image)
        }
        stopKoin()
    }

    /** Copie JPEG dans le journal de la CI (base64 par tranches), lisible là où les artefacts ne le sont pas. */
    private fun printToLog(
        name: String,
        image: BufferedImage,
    ) {
        val rgb = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB)
        rgb.createGraphics().apply { drawImage(image, 0, 0, null) }.dispose()
        val bytes = ByteArrayOutputStream().also { ImageIO.write(rgb, "jpg", it) }.toByteArray()
        val chunks = Base64.getEncoder().encodeToString(bytes).chunked(CHUNK)
        chunks.forEachIndexed { i, chunk -> println("CAPTURE $name ${i + 1}/${chunks.size} $chunk") }
    }

    private fun ComposeUiTest.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitTag(tag: String) = waitUntil(timeoutMillis = TIMEOUT) { exists(tag) }

    private fun ComposeUiTest.tap(tag: String) {
        waitTag(tag)
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun ComposeUiTest.turnOnce(ring: Int) {
        waitTag("disque-$ring")
        onNodeWithTag("disque-$ring").performSemanticsAction(SemanticsActions.OnClick)
        waitForIdle()
    }

    /** Une suite de crans, chacun sur un autre disque, qui use le ressort sans ouvrir le coffre. */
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

    private companion object {
        const val WIDTH = 360
        const val NARROW = 320
        const val HEIGHT = 800
        const val SCALE = 2
        const val TIMEOUT = 20_000L
        const val PLAYED_LEVEL = 25
        const val LOST_LEVEL = 12
        const val LOSS_DEPTH = 16
        const val STRIDE = 16
        const val MIN_COLORS = 8
        const val CHUNK = 3_000
        val JOURNAL =
            setOf("accueil", "accueil-paysage", "partie", "partie-indice", "pause", "victoire", "reglages", "carnet", "accueil-ar")
    }
}

/** Cycle de vie « au premier plan » : la fenêtre de bureau le fournit, pas l'hôte de test. */
private class ResumedOwner : LifecycleOwner {
    private val registry = LifecycleRegistry.createUnsafe(this)
    override val lifecycle: Lifecycle get() = registry

    init {
        registry.currentState = Lifecycle.State.RESUMED
    }
}

/** Un téléphone de [width] x [height] dp, à la densité 2. */
@Composable
internal fun Phone(
    width: Int,
    height: Int,
    content: @Composable () -> Unit,
) {
    val owner = remember { ResumedOwner() }
    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalDensity provides Density(2f)) {
        Box(Modifier.size(width.dp, height.dp)) { content() }
    }
}
