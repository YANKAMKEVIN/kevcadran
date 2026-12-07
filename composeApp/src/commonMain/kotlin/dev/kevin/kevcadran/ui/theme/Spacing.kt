package dev.kevin.kevcadran.ui.theme

import androidx.compose.ui.unit.dp

/** Espacements (jetons) : jamais de valeur en dur dans les écrans. */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val xxxl = 48.dp
}

/** Tailles des éléments récurrents. */
object Dimens {
    /** Bouton principal : au moins 240 x 52 dp, sous le pouce. */
    val buttonHeight = 60.dp
    val buttonHeightSmall = 48.dp
    val buttonMinWidth = 240.dp
    val buttonLip = 5.dp
    val iconButton = 48.dp
    val toolButton = 58.dp
    val icon = 24.dp
    val border = 2.dp
    val contentMaxWidth = 520.dp
    val menuMaxWidth = 320.dp
    val cardRadius = 20.dp
    val dialogRadius = 28.dp
    val topBar = 56.dp
    val toolBar = 80.dp
    val star = 22.dp
    val starBig = 54.dp
    val mascot = 150.dp
    val mascotBig = 190.dp
    val stamp = 64.dp
    val progressBar = 14.dp
    val hand = 54.dp
    val messageStrip = 56.dp
    val toolWidth = 76.dp
    val mascotSmall = 96.dp
    val titleOutline = 6.dp
    val logoOutline = 8.dp
    val chip = 36.dp

    /** Plaques de métal et d'ivoire : coin coupé, biseau, ombre portée, rivets et vis. */
    val plateCut = 10.dp
    val plateCutSmall = 6.dp
    val plateBevel = 2.dp
    val plateDrop = 3.dp
    val plateFrame = 3.dp
    val rivet = 7.dp
    val rivetSmall = 5.dp
    val brushStep = 3.dp

    /** Le bouton-plaque principal (molette à sa tête) et les plaques secondaires. */
    val dialButton = 66.dp
    val dialInset = 7.dp

    /** Molette crantée des boutons à icône, et ses dents. */
    val knob = 50.dp
    val knurlDepth = 3.dp

    /** Étiquette de laiton des outils du perceur. */
    val toolTag = 58.dp

    /** Molettes à chiffres de la combinaison (titre) et compteur à rouleaux (partie). */
    val wheelWidth = 40.dp
    val wheelHeight = 64.dp
    val counterDigit = 22.dp
    val counterHeight = 38.dp

    /** Goupilles vers le prochain coffre-trésor. */
    val pin = 12.dp
    val pinRail = 22.dp

    /** Lustre du velours : pas des fils couchés. */
    val velvetNap = 4.dp

    /** Bako, plus petit qu'avant : il accompagne la plaque sans la cacher. */
    val mascotHome = 92.dp
    val nameplateMaxWidth = 340.dp
}
