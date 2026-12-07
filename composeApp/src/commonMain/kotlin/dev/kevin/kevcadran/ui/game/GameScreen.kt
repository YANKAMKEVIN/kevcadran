package dev.kevin.kevcadran.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcadran.game.GameEvent
import dev.kevin.kevcadran.game.GameMode
import dev.kevin.kevcadran.game.GameUiState
import dev.kevin.kevcadran.game.Overlay
import dev.kevin.kevcadran.presentation.game.GameViewModel
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.loading
import dev.kevin.kevcadran.ui.components.Mascot
import dev.kevin.kevcadran.ui.components.Mood
import dev.kevin.kevcadran.ui.components.ScreenBackground
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import dev.kevin.kit.ui.KeepScreenOn
import dev.kevin.kit.ui.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun GameScreen(
    mode: GameMode,
    viewModel: GameViewModel = koinViewModel { parametersOf(mode) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    KeepScreenOn()
    PlatformBackHandler(enabled = true) { viewModel.onBack() }
    GameScreenContent(state, viewModel::now, viewModel::onEvent, viewModel::starShown, viewModel::chestShown)
}

/**
 * L'écran de jeu. De haut en bas, toujours au même endroit : la barre du niveau, le bandeau de
 * conseil (hauteur fixe : le coffre ne bouge jamais), le coffre, puis les trois outils sous le pouce.
 * Tant que le coffre se prépare (hors du fil principal), Bako patiente à sa place.
 */
@Composable
fun GameScreenContent(
    state: GameUiState,
    now: () -> Long,
    onEvent: (GameEvent) -> Unit,
    onStar: (Int) -> Unit = {},
    onChest: () -> Unit = {},
) {
    val game = state.game
    val scene = state.scene
    ScreenBackground(Modifier.testTag("ecran-partie")) {
        if (game == null || scene == null) {
            Loading()
        } else {
            Column(Modifier.fillMaxSize()) {
                GameTopBar(state, game, onEvent)
                MessageStrip(state, game)
                BoardView(
                    state = state,
                    game = game,
                    scene = scene,
                    now = now,
                    onTurn = { ring, steps, released -> onEvent(GameEvent.Turned(ring, steps, released)) },
                    onNotch = { onEvent(GameEvent.Notched) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
                GameToolBar(state, game, onEvent)
            }
            when (val overlay = state.overlay) {
                Overlay.None -> Unit
                Overlay.Pause -> PauseSheet(onEvent)
                is Overlay.Won -> WinOverlay(overlay, state.mode, onEvent, onStar, onChest)
                is Overlay.Lost -> LostOverlay(overlay, state.canUndo, onEvent)
            }
        }
    }
}

/** Le coffre se prépare : Bako patiente au centre, l'écran ne reste jamais vide. */
@Composable
private fun Loading() {
    Column(
        Modifier.fillMaxSize().testTag("chargement"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Mascot(Mood.HAPPY, Modifier.size(Dimens.mascotSmall))
        Text(
            stringResource(Res.string.loading),
            style = CoffreTheme.type.bodyStrong.copy(color = CoffreColors.Ivory),
            modifier = Modifier.padding(top = Spacing.m),
        )
    }
}
