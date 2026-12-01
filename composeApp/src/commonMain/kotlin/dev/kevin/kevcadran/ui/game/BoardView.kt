package dev.kevin.kevcadran.ui.game

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.session.Hint
import dev.kevin.kevcadran.game.GameUiState
import dev.kevin.kevcadran.game.Pointer
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.ring_advised
import dev.kevin.kevcadran.resources.ring_aligned
import dev.kevin.kevcadran.resources.ring_free
import dev.kevin.kevcadran.resources.ring_label
import dev.kevin.kevcadran.resources.ring_stuck
import dev.kevin.kevcadran.resources.ring_turn
import dev.kevin.kevcadran.scene.DialGeometry
import dev.kevin.kevcadran.scene.DialScene
import dev.kevin.kevcadran.scene.DragTracker
import dev.kevin.kevcadran.ui.components.CoffreIcons
import dev.kevin.kevcadran.ui.components.LocalAnimated
import dev.kevin.kevcadran.ui.text.label
import dev.kevin.kevcadran.ui.text.ringName
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.Dimens
import org.jetbrains.compose.resources.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Le coffre, dessiné d'après la scène à l'instant présent. Il ne redessine en continu que pendant
 * qu'une animation court ; au repos, il ne coûte rien.
 *
 * Le geste : on pose le doigt sur un disque et on le fait tourner ; il avance par crans nets, et les
 * disques qu'il entraîne bougent avec lui pendant l'aperçu. Rien n'est joué avant de lâcher (revenir au
 * point de départ annule). Un simple toucher avance d'un cran. Chaque disque est aussi un élément
 * lisible par un lecteur d'écran, qu'on tourne d'un cran par l'action « Tourner d'un cran ».
 */
@Composable
fun BoardView(
    state: GameUiState,
    game: GameState,
    scene: DialScene,
    now: () -> Long,
    onTurn: (ring: Int, steps: Int, released: Float) -> Unit,
    onNotch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val level = game.level
    val animated = LocalAnimated.current
    val advised = (state.hint as? Hint.Play)?.ring ?: state.pointAt?.ring
    var frame by remember { mutableLongStateOf(now()) }
    var flashAt by remember { mutableLongStateOf(LONG_AGO) }
    var preview by remember { mutableStateOf<DragPreview?>(null) }
    LaunchedEffect(state.blocked?.stamp) { if (state.blocked != null) flashAt = now() }
    val pulsing = animated && advised != null
    LaunchedEffect(game, state.blocked?.stamp, pulsing) {
        do {
            withFrameNanos { }
            val t = now()
            frame = t
        } while (scene.animating(t) || pulsing || (animated && t < flashAt + FLASH_MS))
    }
    val turn by rememberUpdatedState(onTurn)
    val notch by rememberUpdatedState(onNotch)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val g =
            remember(constraints.maxWidth, constraints.maxHeight, level) {
                DialGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), level)
            }
        val marks = marksFor(state, preview, frame, flashAt, animated)
        Canvas(
            Modifier
                .fillMaxSize()
                .testTag("plateau")
                .dialGestures(g, level, { preview = it }, { r, n, released -> turn(r, n, released) }, { notch() }),
        ) {
            drawDial(g, game, scene, frame, marks)
        }
        level.rings.indices.forEach { ring -> RingTarget(ring, g, game, advised == ring, onTurn) }
        val pointed = state.pointAt
        if (pointed != null && preview == null) TutorialHand(pointed, g, if (animated) (frame % HAND_MS).toFloat() / HAND_MS else 0f)
    }
}

/**
 * Le geste sur le coffre : poser le doigt sur un disque le saisit ; le glisser le fait tourner cran par
 * cran (aperçu sans rien jouer) ; lâcher joue le coup ; un simple toucher avance d'un cran. Revenir au
 * point de départ avant de lâcher annule le geste.
 */
private fun Modifier.dialGestures(
    g: DialGeometry,
    level: Level,
    onPreview: (DragPreview?) -> Unit,
    onTurn: (Int, Int, Float) -> Unit,
    onNotch: () -> Unit,
): Modifier =
    pointerInput(g) {
        val tracker = DragTracker(g)
        awaitEachGesture {
            val down = awaitFirstDown()
            val ring = tracker.start(down.position.x, down.position.y) ?: return@awaitEachGesture
            down.consume()
            if (!level.rings[ring].handle) {
                // Disque grippé : le coffre dit tout de suite pourquoi il ne bouge pas.
                onTurn(ring, 1, 0f)
                return@awaitEachGesture
            }
            var dragging = false
            var passed = 0
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) break
                tracker.move(change.position.x, change.position.y)
                dragging = dragging || (change.position - down.position).getDistance() > viewConfiguration.touchSlop
                if (!dragging) continue
                change.consume()
                onPreview(DragPreview(ring, tracker.shown))
                if (tracker.notches != passed) {
                    passed = tracker.notches
                    onNotch()
                }
            }
            val shown = tracker.shown
            val steps = tracker.notches
            tracker.cancel()
            onPreview(null)
            when {
                !dragging -> onTurn(ring, 1, 0f)
                Rules.norm(steps, level.sectors) != 0 -> onTurn(ring, steps, shown)
            }
        }
    }

