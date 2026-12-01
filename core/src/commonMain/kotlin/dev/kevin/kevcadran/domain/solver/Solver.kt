package dev.kevin.kevcadran.domain.solver

import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.rules.Rules

enum class Verdict { WINNABLE, DEAD }

/** Un coup : tourner [ring] de [steps] crans (signé, le plus court). */
data class Move(
    val ring: Int,
    val steps: Int,
)

/** Verdict, et une suite de coups optimale si le coffre peut encore s'ouvrir dans les coups permis. */
data class Solution(
    val verdict: Verdict,
    val moves: List<Move> = emptyList(),
)

/**
 * Solveur en largeur. Les rotations des disques forment au plus 8⁵ = 32 768 positions : un parcours
 * en largeur depuis la combinaison donne, pour chaque position, le nombre de coups idéal pour ouvrir
 * le coffre (un coup = un disque tourné d'autant de crans qu'on veut). Chaque coup a son inverse,
 * donc la distance depuis la combinaison est aussi la distance vers elle.
 */
class Solver(
    val level: Level,
) {
    private val sectors = level.sectors
    private val count = level.rings.size
    private val distances: IntArray

    /** La combinaison : la rotation de chaque disque qui l'aligne. */
    val goal: List<Int> = level.rings.indices.map { ring -> (0 until sectors).first { Rules.isAligned(level, ring, it) } }

    init {
        var size = 1
        repeat(count) { size *= sectors }
        distances = IntArray(size) { UNREACHED }
        val start = encode(goal)
        distances[start] = 0
        val queue = IntArray(size)
        var head = 0
        var tail = 0
        queue[tail++] = start
        val digits = IntArray(count)
        val handles = level.rings.indices.filter { level.rings[it].handle }
        while (head < tail) {
            val code = queue[head++]
            decodeInto(code, digits)
            for (ring in handles) {
                val effect = Rules.effect(level, ring)
                for (k in 1 until sectors) {
                    var next = 0
                    var unit = 1
                    for (i in 0 until count) {
                        var d = digits[i]
                        effect.forEach { if (it.ring == i) d += it.steps * k }
                        next += Rules.norm(d, sectors) * unit
                        unit *= sectors
                    }
                    if (distances[next] == UNREACHED) {
                        distances[next] = distances[code] + 1
                        queue[tail++] = next
                    }
                }
            }
        }
    }

    /** Nombre de positions atteignables depuis la combinaison. */
    val reachable: Int get() = distances.count { it != UNREACHED }

    /** Coups idéaux pour ouvrir le coffre depuis [rotations], ou -1 si c'est impossible. */
    fun distance(rotations: List<Int>): Int = distances[encode(rotations)]

    /** Toutes les positions à exactement [d] coups de la combinaison. */
    fun positionsAt(d: Int): List<List<Int>> = distances.indices.filter { distances[it] == d }.map { decode(it) }

    /**
     * Coups encore nécessaires depuis [state], en comptant que retourner le dernier disque est gratuit.
     * Renvoie -1 si le coffre ne peut plus s'ouvrir.
     */
    fun remaining(state: GameState): Int {
        if (state.status == Status.WON) return 0
        var best = distance(state.rotations)
        val last = state.last ?: return best
        for (k in 1 until sectors) {
            val d = distance(Rules.apply(level, state.rotations, last.ring, k))
            if (d >= 0 && (best < 0 || d < best)) best = d
        }
        return best
    }

    fun verdict(state: GameState): Verdict {
        if (state.status == Status.WON) return Verdict.WINNABLE
        if (state.status == Status.LOST) return Verdict.DEAD
        val need = remaining(state)
        return if (need >= 0 && need <= state.movesLeft) Verdict.WINNABLE else Verdict.DEAD
    }

    /** Une suite de coups optimale depuis [state] (vide si la partie est gagnée ou perdue d'avance). */
    fun solve(state: GameState): Solution {
        val verdict = verdict(state)
        if (verdict == Verdict.DEAD || state.status != Status.PLAYING) return Solution(verdict)
        val moves = ArrayList<Move>()
        var rotations = state.rotations
        val first = bestMove(state) ?: return Solution(verdict)
        moves += first
        rotations = Rules.apply(level, rotations, first.ring, first.steps)
        while (distance(rotations) > 0) {
            val move = descend(rotations, distance(rotations)) ?: break
            moves += move
            rotations = Rules.apply(level, rotations, move.ring, move.steps)
        }
        return Solution(verdict, moves)
    }

    /** Le meilleur coup depuis [state] : il rapproche de la combinaison et aligne le plus de disques possible. */
    fun bestMove(state: GameState): Move? {
        if (state.status != Status.PLAYING) return null
        val need = remaining(state)
        if (need < 0) return null
        val last = state.last
        // Retoucher le dernier disque est gratuit : c'est le bon geste s'il fait gagner un coup.
        if (last != null && need < distance(state.rotations)) {
            return candidates(state.rotations, listOf(last.ring)).filter { distance(it.second) == need }.maxWithOrNull(order)?.first
        }
        return descend(state.rotations, need)
    }

    private fun descend(
        rotations: List<Int>,
        need: Int,
    ): Move? =
        candidates(rotations, level.rings.indices.filter { level.rings[it].handle })
            .filter { distance(it.second) == need - 1 }
            .maxWithOrNull(order)
            ?.first

    private fun candidates(
        rotations: List<Int>,
        rings: List<Int>,
    ): List<Pair<Move, List<Int>>> =
        rings.flatMap { ring ->
            (1 until sectors).map { k ->
                val move = Move(ring, Rules.shortest(k, sectors))
                move to Rules.apply(level, rotations, ring, k)
            }
        }

    /** Préférer le coup qui aligne le plus de disques, puis le plus court, puis le disque le plus extérieur. */
    private val order: Comparator<Pair<Move, List<Int>>> =
        compareBy<Pair<Move, List<Int>>> { (_, r) -> r.withIndex().count { (i, v) -> Rules.isAligned(level, i, v) } }
            .thenBy { -kotlin.math.abs(it.first.steps) }
            .thenBy { it.first.steps }
            .thenBy { it.first.ring }

    private fun encode(rotations: List<Int>): Int {
        var code = 0
        var unit = 1
        for (r in rotations) {
            code += Rules.norm(r, sectors) * unit
            unit *= sectors
        }
        return code
    }

    private fun decodeInto(
        code: Int,
        out: IntArray,
    ) {
        var c = code
        for (i in 0 until count) {
            out[i] = c % sectors
            c /= sectors
        }
    }

    private fun decode(code: Int): List<Int> = IntArray(count).also { decodeInto(code, it) }.toList()

    private companion object {
        const val UNREACHED = -1
    }
}
