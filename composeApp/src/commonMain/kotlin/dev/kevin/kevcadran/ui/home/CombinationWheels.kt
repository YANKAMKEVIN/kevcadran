package dev.kevin.kevcadran.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import dev.kevin.kevcadran.ui.components.LocalAnimated
import dev.kevin.kevcadran.ui.components.Plate
import dev.kevin.kevcadran.ui.components.drawPlate
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import kotlin.math.abs
import kotlin.math.floor

/**
 * La combinaison du coffre en cours : des molettes d'acier où les chiffres sont frappés en ivoire, le
 * numéro du prochain niveau sous les index de laiton. À l'ouverture de l'accueil, chaque molette roule
 * jusqu'à son chiffre, l'une après l'autre (une seule fois ; immobile quand les animations sont coupées).
 * [label] est ce qu'entendent les lecteurs d'écran (« Niveau 3 »).
 */
@Composable
fun CombinationWheels(
    number: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    val digits = Combination.digits(number)
    // Un nombre se lit de gauche à droite, même en arabe ou en ourdou.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { Wheels(digits, label, modifier) }
}

@Composable
private fun Wheels(
    digits: List<Int>,
    label: String,
    modifier: Modifier,
) {
    Row(
        modifier
            .clearAndSetSemantics { contentDescription = label }
            .drawBehind { drawPlate(Plate.IRON, cut = Dimens.plateCutSmall.toPx()) }
            .padding(horizontal = Spacing.s, vertical = Spacing.s)
            .padding(bottom = Dimens.plateDrop),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        digits.forEachIndexed { i, digit -> Wheel(digit, i) }
    }
}

/** Une molette : le tambour, ses chiffres (celui du milieu net, les voisins qui fuient), deux index de laiton. */
@Composable
private fun Wheel(
    digit: Int,
    index: Int,
) {
    val animated = LocalAnimated.current
    val position = remember { Animatable(if (animated) Combination.start(digit, index).toFloat() else digit.toFloat()) }
    LaunchedEffect(digit, animated) {
        if (animated) {
            position.animateTo(digit.toFloat(), tween(Combination.rollMs(index), easing = FastOutSlowInEasing))
        } else {
            position.snapTo(digit.toFloat())
        }
    }
    val measurer = rememberTextMeasurer()
    val style = CoffreTheme.type.digits
    val glyphs = remember(measurer, style) { (0..9).map { measurer.measure(it.toString(), style) } }
    Canvas(Modifier.size(Dimens.wheelWidth, Dimens.wheelHeight)) { drawWheel(position.value, glyphs) }
}

private fun DrawScope.drawWheel(
    position: Float,
    glyphs: List<TextLayoutResult>,
) {
    drawRect(Brush.verticalGradient(DRUM))
    val pitch = size.height * PITCH
    val base = floor(position).toInt()
    clipRect {
        for (k in base - 1..base + 2) {
            val glyph = glyphs[((k % DIGITS) + DIGITS) % DIGITS]
            val y = size.height / 2 + (k - position) * pitch
            val fade = 1f - abs(y - size.height / 2) / (size.height / 2)
            if (fade <= 0f) continue
            val topLeft = Offset((size.width - glyph.size.width) / 2, y - glyph.size.height / 2)
            drawText(glyph, color = SHADOW, topLeft = topLeft + Offset(0f, 1.5f), alpha = fade)
            drawText(glyph, topLeft = topLeft, alpha = fade)
        }
    }
    // Les index de laiton, de part et d'autre du chiffre lu.
    val tick = Size(size.width * INDEX, Dimens.plateBevel.toPx() * 2)
    drawRect(CoffreColors.BrassFace, Offset(0f, (size.height - tick.height) / 2), tick)
    drawRect(CoffreColors.BrassFace, Offset(size.width - tick.width, (size.height - tick.height) / 2), tick)
}

/** Les chiffres de la combinaison et le roulement des molettes (pur, testé). */
object Combination {
    /** Au moins trois molettes ; plus si le numéro l'exige. */
    const val MIN_WHEELS = 3
    private const val ROLL_BASE = 6
    private const val ROLL_EACH = 3
    private const val ROLL_MS = 650
    private const val ROLL_MS_EACH = 220

    fun digits(number: Int): List<Int> =
        number
            .coerceAtLeast(0)
            .toString()
            .padStart(MIN_WHEELS, '0')
            .map { it - '0' }

    /** D'où part la molette [index] : quelques chiffres plus haut, et plus loin pour celles de droite. */
    fun start(
        digit: Int,
        index: Int,
    ): Int = digit - ROLL_BASE - index * ROLL_EACH

    fun rollMs(index: Int): Int = ROLL_MS + index * ROLL_MS_EACH

    /** Le temps au bout duquel toutes les molettes sont arrêtées. */
    fun settledMs(wheels: Int): Int = rollMs(wheels - 1)
}

private val SHADOW = Color(0xCC000000)
private val DRUM = listOf(Color(0xFF060606), Color(0xFF2E2C2A), Color(0xFF3A3734), Color(0xFF2E2C2A), Color(0xFF060606))
private const val DIGITS = 10
private const val PITCH = 0.46f
private const val INDEX = 0.1f
