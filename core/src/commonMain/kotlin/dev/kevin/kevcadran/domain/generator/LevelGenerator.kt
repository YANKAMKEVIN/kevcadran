package dev.kevin.kevcadran.domain.generator

import dev.kevin.kevcadran.domain.model.Level
import dev.kevin.kevcadran.domain.model.Link
import dev.kevin.kevcadran.domain.model.Ray
import dev.kevin.kevcadran.domain.model.Ring
import dev.kevin.kevcadran.domain.model.Sym
import dev.kevin.kevcadran.domain.rules.Rules
import dev.kevin.kevcadran.domain.solver.Solver
import dev.kevin.kit.random.Mulberry32

/**
 * Paramètres d'un coffre généré : nombre de disques, de secteurs, de symboles différents, de rayons
 * (1 en haut, ou 2 opposés), de liens (dont une part de liens croisés), de disques grippés, le nombre
 * de coups idéal visé et la marge de coups laissée par le ressort.
 */
data class GenParams(
    val rings: Int,
    val sectors: Int,
    val symbols: Int,
    val rays: Int,
    val links: Int,
    val reverse: Double = 0.0,
    val stuck: Int = 0,
    val ideal: Int,
    val slack: Int,
)

/**
 * Générateur reproductible (même graine, même coffre) et vérifié par construction : la combinaison est
 * posée d'abord (chaque disque ne s'aligne que d'une façon), puis le solveur en largeur choisit une
 * position de départ exactement au nombre de coups idéal visé.
 */
object LevelGenerator {
    private const val TRIES = 80
    private const val RING_TRIES = 60

    fun generate(
        params: GenParams,
        seed: Long,
    ): Level {
        require(params.rings in 1..Level.MAX_RINGS) { "Nombre de disques invalide" }
        require(params.sectors in Level.MIN_SECTORS..Level.MAX_SECTORS) { "Nombre de secteurs invalide" }
        require(params.symbols in 2..Sym.entries.size && params.rays in 1..2) { "Symboles ou rayons invalides" }
        require(params.stuck < params.rings) { "Il faut au moins un disque à poignée" }
        val rng = Mulberry32(seed)
        var fallback: Level? = null
        repeat(TRIES) {
            val frame = frame(params, rng) ?: return@repeat
            val solver = Solver(frame)
            val level = pickStart(frame, solver, params, rng) ?: return@repeat
            if (level.ideal == params.ideal) return level
            if (fallback == null || level.ideal > (fallback?.ideal ?: 0)) fallback = level
        }
        return fallback ?: error("Aucun coffre pour $params (graine $seed)")
    }

    /** Disques, rayons et liens, à la combinaison (toutes rotations à 0). */
    private fun frame(
        params: GenParams,
        rng: Mulberry32,
    ): Level? {
        val s = params.sectors
        val palette = shuffled(Sym.entries, rng).take(params.symbols)
        val rays = List(params.rays) { i -> Ray(i * s / params.rays, palette[i]) }
        val stuck = shuffled((0 until params.rings).toList(), rng).take(params.stuck).toSet()
        val rings = List(params.rings) { i -> ring(params, palette, rays, rng)?.copy(handle = i !in stuck) ?: return null }
        val links = links(params, stuck, rng) ?: return null
        val level = Level(s, rings, rays, links, List(params.rings) { 0 }, 0, 0)
        return level.takeIf { Rules.validate(it) == null }
    }

    /** Un disque qui montre les symboles des rayons à la rotation 0, et seulement à celle-là. */
    private fun ring(
        params: GenParams,
        palette: List<Sym>,
        rays: List<Ray>,
        rng: Mulberry32,
    ): Ring? {
        val decoys = if (rays.size == 1) palette.drop(1) else palette
        repeat(RING_TRIES) {
            val ring = Ring(fill(params.sectors, decoys, rays, rng) ?: return@repeat)
            val probe = Level(params.sectors, listOf(ring), rays, emptyList(), listOf(0), 0, 0)
            if ((0 until params.sectors).count { Rules.isAligned(probe, 0, it) } == 1) return ring
        }
        return null
    }

    /** Symboles des secteurs : ceux des rayons à leur place, puis des leurres, jamais deux pareils côte à côte. */
    private fun fill(
        sectors: Int,
        decoys: List<Sym>,
        rays: List<Ray>,
        rng: Mulberry32,
    ): List<Sym>? {
        val symbols = arrayOfNulls<Sym>(sectors)
        rays.forEach { symbols[it.position] = it.symbol }
        for (i in 0 until sectors) {
            if (symbols[i] != null) continue
            val near = setOf(symbols[(i + sectors - 1) % sectors], symbols[(i + 1) % sectors])
            val choices = decoys.filter { it !in near }
            if (choices.isEmpty()) return null
            symbols[i] = choices[rng.nextInt(choices.size)]
        }
        return symbols.map { checkNotNull(it) }
    }

    /** Liens tirés au hasard ; chaque disque grippé est entraîné par au moins un disque à poignée. */
    private fun links(
        params: GenParams,
        stuck: Set<Int>,
        rng: Mulberry32,
    ): List<Link>? {
        val handles = (0 until params.rings).filter { it !in stuck }
        val links = ArrayList<Link>()

        fun has(
            a: Int,
            b: Int,
        ) = links.any { (it.from == a && it.to == b) || (it.from == b && it.to == a) }

        // Le premier lien est croisé dès que l'atelier en a : la nouveauté se voit toujours.
        fun reverse() = if (links.isEmpty()) params.reverse > 0 else rng.next() < params.reverse
        for (ring in stuck) {
            val from = handles[rng.nextInt(handles.size)]
            links += Link(from, ring, reverse())
        }
        val pairs = shuffled(handles.flatMap { a -> (0 until params.rings).filter { it != a }.map { a to it } }, rng)
        for ((a, b) in pairs) {
            if (links.size >= params.links) break
            if (!has(a, b)) links += Link(a, b, reverse())
        }
        return links.takeIf { it.size >= minOf(params.links, stuck.size) }
    }

    /** Une position de départ au nombre de coups visé (ou le plus proche en dessous), où presque rien n'est aligné. */
    private fun pickStart(
        frame: Level,
        solver: Solver,
        params: GenParams,
        rng: Mulberry32,
    ): Level? {
        for (d in params.ideal downTo 1) {
            val all = solver.positionsAt(d)
            if (all.isEmpty()) continue
            val calm = all.filter { start -> start.withIndex().count { (i, r) -> Rules.isAligned(frame, i, r) } <= 1 }
            val pool = calm.ifEmpty { all }
            val start = pool[rng.nextInt(pool.size)]
            return frame.copy(start = start, ideal = d, maxMoves = d + params.slack)
        }
        return null
    }

    fun <T> shuffled(
        items: List<T>,
        rng: Mulberry32,
    ): List<T> {
        val list = items.toMutableList()
        for (i in list.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val t = list[i]
            list[i] = list[j]
            list[j] = t
        }
        return list
    }
}
