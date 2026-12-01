package dev.kevin.kevcadran.domain.model

/**
 * Les symboles gravés sur les secteurs des disques. Chacun a sa couleur ET sa silhouette :
 * la règle ne repose jamais sur la couleur seule. [code] sert à écrire les niveaux figés.
 */
enum class Sym(
    val code: Char,
) {
    SOLEIL('S'),
    LUNE('L'),
    CAURI('C'),
    POISSON('P'),
    FEUILLE('F'),
    CLE('K'),
    ;

    companion object {
        fun of(code: Char): Sym? = entries.firstOrNull { it.code == code }
    }
}

/**
 * Un disque du coffre : ses secteurs, dans le sens des aiguilles d'une montre à partir du haut
 * quand il est à la rotation 0. Un disque sans [handle] (« grippé ») ne se tourne pas à la main :
 * seul un lien peut l'entraîner.
 */
data class Ring(
    val symbols: List<Sym>,
    val handle: Boolean = true,
)

/**
 * Lien d'entraînement : tourner le disque [from] tourne aussi le disque [to], du même nombre de crans,
 * dans le même sens, ou dans le sens inverse si [reverse]. Un lien ne se propage pas plus loin.
 */
data class Link(
    val from: Int,
    val to: Int,
    val reverse: Boolean = false,
) {
    val sign: Int get() = if (reverse) -1 else 1
}

/** Un rayon du coffre : à la position [position] (0 = en haut), chaque disque doit montrer [symbol]. */
data class Ray(
    val position: Int,
    val symbol: Sym,
)

/**
 * Un niveau : [sectors] secteurs par disque, les disques du centre vers l'extérieur, les rayons à
 * aligner, les liens, la rotation de départ de chaque disque, le nombre de coups idéal trouvé par le
 * solveur en largeur, et le nombre de coups permis par le ressort du coffre.
 */
data class Level(
    val sectors: Int,
    val rings: List<Ring>,
    val rays: List<Ray>,
    val links: List<Link>,
    val start: List<Int>,
    val ideal: Int,
    val maxMoves: Int,
) {
    val symbols: List<Sym> get() = rings.flatMap { it.symbols }.distinct().sortedBy { it.ordinal }

    companion object {
        const val MAX_RINGS = 5
        const val MIN_SECTORS = 4
        const val MAX_SECTORS = 8
    }
}