/** La main du tutoriel glisse le long du disque à tourner, dans le bon sens, puis s'efface et recommence. */
@Composable
private fun TutorialHand(
    pointed: Pointer,
    g: DialGeometry,
    travel: Float,
) {
    val density = LocalDensity.current
    val sign = if (pointed.steps >= 0) 1f else -1f
    val deg = HAND_FROM + sign * travel * g.sectorDegrees * abs(pointed.steps).coerceAtLeast(1)
    val p = g.point(g.mid(pointed.ring), deg)
    val hand = with(density) { Dimens.hand.toPx() }
    Icon(
        CoffreIcons.Hand,
        contentDescription = null,
        tint = CoffreColors.Ink,
        modifier =
            Modifier
                .offset { IntOffset((p.x - hand * HAND_TIP_X).roundToInt(), (p.y - hand * HAND_TIP_Y).roundToInt()) }
                .size(Dimens.hand)
                .graphicsLayer { alpha = 1f - travel * travel },
    )
}

/** Mises en avant de l'image à l'instant [frame] : aperçu, indice ou tutoriel, toucher refusé. */
private fun marksFor(
    state: GameUiState,
    preview: DragPreview?,
    frame: Long,
    flashAt: Long,
    animated: Boolean,
): DialMarks {
    val hint = state.hint as? Hint.Play
    return DialMarks(
        preview = preview,
        advised = hint?.ring ?: state.pointAt?.ring,
        advisedSteps = hint?.steps ?: state.pointAt?.steps ?: 0,
        flashRing = state.blocked?.ring,
        flash = if (animated) (1f - (frame - flashAt).toFloat() / FLASH_MS).coerceIn(0f, 1f) else 0f,
        beat = if (animated) (sin(frame % GLOW_MS / GLOW_MS.toFloat() * 2 * PI.toFloat()) + 1f) / 2f else 1f,
        spotlight = state.pointAt != null,
    )
}

/** État d'un disque, dit au lecteur d'écran. */
private enum class RingStatus {
    ALIGNED,
    FREE,
    STUCK,
    ADVISED,
}

/**
 * Élément accessible d'un disque : le carré de son bord extérieur. Il ne prend aucun toucher (le geste
 * est sur le plateau) ; il se tourne d'un cran par l'action du lecteur d'écran.
 */
@Composable
private fun RingTarget(
    ring: Int,
    g: DialGeometry,
    game: GameState,
    advised: Boolean,
    onTurn: (Int, Int, Float) -> Unit,
) {
    val level = game.level
    val density = LocalDensity.current
    val r = g.outer(ring)
    val under = Rules.symbolAt(level, ring, game.rotations[ring], level.rays.first().position)
    val label = stringResource(Res.string.ring_label, ringName(level, ring), stringResource(under.label))
    val status =
        when {
            advised -> RingStatus.ADVISED
            Rules.isAligned(level, ring, game.rotations[ring]) -> RingStatus.ALIGNED
            !level.rings[ring].handle -> RingStatus.STUCK
            else -> RingStatus.FREE
        }
    val statusText =
        stringResource(
            when (status) {
                RingStatus.ALIGNED -> Res.string.ring_aligned
                RingStatus.FREE -> Res.string.ring_free
                RingStatus.STUCK -> Res.string.ring_stuck
                RingStatus.ADVISED -> Res.string.ring_advised
            },
        )
    val action = stringResource(Res.string.ring_turn)
    Box(
        Modifier
            .offset { IntOffset((g.cx - r).roundToInt(), (g.cy - r).roundToInt()) }
            .size(with(density) { (2 * r).toDp() })
            .testTag("disque-$ring")
            .semantics {
                contentDescription = label
                stateDescription = statusText
                role = Role.Button
                onClick(action) {
                    onTurn(ring, 1, 0f)
                    true
                }
            },
    )
}

private const val LONG_AGO = -100_000L
private const val FLASH_MS = 700L
private const val GLOW_MS = 1100L
private const val HAND_MS = 1300L
private const val HAND_FROM = 120f
private const val HAND_TIP_X = 0.38f
private const val HAND_TIP_Y = 0.12f
