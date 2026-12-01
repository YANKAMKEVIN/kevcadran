package dev.kevin.kevcadran.domain.rules

import dev.kevin.kevcadran.domain.model.Blocker
import dev.kevin.kevcadran.domain.model.Driven
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.LastTurn
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.LossReason
import dev.kevin.kevcadran.domain.model.MoveResult
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.domain.model.Turn

/**
 * Règles du coffre à cadrans.
 *  - Tourner un disque d'un ou plusieurs crans tourne aussi, du même nombre de crans, chaque disque
 *    qu'il entraîne par un lien (dans le sens inverse pour un lien croisé). Un disque grippé ne se
 *    tourne pas à la main.
 *  - Tourner deux fois de suite le même disque ne compte qu'un coup.
 *  - Le coffre s'ouvre quand, sur chaque rayon, tous les disques montrent le symbole du rayon.
 *  - Perdu quand le ressort est à bout (coups permis épuisés) et que le dernier disque ne peut plus suffire.
 */
object Rules {
    fun norm(
        value: Int,
        sectors: Int,
    ): Int = ((value % sectors) + sectors) % sectors

    /** Nombre de crans signé le plus court équivalent à [value] : dans ]-secteurs/2, secteurs/2]. */
    fun shortest(
        value: Int,
        sectors: Int,
    ): Int {
        val n = norm(value, sectors)
        return if (n > sectors / 2) n - sectors else n
    }

    fun initial(level: Level): GameState {
        val rotations = level.start.map { norm(it, level.sectors) }
        val start = GameState(level, rotations, 0, null, Status.PLAYING)
        return if (solved(level, rotations)) start.copy(status = Status.WON) else start
    }

    /** Symbole que le disque [ring], tourné de [rotation] crans, montre à la position [position]. */
    fun symbolAt(
        level: Level,
        ring: Int,
        rotation: Int,
        position: Int,
    ): Sym = level.rings[ring].symbols[norm(position - rotation, level.sectors)]

    fun isAligned(
        level: Level,
        ring: Int,
        rotation: Int,
    ): Boolean = level.rays.all { symbolAt(level, ring, rotation, it.position) == it.symbol }

    fun aligned(state: GameState): List<Boolean> = state.rotations.mapIndexed { i, r -> isAligned(state.level, i, r) }

    fun solved(
        level: Level,
        rotations: List<Int>,
    ): Boolean = rotations.withIndex().all { (i, r) -> isAligned(level, i, r) }

    /** Disques qui bougent quand on tourne [ring] d'un cran : lui-même (+1) puis ceux qu'il entraîne (±1). */
    fun effect(
        level: Level,
        ring: Int,
    ): List<Driven> = listOf(Driven(ring, 1)) + level.links.filter { it.from == ring }.map { Driven(it.to, it.sign) }

    /** Rotations après avoir tourné [ring] de [steps] crans. */
    fun apply(
        level: Level,
        rotations: List<Int>,
        ring: Int,
        steps: Int,
    ): List<Int> {
        val next = rotations.toMutableList()
        effect(level, ring).forEach { next[it.ring] = norm(next[it.ring] + it.steps * steps, level.sectors) }
        return next
    }

    /** Ce qui empêche de tourner [ring] maintenant, ou `null`. */
    fun blocker(
        state: GameState,
        ring: Int,
    ): Blocker? =
        when {
            !state.level.rings[ring].handle -> Blocker.NO_HANDLE
            state.moves >= state.level.maxMoves && state.last?.ring != ring -> Blocker.NO_MOVES_LEFT
            else -> null
        }

    /** Le joueur tourne le disque [ring] de [steps] crans (positif : sens des aiguilles d'une montre). */
    fun turn(
        state: GameState,
        ring: Int,
        steps: Int,
    ): MoveResult {
        val level = state.level
        if (state.status != Status.PLAYING || ring !in level.rings.indices || norm(steps, level.sectors) == 0) return MoveResult.Ignored
        blocker(state, ring)?.let { return MoveResult.Blocked(ring, it) }
        val before = aligned(state)
        val rotations = apply(level, state.rotations, ring, steps)
        val last = state.last
        val (moves, nextLast) =
            if (last != null && last.ring == ring) {
                val net = norm(last.net + steps, level.sectors)
                if (net == 0) state.moves - 1 to null else state.moves to LastTurn(ring, net)
            } else {
                state.moves + 1 to LastTurn(ring, norm(steps, level.sectors))
            }
        val next = conclude(GameState(level, rotations, moves, nextLast, Status.PLAYING))
        val after = aligned(next)
        val driven = level.links.filter { it.from == ring }.map { Driven(it.to, it.sign * steps) }
        val newly = after.indices.filter { after[it] && !before[it] }
        return MoveResult.Moved(next, Turn(ring, steps, driven, newly))
    }

    private fun conclude(state: GameState): GameState =
        when {
            solved(state.level, state.rotations) -> state.copy(status = Status.WON)
            state.moves >= state.level.maxMoves && !canFinish(state) -> state.copy(status = Status.LOST, loss = LossReason.OUT_OF_MOVES)
            else -> state
        }

    /** Vrai si retourner le dernier disque (sans coût) peut encore ouvrir le coffre. */
    fun canFinish(state: GameState): Boolean {
        val ring = state.last?.ring ?: return false
        return (1 until state.level.sectors).any { solved(state.level, apply(state.level, state.rotations, ring, it)) }
    }

    /**
     * Un niveau est cohérent si tout a la bonne taille, si chaque lien relie deux disques distincts une
     * seule fois, et si chaque disque ne s'aligne que dans une seule rotation (le coffre n'a qu'une combinaison).
     */
    fun validate(level: Level): String? {
        val s = level.sectors
        val pairs = level.links.map { it.from to it.to }
        return when {
            s !in Level.MIN_SECTORS..Level.MAX_SECTORS -> "Nombre de secteurs invalide"
            level.rings.isEmpty() || level.rings.size > Level.MAX_RINGS -> "Nombre de disques invalide"
            level.rings.any { it.symbols.size != s } -> "Disque de mauvaise taille"
            level.start.size != level.rings.size -> "Rotations de départ incomplètes"
            level.rays.isEmpty() || level.rays.any { it.position !in 0 until s } -> "Rayons invalides"
            level.rays
                .map { it.position }
                .toSet()
                .size != level.rays.size -> "Deux rayons au même endroit"
            level.links.any { it.from !in level.rings.indices || it.to !in level.rings.indices || it.from == it.to } -> "Lien invalide"
            pairs.toSet().size != pairs.size -> "Lien en double"
            level.rings.indices.any { ring -> (0 until s).count { isAligned(level, ring, it) } != 1 } -> "Combinaison ambiguë"
            level.maxMoves < level.ideal || level.ideal < 0 -> "Coups permis insuffisants"
            else -> null
        }
    }
}
