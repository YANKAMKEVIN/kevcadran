package dev.kevin.kevcadran.domain.model

enum class Status { PLAYING, WON, LOST }

/** Pourquoi la partie est perdue : le ressort du coffre est à bout. */
enum class LossReason { OUT_OF_MOVES, }

/** Le dernier disque tourné et de combien (en crans, 1..secteurs-1) : le retourner ne coûte pas de coup. */
data class LastTurn(
    val ring: Int,
    val net: Int,
)

/**
 * État d'une partie : la rotation de chaque disque (en crans, 0..secteurs-1), le nombre de coups
 * joués et le dernier disque tourné.
 */
data class GameState(
    val level: Level,
    val rotations: List<Int>,
    val moves: Int,
    val last: LastTurn?,
    val status: Status,
    val loss: LossReason? = null,
) {
    val movesLeft: Int get() = (level.maxMoves - moves).coerceAtLeast(0)
}

/** Ce qui empêche de tourner un disque. */
enum class Blocker {
    /** Disque grippé : il ne bouge que par un lien. */
    NO_HANDLE,

    /** Plus de coup : seul le dernier disque tourné peut encore bouger. */
    NO_MOVES_LEFT,
}

/** Un disque entraîné par un lien, et de combien (signé, comme le geste). */
data class Driven(
    val ring: Int,
    val steps: Int,
)

/** Un coup joué : le disque tourné (crans signés, comme le geste), ceux qu'il entraîne, et ceux qui viennent de s'aligner. */
data class Turn(
    val ring: Int,
    val steps: Int,
    val driven: List<Driven>,
    val aligned: List<Int>,
)

sealed interface MoveResult {
    data class Moved(
        val state: GameState,
        val turn: Turn,
    ) : MoveResult

    data class Blocked(
        val ring: Int,
        val by: Blocker,
    ) : MoveResult

    /** Geste sans objet (partie finie, zéro cran, disque inconnu). */
    data object Ignored : MoveResult
}
