package dev.kevin.kevcadran.scene

import dev.kevin.kevcadran.domain.model.Sym
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Palette du coffre, en ARGB : fond ivoire, encre café, laiton pour la mécanique, un seul bleu roi
 * pour agir. Elle vit ici, en Kotlin pur, pour être vérifiée par les tests du moteur (contrastes,
 * daltonismes) ; l'interface ne fait que la convertir en couleurs Compose.
 */
object Palette {
    const val IVORY = 0xFFF6EEDCL
    const val IVORY_DEEP = 0xFFEADDC2L
    const val IVORY_LINE = 0xFFD2BC93L
    const val PAPER = 0xFFFFFCF6L
    const val INK = 0xFF3B2314L
    const val INK_SOFT = 0xFF66493AL
    const val ACTION = 0xFF2F5BD3L
    const val ACTION_LIGHT = 0xFF5B82EBL
    const val ACTION_DEEP = 0xFF1E3F9EL
    const val BRASS = 0xFFD9A441L
    const val BRASS_DEEP = 0xFF9A6A18L
    const val GOLD = 0xFFFFD45CL
    const val DANGER = 0xFFC63D2FL
    const val STEEL = 0xFF34404CL
    const val STEEL_DEEP = 0xFF222B34L
    const val STEEL_LIGHT = 0xFF56657AL
    const val WOOD = 0xFFF2E2C2L
    const val WOOD_ALT = 0xFFE4CDA1L
    const val WOOD_LINE = 0xFFB89566L
    const val WHITE = 0xFFFFFFFFL

    /** Voile des fenêtres, opaque (sa transparence est appliquée par l'interface). */
    const val SCRIM = 0xFF22130AL

    /** Couleur d'un symbole et sa nuance sombre (pastille, contour). */
    fun main(sym: Sym): Long =
        when (sym) {
            Sym.SOLEIL -> 0xFFFFC62EL
            Sym.LUNE -> 0xFF6A3DB0L
            Sym.CAURI -> 0xFFE85A9EL
            Sym.POISSON -> 0xFF3CC0D8L
            Sym.FEUILLE -> 0xFF2E9E4FL
            Sym.CLE -> 0xFFB8322AL
        }

    fun dark(sym: Sym): Long =
        when (sym) {
            Sym.SOLEIL -> 0xFF8F6A00L
            Sym.LUNE -> 0xFF45237EL
            Sym.CAURI -> 0xFFA02A64L
            Sym.POISSON -> 0xFF0E6F82L
            Sym.FEUILLE -> 0xFF17692FL
            Sym.CLE -> 0xFF7E1A14L
        }

    /** Couleur du dessin posé sur la pastille du symbole : blanc ou encre, selon ce qui contraste le mieux. */
    fun glyph(sym: Sym): Long = if (Colorimetry.contrast(WHITE, main(sym)) >= Colorimetry.contrast(INK, main(sym))) WHITE else INK
}

/**
 * Mesures de couleur : contraste WCAG, simulation des daltonismes (Machado, 2009) et écart ΔE 1976.
 */
object Colorimetry {
    private fun channel(
        argb: Long,
        shift: Int,
    ): Double {
        val c = ((argb shr shift) and BYTE) / BYTE.toDouble()
        return if (c <= SRGB_KNEE) c / SRGB_SLOPE else ((c + SRGB_OFFSET) / (1 + SRGB_OFFSET)).pow(SRGB_GAMMA)
    }

    fun linear(argb: Long): DoubleArray = doubleArrayOf(channel(argb, RED), channel(argb, GREEN), channel(argb, BLUE))

    fun luminance(argb: Long): Double = linear(argb).let { LR * it[0] + LG * it[1] + LB * it[2] }

    fun contrast(
        a: Long,
        b: Long,
    ): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + DARK) / (minOf(la, lb) + DARK)
    }

    enum class Vision(
        val matrix: List<Double>,
    ) {
        NORMAL(listOf(1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0)),
        PROTAN(listOf(0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998)),
        DEUTAN(listOf(0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.011820, 0.042940, 0.968881)),
        TRITAN(listOf(1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.303900)),
    }

    /** Coordonnées Lab de la couleur [argb] vue avec [vision]. */
    fun lab(
        argb: Long,
        vision: Vision = Vision.NORMAL,
    ): DoubleArray {
        val v = linear(argb)
        val m = vision.matrix
        val s = DoubleArray(3) { r -> (m[r * 3] * v[0] + m[r * 3 + 1] * v[1] + m[r * 3 + 2] * v[2]).coerceIn(0.0, 1.0) }

        fun f(t: Double) = if (t > LAB_KNEE) cbrt(t) else LAB_SLOPE * t + LAB_OFFSET
        val fx = f((XR * s[0] + XG * s[1] + XB * s[2]) / WHITE_X)
        val fy = f(LR * s[0] + LG * s[1] + LB * s[2])
        val fz = f((ZR * s[0] + ZG * s[1] + ZB * s[2]) / WHITE_Z)
        return doubleArrayOf(L_SCALE * fy - L_OFFSET, A_SCALE * (fx - fy), B_SCALE * (fy - fz))
    }

    fun deltaE(
        a: Long,
        b: Long,
        vision: Vision = Vision.NORMAL,
    ): Double {
        val la = lab(a, vision)
        val lb = lab(b, vision)
        return sqrt((0..2).sumOf { (la[it] - lb[it]).pow(2) })
    }

    private const val BYTE = 0xFFL
    private const val RED = 16
    private const val GREEN = 8
    private const val BLUE = 0
    private const val SRGB_KNEE = 0.04045
    private const val SRGB_SLOPE = 12.92
    private const val SRGB_OFFSET = 0.055
    private const val SRGB_GAMMA = 2.4
    private const val LR = 0.2126
    private const val LG = 0.7152
    private const val LB = 0.0722
    private const val XR = 0.4124
    private const val XG = 0.3576
    private const val XB = 0.1805
    private const val ZR = 0.0193
    private const val ZG = 0.1192
    private const val ZB = 0.9505
    private const val WHITE_X = 0.95047
    private const val WHITE_Z = 1.08883
    private const val DARK = 0.05
    private const val LAB_KNEE = 0.008856
    private const val LAB_SLOPE = 7.787
    private const val LAB_OFFSET = 16.0 / 116
    private const val L_SCALE = 116.0
    private const val L_OFFSET = 16.0
    private const val A_SCALE = 500.0
    private const val B_SCALE = 200.0
}
