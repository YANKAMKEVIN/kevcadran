package dev.kevin.kevcadran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import dev.kevin.kevcadran.ui.theme.CoffreColors

/** Humeurs de Bako, le scarabée serrurier. */
enum class Mood { HAPPY, CHEER, PROUD, SAD }

/**
 * Bako, le scarabée serrurier : carapace de laiton rivetée comme une porte de coffre, tête d'encre,
 * grands yeux, antennes qui disent l'humeur. Fier, il brandit sa clé. Dessiné en code, il reste net à
 * toutes les tailles.
 */
@Composable
fun Mascot(
    mood: Mood,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.clearAndSetSemantics {}) { drawMascot(mood) }
}

@Suppress("LongMethod", "CyclomaticComplexMethod")
private fun DrawScope.drawMascot(mood: Mood) {
    val u = size.minDimension / UNITS
    val left = (size.width - UNITS * u) / 2
    val top = (size.height - UNITS * u) / 2

    fun at(
        x: Float,
        y: Float,
    ) = Offset(left + x * u, top + y * u)

    fun line(
        color: Color,
        a: Offset,
        b: Offset,
        w: Float,
    ) = drawLine(color, a, b, w * u, StrokeCap.Round)

    // Ombre au sol.
    drawOval(CoffreColors.Shadow, at(18f, 88f), Size(64 * u, 8 * u))
    // Pattes : trois de chaque côté ; en fête, les deux de devant se lèvent.
    for (side in listOf(-1f, 1f)) {
        fun x(v: Float) = 50f + side * v
        val raised = mood == Mood.CHEER || (mood == Mood.PROUD && side > 0)
        if (raised) {
            line(CoffreColors.Ink, at(x(16f), 52f), at(x(30f), 40f), 3.4f)
            line(CoffreColors.Ink, at(x(30f), 40f), at(x(34f), 28f), 3.4f)
        } else {
            line(CoffreColors.Ink, at(x(16f), 52f), at(x(30f), 48f), 3.4f)
            line(CoffreColors.Ink, at(x(30f), 48f), at(x(36f), 56f), 3.4f)
        }
        line(CoffreColors.Ink, at(x(20f), 64f), at(x(34f), 66f), 3.4f)
        line(CoffreColors.Ink, at(x(34f), 66f), at(x(38f), 74f), 3.4f)
        line(CoffreColors.Ink, at(x(18f), 76f), at(x(30f), 84f), 3.4f)
    }
    // Carapace : deux élytres de laiton, rivetées.
    drawOval(CoffreColors.SunDeep, at(25f, 38f), Size(50 * u, 52 * u))
    drawOval(CoffreColors.Brass, at(27.5f, 40.5f), Size(45 * u, 47 * u))
    drawOval(CoffreColors.Sun.copy(alpha = 0.7f), at(32f, 46f), Size(11 * u, 6 * u))
    line(CoffreColors.SunDeep, at(50f, 44f), at(50f, 87f), 2.2f)
    for ((x, y) in listOf(39f to 60f, 61f to 60f, 41f to 75f, 59f to 75f)) {
        drawCircle(CoffreColors.SunDeep, 2.8f * u, at(x, y))
        drawCircle(CoffreColors.Sun, 1.2f * u, at(x - 0.6f, y - 0.6f))
    }
    // Antennes : dressées de joie, tombantes de tristesse.
    val tip =
        when (mood) {
            Mood.SAD -> 30f to 16f
            Mood.CHEER -> 30f to 3f
            else -> 34f to 6f
        }
    for (side in listOf(-1f, 1f)) {
        val end = at(50f + side * (50f - tip.first), tip.second)
        val antenna =
            Path().apply {
                moveTo(left + (50f + side * 5f) * u, top + 22f * u)
                quadraticTo(left + (50f + side * 6f) * u, top + 8f * u, end.x, end.y)
            }
        drawPath(antenna, CoffreColors.Ink, style = Stroke(2.6f * u, cap = StrokeCap.Round))
        drawCircle(CoffreColors.Brass, 3.4f * u, end)
    }
    // Tête d'encre.
    drawCircle(CoffreColors.Ink, 17f * u, at(50f, 34f))
    drawOval(CoffreColors.InkSoft, at(40f, 21f), Size(10 * u, 5 * u))
    // Yeux.
    val gaze =
        when (mood) {
            Mood.SAD -> Offset(0f, 1.6f * u)
            Mood.CHEER -> Offset(0f, -1.2f * u)
            else -> Offset.Zero
        }
    for (x in listOf(43f, 57f)) {
        if (mood == Mood.PROUD) {
            // Yeux mi-clos, l'air content de lui.
            val lid =
                Path().apply {
                    moveTo(left + (x - 4.5f) * u, top + 33f * u)
                    quadraticTo(left + x * u, top + 28f * u, left + (x + 4.5f) * u, top + 33f * u)
                }
            drawPath(lid, CoffreColors.Paper, style = Stroke(2.6f * u, cap = StrokeCap.Round))
        } else {
            drawCircle(CoffreColors.Paper, 5.8f * u, at(x, 32f))
            drawCircle(CoffreColors.Ink, 2.8f * u, at(x, 32.5f) + gaze)
            drawCircle(CoffreColors.White, 1f * u, at(x - 1f, 31.2f) + gaze)
        }
    }
    if (mood == Mood.SAD) {
        line(CoffreColors.Paper, at(37f, 24.5f), at(46f, 26.5f), 1.8f)
        line(CoffreColors.Paper, at(63f, 24.5f), at(54f, 26.5f), 1.8f)
    }
    // Bouche.
    val mouth = Path()
    when (mood) {
        Mood.HAPPY, Mood.PROUD -> {
            mouth.moveTo(left + 44 * u, top + 40 * u)
            mouth.quadraticTo(left + 50 * u, top + 46 * u, left + 56 * u, top + 40 * u)
            drawPath(mouth, CoffreColors.Paper, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
        Mood.CHEER -> {
            mouth.moveTo(left + 43 * u, top + 39 * u)
            mouth.quadraticTo(left + 50 * u, top + 50 * u, left + 57 * u, top + 39 * u)
            mouth.close()
            drawPath(mouth, CoffreColors.Paper)
        }
        Mood.SAD -> {
            mouth.moveTo(left + 45 * u, top + 44 * u)
            mouth.quadraticTo(left + 50 * u, top + 39 * u, left + 55 * u, top + 44 * u)
            drawPath(mouth, CoffreColors.Paper, style = Stroke(2.4f * u, cap = StrokeCap.Round))
        }
    }
    // Fier : il brandit la clé du coffre.
    if (mood == Mood.PROUD) {
        val ring = at(86f, 22f)
        drawCircle(CoffreColors.SunDeep, 6f * u, ring)
        drawCircle(CoffreColors.Brass, 4.6f * u, ring)
        drawCircle(CoffreColors.Ink, 1.8f * u, ring)
        line(CoffreColors.SunDeep, at(86f, 28f), at(86f, 44f), 3.2f)
        line(CoffreColors.SunDeep, at(86f, 38f), at(90.5f, 38f), 2.6f)
        line(CoffreColors.SunDeep, at(86f, 43f), at(90.5f, 43f), 2.6f)
    }
}

private const val UNITS = 100f
