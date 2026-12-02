package dev.kevin.kevcadran.game

import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.campaign.Daily
import dev.kevin.kevcadran.domain.campaign.Feature
import dev.kevin.kevcadran.domain.campaign.Lesson
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.LossReason
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.session.GameSession
import dev.kevin.kevcadran.domain.session.Hint
import dev.kevin.kevcadran.domain.session.Hints
import dev.kevin.kevcadran.domain.session.SavedRun
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.domain.solver.Verdict
import dev.kevin.kevcadran.domain.usecase.ObserveProgressUseCase
import dev.kevin.kevcadran.domain.usecase.RecordDailyWinUseCase
import dev.kevin.kevcadran.domain.usecase.RecordWinUseCase
import dev.kevin.kevcadran.domain.usecase.SaveDailyRunUseCase
import dev.kevin.kevcadran.domain.usecase.SaveRunUseCase
import dev.kevin.kevcadran.scene.Cue
import dev.kevin.kevcadran.scene.CueKind
import dev.kevin.kevcadran.scene.DialScene
import dev.kevin.kevcadran.scene.Timing
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Ce dont une partie a besoin, fourni par l'appli. */
class GameDeps(
    val observeProgress: ObserveProgressUseCase,
    val saveRun: SaveRunUseCase,
    val saveDailyRun: SaveDailyRunUseCase,
    val recordWin: RecordWinUseCase,
    val recordDailyWin: RecordDailyWinUseCase,
    val feedback: BoardFeedback,
    val timing: Timing,
    /** Horloge monotone en millisecondes, partagée avec l'écran qui dessine la scène. */
    val clock: () -> Long,
    /** Fil de calcul : génération des coffres et solveur en largeur, jamais sur le fil principal. */
    val solver: CoroutineDispatcher,
)

/**
 * Le déroulé d'une partie, en Kotlin pur : il prépare le coffre hors du fil principal, applique les
 * gestes aux règles, programme la scène animée et les sons, sauvegarde à chaque coup, signale les
 * impasses et présente victoire ou échec une fois les animations finies.
 */
