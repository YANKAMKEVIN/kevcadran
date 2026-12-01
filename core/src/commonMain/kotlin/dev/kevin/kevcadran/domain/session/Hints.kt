package dev.kevin.kevcadran.domain.session

import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kevcadran.domain.solver.Verdict

/** Pourquoi l'indice propose ce disque : c'est ce qui apprend à jouer. */
enum class HintReason {
    /** Ce disque s'aligne d'un coup, sans déranger les autres. */
    ALIGNS,

    /** Ce disque et ceux qu'il entraîne s'alignent ensemble : un seul coup pour plusieurs. */
    ALIGNS_SEVERAL,

    /** Il entraîne d'autres disques : le régler d'abord laisse moins à corriger ensuite. */
    SETS_UP,

    /** Le dernier disque tourné peut encore bouger sans coûter de coup. */
    FREE_FIX,
}

/** Un indice qui s'explique sans jouer à la place du joueur. */
sealed interface Hint {
    data class Play(
        val ring: Int,
        /** Crans conseillés (signé : positif dans le sens des aiguilles d'une montre). */
        val steps: Int,
        val reason: HintReason,
        /** Disques que ce coup entraîne. */
        val drives: List<Int>,
    ) : Hint

    /** Le coffre ne peut plus s'ouvrir dans les coups permis : il faut revenir en arrière. */
    data object Undo : Hint

    /** Rien à conseiller (partie finie). */
    data object None : Hint
}

object Hints {
    /** Indice pour la position [state] : calcul pur, utilisable hors du fil principal. */
    fun hintFor(
        state: GameState,
        solver: Solver,
    ): Hint {
        if (state.status != Status.PLAYING) return Hint.None
        if (solver.verdict(state) == Verdict.DEAD) return Hint.Undo
        val move = solver.bestMove(state) ?: return Hint.None
        val level = state.level
        val before = Rules.aligned(state)
        val after = Rules.apply(level, state.rotations, move.ring, move.steps)
        val newly = after.indices.count { Rules.isAligned(level, it, after[it]) && !before[it] }
        val free = state.last?.ring == move.ring && solver.remaining(state) < solver.distance(state.rotations)
        val reason =
            when {
                free -> HintReason.FREE_FIX
                newly >= 2 -> HintReason.ALIGNS_SEVERAL
                Rules.isAligned(level, move.ring, after[move.ring]) -> HintReason.ALIGNS
                else -> HintReason.SETS_UP
            }
        val drives = level.links.filter { it.from == move.ring }.map { it.to }
        return Hint.Play(move.ring, move.steps, reason, drives)
    }
}
