package dev.kevin.kevcadran.domain.campaign

import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Link
import dev.kevin.kevcadran.domain.model.Ray
import dev.kevin.kevcadran.domain.model.Ring
import dev.kevin.kevcadran.domain.model.Sym

/**
 * Écriture compacte d'un coffre, pour figer les niveaux de la route dans le code :
 * `secteurs/disques/rayons/liens/départ/idéal/permis`, par exemple
 * `6/SLCPFK,#LSCKPF/0S/1>0,1~2/3,2/1/4`.
 *  - un disque est la suite des codes de ses symboles, précédée de `#` s'il est grippé ;
 *  - un rayon est sa position suivie du code de son symbole ;
 *  - un lien `a>b` entraîne b dans le même sens, `a~b` dans le sens inverse (`-` : aucun lien).
 */
object LevelCodec {
    fun encode(level: Level): String =
        listOf(
            level.sectors.toString(),
            level.rings.joinToString(",") { r -> (if (r.handle) "" else "#") + r.symbols.joinToString("") { it.code.toString() } },
            level.rays.joinToString(",") { "${it.position}${it.symbol.code}" },
            if (level.links.isEmpty()) "-" else level.links.joinToString(",") { "${it.from}${if (it.reverse) '~' else '>'}${it.to}" },
            level.start.joinToString(","),
            level.ideal.toString(),
            level.maxMoves.toString(),
        ).joinToString("/")

    /** Relit un coffre ; `null` si le texte est abîmé. */
    fun decode(text: String): Level? =
        runCatching {
            val parts = text.split("/")
            require(parts.size == FIELDS)
            Level(
                sectors = parts[0].toInt(),
                rings = parts[1].split(",").map(::ring),
                rays = parts[2].split(",").map { Ray(it.dropLast(1).toInt(), sym(it.last())) },
                links = if (parts[3] == "-") emptyList() else parts[3].split(",").map(::link),
                start = parts[4].split(",").map { it.toInt() },
                ideal = parts[5].toInt(),
                maxMoves = parts[6].toInt(),
            )
        }.getOrNull()

    private fun ring(text: String): Ring {
        val stuck = text.startsWith("#")
        return Ring(text.removePrefix("#").map(::sym), handle = !stuck)
    }

    private fun link(text: String): Link {
        val reverse = '~' in text
        val (a, b) = text.split('~', '>')
        return Link(a.toInt(), b.toInt(), reverse)
    }

    private fun sym(c: Char): Sym = requireNotNull(Sym.of(c)) { "Symbole inconnu $c" }

    private const val FIELDS = 7
}
