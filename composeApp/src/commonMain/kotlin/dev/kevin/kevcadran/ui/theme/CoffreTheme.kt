package dev.kevin.kevcadran.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/** Thème du jeu : velours bordeaux, laiton gravé, acier noirci et ivoire ; Material 3 pour les composants système. */
@Composable
fun CoffreTheme(content: @Composable () -> Unit) {
    val scheme =
        lightColorScheme(
            primary = CoffreColors.BrassEdge,
            onPrimary = CoffreColors.Ivory,
            secondary = CoffreColors.BrassFace,
            onSecondary = CoffreColors.Iron,
            background = CoffreColors.Velvet,
            onBackground = CoffreColors.Ivory,
            surface = CoffreColors.Ivory,
            onSurface = CoffreColors.Ink,
            surfaceVariant = CoffreColors.IvoryDeep,
            onSurfaceVariant = CoffreColors.InkSoft,
            outline = CoffreColors.IvoryLine,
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
