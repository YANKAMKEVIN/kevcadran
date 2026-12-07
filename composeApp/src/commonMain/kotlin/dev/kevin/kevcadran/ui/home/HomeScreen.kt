package dev.kevin.kevcadran.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcadran.presentation.home.HomeEvent
import dev.kevin.kevcadran.presentation.home.HomeUiState
import dev.kevin.kevcadran.presentation.home.HomeViewModel
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.app_title
import dev.kevin.kevcadran.resources.game_level
import dev.kevin.kevcadran.ui.components.Mascot
import dev.kevin.kevcadran.ui.components.Mood
import dev.kevin.kevcadran.ui.components.ScreenBackground
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun HomeScreen(viewModel: HomeViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeScreenContent(state, viewModel::onEvent)
}

/**
 * L'accueil, la porte du coffre doublée de velours : en haut les étoiles et les molettes du carnet et des
 * réglages ; au milieu la plaque du fabricant, la combinaison (le numéro du prochain niveau) avec Bako à
 * côté, et la barrette de goupilles vers le prochain coffre-trésor ; sous le pouce, la plaque de laiton
 * « Composer le code ». En portrait, son haut est toujours à 73 % de la hauteur, quelle que soit la
 * langue ; en paysage, la porte passe à gauche et les commandes à droite.
 */
@Composable
fun HomeScreenContent(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    ScreenBackground(Modifier.testTag("ecran-accueil")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            if (maxWidth > maxHeight) {
                Landscape(state, onEvent, maxHeight)
            } else {
                Portrait(state, onEvent, maxHeight)
            }
        }
    }
}

@Composable
private fun Portrait(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    screen: Dp,
) {
    val buttonTop = screen * BUTTON_AT
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().height(buttonTop), horizontalAlignment = Alignment.CenterHorizontally) {
            HomeHeader(state, onEvent)
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(horizontal = Spacing.l),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.l, Alignment.CenterVertically),
            ) {
                Door(state, min(Dimens.mascotHome, screen * MASCOT_SHARE))
                Journey(state)
            }
        }
        HomeActions(
            state,
            onEvent,
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = buttonTop)
                .padding(horizontal = Spacing.l)
                .widthIn(max = Dimens.menuMaxWidth),
        )
    }
}

@Composable
private fun Landscape(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    screen: Dp,
) {
    Row(Modifier.fillMaxSize().padding(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Door(state, min(Dimens.mascotHome, screen * LANDSCAPE_MASCOT))
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterVertically),
        ) {
            HomeHeader(state, onEvent)
            Journey(state)
            HomeActions(state, onEvent, Modifier.widthIn(max = Dimens.menuMaxWidth).padding(bottom = Spacing.s))
        }
    }
}

/** La porte : la plaque du fabricant, puis la combinaison avec Bako assis à côté. */
@Composable
private fun Door(
    state: HomeUiState,
    mascot: Dp,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.l)) {
        Nameplate(stringResource(Res.string.app_title), Modifier.widthIn(max = Dimens.nameplateMaxWidth).fillMaxWidth())
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            CombinationWheels(state.level, stringResource(Res.string.game_level, state.level), Modifier.testTag("combinaison"))
            Mascot(Mood.HAPPY, Modifier.size(mascot))
        }
    }
}

private const val BUTTON_AT = 0.73f
private const val MASCOT_SHARE = 0.12f
private const val LANDSCAPE_MASCOT = 0.24f
