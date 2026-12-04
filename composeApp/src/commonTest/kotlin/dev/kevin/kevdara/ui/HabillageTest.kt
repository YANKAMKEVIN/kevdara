package dev.kevin.kevdara.ui

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.kevin.kevdara.ui.sable.FLAT
import dev.kevin.kevdara.ui.sable.ROUND
import dev.kevin.kevdara.ui.sable.fraction
import dev.kevin.kevdara.ui.sable.grain
import dev.kevin.kevdara.ui.sable.grains
import dev.kevin.kevdara.ui.sable.presence
import dev.kevin.kevdara.ui.sable.stonePath
import dev.kevin.kevdara.ui.sable.tracePoints
import dev.kevin.kevdara.ui.sable.traced
import dev.kevin.kevdara.ui.theme.Dimens
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * L'habillage « tracé dans le sable » : son hasard est figé (le même dessin à chaque lancement), ses
 * formes tiennent dans leur boîte, le mouvement de repos a un état immobile complet, et les cibles
 * tactiles de ses boutons font 48 dp au moins.
 */
class HabillageTest {
    @Test
    fun `le grain est fige et reste entre 0 et 1`() {
        for (i in 0 until 500) {
            val g = grain(i, 7)
            assertTrue(g in 0f..1f, "grain $i : $g")
            assertEquals(g, grain(i, 7))
        }
        assertTrue((0 until 500).map { grain(it, 7) }.distinct().size > 400, "le grain se répète")
        assertTrue((0 until 100).any { grain(it, 1) != grain(it, 2) }, "deux graines donnent le même dessin")
    }

    @Test
    fun `les grains de sable tombent tous dans leur boite`() {
        val size = Size(360f, 800f)
        val sown = grains(size, 300, 1)
        assertEquals(300, sown.size)
        assertTrue(sown.all { it.x in 0f..size.width && it.y in 0f..size.height })
        assertEquals(sown, grains(size, 300, 1))
        assertTrue(grains(size, -3, 1).isEmpty())
    }

    @Test
    fun `le trait de doigt suit le bord de sa boite sans en sortir de plus que son tremble`() {
        val size = Size(320f, 64f)
        val wobble = 2f
        for (seed in 0 until 20) {
            val points = tracePoints(size, inset = 3f, radius = 16f, wobble = wobble, seed = seed, overlap = 0.05f)
            assertTrue(points.size > 40, "trop peu de points : ${points.size}")
            points.forEach { p ->
                assertTrue(p.x in (3f - wobble - EPS)..(size.width - 3f + wobble + EPS), "graine $seed : x = ${p.x}")
                assertTrue(p.y in (3f - wobble - EPS)..(size.height - 3f + wobble + EPS), "graine $seed : y = ${p.y}")
            }
        }
        // Une boîte minuscule ne fait pas déborder le rayon des coins.
        assertTrue(tracePoints(Size(10f, 10f), 3f, 16f, 0f, 1).all { it.x in -EPS..(10f + EPS) && it.y in -EPS..(10f + EPS) })
    }

    @Test
    fun `un galet tient dans sa boite - rond ou plat - quelle que soit sa graine`() {
        for (power in listOf(ROUND, FLAT)) {
            for (seed in 0 until 30) {
                val bounds = stonePath(Size(240f, 64f), seed, power).getBounds()
                assertTrue(bounds.left >= -EPS && bounds.top >= -EPS, "graine $seed : $bounds")
                assertTrue(bounds.right <= 240f + EPS && bounds.bottom <= 64f + EPS, "graine $seed : $bounds")
                assertTrue(bounds.width >= 190f && bounds.height >= 48f, "galet trop maigre : $bounds")
            }
        }
    }

    @Test
    fun `le trait se trace puis reste puis s'efface - et son etat de repos est entier`() {
        assertEquals(0f, traced(0f))
        assertEquals(1f, traced(0.2f))
        assertEquals(1f, traced(1f))
        var last = 0f
        for (i in 0..100) {
            val now = traced(i / 100f)
            assertTrue(now >= last, "le trait recule à $i %")
            last = now
        }
        assertEquals(1f, presence(0f))
        assertEquals(1f, presence(0.5f))
        assertEquals(0f, presence(1f))
        // Sans animation, l'écran montre l'instant du milieu : trait entier, pleinement présent.
        assertEquals(1f, traced(0.5f))
        assertEquals(1f, presence(0.5f))
    }

    @Test
    fun `le galet d'un reglage suit le doigt dans les deux sens de lecture`() {
        assertEquals(0f, fraction(0f, 300f, 24f, rtl = false))
        assertEquals(0f, fraction(24f, 300f, 24f, rtl = false))
        assertEquals(0.5f, fraction(150f, 300f, 24f, rtl = false))
        assertEquals(1f, fraction(290f, 300f, 24f, rtl = false))
        assertEquals(1f, fraction(0f, 300f, 24f, rtl = true))
        assertEquals(0f, fraction(300f, 300f, 24f, rtl = true))
        assertEquals(0f, fraction(10f, 0f, 24f, rtl = false))
    }

    @Test
    fun `les cibles tactiles de l'habillage font 48 dp au moins`() {
        val targets =
            mapOf(
                "cible minimale" to Dimens.minTarget,
                "galet principal" to Dimens.buttonHeight,
                "petit bouton" to Dimens.buttonHeightSmall,
                "caillou à icône" to Dimens.iconButton,
                "outil" to Dimens.toolHeight,
                "case de mode" to Dimens.modeHeight,
                "réglage de volume" to Dimens.sliderHeight,
            )
        targets.forEach { (name, size) -> assertTrue(size >= 48.dp, "$name : $size") }
        assertTrue(Dimens.buttonMinWidth >= 240.dp)
    }

    private companion object {
        const val EPS = 0.01f
    }
}
