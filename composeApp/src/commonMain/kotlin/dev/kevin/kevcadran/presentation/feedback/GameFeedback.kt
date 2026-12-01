package dev.kevin.kevcadran.presentation.feedback

import dev.kevin.kevcadran.domain.model.GameSettings
import dev.kevin.kevcadran.game.BoardFeedback
import dev.kevin.kit.ui.Haptics
import dev.kevin.kit.ui.SoundPlayer

/** Noms des sons de la banque (synthétisés par `outils/sons.py`). */
object Sounds {
    /** Une note par disque qui s'aligne, du centre vers le bord (gamme montante). */
    const val ALIGN_STEPS = 5
    const val MUSIC = "musique"
    const val TURN = "tour"
    const val NOTCH = "cran"
    const val DRIVE = "entraine"
    const val OPEN = "ouverture"
    const val BLOCKED = "bloque"
    const val UNDO = "annuler"
    const val HINT = "indice"
    const val UI = "interface"
    const val VICTORY = "victoire"
    const val DEFEAT = "echec"
    const val CHEST = "coffre"

    fun align(step: Int) = "aligne_$step"

    fun star(i: Int) = "etoile_$i"

    val ALL: List<String> =
        (0 until ALIGN_STEPS).map(::align) +
            listOf(MUSIC, TURN, NOTCH, DRIVE, OPEN, BLOCKED, UNDO, HINT, UI, VICTORY, DEFEAT, CHEST) +
            (0..2).map(::star)
}

/** Sons et vibrations du jeu, selon les réglages du joueur. */
class GameFeedback(
    private val sounds: SoundPlayer,
    private val haptics: Haptics,
    private val settings: () -> GameSettings,
) : BoardFeedback {
    private val sfx: Float get() = settings().sfx.toFloat()
    private val hapticsOn: Boolean get() = settings().haptics

    override fun turn() {
        sounds.play(Sounds.TURN, sfx)
        if (hapticsOn) haptics.click()
    }

    /** Chaque cran passé sous le doigt : un déclic léger, comme une molette de coffre. */
    override fun notch() {
        sounds.play(Sounds.NOTCH, sfx * NOTCH_VOLUME)
        if (hapticsOn) haptics.tick()
    }

    override fun drive() {
        sounds.play(Sounds.DRIVE, sfx)
    }

    /** Chaque disque aligné joue sa note : le coffre monte la gamme jusqu'à s'ouvrir. */
    override fun align(ring: Int) {
        sounds.play(Sounds.align(ring.coerceIn(0, Sounds.ALIGN_STEPS - 1)), sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun open() {
        sounds.play(Sounds.OPEN, sfx)
        if (hapticsOn) haptics.thud(OPEN_THUD)
    }

    override fun blocked() {
        sounds.play(Sounds.BLOCKED, sfx)
        if (hapticsOn) haptics.thud(BLOCKED_THUD)
    }

    override fun undo() {
        sounds.play(Sounds.UNDO, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun hint() {
        sounds.play(Sounds.HINT, sfx)
        if (hapticsOn) haptics.tick()
    }

    override fun win() {
        sounds.play(Sounds.VICTORY, sfx)
        if (hapticsOn) haptics.success()
    }

    override fun lose() {
        sounds.play(Sounds.DEFEAT, sfx)
        if (hapticsOn) haptics.failure()
    }

    fun ui() {
        sounds.play(Sounds.UI, sfx)
        if (hapticsOn) haptics.tick()
    }

    fun star(i: Int) {
        sounds.play(Sounds.star(i.coerceIn(0, 2)), sfx)
        if (hapticsOn) haptics.click()
    }

    fun chest() {
        sounds.play(Sounds.CHEST, sfx)
        if (hapticsOn) haptics.success()
    }

    /** Musique d'ambiance (coupée si le volume est nul). */
    fun music() {
        val v = settings().music.toFloat()
        if (v <= 0f) sounds.stopLoop() else sounds.loop(Sounds.MUSIC, v)
    }

    fun suspend(background: Boolean) = sounds.suspendAll(background)

    private companion object {
        const val OPEN_THUD = 0.5f
        const val NOTCH_VOLUME = 0.6f
        const val BLOCKED_THUD = 0.8f
    }
}
