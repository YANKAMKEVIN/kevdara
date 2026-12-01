package dev.kevin.kevdara.ui

import androidx.compose.ui.graphics.Color
import dev.kevin.kevdara.ui.theme.BOARDS
import dev.kevin.kevdara.ui.theme.DaraColors
import dev.kevin.kevdara.ui.theme.campColor
import kotlin.math.cbrt
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * La palette est vérifiée, pas supposée : contraste des textes (WCAG), plateaux assez clairs pour
 * l'encre, pions qui se détachent du plateau et de ses trous, et camps qui restent distincts entre
 * eux et de la couleur d'action pour les trois daltonismes (simulation de Machado, 2009).
 */
class PaletteTest {
    private fun linear(c: Float): Double = if (c <= 0.04045f) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)

    private fun rgb(c: Color) = doubleArrayOf(linear(c.red), linear(c.green), linear(c.blue))

    private fun luminance(c: Color): Double = rgb(c).let { 0.2126 * it[0] + 0.7152 * it[1] + 0.0722 * it[2] }

    private fun contrast(
        a: Color,
        b: Color,
    ): Double {
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }

    private fun simulate(
        c: Color,
        m: Array<DoubleArray>,
    ): DoubleArray {
        val v = rgb(c)
        return DoubleArray(3) { r -> (m[r][0] * v[0] + m[r][1] * v[1] + m[r][2] * v[2]).coerceIn(0.0, 1.0) }
    }

    private fun lab(v: DoubleArray): DoubleArray {
        fun f(t: Double) = if (t > 0.008856) cbrt(t) else 7.787 * t + 16.0 / 116
        val fx = f((0.4124 * v[0] + 0.3576 * v[1] + 0.1805 * v[2]) / 0.95047)
        val fy = f(0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2])
        val fz = f((0.0193 * v[0] + 0.1192 * v[1] + 0.9505 * v[2]) / 1.08883)
        return doubleArrayOf(116 * fy - 16, 500 * (fx - fy), 200 * (fy - fz))
    }

    private fun distance(
        a: DoubleArray,
        b: DoubleArray,
    ): Double = sqrt((0..2).sumOf { (a[it] - b[it]).pow(2) })

    @Test
    fun `les textes ont un contraste suffisant sur leurs fonds`() {
        val pairs =
            listOf(
                "encre sur papier" to (DaraColors.Ink to DaraColors.Paper),
                "encre sur sable" to (DaraColors.Ink to DaraColors.Sand),
                "encre sur sable fonce" to (DaraColors.Ink to DaraColors.SandDeep),
                "encre sur jaune" to (DaraColors.Ink to DaraColors.Sun),
                "encre douce sur papier" to (DaraColors.InkSoft to DaraColors.Paper),
                "encre douce sur sable" to (DaraColors.InkSoft to DaraColors.Sand),
                "encre douce sur sable fonce" to (DaraColors.InkSoft to DaraColors.SandDeep),
                "blanc sur le bouton d'action" to (DaraColors.White to DaraColors.Action),
                "blanc sur son contour de bouton" to (DaraColors.White to DaraColors.ActionDeep),
                "blanc sur le voile" to (DaraColors.White to Color(0xFF2A1608)),
                "blanc sur la pastille d'alerte" to (DaraColors.White to DaraColors.Danger),
                "blanc sur la bulle de bouderie" to (DaraColors.White to DaraColors.InkSoft),
                "blanc sur notre camp" to (DaraColors.White to DaraColors.Us),
                "blanc sur l'autre camp" to (DaraColors.White to DaraColors.Them),
            ) + BOARDS.mapIndexed { i, skin -> "encre sur le plateau $i" to (DaraColors.Ink to skin.base) } +
                BOARDS.mapIndexed { i, skin -> "encre dans les trous du plateau $i" to (DaraColors.Ink to skin.hole) }
        pairs.forEach { (name, colors) ->
            val ratio = contrast(colors.first, colors.second)
            assertTrue(ratio >= TEXT_CONTRAST, "$name : $ratio")
        }
    }

    @Test
    fun `les pions se detachent de chaque plateau et de ses trous`() {
        BOARDS.forEachIndexed { i, skin ->
            for (camp in 0..1) {
                val onBase = contrast(campColor(camp), skin.base)
                val inHole = contrast(campColor(camp), skin.hole)
                assertTrue(onBase >= SYMBOL_CONTRAST, "camp $camp sur le plateau $i : $onBase")
                assertTrue(inHole >= SYMBOL_CONTRAST, "camp $camp dans un trou du plateau $i : $inHole")
            }
        }
        assertEquals(7, BOARDS.size)
    }

    @Test
    fun `les deux camps restent distincts pour les trois daltonismes`() {
        val views = mapOf("vision courante" to NORMAL, "protanopie" to PROTAN, "deuteranopie" to DEUTAN, "tritanopie" to TRITAN)
        views.forEach { (view, matrix) ->
            val us = lab(simulate(campColor(0), matrix))
            val them = lab(simulate(campColor(1), matrix))
            val action = lab(simulate(DaraColors.Action, matrix))
            assertTrue(distance(us, them) >= MIN_DISTANCE, "$view : les deux camps se confondent")
            assertTrue(distance(us, action) >= MIN_DISTANCE, "$view : notre camp trop proche de l'action")
            assertTrue(distance(them, action) >= MIN_DISTANCE, "$view : l'autre camp trop proche de l'action")
        }
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5
        const val SYMBOL_CONTRAST = 3.0

        /** Écart de couleur (ΔE 1976) en dessous duquel deux teintes se confondent d'un coup d'œil. */
        const val MIN_DISTANCE = 12.0
        val NORMAL = arrayOf(doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))
        val PROTAN =
            arrayOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            )
        val DEUTAN =
            arrayOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            )
        val TRITAN =
            arrayOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            )
    }
}
