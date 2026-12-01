package dev.kevin.kevdara.scene

import dev.kevin.kevdara.domain.model.Board
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardGeometryTest {
    private val g = BoardGeometry(1_080f, 1_400f)

    @Test
    fun `le plateau tient dans la surface et reste centre`() {
        assertTrue(g.boardWidth <= 1_080f)
        assertTrue(g.top - g.tray > 0f)
        assertTrue(g.bottom + g.tray < 1_400f)
        assertEquals(1_080f / 2, g.left + g.boardWidth / 2, 0.5f)
        val tall = BoardGeometry(400f, 2_000f)
        assertEquals(400f * 0.94f / Board.COLS, tall.cell, 0.01f)
    }

    @Test
    fun `chaque trou se retrouve sous le doigt`() {
        for (c in 0 until Board.CELLS) {
            val p = g.center(c)
            assertEquals(c, g.cellAt(p.x, p.y))
        }
        assertEquals(-1, g.cellAt(g.left - 5f, g.top + 5f))
        assertEquals(-1, g.cellAt(g.left + 5f, g.bottom + 5f))
    }

    @Test
    fun `les reserves sont au dessus et au dessous du plateau`() {
        assertTrue(g.trayY(1) < g.top)
        assertTrue(g.trayY(0) > g.bottom)
        assertTrue(g.handSlot(0, 0).x < g.handSlot(0, 11).x)
        assertTrue(g.handSlot(0, 11).x < g.prizeSlot(0, 11).x)
        assertTrue(g.prizeSlot(1, 0).x > g.prizeSlot(1, 1).x)
        assertTrue(g.radius > g.trayRadius)
    }

    @Test
    fun `un pion glisse de case en case et rebondit a l arrivee`() {
        val hand = g.handSlot(0, 3)
        val start = g.piece(8, PiecePose(7, false, 0f, -1f), hand)
        assertEquals(g.center(7).x, start.x, 0.01f)
        val end = g.piece(8, PiecePose(7, false, 1f, -1f), hand)
        assertEquals(g.center(8).x, end.x, 0.01f)
        assertEquals(1f, end.scale)
        val drop = g.piece(8, PiecePose(8, true, 0f, -1f), hand)
        assertEquals(hand.x, drop.x, 0.01f)
        val landing = g.piece(8, PiecePose(8, true, 0.85f, -1f), hand)
        assertTrue(landing.scale < 1.2f)
        val shaking = g.piece(8, PiecePose(8, false, 1f, 0.1f), hand)
        assertTrue(abs(shaking.x - g.center(8).x) > 0f)
    }

    @Test
    fun `un pion pris retrecit puis rejoint la reserve`() {
        val first = g.ghost(Ghost(5, 1, 0, 0f))
        assertEquals(g.center(5).x, first.x, 0.01f)
        assertEquals(1f, first.scale)
        val shrunk = g.ghost(Ghost(5, 1, 0, 0.3f))
        assertTrue(shrunk.scale < 1f)
        val arrived = g.ghost(Ghost(5, 1, 2, 1f))
        assertEquals(g.prizeSlot(0, 2).x, arrived.x, 0.01f)
        assertEquals(g.trayRadius / g.radius, arrived.scale, 0.01f)
    }
}
