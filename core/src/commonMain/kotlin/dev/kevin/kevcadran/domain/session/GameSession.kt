package dev.kevin.kevcadran.domain.session

import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Solver

/** Partie en cours, telle qu'on la sauvegarde : les coups gardés (disque et crans) et l'aide utilisée. */
data class SavedRun(
    val moves: List<Int> = emptyList(),
    val undos: Int = 0,
    val hints: Int = 0,
) {
    companion object {
        /** Base du codage d'un coup : `disque * STEP_BASE + crans`. */
        const val STEP_BASE = 16

        fun encode(
            ring: Int,
            steps: Int,
        ): Int = ring * STEP_BASE + steps

        fun ring(code: Int): Int = code / STEP_BASE

        fun steps(code: Int): Int = code % STEP_BASE
    }
}

/**
 * Une partie sur un niveau : état courant, historique pour annuler (gratuit et illimité, même après un
 * échec), indices et étoiles. Tourner deux fois de suite le même disque ne forme qu'un coup : l'annuler
 * remet ce disque comme avant le premier geste.
 */
class GameSession(
    val level: Level,
    val solver: Solver = Solver(level),
    saved: SavedRun = SavedRun(),
) {
    private val history = ArrayList<GameState>()
    private val played = ArrayList<Int>()

    var state: GameState = Rules.initial(level)
        private set

    var undos: Int = saved.undos
        private set

    var hints: Int = saved.hints
        private set

    val canUndo: Boolean get() = history.isNotEmpty() && state.status != Status.WON

    init {
        // Une sauvegarde abîmée s'arrête au premier coup impossible : la partie reste jouable.
        for (code in saved.moves) {
            if (turn(SavedRun.ring(code), SavedRun.steps(code)) !is MoveResult.Moved) break
        }
    }

    fun turn(
        ring: Int,
        steps: Int,
    ): MoveResult {
        val before = state
        val result = Rules.turn(before, ring, steps)
        if (result !is MoveResult.Moved) return result
        val after = result.state
        when {
            after.moves > before.moves -> {
                history += before
                played += SavedRun.encode(ring, Rules.norm(steps, level.sectors))
            }
            after.moves == before.moves -> after.last?.let { played[played.lastIndex] = SavedRun.encode(it.ring, it.net) }
            else -> {
                history.removeAt(history.lastIndex)
                played.removeAt(played.lastIndex)
            }
        }
        state = after
        return result
    }

    fun undo(): Boolean {
        if (!canUndo) return false
        state = history.removeAt(history.lastIndex)
        played.removeAt(played.lastIndex)
        undos++
        return true
    }

    fun restart() {
        history.clear()
        played.clear()
        state = Rules.initial(level)
        undos = 0
        hints = 0
    }

    fun snapshot(): SavedRun = SavedRun(played.toList(), undos, hints)

    /** Compte un indice demandé (il retire la troisième étoile). */
    fun useHint() {
        hints++
    }

    /** Étoiles d'une victoire : 3 au nombre de coups idéal sans indice, 2 à un coup près (ou avec indice), 1 sinon. */
    fun stars(): Int = Stars.of(state.moves, level.ideal, hints)
}

object Stars {
    const val MAX = 3

    fun of(
        moves: Int,
        ideal: Int,
        hints: Int,
    ): Int {
        val base =
            when {
                moves <= ideal -> MAX
                moves <= ideal + 1 -> 2
                else -> 1
            }
        return if (hints > 0) minOf(base, 2) else base
    }
}
