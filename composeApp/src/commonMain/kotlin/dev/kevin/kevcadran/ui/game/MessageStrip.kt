package dev.kevin.kevcadran.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import dev.kevin.kevcadran.domain.campaign.Lesson
import dev.kevin.kevcadran.domain.model.Blocker
import dev.kevin.kevcadran.domain.model.GameState
import dev.kevin.kevcadran.domain.model.Status
import dev.kevin.kevcadran.domain.session.Hint
import dev.kevin.kevcadran.domain.session.HintReason
import dev.kevin.kevcadran.game.GameUiState
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.blocked_moves
import dev.kevin.kevcadran.resources.blocked_stuck
import dev.kevin.kevcadran.resources.dead_end
import dev.kevin.kevcadran.resources.hint_aligns
import dev.kevin.kevcadran.resources.hint_free
import dev.kevin.kevcadran.resources.hint_none
import dev.kevin.kevcadran.resources.hint_sets_up
import dev.kevin.kevcadran.resources.hint_several
import dev.kevin.kevcadran.resources.lesson_link
import dev.kevin.kevcadran.resources.lesson_notches
import dev.kevin.kevcadran.resources.lesson_turn
import dev.kevin.kevcadran.resources.lesson_undo
import dev.kevin.kevcadran.resources.moves_last
import dev.kevin.kevcadran.resources.upcoming
import dev.kevin.kevcadran.ui.components.CoffreIcons
import dev.kevin.kevcadran.ui.components.Plate
import dev.kevin.kevcadran.ui.components.drawPlate
import dev.kevin.kevcadran.ui.text.label
import dev.kevin.kevcadran.ui.text.notches
import dev.kevin.kevcadran.ui.text.ringName
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Cerclage de la plaque et couleur de son signe : acier pour dire, laiton pour conseiller, émail pour alerter. */
private enum class Tone(
    val frame: Color,
    val sign: Color,
) {
    INFO(CoffreColors.IronLight, CoffreColors.IvoryDeep),
    ADVICE(CoffreColors.BrassFace, CoffreColors.BrassLight),
    WARNING(CoffreColors.Enamel, CoffreColors.Enamel),
}

private class Message(
    val text: String,
    val tone: Tone,
    val icon: ImageVector?,
)

/**
 * Plaque d'acier noirci où la consigne est gravée en ivoire, cerclée selon le ton. Hauteur fixe : une
 * seule phrase à la fois, la plus utile sur le moment (pourquoi c'est bloqué, l'indice demandé,
 * l'impasse, la leçon du niveau, la nouveauté qui approche).
 */
@Composable
fun MessageStrip(
    state: GameUiState,
    game: GameState?,
    modifier: Modifier = Modifier,
) {
    val message = game?.let { messageFor(state, it) }
    Box(
        modifier.fillMaxWidth().height(Dimens.messageStrip).padding(horizontal = Spacing.m, vertical = Spacing.xxs),
        contentAlignment = Alignment.Center,
    ) {
        if (message != null) {
            Row(
                Modifier
                    .drawBehind { drawPlate(Plate.IRON, cut = Dimens.plateCutSmall.toPx(), frame = message.tone.frame) }
                    .padding(horizontal = Spacing.m, vertical = Spacing.xs)
                    .padding(bottom = Dimens.plateDrop)
                    .testTag("conseil")
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (message.icon != null) {
                    Icon(message.icon, contentDescription = null, tint = message.tone.sign, modifier = Modifier.size(Dimens.star))
                }
                // Une longue consigne (l'indice) rapetisse un peu plutôt que d'être coupée.
                BasicText(
                    message.text,
                    style = CoffreTheme.type.bodyStrong.copy(color = CoffreColors.Ivory),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = MIN_TEXT, maxFontSize = CoffreTheme.type.bodyStrong.fontSize),
                )
            }
        }
    }
}

@Composable
private fun messageFor(
    state: GameUiState,
    game: GameState,
): Message? {
    val blocked = state.blocked
    val hint = state.hint
    val lesson = state.lesson
    val upcoming = state.upcoming
    return when {
        blocked != null ->
            Message(
                stringResource(if (blocked.by == Blocker.NO_HANDLE) Res.string.blocked_stuck else Res.string.blocked_moves),
                Tone.WARNING,
                CoffreIcons.Lock,
            )
        hint is Hint.Play -> Message(hintText(game, hint), Tone.ADVICE, CoffreIcons.Stethoscope)
        hint == Hint.Undo || state.deadEnd -> Message(stringResource(Res.string.dead_end), Tone.WARNING, CoffreIcons.Undo)
        hint == Hint.None -> Message(stringResource(Res.string.hint_none), Tone.ADVICE, CoffreIcons.Stethoscope)
        lesson != null -> Message(stringResource(lesson.text), Tone.ADVICE, null)
        game.status == Status.PLAYING && game.movesLeft == 1 -> Message(stringResource(Res.string.moves_last), Tone.WARNING, null)
        upcoming != null ->
            Message(stringResource(Res.string.upcoming, upcoming.level, stringResource(upcoming.label)), Tone.INFO, CoffreIcons.Lock)
        else -> null
    }
}

/** L'indice dit quel disque, de combien, et pourquoi : c'est ce qui apprend à jouer. */
@Composable
private fun hintText(
    game: GameState,
    hint: Hint.Play,
): String {
    val ring = ringName(game.level, hint.ring)
    val turn = notches(hint.steps)
    return when (hint.reason) {
        HintReason.ALIGNS -> stringResource(Res.string.hint_aligns, ring, turn)
        HintReason.ALIGNS_SEVERAL -> stringResource(Res.string.hint_several, ring, turn)
        HintReason.SETS_UP -> stringResource(Res.string.hint_sets_up, ring, turn)
        HintReason.FREE_FIX -> stringResource(Res.string.hint_free, ring, turn)
    }
}

private val Lesson.text: StringResource
    get() =
        when (this) {
            Lesson.TURN -> Res.string.lesson_turn
            Lesson.NOTCHES -> Res.string.lesson_notches
            Lesson.LINK -> Res.string.lesson_link
            Lesson.UNDO -> Res.string.lesson_undo
        }

private val MIN_TEXT = 13.sp
