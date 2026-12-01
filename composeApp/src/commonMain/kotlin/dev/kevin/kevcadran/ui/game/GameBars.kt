package dev.kevin.kevcadran.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.game.GameEvent
import dev.kevin.kevcadran.game.GameMode
import dev.kevin.kevcadran.game.GameUiState
import dev.kevin.kevcadran.game.Overlay
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.game_beyond
import dev.kevin.kevcadran.resources.game_daily
import dev.kevin.kevcadran.resources.game_hard
import dev.kevin.kevcadran.resources.game_ideal
import dev.kevin.kevcadran.resources.game_level
import dev.kevin.kevcadran.resources.game_moves
import dev.kevin.kevcadran.resources.game_pause
import dev.kevin.kevcadran.resources.tool_hint
import dev.kevin.kevcadran.resources.tool_restart
import dev.kevin.kevcadran.resources.tool_undo
import dev.kevin.kevcadran.ui.components.CoffreIcons
import dev.kevin.kevcadran.ui.components.RoundIconButton
import dev.kevin.kevcadran.ui.components.pulse
import dev.kevin.kevcadran.ui.text.stageName
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import org.jetbrains.compose.resources.stringResource

/**
 * Barre du haut : pause à gauche, niveau au centre, et à droite le ressort : coups joués sur coups
 * permis, avec le nombre idéal qui donne les trois étoiles.
 */
@Composable
fun GameTopBar(
    state: GameUiState,
    game: GameState,
    onEvent: (GameEvent) -> Unit,
) {
    val level = game.level
    val movesLabel = stringResource(Res.string.game_moves, game.moves, level.maxMoves, level.ideal)
    val last = game.movesLeft <= 1 && game.status == Status.PLAYING
    Box(Modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m)) {
        RoundIconButton(
            CoffreIcons.Pause,
            stringResource(Res.string.game_pause),
            { onEvent(GameEvent.PauseClicked) },
            Modifier.align(Alignment.CenterStart).testTag("pause"),
        )
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            when (val mode = state.mode) {
                is GameMode.Route -> {
                    Text(
                        stringResource(Res.string.game_level, mode.number),
                        style = CoffreTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(
                        if (Campaign.isHard(mode.number)) {
                            stringResource(Res.string.game_hard)
                        } else if (mode.number > Campaign.LEVELS) {
                            stringResource(Res.string.game_beyond)
                        } else {
                            stringResource(stageName(Campaign.stage(mode.number)))
                        },
                        style = CoffreTheme.type.label,
                    )
                }
                is GameMode.Daily ->
                    Text(
                        stringResource(Res.string.game_daily),
                        style = CoffreTheme.type.heading,
                        modifier = Modifier.semantics { heading() },
                    )
            }
        }
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .clip(CircleShape)
                .background(if (last) CoffreColors.Sun else CoffreColors.Paper)
                .padding(horizontal = Spacing.m, vertical = Spacing.xxs)
                .testTag("coups")
                .clearAndSetSemantics { contentDescription = movesLabel },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${game.moves}/${level.maxMoves}", style = CoffreTheme.type.number)
            Text(stringResource(Res.string.game_ideal, level.ideal), style = CoffreTheme.type.caption)
        }
    }
}

/** Les trois outils, gratuits et sans limite : annuler, indice, recommencer. */
@Composable
fun GameToolBar(
    state: GameUiState,
    game: GameState,
    onEvent: (GameEvent) -> Unit,
) {
    val playing = game.status == Status.PLAYING && state.overlay == Overlay.None
    Row(
        Modifier.fillMaxWidth().height(Dimens.toolBar).padding(horizontal = Spacing.l),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tool(
            CoffreIcons.Undo,
            stringResource(Res.string.tool_undo),
            "annuler",
            enabled = state.canUndo,
            urgent = state.deadEnd && state.canUndo,
        ) { onEvent(GameEvent.UndoClicked) }
        Tool(CoffreIcons.Hint, stringResource(Res.string.tool_hint), "indice", enabled = playing) { onEvent(GameEvent.HintClicked) }
        Tool(CoffreIcons.Restart, stringResource(Res.string.tool_restart), "recommencer", enabled = state.canUndo) {
            onEvent(GameEvent.RestartClicked)
        }
    }
}

/** Un outil : bouton rond et son nom dessous. [urgent] le fait battre en or (impasse : il faut annuler). */
@Composable
private fun Tool(
    icon: ImageVector,
    label: String,
    tag: String,
    enabled: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) {
    val beat by pulse(urgent)
    Column(
        Modifier.widthIn(min = Dimens.toolWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xxs),
    ) {
        RoundIconButton(
            icon = icon,
            contentDescription = label,
            onClick = onClick,
            enabled = enabled,
            size = Dimens.toolButton,
            background = if (urgent) CoffreColors.Sun else CoffreColors.Paper,
            modifier =
                Modifier.testTag(tag).graphicsLayer {
                    scaleX = 1f + beat * URGENT_GROW
                    scaleY = 1f + beat * URGENT_GROW
                },
        )
        Text(
            label,
            style = CoffreTheme.type.label.copy(color = if (enabled) CoffreColors.Ink else CoffreColors.InkSoft),
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

private const val URGENT_GROW = 0.12f
