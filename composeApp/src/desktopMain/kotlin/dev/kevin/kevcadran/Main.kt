package dev.kevin.kevcadran

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.kevin.kevcadran.di.appModules
import dev.kevin.kevcadran.presentation.AppConfig
import dev.kevin.kit.save.MemoryStore
import dev.kevin.kit.ui.NoHaptics
import dev.kevin.kit.ui.NoSounds
import dev.kevin.kit.ui.PlatformServices
import org.koin.core.context.startKoin

/** Version de bureau, pour développer l'interface sans téléphone (sauvegarde en mémoire, sans son). */
fun main() {
    startKoin {
        modules(appModules(PlatformServices(MemoryStore(), NoHaptics, NoSounds, edgeSwipeBack = false), AppConfig(version = "bureau")))
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Coffre à cadrans",
            state = rememberWindowState(width = 400.dp, height = 860.dp),
        ) { App() }
    }
}
