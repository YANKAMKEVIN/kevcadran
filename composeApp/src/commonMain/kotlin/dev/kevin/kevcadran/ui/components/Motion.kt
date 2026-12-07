package dev.kevin.kevcadran.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.delay

/** Faux pendant les parcours automatisés : aucune animation sans fin, l'écran est au repos tout de suite. */
val LocalAnimated = staticCompositionLocalOf { true }

/**
 * Battement sans fin entre 0 et 1 (aller-retour), pour attirer l'œil sur ce qu'il faut toucher.
 * Reste à [rest] quand il est inactif ou que les animations sont coupées.
 */
@Composable
fun pulse(
    active: Boolean,
    periodMs: Int = PULSE_MS,
    rest: Float = 0f,
): State<Float> {
    if (!active || !LocalAnimated.current) return remember(rest) { mutableFloatStateOf(rest) }
    return rememberInfiniteTransition(label = "battement").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Reverse),
        label = "battement",
    )
}

/**
 * Le mouvement signature du coffre : la molette cranote d'un chiffre au repos. Toutes les
 * [Crank.PAUSE_MS], elle avance d'un cran ([Crank.NOTCH_DEGREES]) en [Crank.STEP_MS] ; entre deux crans,
 * rien ne bouge et rien ne se redessine (une attente, pas une animation). Angle fixe à 0 quand les
 * animations sont coupées ([LocalAnimated]).
 */
@Composable
fun restingCrank(): State<Float> {
    val angle = remember { Animatable(0f) }
    val animated = LocalAnimated.current
    LaunchedEffect(animated) {
        if (!animated) return@LaunchedEffect
        var notch = 0
        while (true) {
            delay(Crank.PAUSE_MS)
            notch++
            angle.animateTo(Crank.angle(notch), tween(Crank.STEP_MS.toInt(), easing = FastOutSlowInEasing))
        }
    }
    return angle.asState()
}

/** Le calendrier de la molette au repos (pur, testé). */
object Crank {
    /** Douze crans par tour, comme les chiffres d'un cadran de coffre. */
    const val NOTCHES = 12
    const val NOTCH_DEGREES = 360f / NOTCHES
    const val PAUSE_MS = 4_200L
    const val STEP_MS = 260L

    /** Angle de la molette après [notch] crans (le tour complet ne fait pas reculer l'aiguille). */
    fun angle(notch: Int): Float = notch * NOTCH_DEGREES

    /** Part du temps où la molette ne bouge pas : l'écran est au repos l'essentiel du temps. */
    val stillShare: Float get() = PAUSE_MS.toFloat() / (PAUSE_MS + STEP_MS)
}

private const val PULSE_MS = 700
