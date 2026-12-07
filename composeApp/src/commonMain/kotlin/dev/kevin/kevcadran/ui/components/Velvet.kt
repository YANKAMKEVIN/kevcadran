package dev.kevin.kevcadran.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.Dimens
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Fond de tous les écrans : le velours bordeaux du fond du coffre, contenu dans la zone sûre. */
@Composable
fun ScreenBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        VelvetLining(Modifier.matchParentSize())
        Box(Modifier.fillMaxSize().safeDrawingPadding(), content = content)
    }
}

/**
 * Le velours qui tapisse le coffre : plus clair sous la lampe (au tiers haut), un lustre de fils couchés
 * en biais, les coins dans l'ombre. Dessiné une fois sur son propre calque : il ne se redessine pas quand
 * l'écran s'anime par-dessus.
 */
@Composable
fun VelvetLining(modifier: Modifier = Modifier) {
    Spacer(
        modifier
            .graphicsLayer()
            .drawWithCache {
                val lamp = Offset(size.width / 2, size.height * LAMP_AT)
                val reach = hypot(max(lamp.x, size.width - lamp.x), max(lamp.y, size.height - lamp.y))
                val cloth =
                    Brush.radialGradient(
                        0f to CoffreColors.VelvetLight,
                        CLOTH_MID to CoffreColors.Velvet,
                        1f to CoffreColors.VelvetDeep,
                        center = lamp,
                        radius = reach,
                    )
                val nap = napBrush(this)
                val vignette =
                    Brush.radialGradient(
                        0f to Color.Transparent,
                        VIGNETTE_FROM to Color.Transparent,
                        1f to CoffreColors.VelvetVignette,
                        center = Offset(size.width / 2, size.height / 2),
                        radius = hypot(size.width, size.height) / 2,
                    )
                onDrawBehind {
                    drawRect(cloth)
                    drawRect(nap)
                    drawRect(vignette)
                }
            },
    )
}

/** Le lustre : un petit trait clair en biais, répété en motif (une seule petite image). */
private fun napBrush(density: Density): Brush {
    val step = with(density) { Dimens.velvetNap.toPx() }.roundToInt().coerceAtLeast(2)
    val image = ImageBitmap(step, step)
    val paint = Paint().apply { color = CoffreColors.VelvetSheen }
    Canvas(image).drawLine(Offset(0f, step.toFloat()), Offset(step.toFloat(), 0f), paint)
    return ShaderBrush(ImageShader(image, TileMode.Repeated, TileMode.Repeated))
}

private const val LAMP_AT = 0.34f
private const val CLOTH_MID = 0.62f
private const val VIGNETTE_FROM = 0.5f
