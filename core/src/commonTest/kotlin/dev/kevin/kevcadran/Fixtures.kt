package dev.kevin.kevcadran

import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Link
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Progress
import dev.kevin.kevcadran.domain.model.Ray
import dev.kevin.kevcadran.domain.model.Ring
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.domain.repository.ProgressRepository
import dev.kevin.kevcadran.domain.rules.Rules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Progression en mémoire pour les tests ; [fail] simule un stockage plein. */
class FakeProgressRepository(
    start: Progress = Progress(),
    var fail: Boolean = false,
) : ProgressRepository {
    private val state = MutableStateFlow(start)
    override val progress: StateFlow<Progress> = state

    override fun update(transform: (Progress) -> Progress): Boolean {
        state.value = transform(state.value).let { it.copy(writes = it.writes + 1) }
        return !fail
    }

    override fun reset() {
        state.value = Progress()
    }
}

/** Un disque écrit avec les codes des symboles (« SLCFLC »), grippé si [handle] est faux. */
fun ring(
    codes: String,
    handle: Boolean = true,
) = Ring(codes.map { requireNotNull(Sym.of(it)) }, handle)

/**
 * Trois disques de six secteurs, soleil en haut à la rotation 0. Le disque 2 entraîne le 1 (même sens),
 * le 1 entraîne le 0 à l'envers. Départ : (1, 5, 5), idéal 2 (disque 2 de +1, puis disque 0 de -1).
 */
val TRIO =
    Level(
        sectors = 6,
        rings = listOf(ring("SLFCLF"), ring("SCLFCL"), ring("SFCLFC")),
        rays = listOf(Ray(0, Sym.SOLEIL)),
        links = listOf(Link(2, 1), Link(1, 0, reverse = true)),
        start = listOf(1, 5, 5),
        ideal = 2,
        maxMoves = 3,
    )

fun GameState.play(vararg moves: Pair<Int, Int>): GameState =
    moves.fold(this) { s, (ring, steps) -> (Rules.turn(s, ring, steps) as MoveResult.Moved).state }
