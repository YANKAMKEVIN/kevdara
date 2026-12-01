package dev.kevin.kevdara.scene

import dev.kevin.kevdara.domain.model.MoveEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BoardSceneTest {
    private val timing = Timing()

    @Test
    fun `une pose arrive de la reserve et rebondit`() {
        val scene = BoardScene(timing)
        val cues = scene.apply(listOf(MoveEvent.Placed(7, 0)), 1_000, listOf(0, 0))
        assertEquals(listOf(Cue(1_000 + timing.placeMs, CueKind.PLACE)), cues)
        val start = scene.pose(7, 1_000)
        assertTrue(start.fromHand)
        assertEquals(0f, start.travel)
        val end = scene.pose(7, 1_000 + timing.placeMs)
        assertFalse(end.fromHand)
        assertEquals(1f, end.travel)
        assertTrue(scene.animating(1_100))
        assertFalse(scene.animating(1_000 + timing.placeMs))
        assertEquals(1_000 + timing.placeMs, scene.busyUntil)
    }

    @Test
    fun `une prise enchaine glissade ligne puis envol vers la reserve`() {
        val scene = BoardScene(timing)
        val events =
            listOf(
                MoveEvent.Moved(20, 21, 0),
                MoveEvent.Line(listOf(19, 20, 21), 0),
                MoveEvent.Captured(3, 1),
                MoveEvent.MovementBegins,
            )
        val cues = scene.apply(events, 0, listOf(2, 0))
        assertEquals(listOf(CueKind.SLIDE, CueKind.LINE, CueKind.CAPTURE, CueKind.PHASE), cues.map { it.kind })
        assertEquals(20, scene.pose(21, 50).fromCell)
        assertNull(scene.glow(0))
        val glow = assertNotNull(scene.glow(timing.slideMs + timing.lineMs / 4))
        assertEquals(1f, glow.intensity)
        assertEquals(listOf(19, 20, 21), glow.cells)
        assertNull(scene.glow(timing.slideMs + timing.lineMs))
        val captureAt = timing.slideMs + timing.linePauseMs
        val waiting = scene.ghosts(captureAt - 1).single()
        assertEquals(0f, waiting.progress)
        assertEquals(2, waiting.slot)
        assertEquals(0.5f, scene.ghosts(captureAt + timing.captureMs / 2).single().progress)
        assertEquals(emptyList(), scene.ghosts(captureAt + timing.captureMs))
        assertEquals(captureAt + timing.captureMs, scene.busyUntil)
        assertTrue(scene.settleAt >= scene.busyUntil)
    }

    @Test
    fun `tremblement glissade d attente et remise a zero`() {
        val scene = BoardScene(timing)
        scene.shake(4, 0)
        scene.shake(-1, 0)
        assertTrue(scene.pose(4, timing.shakeMs / 2).shake in 0f..1f)
        assertEquals(-1f, scene.pose(4, timing.shakeMs).shake)
        scene.slide(4, 5, 0)
        assertEquals(4, scene.pose(5, 10).fromCell)
        scene.apply(listOf(MoveEvent.Captured(3, 1), MoveEvent.Forfeited(1, 2)), 0, listOf(0, 0))
        scene.reset()
        assertEquals(1f, scene.pose(5, 10).travel)
        assertEquals(emptyList(), scene.ghosts(10))
        assertFalse(scene.animating(0))
    }

    @Test
    fun `en mode rapide tout est deja fini`() {
        val scene = BoardScene(Timing.INSTANT)
        scene.apply(listOf(MoveEvent.Moved(0, 1, 0), MoveEvent.Line(listOf(1, 2, 3), 0), MoveEvent.Captured(9, 1)), 5, listOf(0, 0))
        assertFalse(scene.animating(5))
        assertEquals(1f, scene.pose(1, 5).travel)
        assertNull(scene.glow(5))
    }
}
