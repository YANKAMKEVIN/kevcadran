package dev.kevin.kevcadran.ui.text

import androidx.compose.runtime.Composable
import dev.kevin.kevcadran.domain.campaign.Feature
import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.resources.Res
import dev.kevin.kevcadran.resources.feature_reverse
import dev.kevin.kevcadran.resources.feature_stuck
import dev.kevin.kevcadran.resources.feature_two_rays
import dev.kevin.kevcadran.resources.notches_left
import dev.kevin.kevcadran.resources.notches_right
import dev.kevin.kevcadran.resources.ring_center
import dev.kevin.kevcadran.resources.ring_middle
import dev.kevin.kevcadran.resources.ring_outer
import dev.kevin.kevcadran.resources.stage_0
import dev.kevin.kevcadran.resources.stage_1
import dev.kevin.kevcadran.resources.stage_2
import dev.kevin.kevcadran.resources.stage_3
import dev.kevin.kevcadran.resources.stage_4
import dev.kevin.kevcadran.resources.stage_5
import dev.kevin.kevcadran.resources.sym_cauri
import dev.kevin.kevcadran.resources.sym_cle
import dev.kevin.kevcadran.resources.sym_feuille
import dev.kevin.kevcadran.resources.sym_lune
import dev.kevin.kevcadran.resources.sym_poisson
import dev.kevin.kevcadran.resources.sym_soleil
import dev.kevin.kevcadran.resources.win_title_0
import dev.kevin.kevcadran.resources.win_title_1
import dev.kevin.kevcadran.resources.win_title_2
import dev.kevin.kevcadran.resources.win_title_3
import dev.kevin.kevcadran.resources.win_title_4
import dev.kevin.kevcadran.resources.win_title_5
import dev.kevin.kevcadran.resources.win_title_6
import dev.kevin.kevcadran.resources.win_title_7
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs

/** Nom d'un symbole (la couleur n'est jamais seule : silhouette à l'écran, nom à l'oral). */
val Sym.label: StringResource
    get() =
        when (this) {
            Sym.SOLEIL -> Res.string.sym_soleil
            Sym.LUNE -> Res.string.sym_lune
            Sym.CAURI -> Res.string.sym_cauri
            Sym.POISSON -> Res.string.sym_poisson
            Sym.FEUILLE -> Res.string.sym_feuille
            Sym.CLE -> Res.string.sym_cle
        }

/** « le disque du centre », « le disque n° 2 », « le grand disque ». */
@Composable
fun ringName(
    level: Level,
    ring: Int,
): String =
    when {
        level.rings.size == 1 || ring == level.rings.lastIndex -> stringResource(Res.string.ring_outer)
        ring == 0 -> stringResource(Res.string.ring_center)
        else -> stringResource(Res.string.ring_middle, ring + 1)
    }

/** « 2 crans vers la droite » (sens des aiguilles d'une montre) ou « 1 cran vers la gauche ». */
@Composable
fun notches(steps: Int): String {
    val n = abs(steps)
    return if (steps >= 0) {
        pluralStringResource(Res.plurals.notches_right, n, n)
    } else {
        pluralStringResource(Res.plurals.notches_left, n, n)
    }
}

/** Nom d'un atelier de la route. */
fun stageName(stage: Int): StringResource =
    when (stage) {
        0 -> Res.string.stage_0
        1 -> Res.string.stage_1
        2 -> Res.string.stage_2
        3 -> Res.string.stage_3
        4 -> Res.string.stage_4
        else -> Res.string.stage_5
    }

/** Nom d'une nouveauté de la route. */
val Feature.label: StringResource
    get() =
        when (this) {
            Feature.REVERSE -> Res.string.feature_reverse
            Feature.STUCK -> Res.string.feature_stuck
            Feature.TWO_RAYS -> Res.string.feature_two_rays
        }

/** Titres de victoire : ils tournent d'un niveau à l'autre. */
fun victoryTitle(index: Int): StringResource =
    when (index) {
        0 -> Res.string.win_title_0
        1 -> Res.string.win_title_1
        2 -> Res.string.win_title_2
        3 -> Res.string.win_title_3
        4 -> Res.string.win_title_4
        5 -> Res.string.win_title_5
        6 -> Res.string.win_title_6
        else -> Res.string.win_title_7
    }