class GameController(
    val mode: GameMode,
    private val deps: GameDeps,
    private val scope: CoroutineScope,
) {
    private lateinit var session: GameSession
    private lateinit var scene: DialScene
    private val mutable = MutableStateFlow(GameUiState(mode, lesson = lesson(), upcoming = upcoming()))
    private var blockedStamp = 0
    private var outcome: Job? = null
    private val sounds = ArrayList<Job>()

    val state: StateFlow<GameUiState> = mutable.asStateFlow()

    private val ready: Boolean get() = mutable.value.game != null

    init {
        val progress = deps.observeProgress().value
        val saved: SavedRun? =
            when (mode) {
                is GameMode.Route -> progress.run.takeIf { mode.number == progress.level }
                is GameMode.Daily -> progress.daily.run.takeIf { progress.daily.runDay == mode.day }
            }
        scope.launch {
            val prepared = withContext(deps.solver) { prepare(saved ?: SavedRun()) }
            session = prepared
            scene = DialScene(prepared.level, deps.timing).also { it.reset(prepared.state) }
            mutable.update { snapshot(it).copy(scene = scene) }
            if (session.state.status == Status.LOST) mutable.update { it.copy(overlay = lostOverlay()) }
            analyse()
        }
    }

    /** Coffre, solveur en largeur et partie reprise : tout ce qui coûte se fait ici, hors du fil principal. */
    private fun prepare(saved: SavedRun): GameSession {
        val level: Level =
            when (mode) {
                is GameMode.Route -> Campaign.level(mode.number)
                is GameMode.Daily -> Daily.level(mode.day)
            }
        return GameSession(level, Solver(level), saved)
    }

    fun onEvent(event: GameEvent) {
        if (!ready) return
        when (event) {
            is GameEvent.Turned -> turn(event)
            GameEvent.Notched -> if (state.value.overlay == Overlay.None) deps.feedback.notch()
            GameEvent.UndoClicked -> undo()
            GameEvent.HintClicked -> hint()
            GameEvent.RestartClicked -> restart()
            GameEvent.PauseClicked -> if (state.value.overlay == Overlay.None) mutable.update { it.copy(overlay = Overlay.Pause) }
            GameEvent.ResumeClicked -> if (state.value.overlay == Overlay.Pause) mutable.update { it.copy(overlay = Overlay.None) }
            GameEvent.HintDismissed -> mutable.update { it.copy(hint = null) }
            GameEvent.NextClicked, GameEvent.HomeClicked -> Unit
        }
    }

    private fun turn(event: GameEvent.Turned) {
        if (state.value.overlay != Overlay.None) return
        when (val result = session.turn(event.ring, event.steps)) {
            is MoveResult.Moved -> {
                val won = result.state.status == Status.WON
                play(scene.apply(result.turn, won, deps.clock(), event.released))
                save()
                mutable.update { snapshot(it).copy(hint = null, blocked = null, deadEnd = false) }
                when (result.state.status) {
                    Status.WON -> won()
                    Status.LOST -> lost()
                    Status.PLAYING -> analyse()
                }
            }
            is MoveResult.Blocked -> {
                scene.bump(event.ring, deps.clock())
                deps.feedback.blocked()
                mutable.update { it.copy(blocked = BlockedTap(event.ring, result.by, ++blockedStamp)) }
            }
            MoveResult.Ignored -> Unit
        }
    }

    private fun undo() {
        if (!session.undo()) return
        outcome?.cancel()
        stopSounds()
        scene.reset(session.state)
        deps.feedback.undo()
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, blocked = null, deadEnd = false) }
        analyse()
    }

    private fun restart() {
        outcome?.cancel()
        stopSounds()
        session.restart()
        scene.reset(session.state)
        save()
        mutable.update { snapshot(it).copy(overlay = Overlay.None, hint = null, blocked = null, deadEnd = false) }
        analyse()
    }

    private fun hint() {
        if (state.value.overlay != Overlay.None || session.state.status != Status.PLAYING) return
        deps.feedback.hint()
        session.useHint()
        save()
        val hint = Hints.hintFor(session.state, session.solver)
        mutable.update { it.copy(hint = hint, deadEnd = it.deadEnd || hint == Hint.Undo) }
    }

    /** Le coffre peut-il encore s'ouvrir dans les coups permis ? Et quel disque montrer pendant le tutoriel ? */
    private fun analyse() {
        if (session.state.status != Status.PLAYING) return
        val teaching = lesson() != null && lesson() != Lesson.UNDO
        val solver = session.solver
        val dead = solver.verdict(session.state) == Verdict.DEAD
        val pointer = if (teaching && !dead) solver.bestMove(session.state)?.let { Pointer(it.ring, it.steps) } else null
        mutable.update { it.copy(deadEnd = dead, pointAt = pointer) }
    }

    private fun won() {
        val stars = session.stars()
        val moves = session.state.moves
        val ideal = session.level.ideal
        val overlay =
            when (mode) {
                is GameMode.Route -> {
                    deps.recordWin(mode.number, stars)
                    val onRoute = mode.number <= Campaign.LEVELS
                    Overlay.Won(
                        stars = stars,
                        title = (mode.number * TITLE_STEP + stars) % VICTORY_TITLES,
                        moves = moves,
                        ideal = ideal,
                        toChest = if (onRoute) Campaign.toNextChest(mode.number) % Campaign.STAGE else 0,
                        chest = if (onRoute && mode.number % Campaign.STAGE == 0) mode.number / Campaign.STAGE - 1 else -1,
                        unlocks = Campaign.unlockedAt(mode.number + 1),
                        streak = 0,
                    )
                }
                is GameMode.Daily -> {
                    deps.recordDailyWin(mode.day)
                    val streak =
                        deps
                            .observeProgress()
                            .value.daily.streak
                    val title = ((mode.day % VICTORY_TITLES).toInt() + stars) % VICTORY_TITLES
                    Overlay.Won(stars, title, moves, ideal, 0, -1, null, streak)
                }
            }
        conclude(overlay) { deps.feedback.win() }
    }

    private fun lost() = conclude(lostOverlay()) { deps.feedback.lose() }

    private fun lostOverlay(): Overlay = Overlay.Lost(session.state.loss ?: LossReason.OUT_OF_MOVES, session.level.maxMoves)

    /** Présente l'issue une fois les animations du dernier coup terminées. */
    private fun conclude(
        overlay: Overlay,
        cue: () -> Unit,
    ) {
        outcome?.cancel()
        outcome =
            scope.launch {
                // Victoire : on savoure la grille résolue un instant avant que la fenêtre ne la recouvre.
                delay((scene.settleAt - deps.clock()).coerceAtLeast(0) + if (overlay is Overlay.Won) deps.timing.solvedHoldMs else 0L)
                cue()
                mutable.update { it.copy(overlay = overlay) }
            }
    }

    private fun play(cues: List<Cue>) {
        if (cues.isEmpty()) return
        sounds.removeAll { it.isCompleted }
        sounds +=
            scope.launch {
                for (cue in cues) {
                    delay((cue.at - deps.clock()).coerceAtLeast(0).coerceAtMost(MAX_CUE_DELAY))
                    when (cue.kind) {
                        CueKind.TURN -> deps.feedback.turn()
                        CueKind.DRIVE -> deps.feedback.drive()
                        CueKind.ALIGN -> deps.feedback.align(cue.step)
                        CueKind.OPEN -> deps.feedback.open()
                    }
                }
            }
    }

    /** Un retour en arrière fait taire les sons encore programmés du coup annulé. */
    private fun stopSounds() {
        sounds.forEach { it.cancel() }
        sounds.clear()
    }

    private fun save() {
        val run = session.snapshot().takeIf { session.state.status != Status.WON }
        when (mode) {
            is GameMode.Route -> deps.saveRun(run)
            is GameMode.Daily -> deps.saveDailyRun(mode.day, run)
        }
    }

    private fun lesson(): Lesson? = (mode as? GameMode.Route)?.let { Campaign.lesson(it.number) }

    private fun upcoming(): Feature? {
        val number = (mode as? GameMode.Route)?.number ?: return null
        return Feature.entries.firstOrNull { it.level > number }
    }

    private fun snapshot(previous: GameUiState): GameUiState =
        previous.copy(
            game = session.state,
            canUndo = session.canUndo,
            pointAt = null,
        )

    companion object {
        /** Nombre de titres de victoire différents. */
        const val VICTORY_TITLES = 8
        private const val TITLE_STEP = 3
        private const val MAX_CUE_DELAY = 5_000L
    }
}
