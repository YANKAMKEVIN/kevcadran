package dev.kevin.kevcadran.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kevin.kevcadran.domain.campaign.Campaign
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.presentation.album.AlbumUiState
import dev.kevin.kevcadran.presentation.album.AlbumViewModel
import dev.kevin.kevcadran.presentation.album.StageCard
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.album_best_streak
import dev.kevin.kevcadran.resources.album_beyond
import dev.kevin.kevcadran.resources.album_locked
import dev.kevin.kevcadran.resources.album_progress
import dev.kevin.kevcadran.resources.album_stamp_done
import dev.kevin.kevcadran.resources.album_stamp_todo
import dev.kevin.kevcadran.resources.album_title
import dev.kevin.kevcadran.resources.back
import dev.kevin.kevcadran.resources.stars
import dev.kevin.kevcadran.ui.components.CoffreIcons
import dev.kevin.kevcadran.ui.components.MenuScaffold
import dev.kevin.kevcadran.ui.components.PinRow
import dev.kevin.kevcadran.ui.components.drawIvoryPlaque
import dev.kevin.kevcadran.ui.game.drawGlyph
import dev.kevin.kevcadran.ui.text.stageName
import dev.kevin.kevcadran.ui.theme.CoffreColors
import dev.kevin.kevcadran.ui.theme.CoffreTheme
import dev.kevin.kevcadran.ui.theme.Dimens
import dev.kevin.kevcadran.ui.theme.Spacing
import dev.kevin.kevcadran.ui.theme.colors
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun AlbumScreen(viewModel: AlbumViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AlbumScreenContent(state, viewModel::onBack)
}

/** Le carnet de route : une page par atelier, scellée quand ses dix niveaux sont gagnés. */
@Composable
fun AlbumScreenContent(
    state: AlbumUiState,
    onBack: () -> Unit,
) {
    MenuScaffold(stringResource(Res.string.album_title), stringResource(Res.string.back), onBack, "ecran-carnet") {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                pluralStringResource(Res.plurals.stars, state.stars, state.stars) + " · " +
                    pluralStringResource(Res.plurals.album_best_streak, state.bestStreak, state.bestStreak),
                style = CoffreTheme.type.bodyStrong.copy(color = CoffreColors.Ivory),
            )
            state.stages.forEach { Stage(it) }
            if (state.beyond > 0) {
                Text(
                    pluralStringResource(Res.plurals.album_beyond, state.beyond, state.beyond),
                    style = CoffreTheme.type.body.copy(color = CoffreColors.Ivory),
                )
            }
        }
    }
}

@Composable
private fun Stage(card: StageCard) {
    val reached = card.won > 0 || card.current
    val frame =
        when {
            card.current -> CoffreColors.BrassLight
            reached -> CoffreColors.BrassShade
            else -> CoffreColors.IvoryLine
        }
    Row(
        Modifier
            .fillMaxWidth()
            .drawBehind { drawIvoryPlaque(frame) }
            .padding(horizontal = Spacing.l, vertical = Spacing.m)
            .padding(bottom = Dimens.plateDrop)
            .testTag("atelier-${card.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Stamp(card)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(stringResource(stageName(card.index)), style = CoffreTheme.type.heading)
            if (reached) {
                PinRow(card.won, Campaign.STAGE, Modifier.fillMaxWidth())
                Text(
                    stringResource(Res.string.album_progress, card.won, Campaign.STAGE) + " · " +
                        pluralStringResource(Res.plurals.stars, card.stars, card.stars),
                    style = CoffreTheme.type.label,
                )
            } else {
                Text(stringResource(Res.string.album_locked, card.index * Campaign.STAGE + 1), style = CoffreTheme.type.label)
            }
        }
    }
}

/** Le sceau de l'atelier : à l'encre de son symbole une fois gagné, cadenas sinon. */
@Composable
private fun Stamp(card: StageCard) {
    val sym = Sym.entries[card.index % Sym.entries.size]
    val label = stringResource(if (card.stamped) Res.string.album_stamp_done else Res.string.album_stamp_todo)
    Box(Modifier.size(Dimens.stamp).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (card.stamped) {
            Canvas(Modifier.size(Dimens.stamp).rotate(STAMP_TILT).clearAndSetSemantics {}) {
                val r = size.minDimension / 2
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(sym.colors.dark, r * OUTER, c, style = Stroke(r * RING))
                drawCircle(sym.colors.dark, r * INNER, c, style = Stroke(r * THIN))
                drawGlyph(sym, c, r, sym.colors.dark, CoffreColors.Paper)
            }
        } else {
            Icon(CoffreIcons.Lock, contentDescription = null, tint = CoffreColors.InkFaint, modifier = Modifier.size(Dimens.icon))
        }
    }
}

private const val STAMP_TILT = -12f
private const val OUTER = 0.9f
private const val INNER = 0.72f
private const val RING = 0.1f
private const val THIN = 0.04f
