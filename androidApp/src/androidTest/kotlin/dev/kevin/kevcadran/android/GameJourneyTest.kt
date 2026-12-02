package dev.kevin.kevcadran.android

import android.content.Intent
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Move
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.scene.DialGeometry
import dev.kevin.kit.i18n.AppLanguage
import dev.kevin.kit.i18n.LanguagePreference
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Parcours complet sur un vrai Android : accueil, premier coffre ouvert d'un vrai glisser du doigt,
 * coffres suivants (disques tournés par l'action d'accessibilité, un cran à la fois), échec annulé,
 * retour système (pause), reprise après fermeture, carnet et réglages.
 * Mesure le temps jusqu'au premier geste et prend une capture à chaque étape (récupérées par la CI).
 */
@RunWith(AndroidJUnit4::class)
class GameJourneyTest {
    @get:Rule
    val rule = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private var launchedAt = 0L

    @Before
    fun launch() {
        context
            .getSharedPreferences("kevcadran", 0)
            .edit()
            .clear()
            // La CI tourne en anglais : le parcours se joue en français, la langue d'origine du jeu.
            .putString(LanguagePreference.KEY, AppLanguage.FRENCH.code)
            .commit()
        launchedAt = SystemClock.elapsedRealtime()
        scenario = ActivityScenario.launch(Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_FAST, true))
    }

    @After
    fun close() = scenario.close()

    private fun ComposeTestRule.exists(tag: String) = onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeTestRule.waitTag(tag: String) = waitUntil(TIMEOUT) { exists(tag) }

    private fun ComposeTestRule.waitGone(tag: String) = waitUntil(TIMEOUT) { !exists(tag) }

    private fun ComposeTestRule.tap(tag: String) {
        waitTag(tag)
        // Un bouton au bas d'un écran qui défile doit d'abord être amené à l'écran.
        if (onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(tag).performScrollTo()
        }
        onNodeWithTag(tag).performClick()
        waitForIdle()
    }

    private fun capture(name: String) {
        rule.waitForIdle()
        val shot: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
        val dir = File(context.getExternalFilesDir(null), "captures").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { shot.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it) }
    }

    /** Tourne le disque [ring] de [steps] crans, un cran par action d'accessibilité. */
    private fun turn(
        level: Level,
        ring: Int,
        steps: Int,
    ) {
        rule.waitTag("disque-$ring")
        repeat(Rules.norm(steps, level.sectors)) {
            rule.onNodeWithTag("disque-$ring").performSemanticsAction(SemanticsActions.OnClick)
            rule.waitForIdle()
        }
    }

    /** Fait glisser le doigt le long du disque [ring], de [steps] crans dans le sens des aiguilles d'une montre. */
    private fun drag(
        level: Level,
        ring: Int,
        steps: Int,
    ) {
        val size = rule.onNodeWithTag("plateau").fetchSemanticsNode().size
        val g = DialGeometry(size.width.toFloat(), size.height.toFloat(), level)
        rule.onNodeWithTag("plateau").performTouchInput {
            val from = DRAG_FROM

            fun at(deg: Float) = g.point(g.mid(ring), deg).let { Offset(it.x, it.y) }
            down(at(from))
            for (i in 1..DRAG_STEPS) {
                moveTo(at(from + steps * g.sectorDegrees * i / DRAG_STEPS))
            }
            up()
        }
        rule.waitForIdle()
    }

    private fun play(
        level: Level,
        moves: List<Move>,
    ) = moves.forEach { turn(level, it.ring, it.steps) }

    private fun win(number: Int) {
        val level = Campaign.level(number)
        play(level, Solver(level).solve(Rules.initial(level)).moves)
        rule.waitTag("victoire")
    }

    /** Des coups d'un cran, en changeant de disque à chaque fois, jusqu'à ce que le ressort lâche. */
    private fun losingLine(level: Level): List<Move>? {
        val rings = level.rings.indices.filter { level.rings[it].handle }
        var state = Rules.initial(level)
        val line = ArrayList<Move>()
        while (rings.size > 1 && state.status == Status.PLAYING && line.size < LOSS_DEPTH) {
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

    @Test
    fun deLAccueilAuSixiemeNiveau() {
        // Premier geste : accueil, un bouton, le coffre. Moins de dix secondes, deux écrans.
        rule.waitTag("ecran-accueil")
        capture("01-accueil")
        rule.tap("jouer")
        rule.waitTag("disque-0")
        val firstGesture = SystemClock.elapsedRealtime() - launchedAt
        assertTrue("Premier geste possible après $firstGesture ms", firstGesture < FIRST_GESTURE_MS)
        capture("02-niveau-1")
        drag(Campaign.level(1), 0, 1)
        rule.waitTag("victoire")
        capture("03-victoire")
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 2 : la leçon des crans s'affiche dans le bandeau.
        rule.waitTag("conseil")
        capture("04-lecon")
        win(2)
        rule.tap("suivant")
        rule.waitGone("victoire")
        win(LAST_LESSON - 1)
        rule.tap("suivant")
        rule.waitGone("victoire")
        capture("05-niveau-4")
        win(LAST_LESSON)
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 5 : échec, expliqué, annulé d'un toucher.
        val five = Campaign.level(LOSS_LEVEL)
        play(five, checkNotNull(losingLine(five)))
        rule.waitTag("echec")
        capture("06-echec")
        rule.tap("annuler-dernier")
        rule.waitGone("echec")
        rule.tap("recommencer")
        win(LOSS_LEVEL)
        rule.tap("suivant")
        rule.waitGone("victoire")

        // Niveau 6 : un coup, retour système (pause), puis l'appli se ferme et reprend la partie.
        val sixLevel = Campaign.level(LOSS_LEVEL + 1)
        val six = Solver(sixLevel).solve(Rules.initial(sixLevel)).moves
        turn(sixLevel, six.first().ring, six.first().steps)
        scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitTag("pause-fenetre")
        capture("07-pause")
        rule.tap("accueil")
        rule.waitTag("ecran-accueil")
        capture("08-accueil-en-cours")
        scenario.recreate()
        rule.waitTag("ecran-accueil")
        rule.tap("jouer")
        rule.waitTag("ecran-partie")
        capture("09-reprise")
        play(sixLevel, six.drop(1))
        rule.waitTag("victoire")
        rule.tap("victoire-accueil")
        rule.waitTag("ecran-accueil")

        // Carnet de route et réglages.
        rule.tap("carnet")
        rule.waitTag("ecran-carnet")
        capture("10-carnet")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
        rule.tap("reglages")
        rule.waitTag("ecran-reglages")
        capture("11-reglages")
        rule.tap("retour")
        rule.waitTag("ecran-accueil")
    }

    private companion object {
        const val TIMEOUT = 30_000L
        const val PNG_QUALITY = 100
        const val FIRST_GESTURE_MS = 10_000L
        const val LAST_LESSON = 4
        const val LOSS_LEVEL = 5
        const val LOSS_DEPTH = 16
        const val DRAG_FROM = 100f
        const val DRAG_STEPS = 12
    }
}
