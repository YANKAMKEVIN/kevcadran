package dev.kevin.kevcadran.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : ivoire, encre café, laiton pour la mécanique, bleu roi pour agir ; Material 3 pour les composants système. */
@Composable
fun CoffreTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = CoffreColors.Action,
            onPrimary = CoffreColors.White,
            secondary = CoffreColors.Sun,
            onSecondary = CoffreColors.Ink,
            background = CoffreColors.Sand,
            onBackground = CoffreColors.Ink,
            surface = CoffreColors.Paper,
            onSurface = CoffreColors.Ink,
            surfaceVariant = CoffreColors.SandDeep,
            onSurfaceVariant = CoffreColors.InkSoft,
            outline = CoffreColors.SandLine,
            error = CoffreColors.Danger,
        )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(LocalCoffreTypography provides coffreTypography(), content = content)
    }
}

/** Accès court aux styles du jeu : `CoffreTheme.type.title`. */
object CoffreTheme {
    val type: CoffreTypography
        @Composable @ReadOnlyComposable
        get() = LocalCoffreTypography.current
}
