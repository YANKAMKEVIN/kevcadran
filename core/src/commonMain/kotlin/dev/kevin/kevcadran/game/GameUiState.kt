package dev.kevin.kevcadran.game

import dev.kevin.kevcadran.domain.campaign.Feature
import dev.kevin.kevcadran.domain.campaign.Lesson
import dev.kevin.kevcadran.domain.model.Blocker
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.LossReason
import dev.kevin.kevcadran.domain.session.Hint
import dev.kevin.kevcadran.scene.DialScene

/** Ce qu'on joue : un niveau de la route, ou le coffre du jour. */
sealed interface GameMode {
    data class Route(
        val number: Int,
    ) : GameMode

    data class Daily(
        val day: Long,
    ) : GameMode
}

/** Fenêtre affichée par-dessus le plateau (le plateau ne bouge jamais). */
sealed interface Overlay {
    data object None : Overlay

    data object Pause : Overlay

    data class Won(
        val stars: Int,
        /** Numéro du titre de victoire (ils changent à chaque fois). */
        val title: Int,
        /** Coups joués et coups idéaux : la phrase de victoire nomme la performance. */
        val moves: Int,
        val ideal: Int,
        /** Niveaux restants avant le prochain coffre-trésor (route seulement). */
        val toChest: Int,
        /** Atelier dont le coffre-trésor vient de s'ouvrir, ou -1. */
        val chest: Int,
        /** Nouveauté qui arrive au niveau suivant. */
        val unlocks: Feature?,
        /** Série de jours après ce coffre du jour, ou 0 sur la route. */
        val streak: Int,
    ) : Overlay

    data class Lost(
        val reason: LossReason,
        /** Coups permis par le ressort. */
        val allowed: Int,
    ) : Overlay
}

/** Un disque qu'on ne peut pas tourner : l'écran dit pourquoi. */
data class BlockedTap(
    val ring: Int,
    val by: Blocker,
    /** Change à chaque essai, pour rejouer l'effet. */
    val stamp: Int,
)

/** Ce que montre la main du tutoriel : quel disque, et dans quel sens. */
data class Pointer(
    val ring: Int,
    val steps: Int,
)

data class GameUiState(
    val mode: GameMode,
    /** `null` tant que le coffre se prépare (génération et solveur, hors du fil principal). */
    val game: GameState? = null,
    /** La scène animée du coffre, prête en même temps que [game]. */
    val scene: DialScene? = null,
    val canUndo: Boolean = false,
    /** Le coffre ne peut plus s'ouvrir dans les coups permis : le bouton Annuler se signale. */
    val deadEnd: Boolean = false,
    val hint: Hint? = null,
    val blocked: BlockedTap? = null,
    val lesson: Lesson? = null,
    /** Disque montré par la main du tutoriel. */
    val pointAt: Pointer? = null,
    val overlay: Overlay = Overlay.None,
    /** Prochaine nouveauté de la route, annoncée sous le plateau. */
    val upcoming: Feature? = null,
)

sealed interface GameEvent {
    /** Le joueur tourne un disque de [steps] crans ; [released] est l'avance déjà montrée sous le doigt. */
    data class Turned(
        val ring: Int,
        val steps: Int,
        val released: Float = 0f,
    ) : GameEvent

    /** Le doigt vient de passer un cran pendant l'aperçu (son et vibration). */
    data object Notched : GameEvent

    data object UndoClicked : GameEvent

    data object HintClicked : GameEvent

    data object RestartClicked : GameEvent

    data object PauseClicked : GameEvent

    data object ResumeClicked : GameEvent

    data object HintDismissed : GameEvent

    /** Gérés par l'écran (navigation) : niveau suivant et retour à l'accueil. */
    data object NextClicked : GameEvent

    data object HomeClicked : GameEvent
}

/** Sons et vibrations du coffre (fournis par l'appli, muets en test). */
interface BoardFeedback {
    fun turn()

    /** Un cran passe sous le doigt. */
    fun notch()

    /** Un lien entraîne un autre disque. */
    fun drive()

    /** Le disque [ring] vient de s'aligner (chaque disque a sa note). */
    fun align(ring: Int)

    /** Les pênes se retirent : le coffre s'ouvre. */
    fun open()

    fun blocked()

    fun undo()

    fun hint()

    fun win()

    fun lose()

    object Silent : BoardFeedback {
        override fun turn() = Unit

        override fun notch() = Unit

        override fun drive() = Unit

        override fun align(ring: Int) = Unit

        override fun open() = Unit

        override fun blocked() = Unit

        override fun undo() = Unit

        override fun hint() = Unit

        override fun win() = Unit

        override fun lose() = Unit
    }
}
