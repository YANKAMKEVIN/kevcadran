package dev.kevin.kevcadran.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcadran.presentation.home.HomeEvent
import dev.kevin.kevcadran.presentation.home.HomeUiState
import dev.kevin.kevcadran.presentation.home.HomeViewModel
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.game_daily
import dev.kevin.kevcadran.resources.game_level
import dev.kevin.kevcadran.resources.home_daily_done
import dev.kevin.kevcadran.resources.home_daily_locked
import dev.kevin.kevcadran.resources.home_daily_pitch
import dev.kevin.kevcadran.resources.home_play
import dev.kevin.kevcadran.resources.home_resume
import dev.kevin.kevcadran.resources.streak
import dev.kevin.kevcadran.ui.components.AppButton
import dev.kevin.kevcadran.ui.components.ButtonStyle
import dev.kevin.kevcadran.ui.components.CoffreIcons
import dev.kevin.kevcadran.ui.components.restingCrank
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Sous le pouce : la plaque de laiton « Composer le code » (le prochain niveau, ou la reprise), dont la
 * molette cranote d'un chiffre au repos ; puis la plaque d'ivoire du coffre du jour.
 */
@Composable
fun HomeActions(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        val crank by restingCrank()
        AppButton(
            stringResource(Res.string.home_play),
            { onEvent(HomeEvent.PlayClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).fillMaxWidth().testTag("jouer"),
            ButtonStyle.PRIMARY,
            note = stringResource(if (state.inProgress) Res.string.home_resume else Res.string.game_level, state.level),
            dialRotation = crank,
        )
        Daily(state, onEvent)
    }
}

/** Le coffre du jour : un casse-tête par jour, qui fait grandir une série. Fermé tant que les règles s'apprennent. */
@Composable
private fun Daily(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
) {
    val note = CoffreTheme.type.label.copy(color = CoffreColors.Ivory)
    if (!state.dailyOpen) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Icon(CoffreIcons.Lock, contentDescription = null, tint = CoffreColors.BrassLight, modifier = Modifier.size(Dimens.star))
            Text(stringResource(Res.string.home_daily_locked, HomeViewModel.DAILY_FROM + 1), style = note)
        }
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        AppButton(
            stringResource(if (state.dailyDone) Res.string.home_daily_done else Res.string.game_daily),
            { onEvent(HomeEvent.DailyClicked) },
            Modifier.widthIn(min = Dimens.buttonMinWidth).testTag("jour"),
            enabled = !state.dailyDone,
            small = true,
        )
        val line =
            if (state.streak > 0) {
                pluralStringResource(Res.plurals.streak, state.streak, state.streak)
            } else {
                stringResource(Res.string.home_daily_pitch)
            }
        Text(line, style = note, textAlign = TextAlign.Center)
    }
}
