package dev.kevin.kevcadran.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.presentation.home.HomeEvent
import dev.kevin.kevcadran.presentation.home.HomeUiState
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.album_title
import dev.kevin.kevcadran.resources.chest_in
import dev.kevin.kevcadran.resources.game_beyond
import dev.kevin.kevcadran.resources.settings_title
import dev.kevin.kevcadran.resources.stars
import dev.kevin.kevcadran.ui.components.CoffreIcons
import dev.kevin.kevcadran.ui.components.EngravedText
import dev.kevin.kevcadran.ui.components.PinRow
import dev.kevin.kevcadran.ui.components.Plate
import dev.kevin.kevcadran.ui.components.RoundIconButton
import dev.kevin.kevcadran.ui.components.drawPlate
import dev.kevin.kevcadran.ui.text.stageName
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** Le haut de l'accueil : l'étiquette de laiton des étoiles à gauche ; les molettes du carnet et des réglages à droite. */
@Composable
fun HomeHeader(
    state: HomeUiState,
    onEvent: (HomeEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(Dimens.topBar).padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        StarTag(state.stars)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.End)) {
            RoundIconButton(
                CoffreIcons.Album,
                stringResource(Res.string.album_title),
                { onEvent(HomeEvent.AlbumClicked) },
                Modifier.testTag("carnet"),
            )
            RoundIconButton(
                CoffreIcons.Settings,
                stringResource(Res.string.settings_title),
                { onEvent(HomeEvent.SettingsClicked) },
                Modifier.testTag("reglages"),
            )
        }
    }
}

/** Les étoiles gagnées, frappées sur une petite étiquette de laiton. */
@Composable
private fun StarTag(stars: Int) {
    val label = pluralStringResource(Res.plurals.stars, stars, stars)
    Row(
        Modifier
            .clearAndSetSemantics { contentDescription = label }
            .drawBehind { drawPlate(Plate.BRASS, cut = Dimens.plateCutSmall.toPx()) }
            .padding(horizontal = Spacing.m, vertical = Spacing.xs)
            .padding(bottom = Dimens.plateDrop),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        Icon(CoffreIcons.Star, contentDescription = null, tint = CoffreColors.Iron, modifier = Modifier.size(Dimens.star))
        Text("$stars", style = CoffreTheme.type.number.copy(color = CoffreColors.Iron))
    }
}

/**
 * Où en est la route : l'atelier en cours au pochoir, puis la barrette de goupilles qui se libèrent une à
 * une jusqu'au prochain coffre-trésor.
 */
@Composable
fun Journey(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.widthIn(max = Dimens.menuMaxWidth).fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
    ) {
        val beyond = state.level > Campaign.LEVELS
        EngravedText(
            stringResource(if (beyond) Res.string.game_beyond else stageName(state.stage)),
            CoffreTheme.type.heading.copy(color = CoffreColors.Ivory),
            CoffreColors.VelvetDeep,
            maxLines = 2,
            textAlign = TextAlign.Center,
            depth = Dimens.plateBevel,
        )
        if (!beyond) {
            val chest = pluralStringResource(Res.plurals.chest_in, state.toChest, state.toChest)
            Column(
                Modifier.semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                PinRow(Campaign.STAGE - state.toChest, Campaign.STAGE, Modifier.fillMaxWidth(PINS_WIDTH))
                Text(chest, style = CoffreTheme.type.label.copy(color = CoffreColors.Ivory), textAlign = TextAlign.Center)
            }
        }
    }
}

private const val PINS_WIDTH = 0.86f
